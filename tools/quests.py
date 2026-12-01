#!/usr/bin/env python3
"""Quest book generator for Galactic Science : Genese.

Turns readable YAML (quests-src/) into a FTB Quests 1.21.1 quest book (SNBT),
with texts stored in lang/en_us.snbt and lang/fr_fr.snbt.

Commands:
  build   validate, then clear and rewrite pack/overrides/config/ftbquests/quests
  check   validate only, write nothing
  stats   print chapter, quest, task and reward counts

Only external dependency: PyYAML. Format documented in docs/outils/quetes.md.
"""
from __future__ import annotations

import argparse
import hashlib
import re
import shutil
import sys
from collections import Counter
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SRC = ROOT / "quests-src"
DEFAULT_OUT = ROOT / "pack" / "overrides" / "config" / "ftbquests" / "quests"

LANGS = {"en": "en_us", "fr": "fr_fr"}
BOOK_FILE_ID = "0000000000000001"  # FTB id of the book title (file.<id>.title)
DASHES = (chr(0x2014), chr(0x2013))  # em and en dash are forbidden in texts

SLUG_RE = re.compile(r"^[a-z0-9_]+$")
RES_RE = re.compile(r"^#?[a-z0-9_.-]+:[a-z0-9_./-]+$")


# --------------------------------------------------------------------------
# SNBT writer
# --------------------------------------------------------------------------

class L(int):
    """SNBT long (suffix L)."""


class D(float):
    """SNBT double (suffix d)."""


class F(float):
    """SNBT float (suffix f)."""


class Inline(dict):
    """Compound printed on one line: { count: 1, id: "x" }."""


class IntArray(list):
    """SNBT int array: [I; ...]."""


_BARE_KEY = re.compile(r"^[A-Za-z0-9_.+-]+$")


def _quote(s: str) -> str:
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'


def _key(k: str) -> str:
    return k if _BARE_KEY.match(k) else _quote(k)


def _num(v: float) -> str:
    r = repr(float(v))
    return r if ("." in r or "e" in r or "n" in r) else r + ".0"


def snbt(v, ind: int = 0) -> str:
    """Format a value like FTB does: tabs, sorted keys, single-item lists hugged."""
    tabs = "\t" * ind
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, L):
        return f"{int(v)}L"
    if isinstance(v, D):
        return _num(v) + "d"
    if isinstance(v, F):
        return _num(v) + "f"
    if isinstance(v, int):
        return str(v)
    if isinstance(v, float):
        return _num(v) + "d"
    if isinstance(v, str):
        return _quote(v)
    if isinstance(v, Inline):
        if not v:
            return "{ }"
        return "{ " + ", ".join(f"{_key(k)}: {snbt(v[k])}" for k in sorted(v)) + " }"
    if isinstance(v, dict):
        if not v:
            return "{ }"
        inner = "\n".join(f"{tabs}\t{_key(k)}: {snbt(v[k], ind + 1)}" for k in sorted(v))
        return "{\n" + inner + "\n" + tabs + "}"
    if isinstance(v, IntArray):
        inner = "\n".join(f"{tabs}\t{int(x)}" for x in v)
        return "[I;\n" + inner + "\n" + tabs + "]"
    if isinstance(v, (list, tuple)):
        if not v:
            return "[ ]"
        if len(v) == 1:
            return "[" + snbt(v[0], ind) + "]"
        inner = "\n".join(f"{tabs}\t{snbt(x, ind + 1)}" for x in v)
        return "[\n" + inner + "\n" + tabs + "]"
    raise TypeError(f"cannot write {type(v).__name__} as SNBT")


# --------------------------------------------------------------------------
# Stable ids
# --------------------------------------------------------------------------

def stable_id(path: str) -> int:
    """63-bit positive id derived from a readable path (sha1, first 8 bytes)."""
    n = int.from_bytes(hashlib.sha1(path.encode("utf-8")).digest()[:8], "big") & 0x7FFFFFFFFFFFFFFF
    return n or 1


def hex_id(n: int) -> str:
    return f"{n:016X}"


# --------------------------------------------------------------------------
# Specs: allowed fields per task / reward type
# --------------------------------------------------------------------------

TASK_COMMON = {"type", "title", "icon", "optional"}
REWARD_COMMON = {"type", "title", "icon", "auto", "team_reward", "exclude_from_claim_all"}
AUTO_VALUES = {"enabled", "disabled", "invisible", "no_toast"}

# type -> (required fields, optional fields)
TASK_SPECS = {
    "item": ({"item"}, {"count", "components", "nbt", "consume"}),
    "checkmark": (set(), set()),
    "advancement": ({"advancement"}, {"criterion"}),
    "kill": ({"entity"}, {"count"}),
    "dimension": ({"dimension"}, set()),
    "structure": ({"structure"}, set()),
    "biome": ({"biome"}, set()),
    "observation": ({"to_observe"}, {"observation_type", "observe_type", "timer"}),
    "stat": ({"stat", "value"}, set()),
    "fluid": ({"fluid"}, {"amount"}),
    "forge_energy": ({"value"}, {"max_input"}),
    "location": ({"dimension", "position"}, {"size", "ignore_dimension"}),
    "stage": ({"stage"}, {"team"}),
    "custom": (set(), {"max_progress", "check_timer"}),
}

