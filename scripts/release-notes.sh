#!/usr/bin/env bash
set -euo pipefail

commit=${1:-$(git rev-parse HEAD)}
repository=${GITHUB_REPOSITORY:-Max-Haswell/Extra-Utilities-2}
short_commit=${commit:0:7}
commit_url="https://github.com/${repository}/commit/${commit}"

cat <<EOF
## Внесённые изменения

| # | Описание изменений | Коммит |
|---:|---|---|
| 1 | Добавлены отдельные client и server варианты Extra Utilities 2 | [${short_commit}](${commit_url}) |
| 2 | Обновлены EventHelper и GTNH dependency assets из GitHub Releases | [${short_commit}](${commit_url}) |
| 3 | Для dependency assets выполняется проверка SHA-256 перед заменой | [${short_commit}](${commit_url}) |
| 4 | CodeChickenLib исключён, клиентская сборка не содержит EventHelper | [${short_commit}](${commit_url}) |
| 5 | Серверная сборка сохраняет требование EventHelper@[1.13.8,) | [${short_commit}](${commit_url}) |
| 6 | Trading Post использует существующую vanilla-текстуру planks_oak вместо отсутствующего planks.png | [${short_commit}](${commit_url}) |

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиент поместите \`Extra.Utilities.2-v1-client.jar\` в папку \`mods\`.
3. На сервер поместите \`Extra.Utilities.2-v1-server.jar\` в папку \`mods\` вместо клиентского JAR.
4. Установите на сервер [EventHelper](https://github.com/Max-Haswell/EventHelper/releases/latest). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Extra Utilities 2 на клиенте и сервере, если они имеются.
EOF
