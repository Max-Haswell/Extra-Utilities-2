#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

version_template=$(sed -n 's/^version = "\([^"]*\)"/\1/p' build.gradle | head -n 1)
if [[ -z "$version_template" ]]; then
    echo "Could not find the project version in build.gradle" >&2
    exit 1
fi

if [[ "$version_template" == *'${eventHelperVersion}'* ]]; then
    event_helper_version=$(sed -n "s/^    eventHelperVersion = '\([^']*\)'/\1/p" build.gradle | head -n 1)
    if [[ -z "$event_helper_version" ]]; then
        echo "Could not resolve eventHelperVersion from build.gradle" >&2
        exit 1
    fi
    version=${version_template//\$\{eventHelperVersion\}/$event_helper_version}
else
    version=$version_template
fi

if [[ -z "$version" || "$version" == *'${'* ]]; then
    echo "Could not determine the resolved Extra Utilities version" >&2
    exit 1
fi

printf '%s\n' "$version"
