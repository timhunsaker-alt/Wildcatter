"""The 1,000 hp land rig at true size (docs/multiblocks/land-rig.md), each part drawn facing north from its own main cell (the
cell lists match RigPartBlock's footprints). The hole is 4 cells east and south of the substructure's main cell.

- rig_substructure, 9 x 6 x 9: two box-girder side boxes 2 m wide, the drill floor 6 m up with its checker plate, the rotary
  table over the hole, handrails, a ladder, the driller's console;
- rig_mast, 3 x 43 x 3 on the floor: four legs round the top drive's path, girts every 3 m and braces (the V-door's bottom bay
  open), the top drive's guide beam 0.6 m behind the well, the racking board 27 m up on the V-door (north) side, the crown block;
- rig_drawworks, 6 x 3 x 3 on the floor behind the hole: skid, disc brakes, the drum's frame and guard (the drum turns), the
  gear case and the 1,000 hp AC motor;
- mud_pump, 5 x 3 x 3: skid, the fluid end with its manifolds and pulsation dampener, the power end, the AC motor on its stand,
  and on the south side the belts with the motor sheave and the bull wheel (both turn) under an open guard;
- mud_tanks, 3 x 3 x 12: two compartments, the walkway and handrails on top, the shale shaker, agitators;
- rig_drive_house, 12 x 4 x 4: a 40 ft container on skids with its doors, louvres and roof air conditioners, the 4.16 kV cable
  termination box with its danger sign on the west end.
Turning parts (rotors, centred on their blocks): the top drive (an NOV TDS-10SH, docs/top-drive-plan.md) in seven parts that ride
the head (the turning quill and IBOPs; gearbox and pipe handler; motor and swivel; bail and hook; traveling block; the links' two
halves and the elevator), the drill line, the land rig's 5 in pipe and its tool joints, the mud pump's motor sheave and bull wheel,
the drawworks drum."""
import math
import mlib
import plantlib as g

TEX = dict(g.TEX)
PAINT, FRAME = "engine", "grey"


def model(name, cells):
	return mlib.Model(name, cells, dict(TEX), TEX[PAINT])


def strut(M, a, b, w, tex, axis):
	"""A member from a to b, w square, turned about `axis` ("x": a and b differ in y and z; "z": in x and y), in pieces of a
	metre or less so each fits its cell's model."""
	n = max(1, math.ceil(math.dist(a, b) / 1.0))
	for k in range(n):
		p = [a[i] + (b[i] - a[i]) * k / n for i in range(3)]
		q = [a[i] + (b[i] - a[i]) * (k + 1) / n for i in range(3)]
		m = [(p[i] + q[i]) / 2 for i in range(3)]
		length = math.dist(p, q)
		if axis == "x":
			deg = math.degrees(math.atan2(q[2] - p[2], q[1] - p[1]))
		else:
			deg = -math.degrees(math.atan2(q[0] - p[0], q[1] - p[1]))
		M.box((m[0] - w / 2, m[1] - length / 2, m[2] - w / 2), (m[0] + w / 2, m[1] + length / 2, m[2] + w / 2), tex, rot=(axis, deg, tuple(m)))


# ---- the substructure ------------------------------------------------------------------------------------------------------------
SUB_CELLS = [(0, 0, 0)] + [(x, y, z) for y in range(6) for z in range(9) for x in range(9) if (y == 5 or x <= 1 or x >= 7) and (x, y, z) != (0, 0, 0)]
SUB = model("rig_substructure", SUB_CELLS)
for x0 in (0.0, 7.0):   # the side boxes
	SUB.box((x0, 0.0, 0.0), (x0 + 2.0, 0.8, 9.0), PAINT)                       # the bottom box
	SUB.box((x0, 4.2, 0.0), (x0 + 2.0, 5.0, 9.0), PAINT)                       # the top box under the floor
	for z in (0.0, 2.9, 5.8, 8.7):
		for x in (x0 + 0.05, x0 + 1.65):
			SUB.box((x, 0.8, z), (x + 0.3, 4.2, z + 0.3), PAINT)               # the posts
	outer = x0 + 0.02 if x0 == 0 else x0 + 1.98
	for z1, z2 in ((0.3, 2.9), (3.2, 5.8), (6.1, 8.7)):
		strut(SUB, (outer, 0.8, z1), (outer, 4.2, z2), 0.12, FRAME, "x")       # braces on the outer face
	SUB.ladder(x0 + 1.0, 0.0 if x0 == 0 else 9.0, 0.0, 6.0, -1 if x0 == 0 else 1, "galv")
