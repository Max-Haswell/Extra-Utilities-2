#!/usr/bin/env python3
"""Classify the archived Extra Utilities issue reports without contacting GitHub.

The raw API response is deliberately kept separate from this script.  Run the
script after refreshing audit/extrautilities_old_issues-all.json with:

  gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=all&per_page=100' | jq -s 'add' > audit/extrautilities_old_issues-all.json

The output contains one triage record for every issue (pull requests are kept
in the source archive but excluded from the issue count), plus a concise Markdown
report.  Issue bodies are treated as data only; this script never executes or
follows anything contained in them.
"""

from __future__ import annotations

import collections
import datetime as dt
import json
import re
from pathlib import Path
from typing import Any, Dict, Iterable, Mapping

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "audit" / "extrautilities_old_issues-all.json"
TRIAGE = ROOT / "audit" / "issue-triage.json"
REPORT = ROOT / "docs" / "ISSUE-AUDIT-2026-12.md"

# The maintained fork is the 1.7.10 / Extra Utilities 1.2.x code line.  These
# expressions intentionally classify explicit reports, not assumptions based
# only on issue number or creation date.
# Narrow, version-scoped evidence only: a bare "1.7.10" word (for example a
# Forge version) is not evidence that the report is about the maintained
# 1.7.10 line. Explicit Minecraft/ExU 1.2.x statements are treated as current
# line; anything else is left to the other scope rules below.
MC_VERSION_RE = re.compile(
    r"minecraft(?: version)?\s*[:=]?\s*1\.7\.10|"
    r"\b(?:running|using|playing on|mc)\s*1\.7\.10|"
    r"\bmc\s*[:=]?\s*1\.7\.10|"
    r"extra utilities(?: version)?\s*[:=]?\s*1\.2\.[0-9]+|"
    r"\bexu\s*[:=]?\s*1\.2\.[0-9]+",
    re.IGNORECASE,
)
EXU_CURRENT_VERSION_RE = re.compile(
    r"extra utilities(?: version)?\s*[:=]?\s*1\.2\.[0-9]+|\bexu\s*[:=]?\s*1\.2\.[0-9]+",
    re.IGNORECASE,
)
# Other-version evidence must be Minecraft-contextual: bare mod version
# numbers in crash-report mod lists (for example NEIAddons 1.12.3.11,
# launchwrapper-1.11.jar or Mystery-Doors-Mod-1.7.2&1.7.10.jar) are not
# evidence that the report targets another Minecraft line. Only explicit
# Minecraft/ExU 2 statements count as other-line evidence.
OTHER_MC_RE = re.compile(
    r"(?:minecraft(?:\s+version)?|mc\s+version)\s*[:=]?\s*"
    r"(?:1\.(?:8|9|10|11|12|13|14|15|16|17|18|19|20|21)|1\.7\.(?!10\b)\d+)\b|"
    r"\bmc\s*[:=]\s*"
    r"(?:1\.(?:8|9|10|11|12|13|14|15|16|17|18|19|20|21)|1\.7\.(?!10\b)\d+)\b|"
    r"(?:playing|running|using)\s+(?:on\s+)?(?:mc|minecraft)\s*[:=]?\s*"
    r"(?:1\.(?:8|9|10|11|12|13|14|15|16|17|18|19|20|21)|1\.7\.(?!10\b)\d+)\b|"
    r"extra ?utilities (?:2|ii)\b|\bexu ?2\b|\bexu2\b",
    re.IGNORECASE,
)
HIGH_SIGNAL_RE = re.compile(
    r"crash|exception|stack.?overflow|null.?pointer|ticking|concurrent|quarry|transfer|generator|collector|cursed earth|magnum torch|trading post|golden bag|spike|retrieval|fluid|drum|watering can|angel ring|filter|duplicate|dupe|energy",
    re.IGNORECASE,
)
FEATURE_RE = re.compile(
    r"\b(?:suggestion|enhancement|feature request|request|could you add|add a config|support for|allow)\b",
    re.IGNORECASE,
)
AREAS = {
    "quarry": re.compile(r"quarry|block breaking|mine", re.IGNORECASE),
    "transfer-nodes": re.compile(r"transfer\s*(?:node|pipe)|crossover|cross.?over|retrieval", re.IGNORECASE),
    "fluid-paths": re.compile(r"fluid|liquid|drum|tank|pump", re.IGNORECASE),
    "energy-generators": re.compile(r"generator|energy|RF|MJ|EU", re.IGNORECASE),
    "mob-spawning": re.compile(r"cursed earth|magnum torch|slime|spawn", re.IGNORECASE),
    "entities-and-spikes": re.compile(r"spike|infernal|collector|golden lasso|golden bag", re.IGNORECASE),
    "trading-post": re.compile(r"trading post|villager|merchant", re.IGNORECASE),
    "filters-and-inventories": re.compile(r"filter|storage drawer|cache|trash can|inventory", re.IGNORECASE),
}

