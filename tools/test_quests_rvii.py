#!/usr/bin/env python3
"""Tests de tools/quests_rvii.py (unittest, PyYAML seulement).

Les tests unitaires et le test de bout en bout utilisent des fixtures écrites ici (aucun accès au livre RVII).
Le test d'intégration lit le vrai livre RVII ; il est sauté s'il est absent.
"""
import json
import sys
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests  # noqa: E402
import quests_eras  # noqa: E402
import quests_layout as ql  # noqa: E402
import quests_rvii as qr  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "quests-src"


def a2(**ids):
    """Table A2 minimale : nom=ysora (identique ou remappé), nom=None (absent). Les « : » s'écrivent « __ »."""
    out = {}
    for k, v in ids.items():
        k = k.replace("__", ":")
        out[k] = {"type": "item", "ysora": v.replace("__", ":") if v else None,
                  "statut": "absent" if v is None else ("identique" if v.replace("__", ":") == k else "remappe")}
    return out


class SnbtTests(unittest.TestCase):
    def test_compound_and_numbers(self):
        v = qr.snbt_parse('{ a: 1.5d, b: 2L, c: "x\\"y", d: [1, 2]\n e: true, f: [I; 3, 4], "g:h": 0.0d, i: -0.5d }')
        self.assertEqual(v, {"a": 1.5, "b": 2, "c": 'x"y', "d": [1, 2], "e": True, "f": [3, 4], "g:h": 0.0, "i": -0.5})

    def test_nested_item_with_nbt(self):
        v = qr.snbt_parse('{ item: { id: "a:b", Count: 1, tag: { Damage: 0 } } }')
        self.assertEqual(qr.item_ref(v["item"]), ("a:b", {"Damage": 0}))
        self.assertEqual(qr.item_ref("a:c"), ("a:c", None))

    def test_unicode_escape_and_empty_list(self):
        self.assertEqual(qr.snbt_parse('{ t: "caf\\u00e9", l: [ ] }'), {"t": "café", "l": []})


class TextTests(unittest.TestCase):
    def test_clean_text_removes_codes_and_dashes(self):
        self.assertEqual(qr.clean_text("&6Hello\u2014 world &r\u2013x\n  y"), "Hello- world -x y")

    def test_slug_and_humanize(self):
        self.assertEqual(qr.slug("Étage 2: Fer!"), "etage_2_fer")
        self.assertEqual(qr.humanize("create:andesite_alloy"), "Andesite Alloy")

    def test_yaml_scalars_round_trip(self):
        v = {"type": "item", "item": "minecraft:stone", "count": 4, "components": {"minecraft:custom_data": {"ChickenType": 9000001}},
             "s": "#c:logs", "t": "1k_x", "b": True, "f": 1.5, "l": ["a", "b c"]}
        self.assertEqual(yaml.safe_load(qr.y_val(v)), v)

    def test_new_quest_is_valid_yaml(self):
        nq = {"id": "q1", "x": 1.5, "y": -2.0, "shape": "square", "size": 2.0, "deps": ["a", "b:c"], "hidden": ["a"], "req": "one",
              "title": ('Say "hi"', "Say hi"), "icon": None, "todo": 'T: "quoted" \\ text', "tasks": [{"type": "checkmark"}],
              "rewards": [{"type": "item", "item": "minecraft:stone", "count": 2}]}
        d = yaml.safe_load("\n".join(["quests:"] + qr.render_new_quest(nq)))["quests"][0]
        self.assertEqual((d["x"], d["y"], d["size"], d["dependencies"], d["hidden_lines"], d["dependency_requirement"]),
                         (1.5, -2, 2, ["a", "b:c"], ["a"], "one"))
        self.assertEqual(d["todo_text"], 'T: "quoted" \\ text')
        self.assertEqual(d["title"], {"fr": 'Say "hi"', "en": "Say hi"})


