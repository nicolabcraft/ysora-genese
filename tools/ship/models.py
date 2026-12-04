"""Les trois designs de la Meridienne, decrits comme des listes de volumes simples.

Repere du modele : +Z vers l'avant (le nez), +Y vers le haut, +X a tribord, unite = 1 bloc.
Chaque volume est convexe et se transpose tel quel en boites ou en tronc de prisme dessines par le client :
  lathe : solide de revolution autour de Z, profil [[z, rayon], ...], n cotes (8 = octogone plat, comme l'actuel)
  box   : pave centre en c, taille s, rotation rot (degres)
  ext   : polygone convexe extrude (plan xz ou yz) entre a0 et a1
Champs communs : m materiau, sec "front" ou "rear" (le troncon auquel il appartient quand le vaisseau se casse),
mir 1 pour dupliquer en miroir sur X, rep liste d'angles (degres) pour repeter autour de Z,
only "broken" ou "whole" pour les pieces qui n'existent que dans un des deux etats.
Materiaux : white, orange, plate (textures gscore hull_white, hull_orange, hull_plating), gray, dark, glass, metal, glow, leaf.
"""
import json
import math
import sys
from pathlib import Path


def lathe(p, m, n=8, sx=1.0, sy=1.0, c=(0.0, 0.0), caps=(0, 0), sec="front", **kw):
    d = {"t": "lathe", "p": [list(q) for q in p], "n": n, "sx": sx, "sy": sy, "c": list(c), "m": m,
         "caps": list(caps), "sec": sec}
    d.update(kw)
    return d


def box(c, s, m, rot=(0, 0, 0), sec="front", **kw):
    d = {"t": "box", "c": list(c), "s": list(s), "rot": list(rot), "m": m, "sec": sec}
    d.update(kw)
    return d


def ext(plane, pts, a0, a1, m, sec="front", **kw):
    d = {"t": "ext", "plane": plane, "pts": [list(q) for q in pts], "a0": a0, "a1": a1, "m": m, "sec": sec}
    d.update(kw)
    return d


def pieces(segs, cut, **common):
    """Segments (z0, r0, z1, r1, materiau) en volumes, coupes en deux au niveau du point de rupture."""
    out = []
    for z0, r0, z1, r1, m in segs:
        parts = [(z0, r0, z1, r1)]
        if z0 < cut < z1:
            rc = r0 + (r1 - r0) * (cut - z0) / (z1 - z0)
            parts = [(z0, r0, cut, rc), (cut, rc, z1, r1)]
        for a, ra, b, rb in parts:
            sec = "rear" if (a + b) / 2 < cut else "front"
            out.append(lathe([[a, ra], [b, rb]], m, sec=sec, **common))
    return out


def band(z0, z1, r, m, cut, **common):
    sec = "rear" if (z0 + z1) / 2 < cut else "front"
    return lathe([[z0, r], [z1, r]], m, caps=(1, 1), sec=sec, **common)


def cut_caps(cut, r, n=8, sx=1.0, sy=1.0):
    """Les deux cloisons qui apparaissent quand le vaisseau se casse (une par troncon)."""
    return [lathe([[cut, r], [cut, r]], "dark", n=n, sx=sx, sy=sy, caps=(0, 1), sec="rear", only="broken"),
            lathe([[cut, r], [cut, r]], "dark", n=n, sx=sx, sy=sy, caps=(1, 0), sec="front", only="broken")]


def nozzle(x, y, z_end, r_out, r_in, length, sec="rear"):
    """Une tuyere : cloche sombre et disque lumineux au fond ; retourne (volumes, entree moteur)."""
    z0 = z_end - length
    return ([lathe([[z0, r_out], [z_end, r_in]], "dark", c=(x, y), caps=(1, 0), sec=sec),
             lathe([[z0 - 0.04, r_out * 0.8], [z0 - 0.04, r_out * 0.8]], "glow", c=(x, y), caps=(1, 0), sec=sec)],
            [x, y, z0, r_out * 0.8])


# ---------------------------------------------------------------------------------------------- A : Paquebot

