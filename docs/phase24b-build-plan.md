# Phase 24b build plan: cable terminations and the riser guard

**Approved (Tim, 2026-12-14).** Spec: phase24-ports-terminations-substations.md, "24b". DECIDED 4 (a) and 5 (a) stand.
**DECIDED 6 is changed to (b)** (Tim, 2026-12-14): the riser guard is appearance only. Insulated cable never shocks in
Wildcatter, even at its end (`MultiCableBlockEntity` has no shock), so a guard over a cable riser would stop nothing; a real U-guard
protects the cable from mechanical damage. **DECIDED 13 (a)** (Tim, 2026-12-14): the bare line reaches a termination's top by a
lead from a spool, as a real jumper does.

A figure marked *(proposed)* is a setting or an estimate, not a published rating.

## Parts
| Part (id) | Real counterpart | Values |
|---|---|---|
| `termination_hv` | Composite-insulator outdoor cable termination, 123-145 kV class (IEC 60840), one per phase | About 1.955 m tall (NKT TD 123-145): a 1 × 2 × 1 column. 138 kV (132 kV IEC) |
| `termination_dist` | Cold-shrink outdoor termination, IEEE 48 Class 1, 15 kV, four skirts (3M QT-II), one per phase | About 0.25 m: drawn within one block, hung on a pole. 12.47 kV (11 kV IEC) |
| `riser_guard` | U-guard over a cable riser at a pole's foot (NESC Rule 239D: vertical cables within 8 ft of the ground are covered) | 8 ft (2.44 m): 3 blocks. Appearance only (DECIDED 6 (b)) |

- A termination is a connection point and a look: it adds no impedance worth solving (spec). Each carries one phase, chosen as
  the bare wires choose theirs (`conductor=a|b|c`, set by the wrench as today).
- Voltage comes from the world's standard tier (`Voltage.HIGH`, `Voltage.DISTRIBUTION`), never hardcoded.

