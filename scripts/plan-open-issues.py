#!/usr/bin/env python3
"""Build the complete 1229-link open-issue triage plan and JSON manifest.

The input is the live open issue export; no issue is dropped from the report.
This plan is intentionally explicit: each record carries cause, current-fork
source mapping, proposed resolution, confidence, reproduction requirement and
validation status, so synthetic checks cannot masquerade as runtime fixes.
"""
from __future__ import annotations

import importlib.util
import json
import re
import sys
import zipfile
from collections import Counter
from datetime import date
from pathlib import Path
from typing import Any, Dict, Iterable, Mapping

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "audit" / "extrautilities_old_issues-open.json"
REPORT = ROOT / "docs" / "OPEN-ISSUES-1229-PLAN-2026-12.md"
PLAN_JSON = ROOT / "audit" / "open-issues-plan.json"
JAVA_ROOT = ROOT / "src" / "main" / "java"
OVERLAY_SOURCE = "lib/extrautilities-1.2.12-dev-sources.jar!/"

AUDIT_SCRIPT = Path(__file__).with_name("audit-old-issues.py")
audit_spec = importlib.util.spec_from_file_location("audit_old_issues", AUDIT_SCRIPT)
if audit_spec is None or audit_spec.loader is None:
    raise RuntimeError(f"cannot import audit spec: {AUDIT_SCRIPT}")
audit_module = importlib.util.module_from_spec(audit_spec)
audit_spec.loader.exec_module(audit_module)

MANUAL: Dict[int, Dict[str, str]] = dict(audit_module.MANUAL)

HIGH_SIGNAL_RE = re.compile(
    r"crash|npe|exception|stacktrace|stack trace|disconnect|terminated|"
    r"error|dupe|infinite|corrupt|not working|stuck|stop",
    re.IGNORECASE,
)
EXCEPTION_RE = re.compile(
    r"(?:[\w.$]+\.)*(?:[A-Za-z]+(?:Exception|Error)|StackOverflowError|"
    r"NoSuchMethodError|NoSuchFieldError|ReportedException)"
)
FEATURE_RE = re.compile(
    r"request|suggestion|add |would be nice|idea|wishlist|please add|feature",
    re.IGNORECASE,
)
RESOLVED_RE = re.compile(r"\b(resolved|fixed|works now|closed by|duplicate of)\b", re.IGNORECASE)

# Only source roots and packet classes owned by this fork; third-party mods are
# deliberately excluded from the "current fork" root heuristic.
AREA_PATTERNS = {
    "quarry": re.compile(r"ender ?quarry|quarry block|quarry recipe", re.IGNORECASE),
    "trading-post": re.compile(r"trading post|villager trad", re.IGNORECASE),
    "transfer-nodes": re.compile(
        r"transfer node|item transfer|fluid transfer|item node|fluid node|node upgrade",
        re.IGNORECASE,
    ),
    "fluid-paths": re.compile(
        r"fluid buffer|liquid buffer|infinite water|water buffer|"
        r"liquid handler|liquid consumer",
        re.IGNORECASE,
    ),
    "energy-generators": re.compile(r"generator|power (node|crystal)|rf|energy", re.IGNORECASE),
    "mob-spawning": re.compile(
        r"mob (spawn|spawner)|cursed earth|monster|spawner|spawn egg|"
        r"entity spawner|ghast|turret|ender lily",
        re.IGNORECASE,
    ),
    "player-items": re.compile(
        r"item (in|on|use)|right.?click|gui|packet|sign|sigil|"
        r"division sigil|precision shears|backpack|inventory",
        re.IGNORECASE,
    ),
    "client-rendering": re.compile(
        r"render|texture|model|gui|lag|crash|client|sound|screen",
        re.IGNORECASE,
    ),
    "entities-and-spikes": re.compile(
        r"spike|collector|ghost block|collision|entity collision|drop",
        re.IGNORECASE,
    ),
    "filters-and-inventories": re.compile(
        r"filter|config|ghost|inventory|slot|craft",
        re.IGNORECASE,
    ),
    "crafting-and-config": re.compile(
        r"recipe|craft|config|block registry|invalid block",
        re.IGNORECASE,
    ),
}

AREA_FOCUS: Dict[str, str] = {
    "quarry": "Ender Quarry: harvesting, drops, energy and item transfer",
    "trading-post": "Trading Post: villager packet and trade inventory",
    "transfer-nodes": "Transfer Nodes: item/fluid routing and pipe connections",
    "fluid-paths": "Fluid paths: buffers, infinite water and handlers",
    "energy-generators": "Generators: power node/crystal and RF/MJ handoff",
    "mob-spawning": "Mob spawning: spawners, cursed earth, eggs and entity drops",
    "player-items": "Player items and persistent state: items, GUIs and packets",
    "client-rendering": "Client rendering/GUI/side safety",
    "entities-and-spikes": "Entities, spikes and collectors",
    "filters-and-inventories": "Filters and inventory transfer",
    "crafting-and-config": "Crafting recipes and config gating",
}

