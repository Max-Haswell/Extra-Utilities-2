#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

# Never leave artifacts from a previous run available after a failed update.
rm -rf release

# Dependency updates are a gate: no Gradle task is started unless every
# release asset was fetched and verified successfully first.
python3 -B scripts/update-dependencies.py

version_template=$(sed -n 's/^version = "\([^"]*\)"/\1/p' build.gradle | head -n 1)
event_helper_version=$(sed -n "s/^    eventHelperVersion = '\([^']*\)'/\1/p" build.gradle | head -n 1)
version=${version_template//\$\{eventHelperVersion\}/$event_helper_version}
if [[ -z "$version" || "$version" == "$version_template" ]]; then
    echo "Could not determine the resolved Extra Utilities version" >&2
    exit 1
fi

mkdir -p release

python3 -B scripts/check-eventhelper-api.py

for variant in client server; do
    echo "== Building $variant artifact =="
    ./gradlew --no-daemon clean verifyVariantJar -PxuVariant="$variant"
    artifact="build/libs/extrautilities-${version}-${variant}.jar"
    if [[ ! -f "$artifact" ]]; then
        echo "Gradle did not produce $artifact" >&2
        exit 1
    fi
    cp "$artifact" "release/"
    unzip -tqq "$artifact"

done

python3 - "$version" <<'PY'
import json
import pathlib
import re
import sys
import zipfile

version = sys.argv[1]
for variant in ("client", "server"):
    path = pathlib.Path("release") / f"extrautilities-{version}-{variant}.jar"
    with zipfile.ZipFile(path) as jar:
        metadata = json.loads(jar.read("mcmod.info"))[0]
        assert metadata["version"] == version, (path, metadata["version"])
        classes = [name for name in jar.namelist() if name.endswith(".class")]
        class_bytes = b"".join(jar.read(name) for name in classes)
        if variant == "client":
            assert b"com/gamerforea/eventhelper" not in class_bytes, path
            assert metadata["dependencies"] == [], metadata
        else:
            assert metadata["dependencies"] == ["EventHelper@[1.13.8,)"]
            assert b"com/gamerforea/eventhelper" in class_bytes, path
    print(f"verified {path}")
PY

sha256sum release/*.jar
printf '\nRelease artifacts are in %s/release\n' "$ROOT"
