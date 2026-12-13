#!/usr/bin/env python3
"""Inventaire chiffré du dossier kubejs de RVII (lecture seule). Lignes = nombre de \n, comme wc -l.
Usage : python inventaire.py <dossier kubejs RVII> [--ysora <dossier kubejs Ysora>]
Sortie : tableaux Markdown sur la sortie standard. Aucun fichier du dossier lu n'est modifie."""
import os
import re
import sys
import json

def lire(p):
    with open(p, encoding="utf-8", errors="replace") as f:
        return f.read()

def lignes(txt):
    return txt.count("\n")

def fonctions_locales(txt):
    return set(re.findall(r"function\s+([A-Za-z_]\w*)\s*\(", txt))

def appels(txt, noms):
    total = 0
    for n in noms:
        total += len(re.findall(r"(?<![\w.])" + re.escape(n) + r"\s*\(", txt)) - len(
            re.findall(r"function\s+" + re.escape(n) + r"\s*\(", txt))
    return total

def stats_script(chemin):
    t = lire(chemin)
    f = fonctions_locales(t)
    return {
        "lignes": lignes(t),
        "shaped": len(re.findall(r"\be\.shaped\(", t)),
        "shapeless": len(re.findall(r"\be\.shapeless\(", t)),
        "custom": len(re.findall(r"\be\.custom\(", t)),
        "four": len(re.findall(r"\be\.(smelting|blasting|smoking|campfire|smithing|stonecutting)\(", t)),
        "aides": appels(t, f),
        "remove": len(re.findall(r"\be\.remove\w*\(", t)) + len(re.findall(r"\br\('", t)),
        "replace": len(re.findall(r"\be\.replace\w*\(", t)) + len(re.findall(r"\breplaceIO\(", t)),
        "create": len(re.findall(r"\.create\(", t)),
    }

def parcourir(racine, sous):
    res = []
    base = os.path.join(racine, sous)
    for d, _, fs in os.walk(base):
        for f in sorted(fs):
            if f.endswith(".js"):
                p = os.path.join(d, f)
                res.append((os.path.relpath(p, racine).replace("\\", "/"), stats_script(p)))
    return sorted(res)

def compte_dossiers(racine, sous, profondeur=2):
    c = {}
    base = os.path.join(racine, sous)
    for d, _, fs in os.walk(base):
        rel = os.path.relpath(d, base).replace("\\", "/")
        parts = [] if rel == "." else rel.split("/")
        cle = "/".join(parts[:profondeur]) if parts else "."
        c[cle] = c.get(cle, 0) + len(fs)
    return c

def main():
    sys.stdout.reconfigure(encoding="utf-8")
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        sys.exit(1)
    racine = args[0]
    print("## Scripts par dossier\n")
    for sous in ("startup_scripts", "client_scripts", "server_scripts"):
        print(f"### {sous}\n")
        print("| fichier | lignes | shaped | shapeless | custom | fours | appels d'aides | remove | replace | create |")
        print("|---|---|---|---|---|---|---|---|---|---|")
        tot = {}
        for chemin, s in parcourir(racine, sous):
            print(f"| {chemin} | {s['lignes']} | {s['shaped']} | {s['shapeless']} | {s['custom']} | {s['four']} | {s['aides']} | {s['remove']} | {s['replace']} | {s['create']} |")
            for k, v in s.items():
                tot[k] = tot.get(k, 0) + v
        print(f"| **total** | {tot.get('lignes',0)} | {tot.get('shaped',0)} | {tot.get('shapeless',0)} | {tot.get('custom',0)} | {tot.get('four',0)} | {tot.get('aides',0)} | {tot.get('remove',0)} | {tot.get('replace',0)} | {tot.get('create',0)} |\n")
    for sous in ("data", "assets"):
        print(f"### {sous} (fichiers par espace de noms et dossier)\n")
        c = compte_dossiers(racine, sous)
        for k in sorted(c, key=lambda x: -c[x])[:40]:
            print(f"- {sous}/{k} : {c[k]}")
        print(f"- total : {sum(c.values())}\n")

if __name__ == "__main__":
    main()
