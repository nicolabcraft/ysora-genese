"""Un vaisseau de maquette : deux troncons (avant, arriere) voxelises depuis la vraie coque, des primitives d'amenagement, les plans,
les rendus isometriques et les controles (chemin du reveil a la sortie, comptes). Voir maquette_interieur.py."""
import json
import math
import random
from collections import Counter, deque
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

import maq_voxel as mv

HERE = Path(__file__).resolve().parent
MODELS = HERE / "models"
FRONT_OFF, REAR_OFF = 4, -29           # z du troncon -> z de la scene (nez vers +z, un trou de 4 cases a la cassure)
FLOOR, DECK, UPPER = -4, 0, 1          # sol du pont bas (y des pieds), dalle entre les ponts, sol du pont haut
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
D = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}  # (dx, dz)
FONT = None
CAT = {"coque": (52, 56, 66), "cloison": (214, 218, 224), "dalle": (96, 102, 114), "sol": (96, 102, 114), "siege": (241, 196, 60), "table": (176, 120, 64),
       "lit": (110, 170, 235), "console": (64, 190, 200), "equipement": (210, 84, 74), "conteneur": (234, 134, 40), "tonneau": (150, 100, 60),
       "escalier": (96, 196, 120), "porte": (80, 200, 255), "debris": (130, 132, 140), "lampe": (255, 240, 170)}
LEGEND = [("cloison", "cloison"), ("siege", "siège"), ("table", "table"), ("lit", "couchette"), ("console", "pupitre"), ("equipement", "machine, établi"),
          ("conteneur", "conteneur"), ("tonneau", "tonneau de butin"), ("escalier", "escalier"), ("debris", "débris"), ("coque", "coque")]


def h(x, y, z, salt=0):
    v = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    return ((v * 2246822519) & 0xFFFFFFFF) / 4294967296.0


def font(size):
    for p in ("C:/Windows/Fonts/segoeui.ttf", "C:/Windows/Fonts/arial.ttf"):
        try:
            return ImageFont.truetype(p, size)
        except OSError:
            pass
    return ImageFont.load_default()


def shell_block(mat, x, y, z, near_tear):
    r = h(x, y, z, 2)
    if mat == "glass":
        return "minecraft:glass" if h(x, y, z, 1) < 0.92 else None
    if h(x, y, z, 1) > 0.985:
        return None
    if near_tear < 3 and h(x, y, z, 1) < 0.3:
        return "minecraft:black_concrete" if h(x, y, z, 1) < 0.12 else "minecraft:gray_concrete"
    return {"orange": "minecraft:orange_concrete" if r < 0.85 else "minecraft:orange_terracotta", "plate": "gscore:hull_plating",
            "gray": "minecraft:gray_concrete" if r < 0.7 else "minecraft:light_gray_concrete", "dark": "minecraft:black_concrete",
            "metal": "minecraft:iron_bars"}.get(mat, "minecraft:white_concrete" if r < 0.84 else "minecraft:light_gray_concrete")