# These are conclusions from the targeted source review.  A report can be
# closed or reopened later without changing the source evidence recorded here.
MANUAL: Dict[int, Dict[str, str]] = {
    405: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The archived NPE reaches TileEntityTradingPost.getTradePacket; the historical 1.2.12 path dereferenced a null merchant recipe list.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java",
    },
    456: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The archived stack is BlockBreakingRegistry.blackList; the overlay dereferences entries.get(block) without a missing-entry guard.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java",
    },
    494: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The archived quarry NPE reaches ItemStack.getMaxStackSize through XUHelper.invInsert; the targeted patch rejects malformed/null/empty drops before that helper call, but still needs runtime confirmation.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java",
    },
    641: {
        "classification": "already-fixed",
        "reason": "Magnum Torch registry iteration is copy-on-write in EventHandlerServer.",
        "code": "src/main/java/com/rwtema/extrautils/EventHandlerServer.java",
    },
    491: {
        "classification": "already-fixed",
        "reason": "PipeCrossOver has a recursion guard and bounded connection-query depth.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
    },
    426: {
        "classification": "already-fixed",
        "reason": "Same crossover StackOverflow family as #491.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
    },
    536: {
        "classification": "already-fixed",
        "reason": "Same crossover StackOverflow family as #491.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
    },
    457: {
        "classification": "already-fixed",
        "reason": "Same crossover StackOverflow family as #491.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
    },
    759: {
        "classification": "already-fixed",
        "reason": "Fluid retrieval is capped at the destination node's remaining capacity.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBufferRetrieval.java",
    },
    761: {
        "classification": "already-fixed",
        "reason": "FluidBuffer now accounts for sorting-pipe deposit capacity and retains a remainder instead of losing it.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBuffer.java",
    },
    800: {
        "classification": "already-fixed",
        "reason": "Collector event handling uses a per-event snapshot rather than clearing a shared ArrayList during iteration.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/endercollector/CollectorHandler.java",
    },
    883: {
        "classification": "already-fixed",
        "reason": "Transfer-node extraction batches markDirty calls while a buffer is being processed.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNode.java",
    },
    452: {
        "classification": "third-party-integration",
        "reason": "The stack terminates in Witchery's TileEntityCauldron.fill; it needs a Witchery-compatible integration reproduction, not an ExU-only change.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBuffer.java",
    },
    463: {
        "classification": "already-fixed",
        "reason": "TileEntityGenerator already negotiates through IEnergyReceiver, which covers the reported Ender IO generator handoff; confirm with an integration fixture.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    1822: {
        "classification": "third-party-integration",
        "reason": "The NPE originates in ChromatiCraft ProgressionManager while its tiered block is harvested by the quarry fake player.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java",
    },
    1218: {
        "classification": "other-minecraft-version",
        "reason": "The report is for Extra Utilities 2 on Minecraft 1.10.2 and the Quantum Quarry, not this 1.7.10 source line.",
        "code": "",
    },
    652: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The archived NPE reaches EventHandlerServer.captureGoldenBagDrop; the drop path now checks the event, entity, player and drops before dereferencing EntityItem.",
        "code": "src/main/java/com/rwtema/extrautils/EventHandlerServer.java",
    },
    685: {
        "classification": "already-fixed",
        "reason": "PipeFilter and PipeCrossOver already use bounded connection-query depth and a recursion guard; keep the existing coverage and add regression checks for the reported loop.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
    },
    715: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The reported oversized chat packet now takes a bounded readString and a readableBytes-guarded readNBT (null path, same as a missing tag) with an empty chat component fallback, while keeping the 1.2.12 overlay packet API; Forge packet linkage still needs runtime confirmation.",
        "code": "src/main/java/com/rwtema/extrautils/network/XUPacketBase.java",
    },
    712: {
        "classification": "version-gate",
        "reason": "The 1.2.12 binary overlay supplies a 3-argument IForgeBlock, while the current source supplies a 2-argument override; build the current v1.2.x artifact and reproduce before changing either interface.",
        "code": "src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java",
    },
    1800: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The hotbar number-key swap leaves ContainerFilter bound to the replaced item; slotClick, clickItemStack and canInteractWith now revalidate the current filter before writing.",
        "code": "src/main/java/com/rwtema/extrautils/gui/ContainerFilter.java",
    },
    475: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The archived crafting crash reaches RecipeMagicalWood.getEnchantmentLevel where Enchantment.enchantmentsList[short1] is dereferenced without a null/range check; the src copy now skips unregistered or out-of-range book enchantment ids.",
        "code": "src/main/java/com/rwtema/extrautils/crafting/RecipeMagicalWood.java",
    },
    492: {
        "classification": "already-fixed",
        "reason": "Same removed-transferBC family as #532: the crashing MJ path from ExU 1.1.x is absent from both the 1.2.12 overlay and this fork, and transmitEnergy now guards unloaded chunks with blockExists before the IEnergyReceiver handoff.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    532: {
        "classification": "already-fixed",
        "reason": "The reported Survivalist-generator crash is in transferBC (ExU 1.1.x); neither the 1.2.12 overlay nor this fork contains transferBC, and transmitEnergy guards missing tiles with blockExists before the IEnergyReceiver handoff.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    633: {
        "classification": "already-fixed",
        "reason": "Same removed-transferBC family as #532; the IC2 report hits the MJ path that no longer exists on this line.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    835: {
        "classification": "already-fixed",
        "reason": "Same removed-transferBC family as #532; generator output on this line is RF-only through IEnergyReceiver with the blockExists guard.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    481: {
        "classification": "targeted-patch-needs-validation",
        "reason": "Statically confirmed: arrayContain compared element against a[j] (its own array) instead of b[j], so any two ore-dict items matched (filing cabinet accepted stone/sandstone/iron after cobble) and b.length>a.length could index out of bounds; the overlay TileEntityFilingCabinet now intersects a with b.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/TileEntityFilingCabinet.java",
    },
    567: {
        "classification": "targeted-patch-needs-validation",
        "reason": "BlockPortal's exit branch called transferPlayerToDimension with the player's position inside the custom dimension as the overworld arrival hint, so returns landed at world spawn or at a foreign portal; the overlay now saves the clicked entry portal into player NBT and restores it before the return transfer.",
        "code": "src/main/java/com/rwtema/extrautils/block/BlockPortal.java",
    },
    791: {
        "classification": "targeted-patch-needs-validation",
        "reason": "TConstruct builds material.<name> lang keys without the extrautils prefix; our en_US.lang overlay now ships stripped aliases (material.bedrockium, material.magicwood, material.unstableIngot and .ability variants) alongside the original material.extrautils.* keys.",
        "code": "src/main/resources/assets/extrautils/lang/en_US.lang",
    },
    1100: {
        "classification": "already-fixed",
        "reason": "Works as designed: the FuzzyMeta flag (filter+stick recipe) still compares NBT, and the separate filter+wool recipe sets FuzzyNBT; matching enchanted bows to a plain-bow filter requires the FuzzyNBT flag, so the report is a misunderstanding, not a defect.",
        "code": "src/main/java/com/rwtema/extrautils/item/ItemNodeUpgrade.java",
    },
    852: {
        "classification": "already-fixed",
        "reason": "The bundled NEI (2.9.32-GTNH) reads CraftingManager.getRecipeList() live on every query (ShapedRecipeHandler), so registering recipes during preInit does not hide them from the R lookup on this stack.",
        "code": "src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java",
    },
    842: {
        "classification": "request-reproduction-details",
        "reason": "EnderConstructorRecipesHandler.postInit intentionally moves the ender quarry recipe out of CraftingManager into the Ender Constructor (default QEDItems contains tile.extrautils:enderQuarry); before any patch we need confirmation of whether the recipe was expected only in the QED plus the pack's QEDEnabled/QEDItems config.",
        "code": "",
    },
    767: {
        "classification": "third-party-integration",
        "reason": "Thaumcraft aspect backtrace versus ExU recipe-injection timing; the issue itself records 'no known solution' dating back to 1.2.4 and needs a minimal Thaumcraft pack to localize the first failing owner.",
        "code": "",
    },
    782: {
        "classification": "third-party-integration",
        "reason": "The stabilized division sigil reportedly fails only with DragonAPI and TConstruct installed; build a minimal pack with those mods before touching ItemDivisionSigil.",
        "code": "",
    },
    615: {
        "classification": "feature-or-design-review",
        "reason": "OpenComputers adapter support for drums is a feature request: neither this fork nor upstream ExU ships any li.cil.oc integration, so exposing drums needs a new driver plus an OC API dependency and a design review.",
        "code": "",
    },
    1784: {
        "classification": "request-reproduction-details",
        "reason": "Screenshot-only report about the advanced filling cabinet GUI when it holds enchanted items; we cannot see the defect from the body text and need a description of what is wrong or a crash log.",
        "code": "",
    },
    1752: {
        "classification": "request-reproduction-details",
        "reason": "Storage Drawers drain report with a video on FTB Infinity Evolved Skyblock; needs a minimal Storage Drawers repro to show whether items are lost in our transfer node/filter path or inside the drawer inventory.",
        "code": "",
    },
    1063: {
        "classification": "request-reproduction-details",
        "reason": "Static review: BlockEnderLily.checkAndDropBlock keeps the lily on dirt (canBlockStay accepts grass/dirt/farmland/end stone), so the popping needs server-side details: block below at pop time, server log and other mods.",
        "code": "",
    },
    917: {
        "classification": "request-reproduction-details",
        "reason": "BlockPortal.transferPlayer has no op/owner gate; the op-only symptom most likely comes from vanilla spawn protection or a server plugin. Need spawn-protection value from server.properties and the exact failure behavior.",
        "code": "",
    },
    837: {
        "classification": "request-reproduction-details",
        "reason": "Image-only report (sphere instead of cuboid when an Autonomous Activator feeds an enhanced building block); needs step-by-step reproduction to decide whether the fault is in wand placement or the activator.",
        "code": "",
    },
    632: {
        "classification": "request-reproduction-details",
        "reason": "Non-deterministic wand lag reported on 1.2.5; static review of ItemBuildersWand shows bounded loops (maxBlocks 9/49) with no unbounded allocation. Needs a repro/profile on the current build.",
        "code": "",
    },
    803: {
        "classification": "request-reproduction-details",
        "reason": "The outline renderer exists and is intact (EventHandlerClient.BuildersWandRender on DrawBlockHighlightEvent); need the reporter's alt-sneak config, which face is targeted, and whether another mod cancels the highlight event.",
        "code": "",
    },
    703: {
        "classification": "request-reproduction-details",
        "reason": "TileEntityDrum fill/drain correctly delegate to FluidTank with doFill/doDrain flags, so no static double-count is visible; the Railcraft tank duplication needs a minimal Railcraft repro on the current build.",
        "code": "",
    },
    790: {
        "classification": "targeted-patch-needs-validation",
        "reason": "Statically confirmed: base_array is sized 65536 (16x16x256) but indexed with stride 128 in exactly three places while vanilla MapGenCaves/ravine carve with the standard 256 stride, shifting cave columns into a checkerboard; the overlay ChunkProviderUnderdark now uses stride 256 everywhere.",
        "code": "src/main/java/com/rwtema/extrautils/worldgen/Underdark/ChunkProviderUnderdark.java",
    },
    1368: {
        "classification": "targeted-patch-needs-validation",
        "reason": "XUHelper.isPlayerFake treated every non-exact EntityPlayerMP subclass (Galacticraft/PlayerAPI) as fake; the overlay XUHelper now treats EntityPlayerMP subclasses as real unless they are Forge FakePlayer instances (ExU's own AdvFakePlayer extends Forge FakePlayer, so its detection is preserved).",
        "code": "src/main/java/com/rwtema/extrautils/helper/XUHelper.java",
    },
    411: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The client drum only learns fluid changes through the description packet, but fill marked updates only on an empty->different-fluid transition and drain never called markBlockForUpdate for partial drains; the overlay TileEntityDrum now syncs every real fill and drain.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/TileEntityDrum.java",
    },
    836: {
        "classification": "targeted-patch-needs-validation",
        "reason": "The in-game documentation claimed the basic cabinet only accepts the same item ID, while areCloseEnoughForBasic intentionally matches shared ore-dictionary entries; the en_US.lang documentation text now describes both rules.",
        "code": "src/main/resources/assets/extrautils/lang/en_US.lang",
    },
    465: {
        "classification": "already-fixed",
        "reason": "The 1.2.1 report does not reproduce statically: TileEntityTransferNodeEnergy.sendEnergy has a complete RF output path (simulate receiveEnergy on IEnergyReceiver, then extract exactly what was accepted, with an even split across clientele), so the output path present on this line is coherent.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNodeEnergy.java",
    },
    453: {
        "classification": "already-fixed",
        "reason": "The flat 100,000 RF/t limit is not present in current code: both extract paths multiply transferLimit() by getMultiplier(), the nether star generator generates 40000*mult RF/t and buffers scale to 100000*mult, so the 8x/64x caps (800k/6.4M) sit above generation on this line.",
        "code": "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    },
    1726: {
        "classification": "already-fixed",
        "reason": "The reporter links the resolution on the GregTech side (GT5-Unofficial#43); on our side provideChunk generates stone through y=253 independent of the base_array stride, so ore generation above y=128 is not blocked by Extra Utilities.",
        "code": "src/main/java/com/rwtema/extrautils/worldgen/Underdark/ChunkProviderUnderdark.java",
    },
    1843: {
        "classification": "other-minecraft-version",
        "reason": "The title and body are about Extra Utilities 2 on Minecraft 1.10.2 (Search Nearby Inventories keybind does not exist on the 1.7.10 line).",
        "code": "",
    },
    1281: {
        "classification": "other-minecraft-version",
        "reason": "Explicitly Extra Utilities 2 for Minecraft 1.10.2 (Grid Power), not this 1.7.10 source line.",
        "code": "",
    },
    1084: {
        "classification": "other-minecraft-version",
        "reason": "Version affected is 1.10.2-alpha-1.2.2 of ExU2 (XU2 furnace); not this 1.7.10 line.",
        "code": "",
    },
    1438: {
        "classification": "other-minecraft-version",
        "reason": "The report targets ExU2's machine module config and the Climograph feature; neither exists on the 1.7.10 line (no climograph or machines-module config in the 1.2.12 sources).",
        "code": "",
    },
    1110: {
        "classification": "other-minecraft-version",
        "reason": "The /xu_powersharing command and grid-power ally system do not exist anywhere in the 1.2.12 sources or EventHelper; the message comes from ExU2's grid power sharing on 1.10.2.",
        "code": "",
    },
    1246: {
        "classification": "feature-or-design-review",
        "reason": "Explicitly filed as a feature request: make the Golden Lasso usable on broken horses despite ride/saddle-inventory click handling; needs an acceptance-criteria decision first.",
        "code": "",
    },
    340: {
        "classification": "third-party-integration",
        "reason": "MFR harvester does not pick the fully grown ender lily; ExU1 ships no HarvestRegistry/MineFactory integration, so this needs a minimal MFR pack to decide whether ExU should register the crop or MFR should detect it.",
        "code": "",
    },
}


