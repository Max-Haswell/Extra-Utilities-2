#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

branch=$(git branch --show-current)
if [[ -z "$branch" ]]; then
    echo "Not on a branch; refusing to publish" >&2
    exit 1
fi

./scripts/build-release.sh
version=$(scripts/resolve-release-version.sh)
tag="${version}"
release_title="Extra Utilities 2 - ${version}"
release_label="v2"
client_artifact="release/Extra.Utilities.2-${release_label}-client.jar"
server_artifact="release/Extra.Utilities.2-${release_label}-server.jar"
notes_file=$(mktemp)
trap 'rm -f "$notes_file"' EXIT
scripts/release-notes.sh "$(git rev-parse HEAD)" > "$notes_file"

# Keep the two side-specific artifacts together in one release. EventHelper
# remains a separate server mod and is intentionally not bundled here.
gh release create "$tag" \
    "$client_artifact" \
    "$server_artifact" \
    --target "$branch" \
    --title "$release_title" \
    --notes-file "$notes_file"
