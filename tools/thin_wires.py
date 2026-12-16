#!/usr/bin/env python3
"""Thin wires for single- and split-phase runs (docs/thin-wires-plan.md; Tim, 2026-12-16).

A cable_lv, single_phase_cable or branch_cable whose `look` is one_hot or two_hots is drawn as its conductors in one flat row, touching,
no sheath (DECIDED T4 (b)): one hot, the neutral and the ground, or hot A, the neutral, hot B and the ground (T3 (a)), each 1, 1.5, 2
or 2.5 px across by gauge (T6 (a)), in the colours of the world's standard (the `colours` blockstate; T5 (c)). The row is fixed in
world axes so neighbouring cells meet strand to strand: along x on a north-south run, along z on an east-west or a vertical run.
A bend turns each strand on its own; where the row would cross itself the strands of one direction step a strand's height over the
others. Three arms or more meet in a 4 x 4 x 2 px junction box (T9 (a); NEC 300.15), larger where the row is wider.

block/ThinWires.java keeps the same numbers for the outline (T7 (b)). Run from the repo root: python3 tools/thin_wires.py
(tools/wire_look.py runs it as part of the wire look).
"""
import json, os

ROOT = "common/src/main/resources"
ASSETS = f"{ROOT}/assets/wildcatter"
ns = "wildcatter"

GAUGES = ("small", "medium", "large", "very_large")
STRAND = (1.0, 1.5, 2.0, 2.5)                      # px by gauge (DECIDED T6 (a)); ThinWires.STRAND
LOOKS = {"one_hot": ("a", "n", "g"), "two_hots": ("a", "n", "b", "g")}   # the row's order; ThinWires.ORDER
STANDARDS = ("na", "iec")
# the strands' textures by standard (DECIDED T5 (c)): NEC hot A black, hot B red, neutral white, ground bare; IEC L brown, N blue, PE
# green-yellow (a two-hot run is never thin on an IEC world, T8 (b); B is given a texture all the same)
TEXTURES = {"na": {"a": "strand_black", "b": "strand_red", "n": "strand_white", "g": "strand_bare"},
	"iec": {"a": "strand_brown", "b": "strand_black", "n": "strand_blue", "g": "strand_green_yellow"}}
SIDES = ("down", "up", "north", "south", "west", "east")   # Direction order (ordinal = bit)
AXIS = {"down": "y", "up": "y", "north": "z", "south": "z", "west": "x", "east": "x"}
SIGN = {"down": -1, "up": 1, "north": -1, "south": 1, "west": -1, "east": 1}
EPS = 0.02


def save_json(path, obj):
	os.makedirs(os.path.dirname(path), exist_ok=True)
	with open(path, "w") as f:
		json.dump(obj, f, indent=1)
		f.write("\n")


def r(v):
	return round(v, 4)


def box(lo, hi, tex):
	faces = {f: {"uv": [0, 0, 16, 16], "texture": tex} for f in ("north", "south", "east", "west", "up", "down")}
	return {"from": [r(v) for v in lo], "to": [r(v) for v in hi], "faces": faces}


def offsets(n, w):
	"""The centre of each strand across the row, from the cell's middle (ThinWires.offset)."""
	return [-n * w / 2 + w * (i + 0.5) for i in range(n)]


def row_axis(side):
	"""The axis the row lies along on an arm: x on a north-south arm, z on an east-west or vertical one."""
	return "x" if AXIS[side] == "z" else "z"


def thick_axis(side):
	"""The axis of a strand's height: y on a level arm, x on a vertical one."""
	return "x" if AXIS[side] == "y" else "y"


def piece(along, lo_a, hi_a, centre, w, level=0.0):
	"""A strand along an axis: from lo_a to hi_a on `along`; `centre` gives its other two coordinates' centres (dict)."""
	lo, hi = {}, {}
	for k in "xyz":
		if k == along:
			lo[k], hi[k] = min(lo_a, hi_a), max(lo_a, hi_a)
		else:
			c = centre[k] + (level * w if k == "y" else 0)
			lo[k], hi[k] = c - w / 2, c + w / 2
	return [lo["x"], lo["y"], lo["z"]], [hi["x"], hi["y"], hi["z"]]


