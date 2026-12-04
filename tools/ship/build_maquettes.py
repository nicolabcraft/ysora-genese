"""Genere les 3 maquettes du vaisseau (option-a/b/c.html + options.json) pour la vue boite view.

Usage : python tools/ship/build_maquettes.py <dossier de sortie>
Puis  : python -I F:/Brains/skills/trois-maquettes/scripts/maquettes.py <dossier>   (cree vue.html)

Les modeles viennent de tools/ship/models.py (aussi ecrits en JSON dans tools/ship/models/), le rendu de ship_view.js.
Les textures sont lues dans le mod (hull_white, hull_orange) et le pack (hull_plating) et integrees en tableaux :
la vue ne charge rien d'externe.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
sys.path.insert(0, str(HERE))
import models  # noqa: E402

TEXTURES = {
    "white": ROOT / "companion-mod/src/main/resources/assets/gscore/textures/block/part/hull_white.png",
    "orange": ROOT / "companion-mod/src/main/resources/assets/gscore/textures/block/part/hull_orange.png",
    "plate": ROOT / "pack/overrides/kubejs/assets/gscore/textures/block/hull_plating.png",
}


def rot_z(p, a):
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
    return (p[0] * c - p[1] * s, p[0] * s + p[1] * c, p[2])


def bbox(model):
    """Boite englobante approchee du modele entier (assez fine pour annoncer les dimensions)."""
    lo, hi = [1e9] * 3, [-1e9] * 3

    def take(p):
        for i in range(3):
            lo[i], hi[i] = min(lo[i], p[i]), max(hi[i], p[i])

    for s in model["solids"]:
        if s.get("only") == "broken":
            continue
        pts = []
        if s["t"] == "lathe":
            rmax = max(r for _, r in s["p"])
            for z, _ in s["p"]:
                for sx, sy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
                    pts.append((s["c"][0] + sx * rmax * s["sx"], s["c"][1] + sy * rmax * s["sy"], z))
        elif s["t"] == "box":
            for sx in (-1, 1):
                for sy in (-1, 1):
                    for sz in (-1, 1):
                        pts.append((s["c"][0] + sx * s["s"][0] / 2, s["c"][1] + sy * s["s"][1] / 2, s["c"][2] + sz * s["s"][2] / 2))
        else:
            for a in (s["a0"], s["a1"]):
                for q in s["pts"]:
                    pts.append((q[0], a, q[1]) if s["plane"] == "xz" else (a, q[0], q[1]))
        for p in pts:
            for mirror in ([False, True] if s.get("mir") else [False]):
                for ang in s.get("rep", [0]):
                    q = (-p[0], p[1], p[2]) if mirror else p
                    take(rot_z(q, ang))
    return [hi[i] - lo[i] for i in range(3)]


def tex_arrays():
    out = {}
    for key, path in TEXTURES.items():
        im = Image.open(path).convert("RGB")
        out[key] = list(im.tobytes())
    return out


OPTIONS = {
    "a": {
        "nom": "Paquebot colonial",
        "pitch": "Le tube actuel devenu un vrai vaisseau : même coque blanche et orange, mais deux fois plus grosse, avec bandes de blindage, verrière, trois dérives et cinq tuyères.",
        "plus": ["Le plus proche de l'actuel : l'épave posée par WreckBuilder (cylindre à fenêtres, bandes orange) reste la même, juste plus grosse.",
                 "Le plus simple à dessiner en jeu : un solide de révolution à 8 faces, déjà ce que fait le client.",
                 "Se casse net en deux tronçons, comme l'épave actuelle."],
        "moins": ["Silhouette la moins surprenante : un cigare orné, lisible mais classique.",
                  "Le rayon passe de 3,5 à 6 blocs, donc l'épave au sol et son carré de construction doivent grandir."],
        "note": "Se casse derrière le milieu : le tronçon arrière porte les trois dérives et les cinq tuyères, le tronçon avant le nez orange et la verrière."
    },
    "b": {
        "nom": "Navette-arche à ailes",
        "pitch": "Un lanceur colonial à ailes delta et dérive centrale : la silhouette se lit tout de suite, même minuscule dans le ciel, et l'épave aura des ailes brisées.",
        "plus": ["La silhouette la plus reconnaissable de loin : les ailes font 58 blocs d'envergure.",
                 "Une épave spectaculaire : fuselage, ailes arrachées, nacelles tordues, dérive plantée.",
                 "Le fuselage garde la même peau blanche et orange que l'épave actuelle."],
        "moins": ["Plus dur à construire au sol : les ailes sont des plans à poser bloc par bloc, avec un carré d'épave plus large.",
                  "Le fuselage aplati (largeur 16, hauteur 10) ne ressemble plus du tout au cylindre actuel."],
        "note": "Se casse derrière la verrière : le tronçon arrière garde ailes, nacelles et dérive, le tronçon avant n'est que le nez avec la cabine."
    },
    "c": {
        "nom": "Vaisseau modulaire",
        "pitch": "Un vaisseau assemblé en orbite : une épine de blindage portant moteurs, réservoirs, conteneurs et un grand tambour d'habitation à hublots, avec des radiateurs en croix.",
        "plus": ["Le plus original et le plus lisible : on voit les modules, donc l'histoire (cargo, moteurs, habitation).",
                 "Se casse naturellement entre le cargo et l'habitation : deux épaves très différentes à explorer.",
                 "Le tambour d'habitation reprend l'épave actuelle (cylindre à fenêtres) pour l'intérieur jouable."],
        "moins": ["Le plus gros à construire : beaucoup de petits volumes et un tronçon arrière en modules éparpillés.",
                  "Moins « naufrage » que « station » : demande des débris de modules pour que l'épave reste crédible."],
        "note": "Se casse sur l'épine entre les conteneurs et le tambour : le tronçon arrière porte les moteurs, réservoirs et conteneurs, le tronçon avant l'habitation, le col et le nez d'amarrage."
    },
}


def li(items):
    return "".join(f"<li>{t}</li>" for t in items)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    out = Path(sys.argv[1]).resolve()
    out.mkdir(parents=True, exist_ok=True)
    models.main()
    tmpl = (HERE / "page.tmpl.html").read_text(encoding="utf-8")
    engine = (HERE / "ship_view.js").read_text(encoding="utf-8")
    tex = json.dumps(tex_arrays())
    old = json.dumps(models.model_old())
    conf = {"titre": "La Méridienne, trois designs", "options": []}
    for key in "abc":
        model = models.MODELS[key]()
        dims = bbox(model)
        meta = OPTIONS[key]
        title = f"Option {key.upper()} : {meta['nom']}"
        note = f"<b>{round(dims[2])} blocs de long</b>, {round(dims[0])} de large, {round(dims[1])} de haut. {meta['note']}"
        html = (tmpl.replace("__TITLE__", title).replace("__PITCH__", meta["pitch"]).replace("__PLUS__", li(meta["plus"]))
                .replace("__MOINS__", li(meta["moins"])).replace("__NOTE__", note)
                .replace("__TEX__", tex).replace("__MODEL__", json.dumps(model)).replace("__OLD__", old)
                .replace("__ENGINE__", engine))
        (out / f"option-{key}.html").write_text(html, encoding="utf-8")
        label = {"a": "Évolution", "b": "Affirmée", "c": "Différente"}[key]
        conf["options"].append({"id": key.upper(), "fichier": f"option-{key}.html", "nom": f"{meta['nom']} ({label})",
                                "pitch": meta["pitch"], "plus": meta["plus"][:2], "moins": meta["moins"][:1]})
        print(key, [round(d, 1) for d in dims])
    (out / "options.json").write_text(json.dumps(conf, ensure_ascii=False, indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
