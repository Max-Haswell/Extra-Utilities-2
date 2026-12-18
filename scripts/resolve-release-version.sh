#!/usr/bin/env bash
set -euo pipefail

# Resolve the release version/label ("vN") for this run.
#
#   RELEASE_LABEL=<label>   echo the label a caller already resolved
#   --latest                the highest existing release (explicit repairs)
#   (default)               one past the highest existing release, so every
#                           publish creates a brand-new version
#
# Existing releases are discovered from GitHub and cross-checked against
# remote and local git tags so two runs never pick the same number.

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

if [[ -n "${RELEASE_LABEL:-}" ]]; then
    printf '%s\n' "$RELEASE_LABEL"
    exit 0
fi

mode=next
if [[ "${1:-}" == "--latest" ]]; then
    mode=latest
elif [[ -n "${1:-}" ]]; then
    echo "Unknown argument: $1 (expected --latest)" >&2
    exit 1
fi

max=0

track() {
    local tag=$1
    local number
    tag=${tag%%^*}
    tag=${tag##*/}
    if [[ "$tag" =~ ^v([0-9]+)$ ]]; then
        number=$((10#${BASH_REMATCH[1]}))
        if (( number > max )); then
            max=$number
        fi
    fi
}

repo=${GITHUB_REPOSITORY:-}
if [[ -z "$repo" ]]; then
    remote_url=$(git remote get-url origin 2>/dev/null || true)
    remote_url=${remote_url%.git}
    if [[ "$remote_url" =~ github\.com[:/]([^/]+/[^/]+)$ ]]; then
        repo=${BASH_REMATCH[1]}
    fi
fi

if [[ -n "$repo" ]] && command -v gh >/dev/null 2>&1; then
    while IFS= read -r tag; do
        track "$tag"
    done < <(gh api "repos/$repo/releases?per_page=100" --jq '.[].tag_name' 2>/dev/null || true)
fi

while IFS= read -r line; do
    track "${line##*refs/tags/}"
done < <(git ls-remote --tags origin 2>/dev/null | awk '{print $2}' || true)

while IFS= read -r tag; do
    track "$tag"
done < <(git tag -l 'v*' || true)

if [[ "$mode" == "latest" ]]; then
    if (( max == 0 )); then
        max=1
    fi
    printf 'v%s\n' "$max"
else
    printf 'v%s\n' "$((max + 1))"
fi