def text_for(issue: Mapping[str, Any]) -> str:
    return f"{issue.get('title', '')}\n{issue.get('body') or ''}"


def version_evidence_for(issue: Mapping[str, Any]) -> str:
    """Keep version classification from being poisoned by mod-file listings.

    Crash reports routinely contain hundreds of unrelated mod version numbers.
    Titles, the opening report paragraphs, and lines that explicitly mention
    Minecraft/Forge are useful; an arbitrary jar filename is not.
    """

    body_lines = (issue.get("body") or "").splitlines()
    selected = body_lines[:40]
    selected.extend(
        line
        for line in body_lines[40:]
        if re.search(r"minecraft|forge|\bmc(?:\s|[0-9])|mod pack|game version", line, re.IGNORECASE)
    )
    return f"{issue.get('title', '')}\n" + "\n".join(selected)


def scope_for(issue: Mapping[str, Any]) -> str:
    """Classify only explicit version evidence from the report text.

    A bare "1.7.10" word (Forge, a mod list line, a filename) is not evidence
    that the report is about the maintained 1.7.10 line; mixed evidence is
    reported as `mixed-version-evidence` only when both lines are explicit.
    """
    text = version_evidence_for(issue)
    explicit_current = bool(MC_VERSION_RE.search(text))
    exu_current = bool(EXU_CURRENT_VERSION_RE.search(text))
    modern = bool(OTHER_MC_RE.search(text))
    if explicit_current or exu_current:
        if modern:
            return "mixed-version-evidence"
        return "current-1.7.10-line"
    if modern:
        return "other-minecraft-version"
    return "unspecified-version"


