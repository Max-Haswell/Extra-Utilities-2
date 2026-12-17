#!/usr/bin/env python3
"""Check and refresh the pinned Minecraft 1.7.10 dependency assets.

The release build calls this script before Gradle.  It deliberately uses the
GitHub Releases API rather than a package mirror, and verifies every
release asset against GitHub's published SHA-256 digest before replacing a
local file.
"""

from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.error
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path
from typing import Dict, Iterable, Mapping, Optional, Tuple

ROOT = Path(__file__).resolve().parents[1]
LIB = ROOT / "lib"
BUILD_GRADLE = ROOT / "build.gradle"
MOD_SOURCE = ROOT / "src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java"
SERVER_DEPENDENCY_SOURCE = ROOT / "src/server/java/com/rwtema/extrautils/ExtraUtilsModDependency.java"
API_ROOT = "https://api.github.com/repos"
EVENT_HELPER_MIN_VERSION = "1.13.8"


class UpdateError(RuntimeError):
    """Raised when a release cannot be checked or an asset cannot be verified."""


def _request(url: str) -> urllib.request.Request:
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "Extra-Utilities-2 dependency updater",
    }
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if token:
        headers["Authorization"] = f"Bearer {token}"
    return urllib.request.Request(url, headers=headers)


def github_json(url: str) -> Mapping[str, object]:
    try:
        with urllib.request.urlopen(_request(url), timeout=30) as response:
            return json.load(response)
    except (urllib.error.URLError, urllib.error.HTTPError, json.JSONDecodeError) as exc:
        raise UpdateError(f"could not query GitHub API {url}: {exc}") from exc


def latest_release(repository: str) -> Mapping[str, object]:
    release = github_json(f"{API_ROOT}/{repository}/releases/latest")
    if not release.get("tag_name") or not isinstance(release.get("assets"), list):
        raise UpdateError(f"GitHub returned an incomplete latest release for {repository}")
    return release


def release_assets(release: Mapping[str, object]) -> Dict[str, Mapping[str, object]]:
    result: Dict[str, Mapping[str, object]] = {}
    for item in release["assets"]:
        if not isinstance(item, dict) or not item.get("name"):
            continue
        result[str(item["name"])] = item
    return result


def required_asset(
    assets: Mapping[str, Mapping[str, object]], name: str, repository: str
) -> Mapping[str, object]:
    asset = assets.get(name)
    if asset is None:
        available = ", ".join(sorted(assets))
        raise UpdateError(f"{repository} latest release has no {name}; available: {available}")
    digest = asset.get("digest")
    url = asset.get("browser_download_url")
    if not isinstance(digest, str) or not re.fullmatch(r"sha256:[0-9a-fA-F]{64}", digest):
        raise UpdateError(f"{repository}/{name} has no published SHA-256 digest")
    if not isinstance(url, str) or not url.startswith("https://github.com/"):
        raise UpdateError(f"{repository}/{name} has no safe GitHub download URL")
    return asset


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest()


def download_url(url: str, destination: Path, timeout: int = 120) -> None:
    """Download a URL without following anything except HTTPS redirects."""

    curl = shutil.which("curl")
    if curl:
        command = [
            curl,
            "--fail",
            "--location",
            "--proto",
            "=https",
            "--retry",
            "3",
            "--retry-delay",
            "1",
            "--silent",
            "--show-error",
            "--connect-timeout",
            "30",
            "--max-time",
            str(timeout),
            "--output",
            str(destination),
        ]
        try:
            subprocess.run(command + [url], check=True, stdout=subprocess.DEVNULL)
            return
        except OSError as exc:
            raise UpdateError(f"could not execute curl for {url}: {exc}") from exc
        except subprocess.CalledProcessError as exc:
            raise UpdateError(f"curl could not download {url} (exit {exc.returncode})") from exc

    try:
        with urllib.request.urlopen(_request(url), timeout=timeout) as response, destination.open("wb") as output:
            while True:
                block = response.read(1024 * 1024)
                if not block:
                    break
                output.write(block)
    except (urllib.error.URLError, urllib.error.HTTPError, OSError) as exc:
        raise UpdateError(f"could not download {url}: {exc}") from exc


