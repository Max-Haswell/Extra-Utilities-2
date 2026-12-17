#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

# Never leave artifacts from a previous run available after a failed update.
rm -rf release

# Dependency updates are a gate: no Gradle task is started unless every
# release asset was fetched and verified successfully first. The workflow can
# perform this gate as a separate visible step; direct callers keep the default.
if [[ "${SKIP_DEPENDENCY_UPDATE:-0}" != "1" ]]; then
    python3 -B scripts/update-dependencies.py
fi

version=$(scripts/resolve-release-version.sh)
release_label="v4"

mkdir -p release

python3 -B scripts/check-eventhelper-api.py

for variant in client server; do
    echo "== Building $variant artifact =="
    ./gradlew --no-daemon clean verifyVariantJar -PxuVariant="$variant"
    artifact="build/libs/extrautilities-${version}-${variant}.jar"
    release_artifact="release/Extra.Utilities.2-${release_label}-${variant}.jar"
    if [[ ! -f "$artifact" ]]; then
        echo "Gradle did not produce $artifact" >&2
        exit 1
    fi
    cp "$artifact" "$release_artifact"
    unzip -tqq "$release_artifact"

done

python3 - "$version" "$release_label" <<'PY'
import json
import pathlib
import sys
import zipfile

version, release_label = sys.argv[1:]
for variant in ("client", "server"):
    path = pathlib.Path("release") / f"Extra.Utilities.2-{release_label}-{variant}.jar"
    with zipfile.ZipFile(path) as jar:
        metadata = json.loads(jar.read("mcmod.info"))[0]
        if metadata.get("version") != version:
            raise SystemExit(f"{path}: metadata version is {metadata.get('version')!r}, expected {version!r}")
        classes = [name for name in jar.namelist() if name.endswith(".class")]
        class_bytes = b"".join(jar.read(name) for name in classes)
        if variant == "client":
            if b"com/gamerforea/eventhelper" in class_bytes:
                raise SystemExit(f"{path}: client contains EventHelper references")
            if metadata.get("dependencies") != []:
                raise SystemExit(f"{path}: unexpected client dependencies {metadata.get('dependencies')!r}")
        else:
            expected = ["EventHelper@[1.13.8,)"]
            if metadata.get("dependencies") != expected:
                raise SystemExit(f"{path}: dependencies are {metadata.get('dependencies')!r}, expected {expected!r}")
            if b"com/gamerforea/eventhelper" not in class_bytes:
                raise SystemExit(f"{path}: server is missing EventHelper references")
    print(f"verified {path}")
PY

sha256sum release/*.jar
printf '\nRelease artifacts are in %s/release\n' "$ROOT"
