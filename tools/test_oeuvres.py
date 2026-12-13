#!/usr/bin/env python3
"""Tests des 7 grandes oeuvres (voir docs/grandes-oeuvres.md) : objets, textures, textes, paliers du Coeur, chapitres du livre.

Contrôles statiques, sans lancer Minecraft (unittest, PyYAML seulement). Le comportement en jeu est vérifié par le démarrage du
serveur de test (GS-CHECK et jei_check dans les journaux) : voir docs/outils/packtool.md.
"""
import json
import re
import sys
import unittest
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
KJS = ROOT / "pack" / "overrides" / "kubejs"
QUESTS = ROOT / "quests-src" / "chapters"
MOD_ASSETS = ROOT / "companion-mod" / "src" / "main" / "resources" / "assets" / "gscore"

# oeuvre : (objet, chapitre de quetes, palier du Coeur qui la reclame ou None, anneau du Moteur stellaire)
OEUVRES = [
    ("glacial_vat", "oeuvre_cuve", 1, None),
    ("atmosphere_mill", "oeuvre_moulin", 2, None),
    ("ysorite_drillhead", "oeuvre_mine", 3, None),
    ("green_ark", "oeuvre_arche", 4, None),
    ("magnetosphere_plant", "oeuvre_centrale", 5, None),
    ("open_archive", "oeuvre_archive", 6, None),
    ("heart_reactor", "oeuvre_reacteur", None, 5),
]
COMPOSANTS = ["frozen_crucible", "incomplete_wind_rotor", "wind_rotor", "ysorite_ingot", "aura_keystone", "field_stabilizer", "archive_plate"]
TOUS = [o[0] for o in OEUVRES] + COMPOSANTS


def read(path):
    return Path(path).read_text(encoding="utf-8")


def stage_items(path):
    return {e["ingredient"]["item"]: e["count"] for e in json.loads(read(path))["items"] if "item" in e["ingredient"]}


class ObjetsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.items_js = read(KJS / "startup_scripts" / "registry" / "items.js")
        cls.fr = json.loads(read(KJS / "assets" / "gscore" / "lang" / "fr_fr.json"))
        cls.en = json.loads(read(KJS / "assets" / "gscore" / "lang" / "en_us.json"))

    def test_objets_enregistres_une_seule_fois(self):
        for name in TOUS:
            self.assertEqual(len(re.findall(rf"event\.create\('gscore:{name}'\)", self.items_js)), 1, name)

    def test_textures_16x16(self):
        from struct import unpack
        for name in TOUS:
            p = KJS / "assets" / "gscore" / "textures" / "item" / f"{name}.png"
            self.assertTrue(p.is_file(), name)
            head = p.read_bytes()[:24]
            self.assertEqual(head[:8], b"\x89PNG\r\n\x1a\n", name)
            self.assertEqual(unpack(">II", head[16:24]), (16, 16), name)

    def test_noms_fr_en(self):
        for name in TOUS:
            for lang in (self.fr, self.en):
                self.assertTrue(lang.get(f"item.gscore.{name}", "").strip(), name)

    def test_oeuvres_ont_une_infobulle_et_pas_de_tiret_long(self):
        for name in TOUS:
            if name == "incomplete_wind_rotor":
                continue
            for lang in (self.fr, self.en):
                self.assertTrue(lang.get(f"tooltip.gscore.{name}", "").strip(), name)
        for lang in (self.fr, self.en):
            for k, v in lang.items():
                if any(n in k for n in TOUS):
                    self.assertNotIn("—", v, k)
                    self.assertNotIn("–", v, k)


class RecettesTest(unittest.TestCase):
    def test_chaque_oeuvre_et_composant_a_une_recette_ou_une_etape(self):
        js = read(KJS / "server_scripts" / "recipes" / "grandes_oeuvres.js")
        for name in TOUS:
            if name == "incomplete_wind_rotor":
                continue  # étape intermédiaire de l'assemblage Create (voir obtention.js)
            self.assertIn(f"gscore:{name}", js, name)

    def test_gs_check_couvre_les_oeuvres(self):
        js = read(KJS / "startup_scripts" / "machines_eres.js")  # table GS_MACHINES (ex progression_check.js)
        for name in [o[0] for o in OEUVRES]:
            self.assertIn(f"gscore:{name}", js, name)