SUBSYSTEM_LABELS: Dict[str, str] = {
    "quarry": "Ender Quarry / harvesting",
    "trading-post": "Trading Post / merchant packets",
    "transfer-nodes": "Transfer Nodes / pipes",
    "fluid-paths": "fluid buffers and handlers",
    "energy-generators": "energy generators and RF/MJ handoff",
    "mob-spawning": "mob spawning and protection",
    "player-items": "player items and persistent state",
    "client-rendering": "client rendering / GUI / side safety",
    "entities-and-spikes": "entities, spikes and collectors",
    "filters-and-inventories": "filters and inventory transfer",
    "crafting-and-config": "crafting and config registration",
    "general": "unclassified / needs triage",
}

# Candidate current-fork source files for the main areas. Paths are only used
# when report frames do not already name a narrower class.
AREA_SOURCES: Dict[str, tuple[str, ...]] = {
    "quarry": (
        "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java",
        "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java",
    ),
    "trading-post": (
        "src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java",
        "src/main/java/com/rwtema/extrautils/block/BlockTradingPost.java",
    ),
    "transfer-nodes": (
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNodeInventory.java",
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNode.java",
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeBase.java",
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java",
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeFilter.java",
    ),
    "fluid-paths": (
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBuffer.java",
        "src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBufferRetrieval.java",
    ),
    "energy-generators": (
        "src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java",
    ),
    "mob-spawning": (
        "src/main/java/com/rwtema/extrautils/block/BlockCursedEarth.java",
        "src/main/java/com/rwtema/extrautils/EventHandlerServer.java",
    ),
    "player-items": (
        "src/main/java/com/rwtema/extrautils/item/ItemDivisionSigil.java",
        "src/main/java/com/rwtema/extrautils/item/ItemPrecisionShears.java",
        "lib/extrautilities-1.2.12-dev-sources.jar!/com/rwtema/extrautils/item/ItemWateringCan.java",
    ),
    "client-rendering": (
        "src/main/java/com/rwtema/extrautils/network/GuiHandler.java",
    ),
    "entities-and-spikes": (
        "src/main/java/com/rwtema/extrautils/block/BlockSpike.java",
        "src/main/java/com/rwtema/extrautils/tileentity/endercollector/CollectorHandler.java",
        "src/main/java/com/rwtema/extrautils/tileentity/endercollector/TileEnderCollector.java",
    ),
    "filters-and-inventories": (
        "src/main/java/com/rwtema/extrautils/item/ItemNodeUpgrade.java",
        "src/main/java/com/rwtema/extrautils/gui/ContainerFilter.java",
        "src/main/java/com/rwtema/extrautils/gui/ContainerTransferNode.java",
    ),
    "crafting-and-config": (
        "src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java",
        "src/main/java/com/rwtema/extrautils/crafting/RecipeUnEnchanting.java",
    ),
}

# Only source roots and packet classes owned by this fork; third-party mods are
# deliberately excluded from the "current fork" root heuristic.
PLATFORM_PREFIXES = ("net.minecraft.", "cpw.mods.fml.", "io.netty.", "codechicken.")
EXU_PREFIXES = ("com.rwtema.extrautils.", "com.gamerforea.extrautilities.")
SRC_BASES = ("src/main/java/", "src/client/java/", "src/server/java/")

try:
    with zipfile.ZipFile(ROOT / "lib" / "extrautilities-1.2.12-dev-sources.jar") as jar:
        OVERLAY_NAMES = frozenset(jar.namelist())
except (OSError, zipfile.BadZipFile):
    OVERLAY_NAMES = frozenset()


def body_text(issue: Mapping[str, Any]) -> str:
    return str(issue.get("body") or "")


def signal_text(issue: Mapping[str, Any]) -> str:
    return " ".join(
        str(issue.get(field) or "") for field in ("title", "labels", "comments", "state")
    )


def frames(issue: Mapping[str, Any]) -> list[str]:
    body = body_text(issue)
    found = list(dict.fromkeys(re.findall(r"([a-zA-Z][\w.$]*\.[a-zA-Z_$][\w.$]*\([^\n)]*\))", body)))
    return found[:10]


def first_application_frame(issue: Mapping[str, Any]) -> str:
    """Return the current-fork frame without a lossy `frames[0]` fallback."""
    for frame in frames(issue):
        if frame.startswith(EXU_PREFIXES):
            return frame
    return ""


def scope(issue: Mapping[str, Any]) -> str:
    return audit_module.scope_for(issue)


def scope_label(scope_key: str) -> str:
    return {
        "current-1.7.10-line": "MC 1.7.10 / ExU 1.2.x",
        "mixed-version-evidence": "mixed",
        "other-minecraft-version": "other version",
        "unspecified-version": "unspecified",
    }[scope_key]


