"""Simulation de marche (physique du joueur de Minecraft, hauteur de marche 0,6, sans saut) dans un puits en colimacon.

Usage :
  python tools/worldgen/simulation_marche.py synth          compare l'ancienne orientation des marches (face a la marche suivante) et la nouvelle (face au sens de l'arrivee)
Le module est aussi utilise par l'analyse des puits d'un monde de test (classe Sim : marche dans les blocs reels).

La collision recopie Entity.collide : on bouge d'abord en Y, puis sur l'axe le plus long de X/Z ; si un obstacle bloque
l'horizontale et qu'on est au sol, on essaie de monter de 0,6 et d'avancer (marche d'un demi-bloc).
"""
import sys, os, math, json
sys.path.insert(0, os.path.dirname(__file__))

EPS = 1e-7
STEP = 0.6
W, H = 0.6, 1.8
RING = [(-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0)]
DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def boxes_of(name, x, y, z):
    """Boites de collision (xmin,ymin,zmin,xmax,ymax,zmax) du bloc `name` (avec ses proprietes) a la case (x,y,z)."""
    base = name.split("[")[0]
    props = {}
    if "[" in name:
        for kv in name.rstrip("]").split("[")[1].split(","):
            k, v = kv.split("=")
            props[k] = v
    if base in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void") or "carpet" in base:
        return []
    if "lantern" in base:
        return [(x + .3125, y, z + .3125, x + .6875, y + .5625, z + .6875)] if props.get("hanging") != "true" else []
    if base.endswith("_stairs"):
        f = props.get("facing", "north")
        half = props.get("half", "bottom")
        lo = [(x, y, z, x + 1, y + .5, z + 1)] if half == "bottom" else [(x, y + .5, z, x + 1, y + 1, z + 1)]
        yy = (y + .5, y + 1) if half == "bottom" else (y, y + .5)
        up = {"east": (x + .5, yy[0], z, x + 1, yy[1], z + 1), "west": (x, yy[0], z, x + .5, yy[1], z + 1),
              "south": (x, yy[0], z + .5, x + 1, yy[1], z + 1), "north": (x, yy[0], z, x + 1, yy[1], z + .5)}[f]
        return lo + [up]
    if base.endswith("fence_gate"):
        if props.get("open") == "true":
            return []
        if props.get("facing") in ("north", "south"):
            return [(x, y, z + .375, x + 1, y + 1.5, z + .625)]
        return [(x + .375, y, z, x + .625, y + 1.5, z + 1)]
    if base in ("minecraft:iron_bars",) or base.endswith("_wall"):
        return [(x + .375, y, z + .375, x + .625, y + 1.5, z + .625)]
    if "ad_astra" in base and "lamp" in base:
        return []
    return [(x, y, z, x + 1, y + 1, z + 1)]


