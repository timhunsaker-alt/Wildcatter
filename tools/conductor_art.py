#!/usr/bin/env python3
"""Conductor colours in the world's standard (docs/thin-wires-plan.md, DECIDED T5 (c), Tim 2026-12-16), from the Ludo wire materials.

NEC: a hot black (A), red (B), blue (C) by convention, the neutral white (NEC 200.6), the ground green or bare (NEC 250.119).
IEC 60445: L1 brown, L2 black, L3 grey, N blue, PE green-and-yellow. Each wire texture is drawn once per standard and named
{base}_{conductor}_{na|iec}[_{wear}]; the thin cables' strands are strand_{colour}; the insulators' caps and the terminations' phase
tape are insulator_cap_{conductor}_{na|iec} (§9). Same Ludo sources as tools/process_art.py's older wire section, which now calls
make() here.

Run from the repo root: python3 tools/conductor_art.py (writes art/final and copies into the mod's block textures).
"""
import os, random, shutil
from PIL import Image, ImageEnhance, ImageChops, ImageStat

SRC, OUT, SIZE = "art/source", "art/final", 32
TEXTURES = "common/src/main/resources/assets/wildcatter/textures/block"

# the colours (RGB), per standard and conductor; the names are what the game says (ConductorColours.java keeps the same table)
COLOURS = {
	"na": {"a": (32, 32, 35), "b": (192, 38, 34), "c": (40, 78, 192), "n": (236, 236, 230), "g": (40, 150, 70)},
	"iec": {"a": (122, 74, 40), "b": (32, 32, 35), "c": (138, 138, 142), "n": (64, 132, 214), "g": (40, 150, 70)},
}
YELLOW = (236, 208, 40)
# the strands a thin run can show: NA hot A black, hot B red, neutral white, ground bare; IEC line brown, neutral blue, PE green-yellow
STRANDS = {"black": (32, 32, 35), "red": (192, 38, 34), "white": (236, 236, 230), "brown": (122, 74, 40), "blue": (64, 132, 214)}


def load(name):
	img = Image.open(f"{SRC}/{name}.webp").convert("RGB")
	img = img.resize((SIZE, SIZE), Image.BOX)
	return ImageEnhance.Contrast(img).enhance(1.15)


def save(name, img):
	os.makedirs(OUT, exist_ok=True)
	img.convert("RGBA").save(f"{OUT}/{name}.png")


def banded(img, band, rows):
	out = img.copy()
	px = out.load()
	for y in rows:
		for x in range(SIZE):
			px[x, y] = band
	return out


def holes(base, through, share, seed):
	rng = random.Random(seed)
	out = base.copy()
	px, cu = out.load(), through.load()
	for x in range(SIZE):
		for y in range(SIZE):
			if rng.random() < share:
				px[x, y] = cu[x, y]
	return out


def darker(img, k):
	return ImageEnhance.Brightness(img).enhance(k)


def tint(img, color, k):
	return Image.blend(img, Image.new("RGB", img.size, color), k)


def glow(img, color, strength, where=None):
	out = img.copy()
	px, o = img.load(), out.load()
	for x in range(img.width):
		for y in range(img.height):
			k = strength * (where(x / img.width, y / img.height) if where else 1.0)
			r, g, b = px[x, y]
			o[x, y] = tuple(min(255, int(c + (t - c) * k * 0.55 + t * k * 0.25)) for c, t in zip((r, g, b), color))
	return out


def dye(img, color):
	"""The picture's light and shade at the colour's mean (as process_art.dye)."""
	grey = img.convert("L")
	mean = max(1.0, ImageStat.Stat(grey).mean[0])
	gp = grey.load()
	out = Image.new("RGB", img.size)
	o = out.load()
	for x in range(img.width):
		for y in range(img.height):
			k = gp[x, y] / mean
			o[x, y] = tuple(max(0, min(255, int(c * k))) for c in color)
	return out


def green_yellow(img, rows_yellow):
	"""Green-and-yellow: the green picture with yellow stripes along the conductor (IEC 60445 PE)."""
	out = img.copy()
	yel = dye(img, YELLOW).load()
	px = out.load()
	for y in rows_yellow:
		for x in range(SIZE):
			px[x, y] = yel[x, y]
	return out