REWARD_SPECS = {
    "item": ({"item"}, {"count", "components", "nbt", "random_bonus"}),
    "xp": ({"amount"}, set()),
    "xp_levels": ({"amount"}, set()),
    "command": ({"command"}, {"player_command", "elevate_perms", "silent"}),
    "loot": ({"reward_table"}, set()),
    "choice": ({"reward_table"}, set()),
    "random": ({"reward_table"}, set()),
    "stage": ({"stage"}, set()),
    "advancement": ({"advancement"}, {"criterion"}),
    "custom": (set(), {"tags"}),
}

QUEST_KEYS = {
    "id", "title", "subtitle", "description", "icon", "x", "y", "shape", "size",
    "dependencies", "dependency_requirement", "optional", "hide_until_deps_visible",
    "repeatable", "tasks", "rewards",
}
CHAPTER_KEYS = {"id", "group", "icon", "title", "subtitle", "order", "quests"}
BOOK_KEYS = {"title", "icon", "groups", "settings"}
GROUP_KEYS = {"id", "title"}
TABLE_KEYS = {"title", "icon", "loot_size", "rewards"}
TABLE_REWARD_KEYS = {"item", "count", "components", "nbt", "weight"}


class Errors:
    def __init__(self) -> None:
        self.items: list[str] = []

    def add(self, where: str, msg: str) -> None:
        self.items.append(f"{where}: {msg}")

    def __bool__(self) -> bool:
        return bool(self.items)


# --------------------------------------------------------------------------
# Loading and validation
# --------------------------------------------------------------------------

def _read_yaml(path: Path, errs: Errors):
    try:
        with open(path, encoding="utf-8") as f:
            data = yaml.safe_load(f)
    except yaml.YAMLError as e:
        errs.add(path.name, f"invalid YAML: {e}")
        return None
    except OSError as e:
        errs.add(str(path), f"cannot read: {e}")
        return None
    if not isinstance(data, dict):
        errs.add(path.name, "the file must contain a mapping at top level")
        return None
    return data


def _unknown(where: str, d: dict, allowed: set, errs: Errors) -> None:
    for k in d:
        if k not in allowed:
            errs.add(where, f"unknown field '{k}'")


def _text(where: str, v, field: str, errs: Errors, required: bool, lines: bool = False):
    """Validate a {fr, en} text. Returns {lang: str|list[str]} or None."""
    if v is None:
        if required:
            errs.add(where, f"missing text '{field}' (fr and en)")
        return None
    if not isinstance(v, dict):
        errs.add(where, f"'{field}' must be a mapping with fr and en")
        return None
    out = {}
    for lang in LANGS:
        t = v.get(lang)
        if t is None or t == "" or t == []:
            errs.add(where, f"missing text '{field}' in language '{lang}'")
            continue
        if lines:
            items = [t] if isinstance(t, str) else t
            if not isinstance(items, list) or not all(isinstance(x, str) for x in items):
                errs.add(where, f"'{field}.{lang}' must be a string or a list of strings")
                continue
            txt = [x.rstrip("\n") for x in items]
            if any(d in x for x in txt for d in DASHES):
                errs.add(where, f"'{field}.{lang}' contains an em or en dash (forbidden)")
            out[lang] = txt
        else:
            if not isinstance(t, str):
                errs.add(where, f"'{field}.{lang}' must be a string")
                continue
            t = t.strip()
            if "\n" in t:
                errs.add(where, f"'{field}.{lang}' must be on one line")
                continue
            if any(d in t for d in DASHES):
                errs.add(where, f"'{field}.{lang}' contains an em or en dash (forbidden)")
            out[lang] = t
    extra = set(v) - set(LANGS)
    if extra:
        errs.add(where, f"'{field}' has unknown languages {sorted(extra)}")
    return out if len(out) == len(LANGS) else None


def _res(where: str, value, field: str, errs: Errors) -> bool:
    if not isinstance(value, str) or not RES_RE.match(value):
        errs.add(where, f"'{field}' must be a resource id like namespace:path (got {value!r})")
        return False
    return True


def _pos_int(where: str, value, field: str, errs: Errors) -> bool:
    if isinstance(value, bool) or not isinstance(value, int) or value < 1:
        errs.add(where, f"'{field}' must be an integer >= 1 (got {value!r})")
        return False
    return True


