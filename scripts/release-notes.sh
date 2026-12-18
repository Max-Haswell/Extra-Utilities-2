#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

commit=${1:-$(git rev-parse HEAD)}
repository=${GITHUB_REPOSITORY:-Max-Haswell/Extra-Utilities-2}
short_commit=${commit:0:7}
commit_url="https://github.com/${repository}/commit/${commit}"
release_label=${2:-${RELEASE_LABEL:-}}
if [[ -z "$release_label" ]]; then
    release_label=$(scripts/resolve-release-version.sh)
fi

cat <<EOF
## Внесённые изменения

| # | Описание изменений | Коммит |
|---:|---|---|
| 1 | Исправлены crossover StackOverflow и CME в реестре Magnum Torch | [${short_commit}](${commit_url}) |
| 2 | Исправлена потеря жидкости retrieval nodes и восстановлено полное депонирование через sorting pipes | [${short_commit}](${commit_url}) |

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиент поместите \`Extra.Utilities.2-${release_label}-client.jar\` в папку \`mods\`.
3. На сервер поместите \`Extra.Utilities.2-${release_label}-server.jar\` в папку \`mods\` вместо клиентского JAR.
4. Установите на сервер [EventHelper](https://github.com/Max-Haswell/EventHelper/releases/latest). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Extra Utilities 2 на клиенте и сервере, если они имеются.
EOF