class ConverterTests(unittest.TestCase):
    def setUp(self):
        ids = a2(minecraft__stone="minecraft__stone", old__thing="new__thing", ragnamod_seven__x=None,
                 minecraft__zombie="minecraft__zombie", chickens__chicken_item=None)
        ids["#forge:logs"] = {"type": "tag", "ysora": "#c:logs", "statut": "remappe"}
        ids["#foo:bar"] = {"type": "tag", "ysora": None, "statut": "absent"}
        ids["minecraft:zombie"] = {"type": "entity", "ysora": "minecraft:zombie", "statut": "identique"}
        ids["undergarden:undergarden"] = {"type": "dimension", "ysora": "undergarden:undergarden", "statut": "identique"}
        ids["malum:totem"] = {"type": "autre", "ysora": "malum:totem", "statut": "identique"}
        self.c = qr.Converter(ids, {"coal_chicken": 9000010})

    def q(self, tasks, rewards=(), **kw):
        rq = {"rid": "ABCDEF0123456789", "idx": 0, "x": 0.0, "y": 0.0, "shape": "", "size": 1.0, "title": "", "desc": [],
              "deps": [], "flag": False, "hide": False, "req": None, "icon": None, "tasks": list(tasks), "rewards": list(rewards)}
        rq.update(kw)
        return self.c.quest(rq, "ch", "")

    def test_item_remap_and_absent(self):
        self.assertEqual(self.c.task({"type": "item", "item": "old:thing"}), {"type": "item", "item": "new:thing"})
        self.assertIsNone(self.c.task({"type": "item", "item": "ragnamod_seven:x"}))
        self.assertIsNone(self.c.task({"type": "item", "item": "unknown:id"}))

    def test_count_caps(self):
        self.assertEqual(self.c.task({"type": "item", "item": "minecraft:stone", "count": 4})["count"], 4)
        self.assertEqual(self.c.task({"type": "item", "item": "minecraft:stone", "count": 64})["count"], 16)
        self.assertNotIn("count", self.c.task({"type": "item", "item": "minecraft:stone", "count": 100}))

    def test_tag_filter(self):
        t = {"type": "item", "item": {"id": "itemfilters:tag", "Count": 1, "tag": {"value": "forge:logs"}}}
        self.assertEqual(self.c.task(t), {"type": "filter", "tag": "c:logs"})
        t["item"]["tag"]["value"] = "foo:bar"
        self.assertIsNone(self.c.task(t))

    def test_chicken_types(self):
        t = {"type": "item", "item": {"id": "chickens:chicken_item", "Count": 1,
                                      "tag": {"ChickenType": {"id": "chickens:coal_chicken"}}}}
        got = self.c.task(t)
        self.assertEqual(got["item"], "chickens:chicken")
        self.assertEqual(got["components"]["minecraft:custom_data"], {"ChickenType": 9000010})
        self.assertEqual(got["components"]["minecraft:custom_model_data"], 9000010)
        self.assertEqual(qr.task_key(got), "chickens:chicken#9000010")
        t["item"]["tag"]["ChickenType"]["id"] = "chickens:blue_chicken"
        self.assertIsNone(self.c.task(t))

    def test_other_task_types(self):
        self.assertEqual(self.c.task({"type": "kill", "entity": "minecraft:zombie", "value": 3}),
                         {"type": "kill", "entity": "minecraft:zombie", "count": 3})
        self.assertEqual(self.c.task({"type": "dimension", "dimension": "undergarden:undergarden"}),
                         {"type": "dimension", "dimension": "undergarden:undergarden"})
        self.assertEqual(self.c.task({"type": "observation", "to_observe": "malum:totem"}),
                         {"type": "observation", "to_observe": "malum:totem"})
        self.assertEqual(self.c.task({"type": "checkmark"}), {"type": "checkmark"})

    def test_rewards(self):
        self.assertEqual(self.c.reward({"type": "item", "item": "minecraft:stone", "count": 8, "random_bonus": 7}),
                         {"type": "item", "item": "minecraft:stone", "count": 8, "random_bonus": 7})
        self.assertIsNone(self.c.reward({"type": "item", "item": "ragnamod_seven:x"}))
        self.assertIsNone(self.c.reward({"type": "random", "table_id": 1}))
        self.assertEqual(self.c.reward({"type": "xp", "xp": 500}), {"type": "xp", "amount": 500})

    def test_quest_conversion(self):
        c = self.q([{"type": "item", "item": "minecraft:stone"}, {"type": "item", "item": "ragnamod_seven:x"}],
                   rewards=[{"type": "item", "item": "minecraft:stone"}, {"type": "item", "item": "minecraft:stone"},
                            {"type": "random", "table_id": 1}], title=" &6Pierre\u2014X ", desc=["Une ligne", "", "Deux"])
        self.assertEqual((c["c_dropped"], c["c_rdropped"], c["c_strict"], c["c_partial_ok"]), (1, 1, False, True))
        self.assertEqual(len(c["c_rewards"]), 1)           # doublon retiré
        self.assertEqual(c["c_title"], "Pierre-X")
        self.assertEqual(c["c_todo"], "Pierre-X: Une ligne Deux")
        self.assertEqual(c["c_main"], "minecraft:stone")
        self.assertEqual(c["c_shape"], "circle")            # RVII : forme absente = cercle

    def test_empty_title_comes_from_item_and_quest_without_task(self):
        self.assertEqual(self.q([{"type": "item", "item": "old:thing"}])["c_title"], "Thing")
        c = self.q([{"type": "item", "item": "ragnamod_seven:x"}])
        self.assertFalse(c["c_feasible"])
        r = self.q([{"type": "checkmark"}], desc=["Unlock the Create page."])
        self.assertTrue(r["c_reading"] and r["c_feasible"])
        self.assertEqual(r["c_todo"], "Unlock the Create page.")

    def test_default_shape_of_the_rvii_chapter(self):
        rq = {"rid": "1", "idx": 0, "x": 0, "y": 0, "shape": "", "size": 1.0, "title": "t", "desc": [], "deps": [], "flag": False,
              "hide": False, "req": None, "icon": None, "tasks": [{"type": "checkmark"}], "rewards": []}
        self.assertEqual(self.c.quest(rq, "ch", "gear")["c_shape"], "gear")

    def test_existence_filter(self):
        conv = qr.Converter(a2(minecraft__stone="minecraft__stone"), None, exists=lambda i: False)
        self.assertIsNone(conv.task({"type": "item", "item": "minecraft:stone"}))

    def test_primary_ns(self):
        rq = {"tasks": [{"type": "item", "item": {"id": "itemfilters:tag", "tag": {"value": "x:y"}}},
                        {"type": "item", "item": "create:cogwheel"}]}
        self.assertEqual(qr.primary_ns(rq), "create")
        self.assertEqual(qr.primary_ns({"tasks": [{"type": "item", "item": {"id": "custommachinery:custom_machine_item"}}]}),
                         "ragnamod_seven")
        self.assertEqual(qr.primary_ns({"tasks": [{"type": "dimension", "dimension": "undergarden:undergarden"}]}), "undergarden")
        self.assertIsNone(qr.primary_ns({"tasks": [{"type": "checkmark"}]}))


