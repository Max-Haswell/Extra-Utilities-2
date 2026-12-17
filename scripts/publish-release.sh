#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

./scripts/build-release.sh
version=$(sed -n 's/^version = "\([^"]*\)"/\1/p' build.gradle | head -n 1)
tag="extrautilities-${version}"
branch=$(git branch --show-current)

if [[ -z "$branch" ]]; then
    echo "Not on a branch; refusing to publish" >&2
    exit 1
fi

# Keep the two side-specific artifacts together in one release.  EventHelper
# remains a separate server mod and is intentionally not bundled here.
gh release create "$tag" \
    "release/extrautilities-${version}-client.jar" \
    "release/extrautilities-${version}-server.jar" \
    --target "$branch" \
    --title "Extra Utilities ${version}" \
    --notes "Minecraft 1.7.10 release. The client artifact does not require EventHelper; the server artifact requires EventHelper 1.13.8."
