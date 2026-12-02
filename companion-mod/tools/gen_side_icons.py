"""Draws the small white masks of the faces window of the machine screens (the tab icons, the eject and clear buttons, the close
cross). Original pixel art: nothing is taken from another mod. The game tints the masks with the colour of the screen.

Usage: python tools/gen_side_icons.py         writes src/main/resources/assets/gscore/textures/gui/side/*.png (needs Pillow)
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/textures/gui/side"

ICONS = {
    # a chest: lid, latch
    "item": [
        "............",
        ".##########.",
        ".#........#.",
        ".#........#.",
        ".##########.",
        ".#...##...#.",
        ".#...##...#.",
        ".#........#.",
        ".#........#.",
        ".##########.",
        "............",
        "............",
    ],
    # a drop
    "fluid": [
        ".....##.....",
        ".....##.....",
        "....####....",
        "....####....",
        "...######...",
        "..########..",
        ".##########.",
        ".##########.",
        ".##########.",
        "..########..",
        "...######...",
        "............",
    ],
    # a lightning bolt
    "energy": [
        "........###.",
        ".......###..",
        "......###...",
        ".....###....",
        "....#######.",
        ".......###..",
        "......###...",
        ".....###....",
        "....###.....",
        "...###......",
        "..##........",
        "............",
    ],
    # the six faces of a block in the layout of the window: top, left front right, bottom and back
    "faces": [
        "....###.....",
        "....###.....",
        "....###.....",
        "............",
        "###.###.###.",
        "###.###.###.",
        "###.###.###.",
        "............",
        "###.###.....",
        "###.###.....",
        "###.###.....",
        "............",
    ],
    # an eject symbol: a triangle over a bar
    "eject": [
        "............",
        ".....##.....",
        "....####....",
        "...######...",
        "..########..",
        ".##########.",
        "............",
        ".##########.",
        ".##########.",
        "............",
        "............",
        "............",
    ],
    "close": [
        "##...##",
        ".##.##.",
        "..###..",
        "...#...",
        "..###..",
        ".##.##.",
        "##...##",
    ],
}


def clear_icon():
    """A dashed square: two pixels on, one off."""
    size = 12
    ring = [(x, 0) for x in range(size)] + [(size - 1, y) for y in range(1, size)] \
        + [(x, size - 1) for x in range(size - 2, -1, -1)] + [(0, y) for y in range(size - 2, 0, -1)]
    grid = [["."] * size for _ in range(size)]
    for i, (x, y) in enumerate(ring):
        if i % 3 != 2:
            grid[y][x] = "#"
    return ["".join(row) for row in grid]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    icons = dict(ICONS)
    icons["clear"] = clear_icon()
    for name, rows in icons.items():
        width, height = len(rows[0]), len(rows)
        assert all(len(row) == width for row in rows), name
        image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char == "#":
                    image.putpixel((x, y), (255, 255, 255, 255))
        image.save(OUT / f"{name}.png")
        print(f"{name}.png {width}x{height}")


if __name__ == "__main__":
    main()