def _icon(where: str, v, errs: Errors) -> None:
    if v is None:
        return
    if isinstance(v, str):
        _res(where, v, "icon", errs)
    elif isinstance(v, dict) and "id" in v:
        _unknown(where, v, {"id", "components", "nbt"}, errs)
        _res(where, v["id"], "icon.id", errs)
    else:
        errs.add(where, "'icon' must be an item id or a mapping with 'id'")


def _components(where: str, spec: dict, errs: Errors):
    if "components" in spec and "nbt" in spec:
        errs.add(where, "use either 'components' or 'nbt', not both")
    c = spec.get("components", spec.get("nbt"))
    if c is not None and not isinstance(c, dict):
        errs.add(where, "'components'/'nbt' must be a mapping")
        return None
    return c


class Book:
    """Validated source data."""

    def __init__(self) -> None:
        self.title: dict = {}
        self.icon: str = "minecraft:book"
        self.settings: dict = {}
        self.groups: list[dict] = []     # {id, title}
        self.chapters: list[dict] = []   # validated chapter dicts
        self.tables: dict[str, dict] = {}


def load(src: Path) -> tuple[Book | None, Errors]:
    errs = Errors()
    book = Book()
    bpath = src / "book.yaml"
    if not bpath.is_file():
        errs.add(str(bpath), "file not found")
        return None, errs
    bdata = _read_yaml(bpath, errs)
    if bdata is None:
        return None, errs
    w = "book.yaml"
    _unknown(w, bdata, BOOK_KEYS, errs)
    book.title = _text(w, bdata.get("title"), "title", errs, True) or {}
    if bdata.get("icon") is not None and _res(w, bdata["icon"], "icon", errs):
        book.icon = bdata["icon"]
    if isinstance(bdata.get("settings"), dict):
        book.settings = bdata["settings"]
    groups = bdata.get("groups")
    if not isinstance(groups, list) or not groups:
        errs.add(w, "'groups' must be a non-empty list")
        groups = []
    seen = set()
    for g in groups:
        if not isinstance(g, dict) or "id" not in g:
            errs.add(w, "each group needs an 'id'")
            continue
        _unknown(w, g, GROUP_KEYS, errs)
        gid = g["id"]
        if not isinstance(gid, str) or not SLUG_RE.match(gid):
            errs.add(w, f"invalid group id {gid!r} (use a-z 0-9 _)")
            continue
        if gid in seen:
            errs.add(w, f"duplicate group id '{gid}'")
            continue
        seen.add(gid)
        t = _text(f"{w} group '{gid}'", g.get("title"), "title", errs, True)
        book.groups.append({"id": gid, "title": t or {}})

    # reward tables
    tpath = src / "reward_tables.yaml"
    if tpath.is_file():
        tdata = _read_yaml(tpath, errs)
        for tid, t in (tdata or {}).items():
            _load_table("reward_tables.yaml", str(tid), t, book, errs)

    # chapters
    cdir = src / "chapters"
    files = sorted(cdir.glob("*.yaml")) if cdir.is_dir() else []
    chap_ids: dict[str, str] = {}
    for f in files:
        data = _read_yaml(f, errs)
        if data is None:
            continue
        ch = _load_chapter(f.name, data, book, chap_ids, errs)
        if ch:
            book.chapters.append(ch)
    _check_deps(book, errs)
    _check_id_collisions(book, errs)
    return book, errs


def _load_table(w: str, tid: str, t, book: Book, errs: Errors) -> None:
    where = f"{w} table '{tid}'"
    if not SLUG_RE.match(tid):
        errs.add(where, "invalid table id (use a-z 0-9 _)")
        return
    if not isinstance(t, dict):
        errs.add(where, "must be a mapping")
        return
    _unknown(where, t, TABLE_KEYS, errs)
    title = _text(where, t.get("title"), "title", errs, True)
    _icon(where, t.get("icon"), errs)
    loot_size = t.get("loot_size", 1)
    _pos_int(where, loot_size, "loot_size", errs)
    rewards = t.get("rewards")
    if not isinstance(rewards, list) or not rewards:
        errs.add(where, "'rewards' must be a non-empty list")
        rewards = []
    for i, r in enumerate(rewards):
        rw = f"{where} reward {i}"
        if not isinstance(r, dict):
            errs.add(rw, "must be a mapping")
            continue
        _unknown(rw, r, TABLE_REWARD_KEYS, errs)
        if "item" not in r:
            errs.add(rw, "missing required field 'item'")
        else:
            _res(rw, r["item"], "item", errs)
        _pos_int(rw, r.get("count", 1), "count", errs)
        wt = r.get("weight", 1)
        if isinstance(wt, bool) or not isinstance(wt, (int, float)) or wt <= 0:
            errs.add(rw, "'weight' must be a number > 0")
        _components(rw, r, errs)
    book.tables[tid] = {"id": tid, "title": title or {}, "icon": t.get("icon"),
                        "loot_size": loot_size, "rewards": rewards}


