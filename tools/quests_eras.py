#!/usr/bin/env python3
"""Contrôle d'ère : aucune quête ne demande un objet d'une ère plus haute que la sienne.

Ère d'un objet : celle du composant d'ère le plus haut exigé par sa recette (gscore:hull_plate = 0 ...
gscore:synthesis_core = 6). Les recettes sont lues dans les scripts KubeJS (pack/overrides/kubejs/server_scripts/
recipes) ; si un objet a plusieurs recettes, la moins exigeante compte (une recette libre suffit à l'obtenir).
La liste de progression_check.js (machine -> composants que TOUTES ses recettes exigent) prime toujours.

Ère d'une quête : celle de son chapitre pour les chapitres d'ère (naufrage ... synthese), sinon la plus haute
ère de ses dépendances (la plus basse si `dependency_requirement: one`). Les objets demandés par les tâches
`item` ne doivent pas dépasser cette ère. Correction habituelle : une dépendance vers la quête d'ère qui fait
fabriquer le composant (voir ERA_QUEST), ou déplacer la tâche dans une quête qui l'a déjà.

  python tools/quests_eras.py [--src quests-src]

Contrôles ajoutés par la revue R1 :
- `reward_problems` : une récompense (objet ou table de butin liée à la quête) ne saute pas d'ère, et une table
  `caisse_ereN` ne contient rien d'une ère plus haute que N ;
- `masked_problems` : aucune tâche, récompense, table ni icône ne désigne un objet masqué par AlmostUnified (lu dans
  `logs/almostunified/almostunified.log` d'un boot, option `--unified-log`) : cet objet n'est plus fabriqué ni visible.

Code de sortie 0 sans problème, 1 sinon. Lancé aussi par tools/test_quests.py.
"""
from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
SCRIPTS = ROOT / "pack" / "overrides" / "kubejs" / "server_scripts"

# Composant d'ère -> ère
COMPONENTS = {
    "hull_plate": 0, "atmospheric_mechanism": 1, "valve_circuit": 2, "pressure_cell": 2,
    "organic_circuit": 3, "ionic_processor": 4, "magnetic_coil": 4, "resonance_alloy": 4,
    "decoded_fragment": 5, "synthesis_core": 6,
}
# Chapitre d'ère -> ère (toutes ses quêtes sont de cette ère)
ERA_CHAPTERS = {
    "naufrage": 0, "oxygene": 0, "atmosphere": 1, "hydrosphere": 2, "biosphere": 3,
    "magnetosphere": 4, "eveil": 5, "synthese": 6,
}
# Quête d'ère qui fait fabriquer chaque composant : la dépendance à ajouter en cas de problème
ERA_QUEST = {
    "hull_plate": "naufrage:plaque", "atmospheric_mechanism": "atmosphere:mecanisme",
    "valve_circuit": "hydrosphere:circuit", "pressure_cell": "hydrosphere:cellule",
    "organic_circuit": "biosphere:circuit_org", "ionic_processor": "magnetosphere:processeur",
    "resonance_alloy": "magnetosphere:alliage", "magnetic_coil": "magnetosphere:bobine",
    "decoded_fragment": "eveil:decode", "synthesis_core": "synthese:synthese",
}

COMP_RE = re.compile(r"gscore:([a-z_]+)")
RESULT_RE = re.compile(r"""(?:result|output|id)['"]?\s*:\s*['"]([a-z0-9_]+:[a-z0-9_/]+)['"]""")
SHAPED_RE = re.compile(r"""event\.(?:shaped|shapeless)\(\s*(?:Item\.of\()?['"](?:\d+x\s+)?([a-z0-9_]+:[a-z0-9_/]+)['"]""")
MACHINE_RE = re.compile(r"\['([a-z0-9_:/]+)',\s*\[([^\]]*)\]")


def _comps(text: str) -> dict[str, int]:
    return {c: COMPONENTS[c] for c in COMP_RE.findall(text) if c in COMPONENTS}


def item_gates(scripts: Path = SCRIPTS) -> dict[str, dict[str, int]]:
    """Objet -> composants d'ère exigés (recette la moins exigeante, progression_check prioritaire)."""
    found: dict[str, list[dict[str, int]]] = {}
    for f in sorted((scripts / "recipes").rglob("*.js")):
        t = f.read_text(encoding="utf-8")
        for m in RESULT_RE.finditer(t):
            start = max(t.rfind("redo(", 0, m.start()), t.rfind("event.", 0, m.start()),
                        t.rfind("\n\n", 0, m.start()), 0)
            found.setdefault(m.group(1), []).append(_comps(t[start:m.end() + 250]))
        for m in SHAPED_RE.finditer(t):
            found.setdefault(m.group(1), []).append(_comps(t[m.start():m.start() + 500]))
    gates = {}
    for item, recipes in found.items():
        best = min(recipes, key=lambda c: max(c.values(), default=-1))
        if best:
            gates[item] = best
    # Table des machines clés : startup_scripts/machines_eres.js (ancienne place : checks/progression_check.js).
    for check in (scripts.parent / "startup_scripts" / "machines_eres.js", scripts / "checks" / "progression_check.js"):
        if check.exists():
            for m in MACHINE_RE.finditer(check.read_text(encoding="utf-8")):
                comps = _comps(m.group(2))
                if comps:
                    gates[m.group(1)] = comps
    return gates


