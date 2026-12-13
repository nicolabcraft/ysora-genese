#!/usr/bin/env python3
"""Compte, dans le livre de quêtes de RVII (lecture seule), les références aux objets propres de MLDEG.
Usage : python -I A3-quetes-refs.py "<dossier minecraft de RVII>"
Sortie : une ligne par famille : nombre de références (occurrences d'un id entre guillemets) et nombre de chapitres concernés."""
import os
import re
import sys
import collections

FAMILLES = [
    ("singularités", r"ragnamod_seven:[a-z0-9_]*singularity[a-z0-9_]*"),
    ("matière agglomérée", r"ragnamod_seven:(tiny_)?agglomerate_matter_[a-z0-9_]+"),
    ("quatre cavaliers (war, famine, death, conquest)", r"ragnamod_seven:(war|famine|death|conquest)_[a-z_]+"),
    ("âmes de boss", r"ragnamod_seven:[a-z_]*_soul"),
    ("trophées (trofers)", r"trofers:[a-z_]+"),
    ("machines Custom Machinery", r"custommachinery:custom_machine_item"),
    ("Hostile Neural Networks", r"hostilenetworks:[a-z_]+"),
    ("Gateways", r"gateways:[a-z_]+"),
    ("poulets", r"chickens:[a-z_]+"),
    ("tous les ragnamod_seven (recouvre les familles ci-dessus)", r"ragnamod_seven:[a-z0-9_]+"),
]

def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    racine = os.path.join(sys.argv[1], "config", "ftbquests", "quests")
    textes = {}
    for d, _, fs in os.walk(racine):
        for f in fs:
            if f.endswith(".snbt"):
                with open(os.path.join(d, f), encoding="utf-8", errors="replace") as fh:
                    textes[os.path.relpath(os.path.join(d, f), racine).replace("\\", "/")] = fh.read()
    print(f"{len(textes)} fichiers snbt lus dans {racine}")
    for nom, motif in FAMILLES:
        rx = re.compile(r'["\'](' + motif + r')["\']')
        total = 0
        chapitres = collections.Counter()
        for chemin, t in textes.items():
            n = len(rx.findall(t))
            if n:
                total += n
                chapitres[chemin] = n
        top = ", ".join(f"{os.path.basename(c)[:-5]} {n}" for c, n in chapitres.most_common(4))
        print(f"{nom} | {total} références | {len(chapitres)} fichiers | principaux : {top}")

if __name__ == "__main__":
    main()
