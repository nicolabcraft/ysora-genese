#!/usr/bin/env python3
"""Convertisseur du livre de quêtes Ragnamod VII (lecture seule) vers des brouillons de chapitres Ysora.

Lit le livre RVII (SNBT 1.18.2), la correspondance de l'analyse A1 (docs/mission-quetes/A1-correspondance.json) et
la table de remap des objets A2 (docs/mission-quetes/A2-remap.json), puis écrit `quests-draft/` : une copie
complète de `quests-src/` dont les chapitres cibles sont fusionnés avec les quêtes RVII retenues.

  python tools/quests_rvii.py [--rvii DIR] [--src quests-src] [--out quests-draft] [--mods DIR] [--check]

Règles (détail : docs/outils/quetes-rvii.md) :
- les quêtes Ysora existantes gardent id, textes, tâches, récompenses et dépendances (le texte de leur fichier est
  conservé tel quel, seuls x, y, shape, size et hidden_lines changent) ;
- une quête RVII qui vise le même objet principal qu'une quête existante donne sa position, sa forme et sa taille
  à l'existante ; les autres quêtes RVII retenues sont ajoutées, avec un titre repère et la clé `todo_text`
  (texte RVII brut, à réécrire : le livre ne se construit pas tant qu'il en reste) ;
- les chapitres sans source RVII sont recopiés, avec la clé de chapitre `layout: dense` ;
- sortie déterministe : relancer produit exactement les mêmes fichiers.

Dépendances : PyYAML. Le dépôt n'est jamais modifié en dehors du dossier de sortie.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import sys
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_eras as qe  # noqa: E402
import quests_layout as ql  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_RVII = Path(os.environ.get("RVII_QUESTS") or (
    Path.home() / "AppData/Roaming/PrismLauncher/instances/Ragnamod VII In The Sky-7.1.10/minecraft/config/ftbquests/quests"))
DEFAULT_A1 = ROOT / "docs" / "mission-quetes" / "A1-correspondance.json"
DEFAULT_A2 = ROOT / "docs" / "mission-quetes" / "A2-remap.json"
DEFAULT_SRC = ROOT / "quests-src"
DEFAULT_OUT = ROOT / "quests-draft"
CHICKENS_JS = ROOT / "pack" / "overrides" / "kubejs" / "startup_scripts" / "chickens.js"

DASHES = ("\u2014", "\u2013")
BLOCK_GAP = 3.0            # écart (cases) entre deux blocs RVII posés côte à côte dans un chapitre Ysora
READING_SHARE = 0.10       # part maximale de quêtes de lecture (cases à cocher) importées par chapitre
COUNT_CAP = 16             # une tâche de plus de 16 objets est ramenée à 16 (1 au-delà de 64)
SEARCH_RADIUS = 12.0       # rayon (cases) de recherche d'une case libre
FEUILLE = "feuille_de_route"
FEUILLE_PAIRS = 15         # portes de la feuille de route (chacune avec son trophée : 15 x 2 = 30 quêtes)
FEUILLE_ROW = 8            # portes par rangée dans la feuille de route
# Quête d'entrée (dépendance de toutes les racines) des chapitres créés par la conversion : chapitre d'ère cohérent
NEW_ENTRY = {"mekanism": "biosphere:circuit_meka", "draconic_evolution": "eveil:decode"}
FILTER_ITEMS = ("itemfilters:tag", "ftbfiltersystem:smart_filter")
# Quêtes RVII à retenir d'abord (titre RVII) : l'accueil prend les consignes utiles aux joueurs, pas l'histoire du pack RVII
QUOTA_ALL = bool(os.environ.get("RVII_QUOTA_ALL"))
ALLOW_COVERED = bool(os.environ.get("RVII_ALLOW_COVERED"))   # chapitre de mod complet, même si l'objet est visé ailleurs
REWIRE = bool(os.environ.get("RVII_REWIRE"))
KEEP_MANUAL = bool(os.environ.get("RVII_KEEP_MANUAL"))   # les chapitres à positions manuelles ne reçoivent rien
THEME_SHAPES = bool(os.environ.get("RVII_THEME_SHAPES"))  # carré, cercle : forme par défaut ; hexagone, octogone... : jalon
JALON_SHAPES = ("hexagon", "octagon", "gear", "diamond", "pentagon", "heart")
ANCHORS_OUT = bool(os.environ.get("RVII_ANCHORS_OUT"))    # ancres RVII (case à cocher sans titre ni texte) jamais importées
AUTO_LAYOUT = os.environ.get("RVII_AUTO_LAYOUT", "dense")  # placement des chapitres sans source RVII        # copie forte : dépendances RVII pour les quêtes appariées   # reprise totale des quêtes RVII faisables (pas de quota A1)
PREFER_TITLES = {"accueil": ("FTB Team", "Fake Player", "FTB Essentials", "Skyblock")}


# --------------------------------------------------------------------------
# Parseur SNBT (lecture seule)
# --------------------------------------------------------------------------

_NUM = re.compile(r"[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?[bBsSlLfFdD]?")
_BARE = re.compile(r"[^\s,\]\}:]+")
_KEY = re.compile(r"[^\s:,\]\}]+")
_TYPED = re.compile(r"[BIL];")


class _P:
    def __init__(self, s: str) -> None:
        self.s, self.i, self.n = s, 0, len(s)

    def ws(self) -> None:
        while self.i < self.n and self.s[self.i] in " \t\r\n,":
            self.i += 1

    def value(self):
        self.ws()
        c = self.s[self.i]
        if c == "{":
            return self.compound()
        if c == "[":
            return self.lst()
        if c in "\"'":
            return self.string()
        return self.bare()

    def string(self) -> str:
        q = self.s[self.i]
        self.i += 1
        out = []
        while True:
            c = self.s[self.i]
            if c == "\\":
                nx = self.s[self.i + 1]
                if nx == "u":
                    out.append(chr(int(self.s[self.i + 2:self.i + 6], 16)))
                    self.i += 6
                    continue
                out.append({"n": "\n", "t": "\t", "r": "\r"}.get(nx, nx))
                self.i += 2
                continue
            if c == q:
                self.i += 1
                return "".join(out)
            out.append(c)
            self.i += 1

    def bare(self):
        m = _BARE.match(self.s, self.i)
        tok = m.group(0)
        self.i = m.end()
        if tok in ("true", "false"):
            return tok == "true"
        if _NUM.fullmatch(tok):
            t = tok[-1]
            if t in "bBsSlLfFdD" and not tok.lower().endswith("e"):
                core = tok[:-1]
                return float(core) if t in "fFdD" else int(core)
            return float(tok) if ("." in tok or "e" in tok.lower()) else int(tok)
        return tok

    def key(self) -> str:
        self.ws()
        if self.s[self.i] == '"':
            return self.string()
        m = _KEY.match(self.s, self.i)
        self.i = m.end()
        return m.group(0)

    def compound(self) -> dict:
        self.i += 1
        d = {}
        while True:
            self.ws()
            if self.s[self.i] == "}":
                self.i += 1
                return d
            k = self.key()
            self.ws()
            if self.s[self.i] != ":":
                raise ValueError(f"SNBT : ':' attendu à la position {self.i}")
            self.i += 1
            d[k] = self.value()

    def lst(self) -> list:
        self.i += 1
        self.ws()
        m = _TYPED.match(self.s, self.i)
        if m:
            self.i = m.end()
        out = []
        while True:
            self.ws()
            if self.s[self.i] == "]":
                self.i += 1
                return out
            out.append(self.value())


def snbt_parse(text: str):
    """Valeur Python d'un texte SNBT : compound en dict, liste, str, bool, int ou float (les suffixes b s l f d sont lus)."""
    return _P(text).value()


# --------------------------------------------------------------------------
# Petits outils de texte
# --------------------------------------------------------------------------

def slug(s: str, maxlen: int = 48) -> str:
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "_", s.lower()).strip("_")[:maxlen].strip("_")


def clean_text(s) -> str:
    """Texte RVII sur une ligne, sans codes de couleur ni tirets longs (interdits dans les textes du livre)."""
    s = re.sub(r"&[0-9a-fk-orA-FK-OR]", "", str(s))
    for d in DASHES:
        s = s.replace(d, "-")
    return re.sub(r"\s+", " ", s).strip()


def humanize(item_id: str) -> str:
    path = item_id.split(":", 1)[-1].split("/")[-1]
    return " ".join(w.capitalize() for w in re.split(r"[_\W]+", path) if w)


def ns_of(item_id: str) -> str:
    return item_id.partition(":")[0]


