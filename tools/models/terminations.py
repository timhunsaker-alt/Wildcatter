"""Phase 24b, cable terminations and the riser guard (docs/phase24b-build-plan.md, docs/multiblocks/terminations.md), each drawn facing
north in the existing materials (no new textures):
- termination_hv, 1 x 2 x 1: a 138 kV outdoor composite termination (NKT TD 123-145, about 1.955 m): the mounting plate and the
  stress-cone housing in the base cell, the grey silicone sheds on their core, the top cap and the line lug (its palm to the front,
  0.95 of the upper cell up, where a lead lands);
- termination_dist, one block hung on a pole (the pole the next cell south when it faces north): a 15 kV cold-shrink termination
  (3M QT-II, about 0.25 m): the cable up from the cell below, the grey stress-relief tube with four skirts, the lug on top at 0.85,
  and its bracket back to the pole;
- both wear a band of phase tape in their phase's colour in the world's standard: the piece with the tape has a child for each phase and
  standard that only sets the tape's texture (docs/thin-wires-plan.md §9);
- riser_guard: the U-guard over a cable riser, drawn as one cell of it for a pole to the north (the guard on the cable's south side,
  open toward the pole, its flanges at the pole's face, a strap in each cell); applied to cable_dist, cable_mv and cable_hv by the
  `guarded` blockstate (tools/terminations_assets.py adds the parts to their blockstates).
"""
import json
import os

import gearlib as g
import linelib as l
import mlib


# ---- termination_hv ---------------------------------------------------------------------------------------------------------------
M = l.model("termination_hv", mlib.footprint_box(1, 2, 1, 0, 0), "galv")
TAPE = "block/insulator_cap_a_na"   # the phase tape: North America's A (the item's too) until a child sets its own
M.textures["tape"] = TAPE
C = (0.5, 0.5)
M.box((0.25, 0.0, 0.25), (0.75, 0.05, 0.75), "galv")                              # the mounting plate
for x, z in ((0.3, 0.3), (0.7, 0.3), (0.3, 0.7), (0.7, 0.7)):
	M.box((x - 0.02, 0.05, z - 0.02), (x + 0.02, 0.08, z + 0.02), "brass")      # its bolts
M.cylinder("y", C, 0.11, 0.05, 0.48, "galv", 12)                                  # the stress-cone housing
M.cylinder("y", C, 0.114, 0.38, 0.45, "tape", 12, caps=False)                     # the phase tape round it
M.cylinder("y", C, 0.14, 0.48, 0.53, "galv", 12)                                  # its flange
M.decal((0.44, 0.2, 0.388), (0.56, 0.32, 0.39), "nameplate", "north", "galv")
M.cylinder("y", C, 0.065, 0.53, 1.82, "polymer", 10)                              # the composite core
y, k = 0.6, 0
while y < 1.76:
	M.cylinder("y", C, 0.2 if k % 2 == 0 else 0.155, y, y + 0.02, "polymer", 12)  # the sheds, large and small alternating
	y += 0.065
	k += 1
M.cylinder("y", C, 0.1, 1.82, 1.88, "galv", 12)                                   # the top cap
M.cylinder("y", C, 0.03, 1.88, 1.93, "copper", 8)                                 # the stem
M.box((0.47, 1.9, 0.3), (0.53, 1.98, 0.5), "copper")                              # the lug's palm, to the front
M.box((0.48, 1.93, 0.33), (0.52, 1.95, 0.36), "brass")                            # its bolt
M.collide((0.3, 0.0, 0.3), (0.7, 1.95, 0.7))
EXPORT = dict(blockstate=True, item=True)   # facing and piece; after() adds its tape's colour


# ---- termination_dist -------------------------------------------------------------------------------------------------------------
def dist():
	D = l.model("termination_dist", [(0, 0, 0)], "polymer")
	D.textures["tape"] = TAPE
	D.cylinder("y", C, 0.045, 0.0, 0.36, "rubber", 10)                            # the cable, up from the riser below
	D.cylinder("y", C, 0.05, 0.16, 0.24, "tape", 10, caps=False)                  # the phase tape round it, below the clamp
	D.cylinder("y", C, 0.052, 0.36, 0.78, "polymer", 10)                          # the cold-shrink stress-relief tube
	for y in (0.45, 0.53, 0.61, 0.69):
		D.cylinder("y", C, 0.1, y, y + 0.02, "polymer", 12)                       # the four skirts
	D.cylinder("y", C, 0.026, 0.78, 0.84, "copper", 8)                            # the lug's barrel
	D.box((0.48, 0.82, 0.42), (0.52, 0.88, 0.5), "copper")                        # its palm
	D.box((0.47, 0.3, 0.545), (0.53, 0.36, 1.0), "galv")                          # the bracket back to the pole
	D.cylinder("y", C, 0.06, 0.3, 0.36, "galv", 10)                               # its clamp round the cable
	return D


DIST = dist()
DIST.export_args = {"blockstate": False, "item": True}


# ---- riser_guard ------------------------------------------------------------------------------------------------------------------
def guard():
	G = l.model("riser_guard", [(0, 0, 0)], "grey")
	G.box((0.22, 0.0, 0.78), (0.78, 1.0, 0.8), "grey")                            # the back of the U, over the cable
	G.box((0.2, 0.0, 0.02), (0.22, 1.0, 0.8), "grey")                             # its sides, back to the pole
	G.box((0.78, 0.0, 0.02), (0.8, 1.0, 0.8), "grey")
	G.box((0.08, 0.0, 0.0), (0.22, 1.0, 0.02), "grey")                            # the flanges at the pole's face
	G.box((0.78, 0.0, 0.0), (0.92, 1.0, 0.02), "grey")
	G.box((0.19, 0.46, 0.8), (0.81, 0.52, 0.815), "galv")                         # the strap
	for x in (0.13, 0.87):
		G.box((x - 0.02, 0.47, -0.005), (x + 0.02, 0.51, 0.0), "galv")          # its lag bolts
	return G


GUARD = guard()
GUARD.export_args = {"blockstate": False, "item": True}

EXTRA = [DIST, GUARD]


def after():
	"""Both blockstates: each part as it faces, the piece with the tape by phase and standard too."""
	for name, pieces in (("termination_hv", 2), ("termination_dist", 1)):
		variants = {}
		for facing, y in g.ROT.items():
			turn = {"y": y} if y else {}
			for std in ("na", "iec"):
				for phase in "abc":
					mlib._save(f"{mlib.ASSETS}/models/block/{name}/p0_{phase}_{std}.json", {"parent": f"wildcatter:block/{name}/p0",
						"textures": {"tape": f"wildcatter:block/insulator_cap_{phase}_{std}"}})
					variants[f"colours={std},conductor={phase},facing={facing}" + (",piece=0" if pieces > 1 else "")] = {
						"model": f"wildcatter:block/{name}/p0_{phase}_{std}", **turn}
			if pieces > 1:
				variants[f"facing={facing},piece=1"] = {"model": f"wildcatter:block/{name}/p1", **turn}
		g.save_blockstate(name, variants)