class PaliersTest(unittest.TestCase):
    def test_paliers_du_coeur_reclament_leur_oeuvre(self):
        for item, _, stage, _ in OEUVRES:
            if stage is not None:
                items = stage_items(KJS / "data" / "gscore" / "gscore" / "genesis_stage" / f"{stage}.json")
                self.assertEqual(items.get(f"gscore:{item}"), 1, f"palier {stage}")

    def test_anneau_5_reclame_le_reacteur_coeur(self):
        items = stage_items(KJS / "data" / "gscore" / "gscore" / "stellar_ring" / "5.json")
        self.assertEqual(items.get("gscore:heart_reactor"), 1)

    def test_une_oeuvre_par_palier_et_aucune_oeuvre_en_double(self):
        for stage in range(1, 7):
            items = stage_items(KJS / "data" / "gscore" / "gscore" / "genesis_stage" / f"{stage}.json")
            self.assertEqual(len([i for i in items if i in {f"gscore:{o[0]}" for o in OEUVRES}]), 1, stage)


class LivreTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.chapters = {c[1]: yaml.safe_load(read(QUESTS / f"{c[1]}.yaml")) for c in OEUVRES}
        cls.items_js = "".join(read(p) for p in (KJS / "startup_scripts" / "registry").glob("*.js"))   # objets et blocs

    def test_un_chapitre_par_oeuvre_dans_le_groupe_oeuvres(self):
        book = yaml.safe_load(read(ROOT / "quests-src" / "book.yaml"))
        self.assertIn("oeuvres", [g["id"] for g in book["groups"]])
        for (item, cid, _, _) in OEUVRES:
            ch = self.chapters[cid]
            self.assertEqual(ch["group"], "oeuvres")
            self.assertEqual(ch["icon"], f"gscore:{item}")

    def test_la_quete_oeuvre_demande_lobjet(self):
        for (item, cid, _, _) in OEUVRES:
            q = {x["id"]: x for x in self.chapters[cid]["quests"]}["oeuvre"]
            self.assertIn({"type": "item", "item": f"gscore:{item}"}, q["tasks"], cid)

    def test_objets_de_quetes_gscore_enregistres(self):
        for cid, ch in self.chapters.items():
            for q in ch["quests"]:
                for t in q["tasks"]:
                    spec = t.get("item", "")
                    if spec.startswith("gscore:"):
                        name = spec.split(":", 1)[1]
                        known = f"'{spec}'" in self.items_js or (MOD_ASSETS / "blockstates" / f"{name}.json").is_file()                             or (MOD_ASSETS / "models" / "item" / f"{name}.json").is_file()
                        self.assertTrue(known, f"{cid}:{q['id']} {spec} : ni KubeJS ni mod compagnon")

    def test_images_fr_en_presentes_et_referencees(self):
        for (_, cid, _, _) in OEUVRES:
            key = cid.removeprefix("oeuvre_")
            for lang in ("fr", "en"):
                self.assertTrue((KJS / "assets" / "gscore" / "textures" / "quests" / f"oeuvre_{key}_{lang}.png").is_file(), f"{key} {lang}")
            self.assertIn(f"gscore:textures/quests/oeuvre_{key}_fr.png", read(QUESTS / f"{cid}.yaml"))

    def test_textes_fr_en_sans_tiret_long_et_meme_nombre_de_lignes_vides(self):
        for cid in self.chapters:
            text = read(QUESTS / f"{cid}.yaml")
            self.assertNotIn("—", text, cid)
            self.assertNotIn("–", text, cid)
            for q in self.chapters[cid]["quests"]:
                d = q["description"]
                self.assertEqual(sum(1 for x in d["fr"] if x == ""), sum(1 for x in d["en"] if x == ""), f"{cid}:{q['id']}")

    def test_chaque_chapitre_a_au_moins_cinq_quetes_et_un_journal_facultatif(self):
        for cid, ch in self.chapters.items():
            self.assertGreaterEqual(len(ch["quests"]), 9, cid)
            self.assertTrue(any(q.get("optional") for q in ch["quests"]), cid)

    def test_les_chapitres_des_eres_pointent_vers_leur_oeuvre(self):
        for target, quest_id, cid in (("atmosphere", "palier1", "oeuvre_cuve"), ("hydrosphere", "livraison", "oeuvre_moulin"),
                                      ("biosphere", "palier3", "oeuvre_mine"), ("magnetosphere", "palier4", "oeuvre_arche"),
                                      ("eveil", "palier5", "oeuvre_centrale"), ("synthese", "palier6", "oeuvre_archive"),
                                      ("moteur_stellaire", "anneau5", "oeuvre_reacteur")):
            ch = yaml.safe_load(read(QUESTS / f"{target}.yaml"))
            q = {x["id"]: x for x in ch["quests"]}[quest_id]
            self.assertIn(f"{cid}:oeuvre", q["dependencies"], target)


if __name__ == "__main__":
    unittest.main(verbosity=1)
