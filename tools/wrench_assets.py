#!/usr/bin/env python3
"""The pipe wrench and the terminal screwdriver (docs/wrench.md, Tim 2026-12-02): their placeholder icons (until Ludo art is in
art/final), item models, names and recipes.

Writes only: textures/item/pipe_wrench_placeholder.png, textures/item/terminal_screwdriver_placeholder.png, models/item and items for
both, their two lang entries, and data/wildcatter/recipe/pipe_wrench.json and terminal_screwdriver.json.

Run from the repo root: python3 tools/wrench_assets.py. tools/make_assets.py runs it at its end.
"""
import json, os
from PIL import Image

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


def art(name):
	return name if os.path.exists(f"art/final/{name}.png") else f"{name}_placeholder"


def draw(name, pixels):
	"""A 16 x 16 icon from (x, y, colour) runs: placeholder art, drawn by script."""
	if os.path.exists(f"art/final/{name}.png"):
		return
	img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
	for x, y, c in pixels:
		img.putpixel((x, y), c)
	img.save(f"{ASSETS}/textures/item/{name}_placeholder.png")


def wrench_pixels():
	"""A straight pipe wrench on the diagonal: red cast handle, steel hook jaw and heel jaw with the adjusting nut at the top."""
	red, dark, steel, hi = (176, 44, 36, 255), (112, 26, 22, 255), (150, 152, 158, 255), (205, 208, 214, 255)
	out = []
	for i in range(3, 14):          # the handle, two pixels wide along the diagonal
		out += [(i, 16 - i, red), (i - 1, 16 - i, dark)]
	for x, y in ((12, 2), (13, 2), (14, 2), (14, 3), (13, 1), (11, 3), (12, 3)):   # the hook jaw
		out.append((x, y, steel))
	for x, y in ((10, 5), (11, 5), (11, 6), (12, 5)):                               # the heel jaw
		out.append((x, y, hi))
	out += [(10, 4, (190, 150, 60, 255)), (11, 4, (190, 150, 60, 255))]                # the knurled nut
	return out


def screwdriver_pixels():
	"""An insulated screwdriver on the diagonal: red and yellow handle, insulated shank, steel flat tip."""
	red, yellow, sleeve, steel = (196, 40, 32, 255), (232, 196, 40, 255), (200, 48, 40, 255), (176, 180, 188, 255)
	out = []
	for i in range(2, 7):            # the handle
		out += [(i, 15 - i, red), (i + 1, 15 - i, yellow if i % 2 else red)]
	for i in range(7, 12):           # the insulated shank
		out.append((i, 15 - i, sleeve))
	for i in range(12, 15):          # the bare tip
		out.append((i, 15 - i, steel))
	return out


def run():
	draw("pipe_wrench", wrench_pixels())
	draw("terminal_screwdriver", screwdriver_pixels())
	for name in ("pipe_wrench", "terminal_screwdriver"):
		save_json(f"{ASSETS}/models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{ns}:item/{art(name)}"}})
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
