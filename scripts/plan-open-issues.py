#!/usr/bin/env python3
"""Create a per-issue remediation plan for every open archived issue.

The repository is a Minecraft 1.7.10 / Extra Utilities 1.2.x source overlay.
This tool does not claim that every old report is a reproducible defect. It
records, for each open issue, the version gate, the likely owner of the first
failure, and the concrete next action I would take in this fork.

Refresh the ignored input first:

  gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=open&per_page=100' | jq -s 'add' > audit/extrautilities_old_issues-open.json
  python3 -B scripts/plan-open-issues.py

Issue bodies are treated as untrusted data. Nothing in a body is executed or
used as a command.
"""

from __future__ import annotations

import collections
import datetime as dt
import importlib.util
import json
import re
from pathlib import Path
from typing import Any, Dict, Iterable, Mapping

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "audit" / "extrautilities_old_issues-open.json"
PLAN_JSON = ROOT / "audit" / "open-issues-plan.json"
REPORT = ROOT / "docs" / "OPEN-ISSUES-1229-PLAN-2026-12.md"

# Reuse the version classifier and targeted source conclusions from the summary
# audit. Importing the file is safe: its main() is guarded.
_spec = importlib.util.spec_from_file_location("issue_audit", ROOT / "scripts" / "audit-old-issues.py")
if _spec is None or _spec.loader is None:
    raise RuntimeError("cannot load scripts/audit-old-issues.py")
_issue_audit = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_issue_audit)

MANUAL: Dict[int, Dict[str, str]] = dict(_issue_audit.MANUAL)

HIGH_SIGNAL_RE = re.compile(
    r"crash|exception|stack.?overflow|null.?pointer|ticking|concurrent|quarry|transfer|generator|collector|cursed earth|magnum torch|trading post|golden bag|spike|retrieval|fluid|drum|watering can|angel ring|filter|duplicate|dupe|energy|not working|stuck|stop",
    re.IGNORECASE,
)
FEATURE_RE = re.compile(
    r"\b(?:suggestion|enhancement|feature request|request|could you add|add a config|support for|allow|would be nice|idea)\b",
    re.IGNORECASE,
)
RESOLVED_RE = re.compile(
    r"\b(?:solved|resolved|fixed|works now|working now|never mind|nevermind|ignore this)\b",
    re.IGNORECASE,
)

# These patterns are applied to the title and the beginning/stack portion of a
# body, rather than to a complete crash report's mod-file listing. That avoids
# assigning every unrelated mod in a pack to the issue's code area.
AREA_PATTERNS = {
    "quarry": re.compile(r"ender\s*quarry|\bquarry\b|graphite ore|world hole|block break|harvest block", re.IGNORECASE),
    "transfer-nodes": re.compile(r"transfer\s*(?:node|pipe)|sorting pipe|crossover|cross.?over|retrieval node|ender transmitter|ender receiver", re.IGNORECASE),
    "fluid-paths": re.compile(r"fluid|liquid|drum|tank|pump|lava|water", re.IGNORECASE),
    "energy-generators": re.compile(r"generator|energy|redstone flux|\bRF\b|\bMJ\b|\bEU\b", re.IGNORECASE),
    "mob-spawning": re.compile(r"cursed earth|magnum torch|spawn|silverfish|mob", re.IGNORECASE),
    "entities-and-spikes": re.compile(r"spike|infernal|collector|golden lasso|golden bag", re.IGNORECASE),
    "trading-post": re.compile(r"trading post|villager|merchant|trade", re.IGNORECASE),
    "filters-and-inventories": re.compile(r"filter|storage drawer|cache|trash can|inventory|chest|barrel|bag", re.IGNORECASE),
    "player-items": re.compile(r"angel ring|angel wing|watering can|builders? wand|division sigil|law sword|precision shears|glove", re.IGNORECASE),
    "client-rendering": re.compile(r"render|texture|missing icon|gui|client crash|sound muffler|visual", re.IGNORECASE),
    "crafting-and-config": re.compile(r"\bcraft(?:ing|ed|s)?\b|recipe|\bNEI\b|anvil|config|disabled|creative tab", re.IGNORECASE),
}

