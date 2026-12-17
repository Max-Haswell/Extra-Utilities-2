#!/usr/bin/env python3
"""Static and synthetic regression checks for the targeted issue patches.

The repository targets a legacy Minecraft runtime and this sandbox has no Java
runtime, so this check intentionally does not pretend to be a Minecraft
integration test.  It verifies the guarded source paths and exercises the
small state transitions represented by each guard.
"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def require(path: Path, needle: str, description: str) -> None:
    text = path.read_text(encoding="utf-8")
    if needle not in text:
        raise AssertionError(f"{description}: missing {needle!r} in {path}")


def trade_packet_count(recipe_lists: list[object]) -> int:
    """Model the dense packet index used by TileEntityTradingPost."""

    return sum(recipe_list is not None for recipe_list in recipe_lists)


def registry_flag(entries: dict[object, bool], block: object) -> bool:
    """Model a missing BlockBreakingRegistry entry as an ordinary block."""

    return entries.get(block, False)


def valid_drop(drop: object) -> bool:
    """Model the quarry's pre-XUHelper item-stack validation."""

    return isinstance(drop, dict) and drop.get("item") is not None and drop.get("size", 0) > 0


def main() -> None:
    trading = ROOT / "src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java"
    registry = ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java"
    quarry = ROOT / "src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java"

    require(trading, "MerchantRecipeList recipes = trader.getRecipes(null);", "#405 recipe lookup")
    require(trading, "if (recipes == null)", "#405 null recipe guard")
    require(trading, 'packet.setInteger("i" + count', "#405 dense packet index")
    require(registry, "entry value = getEntry(id);", "#456 registry lookup")
    require(registry, "return value != null && value.blackList;", "#456 missing-entry guard")
    require(quarry, "item == null || item.getItem() == null || item.stackSize <= 0", "#494 malformed drop guard")

    # Synthetic behavior checks make the intended edge cases explicit even
    # though they do not replace a real Forge/Minecraft integration run.
    assert trade_packet_count([object(), None, object()]) == 2
    assert registry_flag({}, object()) is False
    assert registry_flag({"known": True}, "known") is True
    assert [drop for drop in [None, {"item": None, "size": 1}, {"item": "ore", "size": 0}, {"item": "ore", "size": 1}] if valid_drop(drop)] == [{"item": "ore", "size": 1}]

    report = (ROOT / "docs/ISSUE-AUDIT-2026-12.md").read_text(encoding="utf-8")
    open_plan = (ROOT / "docs/OPEN-ISSUES-1229-PLAN-2026-12.md").read_text(encoding="utf-8")
    issue_links = re.findall(r"issues/(\d+)", open_plan)
    assert len(issue_links) == 1229, len(issue_links)
    assert len(set(issue_links)) == 1229
    for number in (405, 456, 494, 573, 916, 1822):
        assert f"issues/{number}" in report, number
    assert "Точечные патчи, ожидающие compile/runtime validation" in report
    assert "[#1822]" in report and "ChromatiCraft" in report
    assert "[#573]" in report and "[#916]" in report

    print("issue regression source checks passed")
    print("synthetic cases: trading-post null recipe, unknown block registry, malformed quarry drop")
    print("runtime note: Forge/Minecraft integration was not run because java/javac is unavailable")


if __name__ == "__main__":
    main()
