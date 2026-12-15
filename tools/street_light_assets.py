#!/usr/bin/env python3
"""The street light (docs/street-light.md; Tim, 2026-12-15): its loot, tag, recipe (DECIDED S2) and name. Its models and blockstate
come from tools/models/street_light.py. Run from the repo root (make_assets.py runs it too)."""
import json, os

ROOT = "common/src/main/resources"
ASSETS = f"{ROOT}/assets/wildcatter"
DATA = f"{ROOT}/data/wildcatter"
ns = "wildcatter"


def save_json(path, obj, indent=2):
	os.makedirs(os.path.dirname(path), exist_ok=True)
	with open(path, "w") as f:
		json.dump(obj, f, indent=indent)
		f.write("\n")


# drops itself (also when its pole goes)
save_json(f"{DATA}/loot_table/blocks/street_light.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
	"entries": [{"type": "minecraft:item", "name": f"{ns}:street_light"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# mined with a pickaxe, as the cutout and the cold-shrink termination
path = f"{ROOT}/data/minecraft/tags/block/mineable/pickaxe.json"
t = json.load(open(path))
t["values"] = [v for v in t["values"] if v != f"{ns}:street_light"] + [f"{ns}:street_light"]
save_json(path, t)

# DECIDED S2: an electric lamp (the light), three iron ingots (the arm and the housing), a copper ingot (the leads), a glass pane (the lens)
save_json(f"{DATA}/recipe/street_light.json", {"type": "minecraft:crafting_shaped", "category": "redstone",
	"pattern": ["III", "CL ", " G "],
	"key": {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "L": f"{ns}:electric_lamp", "G": "minecraft:glass_pane"},
	"result": {"id": f"{ns}:street_light", "count": 1}})

LANG = json.load(open(f"{ASSETS}/lang/en_us.json"))
LANG[f"block.{ns}.street_light"] = "Street Light (LED cobrahead, 93 W, photocontrol)"
save_json(f"{ASSETS}/lang/en_us.json", LANG)
