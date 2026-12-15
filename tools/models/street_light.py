"""The street light (docs/street-light.md; Tim, 2026-12-15): an LED cobrahead roadway luminaire on a pipe arm, the Cooper Streetworks
Archeon Large (ARCH-L), hung on a wood pole's side, drawn facing north with its pole the next cell south (as termination_dist), in the
existing materials (no new textures):
- the arm's clamp plate on the pole's face (about 0.09 m in from the cell edge's far side: a pole's radius near its top) with two
  through-bolts;
- the pipe arm, 2 in pipe (2-3/8 in, 60 mm OD, what the slipfitter takes), out from the pole to the housing's slipfitter, about 1 m
  *(proposed: drawn length)*;
- the housing, 904 x 368 x 124 mm (ARCH-L dimension drawing), grey, its nose reaching past the cell's front;
- the lens under it: lit (the bulb material) while the light is on, grey polymer while it is off;
- the twist-lock photocontrol (ANSI C136.10) on top, about 85 mm across and 65 mm tall *(proposed: a typical C136.10 control)*, on its
  receptacle.
Two looks, unlit and lit; the blockstate turns them to the four facings.
"""
import gearlib as g

ARM_Y = 0.62                    # the arm's centre line, so the housing hangs in the cell's upper half
POLE_FACE_Z = 1.41              # the pole's face: its centre 1.5 (the next cell's middle), about 0.09 m radius near its top
HOUSING = (0.904, 0.368, 0.124)  # length, width, height (ARCH-L)
SLIP_Z = 0.40                   # the housing's back (the slipfitter's end) in the cell
L, W, H = HOUSING


def look(lit):
	M = g.model(f"street_light{'_lit' if lit else ''}")
	# the clamp plate on the pole and its two through-bolts
	M.box((0.43, ARM_Y - 0.12, POLE_FACE_Z - 0.02), (0.57, ARM_Y + 0.12, POLE_FACE_Z), "galv")
	for dy in (-0.09, 0.09):
		M.cylinder("z", (0.5, ARM_Y + dy), 0.012, POLE_FACE_Z - 0.04, POLE_FACE_Z - 0.02, "galv", 6)
	# the pipe arm, out from the pole to the slipfitter
	M.pipe([(0.5, ARM_Y, POLE_FACE_Z - 0.02), (0.5, ARM_Y, SLIP_Z - 0.06)], 2, "galv")
	# the housing: the slipfitter's end at the back, the nose reaching past the cell's front
	y0 = ARM_Y - 0.07
	M.box((0.5 - W / 2, y0, SLIP_Z - L), (0.5 + W / 2, y0 + H, SLIP_Z), "grey")
	M.box((0.5 - W / 2 + 0.02, y0 + H, SLIP_Z - L + 0.04), (0.5 + W / 2 - 0.02, y0 + H + 0.012, SLIP_Z - 0.04), "grey")   # its domed lid
	# the lens, under the housing's front
	M.box((0.5 - W / 2 + 0.035, y0 - 0.015, SLIP_Z - L + 0.06), (0.5 + W / 2 - 0.035, y0, SLIP_Z - 0.32), "bulb" if lit else "polymer")
	# the photocontrol on its twist-lock receptacle, on the lid
	top = y0 + H + 0.012
	pz = SLIP_Z - 0.2
	M.cylinder("y", (0.5, pz), 0.05, top, top + 0.01, "galv", 12)
	M.cylinder("y", (0.5, pz), 0.0425, top + 0.01, top + 0.075, "polymer", 12)
	M.collide((0.5 - W / 2, y0 - 0.015, 0.0), (0.5 + W / 2, top + 0.075, 1.0))
	return M


LOOKS = g.single([look(False), look(True)], True)
M = LOOKS[0]
EXPORT = M.export_args
EXTRA = LOOKS[1:]


def after():
	g.save_blockstate("street_light", {f"facing={facing},lit={lit}": {"model": f"wildcatter:block/street_light{'_lit' if lit == 'true' else ''}/p0",
		**({"y": y} if y else {})} for lit in ("false", "true") for facing, y in g.ROT.items()})