def download_asset(asset: Mapping[str, object], destination: Path) -> bool:
    """Verify an existing asset or atomically download and verify a replacement."""

    expected = str(asset["digest"])[len("sha256:") :].lower()
    if destination.is_file() and sha256(destination) == expected:
        return False

    url = str(asset["browser_download_url"])
    destination.parent.mkdir(parents=True, exist_ok=True)
    fd, temporary_name = tempfile.mkstemp(
        prefix=f".{destination.name}.", suffix=".download", dir=str(destination.parent)
    )
    os.close(fd)
    temporary = Path(temporary_name)
    try:
        download_url(url, temporary)
        actual = sha256(temporary)
        if actual != expected:
            raise UpdateError(
                f"SHA-256 mismatch for {destination.name}: expected {expected}, got {actual}"
            )
        temporary.replace(destination)
        return True
    finally:
        temporary.unlink(missing_ok=True)


def current_versions(text: str) -> Dict[str, str]:
    versions: Dict[str, str] = {}
    for key in (
        "eventHelperVersion",
        "codeChickenCoreVersion",
        "notEnoughItemsVersion",
        "forgeMultipartVersion",
    ):
        match = re.search(rf"^\s*{key}\s*=\s*'([^']+)'", text, flags=re.MULTILINE)
        if not match:
            raise UpdateError(f"build.gradle has no {key}")
        versions[key] = match.group(1)
    return versions


def replace_version(text: str, key: str, version: str) -> str:
    pattern = rf"(^\s*{re.escape(key)}\s*=\s*')[^']+(')"
    updated, count = re.subn(pattern, rf"\g<1>{version}\g<2>", text, count=1, flags=re.MULTILINE)
    if count != 1:
        raise UpdateError(f"could not update {key} in build.gradle")
    return updated


def replace_mod_version(path: Path, mod_id: str, version: str) -> None:
    with path.open("r", encoding="utf-8", newline="") as source:
        text = source.read()
    pattern = rf"{re.escape(mod_id)}@\[[^,]+,"
    updated, count = re.subn(pattern, f"{mod_id}@[{version},", text)
    if count != 1:
        raise UpdateError(f"{path} has no unique {mod_id} Forge dependency")
    if updated != text:
        with path.open("w", encoding="utf-8", newline="") as destination:
            destination.write(updated)


def snapshot_update_state() -> Path:
    """Copy files touched by the updater so a failed run can be rolled back."""

    snapshot = Path(tempfile.mkdtemp(prefix="extrautilities-dependencies-"))
    try:
        shutil.copytree(LIB, snapshot / "lib")
        shutil.copy2(BUILD_GRADLE, snapshot / "build.gradle")
        shutil.copy2(MOD_SOURCE, snapshot / "ExtraUtilsMod.java")
        return snapshot
    except Exception:
        shutil.rmtree(snapshot, ignore_errors=True)
        raise


def restore_update_state(snapshot: Path) -> None:
    """Restore the dependency directory and generated version metadata."""

    if LIB.exists():
        shutil.rmtree(LIB)
    shutil.copytree(snapshot / "lib", LIB)
    shutil.copy2(snapshot / "build.gradle", BUILD_GRADLE)
    shutil.copy2(snapshot / "ExtraUtilsMod.java", MOD_SOURCE)


def asset_name(prefix: str, version: str, suffix: str) -> str:
    return f"{prefix}{version}{suffix}"


def check_release(
    repository: str,
    version: str,
    prefix: str,
    suffixes: Iterable[str],
    old_prefixes: Iterable[str],
) -> Tuple[str, bool]:
    release = latest_release(repository)
    latest_version = str(release["tag_name"])
    assets = release_assets(release)
    target_names = [asset_name(prefix, latest_version, suffix) for suffix in suffixes]
    changed = latest_version != version

    for name in target_names:
        asset = required_asset(assets, name, repository)
        if download_asset(asset, LIB / name):
            print(f"downloaded {name}")
            changed = True

    # Once a new release is selected, do not leave stale dev/runtime/source
    # jars with the same product prefix in the compile directory.
    keep = set(target_names)
    for old_prefix in old_prefixes:
        for path in LIB.glob(f"{old_prefix}*.jar"):
            if path.name not in keep:
                path.unlink()
                print(f"removed obsolete {path.name}")
                changed = True
    return latest_version, changed