def fmt_num(v: float) -> str:
    v = float(v)
    return str(int(v)) if v == int(v) else repr(v)


_PLAIN = re.compile(r"^[a-z][a-z0-9_.-]*(:[a-z0-9_./-]+)?$|^[a-z0-9_]+$")
_YAML_WORDS = {"true", "false", "null", "yes", "no", "on", "off", "y", "n", "~"}


def y_str(s: str) -> str:
    """Chaîne YAML : brute pour un identifiant sûr, sinon entre guillemets (JSON, valide en YAML)."""
    if _PLAIN.match(s) and s not in _YAML_WORDS and not re.match(r"^[0-9][0-9_]*$|^\d", s):
        return s
    return json.dumps(s, ensure_ascii=False)


def y_val(v) -> str:
    """Valeur YAML en style flux (une ligne)."""
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, int):
        return str(v)
    if isinstance(v, float):
        return fmt_num(v)
    if isinstance(v, str):
        return y_str(v)
    if isinstance(v, dict):
        return "{" + ", ".join(
            f"{k if re.fullmatch(r'[A-Za-z_][A-Za-z0-9_]*', k) else json.dumps(k)}: {y_val(x)}" for k, x in v.items()) + "}"
    if isinstance(v, (list, tuple)):
        return "[" + ", ".join(y_val(x) for x in v) + "]"
    raise TypeError(type(v))


def y_text(fr: str, en: str) -> str:
    return "{fr: " + json.dumps(fr, ensure_ascii=False) + ", en: " + json.dumps(en, ensure_ascii=False) + "}"


# --------------------------------------------------------------------------
# Livre RVII
# --------------------------------------------------------------------------

def item_ref(v) -> tuple[str | None, dict | None]:
    """(id, NBT) d'un objet RVII : chaîne, ou compound {id, Count, tag}."""
    if isinstance(v, dict):
        return v.get("id"), v.get("tag") if isinstance(v.get("tag"), dict) else None
    return v, None


def load_rvii(root: Path) -> dict[str, dict]:
    """{chapitre: {"meta": {...}, "quests": [quête brute normalisée]}} dans l'ordre du livre (order_index)."""
    raw = []
    for f in sorted((root / "chapters").glob("*.snbt")):
        raw.append((snbt_parse(f.read_text(encoding="utf-8")), f.stem))
    raw.sort(key=lambda t: (t[0].get("order_index", 0), t[1]))
    book = {}
    for d, name in raw:
        quests = []
        for i, q in enumerate(d.get("quests", [])):
            desc = q.get("description") or []
            quests.append({
                "rid": q["id"], "idx": i, "x": float(q.get("x", 0)), "y": float(q.get("y", 0)),
                "shape": q.get("shape") or "",
                "size": max(0.5, float(q.get("size", 1.0))) if ANCHORS_OUT else float(q.get("size", 1.0)),
                "title": q.get("title") or "", "desc": [str(x) for x in desc] if isinstance(desc, list) else [str(desc)],
                "deps": [str(x) for x in q.get("dependencies", [])], "flag": bool(q.get("hide_dependency_lines")),
                "hide": bool(q.get("hide")), "req": "one" if q.get("dependency_requirement") == "one_completed" else None,
                "icon": q.get("icon"), "tasks": q.get("tasks") or [], "rewards": q.get("rewards") or []})
        book[name] = {"meta": {"id": d.get("id"), "title": clean_text(d.get("title") or name), "icon": d.get("icon"),
                               "subtitle": d.get("subtitle"), "default_shape": d.get("default_quest_shape") or ""},
                      "quests": quests}
    return book


# --------------------------------------------------------------------------
# Conversion d'une quête RVII
# --------------------------------------------------------------------------

def load_chickens(path: Path = CHICKENS_JS) -> dict[str, int]:
    """{nom: id} des poulets du pack (startup_scripts/chickens.js)."""
    if not path.is_file():
        return {}
    return {m.group(1): int(m.group(2)) for m in re.finditer(
        r"name:\s*'([a-z0-9_]+)',\s*id:\s*(\d+)", path.read_text(encoding="utf-8"))}


def task_key(t: dict) -> str | None:
    """Clé « objet principal » d'une tâche Ysora : id de l'objet (avec le type pour un poulet), sinon None."""
    if t.get("type") != "item" or not isinstance(t.get("item"), str) or t["item"].startswith("#"):
        return None
    comps = t.get("components") or t.get("nbt")
    ct = comps.get("minecraft:custom_data", {}).get("ChickenType") if isinstance(comps, dict) else None
    return f"{t['item']}#{ct}" if isinstance(ct, int) else t["item"]


class Converter:
    """Remap des objets RVII vers Ysora (table A2) et conversion des tâches et des récompenses."""

    def __init__(self, a2_ids: dict, chickens: dict[str, int] | None = None, exists=None) -> None:
        self.a2 = a2_ids
        self.chickens = chickens or {}
        self.exists = exists          # exists(id) -> bool : existence du modèle de l'objet dans les jars, ou None

    def remap(self, key: str) -> str | None:
        e = self.a2.get(key)
        if not e or e.get("statut") not in ("identique", "remappe") or not e.get("ysora"):
            return None
        return e["ysora"]

    def item(self, rid) -> str | None:
        y = self.remap(rid) if isinstance(rid, str) else None
        if y is None or y.startswith("#") or (self.exists is not None and not self.exists(y)):
            return None
        return y

    def tag(self, value: str) -> str | None:
        y = self.remap("#" + value)
        return y.lstrip("#") if y else None

    @staticmethod
    def count(n) -> int:
        n = int(n or 1)
        return 1 if n > 64 else min(n, COUNT_CAP)

    def task(self, t: dict) -> dict | None:
        ty = t.get("type")
        if ty == "checkmark":
            return {"type": "checkmark"}
        if ty == "item":
            iid, nbt = item_ref(t.get("item"))
            n = self.count(t.get("count", 1))
            extra = {"count": n} if n > 1 else {}
            if iid == "itemfilters:tag":
                tag = self.tag(str((nbt or {}).get("value", "")))
                return {"type": "filter", "tag": tag, **extra} if tag else None
            if iid == "chickens:chicken_item":
                name = str(((nbt or {}).get("ChickenType") or {}).get("id", "")).partition(":")[2]
                cid = self.chickens.get(name)
                if cid is None:
                    return None
                return {"type": "item", "item": "chickens:chicken", **extra,
                        "components": {"minecraft:custom_data": {"ChickenType": cid}, "minecraft:custom_model_data": cid}}
            y = self.item(iid)
            return {"type": "item", "item": y, **extra} if y else None
        if ty == "kill":
            y = self.remap(t.get("entity", ""))
            n = self.count(t.get("value", 1))
            return {"type": "kill", "entity": y, **({"count": n} if n > 1 else {})} if y else None
        if ty == "dimension":
            y = self.remap(t.get("dimension", ""))
            return {"type": "dimension", "dimension": y} if y else None
        if ty == "observation":
            y = self.remap(t.get("to_observe", ""))
            return {"type": "observation", "to_observe": y} if y else None
        return None

    def reward(self, r: dict) -> dict | None:
        ty = r.get("type")
        if ty == "item":
            iid, _ = item_ref(r.get("item"))
            y = self.item(iid)
            if not y:
                return None
            out = {"type": "item", "item": y}
            if int(r.get("count", 1) or 1) > 1:
                out["count"] = int(r["count"])
            if r.get("random_bonus"):
                out["random_bonus"] = int(r["random_bonus"])
            return out
        if ty == "xp" and r.get("xp"):
            return {"type": "xp", "amount": int(r["xp"])}
        return None   # random et choice : tables de récompenses RVII, pas d'économie à inventer ici

    def quest(self, rq: dict, chapter: str, default_shape: str) -> dict:
        """Quête RVII convertie (clés « c_… » de l'analyse : tâches Ysora, tâches retirées, objet principal...)."""
        tasks, dropped = [], 0
        for t in rq["tasks"]:
            c = self.task(t)
            if c is None:
                dropped += 1
            else:
                tasks.append(c)
        rewards, rdropped = [], 0
        for r in rq["rewards"]:
            c = self.reward(r)
            if c is None:
                rdropped += 1
            elif c not in rewards:   # deux récompenses identiques (même objet sans NBT) : une seule
                rewards.append(c)
        keys = [k for k in (task_key(t) for t in tasks) if k]
        reading = bool(rq["tasks"]) and all(t.get("type") == "checkmark" for t in rq["tasks"])
        real = [t for t in tasks if t["type"] != "checkmark"]
        icon = None
        if rq["icon"] is not None:
            icon = self.item(item_ref(rq["icon"])[0])
        shape = rq["shape"] or default_shape or "circle"
        if THEME_SHAPES:      # formes du thème Ysora : quête ordinaire (forme par défaut du livre) ou jalon
            shape = "ysora_console_hex" if shape in JALON_SHAPES else ""
        title = clean_text(rq["title"])
        if not title:
            first = real[0] if real else None
            if first and first["type"] == "item":
                title = humanize(first["item"])
            elif first and first["type"] == "filter":
                title = "Any " + humanize(first["tag"])
            elif first:
                title = humanize(first.get("entity") or first.get("dimension") or first.get("to_observe") or "")
            if not title:
                words = clean_text(rq["desc"][0] if rq["desc"] else "")
                title = (words[:48].rsplit(" ", 1)[0] if len(words) > 48 else words) or "Quest " + rq["rid"][-6:].lower()
        desc = " ".join(x for x in (clean_text(l) for l in rq["desc"]) if x)
        todo = f"{title}: {desc}" if desc and not (not clean_text(rq["title"]) and not real and desc.startswith(title)) else (desc or title)
        out = dict(rq)
        out.update(chapter=chapter, c_tasks=tasks, c_dropped=dropped, c_rewards=rewards, c_rdropped=rdropped,
                   c_keys=keys, c_main=keys[0] if keys else None, c_reading=reading, c_icon=icon, c_shape=shape,
                   c_title=title, c_todo=todo,
                   c_feasible=(bool(real) or reading) and not (ANCHORS_OUT and reading and not clean_text(rq["title"])
                                                                and not desc), c_strict=(dropped == 0 and (bool(real) or reading)),
                   c_partial_ok=bool(real) and len(real) >= dropped, c_ns=primary_ns(rq))
        return out


