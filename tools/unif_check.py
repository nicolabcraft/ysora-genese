#!/usr/bin/env python3
"""Contrôle d'unification : aucun doublon de matériau masqué ne reste fabricable.

Deux volets :
  1. Statique (sans serveur) : materials.json (AlmostUnified) est un JSON valide, chaque entrée de priority_overrides
     désigne un tag c:<type>/<matériau> et un mod présent dans pack/mods.toml (ou minecraft), et aucun doublon de clé.
  2. Journal d'un démarrage serveur : lit les lignes [GS-UNIF] de <dossier serveur>/logs/kubejs/server.log
     (écrites par server_scripts/checks/unif_check.js, qui voit les vraies recettes chargées) et échoue si un
     objet masqué par l'unification est encore produit par une recette hors liste d'exceptions (GS_UNIF_EXCEPTIONS).

  python tools/unif_check.py                    volet statique seulement
  python tools/unif_check.py --log CHEMIN       ajoute le volet journal (logs/kubejs/server.log d'un serveur de test)

Code de sortie : 0 si tout est unifié, 1 sinon.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
import tomllib
from pathlib import Path

RACINE = Path(__file__).resolve().parents[1]
MATERIALS = RACINE / "pack" / "overrides" / "config" / "almostunified" / "unification" / "materials.json"
MODS = RACINE / "pack" / "mods.toml"
TAG = re.compile(r"^c:[a-z_]+(/[a-z_]+)+$")


def ids_de_mods() -> set[str]:
    data = tomllib.loads(MODS.read_text(encoding="utf-8"))
    ids = {m["id"].replace("-", "_") for m in data.get("mod", []) if "id" in m}
    # ids de mods dont le modId diffère de l'id du pack, ou fournis par un autre jar
    return ids | {"minecraft", "kubejs", "create", "immersiveengineering", "mekanism"}


def statique() -> list[str]:
    erreurs: list[str] = []
    try:
        cles: list[str] = []

        def paires(couples):
            cles.extend(k for k, _ in couples)
            return dict(couples)

        cfg = json.loads(MATERIALS.read_text(encoding="utf-8"), object_pairs_hook=paires)
    except (OSError, ValueError) as e:
        return [f"materials.json illisible : {e}"]
    doublons = {k for k in cles if cles.count(k) > 1 and k.startswith("c:")}
    for k in sorted(doublons):
        erreurs.append(f"clé en double dans materials.json : {k}")
    mods = ids_de_mods()
    for tag, mod in cfg.get("priority_overrides", {}).items():
        if not TAG.match(tag):
            erreurs.append(f"priority_overrides : tag invalide {tag}")
        if mod not in mods:
            erreurs.append(f"priority_overrides : mod inconnu {mod} pour {tag}")
    for mod in cfg.get("mod_priorities", []):
        if mod not in mods:
            erreurs.append(f"mod_priorities : mod inconnu {mod}")
    return erreurs


def journal(chemin: Path) -> list[str]:
    if not chemin.exists():
        return [f"journal introuvable : {chemin}"]
    lignes = [l for l in chemin.read_text(encoding="utf-8", errors="replace").splitlines() if "[GS-UNIF]" in l]
    if not lignes:
        return ["aucune ligne [GS-UNIF] : le contrôle n'a pas tourné (drapeau kubejs/config/dev_checks absent ?)"]
    erreurs = []
    for l in lignes:
        msg = l.split("[GS-UNIF]", 1)[1].strip()
        if msg.startswith("CIBLE"):
            continue
        print("  [GS-UNIF]", msg)
        if msg.startswith("DOUBLON") or re.search(r"\d+ avec doublon", msg) and not re.search(r" 0 avec doublon", msg):
            erreurs.append(msg)
    return erreurs


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--log", type=Path, help="logs/kubejs/server.log d'un serveur de test")
    args = parser.parse_args()
    erreurs = statique()
    print(f"statique : {len(erreurs)} erreur(s)")
    if args.log:
        erreurs += journal(args.log)
    print("doublons d'unification :", "aucun" if not erreurs else "")
    for e in erreurs:
        print("  -", e)
    return 1 if erreurs else 0


if __name__ == "__main__":
    sys.exit(main())