def refresh_eventhelper_sources(
    release: Mapping[str, object], destination: Path
) -> bool:
    """Build the checked-in source archive from the matching upstream tag."""

    tag = str(release["tag_name"])
    encoded_tag = urllib.parse.quote(tag, safe="")
    url = f"https://codeload.github.com/Max-Haswell/EventHelper/zip/refs/tags/{encoded_tag}"
    fd, temporary_name = tempfile.mkstemp(prefix="eventhelper-", suffix=".zip")
    os.close(fd)
    temporary = Path(temporary_name)
    fd, output_name = tempfile.mkstemp(
        prefix=f".{destination.name}.", suffix=".download", dir=str(destination.parent)
    )
    os.close(fd)
    output = Path(output_name)
    try:
        download_url(url, temporary)

        source_count = 0
        try:
            with zipfile.ZipFile(temporary) as source_zip, zipfile.ZipFile(
                output, "w", compression=zipfile.ZIP_DEFLATED
            ) as sources:
                for item in source_zip.infolist():
                    if item.is_dir():
                        continue
                    if "/src/main/java/" in item.filename and item.filename.endswith(".java"):
                        marker = "/src/main/java/"
                        relative = item.filename.split(marker, 1)[1]
                        sources.writestr(relative, source_zip.read(item))
                        source_count += 1
                    elif "/src/main/resources/" in item.filename:
                        marker = "/src/main/resources/"
                        relative = item.filename.split(marker, 1)[1]
                        sources.writestr(relative, source_zip.read(item))
        except (OSError, zipfile.BadZipFile) as exc:
            raise UpdateError(f"could not create EventHelper source archive: {exc}") from exc
        if source_count == 0:
            raise UpdateError(f"EventHelper tag {tag} contains no Java sources")

        if destination.is_file() and sha256(destination) == sha256(output):
            return False
        output.replace(destination)
        print(f"updated {destination.name} from EventHelper tag {tag} ({source_count} sources)")
        return True
    finally:
        temporary.unlink(missing_ok=True)
        output.unlink(missing_ok=True)


def remove_forbidden_assets() -> bool:
    """Keep the dependency directory free of the retired CodeChickenLib jars."""

    changed = False
    for path in LIB.glob("CodeChickenLib*.jar"):
        path.unlink()
        print(f"removed forbidden {path.name}")
        changed = True
    return changed


def check_eventhelper(current: str) -> Tuple[str, bool]:
    repository = "Max-Haswell/EventHelper"
    release = latest_release(repository)
    assets = release_assets(release)
    dev_candidates = sorted(
        name for name in assets if re.fullmatch(r"EventHelper-v.+-dev\.jar", name)
    )
    if len(dev_candidates) != 1:
        raise UpdateError(f"{repository} latest release has ambiguous dev assets: {dev_candidates}")
    match = re.fullmatch(r"EventHelper-v(.+)-dev\.jar", dev_candidates[0])
    assert match is not None
    latest_version = match.group(1)
    target_names = [
        f"EventHelper-v{latest_version}-dev.jar",
        f"EventHelper-v{latest_version}.jar",
        f"EventHelper-v{latest_version}-sources.jar",
    ]
    changed = latest_version != current
    for name in target_names[:2]:
        asset = required_asset(assets, name, repository)
        if download_asset(asset, LIB / name):
            print(f"downloaded {name}")
            changed = True

    source_path = LIB / target_names[2]
    source_asset = assets.get(target_names[2])
    if source_asset is not None:
        source_asset = required_asset(assets, target_names[2], repository)
        if download_asset(source_asset, source_path):
            print(f"downloaded {target_names[2]}")
            changed = True
    elif latest_version != current or changed or not source_path.is_file():
        # EventHelper releases currently publish dev and runtime jars but no
        # sources asset. In that case, obtain the tagged repository archive,
        # validate its layout, and create the source jar atomically.
        changed |= refresh_eventhelper_sources(release, source_path)

    for path in LIB.glob("EventHelper-*.jar"):
        if path.name not in set(target_names):
            path.unlink()
            print(f"removed obsolete {path.name}")
            changed = True
    return latest_version, changed