def model_a():
    cut = 24.0
    S = []
    fus = [(0, 4.4, 6, 4.8, "gray"), (6, 4.8, 8, 6.0, "plate"), (8, 6, 46, 6, "white"), (46, 6, 50, 5.4, "white"),
           (50, 5.4, 56, 3.4, "orange"), (56, 3.4, 60, 1.3, "orange")]
    S += pieces(fus, cut)
    S.append(lathe([[60, 1.3], [60, 1.3]], "gray", caps=(0, 1)))
    S.append(lathe([[60, 0.45], [67, 0.45]], "metal", n=4, caps=(0, 1)))
    S.append(lathe([[63.2, 0.95], [64.0, 0.95]], "plate", n=4, caps=(1, 1)))
    for z0, z1, m, r in [(15, 18, "orange", 6.2), (38, 40.5, "orange", 6.2), (29, 30.5, "plate", 6.3),
                         (21.5, 23.3, "plate", 6.3), (9.5, 11, "plate", 6.3), (52.5, 53.5, "plate", 5.0)]:
        S.append(band(z0, z1, r, m, cut))
    for z in [10.0 + 3.2 * i for i in range(11)]:
        if 14.4 < z < 18.6 or 37.4 < z < 41.0 or abs(z - cut) < 1.0:
            continue
        S.append(box([5.62, 0.9, z], [0.3, 1.1, 1.5], "glass", mir=1, sec="rear" if z < cut else "front"))
    S.append(box([0, 5.2, 49.5], [4.2, 1.5, 6.0], "glass"))
    S.append(box([0, 4.7, 49.5], [5.0, 0.5, 6.8], "plate"))
    S.append(ext("yz", [(4.2, 18), (4.2, 2), (15.5, 0), (15.5, 5.5)], -0.6, 0.6, "white", sec="rear", rep=[0, 120, 240]))
    S.append(ext("yz", [(12.5, 8.82), (12.5, 0.53), (15.5, 0), (15.5, 5.5)], -0.7, 0.7, "orange", sec="rear", rep=[0, 120, 240]))
    S.append(box([0, 6.3, 33.0], [3.0, 0.8, 3.5], "plate"))
    S.append(box([1.6, 8.2, 36.0], [0.25, 4.0, 0.25], "metal"))
    S.append(box([-1.2, 7.6, 39.5], [0.25, 2.8, 0.25], "metal"))
    engines = []
    vols, e = nozzle(0, 0, 0, 2.6, 1.8, 4.6)
    S += vols
    engines.append(e)
    for x, y in [(2.3, 2.3), (-2.3, 2.3), (2.3, -2.3), (-2.3, -2.3)]:
        vols, e = nozzle(x, y, 0, 1.6, 1.2, 3.2)
        S += vols
        engines.append(e)
    S += cut_caps(cut, 5.9)
    return {"name": "A", "title": "Paquebot colonial", "cut": cut, "solids": S, "engines": engines,
            "brk": {"rear": {"off": [-2.5, -0.4, -8.0], "yaw": 16, "roll": 12, "pitch": -6},
                    "front": {"off": [0, 0, 0], "yaw": 0, "roll": 0, "pitch": 5}}}


# ---------------------------------------------------------------------------------------------- B : Navette a ailes

