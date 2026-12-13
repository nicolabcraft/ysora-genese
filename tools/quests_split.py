#!/usr/bin/env python3
"""Découpage du livre façon Ragnamod VII : une quête par machine (outil de réécriture de quests-src).

Une quête qui demande plusieurs objets différents garde le premier (avec son texte, ses autres tâches et ses
récompenses) ; chaque autre objet devient une quête à lui, en colonne sous la quête d'origine (chacune dépend de la
précédente, comme les paliers et les pièces de multibloc de Ragnamod VII). Les quêtes qui dépendaient de la quête
d'origine en dépendent toujours. Le titre de la nouvelle quête est le nom de l'objet (langues du jeu, lues dans les
jars) ; son texte reste à écrire (`todo_text`, que `tools/quests.py build` refuse tant qu'il en reste).

Ne sont pas découpés : les chapitres placés à la main (x/y), les groupes `guides` et `oeuvres` et le chapitre
`contrats` (étapes et livraisons qui vont ensemble), une quête `dependency_requirement`, une armure (casque, plastron,
jambières, bottes), une famille de conduits d'un même palier (basic_, advanced_, elite_, ultimate_...).

  python tools/quests_split.py [--src quests-src] [--chapter ID ...] [--dry-run]

Sortie déterministe ; seuls les blocs des quêtes découpées changent (le reste du fichier est recopié octet pour octet).
"""
from __future__ import annotations

import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_ids  # noqa: E402
import quests_rvii as qr  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SKIP_GROUPS = {"guides", "oeuvres"}
SKIP_CHAPTERS = {"contrats"}
ARMOR = re.compile(r"(helmet|chestplate|leggings|boots|bodyarmor|pants|gown|mask|hood|robe|_chest|_legs|_feet|_head)$")
TIERS = ("basic_", "advanced_", "elite_", "ultimate_", "starter_", "simple_", "hardened_", "reinforced_", "resonant_")
SPLIT_REWARD = {"type": "xp", "amount": 15}


def lang_names(mods: Path) -> dict[str, dict[str, str]]:
    """{'fr': {clé: nom}, 'en': {...}} des jars du pack et des assets du pack (KubeJS, gscore)."""
    out = {"fr": {}, "en": {}}
    files = {"fr": "fr_fr.json", "en": "en_us.json"}
    jars = sorted(mods.glob("*.jar"))
    for jar in jars:
        try:
            z = zipfile.ZipFile(jar)
        except zipfile.BadZipFile:
            continue
        for n in z.namelist():
            for lg, f in files.items():
                if n.startswith("assets/") and n.endswith("/lang/" + f):
                    try:
                        out[lg].update(json.loads(z.read(n).decode("utf-8")))
                    except (ValueError, UnicodeDecodeError):
                        pass
    for base in (ROOT / "pack" / "overrides" / "kubejs", ROOT / "companion-mod" / "src" / "main" / "resources"):
        for lg, f in files.items():
            for p in base.glob(f"assets/*/lang/{f}"):
                try:
                    out[lg].update(json.loads(p.read_text(encoding="utf-8")))
                except ValueError:
                    pass
    return out


def item_name(names: dict, item: str, lang: str) -> str:
    ns, _, path = item.partition(":")
    for key in (f"item.{ns}.{path}", f"block.{ns}.{path}"):
        v = names[lang].get(key) or names["en"].get(key)
        if v:
            return re.sub(r"[\u2013\u2014]", "-", re.sub(r"§.", "", v)).strip()
    return qr.humanize(item)


def keep_together(items: list[str]) -> bool:
    paths = [i.partition(":")[2] for i in items]
    if all(ARMOR.search(p) for p in paths):
        return True
    for t in TIERS:
        if all(p.startswith(t) for p in paths):
            return True
    return False


def slug(item: str) -> str:
    return re.sub(r"[^a-z0-9_]+", "_", item.partition(":")[2].lower()).strip("_")[:40]


def split_chapter(yc: "qr.YChapter", names: dict) -> tuple[list[list[str]], int]:
    """Blocs du chapitre après découpage, et nombre de quêtes ajoutées."""
    used = {q["id"] for q in yc.quests}
    blocks, added = [], 0
    for b in yc.blocks:
        q = b.q
        items, seen = [], set()
        for t in q.get("tasks", []):
            if t.get("type", "item") == "item" and isinstance(t.get("item"), str) and t["item"] not in seen:
                items.append(t["item"])
                seen.add(t["item"])
        if len(items) < 2 or q.get("dependency_requirement") or q.get("x") is not None or keep_together(items):
            blocks.append(b.lines)
            continue
        first, rest = items[0], items[1:]
        lines = list(b.lines)
        # retire du bloc d'origine les tâches des objets déplacés (lignes « - {type: item, item: X ...} » ou « - {item: X} »)
        moved = set(rest)
        kept, section = [], None
        for ln in lines:
            h = re.match(r"^    ([a-z_]+):", ln)
            if h:
                section = h.group(1)
            m = re.match(r"^      - \{.*?item: ([a-z0-9_.:/-]+)[,}]", ln)
            if section == "tasks" and m and m.group(1) in moved and ("type: item" in ln or "type:" not in ln):
                moved.discard(m.group(1))
                continue
            kept.append(ln)
        if moved:       # tâche écrite sur plusieurs lignes : on ne touche pas à cette quête
            blocks.append(b.lines)
            continue
        blocks.append(kept)
        prev = q["id"]
        tasks_by_item = {t["item"]: t for t in q.get("tasks", []) if isinstance(t.get("item"), str)}
        for it in rest:
            base = f"{q['id']}_{slug(it)}"
            nid, n = base, 2
            while nid in used:
                nid, n = f"{base}_{n}", n + 1
            used.add(nid)
            task = {k: v for k, v in tasks_by_item[it].items()}
            task.setdefault("type", "item")
            fr, en = item_name(names, it, "fr"), item_name(names, it, "en")
            todo = f"{fr} : quête découpée de « {q['title']['fr']} », texte à écrire"
            out = [f"  - id: {nid}", f"    dependencies: [{prev}]", f"    title: {qr.y_text(fr, en)}",
                   f"    todo_text: {json.dumps(todo, ensure_ascii=False)}",
                   "    tasks:", f"      - {qr.y_val(task)}", "    rewards:", f"      - {qr.y_val(SPLIT_REWARD)}"]
            blocks.append(out)
            prev = nid
            added += 1
    return blocks, added


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    ap.add_argument("--chapter", nargs="*", default=None)
    ap.add_argument("--mods", type=Path, default=None)
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args(argv)
    sys.stdout.reconfigure(encoding="utf-8")
    names = lang_names(quests_ids.mods_dir(args.mods))
    groups_skip = SKIP_GROUPS
    total = 0
    for f in sorted((args.src / "chapters").glob("*.yaml")):
        yc = qr.YChapter(f)
        if args.chapter and yc.id not in args.chapter:
            continue
        if yc.group in groups_skip or yc.id in SKIP_CHAPTERS or any(q.get("x") is not None for q in yc.quests):
            continue
        blocks, added = split_chapter(yc, names)
        if not added:
            continue
        total += added
        print(f"{yc.id:24} +{added}")
        if not args.dry_run:
            f.write_bytes(qr.join_blocks(yc.header, blocks, yc.crlf))
    print(f"TOTAL +{total}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
