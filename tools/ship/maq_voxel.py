"""Rendu isometrique de blocs Minecraft (sans lancer le jeu) pour les maquettes de l'interieur du vaisseau.

Un monde = {(x, y, z): "namespace:bloc[propriete=valeur,...]"}. Chaque bloc est un ou plusieurs pavés texturés (dalles, escaliers,
lits, barreaux, portes... approximés), dessinés du plus loin au plus proche, avec les vraies textures : le client Minecraft extrait
du build du mod (minecraft) et les jars du pack (ad_astra, malisisdoorsreborn, comforts...). Un bloc sans texture trouvée prend une
couleur unie (signalée dans `MISSING`).
"""
import io
import math
import re
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops, ImageDraw

VANILLA_JAR = Path("G:/dev-tmp/galactic/mod-build/moddev/artifacts/neoforge-21.1.268-client-extra-aka-minecraft-resources.jar")
MODS_DIR = Path("G:/dev-tmp/galactic/build/cache/mods")
ROOT = Path(__file__).resolve().parent.parent.parent
OWN_TEX = {
    "gscore:hull_plating": ROOT / "pack/overrides/kubejs/assets/gscore/textures/block/hull_plating.png",
    "gscore:hull_white": ROOT / "companion-mod/src/main/resources/assets/gscore/textures/block/part/hull_white.png",
}
MISSING = set()
_NAMESPACE_JARS = {}
_TEXTURES = {}


# ---------------------------------------------------------------- textures

def _index():
    if _NAMESPACE_JARS:
        return
    jars = [VANILLA_JAR] + sorted(MODS_DIR.glob("*.jar"))
    for jar in jars:
        if not jar.exists():
            continue
        try:
            names = zipfile.ZipFile(jar).namelist()
        except zipfile.BadZipFile:
            continue
        for n in names:
            m = re.match(r"assets/([^/]+)/textures/block/(.+)\.png$", n)
            if m:
                _NAMESPACE_JARS.setdefault((m.group(1), m.group(2)), jar)


def texture(ref):
    """RGBA 16 x 16 d'une texture 'ns:nom' (sous-dossier permis), ou None."""
    if ref in _TEXTURES:
        return _TEXTURES[ref]
    ns, name = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    img = None
    if f"{ns}:{name}" in OWN_TEX:
        img = Image.open(OWN_TEX[f"{ns}:{name}"]).convert("RGBA")
    else:
        _index()
        jar = _NAMESPACE_JARS.get((ns, name))
        if jar:
            data = zipfile.ZipFile(jar).read(f"assets/{ns}/textures/block/{name}.png")
            img = Image.open(io.BytesIO(data)).convert("RGBA")
    if img is not None and img.height > img.width:
        img = img.crop((0, 0, img.width, img.width))
    if img is not None and img.width != 16:
        img = img.resize((16, 16), Image.NEAREST)
    _TEXTURES[ref] = img
    return img


def average(ref):
    t = texture(ref)
    if t is None:
        return (140, 140, 150)
    a = np.asarray(t, dtype=np.float32)
    w = a[..., 3:4] / 255.0
    return tuple(int(v) for v in (a[..., :3] * w).sum((0, 1)) / max(w.sum(), 1))


# ---------------------------------------------------------------- blocks

def parse(block):
    m = re.match(r"([^\[]+)(?:\[(.*)\])?$", block)
    props = dict(p.split("=") for p in m.group(2).split(",")) if m.group(2) else {}
    bid = m.group(1)
    return (bid if ":" in bid else "minecraft:" + bid), props