def model_b():
    cut = 47.0
    sy = 0.62
    S = []
    fus = [(0, 7.0, 4, 7.2, "gray"), (4, 7.2, 8, 8.0, "plate"), (8, 8, 56, 8, "white"), (56, 8, 62, 7.0, "white"),
           (62, 7.0, 68, 4.6, "white"), (68, 4.6, 78, 1.4, "orange")]
    S += pieces(fus, cut, sy=sy)
    S.append(lathe([[78, 1.4], [78, 1.4]], "gray", sy=sy, caps=(0, 1)))
    for z0, z1, m, r in [(11.5, 15, "orange", 8.2), (29.5, 33.5, "orange", 8.2), (22, 23.2, "plate", 8.3),
                         (40, 41.2, "plate", 8.3), (62, 63, "plate", 7.2)]:
        S.append(band(z0, z1, r, m, cut, sy=sy))
    for z in [10.0 + 3.5 * i for i in range(11)]:
        if 11.0 < z < 15.5 or 29.0 < z < 34.0 or z > 45.5:
            continue
        S.append(box([7.45, 0.7, z], [0.3, 0.9, 1.5], "glass", mir=1, sec="rear"))
    S.append(box([0, 3.55, 62.0], [5.2, 1.5, 11.0], "glass"))
    # ailes delta en bas (corps puis bout orange), ailerons verticaux
    S.append(ext("xz", [(7, 46.5), (29, 17), (29, 6), (7, 3)], -3.4, -1.6, "white", sec="rear", mir=1))
    S.append(ext("xz", [(24, 23.7), (29, 17), (29, 6), (24, 4.2)], -3.5, -1.5, "orange", sec="rear", mir=1))
    S.append(ext("yz", [(-3.4, 17), (-3.4, 6), (7, 3), (7, 9)], 27.6, 28.8, "white", sec="rear", mir=1))
    S.append(ext("yz", [(5, 3.6), (7, 3), (7, 9), (5.4, 8.6)], 27.5, 28.9, "orange", sec="rear", mir=1))
    # derive
    S.append(ext("yz", [(3.6, 32), (3.6, 3), (19, -1), (19, 8)], -0.8, 0.8, "white", sec="rear"))
    S.append(ext("yz", [(15, 14.2), (15, 0.04), (19, -1), (19, 8)], -0.9, 0.9, "orange", sec="rear"))
    # nacelles sous les ailes
    nac = [(-1.5, 2.0, 1, 2.7, "dark"), (1, 2.7, 22, 2.7, "white"), (22, 2.7, 26, 1.5, "orange")]
    for i, (z0, r0, z1, r1, m) in enumerate(nac):
        S.append(lathe([[z0, r0], [z1, r1]], m, c=(14, -5.2), caps=(1, 0) if i == 0 else (0, 0), sec="rear", mir=1))
    S.append(lathe([[-1.54, 1.6], [-1.54, 1.6]], "glow", c=(14, -5.2), caps=(1, 0), sec="rear", mir=1))
    for z0, z1, m, r in [(8, 10, "orange", 2.9), (15, 16, "plate", 2.9)]:
        S.append(lathe([[z0, r], [z1, r]], m, c=(14, -5.2), caps=(1, 1), sec="rear", mir=1))
    engines = [[14, -5.2, -1.5, 1.6], [-14, -5.2, -1.5, 1.6]]
    for x in (0, 4.6, -4.6):
        vols, e = nozzle(x, 0, 0, 2.3, 1.7, 3.4)
        S += vols
        engines.append(e)
    S += cut_caps(cut, 7.9, sy=sy)
    return {"name": "B", "title": "Navette-arche a ailes", "cut": cut, "solids": S, "engines": engines,
            "brk": {"rear": {"off": [-3.0, -0.5, -9.0], "yaw": -14, "roll": -14, "pitch": -4},
                    "front": {"off": [0, 0, 0], "yaw": 0, "roll": 0, "pitch": 6}}}


# ---------------------------------------------------------------------------------------------- C : Vaisseau modulaire

