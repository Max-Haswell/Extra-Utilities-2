#!/usr/bin/env python3
"""Generate placeholder files for synthetic Extra Utilities atlas entries.

Extra Utilities builds several texture atlas entries at runtime whose names
are not backed by any file in the jar:

  * TextureMultiIcon grid names      -> generator_base_0_0, ...
  * TextureComprBlock composites     -> cobblestone_compressed_1, ...
  * TextureColorBlockBase color blocks -> bw_(brick), ...

All three classes override hasCustomLoader and read the real source textures
themselves (the flat generator_*.png files, or vanilla minecraft textures),
so the game never opens these synthetic paths and shipping these placeholder
files cannot change in-game rendering.

External tools such as the GTNH web map, however, resolve icon names as
plain file paths inside the mod jar and log "Resource ... not found"
warnings for every synthetic name.  This script writes aliases/colour
placeholders for them.

Regenerate with:  python3 scripts/generate-webmap-textures.py
Only the standard library is required.
"""

import re
import struct
import zipfile
import zlib
from pathlib import Path

JAR = Path("lib/extrautilities-1.2.12.jar")
OUT = Path("src/main/resources/assets/extrautils/textures/blocks")

GRID_SUFFIXES = ("0_0", "0_1", "1_0", "1_1", "2_0", "2_1")
FLAT_GRID_RE = re.compile(
    r"^assets/extrautils/textures/blocks/(supergenerators/)?(s?generator_[a-z]+)\.png$"
)

# Vanilla icon names of the thirteen BlockColor registrations (ExtraUtils.java).
BW_COLORS = {
    "brick": (150, 96, 80),
    "coal_block": (25, 25, 25),
    "cobblestone": (127, 127, 127),
    "glowstone": (230, 200, 106),
    "lapis_block": (53, 82, 160),
    "obsidian": (36, 31, 54),
    "planks_oak": (184, 148, 95),
    "quartz_block_top": (228, 225, 214),
    "redstone_block": (168, 29, 29),
    "redstone_lamp_on": (255, 184, 76),
    "soul_sand": (110, 90, 69),
    "stone": (138, 138, 138),
    "stonebrick": (122, 122, 122),
}

# BlockCobblestoneCompressed metadata ranges: cobble 1-8, dirt 1-4,
# gravel 1-2, sand 1-2.  Colours match the vanilla base materials because
# TextureComprBlock tiles the vanilla texture of the same material.
COMPRESSED_COLORS = {
    "cobblestone": ((127, 127, 127), 8),
    "dirt": ((134, 96, 67), 4),
    "gravel": ((131, 122, 117), 2),
    "sand": ((219, 211, 160), 2),
}


def solid_png(rgb, size=16):
    def chunk(tag, payload):
        data = tag + payload
        return struct.pack(">I", len(payload)) + data + struct.pack(
            ">I", zlib.crc32(data) & 0xFFFFFFFF
        )

    row = b"\x00" + bytes(rgb) * size
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(row * size, 9))
        + chunk(b"IEND", b"")
    )


def main():
    written = 0
    with zipfile.ZipFile(JAR) as jar:
        # Grid aliases: every flat generator sheet gets one copy per grid cell.
        for name in jar.namelist():
            match = FLAT_GRID_RE.match(name)
            if not match:
                continue
            subdir = match.group(1) or ""
            base = match.group(2)
            payload = jar.read(name)
            for suffix in GRID_SUFFIXES:
                target = OUT / subdir / f"{base}_{suffix}.png"
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(payload)
                written += 1

    # Colour-block placeholders (bw_(...) names).
    for name, rgb in BW_COLORS.items():
        target = OUT / f"bw_({name}).png"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(solid_png(rgb))
        written += 1

    # Compressed-block placeholders.
    for material, (rgb, levels) in COMPRESSED_COLORS.items():
        payload = solid_png(rgb)
        for level in range(1, levels + 1):
            target = OUT / f"{material}_compressed_{level}.png"
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(payload)
            written += 1

    print(f"wrote {written} placeholder textures under {OUT}")


if __name__ == "__main__":
    main()