def main() -> int:
    snapshot: Optional[Path] = None
    try:
        snapshot = snapshot_update_state()
        build_text = BUILD_GRADLE.read_text(encoding="utf-8")
        current = current_versions(build_text)
        requirement = f"EventHelper@[{EVENT_HELPER_MIN_VERSION},)"
        if requirement not in build_text:
            raise UpdateError(f"build.gradle must retain {requirement}")
        server_dependency = SERVER_DEPENDENCY_SOURCE.read_text(encoding="utf-8")
        if requirement not in server_dependency:
            raise UpdateError(f"{SERVER_DEPENDENCY_SOURCE} must retain {requirement}")
        changed = False

        event_version, event_changed = check_eventhelper(current["eventHelperVersion"])
        core_version, core_changed = check_release(
            "GTNewHorizons/CodeChickenCore",
            current["codeChickenCoreVersion"],
            "CodeChickenCore-",
            ("-dev.jar", "-sources.jar", ".jar"),
            ("CodeChickenCore-",),
        )
        nei_version, nei_changed = check_release(
            "GTNewHorizons/NotEnoughItems",
            current["notEnoughItemsVersion"],
            "NotEnoughItems-",
            ("-dev.jar", "-sources.jar", ".jar"),
            ("NotEnoughItems-",),
        )
        multipart_version, multipart_changed = check_release(
            "GTNewHorizons/ForgeMultipart",
            current["forgeMultipartVersion"],
            "ForgeMultipart-",
            ("-dev.jar", "-sources.jar", ".jar"),
            ("ForgeMultipart-",),
        )
        changed |= event_changed or core_changed or nei_changed or multipart_changed
        changed |= remove_forbidden_assets()

        new_build_text = build_text
        for key, version in (
            ("eventHelperVersion", event_version),
            ("codeChickenCoreVersion", core_version),
            ("notEnoughItemsVersion", nei_version),
            ("forgeMultipartVersion", multipart_version),
        ):
            new_build_text = replace_version(new_build_text, key, version)
        if new_build_text != build_text:
            BUILD_GRADLE.write_text(new_build_text, encoding="utf-8")
            changed = True

        # Keep the Forge dependency metadata in step with the assets that were
        # selected above. The client/server EventHelper split remains intact.
        before = MOD_SOURCE.read_text(encoding="utf-8")
        replace_mod_version(MOD_SOURCE, "ForgeMultipart", multipart_version)
        replace_mod_version(MOD_SOURCE, "CodeChickenCore", core_version)
        replace_mod_version(MOD_SOURCE, "NotEnoughItems", nei_version)
        after = MOD_SOURCE.read_text(encoding="utf-8")
        changed |= before != after

        print(
            "dependency versions: "
            f"EventHelper {event_version}, CodeChickenCore {core_version}, "
            f"NotEnoughItems {nei_version}, ForgeMultipart {multipart_version}"
        )
        print("dependency assets refreshed" if changed else "dependency assets are current")
        return 0
    except Exception as exc:
        if snapshot is not None:
            try:
                restore_update_state(snapshot)
            except OSError as restore_error:
                print(f"dependency rollback failed: {restore_error}", file=sys.stderr)
        if isinstance(exc, UpdateError):
            message = str(exc)
        else:
            message = f"unexpected {type(exc).__name__}: {exc}"
        print(f"dependency update failed: {message}", file=sys.stderr)
        return 1
    finally:
        if snapshot is not None:
            shutil.rmtree(snapshot, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
