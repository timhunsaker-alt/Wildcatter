"""Phase 24c, ungrounded systems (docs/phase24c-build-plan.md, docs/multiblocks/grounding-bank.md, padmount.md), each drawn facing north:
- unit_substation_delta, 4 x 3 x 2: the unit substation's lineup with a delta 4.16 kV primary; the same looks, its nameplate the
  delta-wye one (a placeholder decal);
- grounding_bank_mv, 2 x 2 x 1: the zig-zag grounding transformer's tank (Z, the west column, its bushings on the roof) and the
  neutral grounding resistor's louvred box (R, the east column) on one base, the neutral bus between them;
- hrg_480, 1 x 2 x 1 (and hrg_480_alarm): the high-resistance grounding cabinet 0.6 m wide, 1.9 m tall and 0.5 m deep, its
  neutral ammeter and GROUND FAULT light (lit when alarmed), the pulser's switch, the resistor's vents low down;
- ground_detector_480, 1 x 1 x 1: three lamps in a small box on the wall (0.36 x 0.36 m, 0.15 m deep), their lenses drawn as
  overlays for dark, dim and bright, chosen by lamp_a, lamp_b and lamp_c (a multipart blockstate written in after()).
"""
import os

import gearlib as g
import linelib as l
import mlib
import unit_substation as us

TEX = dict(g.TEX)
TEX.update({
	"louvre": "block/mat/mat_enclosure_louvre",
	"deltaplate": "block/mat/decal_nameplate_delta_wye_placeholder",
	"dim": "block/mat/mat_bulb_dim_placeholder",
})


def placeholders():
	"""Placeholder textures drawn by script (PROGRESS.md, Known gaps): the delta-wye nameplate and a dimly lit lamp lens."""
	from PIL import Image, ImageDraw, ImageEnhance
	root = os.path.join(mlib.ASSETS, "textures")
	plate = Image.open(os.path.join(root, "block/mat/decal_nameplate.png")).convert("RGBA")
	d = ImageDraw.Draw(plate)
	w, h = plate.size
	k = w / 16
	d.polygon([(2 * k, 11 * k), (5 * k, 5 * k), (8 * k, 11 * k)], outline=(30, 30, 30, 255))            # the delta
	for end in ((10 * k, 5 * k), (14 * k, 5 * k), (12 * k, 11 * k)):                                    # the wye
		d.line([(12 * k, 8 * k), end], fill=(30, 30, 30, 255), width=max(1, int(k / 2)))
	plate.save(os.path.join(root, "block/mat/decal_nameplate_delta_wye_placeholder.png"))
	lit = Image.open(os.path.join(root, "block/mat/mat_bulb_lit.png")).convert("RGBA")
	ImageEnhance.Brightness(lit).enhance(0.45).save(os.path.join(root, "block/mat/mat_bulb_dim_placeholder.png"))


placeholders()


# ---- the delta-wye unit substation: the unit substation's drawing with its nameplate swapped ------------------------------------------
D = l.model("unit_substation_delta", l.mlib.footprint_box(4, 3, 2, 0, 0), "grey")
D.textures.update(TEX)
for e in us.M.elements:
	D.elements.append(mlib.Element(e.frm, e.to, {f: ("deltaplate" if t == "nameplate" else t) for f, t in e.tex.items()}, None, e.rot, e.uv_full, e.shade))
D.collision = list(us.M.collision)


# ---- the grounding bank -------------------------------------------------------------------------------------------------------------
M = mlib.Model("grounding_bank_mv", mlib.footprint_box(2, 2, 1, 0, 0), dict(TEX), TEX["grey"])
Z1, Z2 = 0.1, 0.9
M.box((0.05, 0, Z1), (1.95, 0.1, Z2), "iron")                                     # the base channels
# Z: the zig-zag transformer's tank, cooling fins, roof bushings for A, B and C
M.box((0.1, 0.1, 0.2), (0.9, 1.55, 0.8), "grey")
M.box((0.08, 1.55, 0.18), (0.92, 1.6, 0.82), "grey")
M.fins((0.15, 0.2, 0.08), (0.85, 1.4, 0.2), "x", 8, 0.02, "grey")
M.fins((0.15, 0.2, 0.8), (0.85, 1.4, 0.92), "x", 8, 0.02, "grey")
for x in (0.25, 0.5, 0.75):
	M.cylinder("y", (x, 0.5), 0.05, 1.6, 1.85, "polymer", 8)                      # the bushings
	M.box((x - 0.02, 1.85, 0.48), (x + 0.02, 1.9, 0.52), "copper")
M.decal((0.3, 0.9, 0.195), (0.7, 1.1, 0.2), "nameplate", "north", "grey")
M.decal((0.3, 1.2, 0.195), (0.7, 1.45, 0.2), "danger", "north", "grey")
M.box((0.42, 0.25, 0.17), (0.5, 0.33, 0.2), "brass")                              # the drain valve
# the neutral bus from the tank to the resistor
M.box((0.9, 1.2, 0.45), (1.1, 1.3, 0.55), "copper")
# R: the neutral grounding resistor's louvred box on its stand insulators
for x in (1.2, 1.8):
	M.cylinder("y", (x, 0.5), 0.04, 0.1, 0.35, "polymer", 8)