def _load_chapter(fname: str, data: dict, book: Book, chap_ids: dict, errs: Errors):
    w = fname
    _unknown(w, data, CHAPTER_KEYS, errs)
    cid = data.get("id")
    if not isinstance(cid, str) or not SLUG_RE.match(cid):
        errs.add(w, f"invalid or missing chapter id {cid!r} (use a-z 0-9 _)")
        return None
    if cid in chap_ids:
        errs.add(w, f"duplicate chapter id '{cid}' (also in {chap_ids[cid]})")
        return None
    chap_ids[cid] = fname
    if fname != f"{cid}.yaml":
        errs.add(w, f"file name must match the chapter id: expected {cid}.yaml")
    group = data.get("group")
    if group not in {g["id"] for g in book.groups}:
        errs.add(w, f"unknown or missing group {group!r}")
    title = _text(w, data.get("title"), "title", errs, True)
    subtitle = _text(w, data.get("subtitle"), "subtitle", errs, False, lines=True)
    _icon(w, data.get("icon"), errs)
    order = data.get("order", 0)
    if isinstance(order, bool) or not isinstance(order, int):
        errs.add(w, "'order' must be an integer")
        order = 0
    quests_in = data.get("quests")
    if not isinstance(quests_in, list) or not quests_in:
        errs.add(w, "'quests' must be a non-empty list")
        quests_in = []
    quests, seen = [], set()
    for q in quests_in:
        if not isinstance(q, dict):
            errs.add(w, "each quest must be a mapping")
            continue
        qid = q.get("id")
        if not isinstance(qid, str) or not SLUG_RE.match(qid):
            errs.add(w, f"invalid or missing quest id {qid!r} (use a-z 0-9 _)")
            continue
        if qid in seen:
            errs.add(f"{w} quest '{qid}'", "duplicate quest id in this chapter")
            continue
        seen.add(qid)
        quests.append(_load_quest(w, cid, q, errs))
    return {"id": cid, "group": group, "icon": data.get("icon") or book.icon,
            "title": title or {}, "subtitle": subtitle, "order": order,
            "file": fname, "quests": quests}


def _load_quest(fname: str, cid: str, q: dict, errs: Errors) -> dict:
    qid = q["id"]
    w = f"{fname} quest '{qid}'"
    _unknown(w, q, QUEST_KEYS, errs)
    title = _text(w, q.get("title"), "title", errs, True)
    subtitle = _text(w, q.get("subtitle"), "subtitle", errs, False)
    desc = _text(w, q.get("description"), "description", errs, False, lines=True)
    _icon(w, q.get("icon"), errs)
    for k in ("x", "y"):
        v = q.get(k)
        if v is not None and (isinstance(v, bool) or not isinstance(v, (int, float))):
            errs.add(w, f"'{k}' must be a number")
    if (q.get("x") is None) != (q.get("y") is None):
        errs.add(w, "give both 'x' and 'y', or neither (automatic layout)")
    req = q.get("dependency_requirement", "all")
    if req not in ("all", "one"):
        errs.add(w, f"'dependency_requirement' must be 'all' or 'one' (got {req!r})")
    deps = q.get("dependencies", [])
    if isinstance(deps, str):
        deps = [deps]
    if not isinstance(deps, list) or not all(isinstance(d, str) for d in deps):
        errs.add(w, "'dependencies' must be a list of ids")
        deps = []
    for k in ("optional", "hide_until_deps_visible", "repeatable"):
        if k in q and not isinstance(q[k], bool):
            errs.add(w, f"'{k}' must be true or false")
    if "size" in q and (isinstance(q["size"], bool) or not isinstance(q["size"], (int, float)) or q["size"] <= 0):
        errs.add(w, "'size' must be a number > 0")
    tasks = q.get("tasks")
    if not isinstance(tasks, list) or not tasks:
        errs.add(w, "'tasks' must be a non-empty list")
        tasks = []
    rewards = q.get("rewards", [])
    if not isinstance(rewards, list):
        errs.add(w, "'rewards' must be a list")
        rewards = []
    for i, t in enumerate(tasks):
        _check_entry(f"{w} task {i}", t, TASK_SPECS, TASK_COMMON, "task", errs)
    for i, r in enumerate(rewards):
        _check_entry(f"{w} reward {i}", r, REWARD_SPECS, REWARD_COMMON, "reward", errs)
    return {"id": qid, "chapter": cid, "file": fname, "raw": q, "title": title or {},
            "subtitle": subtitle, "desc": desc, "deps": deps, "tasks": tasks, "rewards": rewards}