def domain_area_for_frame(frame: str) -> str | None:
    """Map an application frame to a subsystem domain for source routing."""
    text = frame.lower()
    if "enderquarry" in text or "tileentityenderquarry" in text or "blockbreakingregistry" in text:
        return "quarry"
    if "tileentitytradingpost" in text or "blocktradingpost" in text or "packetvillager" in text:
        return "trading-post"
    if "transfernode" in text or "pipe" in text:
        return "transfer-nodes"
    if "fluidbuffer" in text or "liquidbuffer" in text:
        return "fluid-paths"
    if "generator" in text or "powernode" in text or "powercrystal" in text:
        return "energy-generators"
    if "spawner" in text or "cursedearth" in text or "spike" in text or "collector" in text:
        return "mob-spawning"
    if "itemdivision" in text or "itemprecision" in text or "itemwateringcan" in text:
        return "player-items"
    if "gui" in text or "packet" in text or "render" in text:
        return "client-rendering"
    if "filter" in text:
        return "filters-and-inventories"
    if "recipe" in text or "config" in text:
        return "crafting-and-config"
    if "entity" in text or "drop" in text or "itemstack" in text:
        return "entities-and-spikes"
    return None


def areas(issue: Mapping[str, Any]) -> list[str]:
    text = signal_text(issue) + " " + body_text(issue)
    found: list[str] = []

    def add(area: str) -> None:
        if area and area not in found:
            found.append(area)

    # Application frames are the most specific routing signal available before
    # reproduction; textual matches remain only as evidence-level fallbacks.
    for frame in frames(issue):
        add(domain_area_for_frame(frame))
    for area, pattern in AREA_PATTERNS.items():
        if pattern.search(text):
            add(area)
    return found or ["general"]


def focus_for(issue_areas: Iterable[str]) -> str:
    labels = [AREA_FOCUS[area] for area in issue_areas if area in AREA_FOCUS]
    return "; ".join(labels) if labels else "current fork implementation"


def exception_summary(issue: Mapping[str, Any]) -> str:
    body = body_text(issue)
    match = EXCEPTION_RE.search(body)
    if match:
        return match.group(0)
    for line in body.splitlines():
        if re.search(r"crash|disconnect|lag|dupe|not working|stuck", line, re.IGNORECASE):
            return re.sub(r"\s+", " ", line).strip()[:180]
    return "no explicit exception or failure signature"


def _looks_like_method(part: str) -> bool:
    return part[:1].islower() or part.startswith(("func_", "field_", "funcM"))


def class_candidates(frame: str) -> list[str]:
    """Convert an application frame to candidate `.java` relative paths."""
    raw = frame.split("(", 1)[0]
    parts = [part for part in raw.split(".") if part]
    while parts and _looks_like_method(parts[-1]):
        parts.pop()
    if not parts:
        return []
    if len(parts) < 2:
        # Bare class names in deobfuscated stack lines carry no package, so
        # they cannot be routed to a source root honestly.
        return []
    candidates = ["/".join(parts) + ".java"]
    if "$" in parts[-1]:
        outer = parts[-1].split("$", 1)[0]
        if outer:
            candidates.append("/".join(parts[:-1] + [outer]) + ".java")
    return candidates


def source_path_for_frame(frame: str) -> str | None:
    """Resolve a frame to a current-fork source path or an overlay source path."""
    candidates = class_candidates(frame)
    if not candidates:
        return None
    if frame.startswith(EXU_PREFIXES):
        for rel in candidates:
            for base in SRC_BASES:
                if (ROOT / base / rel).is_file():
                    return base + rel
        for rel in candidates:
            if rel in OVERLAY_NAMES:
                return OVERLAY_SOURCE + rel
        basename = candidates[0].rsplit("/", 1)[-1]
        for name in sorted(OVERLAY_NAMES):
            if name.endswith("/" + basename):
                return OVERLAY_SOURCE + name
        return "src/main/java/" + candidates[0]
    return "third-party/" + candidates[0]


def source_paths(issue: Mapping[str, Any], issue_areas: list[str], manual: Mapping[str, str]) -> list[str]:
    result: list[str] = []

    def add(path: str | None) -> None:
        if path and path not in result:
            result.append(path)

    add(manual.get("code") or None)
    frame_paths = [path for path in (source_path_for_frame(frame) for frame in frames(issue)) if path]
    exu_frame_paths = [path for path in frame_paths if not path.startswith("third-party/")]
    ext_frame_paths = [path for path in frame_paths if path.startswith("third-party/")]
    if exu_frame_paths:
        add(exu_frame_paths[0])
    elif ext_frame_paths:
        add(ext_frame_paths[0])
    for area in issue_areas:
        for path in AREA_SOURCES.get(area, ()):
            add(path)
    if not result:
        add("unresolved: no current-fork source path justified by report")
    return result


