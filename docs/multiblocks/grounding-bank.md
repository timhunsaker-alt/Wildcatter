# Grounding bank, HRG cabinet and ground detector (Phase 24c, approved 2026-12-14)

**Approved (Tim, 2026-12-14).** Values and decisions: docs/phase24c-build-plan.md. Sizes marked *(proposed)* are estimates.

## `grounding_bank_mv`: zig-zag transformer and neutral resistor, 4.16 kV (3.3 kV IEC)
Two distinct real parts side by side, the zig-zag's neutral bushing cabled to the resistor's top.
- **Zig-zag tank** (west, 1 × 2 × 1): an oil-filled tank about 1.0 W × 1.8 H × 1.0 D m *(proposed)*, three phase bushings on top,
  one neutral bushing on its east side, cooling fins on the back.
- **Neutral grounding resistor** (east, 1 × 2 × 1): a vented steel enclosure about 0.9 W × 1.6 H × 0.8 D m *(proposed)* with a
  sloped roof, its stainless grid elements seen through the louvres, a ground pad at its foot.

Layers, bottom to top, facing north (front row is z = 0):
```
y=0   Z R        Z = zig-zag tank, lower   (wildcatter:grounding_bank_mv, part zigzag_lower)  main cell
y=1   z r        z = zig-zag tank, upper   (part zigzag_upper: the phase bushings)
                 R = resistor, lower       (part ngr_lower: the ground pad)
                 r = resistor, upper       (part ngr_upper)
```
- **Controller / main cell:** Z, the bottom west cell.
- **Rotations:** all four; the front (nameplate, doors) faces the player when placed.
- **Terminals:** the 4.16 kV phases (A, B, C; G) come in on the top face of z, or the back face of Z (cable from below the pad).
  There is no N terminal: the neutral is inside the bank.
- **Forming:** one item that fills its 2 × 2 × 1 cells, placed with a ghost outline, as the pad-mounts; it needs its whole size clear.
- **Removing a part:** breaking any cell drops the one item and removes all four cells; the bus loses its ground reference at once.

## `hrg_480`: high-resistance grounding unit, 480 V (400 V IEC)
One free-standing cabinet, 1 × 2 × 1, about 0.6 W × 2.0 H × 0.6 D m *(proposed)*: the zig-zag and resistor inside, a door with a
green "NORMAL" and a red "GROUND FAULT" light and a neutral ammeter.
```
y=0   H     H = lower cabinet (part lower)   main cell: the cable enters its underside or back face (A, B, C, G)
y=1   h     h = upper cabinet (part upper): the lights and meter
```
- **Rotations:** all four. **Forming** and **removing** as the bank.
- **PLC:** points `GROUND FAULT` (input) and `NEUTRAL A` (MA, 0-10 A).

## `ground_detector_480`: ground detector lamps
One wall-mounted block (1 × 1 × 1): a small enclosure with three lamps in a row, labelled A, B, C, and a push-to-test button.
- **Rotations:** all four wall facings. Its back face takes the 480 V cable (A, B, C, G).
- **PLC:** point `GROUND FAULT` (input): any lamp below 50 % of the others' mean volts *(proposed)*.
- Not a multiblock; listed here because it is drawn and tested with the other two.

## Game test
The Fabric client scene places each part, checks that the bank and the HRG cabinet fill their cells and that breaking one cell
removes the whole unit, then screenshots the lamps healthy and with phase A grounded.