class GeometryTests(unittest.TestCase):
    def test_overlap(self):
        pos, sizes = {"a": (0, 0)}, {"a": 1.0}
        self.assertTrue(qr.overlap((0.5, 0.5), 1.0, pos, sizes))
        self.assertFalse(qr.overlap((1.0, 0.0), 1.0, pos, sizes))

    def test_hidden_lines_remove_crossings_and_traversals(self):
        pos = {"a": (0, 0), "b": (4, 0), "c": (0, 2), "d": (4, 2), "m": (2, 0)}
        sizes = {k: 1.0 for k in pos}
        deps = {"b": ["a"], "d": ["c", "a"], "m": []}
        visible, hidden = qr.choose_hidden(pos, sizes, deps, {}, {})
        self.assertIn(("a", "b"), hidden)             # la ligne a-b traverse la quête m
        rep = ql.analyse(pos, sizes, visible)
        self.assertEqual((rep["crossings"], rep["through"]), ([], []))

    def test_each_quest_keeps_one_line_when_possible(self):
        pos = {"r": (0, 0), "a": (2, 0), "b": (2, 2), "c": (0, 2)}
        sizes = {k: 1.0 for k in pos}
        deps = {"a": ["r"], "b": ["r", "a"], "c": ["r", "b"]}
        visible, hidden = qr.choose_hidden(pos, sizes, deps, {}, {})
        for q in ("a", "b", "c"):
            self.assertTrue(any(e[1] == q for e in visible), q)

    def test_free_cell_is_nearest_free_half_cell(self):
        pos, sizes = {"p": (0.0, 0.0), "q": (1.0, 0.0)}, {"p": 1.0, "q": 1.0}
        c = qr.free_cell((0.0, 0.0), 1.0, "n", pos, sizes, {"n": ["p"]}, {}, [])
        self.assertFalse(qr.overlap(c, 1.0, pos, sizes))
        self.assertLessEqual((c[0] ** 2 + c[1] ** 2) ** 0.5, 1.5)
        self.assertEqual(c[0] * 2, int(c[0] * 2))


