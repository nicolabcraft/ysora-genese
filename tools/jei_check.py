#!/usr/bin/env python3
"""Contrôle JEI : chaque objet propre au pack a une recette ou une page d'information visible dans JEI.

Deux volets :
  1. Statique (sans serveur) : chaque entrée de GS_OBTENTION (startup_scripts/obtention.js) a son texte FR et EN
     (clé jei.gscore.info.<nom>) ; les quatre clés des pages de poulets existent en FR et EN ; aucun tiret cadratin.
  2. Journal d'un démarrage serveur : lit les lignes [GS-JEI] de <dossier serveur>/logs/kubejs/server.log
     (écrites par server_scripts/checks/jei_check.js, qui voit les vraies recettes chargées) et liste les objets
     sans recette ni information, les entrées périmées et les poulets sans obtention.

  python tools/jei_check.py                     volet statique seulement
  python tools/jei_check.py --log CHEMIN        ajoute le volet journal (logs/kubejs/server.log d'un serveur de test)

Code de sortie : 0 si tout est couvert, 1 sinon. La liste finale attendue est vide.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

RACINE = Path(__file__).resolve().parents[1]
KUBEJS = RACINE / "pack" / "overrides" / "kubejs"
LANG = KUBEJS / "assets" / "gscore" / "lang"
CLES_POULETS = ["cross", "bath", "start", "lay"]


def entrees_obtention() -> list[str]:
    texte = (KUBEJS / "startup_scripts" / "obtention.js").read_text(encoding="utf-8")
    bloc = re.search(r"global\.GS_OBTENTION = \{(.*?)\n\}", texte, re.S)
    return re.findall(r"^\s*([a-z0-9_]+):", bloc.group(1), re.M) if bloc else []


def entrees_ext() -> list[str]:
    texte = (KUBEJS / "startup_scripts" / "obtention.js").read_text(encoding="utf-8")
    bloc = re.search(r"global\.GS_OBTENTION_EXT = \{(.*?)\n\}", texte, re.S)
    return re.findall(r"^\s*['\"]([a-z0-9_.-]+:[a-z0-9_./-]+)['\"]:", bloc.group(1), re.M) if bloc else []


def statique() -> list[str]:
    erreurs = []
    noms = entrees_obtention()
    ext = entrees_ext()
    if not noms:
        erreurs.append("GS_OBTENTION vide ou illisible")
    for langue in ("fr_fr", "en_us"):
        lang = json.loads((LANG / f"{langue}.json").read_text(encoding="utf-8"))
        for nom in noms:
            cle = f"jei.gscore.info.{nom}"
            if cle not in lang:
                erreurs.append(f"{langue} : clé manquante {cle}")
        for ident in ext:
            cle = "jei.gscore.ext." + re.sub(r"[:/]", ".", ident)
            if cle not in lang:
                erreurs.append(f"{langue} : clé manquante {cle}")
        for k in CLES_POULETS:
            if f"jei.gscore.chicken.{k}" not in lang:
                erreurs.append(f"{langue} : clé manquante jei.gscore.chicken.{k}")
        for cle, valeur in lang.items():
            if cle.startswith("jei.gscore.") and ("\u2014" in valeur or "\u2013" in valeur):
                erreurs.append(f"{langue} : tiret cadratin dans {cle}")
    return erreurs


def journal(chemin: Path) -> list[str]:
    erreurs = []
    if not chemin.exists():
        return [f"journal introuvable : {chemin}"]
    lignes = [l for l in chemin.read_text(encoding="utf-8", errors="replace").splitlines() if "[GS-JEI]" in l]
    if not lignes:
        return ["aucune ligne [GS-JEI] : le contrôle n'a pas tourné"]
    for l in lignes:
        msg = l.split("[GS-JEI]", 1)[1].strip()
        print("  [GS-JEI]", msg)
        if re.match(r"(SANS-RECETTE|INFO-ORPHELINE|POULET-SANS-OBTENTION)", msg):
            erreurs.append(msg)
    return erreurs


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--log", type=Path, help="logs/kubejs/server.log d'un serveur de test")
    args = parser.parse_args()
    erreurs = statique()
    print(f"statique : {len(entrees_obtention())} pages d'information, {len(erreurs)} erreur(s)")
    if args.log:
        erreurs += journal(args.log)
    print("objets sans recette ni information :", "aucun" if not erreurs else "")
    for e in erreurs:
        print("  -", e)
    return 1 if erreurs else 0


if __name__ == "__main__":
    sys.exit(main())
