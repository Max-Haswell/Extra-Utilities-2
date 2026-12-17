#!/usr/bin/env bash
set -euo pipefail

commit=${1:-$(git rev-parse HEAD)}
repository=${GITHUB_REPOSITORY:-Max-Haswell/Extra-Utilities-2}
short_commit=${commit:0:7}
commit_url="https://github.com/${repository}/commit/${commit}"
version=$(scripts/resolve-release-version.sh)

cat <<EOF
## Внесённые изменения

| # | Описание изменений | Коммит |
|---:|---|---|
| 1 | Исправлены ошибки аудита: контракт hash-кода ItemStack, world-aware fake player, восстановление soul drain, таймер Cursed Earth, фильтры жидкостей, синхронизация GUI, координаты transfer node и проверки контейнеров | [${short_commit}](${commit_url}) |
| 2 | Выпущена новая версия мода \`${version}\` с последними исправлениями исходного кода | [${short_commit}](${commit_url}) |

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиент поместите \`Extra.Utilities.2-v2-client.jar\` в папку \`mods\`.
3. На сервер поместите \`Extra.Utilities.2-v2-server.jar\` в папку \`mods\` вместо клиентского JAR.
4. Установите на сервер [EventHelper](https://github.com/Max-Haswell/EventHelper/releases/latest). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Extra Utilities 2 на клиенте и сервере, если они имеются.
EOF
