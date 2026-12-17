#!/usr/bin/env python3
"""The insulators' models and blockstates (docs/multiblocks/poles.md; their caps' colours: docs/thin-wires-plan.md §9). Each mount of each
tier is one model, insulator_{tier}[_{mount}], with a child for each conductor in each standard (_{a|b|c|n|g}_{na|iec}) that only sets
the cap's texture (tools/conductor_art.py). Run from the repo root (make_assets.py runs it too)."""
import glob, json, os

ASSETS = "common/src/main/resources/assets/wildcatter"
ns = "wildcatter"
CONDUCTORS = "abcng"
STANDARDS = ("na", "iec")


def save_json(path, obj):
	os.makedirs(os.path.dirname(path), exist_ok=True)
	with open(path, "w") as f:
		json.dump(obj, f, indent=2)
		f.write("\n")


def cuboid(frm, to, texture):
	faces = {f: {"uv": [0, 0, 16, 16], "texture": texture} for f in ("north", "south", "east", "west", "up", "down")}
	return {"from": frm, "to": to, "faces": faces}


def insulator_mounts(tier):
	"""True-size insulators, in sixteenths of a metre (docs/multiblocks/poles.md). On an arm the pin stands on the cell's floor and
	the conductor sits 0.26 m up; on a pole-top pin everything is 0.3 m higher, on a strap down the pole; a 138 kV string of nine
	146 mm bells hangs 1.5 m from the crossbeam to its clamp at the bottom of the cell."""
	if tier == "hv":
		els = [cuboid([7, 23.2, 6.5], [9, 24, 9.5], "#pin")]                         # the yoke under the beam's clevis
		for k in range(9):
			top = 22.4 - k * 2.336
			els.append(cuboid([7.3, top - 1.0, 7.3], [8.7, top, 8.7], "#pin"))          # the bell's cap
			els.append(cuboid([5.97, top - 1.6, 5.97], [10.03, top - 1.0, 10.03], "#glaze"))   # its porcelain skirt, 254 mm
		els.append(cuboid([7.6, 1.2, 7.6], [8.4, 2.4, 8.4], "#pin"))                   # the socket clevis
		els.append(cuboid([7.2, 0, 6.0], [8.8, 1.2, 10.0], "#cap"))                    # the suspension clamp, with the conductor in it
		return {"hanging": els}
	def pin(lift):
		if tier == "lv":    # a secondary spool on its pin
			return [cuboid([7.8, lift, 7.8], [8.2, lift + 3, 8.2], "#pin"), cuboid([7.35, lift + 3, 7.35], [8.65, lift + 4.4, 8.65], "#glaze"),
				cuboid([7.25, lift + 3.5, 7.25], [8.75, lift + 3.9, 8.75], "#cap")]
		# an ANSI 55-5 pin insulator, 114 mm across, on its steel pin, the conductor tied in its top groove
		return [cuboid([7.8, lift, 7.8], [8.2, lift + 2.4, 8.2], "#pin"), cuboid([7.1, lift + 2.4, 7.1], [8.9, lift + 2.9, 8.9], "#glaze"),
			cuboid([7.3, lift + 2.9, 7.3], [8.7, lift + 4.0, 8.7], "#glaze"), cuboid([7.4, lift + 4.0, 7.4], [8.6, lift + 4.4, 8.6], "#cap")]
	strap = [cuboid([7.6, -8, 9.35], [8.4, 5.2, 9.7], "#pin"), cuboid([7.6, 4.8, 8.0], [8.4, 5.2, 9.7], "#pin")]   # the pole-top pin's strap
	return {"arm": pin(0), "pole_top": pin(4.8) + strap}


def model(name, pin, glaze, elements):
	"""The insulator with its conductors' children; its own cap is North America's A."""
	save_json(f"{ASSETS}/models/block/{name}.json", {"textures": {"pin": f"{ns}:block/{pin}", "glaze": f"{ns}:block/{glaze}",
		"cap": f"{ns}:block/insulator_cap_a_na", "particle": f"{ns}:block/{glaze}"}, "elements": elements})
	for key in CONDUCTORS:
		for std in STANDARDS:
			save_json(f"{ASSETS}/models/block/{name}_{key}_{std}.json", {"parent": f"{ns}:block/{name}", "textures": {"cap": f"{ns}:block/insulator_cap_{key}_{std}"}})


for old in glob.glob(f"{ASSETS}/models/block/insulator_*.json"):
	os.remove(old)
# the older one-block insulators: a post with one to three discs
for tier, discs in (("lv", [(3, 5)]), ("dist", [(3, 5), (6, 8)]), ("hv", [(2, 4), (5, 7), (8, 10)])):
	wide = 5 if tier != "hv" else 4
	model(f"insulator_{tier}", "insulator_pin", f"insulator_glaze_{tier}", [cuboid([7, 0, 7], [9, 10, 9], "#pin")]
		+ [cuboid([wide, lo, wide], [16 - wide, hi, 16 - wide], "#glaze") for lo, hi in discs] + [cuboid([6, 10, 6], [10, 13, 10], "#cap")])
	# Phase 4.5e, true size (docs/multiblocks/poles.md): on a crossarm, on a pole-top pin, or a 138 kV string hanging from a crossbeam
	sized = insulator_mounts(tier)
	for mount, elements in sized.items():
		model(f"insulator_{tier}_{mount}", "mat/mat_galvanized", "mat/mat_porcelain_brown", elements)
	save_json(f"{ASSETS}/blockstates/insulator_{tier}.json", {"variants": {
		f"colours={std},conductor={key},mount={mount}": {"model": f"{ns}:block/insulator_{tier}{'_' + mount if mount in sized else ''}_{key}_{std}"}
		for std in STANDARDS for key in CONDUCTORS for mount in ("legacy", "arm", "pole_top", "hanging")}})
	save_json(f"{ASSETS}/items/insulator_{tier}.json", {"model": {"type": "minecraft:model", "model": f"{ns}:block/insulator_{tier}_a_na"}})
