#!/usr/bin/env python3
"""Tests for tools/quests.py (unittest, PyYAML only)."""
import sys
import tempfile
import unittest
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests  # noqa: E402


def T(fr, en):
    return {"fr": fr, "en": en}


def quest(qid, **kw):
    q = {"id": qid, "title": T(qid, qid), "tasks": [{"type": "checkmark"}]}
    q.update(kw)
    return q


def chapter(cid="c1", quests_=None, **kw):
    c = {"id": cid, "group": "g", "title": T("Titre", "Title"),
         "quests": quests_ if quests_ is not None else [quest("a")]}
    c.update(kw)
    return c


BOOK = {"title": T("Livre", "Book"), "icon": "minecraft:book",
        "groups": [{"id": "g", "title": T("Groupe", "Group")}]}


class Src:
    """Temporary quests-src tree."""

    def __init__(self, chapters, book=None, tables=None):
        self._tmp = tempfile.TemporaryDirectory()
        self.path = Path(self._tmp.name)
        (self.path / "chapters").mkdir()
        self.dump("book.yaml", book or BOOK)
        if tables is not None:
            self.dump("reward_tables.yaml", tables)
        for c in chapters:
            self.dump(f"chapters/{c['id']}.yaml", c)

    def dump(self, rel, data):
        with open(self.path / rel, "w", encoding="utf-8") as f:
            yaml.safe_dump(data, f, allow_unicode=True)

    def close(self):
        self._tmp.cleanup()


