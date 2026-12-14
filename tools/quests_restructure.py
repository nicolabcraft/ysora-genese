#!/usr/bin/env python3
"""Réorganisation du livre en chapitres par mod, comme Ragnamod VII (#7). Outil ponctuel sur quests-src.

Les chapitres de progression (départ, histoire, œuvres, guides, Hélion, Portes, Ysora, Gardiens) ne bougent pas.
Dans les autres, chaque quête rejoint le chapitre de son mod (premier objet de ses tâches, sinon son icône) ;
les petits mods vont dans « Divers ». Une quête sans objet suit sa première dépendance du chapitre ; un objet
vanilla, du pack ou un tag reste dans son chapitre s'il est gardé. Une quête déplacée garde ses ids FTB
(clé `legacy: "<ancien chapitre>:<ancien id>"`), toutes les références (dépendances, liens des descriptions) suivent.

  python tools/quests_restructure.py [--src quests-src] [--dry-run]
"""
from __future__ import annotations

import argparse
import re
import sys
from collections import defaultdict, Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_rvii as qr  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
FIXED = {"accueil", "feuille_de_route", "naufrage", "oxygene", "atmosphere", "hydrosphere", "biosphere", "magnetosphere",
         "eveil", "synthese", "moteur_stellaire", "contrats", "portes", "ysora", "gardiens", "energie", "minerais",
         "guide_machines", "guide_minerais", "guide_nucleaire"}
FIXED_PREFIX = ("oeuvre_",)
NS = {
    "mecanique": "create createaddition createoreexcavation copycats sliceanddice createcasing create_enchantment_industry",
    "stockage": "ae2 ae2additions megacells extendedae expandedae appflux advanced_ae merequester",
    "industrie": "immersiveengineering",
    "pneumaticcraft": "pneumaticcraft",
    "mekanism": "mekanism mekanismgenerators mekanismtools",
    "powah": "powah",
    "industrial_foregoing": "industrialforegoing",
    "draconic_evolution": "draconicevolution",
    "enderio": "enderio",
    "reacteurs": "bigreactors",
    "integrated": "integrateddynamics integratedtunnels integratedscripting integratedcrafting integratedterminals",
    "ordinateurs": "computercraft advancedperipherals cccbridge",
    "logistique": "xnet rftoolsbase rftoolsbuilder",
    "alchimie": "alchemistry chemlib",
    "oritech": "oritech",
    "hostilenetworks": "hostilenetworks",
    "nuclearcraft": "nuclearcraft",
    "agriculture": "mysticalagriculture mysticalagradditions",
    "poulets": "chickens",
    "botania": "botania",
    "source": "ars_nouveau ars_elemental ars_creo ars_elemancy ars_controle ars_additions toomanyglyphs not_enough_glyphs",
    "aura": "naturesaura",
    "arcanus": "forbidden_arcanus",
    "ames_sorts": "malum",
    "esprits": "occultism",
    "sang": "evilcraft",
    "psi": "psi",
    "espace": "ad_astra",
    "undergarden": "undergarden",
}
NS_TO = {ns: cid for cid, s in NS.items() for ns in s.split()}
NEUTRAL = {"minecraft", "gscore", "c", "patchouli", "ftbquests"}
DIVERS = "divers"
STAY = {"poulets", "mekanism", "botania", "psi", "powah", "industrial_foregoing", "draconic_evolution", "espace",
        "source", "esprits", "aura", "alchimie", "enderio", "reacteurs", "integrated", "ordinateurs", "undergarden"}