def load_chapters(src: Path) -> dict[str, dict]:
    chapters = {}
    for f in sorted((src / "chapters").glob("*.yaml")):
        d = yaml.safe_load(f.read_text(encoding="utf-8"))
        chapters[d["id"]] = d
    return chapters


def quest_eras(chapters: dict[str, dict]) -> dict[str, int]:
    quests = {f"{c}:{q['id']}": (c, q) for c, d in chapters.items() for q in d.get("quests", [])}
    eras: dict[str, int] = {}

    def era(key: str, seen: tuple = ()) -> int:
        if key in eras:
            return eras[key]
        if key not in quests or key in seen:
            return 0
        c, q = quests[key]
        deps = [d if ":" in d else f"{c}:{d}" for d in q.get("dependencies", [])]
        values = [era(d, seen + (key,)) for d in deps]
        if not values:
            e = 0
        elif q.get("dependency_requirement") == "one":
            e = min(values)
        else:
            e = max(values)
        e = max(e, ERA_CHAPTERS.get(c, 0))
        eras[key] = e
        return e

    for key in quests:
        era(key)
    return eras


def problems(src: Path = ROOT / "quests-src", scripts: Path = SCRIPTS) -> list[str]:
    gates = item_gates(scripts)
    chapters = load_chapters(src)
    eras = quest_eras(chapters)
    out = []
    for c, d in chapters.items():
        for q in d.get("quests", []):
            key = f"{c}:{q['id']}"
            for t in q.get("tasks", []):
                item = t.get("item")
                if not isinstance(item, str) or item.startswith("#") or item not in gates:
                    continue
                comps = gates[item]
                top = max(comps, key=comps.get)
                if comps[top] > eras[key]:
                    out.append(f"{key} (ère {eras[key]}) demande {item}, ère {comps[top]} "
                               f"({', '.join(sorted(comps))}) : dépendre de {ERA_QUEST[top]}")
    return out


# --- Récompenses, tables de butin et objets masqués par l'unification (revue R1, P0-1 et P1-1) -------------------

TABLE_ERA_RE = re.compile(r"caisse_ere(\d+)$")
# [AutoHiding] Hiding 2/3 items for tag '#c:ingots/silver' -> [occultism:silver_ingot, ...]
HIDING_RE = re.compile(r"\[AutoHiding\] Hiding \d+/\d+ items for tag '#([^']+)' -> \[([^\]]*)\]")


def load_tables(src: Path) -> dict[str, list[dict]]:
    """Table de récompenses -> ses entrées (reward_tables/**/*.yaml et l'ancien reward_tables.yaml)."""
    files = [src / "reward_tables.yaml"] if (src / "reward_tables.yaml").is_file() else []
    if (src / "reward_tables").is_dir():
        files += sorted((src / "reward_tables").rglob("*.yaml"))
    tables: dict[str, list[dict]] = {}
    for f in files:
        for tid, t in (yaml.safe_load(f.read_text(encoding="utf-8")) or {}).items():
            tables[str(tid)] = [r for r in (t or {}).get("rewards", []) if isinstance(r, dict)]
    return tables


def _gated(item, gates: dict[str, dict[str, int]]):
    """(composant, ère) d'un objet verrouillé, ou None (objet libre, tag, valeur absente)."""
    if not isinstance(item, str) or item.startswith("#") or item not in gates:
        return None
    comps = gates[item]
    top = max(comps, key=comps.get)
    return top, comps[top]