class QuestTests(unittest.TestCase):
    def load(self, chapters, **kw):
        s = Src(chapters, **kw)
        self.addCleanup(s.close)
        return quests.load(s.path)

    def assertError(self, chapters, needle, **kw):
        _, errs = self.load(chapters, **kw)
        self.assertTrue(any(needle in e for e in errs.items), f"{needle!r} not in {errs.items}")
        return errs.items

    # --- valid input -----------------------------------------------------
    def test_valid_minimal(self):
        book, errs = self.load([chapter()])
        self.assertFalse(errs, errs.items)
        files = quests.generate(book)
        for f in ("data.snbt", "chapter_groups.snbt", "chapters/c1.snbt",
                  "lang/en_us.snbt", "lang/fr_fr.snbt"):
            self.assertIn(f, files)

    def test_repeatable_and_tag_item(self):
        q = quest("a", repeatable=True,
                  tasks=[{"type": "item", "item": "#c:ingots/steel", "count": 32}])
        book, errs = self.load([chapter(quests_=[q])])
        self.assertFalse(errs, errs.items)
        snbt = quests.generate(book)["chapters/c1.snbt"]
        self.assertIn("can_repeat: true", snbt)
        self.assertIn("ftbfiltersystem:smart_filter", snbt)
        self.assertIn("item_tag(c:ingots/steel)", snbt)

    # --- blocking checks -------------------------------------------------
    def test_duplicate_quest_id(self):
        errs = self.assertError([chapter(quests_=[quest("a"), quest("a")])], "duplicate quest id")
        self.assertIn("quest 'a'", errs[0])

    def test_duplicate_chapter_id(self):
        s = Src([chapter("c1")])
        self.addCleanup(s.close)
        s.dump("chapters/other.yaml", chapter("c1"))
        _, errs = quests.load(s.path)
        self.assertTrue(any("duplicate chapter id" in e for e in errs.items), errs.items)

    def test_unknown_dependency(self):
        self.assertError([chapter(quests_=[quest("a", dependencies=["nope"])])], "unknown dependency 'nope'")

    def test_unknown_cross_chapter_dependency(self):
        self.assertError([chapter(quests_=[quest("a", dependencies=["zz:a"])])], "unknown dependency 'zz:a'")

    def test_cycle(self):
        qs = [quest("a", dependencies=["b"]), quest("b", dependencies=["c"]), quest("c", dependencies=["a"])]
        self.assertError([chapter(quests_=qs)], "cycle")

    def test_cycle_across_chapters(self):
        c1 = chapter("c1", [quest("a", dependencies=["c2:b"])])
        c2 = chapter("c2", [quest("b", dependencies=["c1:a"])])
        self.assertError([c1, c2], "cycle")

    def test_missing_language(self):
        q = quest("a", title={"fr": "Seulement"})
        self.assertError([chapter(quests_=[q])], "missing text 'title' in language 'en'")

    def test_missing_description_language(self):
        q = quest("a", description={"fr": ["x"], "en": []})
        self.assertError([chapter(quests_=[q])], "missing text 'description' in language 'en'")

    def test_missing_title(self):
        q = quest("a")
        del q["title"]
        self.assertError([chapter(quests_=[q])], "missing text 'title'")

    def test_unknown_task_type(self):
        q = quest("a", tasks=[{"type": "teleport"}])
        self.assertError([chapter(quests_=[q])], "unknown task type 'teleport'")

    def test_unknown_reward_type(self):
        q = quest("a", rewards=[{"type": "gold"}])
        self.assertError([chapter(quests_=[q])], "unknown reward type 'gold'")

    def test_missing_required_field(self):
        q = quest("a", tasks=[{"type": "item"}])
        self.assertError([chapter(quests_=[q])], "missing required field 'item'")

    def test_unknown_field(self):
        q = quest("a", colour="red")
        self.assertError([chapter(quests_=[q])], "unknown field 'colour'")

    def test_bad_item_id(self):
        q = quest("a", tasks=[{"type": "item", "item": "Not An Id"}])
        self.assertError([chapter(quests_=[q])], "resource id")

    def test_unknown_reward_table(self):
        q = quest("a", rewards=[{"type": "loot", "reward_table": "ghost"}])
        self.assertError([chapter(quests_=[q])], "unknown reward_table")

    def test_dash_forbidden(self):
        q = quest("a", title=T("Un " + chr(0x2014) + " tiret", "Title"))
        self.assertError([chapter(quests_=[q])], "dash")

    def test_missing_group(self):
        self.assertError([chapter(group="zzz")], "unknown or missing group")

    def test_x_without_y(self):
        self.assertError([chapter(quests_=[quest("a", x=1)])], "both 'x' and 'y'")

    # --- ids -------------------------------------------------------------
    def test_ids_deterministic_and_well_formed(self):
        a = quests.stable_id("prologue:reveil")
        self.assertEqual(a, quests.stable_id("prologue:reveil"))
        self.assertNotEqual(a, quests.stable_id("prologue:reveil:task:0"))
        self.assertRegex(quests.hex_id(a), r"^[0-9A-F]{16}$")

    def test_ids_stable_when_other_quests_change(self):
        b1, _ = self.load([chapter(quests_=[quest("a"), quest("b")])])
        b2, _ = self.load([chapter(quests_=[quest("z"), quest("b"), quest("a", tasks=[{"type": "checkmark"}] * 2)])])
        i1, i2 = quests.assign_ids(b1), quests.assign_ids(b2)
        self.assertEqual(i1["c1:a"], i2["c1:a"])
        self.assertEqual(i1["c1:b"], i2["c1:b"])

    def test_generation_is_reproducible(self):
        b, _ = self.load([chapter(quests_=[quest("a"), quest("b", dependencies=["a"])])])
        self.assertEqual(quests.generate(b), quests.generate(b))

    def test_collision_detected(self):
        orig = quests.stable_id
        quests.stable_id = lambda p: 42
        try:
            self.assertError([chapter(quests_=[quest("a"), quest("b")])], "id collision")
        finally:
            quests.stable_id = orig

    # --- output ----------------------------------------------------------
    def test_lang_and_references(self):
        qs = [quest("a", subtitle=T("Sous", "Sub"), description=T(["p1", "", "p2"], ["q1", "", "q2"])),
              quest("b", dependencies=["a"], dependency_requirement="one")]
        book, errs = self.load([chapter(quests_=qs)])
        self.assertFalse(errs, errs.items)
        files = quests.generate(book)
        qa = quests.assign_ids(book)["c1:a"]
        self.assertIn(f'quest.{qa}.title: "a"', files["lang/en_us.snbt"])
        self.assertIn(f'quest.{qa}.quest_subtitle: "Sous"', files["lang/fr_fr.snbt"])
        self.assertIn(f'quest.{qa}.quest_subtitle: "Sub"', files["lang/en_us.snbt"])
        self.assertIn('\t\t"p1"\n\t\t""\n\t\t"p2"', files["lang/fr_fr.snbt"])
        ch = files["chapters/c1.snbt"]
        self.assertIn(f'dependencies: ["{qa}"]', ch)
        self.assertIn('dependency_requirement: "one_completed"', ch)
        self.assertNotIn("title", ch)  # texts live in lang files only

    def test_auto_layout_layers(self):
        qs = [quest("a"), quest("b", dependencies=["a"]), quest("c", dependencies=["a"]),
              quest("d", dependencies=["b", "c"])]
        book, _ = self.load([chapter(quests_=qs)])
        pos = quests.auto_layout(book.chapters[0])
        self.assertEqual(pos["a"][0], 0.0)
        self.assertEqual(pos["b"][0], pos["c"][0])
        self.assertGreater(pos["b"][0], pos["a"][0])
        self.assertGreater(pos["d"][0], pos["b"][0])
        self.assertNotEqual(pos["b"][1], pos["c"][1])

    def test_manual_position_kept(self):
        book, _ = self.load([chapter(quests_=[quest("a", x=3, y=-1.5)])])
        out = quests.generate(book)["chapters/c1.snbt"]
        self.assertIn("x: 3.0d", out)
        self.assertIn("y: -1.5d", out)

    def test_all_task_and_reward_types_build(self):
        tasks = [
            {"type": "item", "item": "minecraft:stone", "count": 3, "consume": True,
             "components": {"minecraft:damage": 2}},
            {"type": "checkmark"},
            {"type": "advancement", "advancement": "minecraft:story/root"},
            {"type": "kill", "entity": "minecraft:zombie", "count": 5},
            {"type": "dimension", "dimension": "minecraft:the_nether"},
            {"type": "structure", "structure": "minecraft:village_plains"},
            {"type": "biome", "biome": "minecraft:plains"},
            {"type": "observation", "to_observe": "minecraft:stone"},
            {"type": "stat", "stat": "minecraft:play_time", "value": 100},
            {"type": "fluid", "fluid": "minecraft:water", "amount": 500},
            {"type": "forge_energy", "value": 1000},
            {"type": "location", "dimension": "minecraft:overworld", "position": [0, 64, 0]},
            {"type": "stage", "stage": "gs_stage"},
            {"type": "custom", "title": T("Perso", "Custom"), "max_progress": 3},
        ]
        rewards = [
            {"type": "item", "item": "minecraft:stick", "count": 2},
            {"type": "xp", "amount": 5}, {"type": "xp_levels", "amount": 1},
            {"type": "command", "command": "/say hi", "elevate_perms": True, "silent": True},
            {"type": "loot", "reward_table": "t"}, {"type": "choice", "reward_table": "t"},
            {"type": "random", "reward_table": "t"},
            {"type": "stage", "stage": "s"},
            {"type": "advancement", "advancement": "minecraft:story/root"},
            {"type": "custom", "tags": ["x"]},
        ]
        tables = {"t": {"title": T("Table", "Table"), "loot_size": 1,
                        "rewards": [{"item": "minecraft:stick", "weight": 2, "count": 3}]}}
        book, errs = self.load([chapter(quests_=[quest("a", tasks=tasks, rewards=rewards)])], tables=tables)
        self.assertFalse(errs, errs.items)
        files = quests.generate(book)
        ch = files["chapters/c1.snbt"]
        for needle in ('type: "kill"', "value: 5L", "consume_items: true", 'type: "gamestage"',
                       "position: [I;", "permission_level: 4", "table_id:", 'type: "forge_energy"',
                       'type: "dimension"', '"minecraft:damage": 2'):
            self.assertIn(needle, ch)
        tfiles = [f for f in files if f.startswith("reward_tables/")]
        self.assertEqual(len(tfiles), 1)
        self.assertIn("weight: 2.0f", files[tfiles[0]])
        self.assertEqual(quests.stats(book)["tasks"]["item"], 1)

    def test_write_output_clears_directory(self):
        book, _ = self.load([chapter()])
        with tempfile.TemporaryDirectory() as d:
            out = Path(d) / "q"
            (out / "old").mkdir(parents=True)
            (out / "old" / "stale.snbt").write_text("x")
            quests.write_output(quests.generate(book), out)
            self.assertFalse((out / "old").exists())
            self.assertTrue((out / "lang" / "fr_fr.snbt").is_file())


class SnbtTests(unittest.TestCase):
    def test_format(self):
        v = {"b": quests.L(3), "a": [quests.Inline({"id": "x", "count": 1})], "c": quests.D(1),
             "d": ["p", "q"], "e": [], "f": quests.IntArray([1, -2])}
        self.assertEqual(
            quests.snbt(v),
            '{\n\ta: [{ count: 1, id: "x" }]\n\tb: 3L\n\tc: 1.0d\n\td: [\n\t\t"p"\n\t\t"q"\n\t]\n'
            '\te: [ ]\n\tf: [I;\n\t\t1\n\t\t-2\n\t]\n}')

    def test_escape_and_quoted_keys(self):
        self.assertEqual(quests.snbt({"a:b": 'say "hi" \\'}), '{\n\t"a:b": "say \\"hi\\" \\\\"\n}')


if __name__ == "__main__":
    unittest.main()
