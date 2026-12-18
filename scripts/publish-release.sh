#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

branch=$(git branch --show-current)
if [[ -z "$branch" ]]; then
    echo "Not on a branch; refusing to publish" >&2
    exit 1
fi

# Resolve the label once so the build artifacts and the published release
# always agree; every publish takes the next sequential version.
RELEASE_LABEL=$(scripts/resolve-release-version.sh)
export RELEASE_LABEL

./scripts/build-release.sh
version=$RELEASE_LABEL
tag="$RELEASE_LABEL"
release_title="Extra Utilities 2 - $RELEASE_LABEL"
release_label="$RELEASE_LABEL"
client_artifact="release/Extra.Utilities.2-${release_label}-client.jar"
server_artifact="release/Extra.Utilities.2-${release_label}-server.jar"
notes_file=$(mktemp)
trap 'rm -f "$notes_file"' EXIT
scripts/release-notes.sh "$(git rev-parse HEAD)" "$release_label" > "$notes_file"

# Keep the two side-specific artifacts together in one release. EventHelper
# remains a separate server mod and is intentionally not bundled here.
gh release create "$tag" \
    "$client_artifact" \
    "$server_artifact" \
    --target "$branch" \
    --title "$release_title" \
    --notes-file "$notes_file"