SPLITS = {("industrie", "pneumaticcraft")}
ENTRY_MOVES = {"stockage"}     # entrée du chapitre de stockage (Sophisticated Storage) : part dans Divers
# chapitres gardés (cible d'un mod) : titre, et pour un chapitre neuf, groupe, ordre et sous-titre
TITLES = {
    "mecanique": ("Create", "Create"), "stockage": ("Applied Energistics 2", "Applied Energistics 2"),
    "industrie": ("Immersive Engineering", "Immersive Engineering"), "pneumaticcraft": ("PneumaticCraft", "PneumaticCraft"),
    "mekanism": ("Mekanism", "Mekanism"), "powah": ("Powah", "Powah"),
    "industrial_foregoing": ("Industrial Foregoing", "Industrial Foregoing"),
    "draconic_evolution": ("Draconic Evolution", "Draconic Evolution"), "enderio": ("Ender IO", "Ender IO"),
    "reacteurs": ("Extreme Reactors", "Extreme Reactors"), "integrated": ("Integrated Dynamics", "Integrated Dynamics"),
    "ordinateurs": ("CC: Tweaked", "CC: Tweaked"), "logistique": ("RFTools et XNet", "RFTools and XNet"),
    "alchimie": ("Alchemistry", "Alchemistry"), "oritech": ("Oritech", "Oritech"),
    "hostilenetworks": ("Hostile Neural Networks", "Hostile Neural Networks"), "nuclearcraft": ("NuclearCraft", "NuclearCraft"),
    "agriculture": ("Mystical Agriculture", "Mystical Agriculture"), "poulets": ("Chickens", "Chickens"),
    "botania": ("Botania", "Botania"), "source": ("Ars Nouveau", "Ars Nouveau"), "aura": ("Nature's Aura", "Nature's Aura"),
    "arcanus": ("Forbidden & Arcanus", "Forbidden & Arcanus"), "ames_sorts": ("Malum", "Malum"),
    "esprits": ("Occultism", "Occultism"), "sang": ("EvilCraft", "EvilCraft"), "psi": ("Psi", "Psi"),
    "espace": ("Ad Astra", "Ad Astra"), "undergarden": ("The Undergarden", "The Undergarden"),
    DIVERS: ("Divers", "Miscellaneous"),
}
NEW = {
    "pneumaticcraft": ("technologie", ("Air comprimé, tubes et drones", "Compressed air, tubes and drones")),
    "oritech": ("technologie", ("Machines lourdes et accélérateur", "Heavy machines and the accelerator")),
    "hostilenetworks": ("technologie", ("Simuler les créatures pour leurs butins", "Simulate creatures for their loot")),
    "nuclearcraft": ("technologie", ("Fission, fusion et accélérateurs", "Fission, fusion and accelerators")),
    DIVERS: ("technologie", ("Petits mods utiles : stockage, confort, outils, cuisine", "Handy small mods: storage, comfort, tools, cooking")),
}
GUIDES = {"energie", "minerais"}       # chapitres de thème gardés, rangés dans les guides


def main_ns(q: dict) -> str | None:
    for t in q.get("tasks", []):
        it = t.get("item")
        if isinstance(it, str):
            return it.lstrip("#").split(":")[0]
        if isinstance(it, dict) and isinstance(it.get("id"), str):
            return it["id"].split(":")[0]
    ic = q.get("icon")
    ic = ic if isinstance(ic, str) else ic.get("id") if isinstance(ic, dict) else None
    return ic.split(":")[0] if ic else None


def plan(chapters: dict) -> dict:
    """{(chapitre, id): chapitre cible} pour les quêtes des chapitres mobiles."""
    movable = [cid for cid in chapters if cid not in FIXED and not cid.startswith(FIXED_PREFIX)]
    kept = set(NS) | {DIVERS}
    dest: dict[tuple, str] = {}
    for cid in movable:
        yc = chapters[cid]
        ids = {q["id"] for q in yc.quests}
        pending = list(yc.quests)
        entry = yc.entry()
        if cid in kept and cid not in ENTRY_MOVES:      # la quête d'entrée d'un chapitre gardé y reste (porte d'ère)
            dest[(cid, entry)] = cid
            pending = [q for q in pending if q["id"] != entry]
        for _ in range(len(pending) + 1):
            rest = []
            for q in pending:
                ns = main_ns(q)
                if ns and ns not in NEUTRAL:
                    to = NS_TO.get(ns, DIVERS)
                    if cid in NS and to != cid and (cid in STAY or (to != DIVERS and (cid, to) not in SPLITS)):
                        to = cid        # quête de liaison dans un chapitre de mod : elle y reste, comme dans RVII
                    dest[(cid, q["id"])] = to
                    continue
                if ns in NEUTRAL and cid in kept:
                    dest[(cid, q["id"])] = cid
                    continue
                local = [d for d in yc.local_deps(q) if d in ids]
                if local:
                    if (cid, local[0]) in dest:
                        dest[(cid, q["id"])] = dest[(cid, local[0])]
                    else:
                        rest.append(q)
                    continue
                dest[(cid, q["id"])] = cid if cid in kept else DIVERS
            if len(rest) == len(pending):
                for q in rest:
                    dest[(cid, q["id"])] = cid if cid in kept else DIVERS
                break
            pending = rest
            if not pending:
                break
    return dest


DEP_LINE = re.compile(r"^    dependencies: (\[.*\])\s*$")
QUEST_REF = re.compile(r'quest: "([a-z0-9_]+):([a-z0-9_]+)"')