for z in (0.2, 2.4, 4.5, 6.6, 8.6):
	SUB.box((0.0, 5.0, z - 0.15), (9.0, 5.7, z + 0.15), PAINT)                 # the floor beams
SUB.box((0.0, 5.75, 0.0), (9.0, 5.95, 3.8), "checker")                         # the drill floor, open round the rotary table
SUB.box((0.0, 5.75, 5.2), (9.0, 5.95, 9.0), "checker")
SUB.box((0.0, 5.75, 3.8), (3.8, 5.95, 5.2), "checker")
SUB.box((5.2, 5.75, 3.8), (9.0, 5.95, 5.2), "checker")
SUB.ring("y", (4.5, 4.5), 0.7, 5.6, 6.0, 0.4, "iron", sides=16)               # the rotary table and its master bushing
SUB.ring("y", (4.5, 4.5), 0.3, 6.0, 6.05, 0.06, "brass", sides=12)
SUB.box((7.3, 5.95, 6.4), (8.4, 6.9, 7.3), "dark")                             # the driller's console
SUB.box((7.35, 6.9, 6.45), (8.35, 6.95, 7.25), "checker")
for k in range(3):
	SUB.cylinder("x", (6.6, 6.6 + k * 0.3), 0.06, 7.25, 7.3, "brass", 10)
	SUB.decal((7.24, 6.55, 6.55 + k * 0.3), (7.25, 6.65, 6.65 + k * 0.3), "gauge", "west", "brass")
SUB.handrail([(0.1, 0.1), (0.1, 8.9), (8.9, 8.9), (8.9, 0.1), (6.0, 0.1)], 5.95, "galv", height=1.0)   # within reach of the floor cells
SUB.decal((2.02, 2.0, 3.5), (2.03, 3.0, 5.5), "danger", "east", PAINT)          # on the inner face of the west box, at the cellar
SUB.collide((0.0, 0.0, 0.0), (2.0, 5.0, 9.0))
SUB.collide((7.0, 0.0, 0.0), (9.0, 5.0, 9.0))
SUB.collide((0.0, 5.0, 0.0), (9.0, 6.0, 9.0))

# ---- the mast ------------------------------------------------------------------------------------------------------------------------
MAST_CELLS = [(0, 0, 0)] + [(lx, y, lz) for y in range(42) for lx, lz in ((0, 0), (2, 0), (0, 2), (2, 2)) if (y, lx, lz) != (0, 0, 0)] + [(x, 42, z) for z in range(3) for x in range(3)]
MAST = model("rig_mast", MAST_CELLS)
LEGS = ((0.2, 0.2), (2.55, 0.2), (0.2, 2.55), (2.55, 2.55))
for lx, lz in LEGS:
	MAST.box((lx, 0.0, lz), (lx + 0.25, 42.0, lz + 0.25), PAINT)
	MAST.box((lx - 0.1, 0.0, lz - 0.1), (lx + 0.35, 0.1, lz + 0.35), "iron")   # the shoe on the floor
for y in range(3, 42, 3):   # girts on every face, and a brace across each face below them
	for z in (0.3, 2.65):
		MAST.box((0.45, y - 0.08, z - 0.06), (2.55, y + 0.08, z + 0.06), PAINT)
		if not (z == 0.3 and y == 3):   # the V-door's bottom bay is open: pipe comes up through it, the links tilt into it
			strut(MAST, (0.45, y - 3 + 0.1, z), (2.55, y - 0.1, z), 0.08, FRAME, "z")
	for x in (0.3, 2.65):
		MAST.box((x - 0.06, y - 0.08, 0.45), (x + 0.06, y + 0.08, 2.55), PAINT)
		if x == 0.3:   # braces on the west face; the east face is left open for the racking fingers' view
			strut(MAST, (x, y - 3 + 0.1, 0.45), (x, y - 0.1, 2.55), 0.08, FRAME, "x")
# the top drive's guide beam (TDS-10SH: the well's centre 599 mm from the torque frame anchor, 523 mm guide beam spacing), its
# front flange facing the well, tied back to the girts behind it
GB = 1.5 + 0.599                                                             # the beam's centre line, z (the well is at 1.5)
for y in (1.0, 10.0, 20.0, 30.0, 40.0):   # the guide beam's tiebacks
	MAST.box((1.3, y, GB + 0.07), (1.7, y + 0.15, 2.59), "iron")