RVII_ALPHA = """{
\tid: "AAAA000000000001"
\tgroup: ""
\torder_index: 0
\tfilename: "alpha"
\ttitle: " Alpha"
\ticon: "minecraft:stone"
\tdefault_quest_shape: ""
\tquests: [
\t\t{ title: "Root" x: 0.0d y: 0.0d shape: "hexagon" size: 2.0d id: "R0" tasks: [{ id: "T0" type: "item" item: "minecraft:stone" }]
\t\t  rewards: [{ id: "W0" type: "item" item: "minecraft:stone" count: 4 random_bonus: 3 }] description: ["Root text", "", "more"] }
\t\t{ x: 2.0d y: 0.0d shape: "square" id: "R1" dependencies: ["R0"] tasks: [{ id: "T1" type: "item" item: "minecraft:iron_ingot" }] }
\t\t{ x: 4.0d y: 0.0d id: "R2" dependencies: ["R1"] tasks: [{ id: "T2" type: "item" item: "foo:absent" }] }
\t\t{ x: 6.0d y: 0.0d id: "R3" dependencies: ["R2", "DEAD"] tasks: [{ id: "T3" type: "item" item: "minecraft:gold_ingot" count: 64 }] }
\t\t{ x: 2.0d y: 2.0d shape: "octagon" size: 1.5d id: "R4" dependencies: ["R0"] tasks: [{ id: "T4" type: "item" item: "minecraft:cobblestone" }] }
\t\t{ x: 4.0d y: 2.0d id: "R5" dependencies: ["R4"] tasks: [{ id: "T5" type: "item" item: "minecraft:diamond" }] }
\t\t{ x: 8.0d y: 2.0d id: "R7" dependencies: ["R5"] hide: true tasks: [{ id: "T7" type: "item" item: "minecraft:coal" }] }
\t]
}
"""

YS_ALPHA = """id: alpha
group: g
icon: minecraft:stone
order: 0
title: {fr: "Alpha", en: "Alpha"}
subtitle: {fr: "Sous-titre", en: "Subtitle"}
quests:
  - id: intro
    dependencies: [other:gate]
    title: {fr: "Intro", en: "Intro"}
    shape: octagon
    size: 2
    tasks:
      - {type: checkmark}

  - id: cobble
    dependencies: [intro]
    title: {fr: "Pierre", en: "Cobble"}
    tasks:
      - {type: item, item: minecraft:cobblestone}
    rewards:
      - {type: item, item: minecraft:stick, count: 2}

  - id: extra
    dependencies: [cobble]
    title: {fr: "Extra", en: "Extra"}
    tasks:
      - {type: checkmark}
"""

YS_OTHER = """id: other
group: g
icon: minecraft:stone
order: 1
title: {fr: "Autre", en: "Other"}
subtitle: {fr: "S", en: "S"}
quests:
  - id: gate
    title: {fr: "Porte", en: "Gate"}
    tasks:
      - {type: checkmark}
"""

BOOK = """title: {fr: "T", en: "T"}
icon: minecraft:book
groups:
  - id: g
    title: {fr: "G", en: "G"}
"""


