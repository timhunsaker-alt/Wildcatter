#!/usr/bin/env python3
"""The floodlight (docs/yard-light.md; Tim, 2026-12-15): its loot, tag, recipe (DECIDED Y5 (a)) and name. Its models and blockstate
come from tools/models/floodlight.py. Run from the repo root (make_assets.py runs it too)."""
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


# drops itself (also when what holds it goes)
save_json(f"{DATA}/loot_table/blocks/floodlight.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
	"entries": [{"type": "minecraft:item", "name": f"{ns}:floodlight"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# mined with a pickaxe, as the street light
path = f"{ROOT}/data/minecraft/tags/block/mineable/pickaxe.json"
t = json.load(open(path))
t["values"] = [v for v in t["values"] if v != f"{ns}:floodlight"] + [f"{ns}:floodlight"]
save_json(path, t)

# DECIDED Y5 (a): an electric lamp (the light), three iron ingots (the body), a copper ingot (the leads), a glass pane (the lens),
# a steel ingot (the yoke)
save_json(f"{DATA}/recipe/floodlight.json", {"type": "minecraft:crafting_shaped", "category": "redstone",
	"pattern": ["III", "CLS", " G "],
	"key": {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "L": f"{ns}:electric_lamp", "S": f"{ns}:steel_ingot", "G": "minecraft:glass_pane"},
	"result": {"id": f"{ns}:floodlight", "count": 1}})

LANG = json.load(open(f"{ASSETS}/lang/en_us.json"))
LANG[f"block.{ns}.floodlight"] = "Floodlight (LED, 187 W, photocontrol)"
save_json(f"{ASSETS}/lang/en_us.json", LANG)
