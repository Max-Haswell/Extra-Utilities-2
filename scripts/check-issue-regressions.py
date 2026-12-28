#!/usr/bin/env python3
"""Static/synthetic checks for the targeted patches and regenerated triage.

These checks do NOT replace compile, Forge linkage or runtime reproduction:
java/javac are unavailable in this sandbox. They only verify that the guarded
source paths and the generated 1229-plan remain structurally present, so a
workspace rebuild cannot silently lose the targeted changes.
"""
from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def require(source_path: Path, needle: str, description: str) -> None:
    source = source_path.read_text(encoding="utf-8").replace("\r\n", "\n")
    if needle not in source:
        raise AssertionError(f"missing {description} in {source_path}")


def trade_packet_count(item_kind: object, stock: object, amount: object) -> int | None:
    if item_kind is None or stock is None or amount is None:
        return None
    return max(0, min(int(stock), int(amount)))


def registry_flag(name: str, known_blocks: dict[str, object]) -> str:
    return "unknown" if name not in known_blocks else "known"


def valid_drop(stack: object) -> bool:
    return stack is not None and getattr(stack, "stackSize", 0) > 0


def filter_write_allowed(item_kind: str, is_filter: bool) -> bool:
    return not (is_filter and item_kind == "number_key")


def bounded_payload(declared_length: int, readable_bytes: int) -> int:
    return min(declared_length, readable_bytes)