def primary_ns(rq: dict) -> str | None:
    """Espace de noms de la première tâche à objet (sert à répartir un chapitre RVII entre plusieurs chapitres Ysora)."""
    for t in rq["tasks"]:
        ty = t.get("type")
        if ty == "item":
            iid, _ = item_ref(t.get("item"))
            if not iid or iid in FILTER_ITEMS:
                continue
            return "ragnamod_seven" if iid == "custommachinery:custom_machine_item" else ns_of(iid)
        for field in ("entity", "dimension"):
            if ty == ("kill" if field == "entity" else "dimension") and t.get(field):
                return ns_of(t[field])
        if ty == "observation" and ":" in str(t.get("to_observe", "")):
            return ns_of(t["to_observe"])
    return None


# --------------------------------------------------------------------------
# Chapitres Ysora : lecture du texte, édition par lignes, rendu
# --------------------------------------------------------------------------

class YBlock:
    def __init__(self, qid: str, lines: list[str], q: dict) -> None:
        self.id, self.lines, self.q = qid, lines, q


class YChapter:
    """Un chapitre de quests-src : texte d'origine conservé (en-tête et blocs de quêtes) et contenu analysé."""

    def __init__(self, path: Path) -> None:
        raw = path.read_bytes().decode("utf-8")
        self.crlf = "\r\n" in raw
        self.text = raw.replace("\r\n", "\n")
        self.data = yaml.safe_load(self.text)
        self.id = self.data["id"]
        self.group = self.data["group"]
        self.order = int(self.data.get("order", 0))
        lines = self.text.split("\n")
        i = lines.index("quests:")
        self.header = lines[:i + 1]
        self.blocks: list[YBlock] = []
        cur: list[str] | None = None
        for ln in lines[i + 1:]:
            if ln.startswith("  - id: "):
                cur = [ln]
                self.blocks.append(YBlock(ln[len("  - id: "):].strip().strip("\"'"), cur, {}))
            elif cur is not None:
                cur.append(ln)
        for b in self.blocks:
            while b.lines and not b.lines[-1].strip():
                b.lines.pop()
        by_id = {q["id"]: q for q in self.data["quests"]}
        for b in self.blocks:
            b.q = by_id[b.id]
        if [b.id for b in self.blocks] != [q["id"] for q in self.data["quests"]]:
            raise ValueError(f"{path.name} : blocs de quêtes et contenu YAML différents")

    @property
    def quests(self) -> list[dict]:
        return self.data["quests"]

    def local_deps(self, q: dict) -> list[str]:
        return [d.split(":", 1)[-1] for d in q.get("dependencies", []) if ":" not in d or d.split(":", 1)[0] == self.id]

    def entry(self) -> str:
        """Quête d'entrée : première racine qui porte une dépendance vers un autre chapitre (la porte d'ère), sinon la première racine."""
        roots = [q for q in self.quests if not self.local_deps(q)]
        for q in roots:
            if q.get("dependencies"):
                return q["id"]
        return (roots or self.quests)[0]["id"]


def load_ysora(src: Path) -> dict[str, YChapter]:
    out = {}
    for f in sorted((src / "chapters").glob("*.yaml")):
        yc = YChapter(f)
        out[yc.id] = yc
    return out


_EDIT_KEYS = re.compile(r"^    (x|y|shape|size|hidden_lines|dependencies):")


def edit_block(lines: list[str], x=None, y=None, shape=None, size=None, hidden=None, deps=None) -> list[str]:
    """Bloc d'une quête existante avec de nouveaux x, y (et shape, size, hidden_lines, dependencies si donnés), le reste inchangé."""
    drop = {"hidden_lines"}
    if deps is not None:
        drop |= {"dependencies"}
    if x is not None:
        drop |= {"x", "y"}
    if shape is not None:
        drop |= {"shape", "size"}
    body = [ln for ln in lines[1:] if not ((m := _EDIT_KEYS.match(ln)) and m.group(1) in drop)]
    add = []
    if x is not None:
        add += [f"    x: {fmt_num(x)}", f"    y: {fmt_num(y)}"]
    if shape:
        add.append(f"    shape: {y_str(shape)}")
    if shape is not None and size is not None and size != 1.0:
        add.append(f"    size: {fmt_num(size)}")
    if deps is not None and deps:
        add.append(f"    dependencies: {y_val(list(deps))}")
    if hidden:
        add.append(f"    hidden_lines: {y_val(list(hidden))}")
    return [lines[0]] + add + body


def render_new_quest(nq: dict) -> list[str]:
    out = [f"  - id: {y_str(nq['id'])}", f"    x: {fmt_num(nq['x'])}", f"    y: {fmt_num(nq['y'])}",
           ] + ([f"    shape: {y_str(nq['shape'])}"] if nq["shape"] else [])
    if nq["size"] != 1.0:
        out.append(f"    size: {fmt_num(nq['size'])}")
    if nq["deps"]:
        out.append(f"    dependencies: {y_val(nq['deps'])}")
    if nq["hidden"]:
        out.append(f"    hidden_lines: {y_val(nq['hidden'])}")
    if nq.get("req"):
        out.append(f"    dependency_requirement: {nq['req']}")
    out.append(f"    title: {y_text(*nq['title'])}")
    if nq.get("icon"):
        out.append(f"    icon: {y_val(nq['icon'])}")
    out.append(f"    todo_text: {json.dumps(nq['todo'], ensure_ascii=False)}")
    out.append("    tasks:")
    out += [f"      - {y_val(t)}" for t in nq["tasks"]]
    if nq["rewards"]:
        out.append("    rewards:")
        out += [f"      - {y_val(r)}" for r in nq["rewards"]]
    return out


def join_blocks(header: list[str], blocks: list[list[str]], crlf: bool) -> bytes:
    text = "\n".join(header) + "\n" + "\n\n".join("\n".join(b) for b in blocks) + "\n"
    return (text.replace("\n", "\r\n") if crlf else text).encode("utf-8")


# --------------------------------------------------------------------------
# Géométrie : recouvrements, lignes masquées
# --------------------------------------------------------------------------

def overlap(p, s, pos: dict, sizes: dict) -> bool:
    for k, q in pos.items():
        lim = (s + sizes[k]) / 2 * 0.9
        if abs(p[0] - q[0]) < lim and abs(p[1] - q[1]) < lim:
            return True
    return False


def _collinear(a, b, c, d) -> bool:
    if abs(ql._orient(a, b, c)) > ql.EPS or abs(ql._orient(a, b, d)) > ql.EPS:
        return False
    i = 0 if abs(b[0] - a[0]) >= abs(b[1] - a[1]) else 1
    lo1, hi1 = sorted((a[i], b[i]))
    lo2, hi2 = sorted((c[i], d[i]))
    return min(hi1, hi2) - max(lo1, lo2) > ql.EPS


