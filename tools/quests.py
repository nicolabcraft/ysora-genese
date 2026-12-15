#!/usr/bin/env python3
"""Quest book generator for Ysora : Genese.

Turns readable YAML (quests-src/) into a FTB Quests 1.21.1 quest book (SNBT),
with texts stored in lang/en_us.snbt and lang/fr_fr.snbt.

Commands:
  build   validate, then clear and rewrite pack/overrides/config/ftbquests/quests
  check   validate only, write nothing
  stats   print chapter, quest, task and reward counts
  style   print the style table (share of open, optional, XP-only quests per chapter)
  layout  print the line table per chapter (drawn, hidden, crossings, density, nearest neighbour)

Option --allow-todo: a quest may carry `todo_text` (text still to rewrite); without the option every command
fails and lists the chapter:quest that still have one. `todo_text` is never written to the book.

Only external dependency: PyYAML. Format documented in docs/outils/quetes.md.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import sys
from collections import Counter
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_layout as ql  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SRC = ROOT / "quests-src"
DEFAULT_OUT = ROOT / "pack" / "overrides" / "config" / "ftbquests" / "quests"

LANGS = {"en": "en_us", "fr": "fr_fr"}
BOOK_FILE_ID = "0000000000000001"  # FTB id of the book title (file.<id>.title)
DASHES = (chr(0x2014), chr(0x2013))  # em and en dash are forbidden in texts

SLUG_RE = re.compile(r"^[a-z0-9_]+$")
RES_RE = re.compile(r"^#?[a-z0-9_.-]+:[a-z0-9_./-]+$")
HEX_COLOR_RE = re.compile(r"^#[0-9a-fA-F]{6}$")
URL_RE = re.compile(r"^https?://\S+$")

# Liens de la communauté, écrits à un seul endroit. Un segment de texte peut écrire `url: "@discord"`.
LINKS = {
    "site": "https://nicolabcraft.xyz",
    "discord": "https://discord.gg/NMJB3y69DZ",
    "bugs": "https://github.com/nicolabcraft/ysora-genese/issues",
}
LINK_RE = re.compile(r"^@(" + "|".join(LINKS) + r")$")

CREDIT_ITEM = "gscore:helion_credit"   # item given by the short form "credits: N"
FILTER_ITEM = "ftbfiltersystem:smart_filter"
# Formes de FTB Quests, plus les deux du thème « console de vaisseau » (dossiers textures/shapes/<nom>/ dans
# pack/overrides/kubejs/assets/ftbquests/) : ysora_console pour les quêtes, ysora_console_hex pour les jalons.
SHAPES = {"circle", "square", "rsquare", "diamond", "hexagon", "octagon", "pentagon", "heart", "gear", "none",
          "ysora_console", "ysora_console_hex"}
# Fond des chapitres : une image 16:9 posée derrière les quêtes (clé `background` du livre), qui couvre la carte
# du chapitre avec une marge. Sans effet sur les images déclarées dans le chapitre.
BACKGROUND_MARGIN = 5.0   # marge (en cases de quête) autour de la carte
BACKGROUND_ORDER = -100   # ordre d'empilement : derrière tout le reste
BACKGROUND_RATIO = 16 / 9
PROGRESSION_MODES = {"default", "flexible", "linear"}
TEXT_COLORS = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
               "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white", "rainbow"}
PAGEBREAK = "{@pagebreak}"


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
    "filter": (set(), {"tag", "items", "mod", "filter", "count", "consume"}),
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
    "all_table": ({"reward_table"}, set()),
    "toast": (set(), {"description"}),
    "stage": ({"stage"}, set()),
    "advancement": ({"advancement"}, {"criterion"}),
    "custom": (set(), {"tags"}),
}
TABLE_REWARD_TYPES = ("loot", "choice", "random", "all_table")

QUEST_KEYS = {
    "id", "title", "subtitle", "description", "icon", "x", "y", "shape", "size",
    "dependencies", "dependency_requirement", "optional", "hide_until_deps_visible",
    "repeatable", "tasks", "rewards", "hide_until_deps_complete", "invisible", "invisible_until_tasks",
    "min_width", "icon_scale", "hidden_lines", "repeat_cooldown", "todo_text", "legacy",
}
CHAPTER_KEYS = {"id", "group", "icon", "title", "subtitle", "order", "quests", "images", "default_quest_shape",
                "default_min_width", "progression_mode", "hide_quest_details_until_startable", "background", "layout",
                "hide_dependency_lines"}
IMAGE_KEYS = {"image", "x", "y", "width", "height", "rotation", "order", "alpha", "color", "dependency", "url"}
BOOK_KEYS = {"title", "icon", "groups", "settings", "emergency_items", "background", "layout"}
# Automatic placement of the chapters without x/y: sparse (planar columns, the historical default) or dense
# (grid of 0.5, quests one cell apart, style Ragnamod VII). Key `layout` of book.yaml, overridable per chapter.
LAYOUT_MODES = {"sparse", "dense", "rows", "ligne"}
GROUP_KEYS = {"id", "title"}
TABLE_KEYS = {"title", "icon", "loot_size", "rewards", "use_title", "hide_tooltip"}
TABLE_REWARD_KEYS = {"item", "count", "components", "nbt", "weight", "credits", "random_bonus",
                     "command", "elevate_perms", "silent"}
SEGMENT_KEYS = {"text", "color", "bold", "italic", "underlined", "url", "quest", "command", "hover"}
IMAGE_LINE_KEYS = {"image", "width", "height", "align"}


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


# FTB Quests lit « & » comme un code de format : suivi d'une espace (ou en fin de texte), il affiche
# « Invalid formatting! You must escape whitespace after & with \\& » (issue #9).
BAD_AMP_RE = re.compile(r"&(\s|$)")


def _has_dash(v) -> bool:
    if isinstance(v, str):
        return any(d in v for d in DASHES)
    if isinstance(v, dict):
        return any(_has_dash(x) for x in v.values())
    if isinstance(v, list):
        return any(_has_dash(x) for x in v)
    return False


def _check_rich_line(where: str, field: str, x, errs: Errors) -> bool:
    """Validate a description line given as a mapping or list instead of a string.

    A mapping with 'image' is an image line; a mapping with 'text' or a list of
    strings and mappings is a line of JSON text segments (colours, links, hovers).
    """
    if isinstance(x, dict) and "image" in x:
        _unknown(where, x, IMAGE_LINE_KEYS, errs)
        ok = _res(where, x["image"], f"{field} image", errs)
        for k in ("width", "height"):
            if k in x:
                ok = _pos_int(where, x[k], f"{field} {k}", errs) and ok
        if x.get("align", "center") not in ("left", "center", "right"):
            errs.add(where, f"'{field}' image align must be left, center or right")
            ok = False
        return ok
    segs = x if isinstance(x, list) else [x]
    if not segs:
        errs.add(where, f"'{field}' has an empty list of segments")
        return False
    ok = True
    for sg in segs:
        if isinstance(sg, str):
            continue
        if not isinstance(sg, dict) or "text" not in sg:
            errs.add(where, f"'{field}': a segment must be a string or a mapping with 'text'")
            ok = False
            continue
        _unknown(where, sg, SEGMENT_KEYS, errs)
        if not isinstance(sg["text"], str):
            errs.add(where, f"'{field}': segment 'text' must be a string")
            ok = False
        col = sg.get("color")
        if col is not None and col not in TEXT_COLORS and not (isinstance(col, str) and HEX_COLOR_RE.match(col)):
            errs.add(where, f"'{field}': unknown colour {col!r} (name or #RRGGBB)")
            ok = False
        for k in ("bold", "italic", "underlined"):
            if k in sg and not isinstance(sg[k], bool):
                errs.add(where, f"'{field}': '{k}' must be true or false")
                ok = False
        acts = [k for k in ("url", "quest", "command") if k in sg]
        if len(acts) > 1:
            errs.add(where, f"'{field}': use only one of url, quest, command in a segment")
            ok = False
        if "url" in sg and not (isinstance(sg["url"], str) and (URL_RE.match(sg["url"]) or LINK_RE.match(sg["url"]))):
            errs.add(where, f"'{field}': 'url' must start with http:// or https://, or be one of "
                     + ", ".join("@" + k for k in LINKS))
            ok = False
        if "command" in sg and not (isinstance(sg["command"], str) and sg["command"].startswith("/")):
            errs.add(where, f"'{field}': 'command' must start with /")
            ok = False
        if "quest" in sg and not isinstance(sg["quest"], str):
            errs.add(where, f"'{field}': 'quest' must be a quest id ('chapter:quest' or local id)")
            ok = False
        if "hover" in sg and not isinstance(sg["hover"], str):
            errs.add(where, f"'{field}': 'hover' must be a string")
            ok = False
    return ok


def _text(where: str, v, field: str, errs: Errors, required: bool, lines: bool = False, rich: bool = False):
    """Validate a {fr, en} text. Returns {lang: str|list[str]} or None.

    With rich=True a line may also be a mapping or list (image line or JSON segments).
    """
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
            fits = (lambda x: isinstance(x, (str, dict, list))) if rich else (lambda x: isinstance(x, str))
            if not isinstance(items, list) or not all(fits(x) for x in items):
                errs.add(where, f"'{field}.{lang}' must be a string or a list of strings"
                                + (" (a line may also be a mapping or a list of segments)" if rich else ""))
                continue
            txt = [x.rstrip("\n") if isinstance(x, str) else x for x in items]
            if any(not isinstance(x, str) and not _check_rich_line(where, f"{field}.{lang}", x, errs)
                   for x in txt):
                continue
            if any(_has_dash(x) for x in txt):
                errs.add(where, f"'{field}.{lang}' contains an em or en dash (forbidden)")
            if any(isinstance(x, str) and BAD_AMP_RE.search(x) for x in txt):
                errs.add(where, f"'{field}.{lang}': '&' followed by a space shows 'Invalid formatting' in game (write 'et'/'and')")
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
            if BAD_AMP_RE.search(t):
                errs.add(where, f"'{field}.{lang}': '&' followed by a space shows 'Invalid formatting' in game (write 'et'/'and')")
            out[lang] = t
    extra = set(v) - set(LANGS)
    if extra:
        errs.add(where, f"'{field}' has unknown languages {sorted(extra)}")
    if lines and len(out) == len(LANGS):
        pages = {lang: sum(1 for x in out[lang] if isinstance(x, str) and x.strip() == PAGEBREAK) for lang in LANGS}
        if len(set(pages.values())) > 1:
            errs.add(where, f"'{field}' has a different number of {PAGEBREAK} in each language ({pages})")
        counts = {lang: len(out[lang]) for lang in LANGS}
        if len(set(counts.values())) > 1:
            errs.add(where, f"'{field}' has a different number of lines in each language ({counts})")
    return out if len(out) == len(LANGS) else None


def _res(where: str, value, field: str, errs: Errors) -> bool:
    if not isinstance(value, str) or not RES_RE.match(value):
        errs.add(where, f"'{field}' must be a resource id like namespace:path (got {value!r})")
        return False
    return True


def _pos_num(where: str, value, field: str, errs: Errors) -> bool:
    if isinstance(value, bool) or not isinstance(value, (int, float)) or value <= 0:
        errs.add(where, f"'{field}' must be a number > 0 (got {value!r})")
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
        self.emergency_items: list[dict] = []
        self.background: str | None = None   # image de fond des chapitres (ns:chemin), ou None
        self.layout: str = "sparse"          # placement automatique par défaut des chapitres (sparse ou dense)


def load(src: Path, allow_todo: bool = False) -> tuple[Book | None, Errors]:
    """Read and validate the sources. A quest with `todo_text` is an error unless allow_todo is set."""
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
    if bdata.get("background") is not None and _res(w, bdata["background"], "background", errs):
        book.background = bdata["background"]
    if "layout" in bdata:
        if bdata["layout"] in LAYOUT_MODES:
            book.layout = bdata["layout"]
        else:
            errs.add(w, f"'layout' must be one of {sorted(LAYOUT_MODES)} (got {bdata['layout']!r})")
    book.emergency_items = []
    for i, e in enumerate(bdata.get("emergency_items") or []):
        ew = f"book.yaml emergency item {i}"
        if not isinstance(e, dict) or not isinstance(e.get("item"), str) or not _res(ew, e.get("item"), "item", errs):
            errs.add(ew, "needs an 'item' (namespace:path)")
            continue
        _unknown(ew, e, {"item", "count", "components"}, errs)
        book.emergency_items.append(e)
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

    # reward tables: reward_tables/**/*.yaml (one or several tables per file) and the legacy reward_tables.yaml
    tfiles = [src / "reward_tables.yaml"] if (src / "reward_tables.yaml").is_file() else []
    if (src / "reward_tables").is_dir():
        tfiles += sorted((src / "reward_tables").rglob("*.yaml"))
    for tpath in tfiles:
        tdata = _read_yaml(tpath, errs)
        for tid, t in (tdata or {}).items():
            _load_table(tpath.relative_to(src).as_posix(), str(tid), t, book, errs)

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
            ch["layout_mode"] = ch["layout_explicit"] or book.layout
            book.chapters.append(ch)
    _check_deps(book, errs)
    _check_id_collisions(book, errs)
    if not errs:   # a broken graph (unknown dependency, cycle) cannot be drawn
        _check_layout(book, errs)
    if not errs:
        _add_backgrounds(book)
        _check_id_collisions(book, errs)   # the generated images get ids too
    if not allow_todo:
        _check_todo(book, errs)
    return book, errs


def _check_todo(book: Book, errs: Errors) -> None:
    """A quest that still carries `todo_text` blocks every command (unless --allow-todo)."""
    todo = [(c["id"], q) for c in book.chapters for q in c["quests"] if q.get("todo")]
    if not todo:
        return
    errs.add("todo_text", f"{len(todo)} quest(s) still carry a text to rewrite (fix them, or pass --allow-todo)")
    for cid, q in todo:
        errs.add(f"{cid}:{q['id']}", "todo_text")


def _expand_credits(where: str, e, errs: Errors, typed: bool):
    """Short form {credits: N} -> an item entry giving N Helion Credits."""
    if not isinstance(e, dict) or "credits" not in e:
        return e
    clash = [k for k in ("type", "item", "count", "components", "nbt", "command") if k in e]
    if clash:
        errs.add(where, f"'credits' is a short form: do not combine it with {', '.join(clash)}")
        return e
    out = {k: v for k, v in e.items() if k != "credits"}
    out.update(item=CREDIT_ITEM, count=e["credits"])
    if typed:
        out["type"] = "item"
    return out


def _load_table(w: str, tid: str, t, book: Book, errs: Errors) -> None:
    where = f"{w} table '{tid}'"
    if not SLUG_RE.match(tid):
        errs.add(where, "invalid table id (use a-z 0-9 _)")
        return
    if tid in book.tables:
        errs.add(where, "duplicate reward table id")
        return
    if not isinstance(t, dict):
        errs.add(where, "must be a mapping")
        return
    _unknown(where, t, TABLE_KEYS, errs)
    title = _text(where, t.get("title"), "title", errs, True)
    _icon(where, t.get("icon"), errs)
    loot_size = t.get("loot_size", 1)
    _pos_int(where, loot_size, "loot_size", errs)
    for k in ("use_title", "hide_tooltip"):
        if k in t and not isinstance(t[k], bool):
            errs.add(where, f"'{k}' must be true or false")
    rewards = t.get("rewards")
    if not isinstance(rewards, list) or not rewards:
        errs.add(where, "'rewards' must be a non-empty list")
        rewards = []
    expanded = []
    for i, r in enumerate(rewards):
        rw = f"{where} reward {i}"
        if not isinstance(r, dict):
            errs.add(rw, "must be a mapping")
            continue
        r = _expand_credits(rw, r, errs, False)
        expanded.append(r)
        _unknown(rw, r, TABLE_REWARD_KEYS, errs)
        kinds = [k for k in ("item", "command") if k in r]
        if len(kinds) != 1:
            errs.add(rw, "needs exactly one of 'item', 'credits' or 'command'")
        if "item" in r:
            _res(rw, r["item"], "item", errs)
        if "command" in r and not (isinstance(r["command"], str) and r["command"]):
            errs.add(rw, "'command' must be a non-empty string")
        _pos_int(rw, r.get("count", 1), "count", errs)
        if "random_bonus" in r and (isinstance(r["random_bonus"], bool) or not isinstance(r["random_bonus"], int)
                                    or r["random_bonus"] < 1):
            errs.add(rw, "'random_bonus' must be an integer >= 1")
        wt = r.get("weight", 1)
        if isinstance(wt, bool) or not isinstance(wt, (int, float)) or wt <= 0:
            errs.add(rw, "'weight' must be a number > 0")
        _components(rw, r, errs)
    book.tables[tid] = {"id": tid, "title": title or {}, "icon": t.get("icon"), "loot_size": loot_size,
                        "rewards": expanded, "use_title": t.get("use_title"), "hide_tooltip": t.get("hide_tooltip")}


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
    opts = {}
    if "default_quest_shape" in data:
        if data["default_quest_shape"] not in SHAPES:
            errs.add(w, f"'default_quest_shape' must be one of {sorted(SHAPES)}")
        else:
            opts["default_quest_shape"] = data["default_quest_shape"]
    if "default_min_width" in data and _pos_int(w, data["default_min_width"], "default_min_width", errs):
        opts["default_min_width"] = data["default_min_width"]
    if "progression_mode" in data:
        if data["progression_mode"] not in PROGRESSION_MODES:
            errs.add(w, f"'progression_mode' must be one of {sorted(PROGRESSION_MODES)}")
        else:
            opts["progression_mode"] = data["progression_mode"]
    if "hide_quest_details_until_startable" in data:
        if not isinstance(data["hide_quest_details_until_startable"], bool):
            errs.add(w, "'hide_quest_details_until_startable' must be true or false")
        else:
            opts["hide_quest_details_until_startable"] = data["hide_quest_details_until_startable"]
    if "hide_dependency_lines" in data:      # toutes les lignes masquées (fond dessiné qui porte la lecture, ex. pentacle)
        if not isinstance(data["hide_dependency_lines"], bool):
            errs.add(w, "'hide_dependency_lines' must be true or false")
        else:
            opts["hide_dependency_lines"] = data["hide_dependency_lines"]
    if "background" in data and not isinstance(data["background"], bool):
        errs.add(w, "'background' must be true or false")
    layout_explicit = data.get("layout")
    if layout_explicit is not None and layout_explicit not in LAYOUT_MODES:
        errs.add(w, f"'layout' must be one of {sorted(LAYOUT_MODES)} (got {layout_explicit!r})")
        layout_explicit = None
    images = _load_images(w, data.get("images"), errs)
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
            "file": fname, "quests": quests, "images": images, "opts": opts,
            "background": data.get("background") is not False, "layout_explicit": layout_explicit}


def _load_images(w: str, images, errs: Errors) -> list[dict]:
    """Validate the chapter background images (decorations placed on the quest map)."""
    if images is None:
        return []
    if not isinstance(images, list):
        errs.add(w, "'images' must be a list")
        return []
    out = []
    for i, im in enumerate(images):
        iw = f"{w} image {i}"
        if not isinstance(im, dict):
            errs.add(iw, "an image must be a mapping")
            continue
        _unknown(iw, im, IMAGE_KEYS, errs)
        for f in ("image", "x", "y", "width", "height"):
            if f not in im:
                errs.add(iw, f"missing required field '{f}'")
        if "image" in im:
            _res(iw, im["image"], "image", errs)
        for f in ("x", "y", "rotation"):
            if f in im and (isinstance(im[f], bool) or not isinstance(im[f], (int, float))):
                errs.add(iw, f"'{f}' must be a number")
        for f in ("width", "height"):
            if f in im:
                _pos_num(iw, im[f], f, errs)
        for f, lo, hi in (("order", -1000, 1000), ("alpha", 0, 255), ("color", 0, 0xFFFFFF)):
            if f in im and (isinstance(im[f], bool) or not isinstance(im[f], int) or not lo <= im[f] <= hi):
                errs.add(iw, f"'{f}' must be an integer between {lo} and {hi}")
        if "dependency" in im and not isinstance(im["dependency"], str):
            errs.add(iw, "'dependency' must be a quest id ('chapter:quest' or local id)")
        if "url" in im and not (isinstance(im["url"], str) and URL_RE.match(im["url"])):
            errs.add(iw, "'url' must start with http:// or https://")
        out.append(im)
    return out


def _load_quest(fname: str, cid: str, q: dict, errs: Errors) -> dict:
    qid = q["id"]
    w = f"{fname} quest '{qid}'"
    _unknown(w, q, QUEST_KEYS, errs)
    title = _text(w, q.get("title"), "title", errs, True)
    subtitle = _text(w, q.get("subtitle"), "subtitle", errs, False)
    desc = _text(w, q.get("description"), "description", errs, False, lines=True, rich=True)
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
    for k in ("optional", "hide_until_deps_visible", "hide_until_deps_complete", "invisible", "repeatable"):
        if k in q and not isinstance(q[k], bool):
            errs.add(w, f"'{k}' must be true or false")
    if "size" in q:
        _pos_num(w, q["size"], "size", errs)
    if "icon_scale" in q:
        _pos_num(w, q["icon_scale"], "icon_scale", errs)
    if "min_width" in q:
        _pos_int(w, q["min_width"], "min_width", errs)
    if "repeat_cooldown" in q:
        _pos_int(w, q["repeat_cooldown"], "repeat_cooldown", errs)
        if not q.get("repeatable"):
            errs.add(w, "'repeat_cooldown' needs 'repeatable: true'")
    hl = q.get("hidden_lines", [])
    if isinstance(hl, str):
        hl = [hl]
    if not isinstance(hl, list) or not all(isinstance(d, str) for d in hl):
        errs.add(w, "'hidden_lines' must be a list of dependency ids")
        hl = []
    todo = q.get("todo_text")
    if "todo_text" in q and (not isinstance(todo, str) or not todo.strip()):
        errs.add(w, "'todo_text' must be a non-empty string")
        todo = None
    if "invisible_until_tasks" in q and (isinstance(q["invisible_until_tasks"], bool)
                                         or not isinstance(q["invisible_until_tasks"], int)
                                         or q["invisible_until_tasks"] < 0):
        errs.add(w, "'invisible_until_tasks' must be an integer >= 0")
    if "shape" in q and q["shape"] not in SHAPES:
        errs.add(w, f"'shape' must be one of {sorted(SHAPES)} (got {q['shape']!r})")
    tasks = q.get("tasks")
    if not isinstance(tasks, list) or not tasks:
        errs.add(w, "'tasks' must be a non-empty list")
        tasks = []
    rewards = q.get("rewards", [])
    if not isinstance(rewards, list):
        errs.add(w, "'rewards' must be a list")
        rewards = []
    rewards = [_expand_credits(f"{w} reward {i}", r, errs, True) for i, r in enumerate(rewards)]
    for i, t in enumerate(tasks):
        _check_entry(f"{w} task {i}", t, TASK_SPECS, TASK_COMMON, "task", errs)
    for i, r in enumerate(rewards):
        _check_entry(f"{w} reward {i}", r, REWARD_SPECS, REWARD_COMMON, "reward", errs)
    return {"id": qid, "chapter": cid, "file": fname, "raw": q, "title": title or {},
            "subtitle": subtitle, "desc": desc, "deps": deps, "tasks": tasks, "rewards": rewards,
            "hidden_raw": hl, "todo": todo}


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
    if typ in TABLE_REWARD_TYPES and "reward_table" in e and not isinstance(e["reward_table"], str):
        errs.add(w, "'reward_table' must be a table id")
    if typ == "toast" and "description" in e:
        d = e["description"]
        if not isinstance(d, str) or not d or "\n" in d:
            errs.add(w, "'description' must be a one-line string (plain text or a translation key)")
        elif any(x in d for x in DASHES):
            errs.add(w, "'description' contains an em or en dash (forbidden)")
    if typ == "filter":
        _check_filter(w, e, errs)


def _filter_parts(e: dict) -> tuple[list[str], list[str], str | None, str | None]:
    """(tags, items, mod, raw expression) of a filter task, tags without the leading #."""
    tag = e.get("tag")
    tags = [tag] if isinstance(tag, str) else list(tag or [])
    return [t.lstrip("#") for t in tags], list(e.get("items") or []), e.get("mod"), e.get("filter")


