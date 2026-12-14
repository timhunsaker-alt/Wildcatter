#!/usr/bin/env python3
"""Phase 24c, ungrounded systems (docs/phase24c-build-plan.md): loot, tags, recipes and names for the delta-wye unit substation, the
grounding bank, the HRG cabinet and the ground detector. Their models and the two placeholder textures come from
tools/models/ungrounded.py. Run from the repo root (make_assets.py runs it too). The recipes are *(proposed)*: each is built from
the parts the real one is (a transformer, a resistor, a relay, lamps)."""
import json, os

ROOT = "common/src/main/resources"
ASSETS = f"{ROOT}/assets/wildcatter"
DATA = f"{ROOT}/data/wildcatter"
ns = "wildcatter"


def save_json(path, obj):
	os.makedirs(os.path.dirname(path), exist_ok=True)
	with open(path, "w") as f:
		json.dump(obj, f, indent=2)
		f.write("\n")


def shaped(name, pattern, key, result, count=1):
	save_json(f"{DATA}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "redstone",
		"pattern": pattern, "key": key, "result": {"id": f"{ns}:{result}", "count": count}})


def shapeless(name, ingredients, result, count=1):
	save_json(f"{DATA}/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "redstone",
		"ingredients": ingredients, "result": {"id": f"{ns}:{result}", "count": count}})


def loot(name, big):
	conditions = [{"condition": "minecraft:survives_explosion"}]
	if big:
		conditions.append({"condition": "minecraft:block_state_property", "block": f"{ns}:{name}", "properties": {"piece": "0"}})
	save_json(f"{DATA}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
		"entries": [{"type": "minecraft:item", "name": f"{ns}:{name}"}], "conditions": conditions}]})


def tags(names):
	for t_name in ("mineable/pickaxe", "needs_stone_tool"):
		path = f"{ROOT}/data/minecraft/tags/block/{t_name}.json"
		t = json.load(open(path))
		wanted = [f"{ns}:{n}" for n in names]
		t["values"] = [v for v in t["values"] if v not in wanted] + wanted
		save_json(path, t)


BIG = ("unit_substation_delta", "grounding_bank_mv", "hrg_480")
for name in BIG:
	loot(name, True)
loot("ground_detector_480", False)
tags(BIG + ("ground_detector_480",))

S_ = f"{ns}:steel_ingot"
# the delta-wye unit: the wye-wye unit rewound (its primary reconnected in delta)
shapeless("unit_substation_delta", [f"{ns}:unit_substation", "minecraft:copper_ingot"], "unit_substation_delta")
# the bank: a distribution transformer (the zig-zag) and the resistor's grids (iron bars) in a steel box
shaped("grounding_bank_mv", ["SBS", "TCT", "SIS"], {"S": S_, "B": "minecraft:iron_bars", "T": f"{ns}:pole_transformer_mv", "C": "minecraft:copper_block",
	"I": "minecraft:iron_block"}, "grounding_bank_mv")
# the HRG cabinet: the small zig-zag (a dry-type), the resistor's grids and the alarm relay (redstone)
shaped("hrg_480", ["SBS", "SDS", "SRS"], {"S": S_, "B": "minecraft:iron_bars", "D": f"{ns}:dry_type_transformer", "R": "minecraft:redstone"}, "hrg_480")
# the ground detector: three lamps in a small steel box
shapeless("ground_detector_480", [S_, "minecraft:glass_pane", "minecraft:glass_pane", "minecraft:glass_pane", "minecraft:glowstone_dust",
	"minecraft:copper_ingot"], "ground_detector_480")

LANG = json.load(open(f"{ASSETS}/lang/en_us.json"))
LANG.update({
	f"block.{ns}.unit_substation_delta": "Unit Substation, Delta-Wye (MV delta / 480Y/277 V, 1000 kVA)",
	f"block.{ns}.grounding_bank_mv": "Grounding Bank (MV zig-zag, 400 A 10 s resistor)",
	f"block.{ns}.hrg_480": "High-Resistance Grounding Cabinet (480 V, 5 A)",
	f"block.{ns}.ground_detector_480": "Ground Detector Lamps (480 V)",
})
save_json(f"{ASSETS}/lang/en_us.json", LANG)