def _check_entry(w: str, e, specs: dict, common: set, kind: str, errs: Errors) -> None:
    if not isinstance(e, dict):
        errs.add(w, f"a {kind} must be a mapping")
        return
    typ = e.get("type")
    if typ not in specs:
        errs.add(w, f"unknown {kind} type {typ!r} (known: {', '.join(sorted(specs))})")
        return
    req, opt = specs[typ]
    _unknown(w, e, common | req | opt, errs)
    for f in sorted(req):
        if f not in e:
            errs.add(w, f"{kind} '{typ}': missing required field '{f}'")
    _text(w, e.get("title"), "title", errs, False)
    _icon(w, e.get("icon"), errs)
    if "auto" in e and e["auto"] not in AUTO_VALUES:
        errs.add(w, f"'auto' must be one of {sorted(AUTO_VALUES)}")
    for f in ("item", "advancement", "entity", "dimension", "structure", "biome", "fluid"):
        if f in e and f in req | opt:
            _res(w, e[f], f, errs)
    if "to_observe" in e:
        _res(w, e["to_observe"], "to_observe", errs)
    if "stat" in e:
        _res(w, e["stat"], "stat", errs)
    for f in ("count", "amount", "value", "max_input", "max_progress"):
        if f in e and f in req | opt:
            _pos_int(w, e[f], f, errs)
    if "components" in e or "nbt" in e:
        _components(w, e, errs)
    if typ == "location":
        for f in ("position", "size"):
            v = e.get(f)
            if v is not None and not (isinstance(v, list) and len(v) == 3
                                      and all(isinstance(n, int) and not isinstance(n, bool) for n in v)):
                errs.add(w, f"'{f}' must be a list of 3 integers")
    if typ in ("loot", "choice", "random") and "reward_table" in e and not isinstance(e["reward_table"], str):
        errs.add(w, "'reward_table' must be a table id")


def _resolve_dep(book_chapters: dict, cid: str, dep: str):
    """Return (chapter_id, quest_id) or None."""
    if ":" in dep:
        c, _, qn = dep.partition(":")
    else:
        c, qn = cid, dep
    ch = book_chapters.get(c)
    if ch and any(q["id"] == qn for q in ch["quests"]):
        return c, qn
    return None


def _check_deps(book: Book, errs: Errors) -> None:
    by_id = {c["id"]: c for c in book.chapters}
    graph: dict[tuple, list] = {}
    for c in book.chapters:
        for q in c["quests"]:
            w = f"{q['file']} quest '{q['id']}'"
            edges = []
            for d in q["deps"]:
                r = _resolve_dep(by_id, c["id"], d)
                if r is None:
                    errs.add(w, f"unknown dependency '{d}'")
                elif r == (c["id"], q["id"]):
                    errs.add(w, "a quest cannot depend on itself")
                else:
                    edges.append(r)
            q["dep_keys"] = edges
            graph[(c["id"], q["id"])] = edges
            for r in q["rewards"]:
                if isinstance(r, dict) and r.get("type") in ("loot", "choice", "random"):
                    if r.get("reward_table") not in book.tables:
                        errs.add(w, f"unknown reward_table '{r.get('reward_table')}'")
    # cycle detection (iterative DFS)
    state: dict[tuple, int] = {}
    for start in graph:
        if state.get(start):
            continue
        stack = [(start, iter(graph[start]))]
        path = [start]
        state[start] = 1
        while stack:
            node, it = stack[-1]
            nxt = next(it, None)
            if nxt is None:
                state[node] = 2
                stack.pop()
                path.pop()
                continue
            if nxt not in graph:
                continue
            if state.get(nxt) == 1:
                cyc = path[path.index(nxt):] + [nxt]
                errs.add("dependencies", "cycle: " + " -> ".join(f"{a}:{b}" for a, b in cyc))
                return
            if not state.get(nxt):
                state[nxt] = 1
                path.append(nxt)
                stack.append((nxt, iter(graph[nxt])))


# --------------------------------------------------------------------------
# Id assignment
# --------------------------------------------------------------------------

def assign_ids(book: Book) -> dict[str, str]:
    """Map every id path to its hex id. Raises nothing; collisions go to errors."""
    paths: dict[str, str] = {}
    for g in book.groups:
        paths[f"@group:{g['id']}"] = ""
    for c in book.chapters:
        paths[f"@chapter:{c['id']}"] = ""
        for q in c["quests"]:
            base = f"{c['id']}:{q['id']}"
            paths[base] = ""
            for i in range(len(q["tasks"])):
                paths[f"{base}:task:{i}"] = ""
            for i in range(len(q["rewards"])):
                paths[f"{base}:reward:{i}"] = ""
    for tid, t in book.tables.items():
        paths[f"@table:{tid}"] = ""
        for i in range(len(t["rewards"])):
            paths[f"@table:{tid}:reward:{i}"] = ""
    return {p: hex_id(stable_id(p)) for p in paths}


def _check_id_collisions(book: Book, errs: Errors) -> None:
    ids = assign_ids(book)
    seen: dict[str, str] = {}
    for path, hid in ids.items():
        if hid in seen:
            errs.add("ids", f"id collision {hid} between '{seen[hid]}' and '{path}'; rename one of them")
        seen[hid] = path


