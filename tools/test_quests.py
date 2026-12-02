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

    def __init__(self, chapters, book=None, tables=None, table_files=None):
        self._tmp = tempfile.TemporaryDirectory()
        self.path = Path(self._tmp.name)
        (self.path / "chapters").mkdir()
        self.dump("book.yaml", book or BOOK)
        if tables is not None:
            self.dump("reward_tables.yaml", tables)
        for rel, data in (table_files or {}).items():
            (self.path / "reward_tables" / rel).parent.mkdir(parents=True, exist_ok=True)
            self.dump(f"reward_tables/{rel}", data)
        for c in chapters:
            self.dump(f"chapters/{c['id']}.yaml", c)

    def dump(self, rel, data):
        with open(self.path / rel, "w", encoding="utf-8") as f:
            yaml.safe_dump(data, f, allow_unicode=True, sort_keys=False)

    def close(self):
        self._tmp.cleanup()


class Helpers(unittest.TestCase):
    def load(self, chapters, **kw):
        s = Src(chapters, **kw)
        self.addCleanup(s.close)
        return quests.load(s.path)

    def assertError(self, chapters, needle, **kw):
        _, errs = self.load(chapters, **kw)
        self.assertTrue(any(needle in e for e in errs.items), f"{needle!r} not in {errs.items}")
        return errs.items


class QuestTests(Helpers):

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
        book, errs = self.load([chapter(quests_=qs)])
        self.assertFalse(errs, errs.items)
        pos = book.chapters[0]["layout"]["pos"]
        self.assertLess(pos["a"][0], pos["b"][0])
        self.assertEqual(pos["b"][0], pos["c"][0])
        self.assertLess(pos["b"][0], pos["d"][0])
        self.assertNotEqual(pos["b"][1], pos["c"][1])

    def test_manual_position_kept(self):
        book, errs = self.load([chapter(quests_=[quest("a", x=3, y=-1.5)])])
        self.assertFalse(errs, errs.items)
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


TABLE = {"title": T("Table", "Table"), "rewards": [{"item": "minecraft:stick"}]}