def _single_tag(e: dict) -> str | None:
    tags, items, mod, raw = _filter_parts(e)
    return tags[0] if len(tags) == 1 and not items and not mod and not raw else None


def _check_filter(w: str, e: dict, errs: Errors) -> None:
    tag, items, mod, raw = e.get("tag"), e.get("items"), e.get("mod"), e.get("filter")
    if not any(k in e for k in ("tag", "items", "mod", "filter")):
        errs.add(w, "task 'filter' needs at least one of tag, items, mod, filter")
        return
    if raw is not None and any(k in e for k in ("tag", "items", "mod")):
        errs.add(w, "'filter' (raw expression) cannot be combined with tag, items or mod")
    if tag is not None:
        tl = [tag] if isinstance(tag, str) else tag
        if not isinstance(tl, list) or not tl or not all(isinstance(t, str) for t in tl):
            errs.add(w, "'tag' must be a tag id or a non-empty list of tag ids")
        else:
            for t in tl:
                _res(w, t, "tag", errs)
    if items is not None:
        if not isinstance(items, list) or not items or not all(isinstance(i, str) for i in items):
            errs.add(w, "'items' must be a non-empty list of item ids")
        else:
            for i in items:
                if i.startswith("#"):
                    errs.add(w, f"'items' entries are item ids, use 'tag' for {i!r}")
                else:
                    _res(w, i, "items", errs)
    if mod is not None and not (isinstance(mod, str) and re.match(r"^[a-z0-9_.-]+$", mod)):
        errs.add(w, "'mod' must be a mod id (a-z 0-9 _ . -)")
    if raw is not None and not (isinstance(raw, str) and raw.strip()):
        errs.add(w, "'filter' must be a non-empty filter expression")
    if "title" not in e and not _single_tag(e):
        errs.add(w, "a filter that is not a single tag needs a 'title' (fr and en)")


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