def manual_plan(number: int, manual: Mapping[str, str]) -> tuple[str, str]:
    classification = manual["classification"]
    reason = manual.get("reason", "")
    if classification == "already-fixed":
        return "already-covered", f"Не добавлять новый workaround: проверить указанный current-fork путь регрессионным тестом и закрыть только после compile/runtime validation. {reason}"
    if classification == "third-party-integration":
        return "third-party-boundary", f"Собрать минимальный pack с указанным модом и отделить первый failing owner. Менять ExU только на границе malformed input; иначе передать upstream. {reason}"
    if classification == "other-minecraft-version":
        return "out-of-scope-version", f"Не переносить автоматически в этот 1.7.10 fork: это другая линия Minecraft/Extra Utilities. Для port request сначала нужна отдельная reproduction на v1.2.x. {reason}"
    if classification == "targeted-patch-needs-validation":
        return "targeted-patch-validation", f"Проверить уже подготовленный targeted source change compile/runtime тестом и добавить regression case. {reason}"
    if classification == "version-gate":
        return "version-gate", f"Не менять код по старому/сомнительному бинарному контексту. Сначала собрать текущий v1.2.x artifact и подтвердить, что тот же failure существует; затем patch только соответствующего source path. {reason}"
    return classification, reason or "Сохранить report в очереди ручного triage и не объявлять автоматический вывод исправлением."


def resolution_for(
    disposition: str,
    issue: Mapping[str, Any],
    issue_areas: list[str],
    root: str,
    path_list: list[str],
) -> str:
    focus = focus_for(issue_areas)
    if disposition == "out-of-scope-version":
        return "Не менять этот 1.7.10 fork по этому report: запросить подтверждение на ExU 1.2.x/MC 1.7.10; для другой версии нужен отдельный port/reproduction."
    if disposition == "version-gate-then-reproduce":
        return f"Сначала вернуться к конкретной 1.7.10/ExU 1.2.x версии и minimal reproduction; если failure подтверждается, менять только {focus}: {root or 'нужен текущий ExU frame'}"
    if disposition == "version-gate":
        return f"Не менять 1.2.x/1.7.10 код, пока report не подтверждён на текущей версии; затем рассмотреть {focus}."
    if disposition == "request-reproduction-details":
        return f"Запросить MC/Forge/ExU версии, minimal reproduction, expected/actual result и первый ExU frame; до этого не писать speculative patch для {focus}."
    if disposition == "mixed-version-reproduction":
        return f"Разделить отчёты по 1.7.10 и другим версиям и минимизировать каждый отдельно; patch только после reproduction на текущей линии для {focus}."
    if disposition == "current-code-reproduction-and-patch":
        return f"Собрать минимальный 1.7.10 fixture для {focus}, воспроизвести failure, затем точечно patch по причине и добавить regression check."
    if disposition == "current-code-review":
        return f"Сначала review текущего ExU кода в {focus}; patch только после reproduction или однозначного unsafe path."
    if disposition == "feature-or-design-review":
        return f"Решить сначала, нужен ли feature в текущем fork; если да — design review по {focus}, затем acceptance criteria и реализация."
    if disposition == "already-covered":
        return f"Проверить существующий current-fork guard/fix в {focus} regression-тестом; не дублировать workaround."
    if disposition == "third-party-boundary-reproduction":
        return f"Собрать минимальный pack и сначала локализовать первый failing owner на границе {focus}; ExU менять только если report показывает malformed ExU input."
    if disposition == "verify-self-resolved":
        return f"Воспроизвести исходный failure на текущем fork; если не воспроизводится — закрыть с evidence, иначе вернуть в reproduction queue для {focus}."
    return disposition


def cause_for(
    issue: Mapping[str, Any],
    issue_scope: str,
    disposition: str,
    root: str,
    issue_areas: list[str],
    manual: Mapping[str, str],
) -> str:
    if manual.get("reason"):
        return manual["reason"]
    body = body_text(issue)
    if issue_scope == "other-minecraft-version":
        return "The report is bound to another Minecraft/Extra Utilities version; it is not direct evidence against this current source line."
    if disposition == "out-of-scope-version":
        return "Report version points outside the maintained 1.7.10 fork line; changing this fork would be speculative."
    if root:
        return f"Предполагаемая точка отказа: `{root}`. Требуется reproduction на MC 1.7.10, чтобы отделить причину от version/integration effects."
    if frames(issue):
        return f"Stack содержит не-current ExU application frame (`{frames(issue)[0]}`); сначала нужен minimal reproduction и проверка версии."
    if not body.strip():
        return "Report has no actionable body text; the failure and expected behavior are unknown."
    if len(body.strip()) < 160:
        return f"Only {len(body.strip())} body characters are available; the failure location and reproduction steps are unknown."
    if disposition == "version-gate-then-reproduce":
        return "The report has concrete failure evidence, but no current-line reproduction exists yet; version or integration differences may own the failure."
    if disposition == "request-reproduction-details":
        return "The report describes a possible problem but lacks the version, reproduction, expected/actual result or first ExU frame needed for a cause."
    if disposition == "feature-or-design-review":
        return "The report asks for a feature/design change rather than establishing a current-line defect; acceptance criteria come before a cause."
    if disposition == "mixed-version-reproduction":
        return "Evidence mixes Minecraft/Extra Utilities versions; each version needs separate reproduction before a cause can be assigned."
    if disposition == "third-party-boundary-reproduction":
        return "The reported failure likely begins at a third-party mod boundary; the first failing owner must be identified before changing ExU."
    if disposition == "verify-self-resolved":
        return "The archived report claims a resolution; the current fork still needs reproduction to confirm it remains fixed or regressed."
    if disposition == "current-code-reproduction-and-patch":
        return f"Симптом/stack указывает на {root or ', '.join(issue_areas[:2]) or 'текущий ExU код'}; причина правдоподобно здесь, но без reproduction это рабочая гипотеза, а не подтверждение."
    if disposition == "current-code-review":
        return "Report привязан к текущей линии, но stack/шагов недостаточно для причинной гипотезы; нужен review кода по области."
    return "Причина не установлена из архивного текста; сохранить в очереди triage."


