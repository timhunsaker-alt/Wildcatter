# Phase 24c build plan: ungrounded systems

**Approved (Tim, 2026-12-14)**, with DECISIONs 11 (a) and 12 (a). Spec: phase24-ports-terminations-substations.md, "24c". DECIDED 7 to 10 (Tim, 2026-12-12)
stand. This plan fills in the values the spec left *to confirm*, and decides two more (11, 12) where the spec's test and real
practice part.

A figure marked *(proposed)* is a setting or an estimate, not a published rating.

## Parts
| Part (id) | Real counterpart | Values |
|---|---|---|
| `unit_substation_delta` | 1,000 kVA unit substation, delta 4.16 kV primary, grounded-wye 480Y/277 V secondary | 1,000 kVA, 5.75 %Z, 30 degree shift (the dry-type's model). Footprint, terminals and look as `unit_substation` (padmount.md), with a "Δ-Y" nameplate. DECIDED 7 (a): a new part beside the wye-wye one |
| `grounding_bank_mv` | Zig-zag grounding transformer with a low-resistance neutral grounding resistor (NGR), 4.16 kV (3.3 kV IEC) | Let-through **400 A for 10 s**; NGR = V_LN / 400 A: **6.0 Ω** at 4.16 kV, 4.76 Ω at 3.3 kV. Continuous neutral current **12 A** (3 % of the 10 s rating, IEEE C57.32). Zig-zag zero-sequence impedance **10 %** of its base (V_LN / 400 A): 0.6 Ω a phase *(proposed, within the 8-100 % range Levine gives)* |
| `hrg_480` | High-resistance grounding unit for 480 V (400 V IEC): zig-zag, resistor and alarm relay in one floor cabinet | Let-through **5 A continuous**; resistor V_LN / 5 A: **55.4 Ω** at 480 V, 46.2 Ω at 400 V (Post Glover's table). Alarm at 0.5 A neutral current, 10 % of the let-through *(proposed; relays are set at 5-20 %)* |
| `ground_detector_480` | Ground detector lamps, NEC 250.21(B), on a 480 V (400 V) ungrounded system | Three lamps, each phase to earth, each **480 V, 25 W: 9,216 Ω** *(proposed lamp)*. A PLC point `GROUND FAULT` (DECIDED 10 (a)) |

- Resistor ohms are computed from the world's standard (V_LN / let-through current), never hardcoded.
- The charging-current rule (resistor current at least the system's charging current; rule of thumb 1 A per 1,000 kVA above 600 V,
  0.5 A per 1,000 kVA at 600 V or less, Post Glover) is met by both units at Wildcatter's sizes. It is written in the Field
  Manual, not enforced.
- Where an ungrounded 480 V system exists today: the dry-type fed backwards (`dry_type_step_up_delta`) makes a 480 V delta. The
  backfed delta-wye unit makes an ungrounded 4.16 kV bus.

## DECIDED (Tim, 2026-12-14)
**DECIDED 11 (a):** what a ground fault does at 480 V with the `hrg_480`.
- (a, recommended) It alarms and trips nothing, as real high-resistance grounding does: the fault current is held to 5 A, the
  cabinet's light and its PLC point say GROUND FAULT, and production keeps running until the ground is found. The spec's test
  "with it, the fault is cleared" then applies only at 4.16 kV.
- (b) It trips the 480 V main, as the spec's test reads.

**DECIDED 12 (a):** what clears a 4.16 kV ground fault limited to 400 A. Today nothing would: no relay measures ground current, and
400 A is below the phase overcurrent settings.
- (a, recommended) A residual ground element (51N) in the MV switchgear's feeder relay: it sums the three phase currents and
  trips only the faulted feeder. Pickup **40 A** (10 % of 400 A, within the 5-20 % Post Glover gives), **0.5 s** definite time
  *(proposed; well inside the bank's 10 s)*. Set in the relay screen with the 50/51 settings.
- (b) A 51G on the bank's own neutral: it trips the breaker feeding the bus, so the whole bus goes dark.

## How it works in the solver
- `unit_substation_delta`: `PadmountBlock` gains a factory that passes `deltaHigh = true` to `BigTransformerBlock`'s existing
  9-argument constructor. The solver path is the dry-type's (`TransformerBlockEntity`, delta windings across A-C, B-A, C-B). No
  solver change.
- Zig-zag: three cores, each with two 1:1 coils; each phase's first coil on its own core, its second on the next phase's core,
  reversed. The three second coils meet at the neutral node; the neutral goes to earth through the resistor (`Circuit.earth`).
  Balanced, almost no current flows; a ground on one phase drives zero-sequence current up all three legs to the neutral.
  Built from `Circuit.transformer` and `Circuit.earth`, so the solver package itself does not change. A unit test proves
  3·I0 = V_LN / (R + Z0) and no current balanced.
- Ground detector: three 9,216 Ω branches from the phases to earth. They are also the system's earth reference (they replace the
  floating-island shift on that island, as the bus VTs do). It reads each phase's volts to earth (`circuit.voltage`): lamp
  brightness = (V / 480 V)², so about a third at 277 V, dark at 0, full at 480 V.
- **Over-duty** *(proposed)*: the bank's neutral heats as I²t. At 400 A it reaches its limit in 10 s; at or below 12 A it never
  does. At the limit the resistor opens (the bus floats again), the readout says "OVERHEATED: neutral open", and it closes again
  once cooled (10 minutes). The `hrg_480` is continuous-rated and does not overheat.

## Values the build needed (2026-12-14) *(proposed)*
Picked from the nearest documented precedent; each is in `Tuning`.
- **The fault-current formula**: the plan's "3·I0 = V_LN / (R + Z0)" is the shorthand for a bolted fault with R much larger
  than Z0. The solver and `ZigZagTest` use the textbook form, 3·I0 = 3·V_LN / (3R + Z0 + 3·R_fault) with Z0 the zig-zag's
  zero-sequence impedance a phase (per-phase leakage), which gives the same 400 A at 6.0 Ω to within 1 %. *(correction)*
- **Zig-zag magnetizing impedance**: each core's first coil carries a shunt of 1,000 × its base (V_LN / 400 A), reactive *(proposed;
  a real core's exciting current is a fraction of a percent)*. Ideal cores leave the three cores' common flux undefined, so the
  solver needs one; at 1,000 × base it draws under 0.1 % of rated current.
- **Zig-zag leakage split**: X/R 5, the solver's transformer precedent (`TRANSFORMER_X_OVER_R`) *(proposed)*.
- **HRG zero-sequence impedance**: 10 % of its base, as the bank *(proposed)*.
- **HRG NEUTRAL A loop**: 4-20 mA for 0-10 A, twice the let-through, as the plant meters' 0-200 % scales *(proposed)*.
- **51N steps**: off, 20, 40, 60, 80 A (5-20 % of 400 A by 5 %, Post Glover's range), default 40 A; definite time 0.5 s, not
  stepped *(proposed)*. 51N is on every feeder section, not on the main.
- **Lamp brightness bands**: (V / 480 V)² under 0.1 is dark, under 0.6 dim, otherwise bright (277 V gives 0.33, dim; 480 V gives
  1.0, bright). A phase reads GROUND on the detector when its lamp is under half the others' mean, as grounding-bank.md *(proposed)*.
- **Detector enclosure**: 0.36 × 0.36 m, 0.15 m deep, on the wall, the cable into its back *(proposed; a small three-lamp box)*.
- **Over-duty cooling**: the bank's I²t duty cools linearly over the 10 minutes (600 s) back to 0 % and the resistor recloses at 0 %.
- **Recipes**: the delta-wye unit from the unit substation and a copper ingot; the bank from a pole transformer, a copper block,
  iron bars and an iron block in steel; the HRG from a dry-type, iron bars and redstone in steel; the detector from steel, three
  glass panes, glowstone dust and a copper ingot *(proposed)*.
- **Quest**: "Ungrounded systems" after "MV switchgear" in the distribution chapter: the delta-wye unit and the bank.

## Multiblocks
- docs/multiblocks/grounding-bank.md: `grounding_bank_mv` (2 parts), `hrg_480` (one cabinet), `ground_detector_480` (wall).
- docs/multiblocks/padmount.md: a row for `unit_substation_delta`.

## Readouts
- Bank: "Grounding bank 4.16 kV, 400 A 10 s, 6.0 Ω: neutral 0.3 A; duty 0 %".
- HRG: "High-resistance ground 480 V, 5 A, 55.4 Ω: neutral 4.9 A, GROUND FAULT (alarm)".
- Detector: "Ground detector 480 V: A 0 V dark, B 478 V bright, C 479 V bright: GROUND on A".
- Feeder relay: "51N 40 A 0.5 s: tripped, 398 A residual".

## Tests
NeoForge, new `UngroundedScenes` (`WILDCATTER_ONLY=ungrounded_*`):
1. `ungrounded_delta_wye_backfed`: a genset through `unit_substation_delta` backwards; the 4.16 kV bus reads about 2.4 kV a phase
   to earth from the floating-island shift. With `grounding_bank_mv`: the same, neutral current near 0.
2. `ungrounded_mv_ground_no_bank`: a 4.16 kV phase to G: nothing trips, the other two phases read about 4.16 kV to earth.
3. `ungrounded_mv_ground_bank`: the same with the bank: about 400 A in its neutral, the feeder's 51N trips within 0.5 s, the bus
   stays up (12 (a)).
4. `ungrounded_bank_overduty`: the same with 51N off: the bank opens at 10 s and says why.
5. `ungrounded_detector_lamps`: the backfed dry-type's 480 V delta; three lamps equal near 277 V; a ground on A darkens A and
   brightens B and C; nothing trips; the PLC reads GROUND FAULT.
6. `ungrounded_hrg_480`: the same with `hrg_480`: about 5 A, the alarm, nothing trips (11 (a)).
7. `unit_substation_delta_no_parallel`: tied to a wye-wye unit, current circulates (the dry-type's precedent; nothing blocks it).

Solver: `ZigZagTest` (balanced: no neutral current; one ground: 3·I0 = V_LN / (R + Z0); IEC values).

Fabric client: a scene that builds each part, checks each forms and that breaking a part takes it apart, and screenshots the lamps
healthy and with a ground.

Existing scenes: the 51N default could trip scenes that fault a solidly grounded 4.16 kV bus before the phase relay does. Each is
checked; their expected trip device is updated where 51N now clears first.

## Docs
Field Manual: an UNGROUNDED SYSTEMS page (the delta-wye, the bank, HRG, the lamps, the charging-current rule). PROGRESS.md,
CHANGELOG, ROADMAP (24c CURRENT). Quest: the distribution chapter gains the delta-wye unit. Art: textures for the bank, the HRG
cabinet and the detector are `*_placeholder` until the Ludo art is processed. (As built, 2026-12-17: they are drawn in the mod's
materials; the delta-wye nameplate and the dim lamp lens are Ludo art.)

## Sources
- Post Glover, resistance grounding (IEEE Atlanta, 2018): LRG 2.4-35 kV, 200-400 A, shut down in 10 s; HRG resistor table
  (480 V 5 A 55.4 Ω): https://ewh.ieee.org/r3/atlanta/ias/2017-2018_Presentations/2018-02-20_post_glover_resistance_grounding.pdf
- Post Glover NGR technical information: 10 s rating with a relay clearing within 10 s; relays set at 5-20 % of the resistor's
  current; charging-current rule of thumb: https://www.postglover.com/wp-content/uploads/2021/05/NG112-06_Technical_Information.pdf
- Levine, Grounding Transformers: zig-zag impedance 8-100 %:
  https://assets.website-files.com/5dc3329c429c1a9866f49d34/5f42eeb6a1fdb7989b00c99f_IEEE-Grounding-Transformers.pdf
- Scotech, Guide to Zig-Zag Transformers: continuous rating 3 % of a 10 s rating (IEEE C57.32):
  https://www.scotech.com/info/guide-to-zig-zag-transformers-103509115.html
- NEC 250.21(B) ground detectors: https://www.ecmweb.com/qampa/code-qa-ground-detectors