def _line_refs(lines) -> list[str]:
    """Quest ids linked from the JSON segments of description lines."""
    out = []
    for x in lines:
        for sg in (x if isinstance(x, list) else [x]):
            if isinstance(sg, dict) and isinstance(sg.get("quest"), str):
                out.append(sg["quest"])
    return out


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
                if isinstance(r, dict) and r.get("type") in TABLE_REWARD_TYPES:
                    if r.get("reward_table") not in book.tables:
                        errs.add(w, f"unknown reward_table '{r.get('reward_table')}'")
            for lang, lines in (q["desc"] or {}).items():
                for ref in _line_refs(lines):
                    if _resolve_dep(by_id, c["id"], ref) is None:
                        errs.add(w, f"description ({lang}): unknown quest link '{ref}'")
        for i, im in enumerate(c["images"]):
            if "dependency" in im:
                r = _resolve_dep(by_id, c["id"], im["dependency"])
                if r is None:
                    errs.add(f"{c['file']} image {i}", f"unknown dependency '{im['dependency']}'")
                im["dep_key"] = r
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
# Layout and line check
# --------------------------------------------------------------------------

def chapter_layout(c: dict) -> dict:
    """Positions and hidden dependency lines of one chapter, with the drawing measures.

    Returns {mode, pos, hidden, report, error, measures}. mode is 'auto' (no quest has x and y: planar layout,
    secondary lines hidden as needed), 'dense' (same, with the dense placement of `layout: dense`) or 'manual'
    (positions from the file, lines hidden by `hidden_lines`).
    """
    qs = c["quests"]
    ids = [q["id"] for q in qs]
    sizes = {q["id"]: float(q["raw"].get("size") or 1.0) for q in qs}
    local = {q["id"]: [n for cc, n in q["dep_keys"] if cc == c["id"]] for q in qs}
    placed = [q for q in qs if q["raw"].get("x") is not None or q["raw"].get("y") is not None]
    out = {"mode": "auto", "pos": {}, "hidden": set(), "report": None, "error": None, "measures": None}
    dense = c.get("layout_mode") == "dense"
    if placed and (len(placed) != len(qs) or any(q["raw"].get("x") is None or q["raw"].get("y") is None
                                                  for q in placed)):
        out["error"] = "give 'x' and 'y' to every quest of the chapter, or to none (automatic layout)"
        return out
    if not placed:
        if c.get("layout_mode") == "rows":
            out["mode"] = "rows"
            pos, hidden = ql.rows_layout(ids, local, sizes)
        elif c.get("layout_mode") == "ligne":
            out["mode"] = "ligne"
            pos, hidden = ql.ligne_layout(ids, local, sizes)
        elif dense:
            out["mode"] = "dense"
            pos, hidden = ql.dense_layout(ids, local, sizes)
        else:
            pos, hidden = ql.planar_layout(ids, local, sizes)
    else:
        out["mode"] = "manual"
        if c.get("layout_explicit") in ("dense", "rows", "ligne"):
            out["error"] = "'layout: dense' places the quests itself: remove 'x' and 'y' from the quests (or the 'layout' key)"
        pos = {q["id"]: (float(q["raw"]["x"]), float(q["raw"]["y"])) for q in qs}
        hidden = set()
        for q in qs:
            for ref in q["hidden_raw"]:
                cc, _, nn = ref.rpartition(":")
                if (cc in ("", c["id"])) and nn in local[q["id"]]:
                    hidden.add((nn, q["id"]))
                elif cc and cc != c["id"] and (cc, nn) in q["dep_keys"]:
                    pass  # a line to another chapter is never drawn anyway
                else:
                    out["error"] = f"quest '{q['id']}': hidden_lines '{ref}' is not one of its dependencies"
    if c.get("opts", {}).get("hide_dependency_lines"):
        hidden = {(d, q) for q in ids for d in local[q]}
    edges = [(d, q) for q in ids for d in local[q] if (d, q) not in hidden]
    out.update(pos=pos, hidden=hidden, report=ql.analyse(pos, sizes, edges), measures=ql.measures(pos))
    return out