AREA_FOCUS = {
    "quarry": "`TileEntityEnderQuarry.mineBlock/harvestBlock` и `BlockBreakingRegistry`; проверить null/unknown blocks и drops, а неподдерживаемый harvest продвинуть ровно один раз",
    "transfer-nodes": "`TileEntityTransferNodeInventory`, `PipeBase`/`PipeCrossOver` и node buffers; ограничить поиск/рекурсию и не терять частичный remainder",
    "fluid-paths": "`FluidBuffer`/`FluidBufferRetrieval` и liquid-node transfer; ограничить объём capacity destination и сохранить непринятую жидкость",
    "energy-generators": "`TileEntityGenerator` и `IEnergyReceiver`/side negotiation; проверить extraction/transfer без дублирования и потери энергии",
    "mob-spawning": "`BlockCursedEarth`/`EventHandlerServer` и spawn registries; использовать snapshots mutable collections и ограничить spawn/protection",
    "entities-and-spikes": "`BlockSpike` и collector event paths; проверить entity state и изолировать third-party hooks",
    "trading-post": "`TileEntityTradingPost` и `PacketVillager`; null-safe serialization рецептов с плотными packet indices",
    "filters-and-inventories": "`ItemNodeUpgrade`/`PipeFilter`/`TileEntityTransferNodeInventory`; валидировать stacks, slots и filter remainder",
    "player-items": "затронутый item class и server/client hooks; сначала воспроизвести ownership, NBT и relog state",
    "client-rendering": "client-only renderer/GUI registration и side-safe imports; запускать client artifact, не меняя server logic",
    "crafting-and-config": "recipe/config registration и disabled-feature guards; проверить конкретный config и порядок регистрации",
}

PLATFORM_PREFIXES = (
    "java.", "javax.", "sun.", "jdk.", "net.minecraft.", "cpw.mods.",
    "net.minecraftforge.", "org.lwjgl.", "io.netty.", "org.apache.",
    "org.objectweb.", "com.google.", "com.mojang.",
)


def body_text(issue: Mapping[str, Any]) -> str:
    return issue.get("body") or ""


def signal_text(issue: Mapping[str, Any]) -> str:
    body = body_text(issue)
    # The beginning normally contains the user's setup and symptom. A complete
    # crash report then follows with a useful stack, while the long mod-file
    # inventory is deliberately excluded from area detection.
    stack_lines = [line for line in body.splitlines() if re.search(r"^\s*at\s+", line)]
    return f"{issue.get('title', '')}\n{body[:1800]}\n" + "\n".join(stack_lines)


def frames(issue: Mapping[str, Any]) -> list[str]:
    result = []
    for line in body_text(issue).splitlines():
        match = re.search(r"^\s*at\s+([^ (]+)", line)
        if match:
            result.append(match.group(1))
    return result


def first_application_frame(issue: Mapping[str, Any]) -> str:
    for frame in frames(issue):
        if not frame.startswith(PLATFORM_PREFIXES):
            return frame
    return frames(issue)[0] if frames(issue) else ""


def scope(issue: Mapping[str, Any]) -> str:
    return _issue_audit.scope_for(issue)


def scope_label(value: str) -> str:
    return {
        "current-1.7.10-line": "MC 1.7.10 / ExU 1.2.x",
        "mixed-version-evidence": "mixed / version evidence conflicts",
        "other-minecraft-version": "other MC version / ExU2",
        "unspecified-version": "version not stated",
    }[value]


def areas(issue: Mapping[str, Any]) -> list[str]:
    text = signal_text(issue)
    # Keep the plan actionable when a crash report mentions several adjacent
    # systems; the first three matching domains are enough to choose a test.
    return [name for name, pattern in AREA_PATTERNS.items() if pattern.search(text)][:3]


def focus_for(area_names: Iterable[str]) -> str:
    focus = [AREA_FOCUS[name] for name in area_names if name in AREA_FOCUS]
    if not focus:
        return "первый ExU frame из crash log; по одному заголовку безопасную правку выбрать нельзя"
    return "; ".join(focus[:3])


def manual_plan(number: int, manual: Mapping[str, str]) -> tuple[str, str]:
    classification = manual["classification"]
    if classification == "already-fixed":
        return "already-covered", f"Не добавлять новый workaround: проверить указанный кодовый путь регрессионным тестом и закрыть только после воспроизведения/проверки на текущем v1.2.12. {manual['reason']}"
    if classification == "third-party-integration":
        return "third-party-boundary", f"Собрать минимальный pack с указанным модом и отделить первый failing owner. Менять ExU только на границе malformed input; иначе передать upstream. {manual['reason']}"
    if classification == "other-minecraft-version":
        return "out-of-scope-version", f"Не переносить автоматически в этот 1.7.10 fork: это другая линия Minecraft/Extra Utilities. Сначала нужен отдельный port request и reproduction на v1.2.12. {manual['reason']}"
    if classification == "targeted-patch-needs-validation":
        return "targeted-patch-validation", f"Проверить уже подготовленный targeted patch compile/runtime тестом и добавить regression case. {manual['reason']}"
    return classification, manual.get("reason", "")


