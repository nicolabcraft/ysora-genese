"""Controle de l'epave de la Meridienne sur les vrais blocs d'un monde (fichiers region), apres un boot du serveur de test.

Usage :
  python tools/ship/walk_wreck.py <dossier world> <latest.log> [--slice y1,y2] [--out dossier]

Lit dans le log la ligne `Meridian wreck planned` (case de reveil, tonneaux, de du dome, site du crash), charge les blocs autour, puis :
  - parcours simule depuis la case de reveil (pas de cote, montee d'un bloc, chute de 3 au plus, 2 cases de haut ; le feu est un obstacle) :
    sortie de la coque a 12 blocs, chaque tonneau (une case libre accessible a cote), le pied du dome, longueur du chemin ;
  - le feu : nombre de blocs de feu, distance minimale du chemin aux feux, feux a moins de 3 blocs du chemin ;
  - l'interieur : comptes des blocs de mobilier et de decor ;
  - des coupes en plan (PNG) a des hauteurs donnees : l'interieur lu de haut.
"""
import re
import sys
from collections import deque
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from read_wreck import World, volume  # noqa: E402

PASS_EXACT = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:light", "minecraft:short_grass", "minecraft:tall_grass",
              "minecraft:snow", "minecraft:redstone_wire", "minecraft:tripwire", "minecraft:lever"}
PASS_RX = re.compile(r"(_button|torch|_sign|flower|sapling|fern|_carpet|vine|_pressure_plate|banner|sliding_door|_door|_trapdoor)$")  # a door opens when walked into
FIRE = {"minecraft:fire", "minecraft:soul_fire"}


def passable(name):
    return name in PASS_EXACT or bool(PASS_RX.search(name))


def parse_log(path):
    text = Path(path).read_text(encoding="utf-8", errors="replace")
    line = [l for l in text.splitlines() if "Meridian wreck planned" in l]
    if not line:
        raise SystemExit("pas de ligne 'Meridian wreck planned' dans le log")
    line = line[-1]

    def pos(label):
        m = re.search(label + r" BlockPos\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\}", line)
        return tuple(int(v) for v in m.groups()) if m else None

    barrels_part = re.search(r"barrels \[(.*?)\], capsule", line)
    barrels = [tuple(int(v) for v in m) for m in re.findall(r"BlockPos\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\}", barrels_part.group(1))] if barrels_part else []
    return {"wake": pos("wake cell"), "dome": pos("dome spawn"), "crash": pos("crash"), "capsule": pos("capsule"), "barrels": barrels}


class Grid:
    def __init__(self, world, x0, x1, y0, y1, z0, z1):
        self.x0, self.y0, self.z0 = x0, y0, z0
        self.vol, self.names = volume(world, x0, x1, y0, y1, z0, z1)
        self.solid = np.array([not passable(n) for n in self.names])
        self.fire = np.array([n in FIRE for n in self.names])

    def inside(self, x, y, z):
        return 0 <= x - self.x0 < self.vol.shape[0] and 0 <= y - self.y0 < self.vol.shape[1] and 0 <= z - self.z0 < self.vol.shape[2]

    def name(self, x, y, z):
        return self.names[self.vol[x - self.x0, y - self.y0, z - self.z0]] if self.inside(x, y, z) else "minecraft:air"

    def is_solid(self, x, y, z):
        return bool(self.solid[self.vol[x - self.x0, y - self.y0, z - self.z0]]) if self.inside(x, y, z) else False

    def is_fire(self, x, y, z):
        return bool(self.fire[self.vol[x - self.x0, y - self.y0, z - self.z0]]) if self.inside(x, y, z) else False

    def free2(self, x, y, z):
        return not self.is_solid(x, y, z) and not self.is_solid(x, y + 1, z) and not self.is_fire(x, y, z) and not self.is_fire(x, y + 1, z)

    def standing(self, x, y, z):
        return self.free2(x, y, z) and self.is_solid(x, y - 1, z)