def run(src: Path, dry: bool) -> None:
    chapters = {}
    for f in sorted((src / "chapters").glob("*.yaml")):
        yc = qr.YChapter(f)
        chapters[yc.id] = yc
    dest = plan(chapters)
    # ids finaux (collision dans le chapitre cible : suffixe, l'id FTB reste celui de l'ancien chemin)
    new_ref: dict[tuple, tuple] = {}
    taken: dict[str, set] = defaultdict(set)
    for cid, yc in chapters.items():
        for q in yc.quests:
            if dest.get((cid, q["id"]), cid) == cid:
                taken[cid].add(q["id"])
    for cid, yc in chapters.items():
        for q in yc.quests:
            to = dest.get((cid, q["id"]), cid)
            if to == cid:
                new_ref[(cid, q["id"])] = (cid, q["id"])
                continue
            base = q["id"] if q["id"] not in taken[to] else f"{cid}_{q['id']}"
            nid, n = base, 2
            while nid in taken[to]:
                nid, n = f"{base}_{n}", n + 1
            taken[to].add(nid)
            new_ref[(cid, q["id"])] = (to, nid)

    def ref(cur_chapter: str, owner_old: str, dep: str) -> str:
        c, _, n = dep.rpartition(":")
        c = c or owner_old
        to, nid = new_ref.get((c, n), (c, n))
        return nid if to == cur_chapter else f"{to}:{nid}"

    out_blocks: dict[str, list] = defaultdict(list)
    moves = Counter()
    for cid, yc in chapters.items():
        for b in yc.blocks:
            q = b.q
            to, nid = new_ref[(cid, q["id"])]
            lines = []
            for ln in b.lines:
                m = DEP_LINE.match(ln)
                if m:
                    deps = [ref(to, cid, d) for d in q.get("dependencies", [])]
                    lines.append(f"    dependencies: {qr.y_val(deps)}")
                    continue
                ln = QUEST_REF.sub(lambda mm: 'quest: "%s:%s"' % new_ref.get((mm.group(1), mm.group(2)),
                                                                          (mm.group(1), mm.group(2))), ln)
                lines.append(ln)
            if to != cid:
                moves[(cid, to)] += 1
                lines = [ln for ln in lines if not re.match(r"^    (x|y|hidden_lines):", ln)]
                lines[0] = f"  - id: {nid}"
                lines.insert(1, f'    legacy: "{cid}:{q["id"]}"')
            out_blocks[to].append(lines)
    for (a, b), n in sorted(moves.items()):
        print(f"{a:22} -> {b:22} {n}")
    if dry:
        return
    groups_order = Counter()
    for cid, yc in chapters.items():
        groups_order[yc.group] = max(groups_order[yc.group], yc.order)
    written = set()
    for cid, blocks in out_blocks.items():
        if cid in chapters:
            yc = chapters[cid]
            header = list(yc.header)
            if cid in TITLES:
                header = [qr.y_text(*TITLES[cid]).join(("title: ", "")) if h.startswith("title:") else h for h in header]
            if cid in GUIDES:
                header = ["group: guides" if h.startswith("group:") else h for h in header]
            crlf = yc.crlf
        else:
            group, sub = NEW[cid]
            groups_order[group] += 1
            first = next((t.get("item") for bl in blocks for t in [] ), None)
            header = [f"id: {cid}", f"group: {group}", f"icon: {qr.y_val(icon_of(blocks))}",
                      f"order: {groups_order[group]}", f"title: {qr.y_text(*TITLES[cid])}",
                      f"subtitle: {qr.y_text(*sub)}", "quests:"]
            crlf = True
        (src / "chapters" / f"{cid}.yaml").write_bytes(qr.join_blocks(header, blocks, crlf))
        written.add(cid)
    for cid in chapters:
        if cid not in written:
            (src / "chapters" / f"{cid}.yaml").unlink()
            print(f"chapitre retiré : {cid}")
    for cid in GUIDES:
        if cid in chapters and cid not in out_blocks:
            pass


def icon_of(blocks: list) -> str:
    for bl in blocks:
        for ln in bl:
            m = re.search(r"item: ([a-z0-9_]+:[a-z0-9_/]+)", ln)
            if m:
                return m.group(1)
    return "minecraft:chest"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args(argv)
    sys.stdout.reconfigure(encoding="utf-8")
    run(args.src, args.dry_run)
    return 0


if __name__ == "__main__":
    sys.exit(main())