MAST.box((1.2385, 0.5, GB - 0.07), (1.7615, 41.5, GB - 0.05), "steel")      # the front flange, where the dolly's rollers run
MAST.box((1.48, 0.5, GB - 0.05), (1.52, 41.5, GB + 0.05), "steel")          # the web
MAST.box((1.2385, 0.5, GB + 0.05), (1.7615, 41.5, GB + 0.07), "steel")      # the back flange
MAST.box((0.0, 27.0, -0.9), (3.0, 27.12, 0.3), "checker")                    # the racking board, 27 m up on the V-door side
MAST.box((0.05, 27.12, -0.9), (0.1, 28.1, 0.3), "galv")
MAST.box((2.9, 27.12, -0.9), (2.95, 28.1, 0.3), "galv")
MAST.box((0.05, 27.12, -0.9), (2.95, 28.1, -0.85), "galv")
MAST.box((0.0, 42.0, 0.0), (3.0, 42.3, 3.0), PAINT)                           # the crown deck
for z in (1.0, 1.6, 2.2):
	MAST.cylinder("x", (42.75, z), 0.45, 0.7, 2.3, "iron", 14)                # the crown's sheaves
MAST.box((0.5, 42.3, 0.5), (2.5, 42.4, 2.5), "dark")
MAST.handrail([(0.1, 0.1), (0.1, 2.9), (2.9, 2.9), (2.9, 0.1), (0.1, 0.1)], 42.3, "galv")
for lx, lz in LEGS:
	MAST.collide((lx, 0.0, lz), (lx + 0.25, 42.0, lz + 0.25))
MAST.collide((0.0, 42.0, 0.0), (3.0, 42.4, 3.0))

# ---- the drawworks -------------------------------------------------------------------------------------------------------------------
DW = model("rig_drawworks", mlib.footprint_box(6, 3, 3, 0, 0))
DW.box((0.0, 0.0, 0.2), (6.0, 0.3, 2.8), "iron")                              # the skid
for x in (0.9, 4.1):
	DW.box((x, 0.3, 0.4), (x + 0.2, 2.0, 2.6), PAINT)                         # the drum's frame ends
DW.box((1.1, 2.0, 0.4), (4.1, 2.1, 2.6), PAINT)                               # the drum guard's top
DW.box((1.1, 0.3, 2.5), (4.1, 2.0, 2.6), PAINT)                               # its back
for x in (0.3, 0.6):
	DW.cylinder("x", (1.3, 1.5), 0.75, x, x + 0.06, "steel", 16)              # the disc brakes
	DW.box((x - 0.05, 1.9, 1.3), (x + 0.11, 2.2, 1.7), "dark")                # their callipers
DW.box((4.3, 0.3, 0.6), (4.8, 1.9, 2.4), PAINT)                               # the gear case
DW.cylinder("x", (1.2, 1.5), 0.55, 4.8, 5.9, "blue", 16)                     # the 1,000 hp AC motor
DW.fins((4.9, 0.62, 0.92), (5.8, 1.78, 2.08), "x", 8, 0.02, "blue")
DW.box((5.0, 1.75, 1.2), (5.5, 2.05, 1.8), "grey")                           # its terminal box
DW.decal((4.81, 1.0, 0.9), (4.82, 1.4, 1.5), "nameplate", "east", PAINT)
DW.collide((0.0, 0.0, 0.2), (6.0, 2.2, 2.8))

# ---- a mud pump ----------------------------------------------------------------------------------------------------------------------
MP = model("mud_pump", mlib.footprint_box(5, 3, 3, 0, 0))
MP.box((0.0, 0.0, 0.2), (5.0, 0.3, 2.8), "iron")                              # the skid
MP.box((0.2, 0.3, 0.4), (1.5, 1.5, 2.6), "dark")                              # the fluid end: three modules
for z in (0.8, 1.5, 2.2):
	MP.cylinder("x", (0.95, z), 0.18, 0.05, 0.2, "steel", 10)                 # the valve covers
MP.pipe([(0.2, 0.45, 0.2), (0.2, 0.45, 2.8)], 8, "iron")                      # the suction manifold
MP.pipe([(0.85, 1.5, 1.5), (0.85, 1.75, 1.5)], 4, "steel")                    # discharge up to the dampener
MP.cylinder("y", (0.85, 1.5), 0.3, 1.75, 2.35, "padgreen", 14)                 # the pulsation dampener
MP.box((1.5, 0.3, 0.3), (3.6, 2.0, 2.7), PAINT)                               # the power end
MP.box((1.45, 2.0, 0.3), (3.65, 2.08, 2.7), "iron")
MP.box((3.7, 0.3, 0.6), (4.9, 0.9, 2.4), "iron")                             # the motor's stand
MP.cylinder("z", (4.3, 1.5), 0.55, 0.4, 2.7, "blue", 16)                     # the 1,000 hp AC motor, its shaft along z
MP.fins((3.8, 1.0, 0.5), (4.8, 2.0, 2.6), "z", 9, 0.02, "blue")
MP.box((4.6, 1.95, 1.0), (5.0, 2.2, 1.5), "grey")
for x1, x2 in ((2.4, 4.3),):   # the belts, top and bottom runs, between the sheaves on the south side
	MP.box((x1, 2.3, 2.92), (x2, 2.38, 3.02), "rubber")
	MP.box((x1, 0.7, 2.92), (x2, 0.78, 3.02), "rubber")