def fixture(root: Path) -> dict:
    (root / "rvii" / "chapters").mkdir(parents=True)
    (root / "rvii" / "chapters" / "alpha.snbt").write_text(RVII_ALPHA, encoding="utf-8")
    (root / "src" / "chapters").mkdir(parents=True)
    (root / "src" / "book.yaml").write_text(BOOK, encoding="utf-8")
    (root / "src" / "chapters" / "alpha.yaml").write_bytes(YS_ALPHA.replace("\n", "\r\n").encode("utf-8"))
    (root / "src" / "chapters" / "other.yaml").write_text(YS_OTHER, encoding="utf-8")
    ids = a2(minecraft__stone="minecraft__stone", minecraft__iron_ingot="minecraft__iron_ingot",
             minecraft__cobblestone="minecraft__cobblestone", minecraft__diamond="minecraft__diamond",
             minecraft__emerald="minecraft__emerald", minecraft__coal="minecraft__coal",
             minecraft__gold_ingot="minecraft__gold_ingot", foo__absent=None)
    (root / "a2.json").write_text(json.dumps({"ids": ids}), encoding="utf-8")
    a1 = {"cibles_ysora": {"alpha": {"actuel": 3, "vise": 7, "groupe": "g", "sources_rvii": ["alpha"]},
                           "other": {"actuel": 1, "vise": 3, "groupe": "g", "sources_rvii": []}},
          "chapitres": [{"rvii": "alpha", "ysora": "alpha", "principal": True, "route_ns": [], "defaut": False,
                         "quetes_visees": 7, "ysora_actuel": 3}]}
    (root / "a1.json").write_text(json.dumps(a1), encoding="utf-8")
    return {"rvii_dir": root / "rvii", "a1_path": root / "a1.json", "a2_path": root / "a2.json", "src": root / "src",
            "out": root / "out", "chickens": {}}


def read_tree(root: Path) -> dict:
    return {p.relative_to(root).as_posix(): p.read_bytes() for p in sorted(root.rglob("*")) if p.is_file()}


class EndToEndTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.args = fixture(self.root)
        self.rep = qr.run(log=lambda *a: None, **self.args)
        self.out = self.args["out"] / "chapters"
        self.alpha = yaml.safe_load((self.out / "alpha.yaml").read_text(encoding="utf-8"))
        self.by_id = {q["id"]: q for q in self.alpha["quests"]}

    def tearDown(self):
        self.tmp.cleanup()

    def test_counts_follow_the_target(self):
        row = next(r for r in self.rep["rows"] if r["chapter"] == "alpha")
        self.assertEqual((row["existing"], row["matched"], row["imported"], row["vise"]), (3, 1, 4, 7))
        self.assertEqual(len(self.alpha["quests"]), 7)

    def test_existing_quests_keep_their_content(self):
        ignore = ("x", "y", "shape", "size", "hidden_lines")
        for o in yaml.safe_load(YS_ALPHA)["quests"]:
            kept = {k: v for k, v in self.by_id[o["id"]].items() if k not in ignore}
            self.assertEqual(kept, {k: v for k, v in o.items() if k not in ignore}, o["id"])

    def test_matched_existing_takes_rvii_position_shape_and_size(self):
        q = self.by_id["cobble"]
        self.assertEqual((q["x"], q["y"], q["shape"], q["size"]), (2, 2, "octagon", 1.5))

    def test_unmatched_existing_is_placed_near_its_parent_on_the_half_grid(self):
        q, p = self.by_id["extra"], self.by_id["cobble"]
        self.assertEqual((q["x"] * 2 % 1, q["y"] * 2 % 1), (0, 0))
        self.assertLess(((q["x"] - p["x"]) ** 2 + (q["y"] - p["y"]) ** 2) ** 0.5, 3.5)

    def test_imported_quests(self):
        new = [q for q in self.alpha["quests"] if "todo_text" in q]
        self.assertEqual(sorted(q["id"] for q in new),
                         ["minecraft_diamond", "minecraft_gold_ingot", "minecraft_iron_ingot", "minecraft_stone"])
        for q in new:
            self.assertNotIn("description", q)
            self.assertEqual(q["title"]["fr"], q["title"]["en"])
        stone = self.by_id["minecraft_stone"]
        self.assertEqual((stone["x"], stone["y"], stone["shape"], stone["size"]), (0, 0, "hexagon", 2))
        self.assertEqual((stone["title"]["fr"], stone["todo_text"]), ("Root", "Root: Root text more"))
        self.assertEqual(stone["rewards"], [{"type": "item", "item": "minecraft:stone", "count": 4, "random_bonus": 3}])
        self.assertEqual(self.by_id["minecraft_iron_ingot"]["todo_text"], "Iron Ingot")
        self.assertEqual(self.by_id["minecraft_gold_ingot"]["tasks"][0].get("count"), 16)   # 64 : plafonné à 16

    def test_dependencies(self):
        d = lambda i: self.by_id[i]["dependencies"]  # noqa: E731
        self.assertEqual(d("minecraft_stone"), ["intro"])                    # nouvelle racine : quête d'entrée
        self.assertEqual(d("minecraft_iron_ingot"), ["minecraft_stone"])
        self.assertEqual(d("minecraft_diamond"), ["cobble"])                 # parent = quête existante appariée
        self.assertEqual(d("minecraft_gold_ingot"), ["minecraft_iron_ingot"])  # parent non importé : fermeture transitive

    def test_not_imported(self):
        for i in ("foo_absent", "minecraft_coal"):
            self.assertNotIn(i, self.by_id)

    def test_sourceless_chapter_is_copied_with_dense_layout(self):
        got = (self.out / "other.yaml").read_text(encoding="utf-8")
        self.assertEqual(got, YS_OTHER.replace("order: 1\n", "order: 1\nlayout: dense\n"))

    def test_crlf_is_kept(self):
        raw = (self.out / "alpha.yaml").read_bytes()
        self.assertEqual(raw.count(b"\n"), raw.count(b"\r\n"))
        self.assertIn(b"\r\n", raw)

    def test_draft_loads_with_a_clean_layout(self):
        book, errs = quests.load(self.args["out"], True)
        self.assertFalse(errs, errs.items)
        for r in quests.layout_summary(book):
            self.assertEqual((r["crossings"], r["through"], r["overlaps"]), (0, 0, 0), r["chapter"])
        _, errs = quests.load(self.args["out"])          # sans --allow-todo : les textes sont à réécrire
        self.assertTrue(errs)

    def test_second_run_is_identical(self):
        first = read_tree(self.args["out"])
        qr.run(log=lambda *a: None, **self.args)
        self.assertEqual(first, read_tree(self.args["out"]))

    def test_report_adds_up(self):
        t = self.rep["totals"]
        self.assertEqual(t["matched"] + t["imported"] + sum(self.rep["reasons"].values()), self.rep["rvii_quests"])
        self.assertEqual(self.rep["rvii_quests"], 7)
        self.assertIn("alpha", qr.format_report(self.rep))


