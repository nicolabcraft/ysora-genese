#!/usr/bin/env python3
"""Contrôle des chemins cités dans l'étude A3.
Usage : python -I A3-verif-chemins.py <A3-etude-kubejs-mdeg.md> "<dossier minecraft de RVII>" <racine du worktree Ysora>

Préfixes reconnus dans les `codes` du document :
  RVII/   dossier kubejs de RVII          (<minecraft>/kubejs/...)
  RVIIC/  dossier config de RVII          (<minecraft>/config/...)
  RVIIM/  dossier mods de RVII            (<minecraft>/mods/...)
  YS/     fichier ou dossier d'Ysora existant (racine du worktree)
  YS+/    fichier à créer : le dossier parent le plus proche doit exister, le fichier ne doit pas exister
Un * dans le chemin est développé (glob). Un / final désigne un dossier.
Code de sortie : 0 si tout existe, 1 sinon."""
import glob
import os
import re
import sys


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 4:
        print(__doc__)
        sys.exit(2)
    doc, mc, ys = sys.argv[1], sys.argv[2], sys.argv[3]
    bases = {
        "RVII/": os.path.join(mc, "kubejs"),
        "RVIIC/": os.path.join(mc, "config"),
        "RVIIM/": os.path.join(mc, "mods"),
        "YS/": ys,
        "YS+/": ys,
    }
    with open(doc, encoding="utf-8") as f:
        texte = f.read()
    cites = set(re.findall(r"`((?:RVII|RVIIC|RVIIM|YS\+|YS)/[^`\s]+)`", texte))
    ok, manquants = 0, []
    for c in sorted(cites):
        prefixe = next(p for p in ("RVIIC/", "RVIIM/", "RVII/", "YS+/", "YS/") if c.startswith(p))
        rel = c[len(prefixe):]
        chemin = os.path.join(bases[prefixe], rel.replace("/", os.sep))
        if prefixe == "YS+/":
            parent = os.path.dirname(chemin.rstrip(os.sep))
            while parent and not os.path.isdir(parent):
                nouveau = os.path.dirname(parent)
                if nouveau == parent:
                    break
                parent = nouveau
            if os.path.exists(chemin):
                manquants.append(f"{c} (existe déjà : ce n'est pas un nouveau fichier)")
            elif not os.path.isdir(parent):
                manquants.append(f"{c} (aucun dossier parent)")
            else:
                ok += 1
            continue
        if "*" in rel:
            if glob.glob(chemin):
                ok += 1
            else:
                manquants.append(c)
        elif os.path.exists(chemin):
            ok += 1
        else:
            manquants.append(c)
    print(f"{len(cites)} chemins cités, {ok} corrects, {len(manquants)} manquants")
    for m in manquants:
        print("MANQUANT", m)
    sys.exit(0 if not manquants else 1)


if __name__ == "__main__":
    main()