class ExtensionTests(Helpers):
    """Features added for the MLDEG / StoneBlock 4 style."""

    def build(self, chapters, **kw):
        book, errs = self.load(chapters, **kw)
        self.assertFalse(errs, errs.items)
        return book, quests.generate(book)

    # --- quest keys ------------------------------------------------------
    def test_quest_display_keys(self):
        q = quest("a", shape="none", size=0.75, min_width=300, icon_scale=1.5, invisible=True,
                  invisible_until_tasks=1, hide_until_deps_complete=True, dependencies=["b"])
        _, files = self.build([chapter(quests_=[q, quest("b")])])
        ch = files["chapters/c1.snbt"]
        for needle in ('shape: "none"', "size: 0.75d", "min_width: 300", "icon_scale: 1.5d", "invisible: true",
                       "invisible_until_tasks: 1", "hide_until_deps_complete: true"):
            self.assertIn(needle, ch)

    def test_quest_display_keys_validated(self):
        self.assertError([chapter(quests_=[quest("a", shape="blob")])], "'shape' must be one of")
        self.assertError([chapter(quests_=[quest("a", size=0)])], "'size' must be a number > 0")
        self.assertError([chapter(quests_=[quest("a", min_width=0)])], "'min_width'")
        self.assertError([chapter(quests_=[quest("a", icon_scale=-1)])], "'icon_scale'")
        self.assertError([chapter(quests_=[quest("a", invisible="yes")])], "'invisible' must be true or false")
        self.assertError([chapter(quests_=[quest("a", invisible_until_tasks=-1)])], "'invisible_until_tasks'")

    # --- chapter keys and images -----------------------------------------
    def test_chapter_options_and_images(self):
        images = [{"image": "ftbquests:textures/gui/alert.png", "x": 1, "y": 2.5, "width": 3, "height": 1.5,
                   "rotation": 45, "order": -1, "alpha": 80, "color": 0, "dependency": "a",
                   "url": "https://example.org/x"}]
        c = chapter(quests_=[quest("a")], images=images, default_quest_shape="square", default_min_width=300,
                    progression_mode="linear", hide_quest_details_until_startable=True)
        book, files = self.build([c])
        ch = files["chapters/c1.snbt"]
        qa = quests.assign_ids(book)["c1:a"]
        for needle in ('default_quest_shape: "square"', "default_min_width: 300", 'progression_mode: "linear"',
                       "hide_quest_details_until_startable: true", "rotation: 45.0d", "order: -1", "alpha: 80",
                       "color: 0", f'dependency: "{qa}"', 'click_action: "open_uri:https://example.org/x"',
                       'image: "ftbquests:textures/gui/alert.png"', "width: 3.0d", "x: 1.0d", "y: 2.5d"):
            self.assertIn(needle, ch)

    def test_chapter_defaults_unchanged(self):
        _, files = self.build([chapter()])
        ch = files["chapters/c1.snbt"]
        self.assertIn("default_min_width: 250", ch)
        self.assertIn('default_quest_shape: ""', ch)
        self.assertIn("images: [ ]", ch)
        self.assertNotIn("progression_mode", ch)

    # --- thème Ysora : formes et fond de chapitre ---------------------------
    def test_ysora_shapes_accepted(self):
        qs = [quest("a", shape="ysora_console_hex"), quest("b", shape="ysora_console", dependencies=["a"])]
        _, files = self.build([chapter(quests_=qs, default_quest_shape="ysora_console")])
        ch = files["chapters/c1.snbt"]
        for needle in ('shape: "ysora_console_hex"', 'shape: "ysora_console"', 'default_quest_shape: "ysora_console"'):
            self.assertIn(needle, ch)

    def test_book_default_shape_is_the_console(self):
        _, files = self.build([chapter()])
        data = files["data.snbt"]
        self.assertIn('default_quest_shape: "ysora_console"', data)
        self.assertIn('shape: "ysora_console_hex"', data)   # preset "goal"

    def test_shape_textures_exist(self):
        """Every shape of the book has its three textures (FTB Quests lists textures/shapes/<name>/)."""
        base = quests.ROOT / "pack" / "overrides" / "kubejs" / "assets" / "ftbquests" / "textures" / "shapes"
        for name in ("ysora_console", "ysora_console_hex"):
            for f in ("background.png", "outline.png", "shape.png"):
                self.assertTrue((base / name / f).is_file(), f"{name}/{f}")

    def test_background_covers_the_quest_map(self):
        qs = [quest("a"), quest("b", dependencies=["a"], size=2), quest("c", dependencies=["b"])]
        book = dict(BOOK, background="gscore:textures/gui/quetes/fond.png")
        b, files = self.build([chapter(quests_=qs)], book=book)
        c = b.chapters[0]
        im = c["images"][-1]
        self.assertTrue(im["generated"])
        self.assertEqual(im["image"], "gscore:textures/gui/quetes/fond.png")
        self.assertAlmostEqual(im["width"] / im["height"], 16 / 9, places=1)
        pos = c["layout"]["pos"]
        for qid, (x, y) in pos.items():
            half = float(c["quests"][[q["id"] for q in c["quests"]].index(qid)]["raw"].get("size") or 1) / 2
            self.assertLessEqual(im["x"] - im["width"] / 2, x - half)
            self.assertGreaterEqual(im["x"] + im["width"] / 2, x + half)
            self.assertLessEqual(im["y"] - im["height"] / 2, y - half)
            self.assertGreaterEqual(im["y"] + im["height"] / 2, y + half)
        out = files["chapters/c1.snbt"]
        self.assertIn('image: "gscore:textures/gui/quetes/fond.png"', out)
        self.assertIn("order: -100", out)

    def test_background_is_last_and_keeps_other_image_ids(self):
        own = {"image": "ftbquests:textures/gui/alert.png", "x": 0, "y": 0, "width": 1, "height": 1}
        book = dict(BOOK, background="gscore:textures/gui/quetes/fond.png")
        b, _ = self.build([chapter(images=[own])], book=book)
        plain, _ = self.build([chapter(images=[own])])
        self.assertEqual(len(b.chapters[0]["images"]), 2)
        self.assertEqual(quests.assign_ids(b)["@chapter:c1:image:0"], quests.assign_ids(plain)["@chapter:c1:image:0"])

    def test_background_opt_out_and_validation(self):
        book = dict(BOOK, background="gscore:textures/gui/quetes/fond.png")
        b, _ = self.build([chapter(background=False)], book=book)
        self.assertEqual(b.chapters[0]["images"], [])
        self.assertError([chapter(background="no")], "'background' must be true or false", book=book)
        self.assertError([chapter()], "resource id", book=dict(BOOK, background="Bad Id"))

    def test_wide_background_is_tiled_without_gap_or_stretch(self):
        """A map wider than BACKGROUND_MAX_TILE gets a grid of tiles: none wider than the limit, no gap, map covered."""
        for width, height in ((40, 4), (100, 6), (121, 30)):
            pos = {"a": (0.0, 0.0), "b": (float(width), float(height))}
            chap = {"layout": {"pos": pos}, "quests": [{"id": "a", "raw": {}}, {"id": "b", "raw": {}}]}
            tiles = quests.background_images(chap, "gscore:textures/gui/quetes/fond.png")
            self.assertGreater(len(tiles), 1, width)
            x0, y0, x1, y1 = quests._map_box(chap)
            eps = 1e-9
            self.assertLessEqual(min(t["x"] - t["width"] / 2 for t in tiles), x0 - quests.BACKGROUND_MARGIN + eps)
            self.assertGreaterEqual(max(t["x"] + t["width"] / 2 for t in tiles), x1 + quests.BACKGROUND_MARGIN - eps)
            self.assertLessEqual(min(t["y"] - t["height"] / 2 for t in tiles), y0 - eps)
            self.assertGreaterEqual(max(t["y"] + t["height"] / 2 for t in tiles), y1 + eps)
            for t in tiles:
                self.assertLessEqual(t["width"], quests.BACKGROUND_MAX_TILE + 0.1)
                self.assertAlmostEqual(t["width"] / t["height"], 16 / 9, delta=0.05)
                self.assertTrue(t["generated"])
            # no gap : sorted by position, each tile starts before the previous one ends
            xs = sorted({round(t["x"] - t["width"] / 2, 6): round(t["x"] + t["width"] / 2, 6) for t in tiles}.items())
            for (_, end), (start, _) in zip(xs, xs[1:]):
                self.assertLessEqual(start, end + eps)
            ys = sorted({round(t["y"] - t["height"] / 2, 6): round(t["y"] + t["height"] / 2, 6) for t in tiles}.items())
            for (_, end), (start, _) in zip(ys, ys[1:]):
                self.assertLessEqual(start, end + eps)

    def test_narrow_background_stays_a_single_image(self):
        chap = {"layout": {"pos": {"a": (0.0, 0.0), "b": (10.0, 3.0)}}, "quests": [{"id": "a", "raw": {}}, {"id": "b", "raw": {}}]}
        self.assertEqual(len(quests.background_images(chap, "gscore:textures/gui/quetes/fond.png")), 1)

    def test_book_backgrounds_never_exceed_the_magnification_limit(self):
        book, errs = quests.load(quests.DEFAULT_SRC)
        self.assertFalse(errs, errs.items)
        for c in book.chapters:
            for im in (i for i in c["images"] if i.get("generated")):
                self.assertLessEqual(im["width"], quests.BACKGROUND_MAX_TILE + 0.1, c["id"])

    def test_book_background_file_exists(self):
        book, errs = quests.load(quests.DEFAULT_SRC)
        self.assertFalse(errs, errs.items)
        ns, _, path = book.background.partition(":")
        self.assertTrue((quests.ROOT / "pack" / "overrides" / "kubejs" / "assets" / ns / path).is_file(), book.background)
        self.assertTrue(all(any(i.get("generated") for i in c["images"]) for c in book.chapters))

    def test_chapter_options_validated(self):
        self.assertError([chapter(default_quest_shape="blob")], "'default_quest_shape'")
        self.assertError([chapter(default_min_width="wide")], "'default_min_width'")
        self.assertError([chapter(progression_mode="free")], "'progression_mode'")
        self.assertError([chapter(hide_quest_details_until_startable=1)], "'hide_quest_details_until_startable'")

    def test_image_errors(self):
        ok = {"image": "ns:textures/a.png", "x": 0, "y": 0, "width": 1, "height": 1}
        self.assertError([chapter(images=[{"x": 0}])], "missing required field 'image'")
        self.assertError([chapter(images=[dict(ok, alpha=300)])], "'alpha' must be an integer between 0 and 255")
        self.assertError([chapter(images=[dict(ok, width=0)])], "'width' must be a number > 0")
        self.assertError([chapter(images=[dict(ok, dependency="ghost")])], "unknown dependency 'ghost'")
        self.assertError([chapter(images=[dict(ok, url="file:///etc")])], "'url' must start with http")
        self.assertError([chapter(images=[dict(ok, blur=1)])], "unknown field 'blur'")
        self.assertError([chapter(images=[dict(ok, image="Bad Id")])], "resource id")

    # --- reward tables ---------------------------------------------------
    def test_reward_tables_directory(self):
        files = {"a.yaml": {"t1": TABLE}, "sub/b.yaml": {"t2": dict(TABLE, loot_size=2, use_title=True,
                                                                     hide_tooltip=True)}}
        book, out = self.build([chapter(quests_=[quest("a", rewards=[{"type": "loot", "reward_table": "t2"}])])],
                               table_files=files)
        self.assertEqual(sorted(book.tables), ["t1", "t2"])
        t2 = out[f"reward_tables/{quests.assign_ids(book)['@table:t2']}.snbt"]
        for needle in ("loot_size: 2", "use_title: true", "hide_tooltip: true"):
            self.assertIn(needle, t2)

    def test_legacy_reward_tables_file_still_read(self):
        book, _ = self.build([chapter()], tables={"t": TABLE})
        self.assertIn("t", book.tables)

    def test_duplicate_table_id(self):
        self.assertError([chapter()], "duplicate reward table id",
                         table_files={"a.yaml": {"t": TABLE}, "b.yaml": {"t": TABLE}})

    def test_table_entries(self):
        t = {"title": T("T", "T"), "rewards": [
            {"credits": 5, "weight": 20},
            {"item": "minecraft:bread", "count": 2, "random_bonus": 3, "weight": 0.5},
            {"command": "/say hi", "silent": True, "elevate_perms": True},
        ]}
        book, out = self.build([chapter()], table_files={"t.yaml": {"t": t}})
        s = out[f"reward_tables/{quests.assign_ids(book)['@table:t']}.snbt"]
        for needle in ('id: "gscore:helion_credit"', "weight: 20.0f", "weight: 0.5f", "random_bonus: 3",
                       'type: "command"', "permission_level: 4", "silent: true", 'command: "/say hi"'):
            self.assertIn(needle, s)

    def test_table_entry_errors(self):
        def bad(entry, needle):
            self.assertError([chapter()], needle,
                             table_files={"t.yaml": {"t": {"title": T("T", "T"), "rewards": [entry]}}})
        bad({"weight": 1}, "exactly one of")
        bad({"item": "minecraft:stick", "command": "/say"}, "exactly one of")
        bad({"credits": 2, "item": "minecraft:stick"}, "short form")
        bad({"credits": 0}, "'count' must be an integer >= 1")
        bad({"item": "minecraft:stick", "weight": 0}, "'weight' must be a number > 0")

    def test_credits_short_form_in_quest(self):
        q = quest("a", rewards=[{"credits": 4}, {"credits": 1, "auto": "enabled"}])
        _, out = self.build([chapter(quests_=[q])])
        ch = out["chapters/c1.snbt"]
        self.assertEqual(ch.count('item: { count: 1, id: "gscore:helion_credit" }'), 2)
        self.assertIn("count: 4", ch)
        self.assertIn('auto: "enabled"', ch)
        self.assertError([chapter(quests_=[quest("a", rewards=[{"credits": 4, "type": "xp"}])])], "short form")

    def test_table_reward_types_toast_and_claim_all(self):
        rewards = [{"type": t, "reward_table": "t"} for t in ("loot", "choice", "random", "all_table")]
        rewards += [{"type": "loot", "reward_table": "t", "exclude_from_claim_all": False},
                    {"type": "toast", "title": T("Titre", "Title"), "description": "Texte"}]
        book, out = self.build([chapter(quests_=[quest("a", rewards=rewards)])], tables={"t": TABLE})
        ch = out["chapters/c1.snbt"]
        for typ in ("loot", "choice", "random", "all_table", "toast"):
            self.assertIn(f'type: "{typ}"', ch)
        self.assertEqual(ch.count("exclude_from_claim_all: true"), 4)
        self.assertEqual(ch.count("exclude_from_claim_all: false"), 1)
        self.assertIn('description: "Texte"', ch)
        self.assertIn('"Titre"', out["lang/fr_fr.snbt"])
        self.assertError([chapter(quests_=[quest("a", rewards=[{"type": "all_table", "reward_table": "x"}])])],
                         "unknown reward_table")

    # --- filter tasks ----------------------------------------------------
    def test_filter_single_tag_and_auto_title(self):
        q = quest("a", tasks=[{"type": "filter", "tag": "#minecraft:logs", "count": 4},
                              {"type": "item", "item": "#c:ores"}])
        book, out = self.build([chapter(quests_=[q])])
        ch = out["chapters/c1.snbt"]
        self.assertIn('"ftbfiltersystem:filter": "ftbfiltersystem:item_tag(minecraft:logs)"', ch)
        self.assertIn('"ftbfiltersystem:filter": "ftbfiltersystem:item_tag(c:ores)"', ch)
        self.assertIn('id: "ftbfiltersystem:smart_filter"', ch)
        self.assertIn("count: 4L", ch)
        self.assertIn("Any #minecraft:logs", out["lang/en_us.snbt"])
        self.assertIn("N'importe quel #c:ores", out["lang/fr_fr.snbt"])

    def test_filter_expressions(self):
        q = quest("a", tasks=[
            {"type": "filter", "tag": ["c:ores", "c:gems"], "title": T("Un", "One")},
            {"type": "filter", "items": ["minecraft:stone", "minecraft:dirt"], "mod": "ae2", "title": T("Deux", "Two")},
            {"type": "filter", "filter": "and(mod(ae2)not(item(ae2:drive)))", "title": T("Trois", "Three")},
        ])
        _, out = self.build([chapter(quests_=[q])])
        ch = out["chapters/c1.snbt"]
        self.assertIn('"or(item_tag(c:ores)item_tag(c:gems))"', ch)
        self.assertIn('"or(item(minecraft:stone)item(minecraft:dirt)mod(ae2))"', ch)
        self.assertIn('"and(mod(ae2)not(item(ae2:drive)))"', ch)
        self.assertIn('"Deux"', out["lang/fr_fr.snbt"])

    def test_filter_errors(self):
        def bad(task, needle):
            self.assertError([chapter(quests_=[quest("a", tasks=[dict(type="filter", **task)])])], needle)
        bad({}, "needs at least one of")
        bad({"tag": ["c:ores", "c:gems"]}, "needs a 'title'")
        bad({"items": ["minecraft:stone"]}, "needs a 'title'")
        bad({"tag": "Bad Tag"}, "resource id")
        bad({"items": ["#c:ores"], "title": T("a", "a")}, "use 'tag'")
        bad({"filter": "or()", "tag": "c:ores", "title": T("a", "a")}, "cannot be combined")
        bad({"mod": "Bad Mod", "title": T("a", "a")}, "'mod' must be a mod id")

    # --- text ------------------------------------------------------------
    def desc(self, fr, en):
        return {"description": {"fr": fr, "en": en}}

    def test_pagebreak_passes_through(self):
        d = self.desc(["a", "{@pagebreak}", "b"], ["a", "{@pagebreak}", "b"])
        _, out = self.build([chapter(quests_=[quest("a", **d)])])
        self.assertIn('\t\t"{@pagebreak}"\n', out["lang/en_us.snbt"])

    def test_pagebreak_count_must_match(self):
        d = self.desc(["a", "{@pagebreak}", "b"], ["a", "b"])
        self.assertError([chapter(quests_=[quest("a", **d)])], "different number of {@pagebreak}")

    def test_json_segments_and_links(self):
        seg_fr = ["Voir ", {"text": "Wiki", "color": "aqua", "underlined": True, "url": "https://example.org",
                            "hover": "Ouvrir"},
                  " puis ", {"text": "la suite", "quest": "b"},
                  " ou ", {"text": "tester", "command": "/spawn", "bold": True, "color": "#ff8800"}]
        seg_en = ["See ", {"text": "Wiki", "url": "https://example.org"}]
        d = self.desc([seg_fr, "plain"], [seg_en, "plain"])
        book, out = self.build([chapter(quests_=[quest("a", **d), quest("b")])])
        qb = quests.assign_ids(book)["c1:b"]
        fr = out["lang/fr_fr.snbt"]
        for needle in ('[\\"\\", \\"Voir \\", {\\"text\\": \\"Wiki\\", \\"color\\": \\"aqua\\"',
                       '\\"underlined\\": true', '\\"clickEvent\\": {\\"action\\": \\"open_url\\"',
                       '\\"hoverEvent\\": {\\"action\\": \\"show_text\\", \\"contents\\": \\"Ouvrir\\"}',
                       f'{{\\"action\\": \\"change_page\\", \\"value\\": \\"{qb}\\"}}',
                       '{\\"action\\": \\"run_command\\", \\"value\\": \\"/spawn\\"}', '\\"color\\": \\"#ff8800\\"'):
            self.assertIn(needle, fr)
        self.assertIn('\\"action\\": \\"open_url\\"', out["lang/en_us.snbt"])

    def test_image_line(self):
        d = self.desc([{"image": "ftb:textures/quests/x.png", "width": 80, "height": 40, "align": "left"}, "t"],
                      [{"image": "ftb:textures/quests/x.png"}, "t"])
        _, out = self.build([chapter(quests_=[quest("a", **d)])])
        self.assertIn('"{image:ftb:textures/quests/x.png width:80 height:40 align:left}"', out["lang/fr_fr.snbt"])
        self.assertIn('"{image:ftb:textures/quests/x.png width:100 height:100 align:center}"',
                      out["lang/en_us.snbt"])

    def test_rich_text_errors(self):
        def bad(line, needle):
            self.assertError([chapter(quests_=[quest("a", **self.desc([line], ["x"]))])], needle)
        bad([{"text": "a", "color": "pink"}], "unknown colour")
        bad([{"text": "a", "url": "javascript:alert(1)"}], "'url' must start with http")
        bad([{"text": "a", "url": "https://x.org", "command": "/spawn"}], "only one of")
        bad([{"text": "a", "command": "spawn"}], "must start with /")
        bad([{"text": "a", "quest": "ghost"}], "unknown quest link 'ghost'")
        bad([{"txt": "a"}], "a segment must be a string or a mapping with 'text'")
        bad([{"text": "a", "glow": True}], "unknown field 'glow'")
        bad([{"text": "Un " + chr(0x2014) + " tiret"}], "dash")
        bad({"image": "Bad Id"}, "resource id")
        bad({"image": "ns:a.png", "align": "top"}, "align")
        bad([], "empty list of segments")


