"""Copies the seven icons of the faces window of the machine screens out of the Mekanism jar into our resources, under the names
the mod uses. The icons are Mekanism's own textures (MIT license, see docs/credits-interface.md); nothing else is taken.

Usage: python tools/gen_side_icons.py <Mekanism-1.21.1-10.7.19.85.jar>
       writes src/main/resources/assets/gscore/textures/gui/side/*.png
"""
import hashlib
import sys
import zipfile
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/textures/gui/side"

# name in the mod -> texture in the jar
ICONS = {
    "faces": "assets/mekanism/gui/configuration.png",
    "item": "assets/mekanism/gui/items.png",
    "fluid": "assets/mekanism/gui/fluids.png",
    "energy": "assets/mekanism/gui/energy.png",
    "eject": "assets/mekanism/gui/button/auto_eject.png",
    "clear": "assets/mekanism/gui/button/clear_sides.png",
    "close": "assets/mekanism/gui/button/close.png",
}


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    OUT.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(sys.argv[1]) as jar:
        for name, source in ICONS.items():
            data = jar.read(source)
            (OUT / f"{name}.png").write_bytes(data)
            print(f"{name}.png <- {source} sha256 {hashlib.sha256(data).hexdigest()[:16]} {len(data)} bytes")


if __name__ == "__main__":
    main()