for x in (1.45, 5.0):   # the open belt guard: posts and rails
	MP.box((x - 0.05, 0.3, 3.1), (x, 2.5, 3.15), PAINT)
MP.box((1.45, 2.45, 3.1), (5.0, 2.5, 3.15), PAINT)
MP.box((1.45, 0.3, 3.1), (5.0, 0.35, 3.15), PAINT)
MP.decal((3.61, 1.0, 0.8), (3.62, 1.5, 1.6), "nameplate", "east", PAINT)
MP.collide((0.0, 0.0, 0.2), (5.0, 2.35, 2.8))

# ---- the mud tanks -------------------------------------------------------------------------------------------------------------------
MT = model("mud_tanks", mlib.footprint_box(3, 3, 12, 0, 0))
MT.box((0.1, 0.0, 0.0), (2.9, 0.25, 12.0), "iron")                            # the skids
MT.box((0.15, 0.25, 0.05), (2.85, 2.3, 5.95), FRAME)                           # the two compartments
MT.box((0.15, 0.25, 6.05), (2.85, 2.3, 11.95), FRAME)
for z in (1.0, 3.0, 5.0, 7.0, 9.0, 11.0):
	MT.box((0.1, 0.25, z - 0.08), (0.15, 2.3, z + 0.08), PAINT)               # stiffeners
	MT.box((2.85, 0.25, z - 0.08), (2.9, 2.3, z + 0.08), PAINT)
MT.box((0.1, 2.3, 0.0), (2.9, 2.36, 12.0), "checker")                         # the walkway grating on top
MT.handrail([(0.12, 0.1), (0.12, 11.9)], 2.36, "galv")
MT.handrail([(2.88, 0.1), (2.88, 11.9)], 2.36, "galv")
MT.box((0.5, 2.36, 0.4), (2.5, 3.2, 2.4), PAINT)                              # the shale shaker: its basket, screens and motors
MT.box((0.6, 3.0, 0.5), (2.4, 3.05, 2.3), "galv", rot=("x", 6.0, (1.5, 3.0, 1.4)))
for x in (0.45, 2.45):
	MT.cylinder("x", (2.8, 1.4), 0.15, x - 0.1, x + 0.1, "blue", 10)
for z in (4.0, 8.5, 10.5):   # the agitators' motors and gearboxes
	MT.cylinder("y", (1.5, z), 0.25, 2.36, 2.8, "blue", 12)
	MT.box((1.3, 2.8, z - 0.2), (1.7, 3.0, z + 0.2), "grey")
MT.pipe([(0.0, 0.5, 11.5), (0.15, 0.5, 11.5)], 4, "steel")                   # the suction to the pumps: the water pipe's nozzle
MT.pipe([(0.0, 0.5, 10.5), (0.15, 0.5, 10.5)], 3, "padgreen")                # the oil-mud diesel fill nozzle, one cell over (Tim 2026-12-13)
MT.cylinder("x", (0.5, 10.5), 0.09, 0.0, 0.03, "steel", 12)                    # its flange
MT.collide((0.1, 0.0, 0.0), (2.9, 2.36, 12.0))

# ---- the drive house -----------------------------------------------------------------------------------------------------------------
DH = model("rig_drive_house", mlib.footprint_box(12, 4, 4, 0, 0))
for z in (0.3, 3.4):
	DH.box((0.0, 0.0, z), (12.0, 0.3, z + 0.3), "iron")                       # the skids
DH.box((0.05, 0.3, 0.25), (11.95, 3.2, 3.75), "blue")                          # the container
DH.box((0.0, 3.2, 0.2), (12.0, 3.3, 3.8), "grey")
for x in (0.5, 1.5, 2.5, 3.5, 4.5, 5.5, 6.5, 7.5, 8.5, 9.5, 10.5, 11.4):
	DH.box((x - 0.03, 0.3, 0.22), (x + 0.03, 3.2, 0.25), "blue")               # the corrugations, front and back
	DH.box((x - 0.03, 0.3, 3.75), (x + 0.03, 3.2, 3.78), "blue")