## How each part joins
- **Cable in at the base:** the bottom face of the termination's lowest cell takes its one phase from a `cable_hv` / `cable_dist`
  below it (the cable's port for that conductor). No other face takes cable.
- **Line off the top:**
  - The termination is a `LeadEnd` (as the fused cutout): a lead from a line insulator, strung with the spool, lands on its top
    terminal (DECIDED 13 (a)); at most `LEAD_MAX_BLOCKS` (6), as every lead.
  - A bare wire of the same phase touching its top face also joins.
- **Existing worlds (DECIDED 5 (a)):** a cable end touching bare jumpers or insulator pins keeps joining as today. Nothing changes
  in `Network`'s face joins; the termination is an added path, not a forced one.
- **Mounting:**
  - `termination_hv` stands on what is below it (the cable, or any solid block); placed upright, all four facings.
  - `termination_dist` hangs on the side of a wood pole, as the fused cutout does (`WoodPoleBlock.poleBeside`), and drops when its
    pole goes; its cable comes up beneath it.
- **Shock:** the termination's top terminal is a bare connection like an insulator's cap: it is not shock-checked, as insulator cells
  and leads are not today (unchanged rule). Its body is insulated.

## The riser guard
- Used as an item on a vertical `cable_dist`, `cable_mv` or `cable_hv` run beside a pole, at its foot: it fits over the bottom three
  cable cells above the ground (a `guarded` blockstate on each, drawn as the U-guard on the pole side), as the grounding clamp is
  applied to a cable today.
- Needs three cable cells in a vertical run; otherwise it says why. Breaking any guarded cell, or using the wrench on it, returns the
  guard. No electrical or shock change.

## Multiblocks
- docs/multiblocks/terminations.md: `termination_hv` (1 × 2 × 1), `termination_dist` (one block), `riser_guard` (a state on cable).

## Readouts
- "Cable termination 138 kV, phase A: 79.6 kV to earth, 120 A; lead to the string above".
- "Cable termination 12.47 kV, phase B: 7.2 kV to earth, 18 A".
- Guarded cable adds "riser guard fitted".

## Tests
NeoForge, new `TerminationScenes` (`WILDCATTER_ONLY=termination_*`):
1. `termination_hv_line`: the 138 kV yard source (ArcShockScenes `highWire` chain), a `cable_hv` riser to three `termination_hv`,
   leads to the H-frame strings, a span, and back down the same way to a load: the load runs at its rating, each termination reads
   its phase.
2. `termination_dist_line`: a 12.47 kV riser (CrossarmScenes `line`) with three `termination_dist` on the pole and leads to the pins:
   the load runs.
3. `termination_legacy_joins`: the old way (cable end against bare jumpers, and against pins) still carries the load (5 (a)).
4. `termination_wrong_face`: cable touching a termination's side or top does not join.
5. `riser_guard_fits`: the guard fits three cells, the load is unchanged, breaking a guarded cell returns the guard; on a run of two
   cells it refuses.

Fabric client, new `terminations` scene: an H-frame riser as the episode 7 film built it, but with terminations and leads, and a
12.47 kV pole riser with cold-shrink terminations and a riser guard at its foot; checks each forms, breaking the 138 kV column takes
both cells, and screenshots both.

## Docs
Field Manual: a CABLE TERMINATIONS page (both, the lead, the riser guard and NESC 239D). PROGRESS.md, CHANGELOG, ROADMAP (24b CURRENT;
spec's DECIDED 6 reads (b)). Quest: the distribution chapter gains the 12.47 kV termination, the high-voltage chapter the 138 kV one.
Art: textures `*_placeholder` until Ludo art is processed.

## Sources
- 138 kV termination: https://nkt.com/products-solutions/cable-accessories/high-voltage/outdoor-terminations/td-123-145-kv
- 15 kV termination: https://3m.com/3M/en_US/p/dc/v000098698
- NESC 239D wording (1993 edition, quoted by IAEI): https://iaeimagazine.org/standards/who-really-knows-what-it-means/
- Riser guard practice (OJUA best practices guide): https://www.ojua.org/wp-content/uploads/2024/04/FINAL-OJUA-Best-Practices-Guide_Updated-031824.pdf
- Riser cover height (CPUC GO 95): https://ia.cpuc.ca.gov/gos/resmajor/SU40/GO95/su40-go_95_rule_87_7D.html

## Values the build needed (2026-12-14) *(proposed)*
Picked from the nearest precedent in the code; nothing here changes a decided rule.
- **Termination resistance**: one terminal contact, `Tuning.CONTACT_OHMS` (0.002 Ω), between the cable end and the lug, so its
  current can be read; a terminal's half-contact on each face, as every part's *(proposed; "no impedance worth solving")*.
- **Lead heights**: the 138 kV lug at 0.95 of the upper cell (1.95 above the base, the multiblock spec); the cold-shrink lug at 0.85
  of its block, the fused cutout's top contact *(proposed)*. A lead's length is measured to the lug's cell.
- **One lead per termination**, as a cutout takes one *(precedent)*. A lead is refused when the insulator's conductor is not the
  termination's phase ("Set both the same first"), the span rule's precedent *(proposed)*. The phase cannot be stepped while a lead is
  on (the insulator's "take its spans down first") *(precedent)*.
- **Insulated cable against a termination's top** does not join (plan test 4): only a bare wire of its phase does there *(as planned)*.
- **The 138 kV column's facing**: the player's, as other big parts; the lug faces the front. The cold-shrink termination faces away
  from the pole beside it when placed (its bracket on the pole), else the player's facing *(proposed)*.
- **Riser guard fitting**: the clicked cell must be the riser's foot (the cell below is not the same cable) and must have a pole on a
  side; the guard is drawn on the side away from that pole. Blockstate `guarded` = `none`, `north`, `east`, `south` or `west` (the side
  its pole is on) on `cable_mv`, `cable_dist` and `cable_hv` *(proposed)*.
- **"The wrench"** that takes the guard off is the pipe wrench (its straps are bolted, as a blind flange is) *(proposed)*.
- **Drawn sizes**: the 138 kV sheds 0.40 m and 0.31 m across alternating every 65 mm on a 0.13 m core, the stress-cone housing 0.22 m
  across, a 0.5 m mounting plate; the cold-shrink skirts 0.20 m across over 0.26 m; the guard a 0.56 m wide channel, one strap a cell
  *(proposed, from the cited product drawings' proportions)*.
- **Readout amps**: two decimals under 10 A (a 15 kW load on a 138 kV line is 0.06 A) *(proposed)*.
- **Mass** (crane): the column takes the default 0.15 t/m³ of its 1 × 2 × 1 box, 0.3 t (a real 145 kV composite termination is about
  0.2-0.3 t); `Masses` is unchanged *(proposed)*.
- **Recipes**: `termination_hv` shapeless from a 138 kV cable, two HV insulators, a copper ingot and a steel ingot;
  `termination_dist` shapeless from a 12.47 kV cable, a DIST insulator and a copper ingot; `riser_guard` shaped from six steel ingots
  and an iron nugget (the channel and its straps) *(proposed)*.
- **Quests**: "Cable up the pole" (distribution chapter, after "A pole transformer", requires "Poles and lines": three cold-shrink
  terminations and a riser guard); "HV cable terminations" (the high-voltage quest "DIST and HV" in the refining chapter, after it:
  three 138 kV terminations) *(proposed)*.