def seg_conflict(a, b, c, d) -> bool:
    return ql.segments_cross(a, b, c, d) or _collinear(a, b, c, d)


def passes_through(a, b, pos: dict, sizes: dict, skip: tuple) -> bool:
    for n, p in pos.items():
        if n not in skip and ql.dist_point_segment(p, a, b) < sizes[n] / 2 + ql.THROUGH_MARGIN:
            return True
    return False


def edge_ok(e, pos: dict, sizes: dict, visible: list) -> bool:
    a, b = e
    if passes_through(pos[a], pos[b], pos, sizes, (a, b)):
        return False
    return not any(seg_conflict(pos[a], pos[b], pos[c], pos[d]) for c, d in visible)


def choose_hidden(pos: dict, sizes: dict, deps_of: dict, origin: dict, flagged: dict) -> tuple[list, set]:
    """Lignes visibles et lignes masquées d'un chapitre.

    Première passe : chaque quête reçoit, si possible, une ligne vers sa dépendance la plus proche dont la ligne
    ne croise ni ne traverse rien (quêtes RVII d'abord, lignes courtes d'abord). Seconde passe : les autres
    dépendances (secondaires) sont tracées tant qu'elles ne gênent pas, sinon masquées.
    """
    length, per_quest = {}, {}
    for q, ds in deps_of.items():
        ds = [d for d in ds if d in pos and q in pos]
        for d in ds:
            length[(d, q)] = ((pos[d][0] - pos[q][0]) ** 2 + (pos[d][1] - pos[q][1]) ** 2) ** 0.5
        if ds:
            per_quest[q] = sorted(ds, key=lambda d: (length[(d, q)], ds.index(d)))
    visible, hidden = [], set()
    for q in sorted(per_quest, key=lambda q: (origin.get(q, 1), bool(flagged.get(q)), length[(per_quest[q][0], q)], q)):
        for d in per_quest[q]:
            if edge_ok((d, q), pos, sizes, visible):
                visible.append((d, q))
                break
    first = set(visible)
    rest = [(d, q) for q, ds in per_quest.items() for d in ds if (d, q) not in first]
    rest.sort(key=lambda e: (origin.get(e[1], 1), bool(flagged.get(e[1])), round(length[e], 6), e[1], e[0]))
    for e in rest:
        if edge_ok(e, pos, sizes, visible):
            visible.append(e)
        else:
            hidden.add(e)
    return visible, hidden


_OFFSETS = sorted(((dx / 2, dy / 2) for dx in range(-int(SEARCH_RADIUS * 2), int(SEARCH_RADIUS * 2) + 1)
                   for dy in range(-int(SEARCH_RADIUS * 2), int(SEARCH_RADIUS * 2) + 1)),
                  key=lambda o: (o[0] ** 2 + o[1] ** 2, o[1], o[0]))


def free_cell(anchor, size, node, pos: dict, sizes: dict, deps_of: dict, dependents: dict, visible: list):
    """Case demi-entière libre la plus proche de anchor dont les lignes ne croisent ni ne traversent rien (sinon la plus proche libre)."""
    fallback, tested = None, 0
    for dx, dy in _OFFSETS:
        c = (anchor[0] + dx, anchor[1] + dy)
        if overlap(c, size, pos, sizes):
            continue
        if fallback is None:
            fallback = c
        tested += 1
        if tested > 500:
            break
        pos[node], sizes[node] = c, size
        try:
            ok = True
            for n in [d for d in deps_of.get(node, ()) if d in pos and d != node]:
                ok = ok and edge_ok((n, node), pos, sizes, visible)
            for n in [k for k in dependents.get(node, ()) if k in pos and k != node]:
                ok = ok and edge_ok((node, n), pos, sizes, visible)
            if ok:
                for a, b in visible:   # la nouvelle quête ne doit pas poser sur une ligne déjà tracée
                    if node not in (a, b) and ql.dist_point_segment(c, pos[a], pos[b]) < size / 2 + ql.THROUGH_MARGIN:
                        ok = False
                        break
        finally:
            del pos[node], sizes[node]
        if ok:
            return c
    if fallback is None:
        raise RuntimeError(f"aucune case libre près de {anchor}")
    return fallback


# --------------------------------------------------------------------------
# Un chapitre Ysora
# --------------------------------------------------------------------------

class Ctx:
    """Données partagées par tous les chapitres."""

    def __init__(self, rvii: dict, conv: dict, ys_items: set, ychapters: dict, entries: dict) -> None:
        self.rvii = rvii                  # chapitre RVII -> {"meta", "quests"}
        self.conv = conv                  # chapitre RVII -> {rid: quête convertie}
        self.ys_items = ys_items          # clés d'objets déjà visés par une tâche Ysora (tout le livre)
        self.ychapters = ychapters
        self.entries = entries            # chapitre Ysora -> "chapitre:quête" d'entrée
        self.info = {name: graph_info(list(c.values())) for name, c in conv.items()}
        self.reasons: Counter = Counter()  # raison -> nombre de quêtes RVII non importées


def graph_info(quests: list[dict]) -> dict:
    """Profondeur, nombre d'enfants et de descendants de chaque quête d'un chapitre RVII."""
    ids = {q["rid"]: q for q in quests}
    kids = defaultdict(list)
    for q in quests:
        for d in q["deps"]:
            if d in ids:
                kids[d].append(q["rid"])
    depth, desc = {}, {}

    def dep(r: str, stack=()) -> int:
        if r not in depth:
            depth[r] = 0
            ds = [d for d in ids[r]["deps"] if d in ids and d not in stack]
            depth[r] = 1 + max((dep(d, stack + (r,)) for d in ds), default=-1)
        return depth[r]

    def dsc(r: str, stack=()) -> set:
        if r not in desc:
            desc[r] = set()
            for k in kids[r]:
                if k not in stack:
                    desc[r] |= {k} | dsc(k, stack + (r,))
        return desc[r]

    for r in ids:
        dep(r)
        dsc(r)
    return {"depth": depth, "kids": {r: len(kids[r]) for r in ids}, "desc": {r: len(desc[r]) for r in ids}}


class Plan:
    """Résultat de la conversion d'un chapitre Ysora (avant l'écriture)."""

    def __init__(self, ycid: str) -> None:
        self.id = ycid
        self.yc: YChapter | None = None
        self.meta: dict = {}
        self.edits: dict[str, dict] = {}     # quête existante -> {x, y, shape, size, hidden}
        self.new: list[dict] = []            # quêtes ajoutées (dict prêts à écrire)
        self.stats = Counter()


def is_hub(c: dict, kids: int) -> bool:
    return c["size"] >= 1.5 or c["shape"] in ("hexagon", "octagon") or kids >= 3