for x in (2.0, 5.0, 8.0):
	DH.box((x, 0.4, 0.2), (x + 0.9, 2.5, 0.22), "grey")                       # the doors
	DH.box((x + 0.75, 1.3, 0.17), (x + 0.82, 1.45, 0.2), "galv")
	DH.fins((x - 0.6, 1.8, 3.78), (x - 0.1, 2.6, 3.8), "y", 6, 0.03, "dark")  # the louvres, back
for x in (1.5, 6.0, 10.0):
	DH.box((x, 3.3, 0.8), (x + 1.4, 3.9, 2.4), "grey")                        # the roof air conditioners
	DH.cylinder("y", (x + 0.7, 1.6), 0.4, 3.9, 3.95, "dark", 12)
DH.box((-0.25, 0.6, 1.5), (0.05, 1.7, 2.5), "grey")                           # the 4.16 kV termination box on the west end
DH.decal((-0.26, 1.0, 1.6), (-0.25, 1.6, 2.4), "danger", "west", "grey")
DH.cylinder("y", (-0.1, 2.0), 0.08, 0.0, 0.6, "galv", 10)                     # the cable's conduit up into it
DH.decal((4.0, 2.65, 0.19), (5.0, 2.95, 0.2), "nameplate", "north", "blue")
DH.collide((0.0, 0.0, 0.2), (12.0, 3.3, 3.8))

# ---- turning parts -------------------------------------------------------------------------------------------------------------------
def rotor(name):
	return mlib.Model("rotor_" + name, [(0, 0, 0)], dict(TEX), TEX["iron"])


# ---- the top drive: an NOV TDS-10SH (250 t, 400 hp; brochure 5931_ENG_v01, 2019), docs/top-drive-plan.md -------------------------
# Each part is drawn in the stand-top frame: x east and z south of the well's centre, y up from S, the stand's top (the saver sub's
# pin). A rotor model is centred on its block, so a part with base b has y_S = b at the block's centre; RigSubstructureBlockEntity
# draws it at S + b. Every size from the brochure is named; the rest is proposed (the plan's table).
TD_ITEM = mlib.Model("top_drive", [(0, 0, 0)], dict(TEX), TEX["grey"])   # the whole unit, for the item's icon


class TdPart:
	"""A top drive part: draws into its own rotor model (at its base) and into the item's model (at its true height)."""
	def __init__(self, name, base, item=True):
		self.m = rotor(name)
		self.base = base
		self.item = item

	def _each(self):
		yield self.m, self.base - 0.5
		if self.item:
			yield TD_ITEM, 0.0

	def box(self, frm, to, tex):
		for m, b in self._each():
			m.box((frm[0] + 0.5, frm[1] - b, frm[2] + 0.5), (to[0] + 0.5, to[1] - b, to[2] + 0.5), tex)

	def ycyl(self, x, z, r, y0, y1, tex, sides=12):
		for m, b in self._each():
			m.cylinder("y", (x + 0.5, z + 0.5), r, y0 - b, y1 - b, tex, sides)

	def xcyl(self, y, z, r, x0, x1, tex, sides=12):
		for m, b in self._each():
			m.cylinder("x", (y - b, z + 0.5), r, x0 + 0.5, x1 + 0.5, tex, sides)

	def zcyl(self, x, y, r, z0, z1, tex, sides=12):
		for m, b in self._each():
			m.cylinder("z", (x + 0.5, y - b), r, z0 + 0.5, z1 + 0.5, tex, sides)

	def ring(self, y0, y1, r, t, tex, sides=12):
		for m, b in self._each():
			m.ring("y", (0.5, 0.5), r, y0 - b, y1 - b, t, tex, sides=sides)

	def decal(self, frm, to, tex, face, back):
		for m, b in self._each():
			m.decal((frm[0] + 0.5, frm[1] - b, frm[2] + 0.5), (to[0] + 0.5, to[1] - b, to[2] + 0.5), tex, face, back)


def dolly(p, y0, y1, rollers):
	"""The dolly frame up the back of the unit to the guide beam's front flange (0.53 m behind the well), its rollers on it."""
	p.box((-0.3, y0, 0.36), (0.3, y1, 0.47), "grey")
	for y in rollers:
		p.xcyl(y, 0.49, 0.04, -0.26, -0.14, "iron", 8)
		p.xcyl(y, 0.49, 0.04, 0.14, 0.26, "iron", 8)


LINK_PIN = 1.35   # the link adapter's ear pins over S (TopDrive.LINK_PIN)
IBOP_R, SAVER_R, PIPE_R = 0.1015, 0.084, 0.0635   # 203 mm IBOPs (proposed, 6-5/8 API Reg); 168 mm saver sub and tool joints; 5 in pipe