def _check_layout(book: Book, errs: Errors) -> None:
    for c in book.chapters:
        lay = chapter_layout(c)
        c["layout"] = lay
        if lay["error"]:
            errs.add(c["file"], lay["error"])
            continue
        rep = lay["report"]
        for kind, label in (("crossings", "crossing line(s)"), ("through", "line(s) through a quest"),
                            ("overlaps", "overlapping quest(s)")):
            if rep[kind]:
                errs.add(c["file"], f"{len(rep[kind])} {label}, e.g. {rep[kind][0]} "
                         "(move quests or hide a secondary line with 'hidden_lines')")


def _map_box(c: dict) -> tuple[float, float, float, float]:
    """Bounding box (x0, y0, x1, y1) of the quest map of a chapter, in quest cells.

    The chapter's own images (a logo, a panel) count too, so that the background also covers them.
    """
    pos = c["layout"]["pos"]
    sizes = {q["id"]: float(q["raw"].get("size") or 1.0) for q in c["quests"]}
    boxes = [(pos[i][0] - sizes[i] / 2, pos[i][1] - sizes[i] / 2, pos[i][0] + sizes[i] / 2, pos[i][1] + sizes[i] / 2)
             for i in pos]
    boxes += [(im["x"] - im["width"] / 2, im["y"] - im["height"] / 2, im["x"] + im["width"] / 2, im["y"] + im["height"] / 2)
              for im in c.get("images", []) if not im.get("generated")]
    return (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))