# --------------------------------------------------------------------------
# Generation
# --------------------------------------------------------------------------

DEFAULT_SETTINGS = {
    "default_autoclaim_rewards": "disabled",
    "default_consume_items": False,
    "default_quest_disable_jei": False,
    "default_quest_shape": "circle",
    "default_reward_team": False,
    "detection_delay": 10,
    "disable_gui": False,
    "drop_book_on_death": False,
    "drop_loot_crates": False,
    "emergency_items_cooldown": 300,
    "fallback_locale": "",
    "grid_scale": D(0.5),
    "hide_excluded_quests": False,
    "lock_message": "",
    "loot_crate_no_drop": {"boss": 0, "monster": 0, "passive": 0},
    "pause_game": False,
    "presets": {
        "goal": {"shape": "hexagon", "size": D(2.0)},
        "info": {"shape": "gear", "size": D(1.0)},
        "normal": {"shape": "square", "size": D(1.0)},
    },
    "progression_mode": "flexible",
    "show_lock_icons": True,
    "verify_on_load": False,
    "version": 13,
}


def _snap(v: float) -> float:
    return round(v * 2) / 2


def _item_stack(item: str, count: int = 1, comps: dict | None = None):
    # "#namespace:path" asks for any item of a tag, through an FTB Filter System smart filter.
    if item.startswith("#"):
        tag = item[1:]
        return {"id": "ftbfiltersystem:smart_filter", "count": count,
                "components": {"ftbfiltersystem:filter": f"item_tag({tag})"}}
    if comps:
        return {"id": item, "count": count, "components": _conv(comps)}
    return Inline({"id": item, "count": count})


def _conv(v):
    """Convert plain YAML values to writer values (floats become doubles)."""
    if isinstance(v, dict):
        return {str(k): _conv(x) for k, x in v.items()}
    if isinstance(v, list):
        return [_conv(x) for x in v]
    if isinstance(v, float):
        return D(v)
    return v


def _icon_value(icon):
    if isinstance(icon, str):
        return {"id": icon}
    out = {"id": icon["id"]}
    c = icon.get("components", icon.get("nbt"))
    if c:
        out["components"] = _conv(c)
    return out


def build_task(spec: dict, hid: str) -> dict:
    t = spec["type"]
    out: dict = {"id": hid}
    comps = spec.get("components", spec.get("nbt"))
    if t == "item":
        out["type"] = "item"
        out["item"] = _item_stack(spec["item"], 1, comps)
        if spec.get("count", 1) != 1:
            out["count"] = L(spec["count"])
        if spec.get("consume"):
            out["consume_items"] = True
    elif t == "checkmark":
        out["type"] = "checkmark"
    elif t == "advancement":
        out.update(type="advancement", advancement=spec["advancement"], criterion=spec.get("criterion", ""))
    elif t == "kill":
        out.update(type="kill", entity=spec["entity"], value=L(spec.get("count", 1)))
    elif t == "dimension":
        out.update(type="dimension", dimension=spec["dimension"])
    elif t == "structure":
        out.update(type="structure", structure=spec["structure"])
    elif t == "biome":
        out.update(type="biome", biome=spec["biome"])
    elif t == "observation":
        out.update(type="observation", to_observe=spec["to_observe"],
                   observation_type=spec.get("observation_type", "block"),
                   observe_type=spec.get("observe_type", 0), timer=L(spec.get("timer", 0)))
    elif t == "stat":
        out.update(type="stat", stat=spec["stat"], value=spec["value"])
    elif t == "fluid":
        out.update(type="fluid", fluid={"id": spec["fluid"], "amount": spec.get("amount", 1000)})
    elif t == "forge_energy":
        out.update(type="forge_energy", value=L(spec["value"]))
        if "max_input" in spec:
            out["max_input"] = L(spec["max_input"])
    elif t == "location":
        out.update(type="location", dimension=spec["dimension"],
                   position=IntArray(spec["position"]), size=IntArray(spec.get("size", [1, 1, 1])),
                   ignore_dimension=bool(spec.get("ignore_dimension", False)))
    elif t == "stage":
        out.update(type="gamestage", stage=spec["stage"])
        if "team" in spec:
            out["team_stage"] = bool(spec["team"])
    elif t == "custom":
        out["type"] = "custom"
        if "max_progress" in spec:
            out["max_progress"] = L(spec["max_progress"])
        if "check_timer" in spec:
            out["check_timer"] = L(spec["check_timer"])
    if spec.get("icon"):
        out["icon"] = _icon_value(spec["icon"])
    if spec.get("optional"):
        out["optional_task"] = True
    return out


