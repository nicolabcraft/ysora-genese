#!/usr/bin/env python3
"""Compare les modèles Hostile Neural Networks de RVII (kubejs/data/hostilenetworks/data_models) avec ceux du jar 1.21.1 du pack.
Usage : python -I A3-hnn-diff.py "<dossier kubejs RVII>" "<jar HostileNeuralNetworks 1.21.1>" "<liste des ids de mods d'Ysora, un par ligne>"
Sortie : nombre de modèles par espace de noms, puis les modèles absents du jar dont le mod est dans Ysora."""
import os
import re
import sys
import json
import zipfile
import collections

def charger(t):
    try:
        return json.loads(t)
    except ValueError:
        return json.loads(re.sub(r",\s*([}\]])", r"\1", t))

def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 4:
        print(__doc__)
        sys.exit(1)
    kubejs, jar, mods = sys.argv[1], sys.argv[2], sys.argv[3]
    base = os.path.join(kubejs, "data", "hostilenetworks", "data_models")
    rvii = {}
    for d, _, fs in os.walk(base):
        for f in fs:
            p = os.path.join(d, f)
            with open(p, encoding="utf-8") as fh:
                rvii[os.path.relpath(p, base).replace("\\", "/")] = charger(fh.read())
    z = zipfile.ZipFile(jar)
    dans_jar = set()
    for n in z.namelist():
        if n.startswith("data/hostilenetworks/data_models/") and n.endswith(".json"):
            e = json.loads(z.read(n).decode()).get("entity")
            if e:
                dans_jar.add(e)
    with open(mods, encoding="utf-8") as fh:
        ys = set(fh.read().split())
    ns = collections.Counter(j.get("type", "?").split(":")[0] for j in rvii.values())
    print(f"{len(rvii)} modèles RVII, {len(dans_jar)} entités couvertes par le jar 1.21.1")
    for k, v in sorted(ns.items(), key=lambda x: -x[1]):
        print(f"  {k} : {v}")
    # espace de noms d'entité -> id de mod d'Ysora (les entités vanilla et celles de mods présents)
    correspondance = {"minecraft": "minecraft", "undergarden": "the-undergarden", "infernalexp": "infernal-expansion-redux",
                      "cataclysm": "cataclysm", "botania": "botania", "twilightforest": "twilight-forest",
                      "artifacts": "artifacts", "ars_nouveau": "ars-nouveau"}
    absents = [(r, j["type"]) for r, j in sorted(rvii.items()) if j.get("type") not in dans_jar]
    utiles = [(r, t) for r, t in absents if correspondance.get(t.split(":")[0], "") in ys or t.startswith("minecraft:")]
    print(f"{len(absents)} modèles RVII absents du jar ; {len(utiles)} dont le mod est dans Ysora :")
    for r, t in utiles:
        print(f"  {r} -> {t}")

if __name__ == "__main__":
    main()