M.box((1.1, 0.35, 0.15), (1.9, 1.75, 0.85), "louvre")
M.box((1.08, 1.75, 0.13), (1.92, 1.82, 0.87), "grey")                            # the rain hood
M.decal((1.3, 1.5, 0.145), (1.7, 1.7, 0.15), "ratingplate", "north", "steel")
M.box((1.85, 0.0, 0.45), (1.95, 0.1, 0.55), "copper")                             # the ground pad
M.collide((0.05, 0, Z1), (1.95, 1.9, Z2))


# ---- the HRG cabinet ----------------------------------------------------------------------------------------------------------------
def hrg(alarm):
	H = mlib.Model("hrg_480" + ("_alarm" if alarm else ""), mlib.footprint_box(1, 2, 1, 0, 0), dict(TEX), TEX["grey"])
	z1 = 0.5
	H.box((0.2, 0.0, 0.25), (0.8, 0.08, 0.75), "iron")                            # the floor stand
	H.box((0.2, 0.08, z1 + 0.012), (0.8, 1.9, 1.0), "grey")
	H.box((0.21, 0.09, z1), (0.79, 1.89, z1 + 0.012), "grey")                     # the door
	H.box((0.22, 0.15, z1 - 0.004), (0.78, 0.55, z1), "louvre")                   # the resistor's vents
	H.decal((0.3, 1.35, z1 - 0.003), (0.55, 1.6, z1), "gauge", "north", "grey")   # NEUTRAL A
	H.box((0.62, 1.42, z1 - 0.02), (0.72, 1.52, z1), "bulb" if alarm else "dark")  # GROUND FAULT
	H.box((0.62, 1.27, z1 - 0.02), (0.72, 1.37, z1), "padgreen")                  # NORMAL
	H.box((0.4, 1.05, z1 - 0.02), (0.6, 1.15, z1), "dark")                        # the pulser's switch
	H.box((0.47, 1.1, z1 - 0.05), (0.53, 1.18, z1 - 0.02), "rubber")
	H.decal((0.3, 0.75, z1 - 0.003), (0.7, 0.9, z1), "nameplate", "north", "steel")
	H.decal((0.3, 1.65, z1 - 0.003), (0.7, 1.82, z1), "danger", "north", "grey")
	H.box((0.75, 0.9, z1 - 0.012), (0.78, 1.1, z1), "galv")                       # the latch
	H.collide((0.2, 0.0, z1), (0.8, 1.9, 1.0))
	return H


HRG = [hrg(False), hrg(True)]


# ---- the ground detector ------------------------------------------------------------------------------------------------------------
G = mlib.Model("ground_detector_480", mlib.footprint_box(1, 1, 1, 0, 0), dict(TEX), TEX["grey"])
DZ = 1.0 - 0.15
G.box((0.32, 0.32, DZ), (0.68, 0.68, 1.0), "grey")
G.decal((0.36, 0.6, DZ - 0.002), (0.64, 0.66, DZ), "nameplate", "north", "steel")
for i in range(3):
	x = 0.38 + i * 0.12
	G.box((x - 0.04, 0.42, DZ - 0.01), (x + 0.04, 0.5, DZ), "dark")               # the lamp holders
G.box((0.45, 0.68, 0.92), (0.55, 0.72, 0.98), "galv")                             # the conduit hub
LENS = {0: "dark", 1: "dim", 2: "bulb"}


def lens(i, level):
	x = 0.38 + i * 0.12
	L = mlib.Model(f"ground_detector_480_lamp_{'abc'[i]}{level}", mlib.footprint_box(1, 1, 1, 0, 0), dict(TEX), TEX["grey"])
	L.box((x - 0.03, 0.43, DZ - 0.04), (x + 0.03, 0.49, DZ - 0.01), LENS[level])
	return L


LENSES = [lens(i, level) for i in range(3) for level in range(3)]

EXTRA = [D] + HRG + [G] + LENSES
D.export_args = {"blockstate": True, "item": True}
HRG[0].export_args = {"blockstate": True, "item": True}   # its shapes and item; its blockstate is rewritten in after()
HRG[1].export_args = {"blockstate": False, "item": False}
G.export_args = {"blockstate": False, "item": True}
for e in LENSES:
	e.export_args = {"blockstate": False, "item": False}


def after():
	g.save_blockstate("hrg_480", {f"alarm={'true' if alarm else 'false'},facing={facing},piece={piece}": {"model": f"wildcatter:block/hrg_480{'_alarm' if alarm else ''}/p{piece}", **({"y": y} if y else {})}
		for facing, y in g.ROT.items() for piece in range(2) for alarm in (False, True)})
	g.save_blockstate("grounding_bank_mv", {f"alarm={'true' if alarm else 'false'},facing={facing},piece={piece}": {"model": f"wildcatter:block/grounding_bank_mv/p{piece}", **({"y": y} if y else {})}
		for facing, y in g.ROT.items() for piece in range(4) for alarm in (False, True)})
	parts = []
	for facing, y in g.ROT.items():
		rot = {"y": y} if y else {}
		parts.append({"when": {"facing": facing}, "apply": {"model": "wildcatter:block/ground_detector_480/p0", **rot}})
		for i in range(3):
			for level in range(3):
				parts.append({"when": {"facing": facing, f"lamp_{'abc'[i]}": str(level)}, "apply": {"model": f"wildcatter:block/ground_detector_480_lamp_{'abc'[i]}{level}/p0", **rot}})
	import json
	with open(os.path.join(mlib.ASSETS, "blockstates", "ground_detector_480.json"), "w") as f:
		json.dump({"multipart": parts}, f, indent=1)
