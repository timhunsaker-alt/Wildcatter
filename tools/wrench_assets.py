#!/usr/bin/env python3
"""The pipe wrench and the terminal screwdriver (docs/wrench.md, Tim 2026-12-02): their icons (Ludo art, tools/process_art.py), item
models, names and recipes.

Writes only: textures/item/pipe_wrench.png and terminal_screwdriver.png (copied from art/final), models/item and items for both,
their two lang entries, and data/wildcatter/recipe/pipe_wrench.json and terminal_screwdriver.json.

Run from the repo root: python3 tools/wrench_assets.py. tools/make_assets.py runs it at its end.
"""
import json, os, shutil

ROOT = "common/src/main/resources"
ASSETS = f"{ROOT}/assets/wildcatter"
DATA = f"{ROOT}/data/wildcatter"
ns = "wildcatter"
S_ = f"{ns}:steel_ingot"


def save_json(path, obj):
	os.makedirs(os.path.dirname(path), exist_ok=True)
	with open(path, "w") as f:
		json.dump(obj, f, indent=2)
		f.write("\n")


def run():
	for name in ("pipe_wrench", "terminal_screwdriver"):
		shutil.copy(f"art/final/{name}.png", f"{ASSETS}/textures/item/{name}.png")
		save_json(f"{ASSETS}/models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{ns}:item/{name}"}})
		save_json(f"{ASSETS}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{ns}:item/{name}"}})
	save_json(f"{DATA}/recipe/pipe_wrench.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
		"pattern": ["SS ", " S ", " I "], "key": {"S": S_, "I": "minecraft:iron_ingot"}, "result": {"id": f"{ns}:pipe_wrench", "count": 1}})
	save_json(f"{DATA}/recipe/terminal_screwdriver.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
		"pattern": ["S", "C", "T"], "key": {"S": S_, "C": "minecraft:copper_ingot", "T": "minecraft:stick"},
		"result": {"id": f"{ns}:terminal_screwdriver", "count": 1}})
	path = f"{ASSETS}/lang/en_us.json"
	names = json.load(open(path))
	names[f"item.{ns}.pipe_wrench"] = "Pipe Wrench (18 in)"
	names[f"item.{ns}.terminal_screwdriver"] = "Terminal Screwdriver (insulated)"
	save_json(path, names)


if __name__ == "__main__":
	run()
