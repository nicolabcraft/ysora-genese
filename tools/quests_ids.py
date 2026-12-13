#!/usr/bin/env python3
"""Contrôle statique : chaque objet visé par une quête (tâche, récompense, icône) existe dans les jars du pack.

Deux sources, la seconde l'emporte quand elle existe :
  - le REGISTRE d'objets d'un vrai démarrage (`registre.json`, liste `item`) : un id absent est refusé. C'est la preuve ;
    un modèle présent dans un jar ne prouve pas que l'objet existe (c'est ce qui a laissé passer des ids inexistants) ;
  - à défaut de registre : les modèles assets/<ns>/models/item/*.json des jars de build/cache/mods (voir `packtool fetch`),
    les ressources du mod compagnon et les objets KubeJS (startup_scripts, assets). `minecraft:` est alors toujours accepté.
Les tags (#ns:tag) sont ignorés.

  python tools/quests_ids.py [--registry <registre.json>] [--mods <dossier des jars>]

Registre par défaut : la variable d'environnement GS_REGISTRE, sinon le plus récent `registre.json` trouvé sous
<build_dir>/../mission-quetes/A2/registre/ ou <build_dir>/registre/ (build_dir de local.toml). `--no-registry` force la voie des jars.
Code de sortie 0 si tout existe, 1 sinon. Complète le boot (`packtool boot` liste `invalid_items`).
"""
from __future__ import annotations

import argparse
import json
import os
import re
import sys
import zipfile
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
MODEL = re.compile(r"^assets/([a-z0-9_]+)/models/item/(.+)\.json$")


def mods_dir(arg: str | None) -> Path:
    if arg:
        return Path(arg)
    local = ROOT / "local.toml"
    if local.exists():
        m = re.search(r'build_dir\s*=\s*"([^"]+)"', local.read_text(encoding="utf-8"))
        if m:
            return Path(m.group(1)) / "cache" / "mods"
    return ROOT / "build" / "cache" / "mods"


def index(mods: Path) -> dict[str, set[str]]:
    idx: dict[str, set[str]] = {}
    for jar in mods.glob("*.jar"):
        try:
            names = zipfile.ZipFile(jar).namelist()
        except zipfile.BadZipFile:
            continue
        for n in names:
            m = MODEL.match(n)
            if m:
                idx.setdefault(m.group(1), set()).add(m.group(2))
    for base in (ROOT / "companion-mod" / "src" / "main" / "resources", ROOT / "pack" / "overrides" / "kubejs"):
        for p in base.glob("assets/*/models/item/**/*.json"):
            ns = p.relative_to(base).parts[1]
            idx.setdefault(ns, set()).add(p.relative_to(base / "assets" / ns / "models" / "item").with_suffix("").as_posix())
    for p in (ROOT / "pack" / "overrides" / "kubejs" / "startup_scripts").rglob("*.js"):
        for m in re.finditer(r"['\"]gscore:([a-z0-9_]+)['\"]", p.read_text(encoding="utf-8")):
            idx.setdefault("gscore", set()).add(m.group(1))
    return idx


def exists(idx: dict[str, set[str]], item: str) -> bool:
    ns, _, path = item.partition(":")
    return ns == "minecraft" or path in idx.get(ns, ())


def default_registry() -> Path | None:
    """Registre d'objets par défaut : GS_REGISTRE, sinon le plus récent registre.json connu."""
    env = os.environ.get("GS_REGISTRE")
    if env:
        return Path(env)
    build = mods_dir(None).parent.parent  # <build_dir>/cache/mods -> <build_dir>
    found = [p for base in (build.parent / "mission-quetes" / "A2" / "registre", build / "registre") if base.exists()
             for p in base.glob("registre*.json")]
    return max(found, key=lambda p: p.stat().st_mtime) if found else None


def load_registry(path: Path) -> set[str]:
    """Ids d'objets du registre (liste `item` du JSON produit par le boot)."""
    data = json.loads(path.read_text(encoding="utf-8"))
    items = data.get("item")
    if not isinstance(items, list) or not items:
        raise ValueError(f"{path} : pas de liste `item` exploitable")
    return set(items)


def quest_item_ids(q: dict) -> list[str]:
    """Ids d'objets cités par une quête : tâches, récompenses, icône (les tags #ns:tag sont écartés)."""
    ids = [t["item"] for t in q.get("tasks", []) if isinstance(t.get("item"), str)]
    ids += [r["item"] for r in q.get("rewards", []) if isinstance(r.get("item"), str)]
    if isinstance(q.get("icon"), str):
        ids.append(q["icon"])
    return [i for i in ids if not i.startswith("#")]


def check_chapters(chapters: list[dict], known) -> tuple[int, list[str]]:
    """(nombre de références, liste « chapitre:quête id » des ids refusés) ; `known(id)` dit si l'objet existe."""
    bad, total = [], 0
    for d in chapters:
        for q in d["quests"]:
            for i in quest_item_ids(q):
                total += 1
                if not known(i):
                    bad.append(f"{d['id']}:{q['id']} {i}")
    return total, bad


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--mods", help="dossier des jars (défaut : build/cache/mods de local.toml)")
    ap.add_argument("--registry", help="registre.json d'un démarrage (défaut : voir plus haut)")
    ap.add_argument("--no-registry", action="store_true", help="ne pas utiliser le registre, seulement les jars")
    args = ap.parse_args()
    chapters = [yaml.safe_load(f.read_text(encoding="utf-8")) for f in sorted((ROOT / "quests-src" / "chapters").glob("*.yaml"))]
    reg_path = None if args.no_registry else (Path(args.registry) if args.registry else default_registry())
    if args.registry and not Path(args.registry).exists():
        print(f"registre introuvable : {args.registry}")
        return 1
    if reg_path is not None and reg_path.exists():
        try:
            registry = load_registry(reg_path)
        except (ValueError, json.JSONDecodeError) as err:
            print(f"registre illisible : {err}")
            return 1
        print(f"registre : {reg_path} ({len(registry)} objets)")
        total, bad = check_chapters(chapters, registry.__contains__)
    else:
        mods = mods_dir(args.mods)
        if not mods.exists():
            print(f"jars introuvables : {mods} (lancer `python tools/packtool.py fetch`)")
            return 1
        print("pas de registre : vérification par les modèles des jars (preuve plus faible)")
        idx = index(mods)
        total, bad = check_chapters(chapters, lambda i: exists(idx, i))
    print(f"{total} références d'objets vérifiées, {len(bad)} introuvable(s)")
    for b in bad:
        print("  MANQUANT", b)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