def validation_for(
    disposition: str,
    issue: Mapping[str, Any],
    path_list: list[str],
    root: str,
) -> Dict[str, Any]:
    blocker = "java and javac are unavailable in this sandbox"
    performed = "static source inspection and synthetic state checks only"
    not_run = {
        "status": "not-run",
        "required": "client and server compile; minimal Forge 1.7.10 runtime reproduction; issue-specific regression/acceptance test",
        "performed": performed,
        "blocker": blocker,
    }
    if disposition == "out-of-scope-version":
        return {
            "status": "not-applicable-to-current-bug-fix",
            "required": "separate port request and reproduction on the owning line",
            "performed": "archived report and version classification only",
            "blocker": "current fork targets MC 1.7.10 / ExU 1.2.x only",
        }
    if disposition == "feature-or-design-review":
        return {
            "status": "blocked-before-runtime",
            "required": "feature acceptance criteria; if accepted, client/server compile and gameplay acceptance test",
            "performed": performed,
            "blocker": "feature contract is undefined; java and javac are unavailable in this sandbox",
        }
    if disposition == "request-reproduction-details":
        return {
            "status": "blocked-before-runtime",
            "required": "author/community reproduction data (MC/Forge/ExU versions, steps, expected/actual, first ExU frame)",
            "performed": "archived report classification only",
            "blocker": "reproduction inputs are missing; java and javac are unavailable in this sandbox",
        }
    if disposition == "version-gate":
        return {
            "status": "blocked-before-runtime",
            "required": "current v1.2.x artifact build and failure confirmation",
            "performed": "archived report and version classification only",
            "blocker": "java and javac are unavailable in this sandbox",
        }
    if disposition == "version-gate-then-reproduce":
        return {
            "status": "blocked-before-runtime",
            "required": "version confirmation and minimal 1.7.10 reproduction before any patch",
            "performed": "archived report and version classification only",
            "blocker": "java and javac are unavailable in this sandbox",
        }
    if disposition == "mixed-version-reproduction":
        return {
            "status": "blocked-before-runtime",
            "required": "split reproduction per version, then client/server compile and runtime regression",
            "performed": "archived report and version classification only",
            "blocker": "java and javac are unavailable in this sandbox",
        }
    if disposition == "third-party-boundary-reproduction":
        return {
            "status": "blocked-before-runtime",
            "required": "minimal reproduction pack identifying the first failing owner; compile only if an ExU boundary patch is justified",
            "performed": "archived report and version classification only",
            "blocker": "java and javac are unavailable in this sandbox",
        }
    if disposition == "targeted-patch-validation":
        return {
            "status": "not-run",
            "required": "compile the guarded path; minimal 1.7.10 reproduction of the archived failure; issue-specific regression test",
            "performed": performed,
            "blocker": blocker,
        }
    if disposition == "already-covered":
        return {
            "status": "not-run",
            "required": "compile the existing guard/fix path; 1.7.10 reproduction confirming the report no longer occurs; regression coverage for the guard",
            "performed": performed,
            "blocker": blocker,
        }
    if disposition == "verify-self-resolved":
        return {
            "status": "not-run",
            "required": "attempt reproduction of the archived failure on the current fork; close with evidence if unreproducible",
            "performed": performed,
            "blocker": blocker,
        }
    if disposition == "current-code-reproduction-and-patch":
        return {
            "status": "not-run",
            "required": "compile the touched paths; minimal 1.7.10 reproduction; issue-specific regression test proving the fix",
            "performed": performed,
            "blocker": blocker,
        }
    return {
        "status": "not-run",
        "required": "code review against the reported failure; reproduction before any patch",
        "performed": performed,
        "blocker": blocker,
    }