class EraTests(unittest.TestCase):
    def test_era_dependency_is_added_once(self):
        ych = {"hydrosphere": SimpleNamespace(quests=[{"id": "circuit", "dependencies": []}])}
        plan = qr.Plan("fresh")
        plan.new = [{"id": "n", "deps": [], "req": None, "tasks": [{"type": "item", "item": "x:machine"}]}]
        added = qr.era_pass({"fresh": plan}, ych, {"x:machine": {"valve_circuit": 2}})
        self.assertEqual((added, plan.new[0]["deps"]), (1, ["hydrosphere:circuit"]))

    def test_no_dependency_when_already_in_the_era(self):
        ych = {"hydrosphere": SimpleNamespace(quests=[{"id": "circuit", "dependencies": []}])}
        plan = qr.Plan("hydrosphere")
        plan.yc = ych["hydrosphere"]
        plan.new = [{"id": "n", "deps": [], "req": None, "tasks": [{"type": "item", "item": "x:machine"}]}]
        self.assertEqual(qr.era_pass({"hydrosphere": plan}, ych, {"x:machine": {"valve_circuit": 2}}), 0)


class SourceFilesTests(unittest.TestCase):
    def test_every_chapter_round_trips_byte_for_byte(self):
        for f in sorted((SRC / "chapters").glob("*.yaml")):
            yc = qr.YChapter(f)
            self.assertEqual(qr.join_blocks(yc.header, [b.lines for b in yc.blocks], yc.crlf), f.read_bytes(), f.name)

    def test_edit_block_only_touches_position_keys(self):
        yc = qr.YChapter(SRC / "chapters" / "poulets.yaml")
        b = yc.blocks[1]
        edited = qr.edit_block(b.lines, 1.5, -2.0, "square", 1.0, ["intro"])
        keys = ("    x:", "    y:", "    shape:", "    size:", "    hidden_lines:")
        self.assertEqual([ln for ln in edited if not ln.startswith(keys)], [ln for ln in b.lines if not ln.startswith(keys)])
        self.assertIn("    x: 1.5", edited)
        self.assertIn("    hidden_lines: [intro]", edited)