def bfs(grid, start):
    prev = {start: None}
    queue = deque([start])
    while queue:
        cur = queue.popleft()
        x, y, z = cur
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (1, 0, -1, -2, -3):
                nxt = (x + dx, y + dy, z + dz)
                if nxt in prev or not grid.inside(*nxt):
                    continue
                if not grid.standing(*nxt):
                    continue
                if dy == 1 and (grid.is_solid(x, y + 2, z) or grid.is_fire(x, y + 2, z)):
                    continue
                if dy < 0 and not all(not grid.is_solid(x + dx, y + k, z + dz) and not grid.is_fire(x + dx, y + k, z + dz) for k in range(dy, 2)):  # walk in at the old level (feet y, head y+1), then drop
                    continue
                prev[nxt] = cur
                queue.append(nxt)
                break
    return prev


def path_to(prev, goal):
    out = []
    cur = goal
    while cur is not None:
        out.append(cur)
        cur = prev[cur]
    return out[::-1]


COLORS = [
    (re.compile(r"white_concrete"), (232, 234, 238)), (re.compile(r"orange_concrete"), (240, 118, 24)),
    (re.compile(r"light_gray_concrete"), (160, 165, 170)), (re.compile(r"gray_concrete"), (90, 94, 100)),
    (re.compile(r"black_concrete"), (30, 30, 34)), (re.compile(r"_bed"), (200, 40, 40)), (re.compile(r"barrel"), (200, 150, 60)),
    (re.compile(r"fire"), (255, 90, 20)), (re.compile(r"netherrack|magma"), (150, 40, 40)), (re.compile(r"glass"), (120, 190, 220)),
    (re.compile(r"iron_bars|chain"), (200, 200, 205)), (re.compile(r"iron_block|iron_trapdoor"), (215, 215, 220)),
    (re.compile(r"stairs"), (60, 60, 70)), (re.compile(r"slab|smooth_stone"), (150, 150, 150)), (re.compile(r"lamp|lantern"), (250, 230, 120)),
    (re.compile(r"ad_astra"), (150, 200, 120)), (re.compile(r"gscore"), (210, 205, 120)), (re.compile(r"blue_ice"), (110, 150, 240)),
    (re.compile(r"wall|pressure_plate"), (90, 90, 100)), (re.compile(r"campfire|hay"), (230, 190, 40)),
]