def background_images(c: dict, image: str) -> list[dict]:
    """Chapter background: one 16:9 image centred on the quest map, covering it with a margin.

    Image coordinates are quest cells and x, y is the centre (FTB Quests default). Positions are snapped to
    quarter cells so that the output does not depend on float noise. Always a single image: a grid of tiles
    showed hard seams in game (cut planet, dark bands), a wide map gets a bigger, softer picture instead.
    """
    x0, y0, x1, y1 = _map_box(c)
    w = x1 - x0 + 2 * BACKGROUND_MARGIN
    h = y1 - y0 + 2 * BACKGROUND_MARGIN
    w = max(w, h * BACKGROUND_RATIO)
    q4 = lambda v: round(v * 4) / 4
    return [{"image": image, "x": q4((x0 + x1) / 2), "y": q4((y0 + y1) / 2), "width": q4(w), "height": q4(w / BACKGROUND_RATIO),
             "order": BACKGROUND_ORDER, "generated": True}]


def _add_backgrounds(book: Book) -> None:
    """Append the book background to every chapter that does not opt out (last, so image ids stay stable)."""
    if not book.background:
        return
    for c in book.chapters:
        if c["background"] and not any(im.get("generated") for im in c["images"]):
            c["images"].extend(background_images(c, book.background))


