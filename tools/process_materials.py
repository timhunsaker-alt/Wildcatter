#!/usr/bin/env python3
"""Turns the Ludo material swatches (art/source/mat_*.webp) and decals (art/source/decal_*.webp) into the 32x32 textures
the true-scale models are drawn in (art/final/mat/). Run from the repo root, then tools/make_assets.py copies them in.

A swatch is 32 px per metre, the same density as every other Wildcatter texture. Ludo often draws a material as a grid of
tiles with grout lines between them, so a swatch is the cleanest window of the picture (the one with the least sharp edges
in it); then its edges are cross-faded so it tiles. Decals use the crop in CROP, or the whole picture.
"""
import os
from PIL import Image, ImageEnhance

SRC, OUT, SIZE = "art/source", "art/final/mat", 32
os.makedirs(OUT, exist_ok=True)

# decals: the part of each picture to use, as fractions (left, top, right, bottom); the rest use the whole picture
CROP = {"decal_nameplate": (0.0, 0.0, 0.5, 0.5), "decal_controller": (0.0, 0.0, 0.56, 0.56), "decal_engine_plate": (0.6, 0.05, 1.0, 0.45),
	"decal_pushbuttons": (0.2, 0.0, 0.52, 0.64),
	# 6c: one arc-flash label of the repeated sheet; one whole diamond of the placards
	"decal_annunciator": (0.0, 0.0, 1.0, 1.0), "decal_arc_flash": (0.17, 0.0, 1.0, 0.48), "decal_nfpa": (0.42, 0.2, 0.98, 0.8)}
# 6c: patterned materials (a louvre band, filter rows, fins, grating) keep a fixed window, since the cleanest one drops the
# pattern; and a tone fix where Ludo drew it too dark or too blue: (crop, brightness, colour)
PATTERN = {"mat_enclosure_louvre": ((0.0, 0.3, 0.45, 0.75), 1.0, 1.0), "mat_filter_house": ((0.0, 0.0, 0.5, 0.5), 1.0, 1.0),
	"mat_radiator_fins": ((0.0, 0.0, 0.4, 0.4), 1.9, 0.45), "mat_grating": ((0.0, 0.0, 0.3, 0.3), 1.3, 1.0),
	"mat_finned_tube": ((0.0, 0.0, 0.35, 0.35), 1.0, 1.0),
	# 22b: a metre of the battery container's corrugated wall, clear of the panel seam and the joint
	"mat_container_corrugated": ((0.0, 0.05, 0.2, 0.25), 1.0, 1.0)}
# a material Ludo drew as tiles too big for any window to miss a grout line: one tile's face, made seamless by blending it
# with itself offset half a swatch (so no edge is ever cross-faded against a different tone), then held at the tone the
# swatch had before, so the parts read the same (crop, mean RGB, contrast). The brass's tile line (Known gaps, questions 15).
# The dim lamp lens takes the whole picture, darkened to a lamp at part voltage (well under mat_bulb_lit, so dim and bright read
# apart), and keeps the picture's own contrast.
SEAMLESS = {"mat_brass": ((0.42, 0.44, 0.62, 0.64), (202, 147, 65), 1.1),
	"mat_bulb_dim": ((0.0, 0.0, 1.0, 1.0), (143.56, 112.14, 65.27), 1.0)}
WINDOW = 0.34   # a material swatch is the cleanest window this big (a fraction of the picture)
DECALS = ("decal_",)


def cleanest(img):
	"""The window of the picture with the least edge energy: no grout lines, no tile borders."""
	from PIL import ImageFilter
	small = img.resize((96, 96), Image.BOX).convert("L").filter(ImageFilter.FIND_EDGES)
	px = small.load()
	w = int(96 * WINDOW)
	best, at = None, (0, 0)
	for y in range(2, 96 - w - 2, 2):
		for x in range(2, 96 - w - 2, 2):
			e = sum(px[i, j] for i in range(x, x + w, 2) for j in range(y, y + w, 2))
			if best is None or e < best:
				best, at = e, (x, y)
	k = img.width / 96
	return img.crop((int(at[0] * k), int(at[1] * k), int((at[0] + w) * k), int((at[1] + w) * k)))