def arm(side, keys, w):
	"""One arm: every strand from the cell's face to the edge of the middle (8 -/+ W/2 on the arm's axis)."""
	n = len(keys)
	W = n * w
	a = AXIS[side]
	edge, inner = (0, 8 - W / 2) if SIGN[side] < 0 else (16, 8 + W / 2)
	out = []
	for key, o in zip(keys, offsets(n, w)):
		centre = {"x": 8, "y": 8, "z": 8}
		centre[row_axis(side)] = 8 + o
		lo, hi = piece(a, edge, inner, centre, w)
		out.append(box(lo, hi, f"#{key}"))
	return out


def straight(axis, keys, w):
	"""The middle of a straight run (or a run's end): each strand across the middle on its axis."""
	side = {"x": "east", "y": "up", "z": "south"}[axis]
	n = len(keys)
	W = n * w
	out = []
	for key, o in zip(keys, offsets(n, w)):
		centre = {"x": 8, "y": 8, "z": 8}
		centre[row_axis(side)] = 8 + o
		lo, hi = piece(axis, 8 - W / 2, 8 + W / 2, centre, w)
		out.append(box(lo, hi, f"#{key}"))
	return out


def bend(s1, s2, keys, w):
	"""The middle of a bend between two arms on different axes. Pieces only touch, never overlap, so no two faces fight."""
	n = len(keys)
	W = n * w
	offs = offsets(n, w)
	inner = lambda side: 8 + SIGN[side] * W / 2
	axes = {AXIS[s1]: s1, AXIS[s2]: s2}
	out = []
	if set(axes) == {"x", "z"}:
		sx, sz = axes["x"], axes["z"]
		# each strand turns at its hub (8 + o, 8 + o) in x and z; the east-west piece takes the hub. North with east, and south with
		# west, would cross: there the north-south pieces run a strand's height up, stepping up just outside the middle (a hair
		# wider than the arm, so no face is shared) and down onto the hub
		cross = (sz, sx) in (("north", "east"), ("south", "west"))
		for key, o in zip(keys, offs):
			h = 8 + o
			lo, hi = piece("x", h - SIGN[sx] * w / 2, inner(sx), {"x": 0, "y": 8, "z": h}, w)
			out.append(box(lo, hi, f"#{key}"))
			hub_edge = h - SIGN[sz] * w / 2
			if not cross:
				lo, hi = piece("z", inner(sz), hub_edge, {"x": h, "y": 8, "z": 0}, w)
				out.append(box(lo, hi, f"#{key}"))
				continue
			outside = inner(sz) + SIGN[sz] * w
			lo, hi = piece("z", outside - SIGN[sz] * EPS, hub_edge, {"x": h, "y": 8, "z": 0}, w, 1.0)
			out.append(box(lo, hi, f"#{key}"))
			out.append(box([h - w / 2, 8 + w / 2, h - w / 2], [h + w / 2, 8 + 1.5 * w, h + w / 2], f"#{key}"))   # down onto the hub
			z0, z1 = sorted((outside, inner(sz) - SIGN[sz] * EPS))
			out.append(box([h - w / 2 - EPS, 8 - w / 2 - EPS, z0], [h + w / 2 + EPS, 8 + 1.5 * w + EPS, z1], f"#{key}"))   # the step up
	elif set(axes) == {"x", "y"}:
		sx, sy = axes["x"], axes["y"]
		# the row lies along z on both: each strand turns in its own plane z = 8 + o; the level piece takes the corner
		for key, o in zip(keys, offs):
			h = 8 + o
			lo, hi = piece("x", 8 - SIGN[sx] * w / 2, inner(sx), {"x": 0, "y": 8, "z": h}, w)
			out.append(box(lo, hi, f"#{key}"))
			lo, hi = piece("y", 8 + SIGN[sy] * w / 2, inner(sy), {"x": 8, "y": 0, "z": h}, w)
			out.append(box(lo, hi, f"#{key}"))
	else:
		sz, sy = axes["z"], axes["y"]
		# the level strand comes to its hub (8 + o, 8 + o); the hub rises (or drops, for a run going down) a strand's height, and a
		# short piece along x at that height takes it to x = 8, where the vertical row stands
		lvl = 1.0 if SIGN[sy] > 0 else -1.0
		for key, o in zip(keys, offs):
			h = 8 + o
			lo, hi = piece("z", inner(sz), h - SIGN[sz] * w / 2, {"x": h, "y": 8, "z": 0}, w)
			out.append(box(lo, hi, f"#{key}"))
			yl, yh = sorted((8 - lvl * w / 2, 8 + lvl * 1.5 * w))
			out.append(box([h - w / 2, yl, h - w / 2], [h + w / 2, yh, h + w / 2], f"#{key}"))
			if abs(o) > 1e-6:
				x0, x1 = (8 - w / 2, h - w / 2) if o > 0 else (h + w / 2, 8 + w / 2)
				lo, hi = piece("x", x0, x1, {"x": 0, "y": 8, "z": h}, w, lvl)
				out.append(box(lo, hi, f"#{key}"))
			start = 8 + lvl * 1.5 * w
			if (inner(sy) - start) * SIGN[sy] > 1e-6:
				lo, hi = piece("y", start, inner(sy), {"x": 8, "y": 0, "z": h}, w)
				out.append(box(lo, hi, f"#{key}"))
	return out


