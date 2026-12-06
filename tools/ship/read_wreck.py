"""Lit des blocs dans un monde Minecraft 1.21 (fichiers region .mca), sans dependance : controle de l'epave de la Meridienne
sur le monde reel d'un serveur de test (apres un `packtool boot --fresh`, qui ecrit l'epave a l'arret).

Usage :
  python tools/ship/read_wreck.py <dossier world> <cx> <cz> [rayon]       resume autour d'un point : blocs de l'epave, boite, tranches
  python tools/ship/read_wreck.py <dossier world> <x> <y> <z> --cell      les blocs d'une cellule (pied, tete, sol)

Les blocs de l'epave : beton, terre cuite, verre, barreaux, tout ce qui est gscore: ou barrel.
"""
import re
import struct
import sys
import zlib
from pathlib import Path


def parse_nbt(buf):
    pos = 0

    def read(tag):
        nonlocal pos
        if tag == 1:
            v = struct.unpack_from(">b", buf, pos)[0]; pos += 1; return v
        if tag == 2:
            v = struct.unpack_from(">h", buf, pos)[0]; pos += 2; return v
        if tag == 3:
            v = struct.unpack_from(">i", buf, pos)[0]; pos += 4; return v
        if tag == 4:
            v = struct.unpack_from(">q", buf, pos)[0]; pos += 8; return v
        if tag == 5:
            v = struct.unpack_from(">f", buf, pos)[0]; pos += 4; return v
        if tag == 6:
            v = struct.unpack_from(">d", buf, pos)[0]; pos += 8; return v
        if tag == 7:
            n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
            v = buf[pos:pos + n]; pos += n; return v
        if tag == 8:
            n = struct.unpack_from(">H", buf, pos)[0]; pos += 2
            v = buf[pos:pos + n].decode("utf-8", "replace"); pos += n; return v
        if tag == 9:
            t = buf[pos]; pos += 1
            n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
            return [read(t) for _ in range(n)]
        if tag == 10:
            d = {}
            while True:
                t = buf[pos]; pos += 1
                if t == 0:
                    return d
                n = struct.unpack_from(">H", buf, pos)[0]; pos += 2
                k = buf[pos:pos + n].decode("utf-8", "replace"); pos += n
                d[k] = read(t)
        if tag == 11:
            n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
            v = list(struct.unpack_from(f">{n}i", buf, pos)); pos += 4 * n; return v
        if tag == 12:
            n = struct.unpack_from(">i", buf, pos)[0]; pos += 4
            v = list(struct.unpack_from(f">{n}q", buf, pos)); pos += 8 * n; return v
        raise ValueError(tag)

    tag = buf[pos]; pos += 1
    n = struct.unpack_from(">H", buf, pos)[0]; pos += 2 + n
    return read(tag)