def convert_chapter(ycid: str, lines: list[dict], ctx: Ctx) -> Plan:
    """Fusionne les quêtes RVII retenues avec le chapitre Ysora `ycid` (existant ou nouveau)."""
    plan = Plan(ycid)
    yc = ctx.ychapters.get(ycid)
    plan.yc = yc
    existing = yc.quests if yc else []
    ex_ids = [q["id"] for q in existing]
    fixed = bool(yc) and any(q.get("x") is not None for q in existing)
    reading_free = ycid in ("accueil", FEUILLE)

    # 1. quêtes RVII de chaque ligne (chapitre RVII ou part répartie par espace de noms)
    pools: list[list[dict]] = []
    for ln in lines:
        quests = list(ctx.conv[ln["rvii"]].values())
        if ln.get("share") is not None:
            quests = [c for c in quests if ln["share"].get(c["rid"])]
        pools.append([c for c in quests if not c["hide"]])
        ctx.reasons["cachée (hide)"] += sum(1 for c in quests if c["hide"])

    # 2. appariement des quêtes existantes avec les quêtes RVII de même objet principal
    ex_main, ex_any = {}, {}
    for q in existing:
        ks = [k for k in (task_key(t) for t in q.get("tasks", [])) if k]
        ex_main[q["id"]] = ks[0] if ks else None
        ex_any[q["id"]] = ks
    matched: dict[str, dict] = {}      # id existant -> quête RVII
    taken: set[str] = set()
    cands = [c for pool in pools for c in pool if c["c_main"]]
    if not fixed and existing:
        for pass_no in (1, 2):
            for q in existing:
                if q["id"] in matched:
                    continue
                keys = [ex_main[q["id"]]] if pass_no == 1 else ex_any[q["id"]]
                for k in keys:
                    hit = next((c for c in cands if c["rid"] not in taken and
                                (c["c_main"] == k if pass_no == 1 else k in c["c_keys"])), None)
                    if hit:
                        matched[q["id"]] = hit
                        taken.add(hit["rid"])
                        break

    # 3. choix des quêtes importées par ligne
    own_keys = {k for ks in ex_any.values() for k in ks}
    sel_lines: list[list[dict]] = []
    mat_lines: list[list[tuple[str, dict]]] = []
    skip_reason: dict[str, str] = {}
    for ln, pool in zip(lines, pools):
        info = ctx.info[ln["rvii"]]
        mats = [(eid, c) for eid, c in matched.items() if c in pool]
        placed: dict[str, tuple] = {}
        sizes: dict[str, float] = {}
        for eid, c in list(mats):      # deux quêtes RVII qui se chevauchent : la seconde existante est replacée à part
            if not fixed and overlap((c["x"], c["y"]), c["size"], placed, sizes):
                del matched[eid]
                taken.discard(c["rid"])
                mats.remove((eid, c))
                continue
            placed[eid], sizes[eid] = (c["x"], c["y"]), c["size"]
        used = {c["c_main"] for _, c in mats} | own_keys
        quota = ln["n_new"]
        nread = sum(1 for _, c in mats if c["c_reading"])
        read_cap = 10 ** 6 if reading_free else max(1, int(READING_SHARE * quota + 0.5))
        prefer = PREFER_TITLES.get(ycid, ())
        order = sorted(pool, key=lambda c: (prefer.index(c["title"]) if c["title"] in prefer else len(prefer),
                                            info["depth"][c["rid"]] - (2 if is_hub(c, info["kids"][c["rid"]]) else 0),
                                            -info["kids"][c["rid"]], c["idx"]))
        sel: list[dict] = []
        for tier in ("strict", "partial"):
            for c in order:
                if len(sel) >= quota:
                    break
                if c["rid"] in taken or not c["c_feasible"]:
                    continue
                if tier == "strict" and not c["c_strict"] or tier == "partial" and (c["c_strict"] or not c["c_partial_ok"]):
                    continue
                covered = c["c_strict"] and c["c_keys"] and all(k in ctx.ys_items for k in c["c_keys"])
                if covered and not ALLOW_COVERED:
                    skip_reason[c["rid"]] = "déjà couverte par une quête Ysora"
                    continue
                if c["c_main"] and c["c_main"] in used:
                    skip_reason[c["rid"]] = "doublon de l'objet principal"
                    continue
                if c["c_reading"] and nread >= read_cap:
                    skip_reason[c["rid"]] = "quête de lecture au-delà du quota"
                    continue
                if not fixed and overlap((c["x"], c["y"]), c["size"], placed, sizes):
                    skip_reason[c["rid"]] = "chevauche une quête retenue"
                    continue
                sel.append(c)
                taken.add(c["rid"])
                nread += c["c_reading"]
                if c["c_main"]:
                    used.add(c["c_main"])
                if not fixed:
                    placed[c["rid"]], sizes[c["rid"]] = (c["x"], c["y"]), c["size"]
        sel.sort(key=lambda c: c["idx"])
        sel_lines.append(sel)
        mat_lines.append(mats)
        plan.stats["short"] += max(0, quota - len(sel))
        for c in pool:
            if c["rid"] in {x["rid"] for x in sel} or c["rid"] in {x["rid"] for _, x in mats}:
                continue
            if not c["c_feasible"]:
                r = "aucune tâche réalisable (objets absents du pack)"
            elif skip_reason.get(c["rid"]):
                r = skip_reason[c["rid"]]
            elif c["c_strict"] and c["c_keys"] and all(k in ctx.ys_items for k in c["c_keys"]):
                r = "déjà couverte par une quête Ysora"
            else:
                r = "hors quota du chapitre"
            ctx.reasons[r] += 1

    # 4. blocs côte à côte (un par ligne) : décalage en x pour que deux blocs ne se chevauchent pas
    offs, right, top = [], None, None
    for sel, mats in zip(sel_lines, mat_lines):
        cs = [c for _, c in mats] + sel
        if not cs:
            offs.append((0.0, 0.0))
            continue
        x0, x1, y0 = min(c["x"] for c in cs), max(c["x"] for c in cs), min(c["y"] for c in cs)
        if right is None:
            offs.append((0.0, 0.0))
            right, top = x1, y0
        else:
            dx = right + BLOCK_GAP - x0
            offs.append((dx, top - y0))
            right = x1 + dx

    # 5. ids lisibles des quêtes importées (ordre du livre RVII, collision suffixée)
    used_ids = set(ex_ids)
    ids: dict[str, str] = {}
    flat = [(ln, c) for ln, sel in zip(lines, sel_lines) for c in sel]
    for ln, c in sorted(flat, key=lambda t: (t[0]["rvii"], t[1]["idx"])):
        base = quest_slug(c) or "q" + c["rid"].lower()[-8:]
        qid, n = base, 2
        while qid in used_ids:
            qid, n = f"{base}_{n}", n + 1
        used_ids.add(qid)
        ids[c["rid"]] = qid
    local = {c["rid"]: eid for eid, c in matched.items()}
    local.update(ids)

    # 6. dépendances des quêtes importées : fermeture transitive dans la ligne, racines vers la quête d'entrée
    entry_ref = ctx.entries.get(ycid)
    entry_local = entry_ref.split(":", 1)[1] if entry_ref and entry_ref.split(":", 1)[0] == ycid else None
    new_q: dict[str, dict] = {}
    for ln, sel, pool, (dx, dy) in zip(lines, sel_lines, pools, offs):
        by_id = {c["rid"]: c for c in pool}
        for c in sel:
            deps, seen = [], set()

            def visit(rid: str) -> None:
                if rid in seen or rid not in by_id:
                    return
                seen.add(rid)
                if rid in local:
                    if local[rid] not in deps and rid != c["rid"]:
                        deps.append(local[rid])
                else:
                    for d in by_id[rid]["deps"]:
                        visit(d)

            for d in c["deps"]:
                visit(d)
            if not deps and entry_ref:
                deps = [entry_local if entry_local else entry_ref]
            new_q[ids[c["rid"]]] = {
                "id": ids[c["rid"]], "rid": c["rid"], "x": c["x"] + dx, "y": c["y"] + dy, "shape": c["c_shape"],
                "size": c["size"], "deps": deps, "hidden": [], "req": c["req"], "title": (c["c_title"], c["c_title"]),
                "icon": c["c_icon"], "todo": c["c_todo"], "tasks": c["c_tasks"], "rewards": c["c_rewards"],
                "flag": c["flag"], "dropped": c["c_dropped"] + c["c_rdropped"]}
            plan.stats["tasks_dropped"] += c["c_dropped"]
            plan.stats["rewards_dropped"] += c["c_rdropped"]

    # 6 bis. copie forte : une quête existante appariée prend les dépendances RVII (dans le chapitre) de sa quête RVII,
    # ses dépendances vers d'autres chapitres sont gardées ; une quête « au choix » (dependency_requirement) garde les siennes
    rewired: dict[str, list] = {}
    if REWIRE and not fixed:
        ex_by_id = {q["id"]: q for q in existing}
        for ln, mats, pool in zip(lines, mat_lines, pools):
            by_id = {c["rid"]: c for c in pool}
            for eid, c in mats:
                if ex_by_id[eid].get("dependency_requirement"):
                    continue
                deps, seen = [], set()

                def visit2(rid: str) -> None:
                    if rid in seen or rid not in by_id:
                        return
                    seen.add(rid)
                    if rid in local:
                        if local[rid] not in deps and local[rid] != eid:
                            deps.append(local[rid])
                    else:
                        for d in by_id[rid]["deps"]:
                            visit2(d)

                for d in c["deps"]:
                    visit2(d)
                if deps:
                    rewired[eid] = deps
        # pas de cycle : une dépendance recopiée qui referme une boucle est retirée
        def reach(a: str, b: str, graph: dict) -> bool:
            stack, seen = [a], set()
            while stack:
                n = stack.pop()
                if n == b:
                    return True
                if n in seen:
                    continue
                seen.add(n)
                stack.extend(graph.get(n, ()))
            return False
        graph = {q["id"]: list(yc.local_deps(q)) if yc else [] for q in existing}
        graph.update({i: [d for d in nq["deps"] if ":" not in d] for i, nq in new_q.items()})
        for eid in sorted(rewired, key=lambda e: ex_ids.index(e)):
            graph[eid] = []
            keep = []
            for d in rewired[eid]:
                if not reach(d, eid, graph):
                    keep.append(d)
                    graph[eid].append(d)
            rewired[eid] = keep
    plan.rewired = rewired

    # 7. positions : RVII pour les existantes appariées et les importées, case libre pour les autres
    pos: dict[str, tuple] = {}
    sizes: dict[str, float] = {}
    shape_size: dict[str, tuple] = {}
    for (dx, dy), mats in zip(offs, mat_lines):
        for eid, c in mats:
            pos[eid], sizes[eid] = (c["x"] + dx, c["y"] + dy), c["size"]
            shape_size[eid] = (c["c_shape"], c["size"])
    for q in existing:
        if fixed:
            pos[q["id"]], sizes[q["id"]] = (float(q["x"]), float(q["y"])), float(q.get("size") or 1.0)
    if not fixed:
        for nq in new_q.values():
            pos[nq["id"]], sizes[nq["id"]] = (nq["x"], nq["y"]), nq["size"]
    deps_of = {q["id"]: (rewired.get(q["id"]) or (yc.local_deps(q) if yc else [])) for q in existing}
    deps_of.update({i: [d for d in nq["deps"] if ":" not in d] for i, nq in new_q.items()})
    dependents: dict[str, list] = defaultdict(list)
    for k, ds in deps_of.items():
        for d in ds:
            dependents[d].append(k)
    origin = {q["id"]: 1 for q in existing}
    origin.update({i: 0 for i in new_q})
    flagged = {i: nq["flag"] for i, nq in new_q.items()}

    free = [q["id"] for q in existing if q["id"] not in pos]
    if fixed:
        free += [i for i in new_q if i not in pos]
    if free:
        visible, _ = choose_hidden(pos, sizes, {k: [d for d in v if k in pos and d in pos] for k, v in deps_of.items()},
                                   origin, flagged)
        if pos:
            xs = [p[0] for p in pos.values()]
            ys = [p[1] for p in pos.values()]
            home = (min(xs) - 2.0, round(sum(ys) / len(ys) * 2) / 2)
        else:
            home = (0.0, 0.0)
        size_of = {q["id"]: float(q.get("size") or 1.0) for q in existing}
        size_of.update({i: nq["size"] for i, nq in new_q.items()})
        rest = list(free)
        while rest:
            node = next((n for n in rest if all(d in pos or d not in free for d in deps_of.get(n, ()))), rest[0])
            rest.remove(node)
            anchor = next((pos[d] for d in deps_of.get(node, ()) if d in pos), home)
            c = free_cell(anchor, size_of[node], node, pos, sizes, deps_of, dependents, visible)
            pos[node], sizes[node] = c, size_of[node]
            for d in deps_of.get(node, ()):
                if d in pos and edge_ok((d, node), pos, sizes, visible):
                    visible.append((d, node))
    _, hidden = choose_hidden(pos, sizes, deps_of, origin, flagged)
    hid: dict[str, list] = defaultdict(list)
    for d, q in sorted(hidden):
        hid[q].append(d)
    rep = ql.analyse(pos, sizes, [(d, q) for q, ds in deps_of.items() for d in ds
                                  if d in pos and q in pos and (d, q) not in hidden])
    if rep["crossings"] or rep["through"] or rep["overlaps"]:
        raise RuntimeError(f"{ycid} : disposition non conforme {rep}")

    # 8. résultat
    for q in existing:
        e = {"hidden": hid.get(q["id"], [])}
        if q["id"] in rewired and rewired[q["id"]]:
            cross = [d for d in q.get("dependencies", []) if ":" in d and d.split(":", 1)[0] != ycid]
            e["deps"] = cross + rewired[q["id"]]
        if q["id"] in shape_size:
            e.update(shape=shape_size[q["id"]][0], size=shape_size[q["id"]][1])
        if not fixed:
            e.update(x=pos[q["id"]][0], y=pos[q["id"]][1])
        plan.edits[q["id"]] = e
    for i, nq in new_q.items():
        nq["x"], nq["y"] = pos[i]
        nq["hidden"] = [d for d in deps_of[i] if (d, i) in hidden]
        plan.new.append(nq)
    plan.stats["existing"] = len(existing)
    plan.stats["matched"] = len(matched)
    plan.stats["imported"] = len(new_q)
    plan.stats["hidden"] = len(hidden)
    return plan