def junction(keys, w, tall):
	"""A small steel box where three or more arms meet: 4 x 4 x 2 px, or a pixel wider than the row (a cube with a vertical arm)."""
	n = len(keys)
	b = max(4.0, n * w + 1)
	hgt = b if tall else max(2.0, w + 1)
	return [box([8 - b / 2, 8 - hgt / 2, 8 - b / 2], [8 + b / 2, 8 + hgt / 2, 8 + b / 2], "#box")]


def mask_of(sides):
	return sum(1 << SIDES.index(s) for s in sides)


def when_mask(mask):
	return {s: ("true" if mask >> i & 1 else "false") for i, s in enumerate(SIDES)}


def geometry(name, elements):
	save_json(f"{ASSETS}/models/block/thin/{name}.json", {"parent": "minecraft:block/block", "elements": elements})


def textured(name, parent, std):
	t = {k: f"{ns}:block/{v}" for k, v in TEXTURES[std].items()}
	t["particle"] = t["a"]
	t["box"] = f"{ns}:block/mat/mat_galvanized"
	save_json(f"{ASSETS}/models/block/thin/{name}.json", {"parent": f"{ns}:block/thin/{parent}", "textures": t})


def models():
	"""Writes every thin model: per look and gauge the geometry, and per standard its textured child. Returns the core kinds by mask."""
	kinds = {}
	for look, keys in LOOKS.items():
		for g, w in zip(GAUGES, STRAND):
			base = f"{look}_{g}"
			for side in SIDES:
				geometry(f"{base}_arm_{side}", arm(side, keys, w))
			for axis in "xyz":
				geometry(f"{base}_straight_{axis}", straight(axis, keys, w))
			for i, s1 in enumerate(SIDES):
				for s2 in SIDES[i + 1:]:
					if AXIS[s1] != AXIS[s2]:
						geometry(f"{base}_bend_{s1}_{s2}", bend(s1, s2, keys, w))
			geometry(f"{base}_box_flat", junction(keys, w, False))
			geometry(f"{base}_box_tall", junction(keys, w, True))
			for std in STANDARDS:
				for kind in [f"arm_{s}" for s in SIDES] + [f"straight_{a}" for a in "xyz"] + [f"bend_{a}_{b}" for i, a in enumerate(SIDES)
						for b in SIDES[i + 1:] if AXIS[a] != AXIS[b]] + ["box_flat", "box_tall"]:
					textured(f"{base}_{kind}_{std}", f"{base}_{kind}", std)
	for mask in range(64):
		on = [s for i, s in enumerate(SIDES) if mask >> i & 1]
		if len(on) == 0:
			kinds[mask] = ["straight_z", "arm_north", "arm_south"]    # a lone piece: a short run north-south
		elif len(on) == 1:
			kinds[mask] = [f"straight_{AXIS[on[0]]}"]
		elif len(on) == 2 and AXIS[on[0]] == AXIS[on[1]]:
			kinds[mask] = [f"straight_{AXIS[on[0]]}"]
		elif len(on) == 2:
			kinds[mask] = [f"bend_{on[0]}_{on[1]}"]
		else:
			kinds[mask] = ["box_tall" if any(AXIS[s] == "y" for s in on) else "box_flat"]
	return kinds


