#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

commit=${1:-$(git rev-parse HEAD)}
repository=${GITHUB_REPOSITORY:-Max-Haswell/Extra-Utilities-2}
release_label=${2:-${RELEASE_LABEL:-}}
if [[ -z "$release_label" ]]; then
    release_label=$(scripts/resolve-release-version.sh)
fi

# Russian descriptions for legacy English commit subjects. New commits are
# written in Russian and pass through unchanged; an unmapped English subject
# falls back to a generic Russian line (the commit link keeps the detail).
declare -A RUSSIAN_SUBJECTS=(
    [d733202]="Подготовлен план устранения всех открытых issues"
    [a6f07e4]="Восстановлены целевые проверки #652 #715 #1800, обновлена документация триажа issues"
    [28a3724]="Добавлен guard зачарования Magical Wood (#475), покрыто удалённое семейство transferBC"
    [7d5ff26]="Сборка вариантов джаров прогоняет reobf и проверяет SRG-имена (фикс NoSuchFieldError: wool)"
    [b6ef00b]="Восстановлен API пакетов 1.2.12 в XUPacketBase с ограничениями чтения #715"
    [f9e0818]="Каждый push автоматически публикует новую последовательную версию релиза"
    [ae928c1]="Описания релизов генерируются из коммитов после предыдущего релиза"
)

# List the commits that went into this release: everything after the highest
# release below the current label (release labels are sequential). The tags
# are scanned from both the local clone and the remote because release tags
# are created by GitHub and are not always fetched locally.
previous_label=""
current_n=0
if [[ "$release_label" =~ ^v([0-9]+)$ ]]; then
    current_n=$((10#${BASH_REMATCH[1]}))
fi
max_below=0
scan_tag() {
    local tag=$1
    local number
    tag=${tag%%^*}
    tag=${tag##*/}
    if [[ "$tag" =~ ^v([0-9]+)$ ]]; then
        number=$((10#${BASH_REMATCH[1]}))
        if (( current_n > 0 && number < current_n && number > max_below )); then
            max_below=$number
        fi
    fi
}
while IFS= read -r tag; do
    scan_tag "$tag"
done < <(git tag -l 'v*')
while IFS= read -r line; do
    scan_tag "${line##*refs/tags/}"
done < <(git ls-remote --tags origin 2>/dev/null | awk '{print $2}' || true)
if (( max_below > 0 )); then
    previous_label="v$max_below"
fi

range="$commit"
if [[ -n "$previous_label" ]] && git rev-parse -q --verify "refs/tags/${previous_label}^{commit}" >/dev/null; then
    range="${previous_label}..${commit}"
fi

total=$(git rev-list --count "$range")
max_rows=30
shown=$total
if (( shown > max_rows )); then
    shown=$max_rows
fi

if (( total == 0 )); then
    changes="Новых коммитов нет — это повторная публикация предыдущей версии."
else
    if [[ -n "$previous_label" ]]; then
        changes="Коммиты после релиза ${previous_label}:"
    else
        changes="Коммиты с начала истории:"
    fi
    changes+=$'\n\n| # | Описание изменений | Коммит |'
    changes+=$'\n|---:|---|---|'
    n=0
    while IFS=$'\t' read -r sha subject; do
        n=$((n + 1))
        short_sha=${sha:0:7}
        description=${RUSSIAN_SUBJECTS[$short_sha]:-}
        if [[ -z "$description" ]]; then
            if LC_ALL=C grep -q '[^ -~]' <<<"$subject"; then
                description=$subject
            else
                description="Техническое обновление"
            fi
        fi
        # Commit-type prefixes are noise in the release notes.
        description=${description#релиз: }
        description=${description#release: }
        description=${description//|/\\|}
        changes+=$'\n'"| $n | $description | [${short_sha}](https://github.com/${repository}/commit/${sha}) |"
    done < <(git log --reverse --format='%H%x09%s' "$range" | tail -n "$shown")
    if (( total > shown )); then
        changes+=$'\n\n'
        changes+="… и ещё $((total - shown)) коммитов (всего $total)."
    fi
fi

cat <<EOF
## Внесённые изменения

${changes}

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиент поместите \`Extra.Utilities.2-${release_label}-client.jar\` в папку \`mods\`.
3. На сервер поместите \`Extra.Utilities.2-${release_label}-server.jar\` в папку \`mods\` вместо клиентского JAR.
4. Установите на сервер [EventHelper](https://github.com/Max-Haswell/EventHelper/releases/latest). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Extra Utilities 2 на клиенте и сервере, если они имеются.
EOF