def plan_view(grid, y, out, cell=8, box=None, marks=()):
    from PIL import Image, ImageDraw
    x0, x1, z0, z1 = box or (grid.x0, grid.x0 + grid.vol.shape[0] - 1, grid.z0, grid.z0 + grid.vol.shape[2] - 1)
    img = Image.new("RGB", ((x1 - x0 + 1) * cell, (z1 - z0 + 1) * cell), (20, 22, 26))
    d = ImageDraw.Draw(img)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            n = grid.name(x, y, z)
            below = grid.name(x, y - 1, z)
            if n == "minecraft:air":
                col = (52, 54, 58) if below != "minecraft:air" else (20, 22, 26)
            else:
                col = (118, 108, 98)
                for rx, c in COLORS:
                    if rx.search(n):
                        col = c
                        break
            d.rectangle([(x - x0) * cell, (z - z0) * cell, (x - x0 + 1) * cell - 1, (z - z0 + 1) * cell - 1], fill=col)
    for (x, z, label, c) in marks:
        d.ellipse([(x - x0) * cell - 3, (z - z0) * cell - 3, (x - x0) * cell + cell + 3, (z - z0) * cell + cell + 3], outline=c, width=2)
        d.text(((x - x0) * cell + cell + 5, (z - z0) * cell), label, fill=c)
    img.save(out)


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    opts = {}
    for i, a in enumerate(sys.argv):
        if a in ("--slice", "--out") and i + 1 < len(sys.argv):
            opts[a] = sys.argv[i + 1]
    world = World(args[0])
    sites = parse_log(args[1])
    wake, dome, crash = sites["wake"], sites["dome"], sites["crash"]
    out = Path(opts.get("--out", "."))
    out.mkdir(parents=True, exist_ok=True)
    r = 72
    xs = [crash[0] - r, crash[0] + r] + ([dome[0] - 14, dome[0] + 14] if dome else [])
    zs = [crash[2] - r, crash[2] + r] + ([dome[2] - 14, dome[2] + 14] if dome else [])
    y0 = min(crash[1], dome[1] if dome else crash[1]) - 14
    y1 = max(crash[1], dome[1] if dome else crash[1]) + 40
    grid = Grid(world, min(xs), max(xs), y0, y1, min(zs), max(zs))
    print("grille", grid.vol.shape, "wake", wake, "dome", dome, "crash", crash)
    start = wake
    print("case de reveil debout :", grid.standing(*start), "| sol", grid.name(start[0], start[1] - 1, start[2]), "| pieds", grid.name(*start))
    prev = bfs(grid, start)
    print("cases atteignables :", len(prev))
    far = [c for c in prev if (c[0] - start[0]) ** 2 + (c[2] - start[2]) ** 2 >= 144 and not grid.is_solid(c[0], c[1] + 12, c[2])]
    print("sortie a 12 blocs sous ciel libre :", bool(far))

    def reach(target, radius=1.6):
        best = None
        for c in prev:
            if abs(c[1] - target[1]) <= 1 and (c[0] - target[0]) ** 2 + (c[2] - target[2]) ** 2 <= radius * radius:
                d = (c[0] - target[0]) ** 2 + (c[2] - target[2]) ** 2 + abs(c[1] - target[1])
                if best is None or d < best[0]:
                    best = (d, c)
        return best[1] if best else None

    for b in sites["barrels"]:
        c = reach(b)
        print("tonneau", b, grid.name(*b).split(":")[1], "accessible depuis", c)
    path = None
    if dome:
        c = reach(dome, 2.5)
        print("pied du dome", dome, "atteint :", c)
        if c:
            path = path_to(prev, c)
            print("longueur du chemin :", len(path), "cases")
    fires = np.argwhere(grid.fire[grid.vol])
    fires = [(int(f[0] + grid.x0), int(f[1] + grid.y0), int(f[2] + grid.z0)) for f in fires]
    print("blocs de feu :", len(fires))
    if fires:
        near = [f for f in fires if (f[0] - wake[0]) ** 2 + (f[2] - wake[2]) ** 2 < 81]
        print("feux a moins de 9 blocs de la case de reveil :", len(near))
        if path:
            md = min(min(((p[0] - f[0]) ** 2 + (p[1] - f[1]) ** 2 + (p[2] - f[2]) ** 2) ** 0.5 for f in fires) for p in path)
            close = sum(1 for f in fires if min(((p[0] - f[0]) ** 2 + (p[2] - f[2]) ** 2) ** 0.5 for p in path) < 3)
            print("distance minimale chemin-feu : %.1f ; feux a moins de 3 blocs du chemin : %d" % (md, close))
        under = {}
        for f in fires:
            n = grid.name(f[0], f[1] - 1, f[2]).split(":")[1]
            under[n] = under.get(n, 0) + 1
        print("support des feux :", under)
    # interior counts: everything of the wreck near the crash
    box = grid.vol[max(0, crash[0] - r - grid.x0):crash[0] + r - grid.x0 + 1, :, max(0, crash[2] - r - grid.z0):crash[2] + r - grid.z0 + 1]
    counts = {}
    for i, n in enumerate(grid.names):
        k = int((box == i).sum())
        if k:
            counts[n] = k
    keep = {n: k for n, k in counts.items() if re.search(r"bed|barrel|stairs|chain|lamp|lantern|ad_astra|iron_bars|trapdoor|smoker|cauldron|grindstone|pressure_plate|wall|blue_ice|netherrack|magma|fire|campfire|glass|iron_block|hay", n)}
    print("mobilier et decor :")
    for n, k in sorted(keep.items(), key=lambda kv: -kv[1]):
        print("  %6d %s" % (k, n))
    slices = [int(v) for v in opts["--slice"].split(",")] if "--slice" in opts else [wake[1], wake[1] + 3]
    marks = [(wake[0], wake[2], "reveil", (80, 255, 120))] + [(b[0], b[2], "T", (255, 200, 0)) for b in sites["barrels"]]
    if path:
        for p in path[::3]:
            marks.append((p[0], p[2], "", (80, 160, 255)))
    box2 = (crash[0] - 46, crash[0] + 46, crash[2] - 46, crash[2] + 46)
    for y in slices:
        f = out / ("plan_y%d.png" % y)
        plan_view(grid, y, f, box=box2, marks=marks)
        print("coupe", f)


if __name__ == "__main__":
    main()