class LayoutTests(Helpers):
    """Drawing check: crossings, traversals, hidden secondary lines."""

    def test_geometry(self):
        import quests_layout as ql
        self.assertTrue(ql.segments_cross((0, 0), (2, 2), (0, 2), (2, 0)))
        self.assertFalse(ql.segments_cross((0, 0), (2, 0), (2, 0), (4, 1)))   # shared endpoint
        self.assertFalse(ql.segments_cross((0, 0), (1, 0), (2, 0), (3, 0)))   # disjoint
        self.assertAlmostEqual(ql.dist_point_segment((1, 1), (0, 0), (2, 0)), 1.0)

    def test_crossing_fails_the_load(self):
        qs = [quest("a", x=0, y=0), quest("b", x=0, y=2), quest("c", x=2, y=2, dependencies=["a"]),
              quest("d", x=2, y=0, dependencies=["b"])]
        self.assertError([chapter(quests_=qs)], "crossing line")

    def test_line_through_a_quest_fails(self):
        qs = [quest("a", x=0, y=0), quest("b", x=2, y=0, dependencies=["a"]), quest("c", x=4, y=0, dependencies=["a"])]
        self.assertError([chapter(quests_=qs)], "through a quest")

    def test_overlap_fails(self):
        qs = [quest("a", x=0, y=0), quest("b", x=0.5, y=0)]
        self.assertError([chapter(quests_=qs)], "overlapping")

    def test_hidden_lines_fix_a_crossing(self):
        qs = [quest("a", x=0, y=0), quest("b", x=0, y=2), quest("c", x=2, y=2, dependencies=["a"]),
              quest("d", x=2, y=0, dependencies=["b"], hidden_lines=["b"],
                    description=T(["texte"], ["text"]))]
        book, errs = self.load([chapter(quests_=qs)])
        self.assertFalse(errs, errs.items)
        files = quests.generate(book)
        ids = quests.assign_ids(book)
        ch = files["chapters/c1.snbt"]
        self.assertIn("dep_line_visibility", ch)
        self.assertIn(ids["c1:b"] + ": false", ch)
        # the closing note of the description names the hidden requirement, in both languages
        qd = ids["c1:d"]
        self.assertIn(f"quest.{qd}.quest_desc", files["lang/fr_fr.snbt"])
        self.assertIn("Autres pr", files["lang/fr_fr.snbt"])
        self.assertIn("Other requirements", files["lang/en_us.snbt"])

    def test_hidden_lines_must_be_dependencies(self):
        qs = [quest("a", x=0, y=0), quest("b", x=2, y=0, hidden_lines=["a"])]
        self.assertError([chapter(quests_=qs)], "not one of its dependencies")

    def test_mixed_positions_rejected(self):
        self.assertError([chapter(quests_=[quest("a", x=0, y=0), quest("b")])], "to every quest")

    def test_planar_layout_is_clean_on_a_dense_graph(self):
        import quests_layout as ql
        order = [f"q{i}" for i in range(30)]
        deps = {q: [] for q in order}
        for i in range(1, 30):
            deps[order[i]] = [order[(i * 7) % i], order[(i * 3) % i]] if i > 3 else [order[i - 1]]
            deps[order[i]] = sorted(set(deps[order[i]]))
        sizes = {q: 1.0 for q in order}
        pos, hidden = ql.planar_layout(order, deps, sizes)
        edges = [(d, q) for q in order for d in deps[q] if (d, q) not in hidden]
        rep = ql.analyse(pos, sizes, edges)
        self.assertEqual((rep["crossings"], rep["through"], rep["overlaps"]), ([], [], []))
        # every quest keeps at least one visible line
        for q in order:
            if deps[q]:
                self.assertTrue(any((d, q) not in hidden for d in deps[q]), q)

    def test_repeat_cooldown(self):
        book, errs = self.load([chapter(quests_=[quest("a", repeatable=True, repeat_cooldown=600)])])
        self.assertFalse(errs, errs.items)
        self.assertIn("repeat_cooldown: 600", quests.generate(book)["chapters/c1.snbt"])
        self.assertError([chapter(quests_=[quest("a", repeat_cooldown=600)])], "needs 'repeatable")

    def test_emergency_items(self):
        s = Src([chapter()], book={**BOOK, "emergency_items": [
            {"item": "minecraft:stick", "count": 2},
            {"item": "minecraft:diamond_pickaxe", "components": {"minecraft:damage": 5}}]})
        self.addCleanup(s.close)
        book, errs = quests.load(s.path)
        self.assertFalse(errs, errs.items)
        out = quests.generate(book)["data.snbt"]
        self.assertIn("emergency_items", out)
        self.assertIn("minecraft:stick", out)
        self.assertIn("minecraft:damage", out)

    def test_book_has_clean_layout(self):
        book, errs = quests.load(quests.DEFAULT_SRC)
        self.assertFalse(errs, errs.items)
        rows = quests.layout_summary(book)
        print("\n" + quests.format_layout(rows))
        self.assertEqual(sum(r["crossings"] + r["through"] + r["overlaps"] for r in rows), 0)


