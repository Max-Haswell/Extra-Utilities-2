#!/usr/bin/env bash
set -euo pipefail

commit=${1:-$(git rev-parse HEAD)}
repository=${GITHUB_REPOSITORY:-Max-Haswell/Extra-Utilities-2}
short_commit=${commit:0:7}
commit_url="https://github.com/${repository}/commit/${commit}"
fix_commit=$(git log --all --format='%H' -- src/main/java/com/rwtema/extrautils/block/BlockTradingPost.java | head -n 1)
if [[ -z "$fix_commit" ]]; then
    fix_commit=$commit
fi
fix_short_commit=${fix_commit:0:7}
fix_commit_url="https://github.com/${repository}/commit/${fix_commit}"

cat <<EOF
## Внесённые изменения

| # | Описание изменений | Коммит |
|---:|---|---|
| 1 | Исправлена регистрация текстуры Trading Post: вместо отсутствующего \`planks.png\` используется существующий vanilla-спрайт \`planks_oak\` | [${fix_short_commit}](${fix_commit_url}) |
| 2 | Исправлены ошибки аудита: контракт hash-кода ItemStack, world-aware fake player, восстановление soul drain, таймер Cursed Earth, фильтры жидкостей, синхронизация GUI и проверки контейнеров | [${short_commit}](${commit_url}) |
| 3 | Выпущена версия мода \`1.2.13-eh1.13.11\` с исправлением предупреждения о ресурсе и найденных ошибок исходного кода | [${short_commit}](${commit_url}) |

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиент поместите \`Extra.Utilities.2-v2-client.jar\` в папку \`mods\`.
3. На сервер поместите \`Extra.Utilities.2-v2-server.jar\` в папку \`mods\` вместо клиентского JAR.
4. Установите на сервер [EventHelper](https://github.com/Max-Haswell/EventHelper/releases/latest). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Extra Utilities 2 на клиенте и сервере, если они имеются.
EOF