def model_c():
    cut = 41.0
    S = []
    S.append(box([0, 0, cut / 2], [2.4, 2.4, cut], "plate", sec="rear"))
    S.append(box([0, 0, (cut + 69) / 2], [2.4, 2.4, 69 - cut], "plate", sec="front"))
    # bloc moteur
    eng = [(0, 4.5, 4, 6.0, "gray"), (4, 6.0, 13, 6.0, "white"), (13, 6.0, 16, 3.2, "plate")]
    S += pieces(eng, cut)
    S.append(band(8, 10, 6.2, "orange", cut))
    S.append(band(5, 5.8, 6.2, "plate", cut))
    engines = []
    vols, e = nozzle(0, 0, 0, 2.6, 1.8, 4.6)
    S += vols
    engines.append(e)
    for x, y in [(2.5, 2.5), (-2.5, 2.5), (2.5, -2.5), (-2.5, -2.5)]:
        vols, e = nozzle(x, y, 0, 1.5, 1.2, 3.2)
        S += vols
        engines.append(e)
    # reservoirs
    tank = [(17, 1.5, 18, 2.5, "orange"), (18, 2.5, 19.5, 3.0, "orange"), (19.5, 3.0, 36.5, 3.0, "white"),
            (36.5, 3.0, 38, 2.5, "orange"), (38, 2.5, 39, 1.5, "orange")]
    for z0, r0, z1, r1, m in tank:
        S.append(lathe([[z0, r0], [z1, r1]], m, n=12, c=(6.2, 0), sec="rear", mir=1))
    for z0, z1, m in [(24, 25, "plate"), (31, 32, "plate")]:
        S.append(lathe([[z0, 3.2], [z1, 3.2]], m, n=12, c=(6.2, 0), caps=(1, 1), sec="rear", mir=1))
    for z in (21.5, 33.5):
        S.append(box([2.1, 0, z], [2.2, 0.8, 0.9], "plate", sec="rear", mir=1))
    # conteneurs au-dessus et au-dessous de l'epine
    for i, z in enumerate((20.5, 28.0, 35.5)):
        S.append(box([0, 3.9, z], [5.0, 5.0, 6.0], ["orange", "white", "plate"][i], sec="rear"))
        S.append(box([0, -3.9, z], [5.0, 5.0, 6.0], ["white", "orange", "white"][i], sec="rear"))
    # tambour d'habitation
    drum = [(43, 3.0, 46, 9.0, "plate"), (46, 9.0, 61, 9.0, "white"), (61, 9.0, 64, 4.0, "plate")]
    S += pieces(drum, cut, n=12)
    S.append(lathe([[43, 3.0], [43, 3.0]], "plate", n=12, caps=(1, 0)))
    for z0, z1, m, r in [(50, 52, "orange", 9.2), (57, 58.5, "orange", 9.2), (46.5, 47.5, "plate", 9.2), (59.5, 60.5, "plate", 9.2)]:
        S.append(lathe([[z0, r], [z1, r]], m, n=12, caps=(1, 1)))
    for z in (48.4, 53.5, 55.2, 60.0):
        S.append(box([9.22, 0, z], [0.3, 1.2, 1.4], "glass", rep=list(range(0, 360, 30))))
    # col, nez d'amarrage, antennes
    S.append(lathe([[64, 3.0], [70, 3.0]], "white", n=8))
    S.append(lathe([[70, 3.0], [78, 1.2]], "orange", n=8))
    S.append(lathe([[78, 1.2], [78, 1.2]], "gray", n=8, caps=(0, 1)))
    S.append(lathe([[78, 0.4], [84, 0.4]], "metal", n=4, caps=(0, 1)))
    S.append(box([0, 3.6, 67], [0.25, 3.0, 0.25], "metal"))
    # radiateurs en croix autour du tambour
    S.append(ext("xz", [(9.0, 47), (23.0, 47), (23.0, 59), (9.0, 59)], -0.35, 0.35, "orange", rep=[0, 90, 180, 270]))
    S.append(ext("xz", [(9.0, 52.7), (23.2, 52.7), (23.2, 53.5), (9.0, 53.5)], -0.5, 0.5, "plate", rep=[0, 90, 180, 270]))
    S += [box([0, 0, cut], [2.7, 2.7, 0.3], "dark", sec="rear", only="broken"),
          box([0, 0, cut], [2.7, 2.7, 0.3], "dark", sec="front", only="broken")]
    return {"name": "C", "title": "Vaisseau modulaire", "cut": cut, "solids": S, "engines": engines,
            "brk": {"rear": {"off": [2.0, -0.6, -9.0], "yaw": 10, "roll": 18, "pitch": -5},
                    "front": {"off": [0, 0, 0], "yaw": 0, "roll": 0, "pitch": 6}}}


# ---------------------------------------------------------------------------------------------- la Meridienne en jeu (A + module)

POD_MOUNT = [0.0, -6.05, 34.0]


def octagon(cx, cz, r):
    return [(cx + r * math.cos(math.radians(45 * k + 22.5)), cz + r * math.sin(math.radians(45 * k + 22.5))) for k in range(8)]