def build_reward(spec: dict, hid: str, table_ids: dict[str, str]) -> dict:
    t = spec["type"]
    out: dict = {"id": hid}
    comps = spec.get("components", spec.get("nbt"))
    if t == "item":
        out["type"] = "item"
        out["item"] = _item_stack(spec["item"], 1, comps)
        if spec.get("count", 1) != 1:
            out["count"] = spec["count"]
        if "random_bonus" in spec:
            out["random_bonus"] = spec["random_bonus"]
    elif t == "xp":
        out.update(type="xp", xp=spec["amount"])
    elif t == "xp_levels":
        out.update(type="xp_levels", xp_levels=spec["amount"])
    elif t == "command":
        out.update(type="command", command=spec["command"])
        if spec.get("elevate_perms"):
            out["permission_level"] = 4
        if spec.get("silent"):
            out["silent"] = True
        if spec.get("player_command"):
            out["player_command"] = True
    elif t in ("loot", "choice", "random"):
        out.update(type=t, table_id=L(int(table_ids[spec["reward_table"]], 16)))
    elif t == "stage":
        out.update(type="gamestage", stage=spec["stage"])
    elif t == "advancement":
        out.update(type="advancement", advancement=spec["advancement"], criterion=spec.get("criterion", ""))
    elif t == "custom":
        out["type"] = "custom"
        if spec.get("tags"):
            out["tags"] = list(spec["tags"])
    if spec.get("icon"):
        out["icon"] = _icon_value(spec["icon"])
    if "auto" in spec:
        out["auto"] = spec["auto"]
    if "team_reward" in spec:
        out["team_reward"] = bool(spec["team_reward"])
    if spec.get("exclude_from_claim_all"):
        out["exclude_from_claim_all"] = True
    return out


def auto_layout(chapter: dict) -> dict[str, tuple[float, float]]:
    """Layered placement: x = dependency depth, y = rows centred per layer."""
    quests = chapter["quests"]
    local = {q["id"]: [d[1] for d in q["dep_keys"] if d[0] == chapter["id"]] for q in quests}
    depth: dict[str, int] = {}

    def get(qid: str) -> int:
        if qid not in depth:
            depth[qid] = 0  # guards recursion; cycles are rejected before
            depth[qid] = 1 + max((get(d) for d in local[qid]), default=-1)
        return depth[qid]

    layers: dict[int, list[str]] = {}
    for q in quests:
        layers.setdefault(get(q["id"]), []).append(q["id"])
    pos = {}
    for d, ids in layers.items():
        for i, qid in enumerate(ids):
            pos[qid] = (_snap(d * 2.0), _snap((i - (len(ids) - 1) / 2) * 1.5))
    return pos