# textures par face (haut, cote, bas) pour les blocs qui n'ont pas une seule texture
SPECIAL = {
    "minecraft:barrel": ("barrel_top", "barrel_side", "barrel_bottom"),
    "minecraft:smoker": ("smoker_top", "smoker_side", "smoker_bottom"),
    "minecraft:blast_furnace": ("blast_furnace_top", "blast_furnace_side", "blast_furnace_top"),
    "minecraft:furnace": ("furnace_top", "furnace_side", "furnace_top"),
    "minecraft:crafting_table": ("crafting_table_top", "crafting_table_side", "oak_planks"),
    "minecraft:smithing_table": ("smithing_table_top", "smithing_table_side", "smithing_table_bottom"),
    "minecraft:fletching_table": ("fletching_table_top", "fletching_table_side", "birch_planks"),
    "minecraft:cartography_table": ("cartography_table_top", "cartography_table_side1", "dark_oak_planks"),
    "minecraft:loom": ("loom_top", "loom_side", "loom_bottom"),
    "minecraft:grindstone": ("grindstone_round", "grindstone_side", "grindstone_round"),
    "minecraft:lectern": ("lectern_top", "lectern_sides", "lectern_base"),
    "minecraft:bookshelf": ("oak_planks", "bookshelf", "oak_planks"),
    "minecraft:chiseled_bookshelf": ("chiseled_bookshelf_top", "chiseled_bookshelf_occupied", "chiseled_bookshelf_top"),
    "minecraft:jukebox": ("jukebox_top", "jukebox_side", "jukebox_side"),
    "minecraft:note_block": ("note_block", "note_block", "note_block"),
    "minecraft:target": ("target_top", "target_side", "target_top"),
    "minecraft:observer": ("observer_top", "observer_side", "observer_top"),
    "minecraft:dispenser": ("furnace_top", "dispenser_front", "furnace_top"),
    "minecraft:dropper": ("furnace_top", "dropper_front", "furnace_top"),
    "minecraft:hopper": ("hopper_top", "hopper_outside", "hopper_outside"),
    "minecraft:composter": ("composter_top", "composter_side", "composter_bottom"),
    "minecraft:cauldron": ("cauldron_top", "cauldron_side", "cauldron_bottom"),
    "minecraft:stonecutter": ("stonecutter_top", "stonecutter_side", "stonecutter_bottom"),
    "minecraft:enchanting_table": ("enchanting_table_top", "enchanting_table_side", "enchanting_table_bottom"),
    "minecraft:daylight_detector": ("daylight_detector_top", "daylight_detector_side", "daylight_detector_side"),
    "minecraft:sea_lantern": ("sea_lantern",) * 3,
    "minecraft:tnt": ("tnt_top", "tnt_side", "tnt_bottom"),
    "minecraft:lodestone": ("lodestone_top", "lodestone_side", "lodestone_top"),
    "minecraft:redstone_lamp": ("redstone_lamp",) * 3,
    "minecraft:glowstone": ("glowstone",) * 3,
    "minecraft:blue_ice": ("blue_ice",) * 3,
    "minecraft:iron_bars": ("iron_bars",) * 3,
    "minecraft:scaffolding": ("scaffolding_top", "scaffolding_side", "scaffolding_bottom"),
    "minecraft:piston": ("piston_top", "piston_side", "piston_bottom"),
    "minecraft:sticky_piston": ("piston_top_sticky", "piston_side", "piston_bottom"),
    "minecraft:anvil": ("anvil_top", "anvil", "anvil"),
    "minecraft:smooth_stone_slab": ("smooth_stone", "smooth_stone_slab_side", "smooth_stone"),
    "minecraft:polished_blackstone_wall": ("polished_blackstone",) * 3,
    "minecraft:iron_trapdoor": ("iron_trapdoor",) * 3,
    "minecraft:ladder": ("ladder",) * 3,
    "minecraft:chain": ("chain",) * 3,
    "minecraft:brewing_stand": ("brewing_stand_base", "brewing_stand", "brewing_stand_base"),
    "minecraft:end_rod": ("end_rod",) * 3,
    "minecraft:lantern": ("lantern",) * 3,
    "minecraft:soul_lantern": ("soul_lantern",) * 3,
    "minecraft:bell": ("bell_top", "bell_side", "bell_bottom"),
    "minecraft:copper_block": ("copper_block",) * 3,
    "minecraft:iron_door": ("iron_door_top", "iron_door_bottom", "iron_door_top"),
    "minecraft:tinted_glass": ("tinted_glass",) * 3,
    "minecraft:glass": ("glass",) * 3,
    "ad_astra:radio": ("radio",) * 3,
    "ad_astra:cryo_freezer": ("cryo_freezer",) * 3,
    "ad_astra:coal_generator": ("coal_generator",) * 3,
    "ad_astra:compressor": ("compressor",) * 3,
    "ad_astra:oxygen_distributor": ("oxygen_distributor",) * 3,
    "ad_astra:moon_globe": ("globe/moon_globe",) * 3,
    "ad_astra:earth_globe": ("globe/earth_globe",) * 3,
    "ad_astra:mars_globe": ("globe/mars_globe",) * 3,
}
# les blocs d'un autre mod sans modele simple : texture de repli
FALLBACK = {
    "ad_astra:marked_iron_pillar": "ad_astra:iron_pillar",
    "ad_astra:cable_duct": "ad_astra:cable_duct",
    "ad_astra:steel_cable": "ad_astra:steel_plateblock",
    "ad_astra:nasa_workbench": "ad_astra:nasa_workbench_top",
    "gscore:hull_plating": "gscore:hull_plating",
    "minecraft:smooth_quartz": "minecraft:quartz_block_bottom",
    "malisisdoorsreborn:access_card_reader": "malisisdoorsreborn:access_card_reader_base",
}
GLASS = ("glass", "tinted_glass", "stained_glass", "iron_bars", "glass_pane", "blue_ice")
EMISSIVE = ("sea_lantern", "glowstone", "lantern", "redstone_lamp[lit=true]", "end_rod", "_industrial_lamp", "illuminant", "shroomlight",
            "froglight", "jack_o_lantern", "ad_astra:radio", "redstone_torch", "soul_torch")


