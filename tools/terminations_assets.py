#!/usr/bin/env python3
"""Phase 24b, cable terminations and the riser guard (docs/phase24b-build-plan.md): loot, tags, recipes and names for termination_hv
and termination_dist, the riser guard's name and recipe, and the guard's parts in the blockstates of cable_mv, cable_dist and cable_hv
(the `guarded` property: the side the pole is on). Their models come from tools/models/terminations.py. Run from the repo root
(make_assets.py runs it too, after it writes the cables' blockstates). The recipes are *(proposed)*: each is built from the parts the
real one is (the cable, an insulator's shed material, a copper lug; steel channel for the guard)."""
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


def tag(t_name, names):
	path = f"{ROOT}/data/minecraft/tags/block/{t_name}.json"
	t = json.load(open(path))
	wanted = [f"{ns}:{n}" for n in names]
	t["values"] = [v for v in t["values"] if v not in wanted] + wanted
	save_json(path, t)


loot("termination_hv", True)
loot("termination_dist", False)
tag("mineable/pickaxe", ("termination_hv", "termination_dist"))
tag("needs_stone_tool", ("termination_hv",))

S_ = f"{ns}:steel_ingot"
# the 138 kV termination: the cable's end, two strings' worth of composite sheds (the insulators), a copper lug and a steel plate
shapeless("termination_hv", [f"{ns}:cable_hv", f"{ns}:insulator_hv", f"{ns}:insulator_hv", "minecraft:copper_ingot", S_], "termination_hv")
# the 15 kV cold-shrink kit: the cable's end, a pin insulator's worth of skirts, a copper lug
shapeless("termination_dist", [f"{ns}:cable_dist", f"{ns}:insulator_dist", "minecraft:copper_ingot"], "termination_dist")
# the riser guard: 8 ft of steel U-channel and its straps
shaped("riser_guard", ["S S", "S S", "SIS"], {"S": S_, "I": "minecraft:iron_nugget"}, "riser_guard")

# the guard drawn on a guarded riser cable, turned to the side its pole is on (the model is drawn for a pole to the north)
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
for cable in ("cable_mv", "cable_dist", "cable_hv"):
	path = f"{ASSETS}/blockstates/{cable}.json"
	bs = json.load(open(path))
	parts = [p for p in bs["multipart"] if "guarded" not in json.dumps(p.get("when", {}))]
	for side, y in ROT.items():
		parts.append({"when": {"guarded": side}, "apply": {"model": f"{ns}:block/riser_guard/p0", **({"y": y} if y else {})}})
	bs["multipart"] = parts
	save_json(path, bs)

LANG = json.load(open(f"{ASSETS}/lang/en_us.json"))
LANG.update({
	f"block.{ns}.termination_hv": "Cable Termination (HV outdoor, composite, one phase)",
	f"block.{ns}.termination_dist": "Cold-Shrink Cable Termination (distribution, one phase)",
	f"item.{ns}.riser_guard": "Riser Guard (U-guard, 8 ft)",
})
save_json(f"{ASSETS}/lang/en_us.json", LANG)
