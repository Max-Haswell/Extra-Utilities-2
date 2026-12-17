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
tag="extrautilities-${version}"
release_title="Extra Utilities 2 - v1"
client_artifact="release/Extra.Utilities.2-v1-client.jar"
server_artifact="release/Extra.Utilities.2-v1-server.jar"

# Keep the two side-specific artifacts together in one release. EventHelper
# remains a separate server mod and is intentionally not bundled here.
gh release create "$tag" \
    "$client_artifact" \
    "$server_artifact" \
    --target "$branch" \
    --title "$release_title" \
    --notes "Minecraft 1.7.10 release. The client artifact does not require EventHelper; the server artifact requires EventHelper 1.13.8."