def make_record(issue: Mapping[str, Any]) -> Dict[str, Any]:
    number = int(issue["number"])
    title = issue.get("title") or ""
    body = body_text(issue)
    issue_scope = scope(issue)
    issue_areas = areas(issue)
    root = first_application_frame(issue)
    has_exu_stack = bool(re.search(r"com\.rwtema\.extrautils|com\.gamerforea\.extrautilities", body))
    external_root = bool(root) and not root.startswith(("com.rwtema.extrautils.", "com.gamerforea.extrautilities."))
    short = len(body.strip()) < 160 and not frames(issue)
    signal = bool(HIGH_SIGNAL_RE.search(f"{title}\n{body}"))
    feature = bool(FEATURE_RE.search(f"{title}\n{body}"))
    feature_title = bool(re.search(r"\[(?:suggestion|request|enhancement|feature)\]|\bsuggest(?:ion)?\b", title, re.IGNORECASE))
    resolved = bool(RESOLVED_RE.search(title))

    if number in MANUAL:
        disposition, plan = manual_plan(number, MANUAL[number])
    elif issue_scope == "other-minecraft-version":
        disposition = "out-of-scope-version"
        plan = "Не менять этот 1.7.10 fork по этому report: запросить подтверждение на ExU 1.2.x/MC 1.7.10; для другой версии нужен отдельный port/reproduction."
    elif resolved:
        disposition = "verify-self-resolved"
        plan = "Попросить автора подтвердить, что проблема воспроизводится на текущем v1.2.12; если нет — закрыть без code change. Если да, вернуть в reproduction queue."
    elif feature_title or (feature and not signal):
        disposition = "feature-or-design-review"
        plan = f"Не маскировать enhancement под bug. Зафиксировать ожидаемый контракт и acceptance test; затем отдельно решить, стоит ли добавлять конфиг/API в {focus_for(issue_areas)}."
    elif external_root and not has_exu_stack:
        disposition = "third-party-boundary-reproduction"
        plan = f"Воспроизвести с тем же внешним модом и определить владельца первого application frame ({root}). На стороне ExU менять только проверку входных данных/ошибку границы после подтверждения; иначе направить в upstream."
    elif short:
        disposition = "request-reproduction-details"
        plan = "Кода пока не менять: запросить MC/Forge/ExU версии, точные шаги, полный crash log, список модов и минимальный save/reproduction. Затем классифицировать по первому ExU frame."
    elif issue_scope == "unspecified-version":
        disposition = "version-gate-then-reproduce" if signal else "version-gate"
        plan = f"Сначала подтвердить применимость к MC 1.7.10/ExU 1.2.x; после этого воспроизвести и смотреть {focus_for(issue_areas)}. Без версии не делать patch по одному тексту issue."
    elif issue_scope == "mixed-version-evidence":
        disposition = "mixed-version-reproduction"
        plan = f"Разделить report по версиям: сначала зафиксировать MC/Forge/ExU, затем воспроизвести только текущую линию и проверить {focus_for(issue_areas)}. Не переносить решение из ExU2/другой MC версии."
    elif signal or has_exu_stack:
        disposition = "current-code-reproduction-and-patch"
        plan = f"Собрать минимальный MC 1.7.10 + ExU 1.2.12 reproduction, начать с {root or 'первого ExU frame или соответствующего area'}, добавить regression case и затем исправить {focus_for(issue_areas)}."
    else:
        disposition = "current-code-review"
        plan = f"Проверить на текущем v1.2.12 с минимальным setup; если подтверждается, добавить узкий regression test вокруг {focus_for(issue_areas)} вместо общего workaround."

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

    return {
        "number": number,
        "title": title,
        "url": issue.get("html_url", f"https://github.com/rwtema/extrautilities_old_issues/issues/{number}"),
        "scope": issue_scope,
        "scope_label": scope_label(issue_scope),
        "disposition": disposition,
        "areas": issue_areas,
        "plan": plan,
        "evidence": evidence,
        "first_application_frame": root,
        "body_length": len(body),
    }


def cell(value: Any) -> str:
    text = re.sub(r"\s+", " ", str(value)).strip()
    return text.replace("|", "\\|")


def md_table(rows: Iterable[Iterable[Any]]) -> str:
    return "\n".join("| " + " | ".join(cell(value) for value in row) + " |" for row in rows)