# turning: the main shaft (quill), the upper and lower IBOPs and the saver sub, S to S + 1.6
QUILL = TdPart("top_drive_quill", 0.8)
QUILL.ycyl(0, 0, SAVER_R, 0.0, 0.35, "steel", 12)                           # the saver sub
QUILL.ycyl(0, 0, IBOP_R, 0.35, 0.83, "steel", 12)                           # the lower IBOP (manual)
QUILL.ycyl(0, 0, IBOP_R, 0.87, 1.35, "steel", 12)                           # the upper IBOP (remote)
QUILL.ycyl(0, 0, 0.09, 0.83, 0.87, "dark", 12)                              # the joint between them
QUILL.ycyl(0, 0, 0.08, 1.35, 1.6, "steel", 12)                              # the main shaft out of the gearbox
for y0 in (0.52, 1.04):                                                     # each IBOP's actuator crank socket: lugs, so it shows turning
	QUILL.box((-0.04, y0, -IBOP_R - 0.05), (0.04, y0 + 0.12, -IBOP_R + 0.01), "iron")
	QUILL.box((-0.03, y0 + 0.02, IBOP_R - 0.01), (0.03, y0 + 0.1, IBOP_R + 0.03), "iron")
QUILL.box((0.07, 0.1, -SAVER_R - 0.006), (0.1, 0.3, -SAVER_R + 0.01), "brass")   # a paint mark on the saver sub
QUILL.box((0.08, 0.45, -IBOP_R - 0.006), (0.11, 0.75, -IBOP_R + 0.01), "brass")
QUILL.box((0.08, 0.95, -IBOP_R - 0.006), (0.11, 1.25, -IBOP_R + 0.01), "brass")

# riding: the PH-55 pipe handler (link adapter, link tilt, back-up clamp) and the gearbox, S + 0.1 to S + 2.5
TD = TdPart("top_drive", 1.5)
TD.ring(1.3, 1.55, 0.42, 0.12, "grey", sides=16)                            # the rotating link adapter
for x in (-0.47, 0.42):
	TD.box((x, 1.28, -0.08), (x + 0.05, 1.45, 0.08), "iron")                # its link ears
for x in (-0.25, 0.25):
	TD.ycyl(x, 0.26, 0.035, 0.12, 1.3, "iron", 8)                           # the back-up clamp's guide rods
TD.box((-0.27, 0.1, 0.14), (0.27, 0.48, 0.32), "grey")                      # the back-up clamp, behind the saver sub
TD.box((-0.14, 0.18, 0.09), (0.14, 0.4, 0.14), "dark")                      # its jaws
for x in (-0.36, 0.36):
	TD.ycyl(x, -0.3, 0.045, 1.0, 1.6, "galv", 8)                            # the link tilt cylinders
	TD.box((x - 0.03, 0.95, -0.33), (x + 0.03, 1.0, -0.27), "iron")
TD.ycyl(0, 0, 0.3, 1.55, 1.6, "iron", 16)                                   # the main bearing's cap
TD.box((-0.6, 1.6, -0.5), (0.6, 2.5, 0.36), "grey")                         # the gearbox (1.34 m across with the motor)
TD.box((-0.62, 1.7, -0.45), (-0.6, 2.4, 0.3), "iron")                       # its covers
TD.box((0.6, 1.7, -0.45), (0.62, 2.4, 0.3), "iron")
TD.decal((-0.2, 2.0, -0.51), (0.2, 2.3, -0.5), "nameplate", "north", "grey")
dolly(TD, 1.7, 2.5, (1.85, 2.35))

# riding: the 400 hp AC motor, its blower and J-box, the swivel and gooseneck, the bail's posts, S + 2.5 to S + 4.45
MOTOR = TdPart("top_drive_motor", 3.45)
MOTOR.ycyl(0.2, -0.05, 0.35, 2.5, 4.1, "blue", 16)                          # the motor, set to one side
for k in range(6):
	MOTOR.ycyl(0.2, -0.05, 0.36, 2.65 + k * 0.25, 2.7 + k * 0.25, "blue", 16)   # its ribs