def _tex_ref(bid, props, idx):
    ns, name = bid.split(":", 1)
    if bid in SPECIAL:
        t = SPECIAL[bid][idx]
        if bid == "minecraft:redstone_lamp" and props.get("lit") == "true":
            t = "redstone_lamp_on"
        return t if ":" in t else f"{ns}:{t}"
    if bid in FALLBACK and texture(FALLBACK[bid]) is not None:
        return FALLBACK[bid]
    base = name
    for suffix in ("_slab", "_stairs", "_wall", "_pressure_plate", "_button"):
        if base.endswith(suffix):
            base = base[: -len(suffix)]
    if base.endswith("_bricks") is False and texture(f"{ns}:{base}") is None:
        for alt in (base + "s", base + "_block", base + "_planks", base + "_plating", base + "_plateblock"):
            if texture(f"{ns}:{alt}") is not None:
                base = alt
                break
    if "stained_glass" in base and "pane" in base:
        base = base.replace("_pane", "")
    if base.endswith("_carpet"):
        base = base[: -len("_carpet")] + "_wool"
    if base.endswith("_bed"):
        base = base[: -len("_bed")] + "_wool"
    if base.endswith("_concrete_powder"):
        pass
    return f"{ns}:{base}"


def boxes(block):
    """[(box en 16emes, (haut, cote, bas), flags)] d'un bloc. flags : opaque (plein), glass, emit."""
    bid, props = parse(block)
    name = bid.split(":", 1)[1]
    refs = tuple(_tex_ref(bid, props, i) for i in range(3))
    emit = any(k in block for k in EMISSIVE) and "lit=false" not in block
    glass = any(k in name for k in GLASS)
    full = (0, 0, 0, 16, 16, 16)
    if bid.startswith("mcwfurnitures:"):
        wood = "minecraft:crimson_planks" if "crimson" in name else "minecraft:warped_planks"
        wr = (wood,) * 3
        fl = {"opaque": False, "glass": False, "emit": False}
        if "chair" in name:
            f = props.get("facing", "north")
            back = {"north": (2, 8, 12, 14, 18, 14), "south": (2, 8, 2, 14, 18, 4), "west": (12, 8, 2, 14, 18, 14), "east": (2, 8, 2, 4, 18, 14)}[f]
            back = tuple(min(v, 16) for v in back)
            return [((2, 0, 2, 14, 8, 14), wr, fl), (back, wr, fl)]
        if "table" in name or "desk" in name:
            return [((0, 12, 0, 16, 16, 16), wr, fl), ((6, 0, 6, 10, 12, 10), wr, fl)]
        return [(full, wr, {**fl, "opaque": True})]
    flags = {"opaque": False, "glass": glass, "emit": emit}
    facing = props.get("facing", "north")
    if name.endswith("_slab"):
        t = props.get("type", "bottom")
        if t == "double":
            return [(full, refs, {**flags, "opaque": True})]
        return [((0, 0, 0, 16, 8, 16) if t == "bottom" else (0, 8, 0, 16, 16, 16), refs, flags)]
    if name.endswith("_stairs"):
        top = props.get("half") == "top"
        base = (0, 8, 0, 16, 16, 16) if top else (0, 0, 0, 16, 8, 16)
        y0, y1 = (0, 8) if top else (8, 16)
        # facing = cote vers lequel l'escalier monte : la partie haute est de ce cote
        back = {"north": (0, y0, 0, 16, y1, 8), "south": (0, y0, 8, 16, y1, 16),
                "west": (0, y0, 0, 8, y1, 16), "east": (8, y0, 0, 16, y1, 16)}[facing]
        return [(base, refs, flags), (back, refs, flags)]
    if name.endswith("_carpet"):
        return [((0, 0, 0, 16, 1, 16), refs, flags)]
    if name.endswith("_pressure_plate"):
        return [((1, 0, 1, 15, 1, 15), refs, flags)]
    if name.endswith("_bed"):
        wool = refs[1]
        head = props.get("part") == "head"
        d = facing
        # le lit couvre 16 x 16 ; pied et tete : on dessine un matelas, des pieds, et un oreiller a la tete
        parts = [((0, 3, 0, 16, 9, 16), (wool, wool, "minecraft:dark_oak_planks"), flags),
                 ((0, 0, 0, 16, 3, 16), ("minecraft:dark_oak_planks",) * 3, flags)]
        if head:
            box = {"north": (2, 9, 1, 14, 11, 7), "south": (2, 9, 9, 14, 11, 15), "west": (1, 9, 2, 7, 11, 14), "east": (9, 9, 2, 15, 11, 14)}[d]
            parts.append((box, ("minecraft:white_wool",) * 3, flags))
        return parts
    if name in ("iron_bars",) or name.endswith("_pane"):
        return [((7, 0, 0, 9, 16, 16), refs, flags), ((0, 0, 7, 16, 16, 9), refs, flags)]
    if name == "chain":
        return [((7, 0, 7, 9, 16, 9), refs, flags)]
    if name == "end_rod":
        return [((7, 0, 7, 9, 16, 9), refs, flags)]
    if name.endswith("_wall"):
        return [((4, 0, 4, 12, 16, 12), refs, flags)]
    if name == "ladder":
        box = {"north": (0, 0, 14, 16, 16, 16), "south": (0, 0, 0, 16, 16, 2), "west": (14, 0, 0, 16, 16, 16), "east": (0, 0, 0, 2, 16, 16)}[facing]
        return [(box, refs, flags)]
    if name.endswith("_trapdoor"):
        if props.get("open") == "true":
            box = {"north": (0, 0, 13, 16, 16, 16), "south": (0, 0, 0, 16, 16, 3), "west": (13, 0, 0, 16, 16, 16), "east": (0, 0, 0, 3, 16, 16)}[facing]
        elif props.get("half") == "top":
            box = (0, 13, 0, 16, 16, 16)
        else:
            box = (0, 0, 0, 16, 3, 16)
        return [(box, refs, flags)]
    if name.endswith("_door") or name.endswith("_curtain") or "security_door" in name:
        refs = (refs[0],) * 3
        half = props.get("half", "lower")
        lower = "lower" if half == "lower" else "upper"
        ns = bid.split(":")[0]
        cands = [f"{ns}:{name}_{lower}", f"{ns}:{name}_bottom" if lower == "lower" else f"{ns}:{name}_top", f"{ns}:{name}_side",
                 f"{ns}:curtains/curtain_{name.replace('_curtain', '')}_{lower}", "minecraft:iron_door_bottom" if lower == "lower" else "minecraft:iron_door_top"]
        ref = next((c for c in cands if texture(c) is not None), "minecraft:iron_block")
        if props.get("open") == "true":
            box = {"north": (0, 0, 0, 3, 16, 16), "south": (13, 0, 0, 16, 16, 16), "west": (0, 0, 13, 16, 16, 16), "east": (0, 0, 0, 16, 16, 3)}[facing]
        else:
            box = {"north": (0, 0, 13, 16, 16, 16), "south": (0, 0, 0, 16, 16, 3), "west": (13, 0, 0, 16, 16, 16), "east": (0, 0, 0, 3, 16, 16)}[facing]
        return [(box, (ref, ref, ref), flags)]
    if name in ("lectern",):
        return [((0, 0, 0, 16, 2, 16), refs, flags), ((4, 2, 4, 12, 14, 12), refs, flags), ((0, 12, 0, 16, 16, 16), refs, flags)]
    if name == "cauldron":
        return [((0, 3, 0, 16, 16, 16), refs, flags)]
    if name in ("lantern", "soul_lantern"):
        return [((5, 0, 5, 11, 7, 11), refs, flags)]
    if name in ("anvil",):
        return [((2, 0, 2, 14, 4, 14), refs, flags), ((5, 4, 4, 11, 10, 12), refs, flags), ((0, 10, 3, 16, 16, 13), refs, flags)]
    if name in ("brewing_stand",):
        return [((7, 0, 7, 9, 14, 9), refs, flags), ((1, 0, 1, 7, 2, 7), refs, flags), ((9, 0, 1, 15, 2, 7), refs, flags), ((5, 0, 9, 11, 2, 15), refs, flags)]
    if name in ("lever", "redstone_torch", "soul_torch", "torch"):
        return [((7, 0, 7, 9, 10, 9), refs, flags)]
    if name.endswith("_button"):
        return [((5, 5, 14, 11, 11, 16), refs, flags)]
    if name.endswith("flag") or name.endswith("_banner"):
        return [((2, 0, 14, 14, 16, 16), refs, flags)]
    if name == "daylight_detector":
        return [((0, 0, 0, 16, 6, 16), refs, flags)]
    if name == "grindstone":
        return [((2, 4, 2, 14, 14, 14), refs, flags)]
    flags["opaque"] = not glass
    return [(full, refs, flags)]