def model_meridienne():
    """Le design A tel qu'il part dans le mod : le vaisseau (sans les cloisons de rupture), le berceau du module de secours
    sous le ventre, le module lui-meme (repere propre : +Z vers le haut du module, sa base en z = 0) et un parachute (repere
    propre : +Z vers le sommet, le bord en z = 0). Le module se pose dans le berceau avec la rotation Rx(+90) : z du module
    devient -y du vaisseau, y du module devient z du vaisseau.
    Champ grp = "hull" : les volumes qui forment l'enveloppe creuse du fuselage (l'epave les creuse, le reste est plein)."""
    m = model_a()
    solids = []
    for s in m["solids"]:
        if s.get("only") == "broken":
            continue
        if s["t"] == "lathe" and s["n"] == 8 and max(r for _, r in s["p"]) >= 4.3 and s["p"][0][0] != s["p"][-1][0]:
            s = dict(s, grp="hull")
        solids.append(s)
    # le berceau : une plaque octogonale sous le ventre, qui reste sur l'epave une fois le module parti
    solids.append(ext("xz", octagon(POD_MOUNT[0], POD_MOUNT[2], 5.0), POD_MOUNT[1], POD_MOUNT[1] + 0.65, "plate", sec="front"))
    solids.append(ext("xz", octagon(POD_MOUNT[0], POD_MOUNT[2], 5.0), POD_MOUNT[1] + 0.2, POD_MOUNT[1] + 0.45, "orange", sec="front"))
    glass_profile = [[1.0, 4.5], [2.0, 4.3], [3.0, 3.7], [3.9, 2.8], [4.6, 1.7], [5.0, 0.6]]
    pod = [
        lathe([[0.0, 4.6], [0.0, 4.6]], "dark", n=12, caps=(1, 0)),
        lathe([[0.0, 4.9], [1.0, 4.9]], "orange", n=12, caps=(0, 1)),
        lathe([[1.0, 4.4], [1.0, 4.4]], "plate", n=12, caps=(0, 1)),
        box([-1.2, -0.8, 1.9], [1.8, 1.8, 1.8], "leaf"),
        box([1.1, 1.2, 1.8], [1.6, 1.6, 1.6], "leaf"),
        lathe(glass_profile, "glass", n=12),
        lathe([[1.9, 4.45], [2.4, 4.35]], "white", n=12, caps=(1, 1)),
        lathe([[3.3, 3.55], [3.8, 3.1]], "white", n=12, caps=(1, 1)),
        lathe([[4.7, 1.5], [5.1, 0.55]], "white", n=12, caps=(0, 1)),
        lathe([[5.1, 0.35], [5.1, 0.35]], "glow", n=12, caps=(0, 1)),
        box([4.5, 0.0, -0.6], [0.9, 0.9, 1.2], "dark", rep=[0, 90, 180, 270]),
    ]
    chute = [
        lathe([[0.0, 4.6], [1.0, 4.3], [2.0, 3.5], [2.8, 2.3], [3.3, 1.0], [3.5, 0.0]], "orange", n=8),
        lathe([[0.0, 4.72], [0.55, 4.6]], "white", n=8, caps=(1, 0)),
        lathe([[1.6, 3.95], [2.2, 3.35]], "white", n=8),
    ]
    return {"name": "meridienne", "title": "La Meridienne", "cut": m["cut"], "solids": solids, "engines": m["engines"],
            "brk": m["brk"], "pod": {"mount": POD_MOUNT, "solids": pod}, "chute": {"solids": chute}}


def export_meridienne(path):
    """Ecrit la ressource du mod (assets/gscore/ship/meridienne.json), lue par le client (rendu) et par WreckBuilder (epave)."""
    def rnd(v):
        if isinstance(v, float):
            return round(v, 3)
        if isinstance(v, list):
            return [rnd(x) for x in v]
        if isinstance(v, dict):
            return {k: rnd(x) for k, x in v.items()}
        return v
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(rnd(model_meridienne()), separators=(",", ":")), encoding="utf-8")


# ---------------------------------------------------------------------------------------------- l'actuel, pour comparer

def model_old():
    """La coque actuelle de CrashShipRenderer.java : 28 blocs, octogone de rayon 3,5."""
    segs = [(-12.5, 2.3, -10, 3.5, "gray"), (-10, 3.5, -3, 3.5, "white"), (-3, 3.62, -1, 3.62, "orange"),
            (-1, 3.5, 10, 3.5, "white"), (10, 3.5, 15, 0.7, "orange")]
    S = [lathe([[a, ra], [b, rb]], m) for a, ra, b, rb, m in segs]
    return {"name": "old", "title": "Coque actuelle", "cut": 0.0, "solids": S, "engines": [[0, 0, -12.5, 1.6]], "brk": {}}


MODELS = {"a": model_a, "b": model_b, "c": model_c, "old": model_old}


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    out = Path(__file__).resolve().parent / "models"
    out.mkdir(exist_ok=True)
    for key, fn in MODELS.items():
        m = fn()
        (out / f"{key}.json").write_text(json.dumps(m, indent=1), encoding="utf-8")
        print(key, len(m["solids"]), "volumes")
    target = Path(__file__).resolve().parent.parent.parent / "companion-mod/src/main/resources/assets/gscore/ship/meridienne.json"
    export_meridienne(target)
    print("meridienne ->", target)


if __name__ == "__main__":
    main()