MOTOR.ycyl(0.2, -0.05, 0.36, 4.1, 4.15, "blue", 16)                          # the top end bell
MOTOR.ycyl(0.2, -0.05, 0.15, 4.15, 4.45, "blue", 12)                         # the blower motor
MOTOR.box((0.0, 3.7, -0.48), (0.45, 4.1, -0.38), "grey")                    # the blower's scroll into the motor
MOTOR.box((0.55, 3.2, -0.2), (0.62, 3.6, 0.15), "grey")                     # the instrument J-box
MOTOR.ycyl(-0.35, -0.05, 0.17, 2.5, 3.6, "grey", 12)                         # the integral swivel
MOTOR.ycyl(-0.35, -0.05, 0.12, 3.6, 3.9, "iron", 12)                         # the washpipe housing
MOTOR.ycyl(-0.35, -0.05, 0.07, 3.9, 4.25, "steel", 10)                       # the gooseneck
MOTOR.zcyl(-0.35, 4.25, 0.07, -0.55, -0.05, "steel", 10)
MOTOR.zcyl(-0.35, 4.25, 0.09, -0.65, -0.55, "iron", 10)                     # its hammer union, where the mud hose joins
for x in (-0.64, 0.56):
	MOTOR.box((x, 2.5, -0.06), (x + 0.08, 3.85, 0.06), "grey")              # the frame posts the bail hangs on
	MOTOR.box((x - 0.01, 3.65, -0.08), (x + 0.09, 3.85, 0.08), "iron")      # the bail pins' bosses
dolly(MOTOR, 2.5, 4.4, (3.0, 4.0))

# riding: the 72 in bail, the hook in it, the top of the dolly, S + 3.73 to S + 6.3
BAIL = TdPart("top_drive_bail", 5.0)
for x in (-0.64, 0.56):
	BAIL.box((x, 3.73, -0.04), (x + 0.08, 5.48, 0.04), "iron")             # the bail's sides (72 in, 1,829 mm)
BAIL.box((-0.64, 5.48, -0.05), (0.64, 5.561, 0.05), "iron")                 # its top: the unit height, 5,561 mm
BAIL.box((-0.12, 5.38, 0.06), (0.12, 5.9, 0.16), "iron")                    # the hook's back, round the bail
BAIL.box((-0.12, 5.38, -0.1), (0.12, 5.46, 0.16), "iron")                   # its lip under the bail
BAIL.box((-0.1, 5.46, -0.1), (0.1, 5.5, -0.07), "dark")                     # the safety latch
BAIL.ycyl(0, 0.08, 0.12, 5.9, 6.3, "iron", 12)                              # the hook's shank and spring housing
dolly(BAIL, 4.4, 5.0, (4.8,))

# riding: the traveling block, S + 6.3 to S + 8.482 (the stack-up height); four sheaves for eight lines (proposed)
BLOCK = TdPart("traveling_block", 7.4)
BLOCK.box((-0.2, 6.3, -0.15), (0.2, 6.7, 0.31), "grey")                     # the clevis to the hook
for x in (-0.44, 0.4):
	BLOCK.box((x, 6.6, -0.5), (x + 0.04, 8.4, 0.5), "grey")                 # the side cheeks
for x in (-0.3, -0.1, 0.1, 0.3):
	BLOCK.xcyl(7.9, 0, 0.45, x - 0.045, x + 0.045, "iron", 16)              # the sheaves
BLOCK.xcyl(7.9, 0, 0.08, -0.44, 0.44, "steel", 10)                          # their shaft
BLOCK.box((-0.44, 8.4, -0.1), (0.44, 8.482, 0.1), "grey")                    # the top bar, between the lines
BLOCK.box((-0.44, 6.6, -0.5), (0.44, 6.7, 0.5), "grey")                      # the bottom plate

# the drill line, eight lines from the block's sheaves up to the crown: 1 m long here, stretched to the crown when drawn
LINE = rotor("drill_line")
for x in (-0.3, -0.1, 0.1, 0.3):
	for z in (-0.45, 0.45):
		LINE.box((x + 0.5 - 0.0143, 0.0, z + 0.5 - 0.0143), (x + 0.5 + 0.0143, 1.0, z + 0.5 + 0.0143), "dark")   # 1-1/8 in wire rope

# the 120 in elevator links and the 350 T elevator, hung from the link adapter's ears at S + 1.35 and tilted toward the V-door
# about them: the upper halves (pin to 1.5 m down; the part's base is the pin) and the lower halves with the elevator (base 2 m down)
LINKS = TdPart("top_drive_links", 0.0, item=False)
LOWER = TdPart("top_drive_elevator", -2.0, item=False)
for x in (-0.45, 0.45):
	LINKS.box((x - 0.035, -1.5, -0.035), (x + 0.035, 0.0, 0.035), "iron")
	LINKS.box((x - 0.05, -0.12, -0.05), (x + 0.05, 0.08, 0.05), "iron")     # the upper eye
	LOWER.box((x - 0.035, -3.048, -0.035), (x + 0.035, -1.5, 0.035), "iron")
	LOWER.box((x - 0.05, -3.12, -0.05), (x + 0.05, -2.95, 0.05), "iron")    # the lower eye
