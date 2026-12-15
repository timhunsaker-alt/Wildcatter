"""The floodlight (docs/yard-light.md; Tim, 2026-12-15): a Lithonia RSXF2 LED flood, drawn aiming north in the existing materials (no
new textures), in three mounts (DECIDED Y4 (a)):
- the head, 719 x 340 mm and 76 mm thick (RSXF2 spec sheet), its lens on the face that aims and heat-sink fins on its back, turned
  about its trunnion 45 degrees *(proposed aim: the sheet allows any aim in 5 degree steps)*: below horizontal on a wall or a ceiling,
  above it on a floor;
- on a wall (the wall south of the cell): a wall plate and the tilt arm out to the head's back, 193 mm of arm height in the sheet;
- on a floor or a ceiling: the steel yoke, a base plate, a post, a cross bar and two arms up (down) to the head's trunnions, about
  0.45 m *(proposed: the sheet's text gives no yoke drawing)*;
- a twist-lock photocell (about 85 mm across, 65 mm tall, as the street light's) on the arm or the yoke's cross bar.
Each mount unlit and lit (the lens); the blockstate turns them to the four facings.
"""
import gearlib as g

L, W, T = 0.719, 0.340, 0.076   # the head: length (across, x), width, body thickness (RSXF2)
FINS = 5


def head(M, pivot, deg, lit):
	"""The head centred on its trunnion at `pivot`, lens to the north, turned `deg` about x (negative: lens tips down)."""
	px, py, pz = pivot
	rot = ("x", deg, pivot)
	x0, x1 = px - L / 2, px + L / 2
	M.box((x0, py - W / 2, pz - T / 2), (x1, py + W / 2, pz + T / 2), "grey", rot=rot)
	# the lens on the aiming face, inset from the frame
	M.box((x0 + 0.03, py - W / 2 + 0.03, pz - T / 2 - 0.008), (x1 - 0.03, py + W / 2 - 0.03, pz - T / 2), "bulb" if lit else "polymer", rot=rot)
	# heat-sink fins along its back
	for k in range(FINS):
		y = py - W / 2 + 0.04 + k * (W - 0.08) / (FINS - 1)
		M.box((x0 + 0.02, y - 0.006, pz + T / 2), (x1 - 0.02, y + 0.006, pz + T / 2 + 0.03), "grey", rot=rot)


def photocell(M, x, z, top):
	"""A twist-lock photocell on its receptacle, standing on a surface at height `top`."""
	M.cylinder("y", (x, z), 0.05, top, top + 0.01, "galv", 12)
	M.cylinder("y", (x, z), 0.0425, top + 0.01, top + 0.075, "polymer", 12)


def wall(lit):
	M = g.model(f"floodlight_wall{'_lit' if lit else ''}")
	pivot = (0.5, 0.55, 0.55)
	M.box((0.42, 0.40, 0.98), (0.58, 0.70, 1.0), "galv")                 # the wall plate
	M.box((0.47, 0.52, 0.60), (0.53, 0.58, 0.98), "grey")                # the tilt arm out to the head's back
	M.box((0.455, 0.505, 0.58), (0.545, 0.595, 0.62), "galv")            # its knuckle
	photocell(M, 0.5, 0.82, 0.58)
	head(M, pivot, -45, lit)
	M.collide((0.1, 0.25, 0.2), (0.9, 0.85, 1.0))
	return M


def yoke(lit, ceiling):
	M = g.model(f"floodlight_{'ceiling' if ceiling else 'floor'}{'_lit' if lit else ''}")
	def y(v):   # drawn for the floor; a ceiling mount is the same, upside down
		return 1.0 - v if ceiling else v
	def box(a, b, tex):
		M.box((a[0], min(y(a[1]), y(b[1])), a[2]), (b[0], max(y(a[1]), y(b[1])), b[2]), tex)
	box((0.40, 0.0, 0.40), (0.60, 0.012, 0.60), "galv")                  # the base plate
	box((0.47, 0.012, 0.47), (0.53, 0.12, 0.53), "grey")                 # the post
	box((0.10, 0.12, 0.47), (0.90, 0.15, 0.53), "grey")                  # the yoke's cross bar
	for x in (0.10, 0.87):                                               # its two arms, up to the trunnions
		box((x, 0.15, 0.47), (x + 0.03, 0.48, 0.53), "grey")
		M.cylinder("x", (y(0.45), 0.5), 0.03, x - 0.005, x + 0.035, "galv", 8)   # the trunnion knob
	if ceiling:
		M.cylinder("y", (0.30, 0.5), 0.05, 1.0 - 0.15 - 0.01, 1.0 - 0.15, "galv", 12)   # under the bar: its receptacle and cell
		M.cylinder("y", (0.30, 0.5), 0.0425, 1.0 - 0.15 - 0.075, 1.0 - 0.15 - 0.01, "polymer", 12)
	else:
		photocell(M, 0.30, 0.5, 0.15)
	head(M, (0.5, y(0.45), 0.5), -45 if ceiling else 45, lit)
	M.collide((0.1, y(0.0), 0.1), (0.9, y(0.62), 0.9))
	return M


LOOKS = [wall(False), wall(True), yoke(False, False), yoke(True, False), yoke(False, True), yoke(True, True)]
for i, look in enumerate(LOOKS):
	look.export_args = {"blockstate": False, "item": "floodlight" if i == 0 else False}
M = LOOKS[0]
EXPORT = M.export_args
EXTRA = LOOKS[1:]


def after():
	g.save_blockstate("floodlight", {f"face={face},facing={facing},lit={lit}": {
		"model": f"wildcatter:block/floodlight_{face}{'_lit' if lit == 'true' else ''}/p0", **({"y": rot} if rot else {})}
		for face in ("floor", "wall", "ceiling") for lit in ("false", "true") for facing, rot in g.ROT.items()})