def quest_slug(c: dict) -> str:
    """Id lisible d'une quête importée : <mod>_<objet> du premier objet, sinon slug du titre."""
    for t in c["c_tasks"]:
        if t["type"] == "item":
            ct = t.get("components", {}).get("minecraft:custom_data", {}).get("ChickenType")
            return slug(t["item"].replace(":", "_").replace("/", "_") + (f"_{ct}" if ct else ""))
        if t["type"] == "filter":
            return slug("tag_" + t["tag"].replace(":", "_").replace("/", "_"))
        if t["type"] in ("kill", "dimension", "observation"):
            return slug({"kill": "kill_", "dimension": "dim_", "observation": "obs_"}[t["type"]] +
                        (t.get("entity") or t.get("dimension") or t.get("to_observe")).replace(":", "_"))
    return slug(c["c_title"])


# --------------------------------------------------------------------------
# Feuille de route (chapitre issu du hub de portes « progression »)
# --------------------------------------------------------------------------

def convert_feuille(ctx: Ctx, a1: dict, ychapters: dict, vise_by_chapter: dict, titles: dict) -> Plan:
    """Portes (cases à cocher dépendant de la quête d'entrée d'un chapitre) et trophées, d'après le hub RVII `progression`."""
    plan = Plan(FEUILLE)
    prog = ctx.conv["progression"]
    chap_by_id = {c["meta"]["id"]: name for name, c in ctx.rvii.items()}
    target = {}
    for row in a1["chapitres"]:
        if row.get("ysora") and (row["rvii"] not in target or row.get("principal")):
            target[row["rvii"]] = row["ysora"]
    pairs = []
    for t in sorted(prog.values(), key=lambda c: c["idx"]):
        gate = next((prog[d] for d in t["deps"] if d in prog), None)
        rname = next((chap_by_id[d] for d in t["deps"] if d in chap_by_id), None)
        yc = target.get(rname)
        if gate and yc and yc in ctx.entries and yc not in {p[0] for p in pairs}:
            pairs.append((yc, gate, t))
    pairs.sort(key=lambda p: (-vise_by_chapter.get(p[0], 0), p[1]["idx"]))
    pairs = pairs[:FEUILLE_PAIRS]
    pairs.sort(key=lambda p: (p[1]["y"], p[1]["x"], p[1]["idx"]))
    for n, (yc, gate, trophy) in enumerate(pairs):
        col, row = n % FEUILLE_ROW, n // FEUILLE_ROW
        fr, en = titles[yc]
        icon = ychapters[yc].data.get("icon") if yc in ychapters else titles.get(yc + ":icon")
        gid, tid = "porte_" + yc, "trophee_" + yc
        plan.new.append({"id": gid, "rid": gate["rid"], "x": float(col), "y": float(row * 2), "shape": gate["c_shape"],
                         "size": 1.0, "deps": [ctx.entries[yc]], "hidden": [], "req": None, "title": (fr, en),
                         "icon": icon, "todo": gate["c_todo"], "tasks": [{"type": "checkmark"}], "rewards": [],
                         "flag": False, "dropped": 0})
        plan.new.append({"id": tid, "rid": trophy["rid"], "x": float(col), "y": float(row * 2 + 1), "shape": trophy["c_shape"],
                         "size": 1.0, "deps": [gid], "hidden": [], "req": None,
                         "title": (f"Terminé : {fr}", f"Done: {en}"), "icon": icon, "todo": trophy["c_todo"],
                         "tasks": [{"type": "checkmark"}], "rewards": [], "flag": False, "dropped": 0})
    plan.stats["imported"] = len(plan.new)
    ctx.reasons["hub de portes : portes et trophées non retenus"] += len(prog) - len(plan.new)
    return plan


# --------------------------------------------------------------------------
# Programme complet
# --------------------------------------------------------------------------