def main() -> int:
    paths = {
        "trading post": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java",
        "block registry": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java",
        "quarry drops": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java",
        "golden bag drops": ROOT / "src/main/java/com/rwtema/extrautils/EventHandlerServer.java",
        "filter container": ROOT / "src/main/java/com/rwtema/extrautils/gui/ContainerFilter.java",
        "packet base": ROOT / "src/main/java/com/rwtema/extrautils/network/XUPacketBase.java",
        "magical wood recipe": ROOT / "src/main/java/com/rwtema/extrautils/crafting/RecipeMagicalWood.java",
        "filing cabinet": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/TileEntityFilingCabinet.java",
        "portal link": ROOT / "src/main/java/com/rwtema/extrautils/block/BlockPortal.java",
        "tinkers lang": ROOT / "src/main/resources/assets/extrautils/lang/en_US.lang",
        "deep dark chunks": ROOT / "src/main/java/com/rwtema/extrautils/worldgen/Underdark/ChunkProviderUnderdark.java",
        "player fake helper": ROOT / "src/main/java/com/rwtema/extrautils/helper/XUHelper.java",
        "drum sync": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/TileEntityDrum.java",
        "ender constructor gui": ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderconstructor/DynamicContainerEnderConstructor.java",
        "activation ritual": ROOT / "src/main/java/com/rwtema/extrautils/ActivationRitual.java",
        "soul item": ROOT / "src/main/java/com/rwtema/extrautils/item/ItemSoul.java",
        "mod entry": ROOT / "src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java",
        "trading post block": ROOT / "src/main/java/com/rwtema/extrautils/block/BlockTradingPost.java",
        "law sword": ROOT / "src/main/java/com/rwtema/extrautils/item/ItemLawSword.java",
    }
    require(paths["trading post"], "if (recipes == null)", "null merchant recipe guard")
    require(paths["block registry"], "value != null && value.blackList", "null registry map guard")
    require(
        paths["quarry drops"],
        "if (item == null || item.getItem() == null || item.stackSize <= 0 || XUHelper.invInsert(inv, item, Facing.oppositeSide[i]) == null)",
        "malformed quarry drop guard",
    )
    require(
        paths["golden bag drops"],
        "event != null && event.entity != null && event.entityPlayer != null && event.drops != null",
        "null player-drop event guard",
    )
    require(paths["golden bag drops"], "drop == null ? null : drop.getEntityItem()", "null EntityItem guard")
    require(paths["filter container"], "private boolean isActiveFilter()", "active filter identity guard")
    require(paths["filter container"], "if (!this.isActiveFilter())\n\t\t\treturn null;", "stale slotClick guard")
    require(paths["filter container"], "if (!this.isActiveFilter())\n\t\t\treturn item;", "stale clickItemStack guard")
    require(paths["filter container"], "return this.isActiveFilter();\n\t\t// TODO gamerforEA code end", "active canInteractWith guard")
    require(
        paths["packet base"],
        "int length = Math.min(data.readUnsignedShort(), data.readableBytes());",
        "bounded readString length",
    )
    require(paths["packet base"], "if(length > data.readableBytes())", "readNBT readableBytes bound")
    require(paths["packet base"], 'new ChatComponentText("")', "malformed chat component fallback")
    require(paths["packet base"], "Serializer.func_150696_a(chatComponent)", "canonical chat serializer name")
    require(
        paths["packet base"],
        "public abstract void readData(EntityPlayer var1, ByteBuf var2);",
        "overlay-compatible readData signature",
    )
    require(paths["packet base"], "public ItemStack readItemStack(ByteBuf data)", "overlay item stack reader")
    require(paths["packet base"], "public void writeString(ByteBuf data, String string)", "instance writeString")
    packet_source = paths["packet base"].read_text(encoding="utf-8")
    for wrong_api in ("toFMLProxyPacket", "wrapPacketBuffer", "handleClientSide", "handleServerSide"):
        assert wrong_api not in packet_source, (
            f"XUPacketBase must match the 1.2.12 overlay packet API; found {wrong_api}"
        )
    require(
        paths["magical wood recipe"],
        "if(short1 < 0 || short1 >= Enchantment.enchantmentsList.length || Enchantment.enchantmentsList[short1] == null)",
        "enchantment id range/null guard",
    )
    require(
        paths["magical wood recipe"],
        "package com.rwtema.extrautils.crafting;",
        "magical wood recipe src shadow",
    )
    require(
        paths["filing cabinet"],
        "if (element == b[j])",
        "issue #481 ore-dict intersection compares against array b",
    )
    require(
        paths["portal link"],
        "private static final String ENTRY_PORTAL_TAG = \"xuEntryPortal\";",
        "issue #567 entry portal tag",
    )
    require(
        paths["portal link"],
        "restoreEntryPortal(thePlayer);",
        "issue #567 entry portal restore before return transfer",
    )
    require(
        paths["tinkers lang"],
        "material.bedrockium=Bedrockium",
        "issue #791 stripped TConstruct material alias",
    )
    require(
        paths["tinkers lang"],
        "material.extrautils.bedrockium=Bedrockium",
        "original material.extrautils key preserved",
    )
    require(
        paths["tinkers lang"],
        "same ore dictionary entry",
        "issue #836 filing cabinet documentation matches ore-dict behaviour",
    )
    deep_dark_source = paths["deep dark chunks"].read_text(encoding="utf-8")
    assert deep_dark_source.count("(x * 16 + z) * 256 + y") == 3, (
        "issue #790 requires stride 256 in all three base_array accesses"
    )
    assert "(x * 16 + z) * 128 + y" not in deep_dark_source, (
        "issue #790: stride 128 must not remain in ChunkProviderUnderdark"
    )
    require(
        paths["player fake helper"],
        "player instanceof EntityPlayerMP && !(player instanceof FakePlayer)",
        "issue #1368 subclass players accepted as real",
    )
    require(
        paths["player fake helper"],
        "if(player instanceof FakePlayer) {",
        "issue #1368 Forge FakePlayer still rejected on the EntityPlayerMP overload",
    )
    require(
        paths["drum sync"],
        "// issue #411: sync partial fills immediately",
        "issue #411 fill sync",
    )
    require(
        paths["drum sync"],
        "if(t.amount > 0) {",
        "issue #411 drain sync",
    )
    require(
        paths["law sword"],
        "registerIcon(\"extrautils:lawSword\")",
        "law sword registers its atlas icon",
    )
    require(
        ROOT / "src/main/java/com/rwtema/extrautils/item/ItemNodeUpgrade.java",
        "if (temp == null)",
        "ItemNodeUpgrade tooltip skips null ItemStack loaded from NBT",
    )
    require(
        ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java",
        "ItemStack loaded = ItemStack.loadItemStackFromNBT(t);\n\t\t\tif (loaded != null)",
        "TileEntityEnderQuarry skips null ItemStack loaded from NBT",
    )
    law_icon = ROOT / "src/main/resources/assets/extrautils/textures/items/lawSword.png"
    icon_bytes = law_icon.read_bytes()
    assert icon_bytes[:8] == b"\x89PNG\r\n\x1a\n", "lawSword.png must be a PNG"
    assert len(icon_bytes) > 100, "lawSword.png must contain a real image"
    webmap_icon = ROOT / "src/main/resources/assets/minecraft/textures/blocks/planks.png"
    webmap_bytes = webmap_icon.read_bytes()
    assert webmap_bytes[:8] == b"\x89PNG\r\n\x1a\n", "planks.png web-map placeholder must be a PNG"
    assert len(webmap_bytes) > 100, "planks.png web-map placeholder must contain a real image"
    # Локализация: ru_RU.lang обязана покрывать ровно весь набор ключей en_US,
    # а вся документация (.documentation) — быть на русском.
    en_lang = (ROOT / "src/main/resources/assets/extrautils/lang/en_US.lang").read_text(encoding="utf-8")
    ru_lang = (ROOT / "src/main/resources/assets/extrautils/lang/ru_RU.lang").read_text(encoding="utf-8")

    def lang_keys(text):
        return {
            line.split("=", 1)[0]: line.split("=", 1)[1]
            for line in text.splitlines()
            if line and not line.startswith("#") and "=" in line
        }

    en_map = lang_keys(en_lang)
    ru_map = lang_keys(ru_lang)
    assert set(en_map) == set(ru_map), "ru_RU.lang must cover exactly the en_US key set"
    for key, value in ru_map.items():
        if ".documentation" in key:
            assert any("\u0400" <= ch <= "\u04FF" for ch in value), f"{key} documentation must be in Russian"
    require(
        paths["trading post block"],
        'registerIcon("planks_oak")',
        "trading post bottom face uses the existing vanilla oak planks sprite",
    )
    require(
        paths["ender constructor gui"],
        "getNumParams()\n\t\t{\n\t\t\treturn 2;",
        "ender constructor EF widget syncs both params",
    )
    require(
        paths["ender constructor gui"],
        "this.curData[1] instanceof Byte ? (Byte) this.curData[1] == 1",
        "ender constructor EF widget byte flag",
    )
    require(
        paths["activation ritual"],
        "id.dropBlockAsItem(world, x + dx, y + dy, z + dz, world.getBlockMetadata(x + dx, y + dy, z + dz), 0);",
        "ritual leaf drop uses the leaf's own position and metadata",
    )
    require(
        paths["player fake helper"],
        "if((long)a.stackSize + (long)b.stackSize > (long)a.getMaxStackSize()) {",
        "canItemsStack rejects merges above the item stack limit",
    )
    require(
        paths["player fake helper"],
        "if(s.equals(s.toLowerCase()) && !s.isEmpty())",
        "getFluidName guards substring on empty fluid names",
    )
    require(
        paths["soul item"],
        "if (attr != null)\n\t\t\t\t\t\ta.removeModifier(attr);",
        "soul penalty replaces the previous modifier instead of re-applying its UUID",
    )
    require(
        paths["mod entry"],
        "if (output != null && output.getItem() == quarry)",
        "default ender quarry recipe is removed after registration",
    )

    assert trade_packet_count(None, 1, 1) is None
    assert trade_packet_count("diamond", None, 1) is None
    assert trade_packet_count("diamond", -1, 5) == 0
    assert trade_packet_count("diamond", 2, 5) == 2

    assert registry_flag("unknown_block", {}) == "unknown"
    assert registry_flag("stone", {"stone": object()}) == "known"

    assert not valid_drop(None)
    assert not valid_drop(type("Zero", (), {"stackSize": 0})())
    assert valid_drop(type("One", (), {"stackSize": 1})())

    assert not filter_write_allowed("number_key", True)
    assert filter_write_allowed("normal", True)
    assert filter_write_allowed("number_key", False)

    assert bounded_payload(40, 12) == 12
    assert bounded_payload(8, 64) == 8
    assert bounded_payload(-1, 4) == -1

    report_path = ROOT / "docs/ISSUE-AUDIT-2026-12.md"
    open_plan_path = ROOT / "docs/OPEN-ISSUES-1229-PLAN-2026-12.md"
    normalized_path = ROOT / "audit/open-issues-plan.json"
    report = report_path.read_text(encoding="utf-8")
    open_plan = open_plan_path.read_text(encoding="utf-8")
    normalized = json.loads(normalized_path.read_text(encoding="utf-8"))
    issue_links = set(re.findall(r"https://github\.com/rwtema/extrautilities_old_issues/issues/\d+", open_plan))
    assert len(issue_links) == 1229, f"open plan contains {len(issue_links)} issue links, expected 1229"
    assert len(normalized) == 1229, f"normalized plan has {len(normalized)} records, expected 1229"
    required_fields = {
        "number", "title", "url", "scope", "disposition", "subsystems", "cause",
        "source_paths", "proposed_resolution", "confidence", "needs_reproduction",
        "validation", "applicable_to_current_line", "applicability_reason",
    }
    for record in normalized:
        missing = required_fields - set(record)
        assert not missing, f"record #{record.get('number')} missing {sorted(missing)}"
        assert record["subsystems"], f"record #{record['number']} has no subsystem mapping"
        assert record["source_paths"], f"record #{record['number']} has no source mapping"
    by_number = {int(record["number"]): record for record in normalized}
    assert by_number[405]["scope"] == "current-1.7.10-line"
    assert by_number[405]["applicable_to_current_line"] is True
    assert by_number[494]["scope"] == "current-1.7.10-line"
    assert by_number[1218]["scope"] == "other-minecraft-version"
    assert by_number[1218]["applicable_to_current_line"] is False
    assert by_number[481]["disposition"] == "targeted-patch-validation"
    assert by_number[567]["disposition"] == "targeted-patch-validation"
    assert by_number[791]["disposition"] == "targeted-patch-validation"
    assert by_number[1100]["disposition"] == "already-covered"
    assert by_number[852]["disposition"] == "already-covered"
    assert by_number[615]["disposition"] == "feature-or-design-review"
    assert by_number[767]["disposition"] == "third-party-boundary"
    assert by_number[790]["disposition"] == "targeted-patch-validation"
    assert by_number[1368]["disposition"] == "targeted-patch-validation"
    assert by_number[411]["disposition"] == "targeted-patch-validation"
    assert by_number[836]["disposition"] == "targeted-patch-validation"
    for number in (465, 453, 1726):
        assert by_number[number]["disposition"] == "already-covered", number
    for number in (1843, 1281, 1084, 1438, 1110):
        assert by_number[number]["disposition"] == "out-of-scope-version", number
    assert by_number[1246]["disposition"] == "feature-or-design-review"
    assert by_number[340]["disposition"] == "third-party-boundary"
    assert len({record["url"] for record in normalized}) == 1229, "normalized URLs must be unique"
    for number in (405, 456, 475, 492, 494, 532, 633, 652, 685, 715, 835, 1800):
        assert f"[#{number}]" in report, f"missing reviewed issue #{number} in audit report"
    assert "Точечные патчи, ожидающие compile/runtime validation" in report
    assert "[#1822]" in report and "ChromatiCraft" in report
    assert "Targeted source changes in this fork" in open_plan
    assert "source_paths" in open_plan
    assert "needs_reproduction" in open_plan

    print("issue regression source checks passed")
    print(
        "synthetic cases: trading-post null recipe, unknown block registry, "
        "malformed quarry drop, stale filter container, bounded packet"
    )
    print(
        "runtime note: Forge/Minecraft integration was not run because java/javac is unavailable"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