def reward_problems(src: Path = ROOT / "quests-src", scripts: Path = SCRIPTS) -> list[str]:
    """Récompenses (objets et tables de butin) qui sautent une ère.

    1. une récompense `item`, ou un objet d'une table de butin liée à la quête, d'une ère plus haute que la quête ;
    2. une table `caisse_ereN` qui contient un objet d'une ère plus haute que N.
    """
    gates = item_gates(scripts)
    chapters = load_chapters(src)
    eras = quest_eras(chapters)
    tables = load_tables(src)
    out = []
    for c, d in chapters.items():
        for q in d.get("quests", []):
            key = f"{c}:{q['id']}"
            for r in q.get("rewards", []) or []:
                if not isinstance(r, dict):
                    continue
                if r.get("type") == "item":
                    g = _gated(r.get("item"), gates)
                    if g and g[1] > eras[key]:
                        out.append(f"{key} (ère {eras[key]}) donne {r['item']}, ère {g[1]} "
                                   f"({', '.join(sorted(gates[r['item']]))}) : récompense de l'ère de la quête, "
                                   f"ou dépendre de {ERA_QUEST[g[0]]}")
                elif r.get("type") == "loot":
                    for e in tables.get(str(r.get("reward_table")), []):
                        g = _gated(e.get("item"), gates)
                        if g and g[1] > eras[key]:
                            out.append(f"{key} (ère {eras[key]}) tire {e['item']} dans la table {r['reward_table']}, "
                                       f"ère {g[1]} : table de l'ère de la quête")
    for tid, entries in sorted(tables.items()):
        m = TABLE_ERA_RE.match(tid)
        if not m:
            continue
        for e in entries:
            g = _gated(e.get("item"), gates)
            if g and g[1] > int(m.group(1)):
                out.append(f"table {tid} (ère {m.group(1)}) contient {e['item']}, ère {g[1]}")
    return out


def hidden_items(log_text: str) -> dict[str, str]:
    """Objets masqués par AlmostUnified (journal `logs/almostunified/almostunified.log`) -> tag unifié."""
    hidden: dict[str, str] = {}
    for tag, items in HIDING_RE.findall(log_text):
        for item in (i.strip() for i in items.split(",")):
            if item:
                hidden.setdefault(item, tag)
    return hidden


def default_unified_log() -> Path:
    """Journal AlmostUnified du dernier boot (dossier de test de packtool : GS_RUN ou run_dir de local.toml)."""
    run = os.environ.get("GS_RUN")
    if not run:
        local = ROOT / "local.toml"
        if local.is_file():
            import tomllib
            run = tomllib.loads(local.read_text(encoding="utf-8")).get("run_dir")
    return Path(run or ROOT / "run") / "server" / "logs" / "almostunified" / "almostunified.log"


def masked_problems(hidden: dict[str, str], src: Path = ROOT / "quests-src") -> list[str]:
    """Objets masqués par l'unification dans les tâches, récompenses, tables de butin et icônes.

    Un tel objet n'apparaît plus dans JEI et aucune recette ne le produit (la sortie est remplacée par l'objet
    préféré) : la tâche ne se coche jamais. Correction : l'objet préféré (voir la tâche de tag correspondante)
    ou un tag (`#c:ingots/silver`).
    """
    chapters = load_chapters(src)
    tables = load_tables(src)
    out = []

    def check(where: str, what: str, item) -> None:
        if isinstance(item, str) and item in hidden:
            out.append(f"{where} {what} {item}, masqué par l'unification (#{hidden[item]}) : objet préféré ou tag")

    for tid, entries in sorted(tables.items()):
        for e in entries:
            check(f"table {tid}", "contient", e.get("item"))
    for c, d in chapters.items():
        check(f"chapitre {c}", "a pour icône", d.get("icon"))
        for q in d.get("quests", []):
            key = f"{c}:{q['id']}"
            check(key, "a pour icône", q.get("icon"))
            for t in q.get("tasks", []) or []:
                if isinstance(t, dict) and t.get("type") == "item":
                    check(key, "demande", t.get("item"))
            for r in q.get("rewards", []) or []:
                if isinstance(r, dict) and r.get("type") == "item":
                    check(key, "donne", r.get("item"))
    return out


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--src", default=str(ROOT / "quests-src"))
    ap.add_argument("--unified-log", help="journal AlmostUnified d'un boot (défaut : celui du dossier de test de packtool)")
    args = ap.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")
    src = Path(args.src)
    found = problems(src)
    for line in found:
        print("ERE", line)
    rewards = reward_problems(src)
    for line in rewards:
        print("RECOMPENSE", line)
    log = Path(args.unified_log) if args.unified_log else default_unified_log()
    masked = []
    if log.is_file():
        masked = masked_problems(hidden_items(log.read_text(encoding="utf-8", errors="replace")), src)
        for line in masked:
            print("MASQUE", line)
    else:
        print(f"objets masqués par l'unification : contrôle ignoré (journal absent : {log})")
    print(f"{len(item_gates())} objets à composant d'ère, {len(found)} problème(s) de tâche, "
          f"{len(rewards)} de récompense, {len(masked)} d'objet masqué")
    return 1 if found or rewards or masked else 0


if __name__ == "__main__":
    sys.exit(main())