def color_of(block):
    bs = boxes(block)
    return average(bs[0][1][1])


# ---------------------------------------------------------------- rendu

class Renderer:
    SHADE = {"up": 1.0, "xp": 0.74, "xn": 0.74, "zp": 0.60, "zn": 0.60, "down": 0.5}

    def __init__(self, world, yaw=25.0, elev=34.0, scale=16.0, sample=2):
        self.world = world
        self.a = math.radians(yaw)
        self.e = math.radians(elev)
        self.s = scale * sample
        self.sample = sample
        self.cache = {}
        self.shaded = {}
        self.opaque = {p for p, b in world.items() if self.model(b)[0][2]["opaque"]}

    def model(self, block):
        m = self.cache.get(block)
        if m is None:
            m = self.cache[block] = boxes(block)
        return m

    def proj(self, x, y, z):
        a, e = self.a, self.e
        sx = z * math.cos(a) - x * math.sin(a)
        sy = (x * math.cos(a) + z * math.sin(a)) * math.sin(e) - y * math.cos(e)
        return sx * self.s, sy * self.s

    def tex_img(self, ref, shade, emit, alpha_glass):
        key = (ref, round(shade, 2), emit)
        im = self.shaded.get(key)
        if im is None:
            t = texture(ref)
            if t is None:
                c = average(ref)
                t = Image.new("RGBA", (16, 16), c + (255,))
            a = np.asarray(t, dtype=np.float32).copy()
            f = 1.0 if emit else shade
            a[..., :3] = np.clip(a[..., :3] * f + (25 * (1 - f) if emit else 0), 0, 255)
            if emit:
                a[..., :3] = np.clip(a[..., :3] * 1.1 + 18, 0, 255)
            im = Image.fromarray(a.astype(np.uint8), "RGBA").resize((16 * 8, 16 * 8), Image.NEAREST)
            self.shaded[key] = im
        return im

    def face(self, img, ref, shade, O3, U3, V3, uv, flags):
        """Dessine un parallelogramme texturé. O3 + a*U3 + b*V3, (a, b) dans [0,1]; uv = (u0, v0, u1, v1) en 16emes."""
        o = np.array(self.proj(*O3))
        u = np.array(self.proj(*U3)) - np.array(self.proj(0, 0, 0))
        v = np.array(self.proj(*V3)) - np.array(self.proj(0, 0, 0))
        pts = [o, o + u, o + u + v, o + v]
        x0, x1 = int(math.floor(min(p[0] for p in pts))), int(math.ceil(max(p[0] for p in pts)))
        y0, y1 = int(math.floor(min(p[1] for p in pts))), int(math.ceil(max(p[1] for p in pts)))
        w, h = x1 - x0, y1 - y0
        if w <= 0 or h <= 0:
            return
        det = u[0] * v[1] - v[0] * u[1]
        if abs(det) < 1e-6:
            return
        tex = self.tex_img(ref, shade, flags["emit"], flags["glass"])
        u0, v0, u1, v1 = uv
        k = 8.0  # texture upscaled 8x
        # a = (v1*(X-ox) - v0*(Y-oy)) / det ; b = (-u1*(X-ox) + u0*(Y-oy)) / det    with X = x0 + xo, Y = y0 + yo
        ca, cb = v[1] / det, -v[0] / det
        da, db = -u[1] / det, u[0] / det
        ea = ca * (x0 - o[0]) + cb * (y0 - o[1])
        eb = da * (x0 - o[0]) + db * (y0 - o[1])
        du, dv = (u1 - u0) * k, (v1 - v0) * k
        coeffs = (ca * du, cb * du, ea * du + u0 * k, da * dv, db * dv, eb * dv + v0 * k)
        patch = tex.transform((w, h), Image.AFFINE, coeffs, Image.NEAREST)
        mask = Image.new("L", (w, h), 0)
        ImageDraw.Draw(mask).polygon([(p[0] - x0, p[1] - y0) for p in pts], fill=255)
        alpha = patch.getchannel("A")
        mask = ImageChops.multiply(mask, alpha)
        if flags["glass"]:
            mask = mask.point(lambda value: int(value * 0.55))
        img.paste(patch.convert("RGB"), (x0, y0), mask)

    def render(self, keep=None, crop=None, bg=(22, 24, 29), size=None):
        """keep(x, y, z) -> bool : cellules dessinées. Retourne une image PIL."""
        cells = [p for p in self.world if keep is None or keep(*p)]
        cset = set(cells)
        visible_opaque = {p for p in cells if p in self.opaque}
        c = (math.cos(self.a) * math.cos(self.e), math.sin(self.e), math.sin(self.a) * math.cos(self.e))
        sx_, sz_ = (1 if c[0] > 0 else -1), (1 if c[2] > 0 else -1)
        # far to near : le long de chaque axe vers la camera
        cells.sort(key=lambda p: (p[0] * sx_, p[1], p[2] * sz_))
        # bbox de l'ecran
        xs, ys = [], []
        for (x, y, z) in cells:
            px, py = self.proj(x, y, z)
            xs.append(px); ys.append(py)
        pad = 4 * self.s
        minx, maxx, miny, maxy = min(xs) - pad, max(xs) + 3 * self.s + pad, min(ys) - 2 * self.s - pad, max(ys) + 2 * self.s + pad
        W, H = int(maxx - minx), int(maxy - miny)
        img = Image.new("RGB", (W, H), bg)
        self.ox, self.oy = -minx, -miny
        orig_proj = self.proj

        def shifted(x, y, z):
            px, py = orig_proj(x, y, z)
            return px + self.ox, py + self.oy

        self.proj = shifted
        try:
            for (x, y, z) in cells:
                block = self.world[(x, y, z)]
                for box, refs, flags in self.model(block):
                    self.draw_box(img, (x, y, z), box, refs, flags, visible_opaque, sx_, sz_)
        finally:
            self.proj = orig_proj
        if crop:
            img = img.crop(crop)
        out_w = img.width // self.sample
        out_h = img.height // self.sample
        return img.resize((out_w, out_h), Image.LANCZOS)

    def draw_box(self, img, cell, box, refs, flags, opaque, sx_, sz_):
        x, y, z = cell
        bx0, by0, bz0, bx1, by1, bz1 = (v / 16.0 for v in box)
        full = (box == (0, 0, 0, 16, 16, 16))
        top, side, bottom = refs

        def hidden(dx, dy, dz):
            return (x + dx, y + dy, z + dz) in opaque and not flags["glass"]

        X0, Y0, Z0 = x + bx0, y + by0, z + bz0
        dx, dy, dz = bx1 - bx0, by1 - by0, bz1 - bz0
        # haut
        if not (hidden(0, 1, 0) and by1 == 1.0):
            self.face(img, top, self.SHADE["up"], (X0, y + by1, Z0), (dx, 0, 0), (0, 0, dz), (box[0], box[2], box[3], box[5]), flags)
        # +X
        if sx_ > 0 and not (hidden(1, 0, 0) and bx1 == 1.0):
            self.face(img, side, self.SHADE["xp"], (x + bx1, Y0 + dy, Z0), (0, 0, dz), (0, -dy, 0), (box[2], 16 - box[4], box[5], 16 - box[1]), flags)
        if sx_ < 0 and not (hidden(-1, 0, 0) and bx0 == 0.0):
            self.face(img, side, self.SHADE["xn"], (x + bx0, Y0 + dy, Z0), (0, 0, dz), (0, -dy, 0), (box[2], 16 - box[4], box[5], 16 - box[1]), flags)
        if sz_ > 0 and not (hidden(0, 0, 1) and bz1 == 1.0):
            self.face(img, side, self.SHADE["zp"], (X0, Y0 + dy, z + bz1), (dx, 0, 0), (0, -dy, 0), (box[0], 16 - box[4], box[3], 16 - box[1]), flags)
        if sz_ < 0 and not (hidden(0, 0, -1) and bz0 == 0.0):
            self.face(img, side, self.SHADE["zn"], (X0, Y0 + dy, z + bz0), (dx, 0, 0), (0, -dy, 0), (box[0], 16 - box[4], box[3], 16 - box[1]), flags)