def generate(book: Book) -> dict[str, str]:
    """Build all output files as {relative path: text}."""
    ids = assign_ids(book)
    table_ids = {tid: ids[f"@table:{tid}"] for tid in book.tables}
    chap_by_id = {c["id"]: c for c in book.chapters}
    lang: dict[str, dict] = {code: {} for code in LANGS}

    def put(key: str, text: dict | None) -> None:
        if text:
            for code in LANGS:
                lang[code][key] = text[code]

    put(f"file.{BOOK_FILE_ID}.title", book.title)
    group_order = {g["id"]: i for i, g in enumerate(book.groups)}
    for g in book.groups:
        put(f"chapter_group.{ids['@group:' + g['id']]}.title", g["title"])

    files: dict[str, str] = {}
    settings = dict(DEFAULT_SETTINGS)
    settings["icon"] = {"id": book.icon}
    settings.update({k: _conv(v) for k, v in book.settings.items()})
    files["data.snbt"] = snbt(settings) + "\n"
    files["chapter_groups.snbt"] = snbt(
        {"chapter_groups": [Inline({"id": ids["@group:" + g["id"]]}) for g in book.groups]}) + "\n"

    ordered = sorted(book.chapters, key=lambda c: (group_order.get(c["group"], 0), c["order"], c["id"]))
    per_group: Counter = Counter()
    for ch in ordered:
        cid = ids[f"@chapter:{ch['id']}"]
        put(f"chapter.{cid}.title", ch["title"])
        put(f"chapter.{cid}.chapter_subtitle", ch["subtitle"])
        layout = auto_layout(ch)
        quests_out = []
        for q in ch["quests"]:
            base = f"{ch['id']}:{q['id']}"
            qid = ids[base]
            raw = q["raw"]
            put(f"quest.{qid}.title", q["title"])
            put(f"quest.{qid}.quest_subtitle", q["subtitle"])
            put(f"quest.{qid}.quest_desc", q["desc"])
            tasks = []
            for i, t in enumerate(q["tasks"]):
                tid = ids[f"{base}:task:{i}"]
                put(f"task.{tid}.title", _loc(t.get("title")))
                tasks.append(build_task(t, tid))
            rewards = []
            for i, r in enumerate(q["rewards"]):
                rid = ids[f"{base}:reward:{i}"]
                put(f"reward.{rid}.title", _loc(r.get("title")))
                rewards.append(build_reward(r, rid, table_ids))
            if raw.get("x") is not None:
                x, y = float(raw["x"]), float(raw["y"])
            else:
                x, y = layout[q["id"]]
            qo: dict = {"id": qid, "tasks": tasks, "x": D(x), "y": D(y)}
            if rewards:
                qo["rewards"] = rewards
            if raw.get("icon"):
                qo["icon"] = _icon_value(raw["icon"])
            if raw.get("shape"):
                qo["shape"] = raw["shape"]
            if raw.get("size"):
                qo["size"] = D(raw["size"])
            if q["dep_keys"]:
                qo["dependencies"] = [ids[f"{c}:{n}"] for c, n in q["dep_keys"]]
            if raw.get("dependency_requirement") == "one":
                qo["dependency_requirement"] = "one_completed"
            if raw.get("optional"):
                qo["optional"] = True
            if raw.get("hide_until_deps_visible"):
                qo["hide_until_deps_visible"] = True
            if raw.get("repeatable"):
                qo["can_repeat"] = True
            quests_out.append(qo)
        chapter_out = {
            "default_hide_dependency_lines": False,
            "default_min_width": 250,
            "default_quest_shape": "",
            "filename": ch["id"],
            "group": ids[f"@group:{ch['group']}"],
            "icon": _icon_value(ch["icon"]),
            "id": cid,
            "images": [],
            "order_index": per_group[ch["group"]],
            "quest_links": [],
            "quests": quests_out,
        }
        per_group[ch["group"]] += 1
        files[f"chapters/{ch['id']}.snbt"] = snbt(chapter_out) + "\n"

    for n, (tid, t) in enumerate(sorted(book.tables.items())):
        hid = table_ids[tid]
        put(f"reward_table.{hid}.title", t["title"])
        rewards = []
        for i, r in enumerate(t["rewards"]):
            ro: dict = {"id": ids[f"@table:{tid}:reward:{i}"],
                        "item": _item_stack(r["item"], 1, r.get("components", r.get("nbt"))),
                        "weight": F(r.get("weight", 1))}
            if r.get("count", 1) != 1:
                ro["count"] = r["count"]
            rewards.append(ro)
        tobj: dict = {"id": hid, "loot_size": t["loot_size"], "order_index": n, "rewards": rewards}
        if t["icon"]:
            tobj["icon"] = _icon_value(t["icon"])
        files[f"reward_tables/{hid}.snbt"] = snbt(tobj) + "\n"

    for code, name in LANGS.items():
        files[f"lang/{name}.snbt"] = snbt(lang[code]) + "\n"
    return files


def _loc(v):
    return v if isinstance(v, dict) and all(k in v for k in LANGS) else None


def write_output(files: dict[str, str], out: Path) -> None:
    """Clear the output directory then write all files (LF line endings)."""
    if out.exists():
        shutil.rmtree(out)
    for rel, text in files.items():
        p = out / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            f.write(text)


def stats(book: Book) -> dict:
    tasks: Counter = Counter()
    rewards: Counter = Counter()
    n_quests = 0
    for c in book.chapters:
        for q in c["quests"]:
            n_quests += 1
            tasks.update(t["type"] for t in q["tasks"] if isinstance(t, dict))
            rewards.update(r["type"] for r in q["rewards"] if isinstance(r, dict))
    return {"chapters": len(book.chapters), "quests": n_quests, "tasks": tasks,
            "rewards": rewards, "reward_tables": len(book.tables)}


# --------------------------------------------------------------------------
# CLI
# --------------------------------------------------------------------------

def _load_or_fail(src: Path) -> Book:
    book, errs = load(src)
    if errs or book is None:
        print(f"{len(errs.items)} error(s):", file=sys.stderr)
        for e in errs.items:
            print(f"  - {e}", file=sys.stderr)
        sys.exit(1)
    return book


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("command", choices=["build", "check", "stats"])
    ap.add_argument("--src", type=Path, default=DEFAULT_SRC, help="source directory (default: quests-src)")
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT, help="output directory")
    args = ap.parse_args(argv)
    book = _load_or_fail(args.src)
    if args.command == "check":
        s = stats(book)
        print(f"OK: {s['chapters']} chapters, {s['quests']} quests")
    elif args.command == "stats":
        s = stats(book)
        print(f"chapters: {s['chapters']}")
        print(f"quests: {s['quests']}")
        print(f"reward tables: {s['reward_tables']}")
        print(f"tasks: {sum(s['tasks'].values())}")
        for k, v in sorted(s["tasks"].items()):
            print(f"  {k}: {v}")
        print(f"rewards: {sum(s['rewards'].values())}")
        for k, v in sorted(s["rewards"].items()):
            print(f"  {k}: {v}")
    else:
        files = generate(book)
        write_output(files, args.out)
        print(f"wrote {len(files)} files to {args.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