class StyleTests(unittest.TestCase):
    """Style measures of the quest book (docs/etudes/references-mldeg.md, 1.7).

    Warnings only are printed; a quest without description or without reward fails the test."""

    def synthetic(self):
        qs = [quest("a", description=T(["x"], ["x"]), rewards=[{"type": "xp", "amount": 1}]),
              quest("b", dependencies=["a"], optional=True, description=T(["x"], ["x"]),
                    rewards=[{"type": "xp", "amount": 1}, {"type": "item", "item": "minecraft:stick"}]),
              quest("c", dependencies=["a"], description=T(["x"], ["x"]),
                    rewards=[{"type": "xp_levels", "amount": 1}]),
              quest("d", dependencies=["b"])]
        s = Src([chapter(quests_=qs)])
        self.addCleanup(s.close)
        book, errs = quests.load(s.path)
        self.assertFalse(errs, errs.items)
        return book

    def test_style_report_numbers(self):
        rows, failures = quests.style_report(self.synthetic())
        r = rows[0]
        self.assertEqual((r["quests"], r["open"], r["optional"], r["xp_only"]), (4, 25.0, 25.0, 50.0))
        self.assertEqual((r["no_desc"], r["no_reward"]), (1, 1))
        self.assertEqual(r["warnings"], [])
        self.assertEqual(sorted(failures), ["c1:d has no description", "c1:d has no reward"])

    def test_style_warnings_do_not_fail(self):
        qs = [quest("a", description=T(["x"], ["x"]), rewards=[{"type": "xp", "amount": 1}]),
              quest("b", dependencies=["a"], description=T(["x"], ["x"]), rewards=[{"type": "xp", "amount": 1}])]
        s = Src([chapter(quests_=qs)])
        self.addCleanup(s.close)
        book, _ = quests.load(s.path)
        rows, failures = quests.style_report(book)
        self.assertEqual(failures, [])
        self.assertEqual(rows[0]["warnings"], ["optional", "xp_only"])
        table = quests.format_style(rows)
        self.assertIn("100*", table)
        self.assertIn("2 warning(s)", table)

    def test_book_style(self):
        book, errs = quests.load(quests.DEFAULT_SRC)
        self.assertFalse(errs, errs.items)
        rows, failures = quests.style_report(book)
        print("\n" + quests.format_style(rows))
        self.assertEqual(failures, [], "every quest needs a description and a reward")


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
