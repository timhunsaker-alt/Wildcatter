#!/usr/bin/env python3
"""
Start-world audit for the Built From Scratch film code (no game client): reads a save's region files, block entities, player and
saved data with plain Python, and checks a per-episode manifest of everything the episode relies on from earlier episodes.

    python3 tools/worldaudit.py <save or a folder holding one> <manifest.json>       # PASS / WARN / FAIL table, exit 1 on a FAIL
    python3 tools/worldaudit.py <save> --list x0 z0 x1 z1 [id-substring]             # dump block entities in a box (writing a manifest)
    python3 tools/worldaudit.py <save> --blocks x0 y0 z0 x1 y1 z1                     # dump non-air blocks in a box
    python3 tools/worldaudit.py <save> --player | --data <name>                      # the player's NBT, or data/<ns>/<name>.dat

It only reads. The manifest (e.g. fabric/src/gametest/resources/bfs08-deps.json) is a JSON object with "checks", a list of:
  {"name", "kind", "level": "fail"|"warn"|"info", "why", ...kind's fields}
kinds:
  be       at [x,y,z], id (block entity id), radius (search a box this far round 'at' for the nearest of that id; multiblocks keep
           their block entity on one cell), nbt {key: cond}, items {item id: cond} (summed over its Items list, or 'Items' in nbt),
           facing (the block's facing property)
  block    at, block (id or list of ids), props {name: value}
  cells    cells [[x,y,z], ...] or box [x0,y0,z0,x1,y1,z1], block ("air", "replaceable", "unbuilt" (no wildcatter or player-made
           block), an id or a list): every cell must be one
  count    box, block (id or list), min, max, group ("x"|"y"|"z": then some single plane must reach min)
  player   items {item id: cond} (inventory, summed), nbt {key: cond}
  quests   done [quest ids], not_done [quest ids] (wildcatter quests.dat, the only player's progress)
  data     file ("wildcatter/rules"), nbt {dotted.key: cond}
A cond is a number or string (equal), or a string ">0", ">=1000", "<1", "<=5", "!=x", "~substring", or a list [min, max].
Keys in nbt may be dotted (a.b.c) or index lists (Items.0.count).
The in-game layer (the episode's audit step) reads the same manifest's "readout" fields with the mod's own readouts.
"""
import gzip
import io
import json
import math
import os
import struct
import sys
import zlib

# ---- NBT --------------------------------------------------------------------------------------------------------------------------


def _payload(f, t):
    if t == 1:
        return struct.unpack('>b', f.read(1))[0]
    if t == 2:
        return struct.unpack('>h', f.read(2))[0]
    if t == 3:
        return struct.unpack('>i', f.read(4))[0]
    if t == 4:
        return struct.unpack('>q', f.read(8))[0]
    if t == 5:
        return struct.unpack('>f', f.read(4))[0]
    if t == 6:
        return struct.unpack('>d', f.read(8))[0]
    if t == 7:
        n = struct.unpack('>i', f.read(4))[0]
        return f.read(n)
    if t == 8:
        n = struct.unpack('>H', f.read(2))[0]
        return f.read(n).decode('utf8', 'replace')
    if t == 9:
        et = f.read(1)[0]
        n = struct.unpack('>i', f.read(4))[0]
        return [_payload(f, et) for _ in range(n)]
    if t == 10:
        d = {}
        while True:
            tt = f.read(1)[0]
            if tt == 0:
                return d
            n = struct.unpack('>H', f.read(2))[0]
            name = f.read(n).decode('utf8', 'replace')
            d[name] = _payload(f, tt)
    if t == 11:
        n = struct.unpack('>i', f.read(4))[0]
        return list(struct.unpack('>%di' % n, f.read(4 * n)))
    if t == 12:
        n = struct.unpack('>i', f.read(4))[0]
        return list(struct.unpack('>%dq' % n, f.read(8 * n)))
    raise ValueError('bad NBT tag %d' % t)


def nbt(raw):
    f = io.BytesIO(raw)
    t = f.read(1)[0]
    if t == 0:
        return {}
    n = struct.unpack('>H', f.read(2))[0]
    f.read(n)
    return _payload(f, t)