def thin_parts(kinds, extra=None):
	"""The multipart entries of the thin looks for a block whose arms are its six sides."""
	extra = extra or {}
	parts = []
	by_kind = {}
	for mask, ks in kinds.items():
		for k in ks:
			by_kind.setdefault(k, []).append(mask)
	for look in LOOKS:
		for g in GAUGES:
			for std in STANDARDS:
				cond = {"look": look, "gauge": g, "colours": std, **extra}
				for side in SIDES:
					parts.append({"when": {"AND": [{side: "true"}] + [{k: v} for k, v in cond.items()]}, "apply": {"model": f"{ns}:block/thin/{look}_{g}_arm_{side}_{std}"}})
				for kind, masks in by_kind.items():
					if kind.startswith("arm_"):
						continue
					when = {"AND": [{"OR": [when_mask(m) for m in masks]}] + [{k: v} for k, v in cond.items()]}
					parts.append({"when": when, "apply": {"model": f"{ns}:block/thin/{look}_{g}_{kind}_{std}"}})
				# the lone piece's two arms
				parts.append({"when": {"AND": [when_mask(0)] + [{k: v} for k, v in cond.items()]}, "apply": {"model": f"{ns}:block/thin/{look}_{g}_arm_north_{std}"}})
				parts.append({"when": {"AND": [when_mask(0)] + [{k: v} for k, v in cond.items()]}, "apply": {"model": f"{ns}:block/thin/{look}_{g}_arm_south_{std}"}})
	return parts


def branch_parts():
	"""A branch cable runs along its axis whatever its arms: both arms and the straight middle."""
	parts = []
	ends = {"x": ("west", "east"), "y": ("down", "up"), "z": ("north", "south")}
	for look in LOOKS:
		for g in GAUGES:
			for std in STANDARDS:
				for axis, (a, b) in ends.items():
					cond = {"look": look, "gauge": g, "colours": std, "axis": axis}
					for m in (f"arm_{a}", f"arm_{b}", f"straight_{axis}"):
						parts.append({"when": dict(cond), "apply": {"model": f"{ns}:block/thin/{look}_{g}_{m}_{std}"}})
	return parts


def with_look_cable(parts):
	"""The chunky cable's own entries, drawn only while its look is `cable`."""
	out = []
	for p in parts:
		when = p.get("when")
		if when is None:
			out.append({"when": {"look": "cable"}, "apply": p["apply"]})
		elif "AND" in when:
			out.append({"when": {"AND": when["AND"] + [{"look": "cable"}]}, "apply": p["apply"]})
		else:
			out.append({"when": {**when, "look": "cable"}, "apply": p["apply"]})
	return out


def clear():
	d = f"{ASSETS}/models/block/thin"
	if os.path.isdir(d):
		for f in os.listdir(d):
			os.remove(f"{d}/{f}")


if __name__ == "__main__":
	clear()
	print(len(models()), "masks")
