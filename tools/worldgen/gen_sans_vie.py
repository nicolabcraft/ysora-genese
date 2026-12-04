"""Retire de la surface d'Ysora les structures habitees ou vivantes des mods.

Ysora est une planete morte sans air : une ferme, une maison, un campement ou un marche a l'air libre (avec leurs
villageois, vaches, chevaux) cassent le lore. Les structures de Moog's Voyager Structures (MVS) visent
`#c:is_overworld`, qui contient les biomes d'Ysora ; trois structures de Mowzie's Mobs (monastere, bosquet des
Umvuthana, antre du Frostmaw) visent l'etiquette partagee avec la chambre Wrought, reservee par une etiquette de
biomes d'Ysora et filtree seulement par la config du mod.

Sortie, pour chaque structure : une copie du fichier du jar, `biomes` remplace par l'etiquette vide
`gscore:no_structure` (pack/overrides/kubejs/data/gscore/tags/worldgen/biome/no_structure.json). Les fichiers
deja presents (castle_ruins et statue_ruins de MVS, reglees a la main pour Ysora) ne sont pas touches.

Lecture des jars : build_dir de local.toml (sinon <depot>/build), sous-dossier cache/mods.
Usage : python tools/worldgen/gen_sans_vie.py
Voir docs/monde/structures.md (section Structures exclues d'Ysora).
"""
import glob
import json
import pathlib
import tomllib
import zipfile

REPO = pathlib.Path(__file__).resolve().parents[2]
DATA = REPO / "pack/overrides/kubejs/data"
LOCAL = tomllib.loads((REPO / "local.toml").read_text(encoding="utf-8")) if (REPO / "local.toml").exists() else {}
CACHE = pathlib.Path(LOCAL.get("build_dir", REPO / "build")) / "cache" / "mods"

NONE_TAG = "#gscore:no_structure"
# jar -> (espace de noms, structures visees ; None = toutes celles qui visent #c:is_overworld)
SOURCES = [
    ("*MoogsVoyagerStructures*.jar", "mvs", None),
    ("*mowziesmobs*.jar", "mowziesmobs", {"frostmaw_spawn", "monastery", "umvuthana_grove"}),
]


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")


def main():
    write(DATA / "gscore/tags/worldgen/biome/no_structure.json", json.dumps({"replace": False, "values": []}, indent=2) + "\n")
    total = 0
    for pattern, namespace, wanted in SOURCES:
        jars = sorted(glob.glob(str(CACHE / pattern)))
        if not jars:
            raise SystemExit(f"jar introuvable : {CACHE / pattern} (python tools/packtool.py fetch)")
        with zipfile.ZipFile(jars[-1]) as z:
            prefix = f"data/{namespace}/worldgen/structure/"
            for name in sorted(z.namelist()):
                if not (name.startswith(prefix) and name.endswith(".json")):
                    continue
                short = name[len(prefix):-5]
                target = DATA / namespace / "worldgen/structure" / f"{short}.json"
                if target.exists():
                    continue  # reglage a la main pour Ysora
                structure = json.loads(z.read(name).decode("utf-8-sig"))
                if wanted is None:
                    if structure.get("biomes") != "#c:is_overworld":
                        continue
                elif short not in wanted:
                    continue
                structure["biomes"] = NONE_TAG
                write(target, json.dumps(structure, indent=2, ensure_ascii=False) + "\n")
                total += 1
    print(f"{total} structures retirees d'Ysora")


if __name__ == "__main__":
    main()