def nbt_file(path):
    raw = open(path, 'rb').read()
    if raw[:2] == b'\x1f\x8b':
        raw = gzip.decompress(raw)
    return nbt(raw)

# ---- the save ---------------------------------------------------------------------------------------------------------------------


def find_save(path):
    if os.path.exists(os.path.join(path, 'level.dat')):
        return path
    for kid in sorted(os.listdir(path)):
        p = os.path.join(path, kid)
        if os.path.isdir(p) and os.path.exists(os.path.join(p, 'level.dat')):
            return p
    sys.exit('no save (level.dat) in ' + path)


def _state(e):
    """A palette entry: {Name, Properties} (older saves), {id, properties}, or {'': id} for a block with no properties (26.x)."""
    if isinstance(e, str):
        return e, {}
    name = e.get('Name') or e.get('id') or e.get('') or '?'
    return name, e.get('Properties') or e.get('properties') or {}


class World:
    def __init__(self, path):
        self.root = find_save(path)
        dim = os.path.join(self.root, 'dimensions', 'minecraft', 'overworld')
        self.dim = dim if os.path.isdir(dim) else self.root
        self.regions = {}
        self.chunks = {}

    def _region(self, rx, rz):
        key = (rx, rz)
        if key not in self.regions:
            p = os.path.join(self.dim, 'region', 'r.%d.%d.mca' % (rx, rz))
            self.regions[key] = open(p, 'rb').read() if os.path.exists(p) else None
        return self.regions[key]

    def chunk(self, cx, cz):
        key = (cx, cz)
        if key in self.chunks:
            return self.chunks[key]
        c = None
        data = self._region(cx >> 5, cz >> 5)
        if data:
            i = (cx & 31) + (cz & 31) * 32
            off = int.from_bytes(data[i * 4:i * 4 + 3], 'big')
            if off:
                o = off * 4096
                ln = struct.unpack('>i', data[o:o + 4])[0]
                comp = data[o + 4]
                body = data[o + 5:o + 4 + ln]
                if comp & 128:
                    p = os.path.join(self.dim, 'region', 'c.%d.%d.mcc' % (cx, cz))
                    body = open(p, 'rb').read()
                    comp &= 127
                if comp == 1:
                    raw = gzip.decompress(body)
                elif comp == 2:
                    raw = zlib.decompress(body)
                elif comp == 3:
                    raw = body
                else:
                    raise ValueError('chunk %d,%d: compression %d not read (LZ4?)' % (cx, cz, comp))
                c = nbt(raw)
                c['_bes'] = {(b['x'], b['y'], b['z']): b for b in c.get('block_entities', [])}
                c['_secs'] = {s.get('Y'): s for s in c.get('sections', [])}
        self.chunks[key] = c
        return c

    def block(self, x, y, z):
        """(id, {props}) of the block, or (None, {}) where the chunk was never saved."""
        c = self.chunk(x >> 4, z >> 4)
        if c is None:
            return None, {}
        s = c['_secs'].get(y >> 4)
        if s is None or 'block_states' not in s:
            return 'minecraft:air', {}
        bs = s['block_states']
        pal = bs.get('palette', [])
        if len(pal) == 1 or 'data' not in bs:
            return _state(pal[0] if pal else {'Name': 'minecraft:air'})
        bits = max(4, math.ceil(math.log2(len(pal))))
        per = 64 // bits
        idx = ((y & 15) * 16 + (z & 15)) * 16 + (x & 15)
        word = bs['data'][idx // per] & 0xFFFFFFFFFFFFFFFF
        v = (word >> ((idx % per) * bits)) & ((1 << bits) - 1)
        return _state(pal[v] if v < len(pal) else {'Name': '?'})

    def be(self, x, y, z):
        c = self.chunk(x >> 4, z >> 4)
        return None if c is None else c['_bes'].get((x, y, z))

    def bes_in(self, x0, z0, x1, z1, y0=-64, y1=320):
        out = []
        for cx in range(min(x0, x1) >> 4, (max(x0, x1) >> 4) + 1):
            for cz in range(min(z0, z1) >> 4, (max(z0, z1) >> 4) + 1):
                c = self.chunk(cx, cz)
                if c is None:
                    continue
                for (x, y, z), b in c['_bes'].items():
                    if min(x0, x1) <= x <= max(x0, x1) and min(z0, z1) <= z <= max(z0, z1) and y0 <= y <= y1:
                        out.append(b)
        return out

    def player(self):
        d = os.path.join(self.root, 'players', 'data')
        if os.path.isdir(d):
            files = [f for f in os.listdir(d) if f.endswith('.dat')]
            if len(files) == 1:
                return nbt_file(os.path.join(d, files[0]))
        lvl = nbt_file(os.path.join(self.root, 'level.dat'))
        return lvl.get('Data', {}).get('Player', {})

    def data(self, name):
        for base in (os.path.join(self.dim, 'data'), os.path.join(self.root, 'data')):
            p = os.path.join(base, name + '.dat')
            if os.path.exists(p):
                return nbt_file(p)
        return None

# ---- conditions -------------------------------------------------------------------------------------------------------------------


def get(d, key):
    for part in str(key).split('.'):
        if isinstance(d, list):
            try:
                d = d[int(part)]
            except (ValueError, IndexError):
                return None
        elif isinstance(d, dict):
            if part not in d:
                return None
            d = d[part]
        else:
            return None
    return d


def ok(cond, v):
    if isinstance(cond, list):
        return v is not None and isinstance(v, (int, float)) and cond[0] <= v <= cond[1]
    if isinstance(cond, str):
        for op in ('>=', '<=', '!=', '>', '<'):
            if cond.startswith(op):
                rest = cond[len(op):].strip()
                if op == '!=':
                    return str(v) != rest
                try:
                    a, b = float(v), float(rest)
                except (TypeError, ValueError):
                    return False
                return {'>=': a >= b, '<=': a <= b, '>': a > b, '<': a < b}[op]
        if cond.startswith('~'):
            return v is not None and cond[1:] in str(v)
        return str(v) == cond
    if isinstance(cond, bool):
        return v in (cond, 1 if cond else 0)
    if isinstance(cond, (int, float)):
        try:
            return abs(float(v) - cond) < 1e-9
        except (TypeError, ValueError):
            return False
    return v == cond


def fmt(v):
    if isinstance(v, float):
        return ('%.4g' % v) if abs(v) < 1e5 else '%.0f' % v
    return str(v)


def item_counts(items):
    out = {}
    for st in items or []:
        if isinstance(st, dict) and 'id' in st:
            out[st['id']] = out.get(st['id'], 0) + st.get('count', st.get('Count', 1))
    return out

# ---- checks -----------------------------------------------------------------------------------------------------------------------


def check(w, c):
    """(passed, where, found) for one manifest check."""
    k = c['kind']
    if k == 'be':
        x, y, z = c['at']
        r = c.get('radius', 0)
        want = c['id']
        best = None
        for b in w.bes_in(x - r, z - r, x + r, z + r, y - r, y + r):
            if b.get('id') == want:
                d = abs(b['x'] - x) + abs(b['y'] - y) + abs(b['z'] - z)
                if best is None or d < best[0]:
                    best = (d, b)
        if best is None:
            name, _ = w.block(x, y, z)
            return False, '%d %d %d' % (x, y, z), 'no %s within %d (block there: %s)' % (want.split(':')[-1], r, name)
        b = best[1]
        where = '%d %d %d' % (b['x'], b['y'], b['z'])
        found, good = [], True
        if 'facing' in c:
            _, props = w.block(b['x'], b['y'], b['z'])
            f = props.get('facing', props.get('horizontal_facing'))
            good &= f == c['facing']
            found.append('facing %s' % f)
        for key, cond in c.get('nbt', {}).items():
            v = get(b, key)
            good &= ok(cond, v)
            found.append('%s %s' % (key, fmt(v)))
        if 'items' in c:
            have = item_counts(b.get('Items', []))
            for iid, cond in c['items'].items():
                v = have.get(iid, 0)
                good &= ok(cond, v)
                found.append('%s x%s' % (iid.split(':')[-1], v))
        return good, where, ', '.join(found) or 'there'
    if k == 'block':
        x, y, z = c['at']
        name, props = w.block(x, y, z)
        want = c['block'] if isinstance(c['block'], list) else [c['block']]
        good = name in want
        for p, v in c.get('props', {}).items():
            good &= str(props.get(p)) == str(v)
        extra = ' ' + ','.join('%s=%s' % kv for kv in sorted(props.items())) if c.get('props') else ''
        return good, '%d %d %d' % (x, y, z), (name or 'never saved') + extra
    if k == 'cells':
        cells = c.get('cells')
        if cells is None:
            x0, y0, z0, x1, y1, z1 = c['box']
            cells = [[x, y, z] for x in range(min(x0, x1), max(x0, x1) + 1) for y in range(min(y0, y1), max(y0, y1) + 1)
                     for z in range(min(z0, z1), max(z0, z1) + 1)]
        want = c['block'] if isinstance(c['block'], list) else [c['block']]
        bad = []
        for x, y, z in cells:
            name, _ = w.block(x, y, z)
            if name is None:
                bad.append('%d %d %d never saved' % (x, y, z))
                continue
            short = name.split(':')[-1]
            if 'air' in want and short in ('air', 'cave_air', 'void_air'):
                continue
            if 'replaceable' in want and short in REPLACEABLE:
                continue
            if 'unbuilt' in want and not name.startswith('wildcatter:') and short not in BUILT:
                continue
            if name in want:
                continue
            bad.append('%d %d %d %s' % (x, y, z, short))
        where = '%d cells from %s' % (len(cells), ' '.join(map(str, cells[0])))
        return not bad, where, ('all %s' % '/'.join(x.split(':')[-1] for x in want)) if not bad else '; '.join(bad[:6]) + (
            ' (+%d more)' % (len(bad) - 6) if len(bad) > 6 else '')
    if k == 'count':
        x0, y0, z0, x1, y1, z1 = c['box']
        want = c['block'] if isinstance(c['block'], list) else [c['block']]
        groups = {}
        total = 0
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for y in range(min(y0, y1), max(y0, y1) + 1):
                    name, _ = w.block(x, y, z)
                    if name in want:
                        total += 1
                        g = {'x': x, 'y': y, 'z': z}.get(c.get('group'), 0)
                        groups[g] = groups.get(g, 0) + 1
        n = max(groups.values()) if c.get('group') and groups else total
        good = n >= c.get('min', 1) and n <= c.get('max', 10 ** 9)
        found = '%d %s' % (total, '/'.join(x.split(':')[-1] for x in want))
        if c.get('group'):
            found += '; by %s: %s' % (c['group'], ', '.join('%s=%d' % kv for kv in sorted(groups.items())) or 'none')
        return good, 'box %s' % ' '.join(map(str, c['box'])), found
    if k == 'player':
        p = w.player()
        have = item_counts(p.get('Inventory', []))
        found, good = [], True
        for iid, cond in c.get('items', {}).items():
            v = have.get(iid, 0)
            good &= ok(cond, v)
            found.append('%s x%s' % (iid.split(':')[-1], v))
        for key, cond in c.get('nbt', {}).items():
            v = get(p, key)
            good &= ok(cond, v)
            found.append('%s %s' % (key, fmt(v)))
        return good, 'player', ', '.join(found)
    if k == 'quests':
        d = w.data('wildcatter/quests') or {}
        prog = d.get('data', d)
        players = prog.get('players', prog)
        done = set()
        if isinstance(players, dict):
            for v in players.values():
                if isinstance(v, dict):
                    done |= set(v.get('done', []))
        elif isinstance(players, list):
            for v in players:
                if isinstance(v, dict):
                    done |= set(get(v, 'progress.done') or v.get('done', []) or [])
        done = {q.split(':')[-1] for q in done}
        miss = [q for q in c.get('done', []) if q not in done]
        early = [q for q in c.get('not_done', []) if q in done]
        found = '%d quests done' % len(done)
        if miss:
            found += '; NOT done: ' + ', '.join(miss)
        if early:
            found += '; ALREADY done: ' + ', '.join(early)
        return not miss and not early, 'quests.dat', found
    if k == 'data':
        d = w.data(c['file'])
        if d is None:
            return False, c['file'], 'no such file'
        found, good = [], True
        for key, cond in c.get('nbt', {}).items():
            v = get(d, key)
            good &= ok(cond, v)
            found.append('%s %s' % (key, fmt(v)))
        return good, c['file'], ', '.join(found)
    raise ValueError('unknown kind ' + k)


REPLACEABLE = {'air', 'cave_air', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'dead_bush', 'bush', 'snow', 'water', 'vine', 'leaf_litter',
               'dandelion', 'poppy', 'firefly_bush', 'short_dry_grass', 'tall_dry_grass'}


# blocks a player puts down: 'unbuilt' cells may hold anything else (ground, plants, water, ores)
BUILT = {'chest', 'crafting_table', 'furnace', 'hopper', 'torch', 'ladder', 'glass', 'bricks', 'cobblestone', 'stone_bricks', 'iron_block',
         'oak_planks', 'spruce_planks', 'birch_planks', 'barrel', 'campfire', 'rail', 'scaffolding'}


def audit(w, manifest):
    rows = []
    for c in manifest['checks']:
        try:
            good, where, found = check(w, c)
        except Exception as e:  # a check that cannot be read fails, with why
            good, where, found = False, '?', 'ERROR %s: %s' % (type(e).__name__, e)
        level = c.get('level', 'fail')
        res = 'PASS' if good else {'fail': 'FAIL', 'warn': 'WARN', 'info': 'INFO'}[level]
        rows.append((res, c['name'], where, c.get('expect', ''), found, c.get('why', '')))
    return rows


def table(rows, title):
    out = ['# ' + title, '']
    w1 = max(len(r[1]) for r in rows)
    w2 = max(len(r[2]) for r in rows)
    for i, (res, name, where, expect, found, why) in enumerate(rows, 1):
        out.append('%2d  %-4s  %-*s  %-*s  %s' % (i, res, w1, name, w2, where, found))
        if res != 'PASS':
            if expect:
                out.append('%s  expected: %s' % (' ' * (10 + w1 + w2), expect))
            if why:
                out.append('%s  why: %s' % (' ' * (10 + w1 + w2), why))
    n = {k: sum(1 for r in rows if r[0] == k) for k in ('PASS', 'WARN', 'INFO', 'FAIL')}
    out.append('')
    out.append('%d checks: %d PASS, %d WARN, %d INFO, %d FAIL -> %s' % (len(rows), n['PASS'], n['WARN'], n['INFO'], n['FAIL'],
                                                                        'FAIL' if n['FAIL'] else 'PASS'))
    return '\n'.join(out), n['FAIL']


def main(argv):
    if len(argv) < 3:
        sys.exit(__doc__)
    w = World(argv[1])
    if argv[2] == '--list':
        x0, z0, x1, z1 = map(int, argv[3:7])
        flt = argv[7] if len(argv) > 7 else ''
        for b in sorted(w.bes_in(x0, z0, x1, z1), key=lambda b: (b['x'], b['z'], b['y'])):
            if flt in b.get('id', ''):
                name, props = w.block(b['x'], b['y'], b['z'])
                small = {k: v for k, v in b.items() if k not in ('x', 'y', 'z', 'id', 'components', 'keepPacked') and len(str(v)) < 200}
                print(b.get('id'), b['x'], b['y'], b['z'], props or '', str(small)[:500])
        return 0
    if argv[2] == '--blocks':
        x0, y0, z0, x1, y1, z1 = map(int, argv[3:9])
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1):
                    name, props = w.block(x, y, z)
                    if name and not name.endswith(':air'):
                        print(x, y, z, name, props or '')
        return 0
    if argv[2] == '--player':
        p = w.player()
        print(json.dumps({k: v for k, v in p.items() if not isinstance(v, bytes)}, indent=1, default=str)[:20000])
        return 0
    if argv[2] == '--data':
        print(json.dumps(w.data(argv[3]), indent=1, default=str)[:20000])
        return 0
    manifest = json.load(open(argv[2]))
    rows = audit(w, manifest)
    text, fails = table(rows, '%s: %s on %s' % (manifest.get('episode', '?'), os.path.basename(argv[2]), w.root))
    print(text)
    return 1 if fails else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
