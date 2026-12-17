#!/usr/bin/env python3
"""Static API compatibility check for the vendored EventHelper source archive."""
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
build_gradle = ROOT / "build.gradle"
build_text = build_gradle.read_text(encoding="utf-8")
match = re.search(r"^\s*eventHelperVersion\s*=\s*'([^']+)'", build_text, flags=re.MULTILINE)
if match is None:
    raise SystemExit(f"missing eventHelperVersion in {build_gradle}")
event_helper_version = match.group(1)
source_jar = ROOT / "lib" / f"EventHelper-v{event_helper_version}-sources.jar"
if not source_jar.is_file():
    raise SystemExit(f"missing {source_jar}")

with zipfile.ZipFile(source_jar) as jar:
    files = {
        name: jar.read(name).decode("utf-8")
        for name in (
            "com/gamerforea/eventhelper/util/EventUtils.java",
            "com/gamerforea/eventhelper/util/FastUtils.java",
            "com/gamerforea/eventhelper/fake/FakePlayerContainer.java",
            "com/gamerforea/eventhelper/fake/FakePlayerContainerTileEntity.java",
        )
    }

required = {
    "EventUtils": (
        ("cantBreak", r"cantBreak\s*\(.*?EntityPlayer.*?int\s+x.*?int\s+y.*?int\s+z"),
        ("cantDamage", r"cantDamage\s*\(.*?Entity\s+attacker.*?Entity\s+victim"),
        ("isInPrivate", r"isInPrivate\s*\(.*?World\s+world.*?int\s+x.*?int\s+y.*?int\s+z"),
    ),
    "FastUtils": (
        ("getConfig", r"getConfig\s*\(.*?String\s+cfgName"),
        ("getFake", r"getFake\s*\(.*?World\s+world.*?GameProfile\s+profile"),
    ),
    "FakePlayerContainer": (
        ("cantBreak", r"public\s+final\s+boolean\s+cantBreak"),
        ("setProfile", r"public\s+final\s+void\s+setProfile"),
        ("readFromNBT", r"public\s+final\s+void\s+readFromNBT"),
        ("writeToNBT", r"public\s+final\s+void\s+writeToNBT"),
    ),
    "FakePlayerContainerTileEntity": (
        ("profile constructor", r"FakePlayerContainerTileEntity\s*\(\s*@Nonnull\s+GameProfile\s+modFakeProfile\s*,\s*@Nonnull\s+TileEntity\s+tile"),
    ),
}
for owner, checks in required.items():
    text = files[
        {
            "EventUtils": "com/gamerforea/eventhelper/util/EventUtils.java",
            "FastUtils": "com/gamerforea/eventhelper/util/FastUtils.java",
            "FakePlayerContainer": "com/gamerforea/eventhelper/fake/FakePlayerContainer.java",
            "FakePlayerContainerTileEntity": "com/gamerforea/eventhelper/fake/FakePlayerContainerTileEntity.java",
        }[owner]
    ]
    for label, pattern in checks:
        if not re.search(pattern, text, flags=re.DOTALL):
            raise SystemExit(f"{owner}: missing {label}")

main_sources = ROOT / "src" / "main" / "java"
for path in main_sources.rglob("*.java"):
    text = path.read_text(encoding="utf-8")
    if "com.gamerforea.eventhelper" in text:
        raise SystemExit(f"common source has a hard EventHelper reference: {path}")

server_bridge = ROOT / "src/server/java/com/gamerforea/extrautilities/EventHelperHooks.java"
client_bridge = ROOT / "src/client/java/com/gamerforea/extrautilities/EventHelperHooks.java"
if "com.gamerforea.eventhelper" not in server_bridge.read_text(encoding="utf-8"):
    raise SystemExit("server bridge is not linked to EventHelper")
if "com.gamerforea.eventhelper" in client_bridge.read_text(encoding="utf-8"):
    raise SystemExit("client bridge has an EventHelper reference")

print(f"EventHelper {event_helper_version} API compatibility checks passed")