def confidence_for(
    disposition: str,
    root: str,
    manual: Mapping[str, str],
    issue_scope: str,
    body: str,
) -> str:
    if manual.get("reason") or disposition == "out-of-scope-version":
        return "high"
    if disposition in {"request-reproduction-details", "feature-or-design-review"}:
        return "low"
    if not root and disposition in {"version-gate", "version-gate-then-reproduce", "mixed-version-reproduction"}:
        return "low"
    return "medium"


def make_record(issue: Mapping[str, Any]) -> Dict[str, Any]:
    number = int(issue["number"])
    title = str(issue["title"]).strip()
    url = str(issue.get("html_url") or issue.get("url") or "")
    body = body_text(issue)
    issue_scope = scope(issue)
    issue_areas = areas(issue)
    manual = MANUAL.get(number, {})
    root = first_application_frame(issue)
    has_exu_stack = bool(re.search(r"com\.rwtema\.extrautils", body))
    external_root = bool(root) and not root.startswith(EXU_PREFIXES)
    short = len(body.strip()) < 160 and not frames(issue)
    signal = bool(
        HIGH_SIGNAL_RE.search(body + " " + signal_text(issue))
        or any("bug" in str(label).lower() for label in issue.get("labels", []))
    )
    feature = bool(FEATURE_RE.search(title) or FEATURE_RE.search(body))
    feature_title = bool(FEATURE_RE.search(title))
    resolved = bool(RESOLVED_RE.search(body)) and not signal

    if number in MANUAL:
        disposition, plan = manual_plan(number, manual)
    elif issue_scope == "other-minecraft-version":
        disposition, plan = "out-of-scope-version", "Не переносить автоматически в этот 1.7.10 fork: это другая линия Minecraft/Extra Utilities."
    elif resolved:
        disposition, plan = "verify-self-resolved", resolution_for("verify-self-resolved", issue, issue_areas, root, [])
    elif feature and feature_title:
        disposition, plan = "feature-or-design-review", resolution_for("feature-or-design-review", issue, issue_areas, root, [])
    elif external_root and not has_exu_stack:
        disposition, plan = "third-party-boundary-reproduction", resolution_for("third-party-boundary-reproduction", issue, issue_areas, root, [])
    elif short:
        disposition, plan = "request-reproduction-details", resolution_for("request-reproduction-details", issue, issue_areas, root, [])
    elif issue_scope == "unspecified-version":
        disposition = "version-gate-then-reproduce" if signal else "version-gate"
        plan = resolution_for(disposition, issue, issue_areas, root, [])
    elif issue_scope == "mixed-version-evidence":
        disposition, plan = "mixed-version-reproduction", resolution_for("mixed-version-reproduction", issue, issue_areas, root, [])
    elif signal or has_exu_stack:
        disposition, plan = "current-code-reproduction-and-patch", resolution_for("current-code-reproduction-and-patch", issue, issue_areas, root, [])
    else:
        disposition, plan = "current-code-review", resolution_for("current-code-review", issue, issue_areas, root, [])

    paths = source_paths(issue, issue_areas, manual)
    # A missing explicit root is not proof that the failure is external; only an
    # external root plus no ExU stack justifies the third-party boundary call.
    applicable = (
        issue_scope == "current-1.7.10-line" and disposition != "out-of-scope-version"
    ) or (
        manual.get("classification")
        in {"targeted-patch-needs-validation", "already-fixed", "third-party-integration", "version-gate"}
        and issue_scope != "other-minecraft-version"
    )
    if issue_scope == "current-1.7.10-line" and disposition != "out-of-scope-version":
        applicability_reason = "explicit current-line evidence"
    elif applicable:
        applicability_reason = "current-fork source review mapped a candidate path, but report version evidence is incomplete"
    elif issue_scope == "other-minecraft-version":
        applicability_reason = "explicit other Minecraft/ExU line; current fork is not the owner"
    elif disposition in {"version-gate", "version-gate-then-reproduce", "mixed-version-reproduction"}:
        applicability_reason = "version evidence incomplete; gate before any current-line change"
    elif disposition == "feature-or-design-review":
        applicability_reason = "requirement/design decision, not a current-line defect"
    else:
        applicability_reason = "current fork has no owner for this report as written"

    needs_reproduction = disposition not in {"out-of-scope-version", "feature-or-design-review"}
    if needs_reproduction:
        reproduction_scope = "MC 1.7.10 + current ExU 1.2.x minimal fixture, with the reported integration if relevant"
    elif disposition == "feature-or-design-review":
        reproduction_scope = "acceptance criteria first; no runtime fixture until the contract is defined"
    else:
        reproduction_scope = "not-applicable-to-current-bug-fix"

    if root:
        evidence = f"first application frame: `{root}`"
    elif not body.strip():
        evidence = "body is empty"
    elif len(body.strip()) < 160:
        evidence = f"short body ({len(body.strip())} chars), no usable stack"
    elif has_exu_stack:
        evidence = f"ExU stack present; body {len(body)} chars"
    else:
        evidence = f"body {len(body)} chars; no ExU frame found"

    validation = validation_for(disposition, issue, paths, root)
    confidence = confidence_for(disposition, root, manual, issue_scope, body)
    cause = cause_for(issue, issue_scope, disposition, root, issue_areas, manual)

    return {
        "number": number,
        "title": title,
        "url": url,
        "scope": issue_scope,
        "scope_label": scope_label(issue_scope),
        "disposition": disposition,
        "subsystems": [SUBSYSTEM_LABELS.get(area, area) for area in issue_areas],
        "areas": issue_areas,
        "cause": cause,
        "source_paths": paths,
        "proposed_resolution": plan,
        "confidence": confidence,
        "needs_reproduction": needs_reproduction,
        "reproduction_scope": reproduction_scope,
        "validation": validation,
        "applicable_to_current_line": applicable,
        "applicability_reason": applicability_reason,
        "evidence": evidence,
        "first_application_frame": root,
    }


