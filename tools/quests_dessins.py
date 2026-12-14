#!/usr/bin/env python3
"""Dessins de fond du livre (#7), à nous, dans l'esprit des fonds de Ragnamod VII sans jamais reprendre leurs images.

- panneau(w, h, titre, couleur) : zone carrelée sombre, bord, grand titre en couleur souligné (« STOCKAGE »...) ;
- pentacle(w, h) : cercle rituel épais à étoile à cinq branches, bords violets lumineux ;
- multibloc(w, h, faces) : cadre sombre avec une petite structure isométrique faite des textures du mod.

Les textures écrites vont dans pack/overrides/kubejs/assets/gscore/textures/gui/quetes/cadres/.
"""
from __future__ import annotations

import io
import math
import random
import re
import unicodedata
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT = "C:/Windows/Fonts/bahnschrift.ttf"
PX = 48                                    # pixels par case pour les panneaux et les multiblocs


def slug(s: str) -> str:
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z0-9]+", "_", s).strip("_")


def _font(size: int) -> ImageFont.FreeTypeFont:
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_name("Bold Condensed")
    except Exception:
        pass
    return f


def _tiles(W: int, H: int, seed: str, base=(30, 33, 40)) -> Image.Image:
    """Fond carrelé : carreaux de 12 px à peine plus clairs ou plus sombres, joints sombres."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (W, H), base + (255,))
    d = ImageDraw.Draw(im)
    t = 12
    for y in range(0, H, t):
        for x in range(0, W, t):
            k = rnd.randint(-5, 5)
            c = tuple(max(0, min(255, v + k)) for v in base)
            d.rectangle([x + 1, y + 1, x + t - 1, y + t - 1], fill=c + (255,))
            d.line([(x, y), (x + t, y)], fill=tuple(v - 8 for v in base) + (255,))
            d.line([(x, y), (x, y + t)], fill=tuple(v - 8 for v in base) + (255,))
    return im


def _frame(im: Image.Image, accent=(240, 150, 50)) -> None:
    W, H = im.size
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, W - 1, H - 1], outline=(12, 13, 17, 255), width=4)
    d.rectangle([4, 4, W - 5, H - 5], outline=(62, 68, 80, 255), width=1)
    c = 18
    for (x0, y0, sx, sy) in ((1, 1, 1, 1), (W - 2, 1, -1, 1), (1, H - 2, 1, -1), (W - 2, H - 2, -1, -1)):
        d.line([(x0, y0), (x0 + sx * c, y0)], fill=accent + (235,), width=3)
        d.line([(x0, y0), (x0, y0 + sy * c)], fill=accent + (235,), width=3)


def _title(im: Image.Image, titre: str, couleur, y: int, size: int) -> int:
    """Titre en capitales : dégradé vertical, contour sombre, ombre portée, trait dessous. Rend le bas du titre."""
    W = im.width
    f = _font(size)
    while f.getlength(titre) > W - 24 and size > 14:
        size -= 2
        f = _font(size)
    tw = int(f.getlength(titre))
    x = (W - tw) // 2
    asc, desc = f.getmetrics()
    th = asc + desc
    mask = Image.new("L", (W, th + 8))
    ImageDraw.Draw(mask).text((x, 2), titre, font=f, fill=255)
    r, g, b = couleur
    grad = Image.new("RGBA", (W, th + 8))
    gd = ImageDraw.Draw(grad)
    for j in range(th + 8):
        k = 1.25 - 0.65 * j / (th + 8)
        gd.line([(0, j), (W, j)], fill=(min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), 255))
    shadow = Image.new("RGBA", (W, th + 8), (0, 0, 0, 0))
    shadow.putalpha(mask.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(2)))
    im.alpha_composite(shadow, (3, y + 3))
    outline = Image.new("RGBA", (W, th + 8), (10, 8, 8, 255))
    outline.putalpha(mask.filter(ImageFilter.MaxFilter(5)))
    im.alpha_composite(outline, (0, y))
    txt = grad.copy()
    txt.putalpha(mask)
    im.alpha_composite(txt, (0, y))
    bot = y + asc + 6
    d = ImageDraw.Draw(im)
    d.rectangle([x - 14, bot, x + tw + 14, bot + 5], fill=(14, 15, 19, 255))
    d.line([(x - 14, bot + 5), (x + tw + 14, bot + 5)], fill=(r, g, b, 160), width=1)
    return bot + 6


def panneau(w: float, h: float, titre: str, couleur) -> Image.Image:
    W, H = round(w * PX), round(h * PX)
    im = _tiles(W, H, titre)
    _frame(im)
    if titre:
        _title(im, titre.upper(), couleur, 6, int(PX * 0.95))
    return im


def pentacle(w: float, h: float, couleur=(160, 70, 235)) -> Image.Image:
    """Cercle rituel : anneau épais coupé par les cinq pointes d'une étoile épaisse, intérieur noir, bords lumineux."""
    W, H = round(w * 40), round(h * 40)
    cx, cy = W / 2, H / 2
    R = min(W, H) / 2 - 10
    band = R * 0.075
    shape = Image.new("L", (W, H))
    d = ImageDraw.Draw(shape)
    pts = [(cx + R * 0.98 * math.cos(math.radians(-90 + 72 * i)), cy + R * 0.98 * math.sin(math.radians(-90 + 72 * i)))
           for i in range(5)]
    for i in range(5):                       # branches de l'étoile, en bandes épaisses
        a, b = pts[i], pts[(i + 2) % 5]
        d.line([a, b], fill=255, width=int(band * 2))
    clip = Image.new("L", (W, H))            # pointes coupées net sur le cercle extérieur de l'anneau
    ImageDraw.Draw(clip).ellipse([cx - R * 0.985, cy - R * 0.985, cx + R * 0.985, cy + R * 0.985], fill=255)
    shape = Image.composite(shape, Image.new("L", (W, H)), clip)
    d = ImageDraw.Draw(shape)
    d.ellipse([cx - R * 0.87, cy - R * 0.87, cx + R * 0.87, cy + R * 0.87], outline=255, width=int(band * 1.5))
    d.ellipse([cx - R * 0.16, cy - R * 0.16, cx + R * 0.16, cy + R * 0.16], outline=255, width=int(band * 0.8))
    edge = shape.filter(ImageFilter.MaxFilter(9))
    glow = edge.filter(ImageFilter.GaussianBlur(10))
    im = Image.new("RGBA", (W, H))
    r, g, b = couleur
    gl = Image.new("RGBA", (W, H), (r, g, b, 0))
    gl.putalpha(glow.point(lambda v: v * 0.55))
    im.alpha_composite(gl)
    rim = Image.new("RGBA", (W, H), (r, g, b, 255))
    rim.putalpha(edge)
    im.alpha_composite(rim)
    inner = Image.new("RGBA", (W, H), (8, 5, 14, 245))
    inner.putalpha(shape.filter(ImageFilter.MinFilter(5)).point(lambda v: v * 0.96))
    im.alpha_composite(inner)
    # dégradé violet au cœur des bandes, du bas vers le haut
    tint = Image.new("RGBA", (W, H))
    td = ImageDraw.Draw(tint)
    for j in range(H):
        a = int(70 * max(0.0, (j / H) - 0.35))
        td.line([(0, j), (W, j)], fill=(r // 2, g // 3, b // 2, a))
    tint.putalpha(Image.composite(tint.getchannel("A"), Image.new("L", (W, H)), shape.filter(ImageFilter.MinFilter(9))))
    im.alpha_composite(tint)
    return im


def _texels(t: Image.Image):
    t = t.convert("RGBA")
    if t.height > t.width:
        t = t.crop((0, 0, t.width, t.width))
    return t.resize((16, 16), Image.NEAREST).load()


def structure(plan: list[tuple[int, int, int, str]], faces: dict, s: float) -> Image.Image:
    """Structure isométrique : plan = [(x, y, z, clé)], faces[clé] = (dessus, côté +z, côté +x) en textures 16x16.
    s = côté d'un bloc en pixels. Chaque texel est un petit losange : rendu net, sans flou."""
    A, B, C = s * 0.866, s * 0.5, s
    xs = [(x - z) for x, _, z, _ in plan]
    lo_x = (min(xs) - 1) * A
    hi_x = (max(xs) + 1) * A
    ys = [(x + z) * B - (y + 1) * C for x, y, z, _ in plan] + [(x + z + 2) * B - y * C for x, y, z, _ in plan]
    lo_y, hi_y = min(ys), max(ys)
    im = Image.new("RGBA", (int(hi_x - lo_x) + 2, int(hi_y - lo_y) + 2))
    d = ImageDraw.Draw(im)
    P = lambda X, Y, Z: ((X - Z) * A - lo_x, (X + Z) * B - Y * C - lo_y)
    tex = {k: tuple(_texels(t) for t in v) for k, v in faces.items()}
    occ = {(x, y, z) for x, y, z, _ in plan}
    for x, y, z, k in sorted(plan, key=lambda p: (p[0] + p[2], p[1], p[0])):
        top, south, east = tex[k]
        n = 16
        for u in range(n):
            for v in range(n):
                if (x, y + 1, z) not in occ:
                    c = top[u, v]
                    if c[3]:
                        q = [P(x + u / n, y + 1, z + v / n), P(x + (u + 1) / n, y + 1, z + v / n),
                             P(x + (u + 1) / n, y + 1, z + (v + 1) / n), P(x + u / n, y + 1, z + (v + 1) / n)]
                        d.polygon(q, fill=c[:3] + (255,))
                if (x, y, z + 1) not in occ:
                    c = south[u, v]
                    if c[3]:
                        q = [P(x + u / n, y + 1 - v / n, z + 1), P(x + (u + 1) / n, y + 1 - v / n, z + 1),
                             P(x + (u + 1) / n, y + 1 - (v + 1) / n, z + 1), P(x + u / n, y + 1 - (v + 1) / n, z + 1)]
                        d.polygon(q, fill=tuple(int(ch * 0.8) for ch in c[:3]) + (255,))
                if (x + 1, y, z) not in occ:
                    c = east[u, v]
                    if c[3]:
                        q = [P(x + 1, y + 1 - v / n, z + 1 - u / n), P(x + 1, y + 1 - v / n, z + 1 - (u + 1) / n),
                             P(x + 1, y + 1 - (v + 1) / n, z + 1 - (u + 1) / n), P(x + 1, y + 1 - (v + 1) / n, z + 1 - u / n)]
                        d.polygon(q, fill=tuple(int(ch * 0.62) for ch in c[:3]) + (255,))
    return im


def multibloc(w: float, h: float, faces: dict, plan: list[tuple[int, int, int, str]], seed: str = "") -> Image.Image:
    """Cadre sombre avec une petite structure isométrique faite des textures du mod (plan et faces : voir structure)."""
    W, H = round(w * PX), round(h * PX)
    im = _tiles(W, H, "multibloc" + seed, base=(24, 27, 33))
    _frame(im)
    if not plan:
        return im
    probe = structure(plan, faces, 16)
    k = min((W - 20) / probe.width, (H - 20) / probe.height)
    st = structure(plan, faces, 16 * k)
    im.alpha_composite(st, ((W - st.width) // 2, (H - st.height) // 2))
    return im


def save(im: Image.Image, dossier: Path, nom: str) -> str:
    dossier.mkdir(parents=True, exist_ok=True)
    im.save(dossier / f"{nom}.png")
    return f"gscore:textures/gui/quetes/cadres/{nom}.png"


def bande(w: float, h: float, titre: str, couleur) -> Image.Image:
    """Bande carrelée avec le titre à gauche, centré en hauteur (rangées de fleurs de Botania, par exemple)."""
    W, H = round(w * PX), round(h * PX)
    im = _tiles(W, H, titre)
    _frame(im)
    size = int(min(H * 0.8, PX * 1.6))
    f = _font(size)
    titre = titre.upper()
    tw = int(f.getlength(titre))
    asc, desc = f.getmetrics()
    mask = Image.new("L", (tw + 16, asc + desc + 8))
    ImageDraw.Draw(mask).text((4, 2), titre, font=f, fill=255)
    r, g, b = couleur
    grad = Image.new("RGBA", mask.size)
    gd = ImageDraw.Draw(grad)
    for j in range(mask.height):
        k = 1.25 - 0.65 * j / mask.height
        gd.line([(0, j), (mask.width, j)], fill=(min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), 255))
    x, y = int(PX * 0.4), (H - asc - desc // 2) // 2 - 2
    sh = Image.new("RGBA", mask.size, (0, 0, 0, 0))
    sh.putalpha(mask.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(2)))
    im.alpha_composite(sh, (x + 3, y + 3))
    ol = Image.new("RGBA", mask.size, (10, 8, 8, 255))
    ol.putalpha(mask.filter(ImageFilter.MaxFilter(5)))
    im.alpha_composite(ol, (x, y))
    grad.putalpha(mask)
    im.alpha_composite(grad, (x, y))
    return im