class Sim:
    def __init__(self, block):
        self.block = block  # f(x,y,z) -> name

    def collect(self, box, move):
        x0, y0, z0, x1, y1, z1 = box
        x0 += min(move[0], 0); x1 += max(move[0], 0)
        y0 += min(move[1], 0); y1 += max(move[1], 0)
        z0 += min(move[2], 0); z1 += max(move[2], 0)
        out = []
        for bx in range(math.floor(x0) - 1, math.floor(x1) + 2):
            for by in range(math.floor(y0) - 1, math.floor(y1) + 2):
                for bz in range(math.floor(z0) - 1, math.floor(z1) + 2):
                    out.extend(boxes_of(self.block(bx, by, bz), bx, by, bz))
        return out

    @staticmethod
    def sweep(box, move, others):
        order = [1] + ([2, 0] if abs(move[0]) < abs(move[2]) else [0, 2])
        box = list(box)
        res = [0.0, 0.0, 0.0]
        for a in order:
            d = move[a]
            if d == 0:
                continue
            o1, o2 = [i for i in range(3) if i != a]
            for ob in others:
                if box[o1 + 3] - EPS <= ob[o1] or box[o1] + EPS >= ob[o1 + 3] or box[o2 + 3] - EPS <= ob[o2] or box[o2] + EPS >= ob[o2 + 3]:
                    continue
                if d > 0 and box[a + 3] <= ob[a] + EPS:
                    d = min(d, ob[a] - box[a + 3])
                elif d < 0 and box[a] >= ob[a + 3] - EPS:
                    d = max(d, ob[a + 3] - box[a])
            res[a] = d
            box[a] += d
            box[a + 3] += d
        return tuple(res)

    def collide_bb(self, box, move):
        return self.sweep(box, move, self.collect(box, move))

    def collide(self, box, move, on_ground):
        v = self.collide_bb(box, move)
        xd = move[0] != v[0]; yd = move[1] != v[1]; zd = move[2] != v[2]
        ground = on_ground or (yd and move[1] < 0)
        if ground and (xd or zd):
            v1 = self.collide_bb(box, (move[0], STEP, move[2]))
            ex = (box[0] + min(move[0], 0), box[1], box[2] + min(move[2], 0), box[3] + max(move[0], 0), box[4], box[5] + max(move[2], 0))
            v2 = self.collide_bb(ex, (0, STEP, 0))
            if v2[1] < STEP:
                moved = (box[0] + v2[0], box[1] + v2[1], box[2] + v2[2], box[3] + v2[0], box[4] + v2[1], box[5] + v2[2])
                v3 = self.collide_bb(moved, (move[0], 0, move[2]))
                v3 = (v3[0] + v2[0], v3[1] + v2[1], v3[2] + v2[2])
                if v3[0] ** 2 + v3[2] ** 2 > v1[0] ** 2 + v1[2] ** 2:
                    v1 = v3
            if v1[0] ** 2 + v1[2] ** 2 > v[0] ** 2 + v[2] ** 2:
                moved = (box[0] + v1[0], box[1] + v1[1], box[2] + v1[2], box[3] + v1[0], box[4] + v1[1], box[5] + v1[2])
                down = self.collide_bb(moved, (0, -v1[1] + move[1], 0))
                return (v1[0] + down[0], v1[1] + down[1], v1[2] + down[2])
        return v

    def walk(self, start, waypoints, speed=0.216, max_ticks=400):
        """Marche de `start` (x,y,z des pieds) vers chaque point (x,z) a tour de role. Renvoie (ok, trace, raison)."""
        x, y, z = start
        vy = 0.0
        ground = True
        trace = []
        for (tx, tz) in waypoints:
            ticks = 0
            while True:
                dx, dz = tx - x, tz - z
                dist = math.hypot(dx, dz)
                if dist < 0.12:
                    break
                ticks += 1
                if ticks > max_ticks:
                    return False, trace, f"bloque en ({x:.2f},{y:.2f},{z:.2f}) vers ({tx:.2f},{tz:.2f})"
                s = min(speed, dist)
                move = (dx / dist * s, vy, dz / dist * s)
                box = (x - W / 2, y, z - W / 2, x + W / 2, y + H, z + W / 2)
                a = self.collide(box, move, ground)
                x += a[0]; y += a[1]; z += a[2]
                ground = a[1] != move[1] and move[1] < 0
                vy = 0.0 if a[1] != move[1] else vy
                vy = (vy - 0.08) * 0.98
                trace.append((round(x, 2), round(y, 2), round(z, 2)))
        return True, trace, ""


def synth(facing_mode, steps=12, bside=5, lateral=0.0):
    """Puits synthetique : memes cellules que ShaftPiece. facing_mode 'next' (ancien) ou 'arrival' (nouveau)."""
    b = bside
    cell = [RING[(b - 1 - i) % 8] for i in range(steps + 1)]
    blocks = {}
    for i in range(steps + 1):
        cx, cz = cell[i]
        prev = cell[i - 1] if i > 0 else RING[b]
        nxt = cell[i + 1] if i < steps else None
        if facing_mode == "arrival":
            d = (cx - prev[0], cz - prev[1])
        else:
            d = (nxt[0] - cx, nxt[1] - cz) if nxt else (cx, cz)
        f = [k for k, v in DIRS.items() if v == (d[0] if abs(d[0]) >= abs(d[1]) and d[0] else 0, d[1] if not (abs(d[0]) >= abs(d[1]) and d[0]) else 0)] or ["north"]
        blocks[(cx, i, cz)] = f"minecraft:stone_stairs[facing={f[0]},half=bottom,shape=straight]"
    for x in range(-2, 3):
        for z in range(-2, 3):
            if abs(x) == 2 or abs(z) == 2:
                for y in range(-1, steps + 6):
                    blocks[(x, y, z)] = "minecraft:stone"
            elif x == 0 and z == 0:
                for y in range(-1, steps + 6):
                    blocks[(x, y, z)] = "minecraft:stone"
            blocks.setdefault((x, -1, z), "minecraft:stone")

    def block(x, y, z):
        return blocks.get((x, y, z), "minecraft:air")
    # le sol de la salle : y = -1 plein ; la salle est ouverte autour de la couche 0 (pas de murs sous la couche 0)
    for x in range(-2, 3):
        for z in range(-2, 3):
            if abs(x) == 2 or abs(z) == 2:
                for y in range(0, 1):
                    blocks.pop((x, y, z), None)
    sim = Sim(block)
    way = RING[b]
    start = (way[0] + 0.5, 0.0, way[1] + 0.5)
    wps = [(cell[i][0] + 0.5 + lateral * (1 if False else 0), cell[i][1] + 0.5) for i in range(steps + 1)]
    return sim, start, wps, cell


if __name__ == "__main__":
    if sys.argv[1] == "synth":
        for mode in ("next", "arrival"):
            res = []
            for bside in (1, 3, 5, 7):
                sim, start, wps, cell = synth(mode, 14, bside)
                ok, trace, why = sim.walk(start, wps)
                res.append((bside, ok, round(trace[-1][1], 2) if trace else None, why))
            print(mode, res)