def layout_summary(book: Book) -> list[dict]:
    """Per chapter: quests, drawn lines, hidden lines, crossings, traversals, overlaps, density, nearest neighbour."""
    rows = []
    for c in book.chapters:
        lay = c.get("layout") or chapter_layout(c)
        rep = lay["report"] or {"crossings": [], "through": [], "overlaps": []}
        mes = lay.get("measures") or {"density": 0.0, "nn": None}
        total = sum(len([n for cc, n in q["dep_keys"] if cc == c["id"]]) for q in c["quests"])
        rows.append({"chapter": c["id"], "mode": lay["mode"], "quests": len(c["quests"]),
                     "lines": total - len(lay["hidden"]), "hidden": len(lay["hidden"]),
                     "crossings": len(rep["crossings"]), "through": len(rep["through"]),
                     "overlaps": len(rep["overlaps"]), "density": mes["density"], "nn": mes["nn"]})
    return rows


def _median(values: list) -> float | None:
    v = sorted(x for x in values if x is not None)
    if not v:
        return None
    return v[len(v) // 2] if len(v) % 2 else (v[len(v) // 2 - 1] + v[len(v) // 2]) / 2


def format_layout(rows: list[dict]) -> str:
    """Text table of layout_summary rows. In the TOTAL row, density and nn are medians over the chapters."""
    head = ("chapter", "mode", "quests", "lines", "hidden", "crossings", "through", "overlaps", "density", "nn")
    def cell(r: dict, k: str) -> str:
        if k not in ("density", "nn"):
            return str(r[k])
        return "-" if r[k] is None else f"{r[k]:.3f}" if k == "density" else f"{r[k]:.2f}"

    lines = [(r["chapter"], r["mode"], *(cell(r, k) for k in head[2:])) for r in rows]
    med = {k: _median([r[k] for r in rows]) for k in ("density", "nn")}
    tot = ("TOTAL", "", *(str(sum(r[k] for r in rows)) for k in head[2:8]),
           cell(med, "density"), cell(med, "nn"))
    widths = [max(len(head[i]), *(len(x[i]) for x in lines + [tot])) for i in range(len(head))]
    fmt = lambda row: "  ".join(v.ljust(widths[i]) if i < 2 else v.rjust(widths[i]) for i, v in enumerate(row))
    sep = "  ".join("-" * w for w in widths)
    return "\n".join([fmt(head), sep] + [fmt(x) for x in lines] + [sep, fmt(tot)]
                     + ["density = quests per cell of the bounding box, nn = median distance to the nearest quest;"
                        " in TOTAL: median over the chapters"])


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
        for i in range(len(c["images"])):
            paths[f"@chapter:{c['id']}:image:{i}"] = ""
        for q in c["quests"]:
            base = f"{c['id']}:{q['id']}"
            # a quest moved from another chapter keeps the ids of its old path (`legacy`): saves stay valid
            src = q["raw"].get("legacy") or base
            paths[base] = src
            for i in range(len(q["tasks"])):
                paths[f"{base}:task:{i}"] = f"{src}:task:{i}"
            for i in range(len(q["rewards"])):
                paths[f"{base}:reward:{i}"] = f"{src}:reward:{i}"
    for tid, t in book.tables.items():
        paths[f"@table:{tid}"] = ""
        for i in range(len(t["rewards"])):
            paths[f"@table:{tid}:reward:{i}"] = ""
    return {p: hex_id(stable_id(src or p)) for p, src in paths.items()}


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
    "default_quest_shape": "ysora_console",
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
        "goal": {"shape": "ysora_console_hex", "size": D(2.0)},
        "info": {"shape": "gear", "size": D(1.0)},
        "normal": {"shape": "ysora_console", "size": D(1.0)},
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
        return _filter_stack(f"ftbfiltersystem:item_tag({item[1:]})", count)
    if comps:
        return {"id": item, "count": count, "components": _conv(comps)}
    return Inline({"id": item, "count": count})


def _filter_stack(expr: str, count: int = 1):
    return {"id": FILTER_ITEM, "count": count, "components": {"ftbfiltersystem:filter": expr}}


def filter_expr(spec: dict) -> str:
    """FTB Filter System expression of a 'filter' task, written like StoneBlock 4 does."""
    tags, items, mod, raw = _filter_parts(spec)
    if raw:
        return raw.strip()
    if _single_tag(spec):
        return f"ftbfiltersystem:item_tag({tags[0]})"
    parts = [f"item_tag({t})" for t in tags] + [f"item({i})" for i in items]
    if mod:
        parts.append(f"mod({mod})")
    return "or(" + "".join(parts) + ")"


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
    elif t == "filter":
        out["type"] = "item"
        out["item"] = _filter_stack(filter_expr(spec), 1)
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
    elif t in TABLE_REWARD_TYPES:
        out.update(type=t, table_id=L(int(table_ids[spec["reward_table"]], 16)))
        out["exclude_from_claim_all"] = bool(spec.get("exclude_from_claim_all", True))
    elif t == "toast":
        out["type"] = "toast"
        if spec.get("description"):
            out["description"] = spec["description"]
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
    if spec.get("exclude_from_claim_all") and t not in TABLE_REWARD_TYPES:
        out["exclude_from_claim_all"] = True
    return out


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
    if book.emergency_items:
        settings["emergency_items"] = [
            _item_stack(e["item"], e.get("count", 1), e.get("components")) for e in book.emergency_items]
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
        lay = ch.get('layout') or chapter_layout(ch)
        quests_out = []
        for q in ch["quests"]:
            base = f"{ch['id']}:{q['id']}"
            qid = ids[base]
            raw = q["raw"]
            put(f"quest.{qid}.title", q["title"])
            put(f"quest.{qid}.quest_subtitle", q["subtitle"])
            hid_notes = [(c, n) for c, n in q["dep_keys"] if c == ch["id"] and (n, q["id"]) in lay["hidden"]]
            put(f"quest.{qid}.quest_desc", None if not q["desc"] else
                {code: [render_line(x, ids, chap_by_id, ch["id"]) for x in q["desc"][code]]
                 + _hidden_note(code, hid_notes, chap_by_id, ids, ch["id"]) for code in LANGS})
            tasks = []
            for i, t in enumerate(q["tasks"]):
                tid = ids[f"{base}:task:{i}"]
                put(f"task.{tid}.title", _loc(t.get("title")) or _auto_task_title(t))
                tasks.append(build_task(t, tid))
            rewards = []
            for i, r in enumerate(q["rewards"]):
                rid = ids[f"{base}:reward:{i}"]
                put(f"reward.{rid}.title", _loc(r.get("title")))
                rewards.append(build_reward(r, rid, table_ids))
            x, y = lay["pos"][q["id"]]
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
            hid_deps = [(c, n) for c, n in q["dep_keys"] if c == ch["id"] and (n, q["id"]) in lay["hidden"]]
            if hid_deps:
                qo["dep_line_visibility"] = {ids[f"{c}:{n}"]: False for c, n in hid_deps}
            if raw.get("dependency_requirement") == "one":
                qo["dependency_requirement"] = "one_completed"
            if raw.get("optional"):
                qo["optional"] = True
            if raw.get("hide_until_deps_visible"):
                qo["hide_until_deps_visible"] = True
            if raw.get("hide_until_deps_complete"):
                qo["hide_until_deps_complete"] = True
            if raw.get("invisible"):
                qo["invisible"] = True
            if raw.get("invisible_until_tasks"):
                qo["invisible_until_tasks"] = raw["invisible_until_tasks"]
            if raw.get("min_width"):
                qo["min_width"] = raw["min_width"]
            if raw.get("icon_scale"):
                qo["icon_scale"] = D(raw["icon_scale"])
            if raw.get("repeatable"):
                qo["can_repeat"] = True
                if raw.get("repeat_cooldown"):
                    qo["repeat_cooldown"] = raw["repeat_cooldown"]
            quests_out.append(qo)
        images_out = []
        for i, im in enumerate(ch["images"]):
            io: dict = {"id": ids[f"@chapter:{ch['id']}:image:{i}"], "image": im["image"],
                        "x": D(im["x"]), "y": D(im["y"]), "width": D(im["width"]), "height": D(im["height"]),
                        "rotation": D(im.get("rotation", 0))}
            for k in ("order", "alpha", "color"):
                if k in im:
                    io[k] = im[k]
            if im.get("dep_key"):
                io["dependency"] = ids["{}:{}".format(*im["dep_key"])]
            if im.get("url"):
                io["click_action"] = "open_uri:" + im["url"]
            images_out.append(io)
        opts = ch["opts"]
        chapter_out = {
            "default_hide_dependency_lines": bool(opts.get("hide_dependency_lines")),
            "default_min_width": opts.get("default_min_width", 250),
            "default_quest_shape": opts.get("default_quest_shape", ""),
            "filename": ch["id"],
            "group": ids[f"@group:{ch['group']}"],
            "icon": _icon_value(ch["icon"]),
            "id": cid,
            "images": images_out,
            "order_index": per_group[ch["group"]],
            "quest_links": [],
            "quests": quests_out,
        }
        for k in ("progression_mode", "hide_quest_details_until_startable"):
            if k in opts:
                chapter_out[k] = opts[k]
        per_group[ch["group"]] += 1
        files[f"chapters/{ch['id']}.snbt"] = snbt(chapter_out) + "\n"

    for n, (tid, t) in enumerate(sorted(book.tables.items())):
        hid = table_ids[tid]
        put(f"reward_table.{hid}.title", t["title"])
        rewards = []
        for i, r in enumerate(t["rewards"]):
            ro: dict = {"id": ids[f"@table:{tid}:reward:{i}"], "weight": F(r.get("weight", 1))}
            if "command" in r:
                ro.update(type="command", command=r["command"])
                if r.get("elevate_perms"):
                    ro["permission_level"] = 4
                if r.get("silent"):
                    ro["silent"] = True
            else:
                ro["item"] = _item_stack(r["item"], 1, r.get("components", r.get("nbt")))
                if r.get("count", 1) != 1:
                    ro["count"] = r["count"]
                if "random_bonus" in r:
                    ro["random_bonus"] = r["random_bonus"]
            rewards.append(ro)
        tobj: dict = {"id": hid, "loot_size": t["loot_size"], "order_index": n, "rewards": rewards}
        for k in ("use_title", "hide_tooltip"):
            if t.get(k) is not None:
                tobj[k] = t[k]
        if t["icon"]:
            tobj["icon"] = _icon_value(t["icon"])
        files[f"reward_tables/{hid}.snbt"] = snbt(tobj) + "\n"

    for code, name in LANGS.items():
        files[f"lang/{name}.snbt"] = snbt(lang[code]) + "\n"
    return files


def _loc(v):
    return v if isinstance(v, dict) and all(k in v for k in LANGS) else None


def _auto_task_title(t: dict):
    """Default title of a tag task: 'Any #tag' (StoneBlock 4 does the same)."""
    tag = None
    if t.get("type") == "item" and isinstance(t.get("item"), str) and t["item"].startswith("#"):
        tag = t["item"][1:]
    elif t.get("type") == "filter":
        tag = _single_tag(t)
    if tag:
        return {"fr": f"N'importe quel #{tag}", "en": f"Any #{tag}"}
    return None


NOTE_HEAD = {"fr": "Autres prérequis (sans ligne tracée) : ", "en": "Other requirements (no line drawn): "}


def _plain(text: str) -> str:
    return re.sub(r"&[0-9a-fk-or]", "", text)


def _hidden_note(code: str, deps: list, chapters: dict, ids: dict, cid: str) -> list:
    """Closing lines of a description that name the dependencies whose line is not drawn."""
    if not deps:
        return []
    segs: list = [{"text": NOTE_HEAD[code], "color": "gray"}]
    for i, (c, n) in enumerate(deps):
        title = next(q for q in chapters[c]["quests"] if q["id"] == n)["title"][code]
        if i:
            segs.append({"text": ", ", "color": "gray"})
        segs.append({"text": _plain(title), "color": "aqua", "underlined": True, "quest": f"{c}:{n}"})
    return ["", render_line(segs, ids, chapters, cid)]


def render_line(x, ids: dict, chapters: dict, cid: str) -> str:
    """One description line as FTB text: a plain string, an {image:...} line or a JSON segment array."""
    if isinstance(x, str):
        return x
    if isinstance(x, dict) and "image" in x:
        return (f"{{image:{x['image']} width:{x.get('width', 100)} height:{x.get('height', 100)} "
                f"align:{x.get('align', 'center')}}}")
    out: list = [""]
    for sg in (x if isinstance(x, list) else [x]):
        if isinstance(sg, str):
            out.append(sg)
            continue
        d: dict = {"text": sg["text"]}
        if sg.get("color"):
            d["color"] = sg["color"]
        for k in ("bold", "italic", "underlined"):
            if sg.get(k):
                d[k] = True
        if "url" in sg:
            d["clickEvent"] = {"action": "open_url", "value": LINKS.get(sg["url"][1:], sg["url"]) if LINK_RE.match(sg["url"]) else sg["url"]}
        elif "command" in sg:
            d["clickEvent"] = {"action": "run_command", "value": sg["command"]}
        elif "quest" in sg:
            c, n = _resolve_dep(chapters, cid, sg["quest"])
            d["clickEvent"] = {"action": "change_page", "value": ids[f"{c}:{n}"]}
        if "hover" in sg:
            d["hoverEvent"] = {"action": "show_text", "contents": sg["hover"]}
        out.append(d)
    return json.dumps(out, ensure_ascii=False)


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
# Style report (docs/etudes/references-mldeg.md, section 1.7)
# --------------------------------------------------------------------------

# Targets: open quests >= 10 %, optional quests >= 20 %, XP-only rewards <= 50 %.
STYLE_MIN_OPEN, STYLE_MIN_OPTIONAL, STYLE_MAX_XP_ONLY = 10.0, 20.0, 50.0
XP_TYPES = ("xp", "xp_levels")


def style_report(book: Book) -> tuple[list[dict], list[str]]:
    """Per chapter style measures. Returns (rows, failures).

    A row is {chapter, quests, open, optional, xp_only, no_desc, no_reward, warnings}, shares in %.
    Failures (a quest without description or without reward) are blocking; the rest only warns.
    """
    rows, failures = [], []
    for c in book.chapters:
        qs = c["quests"]
        n = len(qs) or 1
        no_dep = sum(1 for q in qs if not q["dep_keys"])
        optional = sum(1 for q in qs if q["raw"].get("optional"))
        xp_only = sum(1 for q in qs if q["rewards"] and all(
            isinstance(r, dict) and r.get("type") in XP_TYPES for r in q["rewards"]))
        no_desc = [q["id"] for q in qs if not q["desc"]]
        no_reward = [q["id"] for q in qs if not q["rewards"]]
        row = {"chapter": c["id"], "quests": len(qs), "open": 100.0 * no_dep / n,
               "optional": 100.0 * optional / n, "xp_only": 100.0 * xp_only / n,
               "no_desc": len(no_desc), "no_reward": len(no_reward), "warnings": []}
        if row["open"] < STYLE_MIN_OPEN:
            row["warnings"].append("open")
        if row["optional"] < STYLE_MIN_OPTIONAL:
            row["warnings"].append("optional")
        if row["xp_only"] > STYLE_MAX_XP_ONLY:
            row["warnings"].append("xp_only")
        rows.append(row)
        failures += [f"{c['id']}:{qid} has no description" for qid in no_desc]
        failures += [f"{c['id']}:{qid} has no reward" for qid in no_reward]
    return rows, failures


def format_style(rows: list[dict]) -> str:
    """Text table of style_report rows; '*' marks a value outside its target."""
    head = ("chapter", "quests", "open %", "optional %", "XP only %", "no desc", "no reward")
    lines = []
    for r in rows:
        mark = lambda key: "*" if key in r["warnings"] else " "
        lines.append((r["chapter"], str(r["quests"]), f"{r['open']:.0f}{mark('open')}",
                      f"{r['optional']:.0f}{mark('optional')}", f"{r['xp_only']:.0f}{mark('xp_only')}",
                      str(r["no_desc"]), str(r["no_reward"])))
    tot = sum(r["quests"] for r in rows) or 1
    lines.append(("TOTAL", str(sum(r["quests"] for r in rows)),
                  f"{sum(r['open'] * r['quests'] for r in rows) / tot:.0f}",
                  f"{sum(r['optional'] * r['quests'] for r in rows) / tot:.0f}",
                  f"{sum(r['xp_only'] * r['quests'] for r in rows) / tot:.0f}",
                  str(sum(r["no_desc"] for r in rows)), str(sum(r["no_reward"] for r in rows))))
    widths = [max(len(head[i]), *(len(x[i]) for x in lines)) for i in range(len(head))]
    fmt = lambda row: "  ".join(v.ljust(widths[i]) if i == 0 else v.rjust(widths[i]) for i, v in enumerate(row))
    out = [fmt(head), "  ".join("-" * w for w in widths)] + [fmt(x) for x in lines[:-1]]
    out += ["  ".join("-" * w for w in widths), fmt(lines[-1])]
    warned = sum(len(r["warnings"]) for r in rows)
    out.append(f"* = outside target (open >= {STYLE_MIN_OPEN:.0f}, optional >= {STYLE_MIN_OPTIONAL:.0f}, "
               f"XP only <= {STYLE_MAX_XP_ONLY:.0f}): {warned} warning(s)")
    return "\n".join(out)


# --------------------------------------------------------------------------
# CLI
# --------------------------------------------------------------------------

def _load_or_fail(src: Path, allow_todo: bool = False) -> Book:
    book, errs = load(src, allow_todo)
    if errs or book is None:
        print(f"{len(errs.items)} error(s):", file=sys.stderr)
        for e in errs.items:
            print(f"  - {e}", file=sys.stderr)
        sys.exit(1)
    return book


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("command", choices=["build", "check", "stats", "style", "layout"])
    ap.add_argument("--src", type=Path, default=DEFAULT_SRC, help="source directory (default: quests-src)")
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT, help="output directory")
    ap.add_argument("--allow-todo", action="store_true",
                    help="accept quests that still carry a todo_text (never written to the book)")
    args = ap.parse_args(argv)
    book = _load_or_fail(args.src, args.allow_todo)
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
    elif args.command == "layout":
        print(format_layout(layout_summary(book)))
    elif args.command == "style":
        rows, failures = style_report(book)
        print(format_style(rows))
        for f in failures:
            print(f"FAIL: {f}", file=sys.stderr)
        return 1 if failures else 0
    else:
        files = generate(book)
        write_output(files, args.out)
        print(f"wrote {len(files)} files to {args.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
