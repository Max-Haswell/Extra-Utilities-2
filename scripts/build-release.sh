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

# One label drives everything: jar names, mcmod.info, and the GitHub release.
# resolve-release-version.sh picks the next sequential version (or honours a
# RELEASE_LABEL the caller already resolved).
release_label=$(scripts/resolve-release-version.sh)
version=$release_label

mkdir -p release

python3 -B scripts/check-eventhelper-api.py

for variant in client server; do
    echo "== Building $variant artifact =="
    ./gradlew --no-daemon clean verifyVariantJar -PxuVariant="$variant" -PxuReleaseLabel="$version"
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
        if metadata.get("logoFile") != "pack.png":
            raise SystemExit(f"{path}: logoFile is {metadata.get('logoFile')!r}, expected 'pack.png'")
        if "pack.png" not in jar.namelist():
            raise SystemExit(f"{path}: pack.png missing from jar root (mod list logo)")
        if "version.properties" not in jar.namelist():
            raise SystemExit(f"{path}: version.properties missing from jar root")
        version_props = jar.read("version.properties").decode("utf-8", "replace")
        if f"ExtraUtilities.version={version}" not in version_props:
            raise SystemExit(
                f"{path}: version.properties does not carry ExtraUtilities.version={version}"
            )
        for sentinel in (
            "assets/extrautils/textures/blocks/generator_base_0_0.png",
            "assets/extrautils/textures/blocks/supergenerators/sgenerator_base_2_1.png",
            "assets/extrautils/textures/blocks/bw_(brick).png",
            "assets/extrautils/textures/blocks/cobblestone_compressed_8.png",
        ):
            if sentinel not in jar.namelist():
                raise SystemExit(f"{path}: missing web-map placeholder texture {sentinel}")
        # Upstream 1.2.12 registers the default lawSword item icon but never
        # shipped the texture, so every client logged a missing-icon domain.
        if "assets/extrautils/textures/items/lawSword.png" not in jar.namelist():
            raise SystemExit(f"{path}: missing lawSword.png item icon")
        # GTNH-Web-Map's bundled ExtraUtilities renderdata points the trading
        # post bottom face at assets/minecraft/textures/blocks/planks.png
        # (upstream registered the icon "planks"), a path vanilla never had;
        # without this placeholder the web map logs a missing-resource warning
        # for mod ExtraUtilities on every start.
        if "assets/minecraft/textures/blocks/planks.png" not in jar.namelist():
            raise SystemExit(f"{path}: missing planks.png web-map placeholder")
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

        # ForgeGradle's `reobf` must have rewritten dev (MCP) names to SRG
        # names; without it the artifact dies at runtime with NoSuchFieldError
        # (the exact ItemGlove Blocks.wool crash observed in the v4 release).
        glove = jar.read("com/rwtema/extrautils/item/ItemGlove.class")
        if glove[:4] != b"\xca\xfe\xba\xbe":
            raise SystemExit(f"{path}: ItemGlove.class is not a class file")
        cp_count = int.from_bytes(glove[8:10], "big")
        pos, i, pool = 10, 1, [None]
        while i < cp_count:
            tag = glove[pos]
            pos += 1
            if tag == 1:
                ln = int.from_bytes(glove[pos:pos + 2], "big")
                pos += 2
                pool.append(("utf8", glove[pos:pos + ln]))
                pos += ln
            elif tag in (5, 6):  # Long/Double occupy two constant pool slots
                pool.append(None)
                pos += 8
                pool.append(None)
                i += 1
            elif tag in (7, 8, 16, 19, 20):
                pool.append((tag, int.from_bytes(glove[pos:pos + 2], "big")))
                pos += 2
            elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
                pool.append((tag, int.from_bytes(glove[pos:pos + 4], "big")))
                pos += 4
            elif tag == 15:
                pool.append((15,))
                pos += 3
            else:
                raise SystemExit(f"{path}: unexpected constant pool tag {tag}")
            i += 1

        def utf8(idx):
            return pool[idx][1].decode("utf-8", "replace")

        blocks_field_refs = []
        for entry in pool:
            if entry and entry[0] == 9:  # Fieldref: class_idx << 16 | name_and_type_idx
                value = entry[1]
                class_entry = pool[value >> 16]
                nat = pool[value & 0xFFFF]
                if class_entry and class_entry[0] == 7 and nat and nat[0] == 12:
                    blocks_field_refs.append((utf8(class_entry[1]), utf8(nat[1] >> 16)))
        if ("net/minecraft/init/Blocks", "wool") in blocks_field_refs:
            raise SystemExit(f"{path}: ItemGlove still references MCP-named Blocks.wool; reobf did not run")
        if not any(cls == "net/minecraft/init/Blocks" and name.startswith("field_") for cls, name in blocks_field_refs):
            raise SystemExit(f"{path}: ItemGlove has no SRG-named Blocks reference; unexpected reobf output")
    print(f"verified {path}")
PY

sha256sum release/*.jar
printf '\nRelease artifacts are in %s/release\n' "$ROOT"