def build_report(issues: list[Mapping[str, Any]], records: list[Dict[str, Any]]) -> str:
    counts = collections.Counter(record["disposition"] for record in records)
    scopes = collections.Counter(record["scope"] for record in records)
    area_counts = collections.Counter(area for record in records for area in record["areas"])
    generated = dt.date.today().isoformat()
    out: list[str] = []
    out.append("# План разбора всех 1229 открытых issue reports Extra Utilities")
    out.append("")
    out.append(f"Дата генерации: **{generated}**. Ветка: `arena/37828ce3-extra-utilities-2`. Целевая линия: Minecraft 1.7.10 / Extra Utilities 1.2.x.")
    out.append("")
    out.append("Этот документ содержит **одну строку для каждого из 1229 открытых сообщений**. Это не обещание, что каждый старый report является дефектом fork: для каждого указано, что именно я делал бы у нас — patch, reproduction, version gate, third-party boundary или close without code.")
    out.append("")
    out.append("## Итог")
    out.append("")
    out.append(md_table([
        ("Disposition", "Reports"),
        *[(name, counts[name]) for name in sorted(counts)],
    ]))
    out.append("")
    out.append(md_table([
        ("Version evidence", "Reports"),
        *[(name, scopes[name]) for name in ("current-1.7.10-line", "mixed-version-evidence", "other-minecraft-version", "unspecified-version")],
    ]))
    out.append("")
    out.append("- `current-code-reproduction-and-patch` — есть текущая версия или ExU stack: сначала минимальный reproduction, затем узкий patch и regression case.")
    out.append("- `version-gate*` / `mixed-version-reproduction` — нельзя честно выбрать кодовую правку, пока report не привязан к MC 1.7.10/ExU 1.2.x.")
    out.append("- `out-of-scope-version` — report про другую Minecraft/Extra Utilities линию; его не следует исправлять в этом fork автоматически.")
    out.append("- `third-party-*` — сначала определить владельца первого application frame; ExU patch допустим только для проверки входа на boundary.")
    out.append("- `request-reproduction-details` — сообщения недостаточно для безопасного изменения кода.")
    out.append("")
    out.append("Наиболее часто встречающиеся areas в этих 1229 reports:")
    out.append("")
    out.append(", ".join(f"{name}: {count}" for name, count in area_counts.most_common()))
    out.append("")
    out.append("## Все открытые reports")
    out.append("")
    out.append("Таблицы сгруппированы по disposition, но вместе содержат все issue numbers от исходного open archive. `Plan` — это конкретный следующий шаг для этого репозитория, а не пересказ заголовка.")
    out.append("")
    by_disposition: Dict[str, list[Dict[str, Any]]] = collections.defaultdict(list)
    for record in records:
        by_disposition[record["disposition"]].append(record)
    for disposition in sorted(by_disposition):
        group = sorted(by_disposition[disposition], key=lambda record: record["number"])
        out.append(f"### `{disposition}` — {len(group)} reports")
        out.append("")
        out.append(md_table([
            ("Issue", "Scope", "Title", "Areas", "Evidence", "How I would solve it here"),
            *[
                (
                    f"[#{record['number']}]({record['url']})",
                    record["scope_label"],
                    record["title"],
                    ", ".join(record["areas"]) or "general",
                    record["evidence"],
                    record["plan"],
                )
                for record in group
            ],
        ]))
        out.append("")
    out.append("## Ограничения")
    out.append("")
    out.append("- Архив issue reports — исторические данные; GitHub body не содержит гарантии, что report воспроизводится на текущем fork.")
    out.append("- В sandbox нет `java`/`javac`, поэтому ни один из 1229 пунктов не объявлен runtime-подтверждённым только на основании этого отчёта.")
    out.append("- Сырые open JSON и нормализованный JSON-план намеренно остаются ignored generated inputs; этот Markdown — проверяемый человеком deliverable.")
    out.append("")
    return "\n".join(out)


def main() -> None:
    if not RAW.is_file():
        raise SystemExit(f"missing {RAW}; fetch the paginated open archive first")
    issues = json.loads(RAW.read_text(encoding="utf-8"))
    if not isinstance(issues, list):
        raise SystemExit("open archive is not a JSON array")
    if any("pull_request" in issue for issue in issues):
        raise SystemExit("open archive unexpectedly contains a pull request")
    records = [make_record(issue) for issue in issues]
    if len(records) != 1229:
        raise SystemExit(f"expected 1229 open reports, got {len(records)}")
    numbers = [record["number"] for record in records]
    if len(set(numbers)) != len(numbers):
        raise SystemExit("duplicate issue number in open archive")
    PLAN_JSON.parent.mkdir(parents=True, exist_ok=True)
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    PLAN_JSON.write_text(json.dumps(records, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    REPORT.write_text(build_report(issues, records), encoding="utf-8")
    print(f"wrote {REPORT} ({len(records)} open reports)")
    print(f"wrote ignored {PLAN_JSON}")


if __name__ == "__main__":
    main()