def cell(value: object) -> str:
    return re.sub(r"\s+", " ", str(value)).strip().replace("|", "\\|")


def md_table(headers: list[str], rows: Iterable[tuple[object, ...]]) -> list[str]:
    return [
        "| " + " | ".join(headers) + " |",
        "|" + "|".join("---" for _ in headers) + "|",
        *["| " + " | ".join(cell(value) for value in row) + " |" for row in rows],
    ]


def reproduction_text(record: Mapping[str, Any]) -> str:
    return str(record["reproduction_scope"])


def validation_text(validation: Mapping[str, Any]) -> str:
    parts = [str(validation["status"])]
    if validation.get("required"):
        parts.append(f"required: {validation['required']}")
    if validation.get("blocker"):
        parts.append(f"blocker: {validation['blocker']}")
    return "; ".join(parts)


def build_report(issues: list[Mapping[str, Any]], records: list[Dict[str, Any]]) -> str:
    counts = Counter(record["disposition"] for record in records)
    scopes = Counter(record["scope"] for record in records)
    area_counts = Counter(area for record in records for area in record["areas"])
    applicable = sum(bool(record["applicable_to_current_line"]) for record in records)
    needs_rep = sum(bool(record["needs_reproduction"]) for record in records)
    conf = Counter(record["confidence"] for record in records)
    generated = date.today().isoformat()

    out: list[str] = [
        "# План решения всех 1229 открытых issue reports Extra Utilities",
        "",
        f"Дата генерации: **{generated}**. Ветка: `arena/37828ce3-extra-utilities-2`. "
        "Целевая линия: Minecraft 1.7.10 / Extra Utilities 1.2.x. "
        f"Источник: `{RAW.relative_to(ROOT)}` ({len(issues)} записей).",
        "",
        "Это воспроизводимый per-issue triage: **каждый record несёт `cause`, `subsystems`, "
        "`source_paths`, `proposed_resolution`, `confidence`, `needs_reproduction` и `validation`** "
        "(те же поля — в `audit/open-issues-plan.json`). "
        "`proposed_resolution` отвечает, что я делал бы именно в этом fork; "
        "`validation.status` не маскирует source inspection под runtime proof.",
        "",
        "## Итог",
        "",
    ]
    out += md_table(
        ["Disposition", "Count"],
        [(disposition, counts[disposition]) for disposition in sorted(counts, key=lambda key: (-counts[key], key))],
    )
    out += [""] + md_table(
        ["Scope", "Count"],
        [(scope_key, scopes[scope_key]) for scope_key in sorted(scopes, key=lambda key: (-scopes[key], key))],
    )
    out += [
        "",
        "## Легенда",
        "",
    ]
    out += md_table(
        ["Disposition", "Meaning", "Immediate next step"],
        [
            ("out-of-scope-version", "The report is bound to another Minecraft/Extra Utilities version.", "Do not port automatically; request reproduction on the owning version or file a separate port request."),
            ("version-gate-then-reproduce", "Concrete failure evidence exists, but current-line reproduction is missing.", "Confirm the 1.7.10 / ExU 1.2.x version and reproduce before any patch."),
            ("version-gate", "The report lacks enough version/context evidence.", "Request versions, reproduction, expected/actual result and first ExU frame."),
            ("request-reproduction-details", "The report body is too thin to identify a failure.", "Ask for versions, steps, expected/actual result and stack/frame."),
            ("mixed-version-evidence", "The report mixes versions or integrations.", "Split the reports by version and reproduce each separately."),
            ("current-code-reproduction-and-patch", "The report plausibly targets this fork.", "Reproduce on a minimal 1.7.10 fixture, patch the cause, add a regression test."),
            ("current-code-review", "The report is current-line but lacks failure evidence.", "Review the current ExU code path first; patch only after reproduction or an obviously unsafe path."),
            ("feature-or-design-review", "The report requests a feature/design change.", "Decide whether the feature belongs in this fork; then define acceptance criteria."),
            ("targeted-patch-validation", "A narrow source change/guard is already prepared in this fork.", "Compile it, reproduce the archived failure and add a regression case before calling it fixed."),
            ("already-fixed", "The current fork already contains a guard/fix for this report.", "Verify the existing guard with a regression test and close only after compile/runtime validation."),
            ("third-party-boundary-reproduction", "The failure may begin in another mod.", "Build a minimal pack and identify the first failing owner before changing ExU."),
            ("third-party-integration", "The report depends on a specific third-party mod.", "Reproduce with that mod; change ExU only if it mishandles malformed third-party input."),
            ("verify-self-resolved", "The archived report claims a resolution.", "Attempt reproduction; close with evidence if unreproducible, otherwise reopen the cause analysis."),
        ],
    )
    out += [
        "",
        f"- Current-line action is plausible for **{applicable}** records; runtime reproduction is still required for **{needs_rep}** records.",
        f"- Confidence: high **{conf['high']}**, medium **{conf['medium']}**, low **{conf['low']}**. High confidence does not mean runtime validated.",
        "- Sandbox limitation: `java`/`javac` are unavailable, so compile and Minecraft/Forge runtime validation remain explicitly pending.",
        "",
        "Areas found in the evidence (heuristic routing only; the per-issue cause and resolution are authoritative for this plan):",
        "",
        ", ".join(f"`{area}` {area_counts[area]}" for area, _ in area_counts.most_common()),
        "",
        "## Targeted source changes in this fork",
        "",
        "The following reports have narrow source changes or source guards prepared, but none is called a confirmed fix until the validation object is satisfied:",
        "",
    ]
    targeted = [record for record in records if MANUAL.get(record["number"], {}).get("classification") == "targeted-patch-needs-validation"]
    out += md_table(
        ["Issue", "Cause / source", "Required validation"],
        [
            (
                f"[#{record['number']}]({record['url']})",
                f"{record['cause']} — " + ", ".join(f"`{path}`" for path in record["source_paths"]),
                validation_text(record["validation"]),
            )
            for record in sorted(targeted, key=lambda record: record["number"])
        ],
    )
    out += [
        "",
        "## Все открытые reports",
        "",
        "В таблицах ниже находятся все 1229 open issue links. Группа — только способ "
        "навигации; каждая строка содержит индивидуальный resolution, даже когда решение "
        "состоит в version gate, third-party boundary или запросе evidence.",
        "",
    ]
    for key, group_records in sorted(
        {
            key: [record for record in records if record["disposition"] == key]
            for key in counts
        }.items(),
        key=lambda item: (-len(item[1]), item[0]),
    ):
        out.append(f"### {key} ({len(group_records)})")
        out.append("")
        out += md_table(
            ["Issue", "Scope", "Applicable", "Subsystem", "Cause", "Source paths", "Proposed resolution", "Confidence", "Reproduction", "Validation"],
            [
                (
                    f"[#{record['number']}]({record['url']}) {record['title']}",
                    record["scope_label"],
                    f"{record['applicable_to_current_line']}; {record['applicability_reason']}",
                    ", ".join(record["subsystems"]) or "unresolved",
                    record["cause"],
                    ", ".join(f"`{path}`" for path in record["source_paths"]),
                    record["proposed_resolution"],
                    record["confidence"],
                    f"{record['needs_reproduction']}; {reproduction_text(record)}",
                    validation_text(record["validation"]),
                )
                for record in sorted(group_records, key=lambda record: record["number"])
            ],
        )
        out.append("")
    out += [
        "## Ограничения",
        "",
        "- Архивные issue reports — исторические данные; closed reports не являются доказательством текущего состояния кода.",
        "- Sandbox не содержит `java`/`javac`: compile и Minecraft/Forge runtime-валидация не выполнены и явно помечены в validation-полях.",
        "- Сырые open-issue JSON и нормализованный `audit/open-issues-plan.json` ignored через `.gitignore`; воспроизводятся из GitHub API и `scripts/plan-open-issues.py`.",
        "",
    ]
    return "\n".join(out)


def main() -> int:
    if not RAW.is_file():
        print(f"missing {RAW.relative_to(ROOT)}; run the gh API export first", file=sys.stderr)
        return 2
    with RAW.open(encoding="utf-8") as handle:
        issues = json.load(handle)
    if not isinstance(issues, list):
        print("open issue export must be a JSON list", file=sys.stderr)
        return 2
    records = [make_record(issue) for issue in issues]
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text(build_report(issues, records), encoding="utf-8")
    PLAN_JSON.parent.mkdir(parents=True, exist_ok=True)
    PLAN_JSON.write_text(json.dumps(records, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"wrote {REPORT.relative_to(ROOT)} with {len(records)} records")
    print(f"wrote {PLAN_JSON.relative_to(ROOT)} with {len(records)} records")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
