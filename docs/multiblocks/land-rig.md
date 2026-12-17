# Land rig (APPROVED 2026-10-31 with the Phase 4.5h plan)

The late-game drilling rig: a 1,000 hp AC land rig built from distinct true-size parts (README, "Big parts"), fed 4.16 kV
three-phase. At full power it drills five times faster than the small mast rig (docs/multiblocks/well-site.md), and it is the only
rig that reaches the deep fields. Values are approximate, drawn from typical rigs of this class (rated for about 3,000 to 3,700 m).

## Parts
| Part | Cells (W x H x L) | Real-world basis |
|---|---|---|
| `rig_substructure` (controller) | 9 x 6 x 9 | Box-on-box substructure: the drill floor 6 m (20 ft) up on two side boxes 2 m wide, the blowout preventer space between them. The hole is the ground cell under the rotary table, a gap in its footprint. The driller's console is on the floor. |
| `rig_mast` | 3 x 43 x 3, on the floor | 142 ft (43 m) mast, about 165 t (365,000 lb) hook load: four legs, girts and braces (the V-door's bottom bay open), the top drive's guide beam 0.6 m behind the well, the racking board 27 m up, the crown block |
| `rig_drawworks` | 6 x 3 x 3, on the floor | 1,000 hp (750 kW) AC drawworks: drum, AC motor, disc brakes |
| `top_drive` | an item, clicked into the mast | 250-ton AC top drive, 400 hp (300 kW), with the traveling block and hook: an NOV TDS-10SH (0 to 182 rpm, 22,288 ft-lb continuous, unit height 5,561 mm, stack-up 8,482 mm with the hook and block, 8,165 kg; brochure 5931_ENG_v01, 2019; docs/top-drive-plan.md) |
| `mud_pump` (two) | 5 x 3 x 3 | 1,000 hp (750 kW) triplex mud pump, 120 strokes a minute, its AC motor on top and the belt guard over its sheave |
| `mud_tanks` | 3 x 3 x 12 | Active mud system, 60 m3 (about 380 bbl), the shale shaker on top |
| `rig_drive_house` | 12 x 4 x 4 | VFD house, a 40 ft container: a 2,500 kVA 4.16 kV / 600 V rig transformer and the drives for every motor |

## Layout (facing north; x east, z south; offsets from the hole H, the ground cell under the rotary table)
Each letter is a part's main cell. The V-door (where pipe comes up to the floor) is the north side.
```
ground (y 0):                                         drill floor (y 6, on the substructure):
  x: -6  -4    -1  0  1    3  4    6  8 10    14
z -5   .  .     .  .  .    .  .    T  .  .     .         A at (-1, 6, -1): the mast's north-west leg; its legs stand at
z -4   .  S     .  .  .    .  .    .  .  P     .           x -1 and 1, z -1 and 1, the top drive running down the middle
z  0   .  .     .  H  .    .  .    .  .  Q     .         W at (-3, 6, 2): the drawworks, behind the hole
z  7   D  .     .  .  .    .  .    .  .  .     .
```
- S: substructure, x -4..4, z -4..4; its side boxes x -4..-3 and 3..4 from the ground to y 4, the floor (y 5) across all of it.
- T: mud tanks, x 6..8, z -5..6, 3 high.
- P, Q: the two mud pumps, x 10..14, z -4..-2 and 0..2, 3 high.
- D: drive house, x -6..5, z 7..10, 4 high. Its 4.16 kV terminal is on its west end, the main cell's west face.

## Controller, rotation, forming
- The substructure is the controller and the origin: put it down first, its hole over the place to drill. The machine turns
  with it (four facings).
- The mast and the drawworks snap into their places when clicked on the floor. The ground parts snap into their places when
  clicked on the ground within 16 blocks of the substructure. The substructure's readout names the next missing part.
- The top drive is clicked into the formed mast and is kept by the substructure; breaking the substructure drops it.
- The controller checks every 20 ticks. Removing any part stops the rig; it forms again when the part goes back.

## How it works
- Right-click the driller's console (the substructure) to start or stop drilling.
- The drive house is a balanced three-phase load at 4.16 kV, power factor 0.95 (the drives' front end):
  drilling 1.9 MW (top drive 300 kW, two pumps at 750 kW, auxiliaries 100 kW); a connection 850 kW (drawworks 750 kW and the
  auxiliaries); formed but idle 100 kW.
- Power limit (a rig's power management system): the drives trim their load to keep the island at or above 99.2 % of the
  standard frequency (59.5 Hz, IEC 49.6 Hz). An underpowered rig drills slower instead of tripping the plant. Below 90 % voltage
  the drives stop on undervoltage, and they start again when it comes back.
- When the rig wants more power (drilling starts: 100 kW to 1.9 MW; a connection ends: 850 kW to 1.9 MW), the drives carry on at the
  power they had and climb from there, 10 % of what the rig now wants a second (190 kW a second drilling) while the frequency holds.
  The plant does not see the new demand as one step (**DECIDED, Tim 2026-12-17**). On a plant with power to spare the rig is at full
  power 9.5 s after drilling starts and 5.5 s after a connection. When it wants less, it keeps the power it had, up to the new figure.
  This is the rig's alone: the other drive loads (crane, header house, frequency converter, rectifiers) are as they were.
  - **What the climb costs:** a 27 m stand takes 5.4 s at full power; with the climb the first takes about 10 s and each one after a
    connection about 7 s. On a plant with power to spare, 100 m take 75 s instead of 65 s, connections included. On a busy server it
    costs more: the climb is held to one solve interval's worth (4 ticks) a solve, so with solves 12 ticks apart 100 m take 86 s.
  - **Still one step:** a demand that comes back from nothing, as there is no power to carry on at. Taking a part out stops the rig,
    and its power limit climbs meanwhile with nothing drawn; when the part is put back while it is still set to drill, the load lands
    at once, and a set too small for it can trip. It was so before, and the decision above leaves it so.
- Drilling: 4 ticks a block at full power (the small rig takes 20), slower in proportion to the power it gets, so also
  while it climbs to full power. It drills a 27 m stand (three 9 m joints), then makes a 15 s connection: the pumps stop and the
  drawworks hoists. Its depth has no limit: it drills to the first field under the hole, or to bedrock.
- Mud: each block drilled takes 80 L of water from the 60,000 L tanks (the 8.5 in hole is about 37 L a metre, plus surface
  losses). A pump on water pipe fills the tanks. With no water it stops: NO MUD.
- Ports (docs/ports.md): the water pipe joins the mud tanks only at the suction, the west side of the cell at z11; the diesel line
  for oil-based mud (steel) only at its fill nozzle, the west side of the cell at z10, one cell over (**DECIDED, Tim 2026-12-13**).
- Strike: WELL COMPLETE. The right wellhead goes into the hole cell under the floor. Break the rig down to move it.

## Added while building (4.5h)
- `cable_mv`: 4.16 kV three-phase cable (A B C N G), the 5 kV class member of the existing MV cable family (1/0, 4/0, 500 kcmil).
  The drive house needs a three-phase 4.16 kV feed and there was none: the 4.16 kV tier had only single wires.
- The well casing is unbreakable, like bedrock (Tim, 2026-10-31): real casing is steel cemented into the rock, and a miner who
  tunnels into one knows it is a well. The fields are not blocks in the rock, so mining past a well takes nothing from it.

## Deep fields
A second grid of fields, separate from the shallow ones so they do not change: 128-block cells, half of them with a field,
16 to 24 blocks across in radius, the top between y -58 and -50. Oil holds 400,000 to 1,000,000 units, gas 1,000,000 to
2,500,000, with the same share of oil and gas. Where a shallow and a deep field overlap, a hole strikes the shallow one first.
The small rig stops 110 m below its main cell (TOO DEEP): every shallow field is in reach from near sea level (y 63 to -45 is
108 m), no deep one is. The seismograph hears deep fields as DEEP ECHO.

## Moving parts
The top drive's quill and the stand below it turn at 120 rpm (real speed); the top drive and traveling block ride down the mast
through each stand and back up in a connection. The drawworks drum turns in a connection. Each mud pump's motor sheave turns at
480 rpm while it pumps (shown at rpm / 20).

Drawn at the TDS-10SH's size (docs/top-drive-plan.md, approved 2026-12-15):
- **Turning at the rig's rpm:** the main shaft (quill), the upper and lower IBOPs (203 mm), the saver sub (168 mm) and the stand:
  5 in (127 mm) drill pipe with 6⅝ in (168 mm) tool joints every 9 m, each with a mark.
- **Riding, not turning:** the PH-55 pipe handler (link adapter, link tilt, back-up clamp), the gearbox (1.34 m across), the
  400 hp AC motor with its blower, the swivel and gooseneck, the 72 in bail, the dolly frame on the guide beam, the hook and the
  traveling block (its top 8.48 m over the stand's top), and the drill line from the crown down to the block.
- **Height:** the stand's top is 28.5 m over the floor at the start of a stand and 1.5 m over it at the end. While drilling the
  head moves down continuously at the drilling rate (the server sends the rate; each metre drilled re-anchors it); in a
  connection it goes back to the top.
- **Links:** the 120 in links and the elevator hang straight until the elevator is 0.3 m over the floor; then the link tilt
  swings them toward the V-door just enough to keep it there (the bottom of each stand). Straight again in a connection.

## Game test
`landRig`: a deep oil field under the hole; the substructure on a raised pad, each part clicked on and snapping in, the readout
naming what is missing until it forms; the top drive clicked in; a pump filling the mud tanks; a 500 kW genset through a unit
substation run backward to 4.16 kV. The rig power-limits (the frequency stays up), drills, makes a connection, strikes and
leaves an oil wellhead under the floor. Removing a mud pump stops it; with no water it says NO MUD. In `wells`, a small rig
stops TOO DEEP.

`rig_own_set` (NeoForge): the rig alone on its own 500 kW set drills through two connections and on into the third stand. The set
stays on line, and the frequency stays over the generators' low limit (57 Hz, IEC 47.5 Hz) at the start and after each connection.

`bfs06_plant_rig` (NeoForge, long): the rig on a steam plant that gives 750 kW uncooled. On the plant alone it drills slower, through
two connections and on into the third stand, and takes nothing off line. With a 1 MW gas set beside the plant it draws more than the
plant could give, drills to its casing point and runs casing.