def seamless(img, tone):
	"""Blends the swatch with itself shifted half its size: the middle is the picture, the edges the shifted copy, whose edges are
	the picture's own middle, so it repeats with no seam. Then each channel is scaled to the tone's mean."""
	from PIL import ImageChops, ImageStat
	w, h = img.size
	shifted = ImageChops.offset(img, w // 2, h // 2)
	mask = Image.new("L", (w, h))
	for y in range(h):
		for x in range(w):
			d = min(x + 0.5, w - 0.5 - x, y + 0.5, h - 0.5 - y) / (min(w, h) / 2)
			mask.putpixel((x, y), int(255 * min(1.0, max(0.0, (d - 0.1) / 0.5))))
	img = Image.composite(img, shifted, mask)
	mean = ImageStat.Stat(img).mean
	return Image.merge("RGB", [ch.point(lambda v, k=tone[i] / mean[i]: min(255, int(v * k))) for i, ch in enumerate(img.split())])


def tileable(img, band=4):
	"""Cross-fades each edge with the opposite one so the swatch repeats without a seam."""
	px = img.load()
	w, h = img.size
	out = img.copy()
	o = out.load()
	for y in range(h):
		for i in range(band):
			k = 0.5 * (1 - i / band)
			a, b = px[i, y], px[w - 1 - i, y]
			o[i, y] = tuple(int(x * (1 - k) + z * k) for x, z in zip(a, b))
			o[w - 1 - i, y] = tuple(int(z * (1 - k) + x * k) for x, z in zip(a, b))
	img = out.copy()
	px = img.load()
	for x in range(w):
		for i in range(band):
			k = 0.5 * (1 - i / band)
			a, b = px[x, i], px[x, h - 1 - i]
			o[x, i] = tuple(int(p * (1 - k) + q * k) for p, q in zip(a, b))
			o[x, h - 1 - i] = tuple(int(q * (1 - k) + p * k) for p, q in zip(a, b))
	return out


for f in sorted(os.listdir(SRC)):
	name, ext = os.path.splitext(f)
	if ext != ".webp" or not name.startswith(("mat_", "decal_")):
		continue
	img = Image.open(f"{SRC}/{f}").convert("RGB")
	if name.startswith(DECALS):
		l, t, r, b = CROP.get(name, (0.0, 0.0, 1.0, 1.0))
		img = img.crop((int(l * img.width), int(t * img.height), int(r * img.width), int(b * img.height)))
	elif name in SEAMLESS:
		(l, t, r, b), tone, contrast = SEAMLESS[name]
		img = img.crop((int(l * img.width), int(t * img.height), int(r * img.width), int(b * img.height)))
		img = seamless(ImageEnhance.Contrast(img.resize((SIZE, SIZE), Image.BOX)).enhance(contrast), tone)
		img.convert("RGBA").save(f"{OUT}/{name}.png")
		print(name, "(seamless)")
		continue
	elif name in PATTERN:
		(l, t, r, b), bright, colour = PATTERN[name]
		img = img.crop((int(l * img.width), int(t * img.height), int(r * img.width), int(b * img.height)))
		img = ImageEnhance.Color(ImageEnhance.Brightness(img).enhance(bright)).enhance(colour)
	else:
		img = cleanest(img)
	img = img.resize((SIZE, SIZE), Image.BOX)
	img = ImageEnhance.Contrast(img).enhance(1.1)
	if not name.startswith(DECALS):
		img = tileable(img)
	img.convert("RGBA").save(f"{OUT}/{name}.png")
	print(name)

# see-through textures (fences): drawn on black, so the dark is made transparent and the wire kept (a cutout texture)
CUTOUT = {"fence_chain_link": (0.0, 0.0, 0.5, 0.5), "fence_barbed_wire": (0.0, 0.0, 1.0, 1.0)}
for name, (l, t, r, b) in CUTOUT.items():
	if not os.path.exists(f"{SRC}/{name}.webp"):
		continue
	img = Image.open(f"{SRC}/{name}.webp").convert("RGB")
	img = img.crop((int(l * img.width), int(t * img.height), int(r * img.width), int(b * img.height))).resize((SIZE, SIZE), Image.BOX)
	out = Image.new("RGBA", img.size)
	for yy in range(img.height):
		for xx in range(img.width):
			c = img.getpixel((xx, yy))
			light = max(c)
			out.putpixel((xx, yy), (min(255, int(c[0] * 1.3)), min(255, int(c[1] * 1.3)), min(255, int(c[2] * 1.3)), 255 if light > 55 else 0))
	out.save(f"{OUT}/{name}.png")
	print(name, "(cutout)")

# 7a: the ore blocks (art/source/ore/<key>_ore.webp): the whole picture, so the mineral grains survive, made to tile
ORE_SRC, ORE_OUT = f"{SRC}/ore", "art/final/ore"
if os.path.isdir(ORE_SRC):
	os.makedirs(ORE_OUT, exist_ok=True)
	for f in sorted(os.listdir(ORE_SRC)):
		name, ext = os.path.splitext(f)
		if ext != ".webp" or not (name.endswith("_ore") or name in ("red_mud", "aluminium_block", "site_marker")):
			continue
		img = Image.open(f"{ORE_SRC}/{f}").convert("RGB").resize((SIZE, SIZE), Image.BOX)
		img = tileable(ImageEnhance.Contrast(img).enhance(1.1))
		img.convert("RGBA").save(f"{ORE_OUT}/{name}.png")
		print(name, "(ore)")

# art wave (2026-11-09): Phase 12's lined cell blocks (art/source/<name>.webp), whole-block tiles like the ores; make_assets.py
# copies art/final into the mod and art/hand_assets' models name them
for name in ("cell_liner", "settled_tails", "decant_tower"):
	if os.path.exists(f"{SRC}/{name}.webp"):
		img = Image.open(f"{SRC}/{name}.webp").convert("RGB").resize((SIZE, SIZE), Image.BOX)
		tileable(ImageEnhance.Contrast(img).enhance(1.1)).convert("RGBA").save(f"art/final/{name}.png")
		print(name, "(tile)")