def era_pass(plans: dict, ychapters: dict, gates: dict) -> int:
    """Ajoute aux quêtes importées la dépendance vers la quête d'ère de tout objet d'une ère plus haute. Retourne le nombre d'ajouts."""
    chapters = {}
    for cid, yc in ychapters.items():
        chapters[cid] = {"quests": [dict(q) for q in yc.quests]}
    for cid, p in plans.items():
        if p.yc is None:
            chapters[cid] = {"quests": []}
        chapters[cid]["quests"] += [{"id": n["id"], "dependencies": n["deps"], "dependency_requirement": n["req"],
                                     "tasks": n["tasks"]} for n in p.new]
    added = 0
    for _ in range(30):
        eras = qe.quest_eras(chapters)
        changed = False
        for cid, p in sorted(plans.items()):
            for n in p.new:
                key = f"{cid}:{n['id']}"
                for t in n["tasks"]:
                    comps = gates.get(t.get("item")) if isinstance(t.get("item"), str) else None
                    if not comps:
                        continue
                    top = max(comps, key=comps.get)
                    if comps[top] > eras[key] and qe.ERA_QUEST[top] not in n["deps"]:
                        n["deps"].append(qe.ERA_QUEST[top])
                        added += 1
                        changed = True
        if not changed:
            return added
    raise RuntimeError("l'ajout des dépendances d'ère ne converge pas")


def a1_lines(a1: dict, rvii: dict, conv: dict) -> dict[str, list[dict]]:
    """Lignes de conversion par chapitre Ysora : {ysora: [{rvii, share, n_new}]}, ligne principale d'abord."""
    by_rvii: dict[str, list] = defaultdict(list)
    for row in a1["chapitres"]:
        if row.get("ysora"):
            by_rvii[row["rvii"]].append(row)
    out: dict[str, list] = defaultdict(list)
    for rname, rows in by_rvii.items():
        for row in rows:
            share = None
            if len(rows) > 1:
                default = next((r for r in rows if r.get("defaut")), None)
                routes = {ns: r["ysora"] for r in rows for ns in r.get("route_ns", [])}
                share = {}
                for rid, c in conv[rname].items():
                    tgt = routes.get(c["c_ns"]) if c["c_ns"] else None
                    share[rid] = (tgt or (default["ysora"] if default else None)) == row["ysora"]
            n_new = max(0, row["quetes_visees"] - (row["ysora_actuel"] if row.get("principal") else 0))
            if QUOTA_ALL:
                n_new = 10 ** 6
            out[row["ysora"]].append({"rvii": rname, "share": share, "n_new": n_new, "principal": bool(row.get("principal")),
                                      "order": list(rvii).index(rname)})
    for y in out:
        out[y].sort(key=lambda ln: (not ln["principal"], ln["order"]))
    return out


def run(rvii_dir: Path, a1_path: Path, a2_path: Path, src: Path, out: Path, mods: Path | None = None,
        chickens: dict | None = None, log=print) -> dict:
    """Convertit et écrit le brouillon. Retourne un compte rendu (lignes par chapitre, raisons, totaux)."""
    rvii = load_rvii(rvii_dir)
    a1 = json.loads(Path(a1_path).read_text(encoding="utf-8"))
    a2 = json.loads(Path(a2_path).read_text(encoding="utf-8"))["ids"]
    ych = load_ysora(src)
    exists = None
    if mods and Path(mods).exists():
        import quests_ids
        idx = quests_ids.index(Path(mods))
        exists = lambda i: quests_ids.exists(idx, i)  # noqa: E731
    elif mods:
        log(f"jars introuvables : {mods} (existence des modèles non vérifiée)")
    conv = Converter(a2, load_chickens() if chickens is None else chickens, exists)
    cv = {name: {q["rid"]: conv.quest(q, name, ch["meta"]["default_shape"]) for q in ch["quests"]}
          for name, ch in rvii.items()}
    ys_items = {k for yc in ych.values() for q in yc.quests for t in q.get("tasks", []) if (k := task_key(t))}
    targets = a1["cibles_ysora"]
    lines = a1_lines(a1, rvii, cv)

    entries = {cid: f"{cid}:{yc.entry()}" for cid, yc in ych.items()}
    for cid, ref in NEW_ENTRY.items():
        if cid not in targets:
            continue
        cc, qq = ref.split(":")
        if cc not in ych or qq not in {q["id"] for q in ych[cc].quests}:
            raise ValueError(f"quête d'entrée {ref} introuvable")
        entries[cid] = ref
    ctx = Ctx(rvii, cv, ys_items, ych, entries)
    for rname, quests in cv.items():     # chapitres RVII sans équivalent Ysora (mod absent ou propre à RVII)
        if not any(rname == ln["rvii"] for lns in lines.values() for ln in lns):
            ctx.reasons["chapitre RVII sans équivalent Ysora (mod absent ou propre à RVII)"] += len(quests)
    titles = {cid: (yc.data["title"]["fr"], yc.data["title"]["en"]) for cid, yc in ych.items()}
    vise = {cid: t["vise"] for cid, t in targets.items()}

    plans: dict[str, Plan] = {}
    new_meta = {}
    for ycid in sorted(targets):
        t = targets[ycid]
        if ycid == FEUILLE:
            continue
        if ycid in ych and not t["sources_rvii"]:
            continue
        if KEEP_MANUAL and ycid in ych and any(q.get("x") is not None for q in ych[ycid].quests):
            continue        # chapitre placé à la main (accueil, histoire) : recopié tel quel
        plan = convert_chapter(ycid, lines[ycid], ctx)
        if ycid not in ych:
            meta = rvii[t["sources_rvii"][0]]["meta"]
            icon = conv.item(item_ref(meta["icon"])[0]) or next(
                (n["tasks"][0]["item"] for n in plan.new if n["tasks"] and n["tasks"][0].get("item")), "minecraft:book")
            order = max((y.order for y in ych.values() if y.group == t["groupe"]), default=0) + 1 + len(new_meta)
            plan.meta = {"id": ycid, "group": t["groupe"], "icon": icon, "order": order,
                         "title": (meta["title"], meta["title"])}
            new_meta[ycid] = plan.meta
            titles[ycid] = plan.meta["title"]
            titles[ycid + ":icon"] = icon
        plans[ycid] = plan
    if FEUILLE in targets and not (KEEP_MANUAL and FEUILLE in ych):   # copie forte : feuille écrite à la main gardée
        plan = convert_feuille(ctx, a1, ych, vise, titles)
        plan.meta = {"id": FEUILLE, "group": targets[FEUILLE]["groupe"], "icon": "minecraft:map",
                     "order": 1 + max((y.order for y in ych.values() if y.group == targets[FEUILLE]["groupe"]), default=0),
                     "title": ("Feuille de route", "Roadmap")}
        plans[FEUILLE] = plan
    added = era_pass(plans, ych, qe.item_gates())

    # écriture
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    for rel in ("book.yaml",):
        shutil.copyfile(src / rel, out / rel)
    if (src / "reward_tables").is_dir():
        shutil.copytree(src / "reward_tables", out / "reward_tables")
    (out / "chapters").mkdir()
    rows = []
    for cid, yc in sorted(ych.items()):
        plan = plans.get(cid)
        if plan is None:        # chapitre sans source RVII : recopié, avec la disposition dense
            header = [f"layout: {AUTO_LAYOUT}" if KEEP_MANUAL and h.strip() == "layout: dense" else h for h in yc.header]
            at = next((i for i, ln in enumerate(header) if ln.startswith("order:")), len(header) - 1)
            if not KEEP_MANUAL:
                header.insert(at + 1, "layout: dense")
            elif not any(q.get("x") is not None for q in yc.quests) and not any(h.startswith("layout:") for h in header):
                header.insert(at + 1, f"layout: {AUTO_LAYOUT}")
            blocks = [b.lines for b in yc.blocks]
            (out / "chapters" / f"{cid}.yaml").write_bytes(join_blocks(header, blocks, yc.crlf))
            rows.append({"chapter": cid, "existing": len(yc.quests), "matched": 0, "imported": 0, "hidden": 0,
                         "vise": vise.get(cid, len(yc.quests)), "source": False})
            continue
        blocks = []
        for b in yc.blocks:
            e = plan.edits[b.id]
            blocks.append(edit_block(b.lines, e.get("x"), e.get("y"), e.get("shape"), e.get("size"), e["hidden"],
                                     e.get("deps")))
        blocks += [render_new_quest(n) for n in plan.new]
        header = [h for h in yc.header if not (KEEP_MANUAL and h.startswith("layout:"))]
        (out / "chapters" / f"{cid}.yaml").write_bytes(join_blocks(header, blocks, yc.crlf))
        rows.append({"chapter": cid, "existing": len(yc.quests), "matched": plan.stats["matched"],
                     "imported": len(plan.new), "hidden": plan.stats["hidden"], "vise": vise.get(cid, 0), "source": True})
    for cid, plan in sorted(plans.items()):
        if cid in ych:
            continue
        m = plan.meta
        header = [f"id: {m['id']}", f"group: {m['group']}", f"icon: {y_val(m['icon'])}", f"order: {m['order']}",
                  f"title: {y_text(*m['title'])}", f"subtitle: {y_text(*SUBTITLES.get(cid, m['title']))}", "quests:"]
        (out / "chapters" / f"{cid}.yaml").write_bytes(
            join_blocks(header, [render_new_quest(n) for n in plan.new], False))
        rows.append({"chapter": cid, "existing": 0, "matched": 0, "imported": len(plan.new), "hidden": plan.stats["hidden"],
                     "vise": vise.get(cid, 0), "source": True, "new": True})
    rows.sort(key=lambda r: r["chapter"])
    totals = {"quests": sum(r["existing"] + r["imported"] for r in rows), "vise": sum(r["vise"] for r in rows),
              "tasks_dropped": sum(p.stats["tasks_dropped"] for p in plans.values()),
              "rewards_dropped": sum(p.stats["rewards_dropped"] for p in plans.values()), "era_deps": added,
              "tasks_dropped_all": sum(c["c_dropped"] for ch in cv.values() for c in ch.values()),
              "tasks_all": sum(len(c["tasks"]) for ch in cv.values() for c in ch.values()),
              "matched": sum(r["matched"] for r in rows), "imported": sum(p.stats["imported"] for p in plans.values())}
    return {"rows": rows, "reasons": dict(ctx.reasons), "totals": totals, "rvii_quests": sum(len(c) for c in cv.values())}


