"""Writes the example research of gscore (jalon 8): definition, advancement, empty lock tag and lang entries.

Usage: python tools/gen_research.py
A pack that wants more research writes the same four things for its own ids (see the README, section "Recherches").
The tags are empty on purpose: the mod locks nothing until the pack fills them.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
DATA = ROOT / "data/gscore"
LANG = ROOT / "assets/gscore/lang"

# id, minimal stage, prerequisites, icon, (title fr, description fr), (title en, description en)
RESEARCH = [
    ("resonance_basics", 1, [], "minecraft:amethyst_shard",
     ("Bases de la Résonance", "Les premiers principes de la science des Architectes : écouter la matière avant de la façonner."),
     ("Basics of Resonance", "The first principles of the science of the Architects: listen to matter before shaping it.")),
    ("architect_alloys", 2, ["resonance_basics"], "minecraft:copper_ingot",
     ("Alliages des Architectes", "Des métaux qui chantent sous le marteau et ne rouillent jamais."),
     ("Alloys of the Architects", "Metals that sing under the hammer and never rust.")),
    ("mantle_engineering", 3, ["resonance_basics"], "minecraft:magma_block",
     ("Ingénierie du Manteau", "Dompter la chaleur du Manteau d'Ysora sans y laisser ses machines."),
     ("Mantle Engineering", "Taming the heat of the Mantle of Ysora without losing machines to it.")),
    ("stellar_navigation", 4, ["architect_alloys"], "minecraft:compass",
     ("Navigation stellaire", "Les cartes des Architectes : chaque étoile est un phare, chaque Porte une escale."),
     ("Stellar Navigation", "The charts of the Architects: every star is a lighthouse, every Gate a port of call.")),
    ("void_mechanics", 5, ["mantle_engineering"], "minecraft:ender_eye",
     ("Mécanique du Vide", "Ce que le Vide laisse faire à ceux qui savent ne pas le regarder."),
     ("Void Mechanics", "What the Void allows those who know not to stare into it.")),
    ("stellar_synthesis", 5, ["stellar_navigation", "void_mechanics"], "minecraft:nether_star",
     ("Synthèse stellaire", "La science finale : réunir la technique des hommes et la Résonance des Architectes."),
     ("Stellar Synthesis", "The final science: joining the craft of humans with the Resonance of the Architects.")),
]

ROOT_LANG = {
    "fr_fr": ("Recherches", "Ce que les Archives des Architectes ont livré. Chaque recherche ouvre des recettes."),
    "en_us": ("Research", "What the Archives of the Architects gave up. Every research unlocks recipes."),
}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def main():
    write_json(DATA / "advancement/research/root.json", {
        "display": {
            "icon": {"id": "minecraft:knowledge_book"},
            "title": {"translate": "advancement.gscore.research.root.title"},
            "description": {"translate": "advancement.gscore.research.root.description"},
            "background": "minecraft:textures/block/deepslate_bricks.png",
            "show_toast": False,
            "announce_to_chat": False,
        },
        "criteria": {"known": {"trigger": "minecraft:impossible"}},
    })
    lang = {code: {} for code in ROOT_LANG}
    for code, (title, description) in ROOT_LANG.items():
        lang[code]["advancement.gscore.research.root.title"] = title
        lang[code]["advancement.gscore.research.root.description"] = description
    for ident, stage, requires, icon, fr, en in RESEARCH:
        body = {"min_stage": stage}
        if requires:
            body["requires"] = [f"gscore:{r}" for r in requires]
        write_json(DATA / f"gscore/research/{ident}.json", body)
        parent = f"gscore:research/{requires[0]}" if requires else "gscore:research/root"
        write_json(DATA / f"advancement/research/{ident}.json", {
            "parent": parent,
            "display": {
                "icon": {"id": icon},
                "title": {"translate": f"research.gscore.{ident}.title"},
                "description": {"translate": f"research.gscore.{ident}.description"},
                "frame": "task",
                "show_toast": True,
                "announce_to_chat": False,
            },
            "criteria": {"known": {"trigger": "minecraft:impossible"}},
        })
        write_json(DATA / f"tags/item/requires_research/{ident}.json", {"replace": False, "values": []})
        for code, (title, description) in (("fr_fr", fr), ("en_us", en)):
            lang[code][f"research.gscore.{ident}.title"] = title
            lang[code][f"research.gscore.{ident}.description"] = description
    for code, entries in lang.items():
        path = LANG / f"{code}.json"
        current = json.loads(path.read_text(encoding="utf-8"))
        current.update(entries)
        write_json(path, current)
    print("wrote", len(RESEARCH), "research")


if __name__ == "__main__":
    main()