class World:
    def __init__(self, folder, dimension_dir="", props=False):
        """props=True : les noms de blocs portent leurs proprietes (`minecraft:oak_stairs[facing=east,half=bottom]`), pour les rendus."""
        self.props = props
        self.region = Path(folder) / dimension_dir / "region"
        self.chunks = {}
        self.files = {}

    def chunk(self, cx, cz):
        key = (cx, cz)
        if key in self.chunks:
            return self.chunks[key]
        rx, rz = cx >> 5, cz >> 5
        f = self.files.get((rx, rz))
        if f is None:
            p = self.region / f"r.{rx}.{rz}.mca"
            f = p.read_bytes() if p.exists() else b""
            self.files[(rx, rz)] = f
        out = None
        if f:
            off = struct.unpack_from(">I", f, 4 * ((cx & 31) + (cz & 31) * 32))[0]
            sector = off >> 8
            if sector:
                length, comp = struct.unpack_from(">IB", f, sector * 4096)
                data = f[sector * 4096 + 5: sector * 4096 + 4 + length]
                nbt = parse_nbt(zlib.decompress(data) if comp == 2 else data)
                out = {}
                for s in nbt.get("sections", []):
                    bs = s.get("block_states")
                    if not bs:
                        continue
                    pal = [p["Name"] + ("[" + ",".join("%s=%s" % kv for kv in sorted(p["Properties"].items())) + "]" if self.props and p.get("Properties") else "")
                           for p in bs["palette"]]
                    arr = bs.get("data")
                    out[s["Y"]] = (pal, arr)
        self.chunks[key] = out
        return out

    def block(self, x, y, z):
        c = self.chunk(x >> 4, z >> 4)
        if c is None:
            return None
        sec = c.get(y >> 4)
        if sec is None:
            return "minecraft:air"
        pal, arr = sec
        if len(pal) == 1:
            return pal[0]
        bits = max(4, (len(pal) - 1).bit_length())
        per = 64 // bits
        i = ((y & 15) << 8) | ((z & 15) << 4) | (x & 15)
        word = arr[i // per] & 0xFFFFFFFFFFFFFFFF
        return pal[(word >> ((i % per) * bits)) & ((1 << bits) - 1)]


NATURAL = re.compile(r"(stone|dirt|grass|sand|gravel|deepslate|tuff|andesite|diorite|granite|water|snow|ice|log|leaves|ore|coal|bedrock|clay|calcite|dripstone|mud|podzol|moss|netherrack|basalt|blackstone|regolith|lunar)")
WRECK = re.compile(r"(concrete|terracotta|glass|iron_bars|gscore:|barrel|chest|lantern|sea_lantern|glowstone|campfire|redstone_lamp|torch|ladder|door|trapdoor)")


def volume(w, x0, x1, y0, y1, z0, z1):
    """Cube de blocs [x0,x1] x [y0,y1] x [z0,z1] : tableau numpy d'indices (axes x, y, z) et la liste des noms."""
    import numpy as np
    names = ["minecraft:air"]
    ids = {"minecraft:air": 0}
    out = np.zeros((x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1), dtype=np.int32)
    for cx in range(x0 >> 4, (x1 >> 4) + 1):
        for cz in range(z0 >> 4, (z1 >> 4) + 1):
            c = w.chunk(cx, cz)
            if not c:
                continue
            for sy in range(y0 >> 4, (y1 >> 4) + 1):
                sec = c.get(sy)
                if sec is None:
                    continue
                pal, arr = sec
                loc = []
                for n in pal:
                    if n not in ids:
                        ids[n] = len(names)
                        names.append(n)
                    loc.append(ids[n])
                local = np.array(loc, dtype=np.int32)
                if len(pal) == 1:
                    idx = np.zeros(4096, dtype=np.int64)
                else:
                    bits = max(4, (len(pal) - 1).bit_length())
                    per = 64 // bits
                    words = np.array(arr, dtype=np.int64).astype(np.uint64)
                    i = np.arange(4096)
                    idx = ((words[i // per] >> ((i % per) * bits).astype(np.uint64)) & np.uint64((1 << bits) - 1)).astype(np.int64)
                blk = local[idx].reshape(16, 16, 16)  # y, z, x
                for ly in range(16):
                    y = sy * 16 + ly
                    if y < y0 or y > y1:
                        continue
                    for lz in range(16):
                        z = cz * 16 + lz
                        if z < z0 or z > z1:
                            continue
                        xa = max(x0, cx * 16); xb = min(x1, cx * 16 + 15)
                        out[xa - x0:xb - x0 + 1, y - y0, z - z0] = blk[ly, lz, xa - cx * 16:xb - cx * 16 + 1]
    return out, names


def is_wreck(name):
    if name is None or name.endswith(":air"):
        return False
    if "gscore:" in name:
        return not re.search(r"regolith|ice_plain|basalt|ore", name)
    return bool(WRECK.search(name)) and not re.search(r"(sandstone|stone_)", name)


COLORS = [
    (re.compile(r"white_concrete"), (232, 234, 238)), (re.compile(r"orange_concrete"), (240, 118, 24)),
    (re.compile(r"orange_terracotta"), (160, 82, 45)), (re.compile(r"light_gray_concrete"), (160, 165, 170)),
    (re.compile(r"gray_concrete"), (90, 94, 100)), (re.compile(r"black_concrete"), (30, 30, 34)),
    (re.compile(r"glass"), (120, 190, 220)), (re.compile(r"iron_bars"), (200, 200, 205)),
    (re.compile(r"barrel"), (200, 150, 60)), (re.compile(r"gscore:"), (210, 205, 120)),
    (re.compile(r"ad_astra"), (150, 200, 120)),
]


def color_of(name):
    for rx, c in COLORS:
        if rx.search(name):
            return c
    return (118, 108, 98)


def render(vol, names, origin, out_path, scale=9):
    """Vue oblique des vrais blocs : sol (face du dessus), epave en couleur. Faces visibles seulement, dessinees de l'arriere vers l'avant."""
    import numpy as np
    from PIL import Image, ImageDraw
    nx, ny, nz = vol.shape
    solid = vol != 0
    wreck = np.array([is_wreck(n) for n in names])
    cols = np.array([color_of(n) for n in names], dtype=np.float32)
    w = int((nx + nz) * scale * 0.87) + 40
    h = int((nx + nz) * scale * 0.5 + ny * scale) + 40
    img = Image.new("RGB", (w, h), (24, 26, 30))
    d = ImageDraw.Draw(img)
    cx0 = nz * scale * 0.87 + 20

    def pt(x, y, z):
        return (cx0 + (x - z) * scale * 0.87, h - 20 - y * scale - (x + z) * scale * 0.5 + (nx + nz) * scale * 0.25)

    # sol : le dessus de chaque colonne non epave ; epave : tout bloc expose
    order = sorted(((x + z, y, x, z) for x in range(nx) for z in range(nz) for y in range(ny) if solid[x, y, z]))
    for _, y, x, z in order:
        b = vol[x, y, z]
        isw = wreck[b]
        top_free = y + 1 >= ny or not solid[x, y + 1, z]
        e_free = x + 1 >= nx or not solid[x + 1, y, z]
        s_free = z + 1 >= nz or not solid[x, y, z + 1]
        if not (top_free or e_free or s_free):
            continue
        if not isw and not top_free:
            continue
        base = cols[b]
        if not isw:
            base = base * 0.55
        if top_free:
            d.polygon([pt(x, y + 1, z), pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)], fill=tuple(int(c) for c in base))
        if e_free and isw:
            d.polygon([pt(x + 1, y, z), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x + 1, y + 1, z)], fill=tuple(int(c * 0.68) for c in base))
        if s_free and isw:
            d.polygon([pt(x, y, z + 1), pt(x + 1, y, z + 1), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)], fill=tuple(int(c * 0.82) for c in base))
    img.save(out_path)


def main():
    import numpy as np
    flags = [a for a in sys.argv[1:] if a.startswith("--")]
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    w = World(args[0])
    if "--cell" in flags:
        x, y, z = (int(a) for a in args[1:4])
        for dy, label in ((-1, "sol"), (0, "pieds"), (1, "tete"), (2, "tete+1")):
            print(label, (x, y + dy, z), w.block(x, y + dy, z))
        return
    cx, cz = int(args[1]), int(args[2])
    r = int(args[3]) if len(args) > 3 else 70
    vol, names = volume(w, cx - r, cx + r, 40, 200, cz - r, cz + r)
    wreck = np.array([is_wreck(n) for n in names])
    mask = wreck[vol]
    pts = np.argwhere(mask)
    if not len(pts):
        print("aucun bloc d'epave")
        return
    lo, hi = pts.min(axis=0), pts.max(axis=0)
    print("blocs d'epave :", len(pts))
    print("boite x", lo[0] + cx - r, hi[0] + cx - r, "y", lo[1] + 40, hi[1] + 40, "z", lo[2] + cz - r, hi[2] + cz - r,
          "=> dimensions", hi[0] - lo[0] + 1, hi[1] - lo[1] + 1, hi[2] - lo[2] + 1)
    counts = {}
    for b in vol[mask]:
        counts[names[b]] = counts.get(names[b], 0) + 1
    for k, v in sorted(counts.items(), key=lambda kv: -kv[1])[:14]:
        print(f"  {v:7d} {k}")
    barrels = [(int(p[0] + cx - r), int(p[1] + 40), int(p[2] + cz - r)) for p in np.argwhere(np.vectorize(lambda b: "barrel" in names[b])(vol))]
    print("tonneaux :", barrels)
    if "--render" in flags:
        out = sys.argv[sys.argv.index("--render") + 1]
        pad = 6
        x0, x1 = max(0, lo[0] - pad), min(vol.shape[0] - 1, hi[0] + pad)
        z0, z1 = max(0, lo[2] - pad), min(vol.shape[2] - 1, hi[2] + pad)
        y0 = max(0, lo[1] - 6)
        render(vol[x0:x1 + 1, y0:hi[1] + 6, z0:z1 + 1], names, (x0, y0, z0), out)
        print("rendu", out)


if __name__ == "__main__":
    main()