def pvc_jacket():
	pvc = ImageEnhance.Contrast(load("wire_pvc")).enhance(2.5)
	pvc = glow(pvc, (255, 255, 255), 0.35, lambda x, y: max(0.0, 1 - y * 4))
	return Image.composite(darker(pvc, 0.75), pvc, Image.linear_gradient("L").resize((SIZE, SIZE)).point(lambda v: 255 if v > 215 else 0))


def make():
	"""Every wire texture in both standards, and the strands. Returns the names written."""
	if not os.path.exists(f"{SRC}/wire_copper.webp"):
		return []
	written = []

	def put(name, img):
		save(name, img)
		written.append(name)

	copper, alu, steel = load("wire_copper"), load("wire_aluminium"), load("wire_steel")
	wool_base = load("wire_wool")
	pvc = pvc_jacket()
	metals = {"": copper, "industrial_": darker(copper, 0.92), "mv_": alu, "dist_": tint(alu, (178, 164, 150), 0.25), "hv_": steel}
	for std, table in COLOURS.items():
		for key, colour in table.items():
			pe = std == "iec" and key == "g"
			band_rows = (10, 11, 20, 21)
			for prefix, metal in metals.items():
				img = banded(metal, colour, band_rows)
				if pe:
					img = banded(img, YELLOW, (20, 21))
				put(f"{prefix}wire_{key}_{std}", img)
			cloth = ImageChops.multiply(wool_base, Image.new("RGB", wool_base.size, tuple(min(255, int(c * 0.85 + 60)) for c in colour)))
			for wear, share in ((0, 0.0), (1, 0.22), (2, 0.45)):
				put(f"wool_wire_{key}_{std}_{wear}", holes(cloth, copper, share, "abcng".index(key) * 10 + wear + (100 if std == "iec" else 0)))
			put(f"wool_wire_{key}_{std}_3", banded(copper, colour, band_rows))   # worn to bare copper
			# plastic: the jacket itself in the conductor's colour (THHN is coloured through), with green-and-yellow stripes for PE
			jacket = dye(pvc, colour)
			if pe:
				jacket = green_yellow(jacket, (6, 7, 8, 9, 22, 23, 24, 25))
			for prefix in ("", "mv_", "dist_", "hv_", "industrial_"):
				put(f"{prefix}plastic_wire_{key}_{std}", jacket)
	# the thin cables' strands (docs/thin-wires-plan.md §3): insulated in a colour, the NA ground bare copper
	for name, colour in STRANDS.items():
		put(f"strand_{name}", dye(pvc, colour))
	put("strand_green_yellow", green_yellow(dye(pvc, COLOURS["iec"]["g"]), (4, 5, 6, 7, 14, 15, 16, 17, 24, 25, 26, 27)))
	put("strand_bare", copper)
	# the insulators' caps and the terminations' phase tape (docs/thin-wires-plan.md §9): the Ludo moulded plastic the caps had, dyed; a
	# cap is a pixel or two across, so IEC's green-and-yellow earth is striped texel by texel
	if os.path.exists(f"{SRC}/lever_plastic.webp"):
		plastic = load("lever_plastic")
		for std, table in COLOURS.items():
			for key, colour in table.items():
				cap = dye(plastic, colour)
				if std == "iec" and key == "g":
					yellow = dye(plastic, YELLOW)
					for x in range(0, SIZE, 2):
						cap.paste(yellow.crop((x, 0, x + 1, SIZE)), (x, 0))
				put(f"insulator_cap_{key}_{std}", cap)
	return written


def install(names):
	"""Copies the textures into the mod (as make_assets.py copies art/final) and drops the old one-standard wire textures."""
	for name in names:
		shutil.copy(f"{OUT}/{name}.png", f"{TEXTURES}/{name}.png")
	old = []
	for prefix in ("", "industrial_", "mv_", "dist_", "hv_", "plastic_", "mv_plastic_", "dist_plastic_", "hv_plastic_", "industrial_plastic_"):
		old += [f"{prefix}wire_{k}" for k in "abcng"]
	old += [f"wool_wire_{k}_{w}" for k in "abcng" for w in range(4)]
	old += [f"insulator_cap_{k}" for k in "abcng"]   # A red, B orange, C blue, N black, G green, before §9
	for name in old:
		for path in (f"{OUT}/{name}.png", f"{TEXTURES}/{name}.png"):
			if os.path.exists(path):
				os.remove(path)


if __name__ == "__main__":
	install(make())