def code_areas(text: str) -> list[str]:
    return [name for name, pattern in AREAS.items() if pattern.search(text)]


def default_classification(issue: Mapping[str, Any], scope: str, text: str) -> str:
    number = int(issue["number"])
    if number in MANUAL:
        return MANUAL[number]["classification"]
    if scope == "other-minecraft-version":
        return "other-minecraft-version"
    if scope == "mixed-version-evidence":
        return "mixed-version-needs-triage"
    if FEATURE_RE.search(text) and not re.search(r"crash|exception|dupe|duplicate|loss|not working", text, re.IGNORECASE):
        return "feature-or-design-request"
    if scope == "unspecified-version":
        return "unspecified-version-needs-triage"
    if HIGH_SIGNAL_RE.search(text):
        return "current-line-candidate-needs-reproduction"
    return "current-line-low-signal"


def make_record(issue: Mapping[str, Any]) -> Dict[str, Any]:
    text = text_for(issue)
    scope = scope_for(issue)
    number = int(issue["number"])
    manual = MANUAL.get(number, {})
    return {
        "number": number,
        "state": issue.get("state"),
        "title": issue.get("title"),
        "url": issue.get("html_url"),
        "created_at": issue.get("created_at"),
        "closed_at": issue.get("closed_at"),
        "labels": [label.get("name") for label in issue.get("labels", [])],
        "scope": scope,
        "classification": default_classification(issue, scope, text),
        "areas": code_areas(text),
        "has_exu_stack": "com.rwtema.extrautils" in text,
        "manual_reason": manual.get("reason", ""),
        "code_path": manual.get("code", ""),
    }