class Piece:
    def __init__(self, name, file, zoff, length, torn_start, seed):
        self.name, self.zoff, self.length = name, zoff, length
        self.inside, self.blocks, self.rooms, self.doors, self.cut = set(), {}, [], [], set()
        rnd = random.Random(seed)
        raw = [rnd.randint(0, 6) for _ in range(24)]
        jag = [(raw[i - 1] + 2 * raw[i] + raw[(i + 1) % 24]) / 4.0 for i in range(24)]
        for line in (MODELS / file).read_text(encoding="utf-8").splitlines():
            if line.startswith("#"):
                continue
            x, y, z, kind, mat = line.split()
            x, y, z = int(x), int(y), int(z)
            if kind == "O":
                continue
            phi = math.atan2(x + 0.5, y + 0.5)
            t = z + 0.5
            f = jag[int(((phi + math.pi) / (2 * math.pi) * 24)) % 24]
            if (torn_start and t < f) or (not torn_start and t >= length - f):
                self.cut.add((x, y, z))
                continue
            if kind == "I":
                self.inside.add((x, y, z))
            elif kind == "F":
                self.blocks[(x, y, z)] = "minecraft:smooth_stone" if h(x, y, z, 2) < 0.25 else "minecraft:smooth_stone_slab[type=top]"
            else:
                near = min(t if torn_start else 99, (length - t) if not torn_start else 99)
                b = shell_block(mat, x, y, z, near)
                if b:
                    self.blocks[(x, y, z)] = b
        self.hull = set(self.blocks)
        self.tags = Counter()
        self.cat = {}
        self.keep = set()

    # ---- bases
    def free(self, x, y, z):
        return (x, y, z) in self.inside and (x, y, z) not in self.blocks

    def put(self, x, y, z, b, force=False, cat=None):
        if b is None or (x, y, z) not in self.inside or (not force and (x, y, z) in self.blocks):
            return False
        self.blocks[(x, y, z)] = b
        if cat:
            self.cat[(x, y, z)] = cat
        return True

    def fill(self, x0, x1, y0, y1, z0, z1, b):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.put(x, y, z, b)

    def feet(self, x, z, upper=False):
        if upper:
            return UPPER
        return FLOOR if (x, FLOOR, z) in self.inside else FLOOR + 1

    def floor_put(self, x, z, block, dy=0, tag=None):
        """Pose sur le sol du troncon a cet endroit, ou le plus proche de l'axe si la coque est plus etroite (arriere des tuyeres)."""
        for step in range(4):
            xx = x + (step if x < 0 else -step)
            y = self.feet(xx, z)
            if self.put(xx, y + dy, z, block):
                if tag:
                    self.tags[tag] += 1
                return xx
        return None

    def room(self, name, deck, z0, z1, x0=-5, x1=4):
        self.rooms.append({"nom": name, "pont": deck, "z0": z0, "z1": z1, "x0": x0, "x1": x1, "piece": self.name})

    # ---- structure
    def wall_z(self, z, y0, y1, x0=-5, x1=4, gaps=(), door=None, mat="white", torn=0.0):
        """Cloison en travers (plan x, hauteur y0..y1) a z ; `gaps` : x laisses libres (porte), `door` : bloc de porte pose dans la trouee."""
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                if x in gaps:
                    if door and y in (y0, y0 + 1):
                        self.put(x, y, z, door.format(f="south", half="lower" if y == y0 else "upper"))
                    elif y > y0 + 2:
                        self.put(x, y, z, "minecraft:black_concrete")
                    continue
                r = h(x, y, z, 61)
                if r < torn or (y >= y1 - 1 and r < 0.3 * (1 + torn)):
                    continue
                self.put(x, y, z, self.wall_block(mat, r, y - y0), cat='cloison')

    def wall_x(self, x, y0, y1, z0, z1, gaps=(), door=None, mat="white", torn=0.0, facing="east"):
        for z in range(z0, z1 + 1):
            for y in range(y0, y1 + 1):
                if z in gaps:
                    if door and y in (y0, y0 + 1):
                        self.put(x, y, z, door.format(f=facing, half="lower" if y == y0 else "upper"))
                    elif y > y0 + 2:
                        self.put(x, y, z, "minecraft:black_concrete")
                    continue
                r = h(x, y, z, 62)
                if r < torn or (y >= y1 - 1 and r < 0.3 * (1 + torn)):
                    continue
                self.put(x, y, z, self.wall_block(mat, r, y - y0), cat='cloison')

    @staticmethod
    def wall_block(mat, r, dy):
        if mat == "glass":
            return "minecraft:glass"
        if mat == "bars":
            return "minecraft:iron_bars"
        if mat == "dark":
            return "minecraft:gray_concrete"
        if dy == 0 and r > 0.35:
            return "minecraft:orange_concrete"
        return "minecraft:light_gray_concrete" if r < 0.2 else "minecraft:white_concrete"

    def door(self, x, z, y, facing, kind="malisisdoorsreborn:laboratory_door", hinge="left", opened=True):
        for dy, half in ((0, "lower"), (1, "upper")):
            self.put(x, y + dy, z, f"{kind}[facing={facing},half={half},hinge={hinge},open={'true' if opened else 'false'}]", force=True, cat="porte")
        self.doors.append({"x": x, "z": z, "y": y, "piece": self.name, "bloc": kind})

    def deck(self, z0, z1, x0=-5, x1=4, y=DECK, skip=()):
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1):
                if (x, z) not in skip:
                    self.put(x, y, z, "ad_astra:iron_plateblock" if h(x, y, z, 3) < 0.7 else "minecraft:gray_concrete", cat="dalle")

    # ---- mobilier
    def seat(self, x, z, looks, upper=False, kind="minecraft:polished_blackstone_stairs", y=None):
        y = self.feet(x, z, upper) if y is None else y
        loose = h(x, y, z, 64) < 0.12
        if kind.startswith("mcwfurnitures"):
            ok = self.put(x, y, z, f"{kind}[facing={looks}]", cat="siege")
        else:
            ok = self.put(x, y, z, f"{kind}[facing={OPP[looks]},half={'top' if loose else 'bottom'}]", cat="siege")
        self.tags["siege"] += ok
        return ok

    def table(self, x, z, upper=False, y=None, top="mcw"):
        y = self.feet(x, z, upper) if y is None else y
        if top == "mcw":
            ok = self.put(x, y, z, "mcwfurnitures:warped_table", cat="table")
        else:
            ok = self.put(x, y, z, "minecraft:polished_blackstone_wall", cat="table")
            self.put(x, y + 1, z, top, cat="table")
        self.tags["table"] += ok

    def bed(self, x, z, head, color="orange", upper=False, y=None):
        y = self.feet(x, z, upper) if y is None else y
        dx, dz = D[head]
        fx, fz = x - dx, z - dz
        if not (self.free(x, y, z) and self.free(fx, y, fz)):
            return False
        self.blocks[(x, y, z)] = f"minecraft:{color}_bed[facing={head},part=head]"
        self.blocks[(fx, y, fz)] = f"minecraft:{color}_bed[facing={head},part=foot]"
        self.cat[(x, y, z)] = self.cat[(fx, y, fz)] = "lit"
        self.tags["lit"] += 1
        return True

    def console(self, x0, x1, z, y, face="south", screens=True):
        for x in range(x0, x1 + 1):
            if self.put(x, y, z, "minecraft:black_concrete", cat="console"):
                r = h(x, y, z, 67)
                self.put(x, y + 1, z, "minecraft:cyan_stained_glass" if r < 0.45 else "ad_astra:radio" if r < 0.6 else "minecraft:sea_lantern" if r < 0.7 else None)
                self.tags["console"] += 1

    def container(self, x, z, height, n, floor_y=FLOOR):
        col = ["minecraft:orange_concrete", "minecraft:light_gray_concrete", "minecraft:white_concrete"][n % 3]
        for dx in range(2):
            for dz in range(2):
                for y in range(floor_y, floor_y + height):
                    if h(x + dx, y, z + dz, 71) > 0.05:
                        self.put(x + dx, y, z + dz, "minecraft:black_concrete" if y == floor_y + height - 1 and (dx + dz) % 2 == 0 else col, cat="conteneur")
        self.tags["conteneur"] += 1

    def lamp(self, x, y, z, lit=None):
        lit = (h(x, y, z, 5) < 0.3) if lit is None else lit
        self.put(x, y, z, "minecraft:sea_lantern" if lit else "minecraft:redstone_lamp[lit=false]", cat="lampe")
        self.tags["lampe allumee" if lit else "lampe cassee"] += 1

    def hang(self, x, z, y_top, n=1, lamp=True):
        for k in range(n):
            self.put(x, y_top - k, z, "minecraft:chain[axis=y]")
        if lamp:
            self.lamp(x, y_top - n, z)

    def rubble(self, z0, z1, x0, x1, y, n, seed=1):
        rnd = random.Random(seed * 1000 + z0)
        for _ in range(n):
            x, z = rnd.randint(x0, x1), rnd.randint(z0, z1)
            if (x, z) in self.keep:
                continue
            yy = self.feet(x, z) if y is None else y
            k = rnd.random()
            if x in (-2, -1, 0, 1) and k >= 0.6:
                k = 0.2
            if k < 0.35:
                self.put(x, yy, z, "minecraft:smooth_stone_slab[type=bottom]")
            elif k < 0.6:
                self.put(x, yy, z, "minecraft:iron_trapdoor[facing=north,half=bottom,open=false]")
            elif k < 0.85:
                self.put(x, yy, z, "minecraft:gray_concrete")
                self.put(x, yy + 1, z, "minecraft:iron_bars" if rnd.random() < 0.5 else None)
            else:
                self.put(x, yy, z, "minecraft:iron_bars")
                self.put(x, yy + 1, z, "minecraft:iron_bars")

    def breach(self, x_side, z0, z1, y0, y1):
        """Un trou dans la coque, bords dechiquetes."""
        for (x, y, z) in list(self.hull):
            if (x == x_side or x == x_side + (1 if x_side < 0 else -1)) and z0 <= z <= z1 and y0 <= y <= y1 and h(x, y, z, 5) > 0.2 + 0.5 * (abs(y - (y0 + y1) / 2) / max(1, (y1 - y0) / 2)):
                self.blocks.pop((x, y, z), None)