SUBTITLES = {
    FEUILLE: ("Une porte par chapitre, un trophée quand il est terminé", "One gate per chapter, a trophy once it is done"),
    "mekanism": ("Machines et usines de Mekanism", "Mekanism machines and factories"),
    "draconic_evolution": ("L'énergie des dragons", "Draconic power"),
}


def format_report(rep: dict) -> str:
    head = ("chapitre", "existantes", "appariées", "importées", "total", "visé", "écart", "lignes masquées")
    lines = [(r["chapter"] + (" *" if r.get("new") else ""), str(r["existing"]), str(r["matched"]), str(r["imported"]),
              str(r["existing"] + r["imported"]), str(r["vise"]), f"{r['existing'] + r['imported'] - r['vise']:+d}",
              str(r["hidden"])) for r in rep["rows"]]
    tot = ("TOTAL", str(sum(r["existing"] for r in rep["rows"])), str(sum(r["matched"] for r in rep["rows"])),
           str(sum(r["imported"] for r in rep["rows"])), str(rep["totals"]["quests"]), str(rep["totals"]["vise"]),
           f"{rep['totals']['quests'] - rep['totals']['vise']:+d}", str(sum(r["hidden"] for r in rep["rows"])))
    widths = [max(len(head[i]), *(len(x[i]) for x in lines + [tot])) for i in range(len(head))]
    fmt = lambda row: "  ".join(v.ljust(widths[i]) if i == 0 else v.rjust(widths[i]) for i, v in enumerate(row))  # noqa: E731
    sep = "  ".join("-" * w for w in widths)
    out = [fmt(head), sep] + [fmt(x) for x in lines] + [sep, fmt(tot), "(* chapitre créé par la conversion)", ""]
    t = rep["totals"]
    out.append(f"quêtes RVII lues : {rep['rvii_quests']} = {t['matched']} appariées à une quête existante + {t['imported']} importées + "
               f"{sum(rep['reasons'].values())} non retenues")
    out.append(f"tâches RVII : {t['tasks_all']} lues, {t['tasks_dropped_all']} sans équivalent dans Ysora (retirées), "
               f"dont {t['tasks_dropped']} dans les quêtes retenues ; récompenses retirées des quêtes retenues : {t['rewards_dropped']} ; "
               f"dépendances d'ère ajoutées : {t['era_deps']}")
    out.append("quêtes RVII non retenues, par raison :")
    out += [f"  {n:5d}  {r}" for r, n in sorted(rep["reasons"].items(), key=lambda kv: (-kv[1], kv[0]))]
    return "\n".join(out)

def verify(out: Path, mods: Path | None = None) -> dict:
    """Contrôles du brouillon : chargeur du générateur (avec --allow-todo), lignes, ères, objets introuvables."""
    import quests
    import quests_ids
    book, errs = quests.load(out, True)
    res = {"errors": list(errs.items) if errs else [], "layout": None, "eras": [], "missing": [], "refs": 0, "todo": 0}
    if book is None or errs:
        return res
    rows = quests.layout_summary(book)
    res["layout"] = {k: sum(r[k] for r in rows) for k in ("quests", "lines", "hidden", "crossings", "through", "overlaps")}
    res["isolated"] = sum(1 for c in book.chapters for q in c["quests"]
                          if any(cc == c["id"] for cc, _ in q["dep_keys"])
                          and all((n, q["id"]) in c["layout"]["hidden"] for cc, n in q["dep_keys"] if cc == c["id"]))
    res["todo"] = sum(1 for c in book.chapters for q in c["quests"] if q.get("todo"))
    res["eras"] = qe.problems(out)
    if mods and Path(mods).exists():
        idx = quests_ids.index(Path(mods))
        for f in sorted((out / "chapters").glob("*.yaml")):
            d = yaml.safe_load(f.read_text(encoding="utf-8"))
            for q in d["quests"]:
                ids = [t["item"] for t in q["tasks"] if isinstance(t.get("item"), str)]
                ids += [r["item"] for r in q.get("rewards", []) if isinstance(r.get("item"), str)]
                if isinstance(q.get("icon"), str):
                    ids.append(q["icon"])
                for i in (i for i in ids if not i.startswith("#")):
                    res["refs"] += 1
                    if not quests_ids.exists(idx, i):
                        res["missing"].append(f"{d['id']}:{q['id']} {i}")
    return res


def format_verify(res: dict) -> str:
    out = [f"chargeur du générateur : {len(res['errors'])} erreur(s)"] + [f"  {e}" for e in res["errors"][:10]]
    if res["layout"]:
        lay = res["layout"]
        out.append(f"lignes : {lay['quests']} quêtes, {lay['lines']} tracées, {lay['hidden']} masquées, {lay['crossings']} croisement(s), "
                   f"{lay['through']} traversée(s), {lay['overlaps']} chevauchement(s) ; {res['isolated']} quête(s) sans aucune ligne tracée")
    out.append(f"quêtes à réécrire (todo_text) : {res['todo']}")
    out.append(f"ères : {len(res['eras'])} problème(s)")
    out.append(f"objets : {res['refs']} références vérifiées, {len(res['missing'])} introuvable(s)")
    out += [f"  MANQUANT {m}" for m in res["missing"][:20]]
    return "\n".join(out)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--rvii", type=Path, default=DEFAULT_RVII, help="dossier ftbquests/quests de Ragnamod VII (lecture seule)")
    ap.add_argument("--a1", type=Path, default=DEFAULT_A1)
    ap.add_argument("--a2", type=Path, default=DEFAULT_A2)
    ap.add_argument("--src", type=Path, default=DEFAULT_SRC)
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT)
    ap.add_argument("--mods", type=Path, default=None, help="dossier des jars (défaut : celui de quests_ids, s'il existe)")
    ap.add_argument("--copie-forte", action="store_true",
                    help="reprise totale des chapitres de mod RVII (quêtes, positions, dépendances, formes du thème), "
                         "chapitres manuels intacts, placement rows ailleurs")
    ap.add_argument("--check", action="store_true", help="vérifie le brouillon écrit (chargeur, lignes, ères, objets)")
    args = ap.parse_args(argv)
    if args.copie_forte:
        global QUOTA_ALL, ALLOW_COVERED, REWIRE, KEEP_MANUAL, THEME_SHAPES, ANCHORS_OUT, AUTO_LAYOUT
        QUOTA_ALL = ALLOW_COVERED = REWIRE = KEEP_MANUAL = THEME_SHAPES = ANCHORS_OUT = True
        AUTO_LAYOUT = "rows"
    sys.stdout.reconfigure(encoding="utf-8")
    mods = args.mods
    if mods is None:
        import quests_ids
        cand = quests_ids.mods_dir(None)
        mods = cand if cand.exists() else None
    rep = run(args.rvii, args.a1, args.a2, args.src, args.out, mods)
    print(format_report(rep))
    print(f"brouillon écrit dans {args.out}")
    if args.check:
        res = verify(args.out, mods)
        print(format_verify(res))
        bad = res["errors"] or res["eras"] or res["missing"] or (res["layout"] and any(
            res["layout"][k] for k in ("crossings", "through", "overlaps")))
        return 1 if bad else 0
    return 0


if __name__ == "__main__":
    sys.exit(main())