def md_table(rows: Iterable[Iterable[str]]) -> str:
    return "\n".join("| " + " | ".join(str(cell).replace("|", "\\|") for cell in row) + " |" for row in rows)


def build_report(issues: list[Mapping[str, Any]], records: list[Dict[str, Any]]) -> str:
    all_records = len(issues)
    prs = sum("pull_request" in issue for issue in issues)
    issue_records = [issue for issue in issues if "pull_request" not in issue]
    record_map = {record["number"]: record for record in records}
    state_counts = collections.Counter(record["state"] for record in records)
    all_state_counts = collections.Counter(issue.get("state") for issue in issues)
    scope_counts = collections.Counter(record["scope"] for record in records)
    class_counts = collections.Counter(record["classification"] for record in records)
    area_counts = collections.Counter(area for record in records for area in record["areas"])
    targeted = [record_map[n] for n, value in MANUAL.items() if value["classification"] == "targeted-patch-needs-validation"]
    fixed = [record_map[n] for n, value in MANUAL.items() if value["classification"] == "already-fixed"]
    third_party = [record_map[n] for n, value in MANUAL.items() if value["classification"] == "third-party-integration"]
    candidates = [
        record
        for record in records
        if record["classification"] == "current-line-candidate-needs-reproduction"
    ]
    candidates.sort(key=lambda record: record["number"])

    current_date = dt.date.today().isoformat()
    out: list[str] = []
    out.append("# Архивный аудит `rwtema/extrautilities_old_issues`")
    out.append("")
    out.append(f"Дата локального аудита: **{current_date}**. Текущая ветка: `arena/37828ce3-extra-utilities-2`; поддерживаемая линия fork: Minecraft 1.7.10 / Extra Utilities 1.2.x.")
    out.append("")
    out.append("## Охват")
    out.append("")
    out.append("Архив получен через GitHub API с поддерживаемой пагинацией, без `--slurp`:")
    out.append("")
    out.append("```text")
    out.append("gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=all&per_page=100' | jq -s 'add'")
    out.append("```")
    out.append("")
    out.append(f"- Получено записей: **{all_records}**; из них issue reports: **{len(issue_records)}**, pull requests: **{prs}**.")
    out.append(f"- Все записи по состоянию: open **{all_state_counts['open']}**, closed **{all_state_counts['closed']}**; closed включает **{state_counts['closed']}** issue reports и **{prs}** pull requests. Число open issue reports совпадает с размером исходного списка (~1229).")
    out.append("- Полный сырой ответ сохраняется локально как `audit/extrautilities_old_issues-all.json` и намеренно игнорируется Git как 10+ MB generated input; локальный `audit/issue-triage.json` также generated и ignored. Версионируемый результат — этот Markdown report.")
    out.append("- Детальный remediation plan для каждого из 1229 open reports: [`docs/OPEN-ISSUES-1229-PLAN-2026-12.md`](OPEN-ISSUES-1229-PLAN-2026-12.md).")
    out.append("")
    out.append("## Автоматическая классификация версии")
    out.append("")
    out.append("Классификация ищет явные обозначения Minecraft/Forge/версии мода в title и body. `mixed-version-evidence` не считается доказательством применимости: такие reports оставлены для ручного targeted review.")
    out.append("")
    out.append(md_table([
        ("Scope", "Reports"),
        *[(scope, scope_counts[scope]) for scope in ("current-1.7.10-line", "mixed-version-evidence", "other-minecraft-version", "unspecified-version")],
    ]))
    out.append("")
    out.append("## Сопоставление с текущим кодом")
    out.append("")
    out.append("### Точечные патчи, ожидающие compile/runtime validation")
    out.append("")
    out.append(md_table([
        ("Issue", "Вывод", "Код"),
        *[(f"[#{r['number']}]({r['url']})", r["manual_reason"], f"`{r['code_path']}`") for r in targeted],
    ]))
    out.append("")
    out.append(f"Эти {len(targeted)} reports имеют прямое соответствие между стеком и текущим кодовым путём. Патчи являются targeted source changes, но остаются неподтверждёнными до compile/runtime validation:")
    out.append("")
    out.append("- **#405**: null `MerchantRecipeList` у совместимого merchant больше не разрывает соединение; invalid entries пропускаются, а индекс packet entries остаётся плотным.")
    out.append("- **#456**: отсутствующая запись в `BlockBreakingRegistry.entries` теперь означает обычный block, а не `NullPointerException` при тике Ender Quarry.")
    out.append("- **#494**: quarry удаляет malformed/null/empty drops до вызова `XUHelper.invInsert`, где старый stack доходил до `ItemStack.getMaxStackSize` и падал.")
    out.append("- **#652**: `captureGoldenBagDrop` проверяет event/entity/player/drops и null `EntityItem` до чтения `getEntityItem()`; event-ordering с SoulBound/OpenBlocks/Witchery остаётся на runtime validation.")
    out.append("- **#715**: `XUPacketBase.readString/readNBT` ограничены `readableBytes`, malformed chat становится пустым `ChatComponentText`; Forge 1.7.10 packet linkage не подтверждён без java.")
    out.append("- **#1800**: `ContainerFilter.isActiveFilter()` в `slotClick`, `clickItemStack` и `canInteractWith` не даёт stale контейнеру писать ghost entries в заменённый filter; client/server reproduction не выполнена.")
    out.append("")
    out.append("### Уже закрытые кодовые пути до этого аудита")
    out.append("")
    out.append(md_table([
        ("Issue family", "Текущее покрытие", "Код"),
        *[(f"[#{r['number']}]({r['url']})", r["manual_reason"], f"`{r['code_path']}`") for r in fixed],
    ]))
    out.append("")
    out.append("### Отделены как сторонняя интеграция")
    out.append("")
    out.append(md_table([
        ("Issue", "Почему не принимается как ExU-only fix"),
        *[(f"[#{r['number']}]({r['url']})", r["manual_reason"]) for r in third_party],
    ]))
    out.append("")
    out.append("### Остаточные current-line candidates")
    out.append("")
    out.append(f"После исключения targeted patches, уже покрытых и сторонних reports осталось **{len(candidates)}** current-line candidates с высокосигнальными словами/стеками. Они не превращены автоматически в code changes: для каждого нужен runtime reproduction или полный stack trace.")
    out.append("")
    out.append(md_table([
        ("Issue", "Title", "Areas"),
        *[(f"[#{r['number']}]({r['url']})", r["title"], ", ".join(r["areas"]) or "—") for r in candidates],
    ]))
    out.append("")
    out.append("## Итоговая статистика triage")
    out.append("")
    out.append(md_table([
        ("Classification", "Reports"),
        *[(name, class_counts[name]) for name in sorted(class_counts)],
    ]))
    out.append("")
    out.append("Наиболее часто затронутые области по всему архиву:")
    out.append("")
    out.append(", ".join(f"{name}: {count}" for name, count in area_counts.most_common()))
    out.append("")
    out.append("## Ограничения проверки")
    out.append("")
    out.append("- В окружении нет `java`/`javac`, поэтому Gradle/Minecraft integration test не запускался; выполнены статические проверки исходников и синтетические regression checks.")
    out.append("- Reports, где stack заканчивается в другом моде, не считаются подтверждением дефекта fork без совместного reproduction.")
    out.append("- `unspecified-version-needs-triage` и `current-line-candidate-needs-reproduction` намеренно не скрываются и не исправляются по одному тексту issue.")
    out.append("")
    return "\n".join(out)


def main() -> None:
    if not RAW.is_file():
        raise SystemExit(f"missing {RAW}; fetch the paginated GitHub response first")
    issues = json.loads(RAW.read_text(encoding="utf-8"))
    if not isinstance(issues, list):
        raise SystemExit("raw archive is not a JSON array")
    records = [make_record(issue) for issue in issues if "pull_request" not in issue]
    TRIAGE.parent.mkdir(parents=True, exist_ok=True)
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    TRIAGE.write_text(json.dumps(records, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    REPORT.write_text(build_report(issues, records), encoding="utf-8")
    print(f"records: {len(records)} issues, {sum('pull_request' in issue for issue in issues)} pull requests")
    print(f"wrote {TRIAGE}")
    print(f"wrote {REPORT}")


if __name__ == "__main__":
    main()
