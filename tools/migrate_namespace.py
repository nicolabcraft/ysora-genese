#!/usr/bin/env python3
"""Migration de l'espace de noms KubeJS `galactic` vers `gscore` (mod compagnon).

Pourquoi : aucun mod ne s'appelle « galactic », donc JEI et Jade affichaient
« galactic » comme mod d'origine. Sous `gscore` (displayName « Galactic Science »)
les objets du pack portent le bon nom.

Ce que fait le script (rejouable, idempotent) :
  1. remplace dans les fichiers texte du dépôt les ids `galactic:x` par `gscore:x`
     (js, json, yaml, toml, snbt, md, py, mcmeta, java) ;
  2. remplace les clés de langue `item|block|tooltip|message|biome.galactic.` ;
  3. remplace les chemins `assets/galactic/`, `data/galactic/` et `"galactic/worldgen/...`
     (générateur de monde) ;
  4. déplace kubejs/assets/galactic -> kubejs/assets/gscore et
     kubejs/data/galactic -> kubejs/data/gscore (fusion avec l'existant, sans écraser).

Les fichiers de langue ne sont PAS fusionnés en un seul : Minecraft fusionne tous les
lang/<langue>.json d'un même espace de noms. Le script vérifie seulement qu'aucune clé
n'existe dans les deux fichiers (sinon il s'arrête).

Intact : le mot « galactic » hors id (phrases, `galacticscience`, chemins G:/dev-tmp/galactic,
noms de fichiers d'outils), les docs de design docs/01-concepts.md, 02 et 03.

Usage : python tools/migrate_namespace.py [--dry-run]
"""
from __future__ import annotations

import argparse
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
KUBEJS = ROOT / "pack" / "overrides" / "kubejs"
MOD_LANG = ROOT / "companion-mod" / "src" / "main" / "resources" / "assets" / "gscore" / "lang"

TEXT_EXT = {".js", ".json", ".yaml", ".yml", ".toml", ".snbt", ".md", ".py", ".mcmeta", ".java"}
SKIP = {
    "docs/01-concepts.md", "docs/02-etude-technique.md", "docs/03-architecture.md",
    "tools/migrate_namespace.py",
}

RULES = [
    # ids : galactic:x, #galactic:x, "galactic:" (préfixes de recettes)
    (re.compile(r"(?<![A-Za-z0-9_.\-])galactic:"), "gscore:"),
    # clés de langue
    (re.compile(r"\b(item|block|tooltip|message|biome)\.galactic\."), r"\1.gscore."),
    # chemins de ressources et du générateur de monde
    (re.compile(r"\b(assets|data)/galactic/"), r"\1/gscore/"),
    (re.compile(r"(?<=[\"'])galactic/(worldgen|textures|lang)/"), r"gscore/\1/"),
]


def tracked_files() -> list[Path]:
    out = subprocess.run(["git", "ls-files", "-co", "--exclude-standard"], cwd=ROOT,
                         capture_output=True, text=True, check=True).stdout
    return [ROOT / line for line in out.splitlines() if line]


def migrate_text(dry: bool) -> int:
    changed = 0
    for path in tracked_files():
        rel = path.relative_to(ROOT).as_posix()
        if rel in SKIP or path.suffix not in TEXT_EXT or not path.is_file():
            continue
        try:
            raw = path.read_bytes()
            text = raw.decode("utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        new = text
        for rx, rep in RULES:
            new = rx.sub(rep, new)
        if new != text:
            changed += 1
            print(("[dry] " if dry else "") + "texte : " + rel)
            if not dry:
                path.write_bytes(new.encode("utf-8"))
    return changed


def merge_dir(src: Path, dst: Path, dry: bool) -> None:
    """Déplace src dans dst, fusion récursive, refuse d'écraser un fichier."""
    if not src.exists():
        return
    print(("[dry] " if dry else "") + f"dossier : {src.relative_to(ROOT).as_posix()} -> {dst.relative_to(ROOT).as_posix()}")
    if dry:
        return
    for item in sorted(src.rglob("*")):
        if item.is_dir():
            continue
        target = dst / item.relative_to(src)
        if target.exists():
            sys.exit(f"collision : {target} existe déjà (source {item})")
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.move(str(item), str(target))
    shutil.rmtree(src)


def check_lang(dry: bool) -> None:
    for lang in ("fr_fr", "en_us"):
        a = KUBEJS / "assets" / ("galactic" if (KUBEJS / "assets" / "galactic").exists() else "gscore") / "lang" / f"{lang}.json"
        b = MOD_LANG / f"{lang}.json"
        if not a.exists() or not b.exists():
            continue
        ka = {k.replace(".galactic.", ".gscore.") for k in json.loads(a.read_text(encoding="utf-8"))}
        kb = set(json.loads(b.read_text(encoding="utf-8")))
        dup = ka & kb
        if dup:
            sys.exit(f"clés de langue en double ({lang}) : {sorted(dup)}")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    dry = ap.parse_args().dry_run
    check_lang(dry)
    n = migrate_text(dry)
    merge_dir(KUBEJS / "assets" / "galactic", KUBEJS / "assets" / "gscore", dry)
    merge_dir(KUBEJS / "data" / "galactic", KUBEJS / "data" / "gscore", dry)
    print(f"{n} fichier(s) texte modifié(s)")


if __name__ == "__main__":
    main()