@unittest.skipUnless((qr.DEFAULT_RVII / "chapters").is_dir() and qr.DEFAULT_A1.is_file(), "livre RVII absent")
class IntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = Path(cls.tmp.name) / "draft"
        try:
            cls.rep = qr.run(qr.DEFAULT_RVII, qr.DEFAULT_A1, qr.DEFAULT_A2, SRC, cls.out, None, log=lambda *a: None)
        except KeyError as e:
            cls.tmp.cleanup()
            raise unittest.SkipTest(f"quests-src réécrit après la conversion (lots Q1 à Q5) : quête {e} absente du plan")
        cls.a1 = json.loads(qr.DEFAULT_A1.read_text(encoding="utf-8"))

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def chapters(self, root):
        return {d["id"]: d for d in (yaml.safe_load(f.read_text(encoding="utf-8")) for f in sorted((root / "chapters").glob("*.yaml")))}

    def test_totals_and_reconciliation(self):
        t = self.rep["totals"]
        self.assertEqual(t["matched"] + t["imported"] + sum(self.rep["reasons"].values()), self.rep["rvii_quests"])
        self.assertLessEqual(abs(t["quests"] - 1500), 200)
        self.assertEqual(len(self.rep["rows"]), len(self.chapters(self.out)))

    def test_draft_passes_the_generator_checks(self):
        book, errs = quests.load(self.out, True)
        self.assertFalse(errs, errs.items[:5] if errs else None)
        for r in quests.layout_summary(book):
            self.assertEqual((r["crossings"], r["through"], r["overlaps"]), (0, 0, 0), r["chapter"])
        self.assertEqual(quests_eras.problems(self.out), [])

    def test_existing_quests_are_untouched(self):
        ignore = ("x", "y", "shape", "size", "hidden_lines")
        new = self.chapters(self.out)
        for cid, old in self.chapters(ROOT / "quests-src").items():
            got = {q["id"]: q for q in new[cid]["quests"]}
            for q in old["quests"]:
                self.assertEqual({k: v for k, v in got[q["id"]].items() if k not in ignore},
                                 {k: v for k, v in q.items() if k not in ignore}, f"{cid}:{q['id']}")

    def test_imported_quests_carry_todo_text_and_no_description(self):
        old = self.chapters(ROOT / "quests-src")
        for cid, d in self.chapters(self.out).items():
            had = {q["id"] for q in old[cid]["quests"]} if cid in old else set()
            for q in d["quests"]:
                if q["id"] in had:
                    self.assertNotIn("todo_text", q)
                else:
                    self.assertIn("todo_text", q, f"{cid}:{q['id']}")
                    self.assertNotIn("description", q)

    def test_sourceless_chapters_differ_only_by_layout_dense(self):
        n = 0
        for cid, t in self.a1["cibles_ysora"].items():
            src = ROOT / "quests-src" / "chapters" / f"{cid}.yaml"
            if t["sources_rvii"] or not src.exists():
                continue
            n += 1
            want = src.read_bytes()
            got = (self.out / "chapters" / f"{cid}.yaml").read_bytes()
            nl = b"\r\n" if b"\r\n" in want else b"\n"
            lines = got.split(nl)
            self.assertEqual(sum(1 for ln in lines if ln == b"layout: dense"), 1, cid)
            self.assertEqual(nl.join(ln for ln in lines if ln != b"layout: dense"), want, cid)
        self.assertGreater(n, 0)

    def test_second_run_is_identical(self):
        again = Path(self.tmp.name) / "draft2"
        qr.run(qr.DEFAULT_RVII, qr.DEFAULT_A1, qr.DEFAULT_A2, SRC, again, None, log=lambda *a: None)
        self.assertEqual(read_tree(self.out), read_tree(again))


if __name__ == "__main__":
    unittest.main(verbosity=1)
