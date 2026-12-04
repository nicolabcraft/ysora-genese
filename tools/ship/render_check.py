"""Rendu de controle du vaisseau transpose (sans lancer le jeu) : lit les faces ecrites par DumpQuads.java (le code Java du client),
les dessine avec les textures du mod (textures/entity/meridienne), un tampon de profondeur et un eclairage simple.

Usage : python tools/ship/render_check.py <dossier des .tsv> <dossier de sortie>
Ecrit ship_34.png, ship_arriere.png, ship_profil.png, ship_dessous.png, pod_chutes.png.
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent.parent
TEX = ROOT / "companion-mod/src/main/resources/assets/gscore/textures/entity/meridienne"
TILE = 8.0


def load_tex(name):
    return np.asarray(Image.open(TEX / f"{name}.png").convert("RGB"), dtype=np.float32)


def read(path):
    faces = []
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        f = line.split("\t")
        v = np.array(f[1:13], dtype=np.float64).reshape(4, 3)
        uv = np.array(f[13:21], dtype=np.float64).reshape(4, 2)
        n = np.array(f[21:24], dtype=np.float64)
        faces.append((f[0], v, uv, n))
    return faces


def camera(eye, target, fov, w, h):
    fwd = target - eye
    fwd /= np.linalg.norm(fwd)
    up0 = np.array([0.0, 1.0, 0.0])
    if abs(fwd[1]) > 0.99:
        up0 = np.array([0.0, 0.0, 1.0])
    right = np.cross(fwd, up0)
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    f = (h / 2) / math.tan(math.radians(fov) / 2)
    return eye, fwd, right, up, f, w, h


def render(faces, cam, tex, glass_alpha=0.6, bg=(20, 22, 26)):
    eye, fwd, right, up, f, w, h = cam
    img = np.zeros((h, w, 3), dtype=np.float32)
    img[:] = bg
    depth = np.full((h, w), np.inf)
    light = right * -0.4 + up * 0.8 + fwd * -0.5
    light /= np.linalg.norm(light)
    order = sorted(range(len(faces)), key=lambda i: faces[i][0] == "glass")
    for i in order:
        mat, v, uv, n = faces[i]
        center = v.mean(axis=0)
        # pas de culling : les faces sont dessinees des deux cotes (comme entityCutoutNoCull), normale tournee vers l'oeil
        nn = n if np.dot(n, eye - center) >= 0 else -n
        shade = 0.55 + 0.5 * max(0.0, float(np.dot(nn, light)))
        cv = np.stack([[np.dot(p - eye, right), np.dot(p - eye, up), np.dot(p - eye, fwd)] for p in v])
        if (cv[:, 2] < 0.5).any():
            continue
        sx = w / 2 + f * cv[:, 0] / cv[:, 2]
        sy = h / 2 - f * cv[:, 1] / cv[:, 2]
        t = tex[mat]
        for tri in ((0, 1, 2), (0, 2, 3)):
            a, b, c = tri
            xs, ys = sx[[a, b, c]], sy[[a, b, c]]
            x0, x1 = max(0, int(math.floor(xs.min()))), min(w - 1, int(math.ceil(xs.max())))
            y0, y1 = max(0, int(math.floor(ys.min()))), min(h - 1, int(math.ceil(ys.max())))
            if x0 > x1 or y0 > y1:
                continue
            area = (xs[1] - xs[0]) * (ys[2] - ys[0]) - (ys[1] - ys[0]) * (xs[2] - xs[0])
            if abs(area) < 1e-6:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            w0 = ((xs[1] - gx) * (ys[2] - gy) - (ys[1] - gy) * (xs[2] - gx)) / area
            w1 = ((xs[2] - gx) * (ys[0] - gy) - (ys[2] - gy) * (xs[0] - gx)) / area
            w2 = 1 - w0 - w1
            inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not inside.any():
                continue
            iz = w0 / cv[a, 2] + w1 / cv[b, 2] + w2 / cv[c, 2]
            z = 1.0 / np.maximum(iz, 1e-9)
            u = (w0 * uv[a, 0] / cv[a, 2] + w1 * uv[b, 0] / cv[b, 2] + w2 * uv[c, 0] / cv[c, 2]) * z
            vv = (w0 * uv[a, 1] / cv[a, 2] + w1 * uv[b, 1] / cv[b, 2] + w2 * uv[c, 1] / cv[c, 2]) * z
            tx = np.floor(u / TILE * 16).astype(int) & 15
            ty = np.floor(vv / TILE * 16).astype(int) & 15
            col = t[ty, tx] * (1.0 if mat == "glow" else shade)
            sub = depth[y0:y1 + 1, x0:x1 + 1]
            mask = inside & (z < sub)
            if not mask.any():
                continue
            region = img[y0:y1 + 1, x0:x1 + 1]
            if mat == "glass":
                region[mask] = region[mask] * (1 - glass_alpha) + col[mask] * glass_alpha
            else:
                region[mask] = col[mask]
                sub[mask] = z[mask]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def view(faces, tex, target, yaw, pitch, dist, fov=28, size=(1100, 640)):
    cp = math.cos(math.radians(pitch))
    d = np.array([math.sin(math.radians(yaw)) * cp, math.sin(math.radians(pitch)), math.cos(math.radians(yaw)) * cp])
    target = np.array(target, dtype=np.float64)
    return render(faces, camera(target + d * dist, target, fov, *size), tex)


def label(img, text):
    ImageDraw.Draw(img).text((10, 8), text, fill=(235, 235, 235))
    return img


def main():
    src, out = Path(sys.argv[1]), Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    names = ["white", "orange", "plate", "gray", "dark", "metal", "leaf", "glow", "glass"]
    tex = {n: load_tex(n) for n in names}
    ship = read(src / "ship.tsv")
    c = (0.0, -2.0, 31.0)
    label(view(ship, tex, c, 38, 18, 170), "3/4 avant, module dans son berceau").save(out / "ship_34.png")
    label(view(ship, tex, c, 148, 22, 170), "3/4 arriere").save(out / "ship_arriere.png")
    label(view(ship, tex, c, 90, 4, 170), "profil").save(out / "ship_profil.png")
    label(view(ship, tex, c, 62, -32, 150), "dessous : le berceau et le module").save(out / "ship_dessous.png")
    pod = read(src / "pod.tsv")
    label(view(pod, tex, (0.0, 7.0, 0.0), 30, 14, 70, fov=34, size=(900, 640)), "module et parachutes").save(out / "pod_chutes.png")
    print("ecrit dans", out)


if __name__ == "__main__":
    main()