LOWER.ring(-3.4, -3.08, 0.2, 0.12, "iron", sides=12)                        # the side-door elevator round the pipe
LOWER.box((-0.47, -3.2, -0.06), (-0.25, -3.1, 0.06), "iron")               # its ears
LOWER.box((0.25, -3.2, -0.06), (0.47, -3.1, 0.06), "iron")
LOWER.box((-0.08, -3.38, -0.31), (0.08, -3.1, -0.27), "grey")               # the latch

# the item: the whole unit with its links hanging straight and its saver sub, drawn from the same parts
for x in (-0.45, 0.45):
	TD_ITEM.box((x - 0.035 + 0.5, LINK_PIN - 3.048, 0.465), (x + 0.035 + 0.5, LINK_PIN, 0.535), "iron")
TD_ITEM.ring("y", (0.5, 0.5), 0.2, LINK_PIN - 3.4, LINK_PIN - 3.08, 0.12, "iron", sides=12)

# the land rig's own drill pipe (D5): 5 in (127 mm), 3 m pieces, and 6-5/8 in (168 mm) tool joints with their hardbanding and a mark
LPIPE = rotor("land_rig_pipe")
LPIPE.cylinder("y", (0.5, 0.5), PIPE_R, -1.0, 2.0, "steel", 10)
JOINT = rotor("land_rig_tool_joint")   # box and pin made up, 0.45 m (proposed), centred on the block
JOINT.cylinder("y", (0.5, 0.5), SAVER_R, 0.275, 0.725, "steel", 12)
for y in (0.32, 0.62):
	JOINT.ring("y", (0.5, 0.5), SAVER_R + 0.003, y, y + 0.04, 0.008, "dark", sides=12)   # hardbanding
JOINT.box((0.57, 0.4, 0.5 - SAVER_R - 0.006), (0.6, 0.6, 0.5 - SAVER_R + 0.01), "brass")
SHEAVE = rotor("mud_pump_sheave")   # the motor's sheave, 0.5 m, its shaft along z
SHEAVE.cylinder("z", (0.5, 0.5), 0.25, 0.4, 0.6, "iron", 16)
for z in (0.44, 0.5, 0.56):
	SHEAVE.ring("z", (0.5, 0.5), 0.252, z - 0.01, z + 0.01, 0.01, "dark", sides=16)
SHEAVE.box((0.47, 0.68, 0.38), (0.53, 0.74, 0.62), "brass")
BULL = rotor("mud_pump_bull_wheel")   # the bull wheel on the pinion shaft, 1.7 m, spoked
BULL.ring("z", (0.5, 0.5), 0.85, 0.4, 0.6, 0.12, "iron", sides=24)
BULL.cylinder("z", (0.5, 0.5), 0.2, 0.38, 0.62, "iron", 12)
BULL.fan("z", (0.5, 0.5), 0.75, 0.5, 0.08, "iron", blades=6, width=0.12, hub=0.2)
BULL.box((0.47, 1.25, 0.39), (0.53, 1.33, 0.61), "brass")
DRUM = rotor("drawworks_drum")   # the grooved drum and its flanges, 2.8 m between the flanges, along x
DRUM.cylinder("x", (0.5, 0.5), 0.45, -0.9, 1.9, "iron", 16)
for x in (-0.95, 1.9):
	DRUM.cylinder("x", (0.5, 0.5), 0.62, x, x + 0.05, "steel", 16)
for k in range(9):
	DRUM.ring("x", (0.5, 0.5), 0.47, -0.8 + k * 0.3, -0.7 + k * 0.3, 0.03, "dark", sides=16)   # the wraps of drill line
DRUM.box((-0.2, 0.93, 0.45), (0.0, 0.98, 0.55), "brass")

M = SUB
for part in (TD.m, QUILL.m, MOTOR.m, BAIL.m, BLOCK.m, LINE, LINKS.m, LOWER.m, LPIPE, JOINT, SHEAVE, BULL, DRUM):
	M.rotors[part.name[len("rotor_"):]] = part
EXTRA = [MAST, DW, MP, MT, DH]
for extra in EXTRA:
	extra.export_args = {"blockstate": True, "item": True}


def after():
	"""The top drive's item: the whole unit (TD_ITEM), shrunk to an icon."""
	textures = {k: f"{mlib.NS}:{v}" for k, v in TD_ITEM.textures.items()}
	textures["particle"] = f"{mlib.NS}:{TD_ITEM.particle}"
	TD_ITEM._export_item(textures, "top_drive")