class Ship:
    def __init__(self):
        self.front = Piece("avant", "hull_front.txt", FRONT_OFF, 43.2, True, 11)
        self.rear = Piece("arriere", "hull_rear.txt", REAR_OFF, 28.7, False, 23)
        self.pieces = [self.front, self.rear]
        self.world = {}

    # ---- monde global
    def merge(self):
        self.world = {}
        for p in self.pieces:
            for (x, y, z), b in p.blocks.items():
                self.world[(x, y, z + p.zoff)] = b

    # ---- controles
    def passable(self, p, x, y, z):
        b = p.blocks.get((x, y, z))
        if b is None:
            return (x, y, z) in p.inside
        return any(k in b for k in ("_door", "_curtain", "pressure_plate", "carpet", "_button", "ladder", "sliding", "stairs", "slab[type=bottom]"))

    def solid_below(self, p, x, y, z):
        b = p.blocks.get((x, y - 1, z))
        return b is not None and not any(k in b for k in ("_curtain", "pressure_plate_x"))

    def walk(self, p, start, goal):
        """Parcours simule (pas de cote, montee d'un bloc, chute de 3 au plus, 2 cases de haut) ; retourne (chemin ou None, atteints)."""
        seen = {start: None}
        q = deque([start])
        while q:
            c = q.popleft()
            if goal(c):
                path = []
                while c:
                    path.append(c)
                    c = seen[c]
                return path[::-1], seen
            x, y, z = c
            for dx, dz in D.values():
                nx, nz = x + dx, z + dz
                for dy in (1, 0, -1, -2, -3):
                    ny = y + dy
                    if (nx, ny, nz) in seen or not (self.solid_below(p, nx, ny, nz) or "stairs" in p.blocks.get((nx, ny, nz), "")):
                        continue
                    if self.passable(p, nx, ny, nz) and self.passable(p, nx, ny + 1, nz) and (dy <= 0 or self.passable(p, x, y + 1, z) and self.passable(p, x, y + 2, z)):
                        seen[(nx, ny, nz)] = c
                        q.append((nx, ny, nz))
                        break
            if "ladder" in p.blocks.get((x, y, z), "") and self.passable(p, x, y + 1, z) and (x, y + 1, z) not in seen:
                seen[(x, y + 1, z)] = c
                q.append((x, y + 1, z))
        return None, seen

    def report(self, folder, layout):
        self.merge()
        p = self.front
        start = layout.get("wake", (-2, FLOOR, 15))
        path, seen = self.walk(p, start, lambda c: c[2] <= 2)
        _, allf = self.walk(p, start, lambda c: False)
        _, allr = self.walk(self.rear, (-2, FLOOR, 21), lambda c: False)
        reach = {}
        for pc, cells in ((self.front, allf), (self.rear, allr)):
            for r in pc.rooms:
                y0 = UPPER if r["pont"] == "haut" else FLOOR
                reach[r["nom"] + " (" + pc.name + ")"] = any((c[1] >= DECK) == (r["pont"] == "haut") and r["z0"] <= c[2] <= r["z1"] and r["x0"] <= c[0] <= r["x1"] for c in cells)
        tags = Counter()
        for pc in self.pieces:
            tags.update(pc.tags)
        ids = Counter(b.split("[")[0] for pc in self.pieces for c, b in pc.blocks.items() if c not in pc.hull)
        lines = [f"Option {layout['id']} : {layout['nom']}", f"chemin du reveil {start} vers la cassure : " + (f"OK, {len(path)} cases" if path else "BLOQUE"),
                 f"cases atteignables depuis le reveil (troncon avant) : {len(allf)}, dont {sum(1 for c in allf if c[1] >= DECK)} sur le pont haut ; troncon arriere depuis son bord casse : {len(allr)}, dont {sum(1 for c in allr if c[1] >= DECK)} sur le pont haut",
                 "pieces atteignables : " + ", ".join(f"{k} {'oui' if v else 'NON'}" for k, v in reach.items()), "comptes : " + ", ".join(f"{k} {v}" for k, v in sorted(tags.items())),
                 f"blocs de mobilier et de cloisons : {sum(ids.values())}", "", "blocs utilises :"]
        lines += [f"  {k} x{v}" for k, v in sorted(ids.items())]
        miss = sorted({i for i in ids if mv.texture(mv.boxes(i)[0][1][1]) is None and not i.startswith('malisisdoorsreborn')})
        lines += ["", "sans texture (couleur unie dans le rendu) : " + (", ".join(miss) or "aucun")]
        (folder / "controle.txt").write_text("\n".join(lines), encoding="utf-8")
        (folder / "pieces.json").write_text(json.dumps({"id": layout["id"], "nom": layout["nom"], "pieces": [r for pc in self.pieces for r in pc.rooms],
                                                          "portes": [d for pc in self.pieces for d in pc.doors], "comptes": dict(tags)}, ensure_ascii=False, indent=1), encoding="utf-8")
        if not path:
            raise SystemExit("chemin du reveil bloque : " + str(layout["id"]))

    # ---- plans
    def plan(self, upper):
        cell, margin, top = 24, 18, 54
        zs = [(REAR_OFF + 6), FRONT_OFF + 30]
        n = zs[1] - zs[0] + 1
        W, H = n * cell + 2 * margin, 11 * cell + top + margin + 14
        img = Image.new("RGB", (W, H), (22, 24, 29))
        d = ImageDraw.Draw(img)
        fnt, small = font(15), font(12)
        yr = range(4, -6, -1) if upper else range(-1, -6, -1)
        def cat_of(p, c, b):
            if c in p.cat:
                return p.cat[c]
            if c in p.hull:
                return "coque"
            if "stairs" in b and "iron_plating" in b:
                return "escalier"
            if "_bed" in b:
                return "lit"
            if "barrel" in b:
                return "tonneau"
            if any(k in b for k in ("iron_bars", "chain", "trapdoor", "slab[type=bottom]")) or b.endswith("gray_concrete"):
                return "debris"
            return "equipement"

        def col(p, x, z):
            for y in yr:
                b = p.blocks.get((x, y, z))
                if b:
                    k = cat_of(p, (x, y, z), b)
                    if upper and y < DECK:
                        return tuple(int(c * 0.4) for c in CAT[k]), True
                    if not upper and y == DECK:
                        continue
                    if k == "dalle":
                        return CAT["sol"], False
                    if k == "lampe":
                        continue
                    return CAT[k], False
            return None, False
        for p in self.pieces:
            for z in range(0, 31):
                for x in range(-6, 5):
                    c, dim = col(p, x, z)
                    if c is None and not any((x, y, z) in p.inside for y in range(-5, 5)):
                        continue
                    px = margin + (z + p.zoff - zs[0]) * cell
                    py = top + (x + 6) * cell
                    if px < margin - cell or px > W - margin:
                        continue
                    d.rectangle([px, py, px + cell - 1, py + cell - 1], fill=c or (60, 64, 72), outline=(30, 33, 38))
        for p in self.pieces:
            for r in p.rooms:
                if (r["pont"] == "haut") != upper:
                    continue
                px0 = margin + (r["z0"] + p.zoff - zs[0]) * cell
                px1 = margin + (r["z1"] + 1 + p.zoff - zs[0]) * cell
                py0, py1 = top + (r["x0"] + 6) * cell, top + (r["x1"] + 7) * cell
                d.rectangle([px0, py0, px1, py1], outline=(223, 117, 38), width=3)
                tw = d.textlength(r["nom"], font=small)
                cx, cy = (px0 + px1) / 2, (py0 + py1) / 2
                if tw > px1 - px0:
                    r2 = r["nom"].split(" ")
                    txt = "\n".join([" ".join(r2[: len(r2) // 2]), " ".join(r2[len(r2) // 2:])]) if len(r2) > 1 else r["nom"]
                else:
                    txt = r["nom"]
                box = d.multiline_textbbox((cx, cy), txt, font=small, anchor="mm", align="center")
                d.rectangle([box[0] - 3, box[1] - 2, box[2] + 3, box[3] + 2], fill=(18, 20, 24))
                d.multiline_text((cx, cy), txt, font=small, fill=(240, 240, 240), anchor="mm", align="center")
        for p in self.pieces:
            for dr in p.doors:
                if (dr["y"] >= UPPER) != upper:
                    continue
                px = margin + (dr["z"] + p.zoff - zs[0]) * cell
                py = top + (dr["x"] + 6) * cell
                d.rectangle([px + 3, py + 3, px + cell - 4, py + cell - 4], fill=(80, 200, 255))
        d.text((margin, 10), "Pont haut (cabines, galeries)" if upper else "Pont bas (rez-de-coque)", font=fnt, fill=(235, 235, 235))
        d.text((margin, 30), "Nez a droite. Cadre orange : piece. Carre bleu : porte. Couleur : le bloc vu de dessus.", font=small, fill=(150, 156, 166))
        lx = margin
        for k, label in LEGEND:
            d.rectangle([lx, H - 22, lx + 12, H - 10], fill=CAT[k])
            d.text((lx + 17, H - 24), label, font=small, fill=(190, 196, 206))
            lx += 26 + int(d.textlength(label, font=small)) + 14
        return img

    # ---- rendus
    def render_all(self, folder, layout):
        self.merge()
        glob_hull = {(x, y, z + p.zoff) for p in self.pieces for (x, y, z) in p.hull}
        for name, p in (("avant", self.front), ("arriere", self.rear)):
            lo, hi = p.zoff, p.zoff + 31
            r = mv.Renderer(self.world, yaw=30, elev=44, scale=30)
            near = lambda x, y, z: (x, y, z) in glob_hull and x >= 4 and y >= FLOOR
            for tag, ymax in (("bas", -3), ("haut", 3)):
                r.render(lambda x, y, z, ymax=ymax: lo <= z <= hi and y <= ymax and not near(x, y, z)).save(folder / f"iso_{tag}_{name}.png")
        zc = layout.get("coupe", 18) + (REAR_OFF if layout.get("coupe_arriere") else FRONT_OFF)
        rc = mv.Renderer(self.world, yaw=-34, elev=30, scale=34)
        rc.render(lambda x, y, z: zc <= z <= zc + layout.get("coupe_long", 7) and not (x >= 3 and y >= FLOOR and (x, y, z) in glob_hull)).save(folder / "coupe.png")
        self.plan(False).save(folder / "plan_bas.png")
        self.plan(True).save(folder / "plan_haut.png")
