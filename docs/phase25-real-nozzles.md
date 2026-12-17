# Phase 25: real nozzles on the later plants

**Approved (Tim, 2026-12-15):** the split below; 25a is built first. 25b's face table and 25c's nozzles come back for approval.

Phase 24a gave real nozzles to the lease, the steam plant, the gensets and the gas plant, refinery and petrochemical
parts (docs/ports.md). A survey on 2026-12-15 found **148 pipe-using block ids in 30 block classes** that still take a pipe on every
face, because their block does not implement `PipeBlock.Nozzles` (`PipeBlock.port`, PipeBlock.java:66-69). It also found the
problems listed under "What is wrong today". Real-world basis for the rule: process equipment is piped only at the flanged nozzles
on its nozzle schedule (the vessel or skid datasheet); a pipe against a shell wall carries nothing.

## What is wrong today
1. **No arm is drawn** to any of the 148, even at their real inlets (`PipeBlock.joins`, :270-298). The flow already happens, so
   a run looks unconnected while it works.
2. **Steel and slurry flow is mostly face-limited already**, by each entity's `nozzle(...)` and its inlet `faces(...)`, but the block
   does not say so: every face still counts as a port, and the readout cannot name the ports.
3. **Pump water reaches 27 parts on any face of any cell** (and the cracking furnace's dilution water, 28). Several specs say so on
   purpose: acid-plant.md:40-47, acid-plant-steam.md:84-87, uranium-mill.md:79, ports.md:42. cracker.md:29-30 says the
   west face of the furnace's bottom cells, so ports.md and the code disagree with it.
4. **Found by adjacency or on any face:** the ISR, monitor, brine, Frasch and storage wellheads; the enrichment centrifuges and
   take-offs and the cooling skid; the choke manifold; the BOP stack; the sulfur vat (every side of its bottom cells).
5. **Other any-face machines:** crawler and ring crane diesel ("piped to any cell", crawler-crane.md:106, ring-crane.md:106); the
   air dryer (instrument tubing); the BESS container's sprinkler water; the spent fuel pool and the natural-draft tower's
   make-up water.
6. **Bug:** `PlantUnitBlockEntity.pipePort` (:117-119) does not tell a gas (steel) pipe from a slurry pipe, so either joins the
   other's nozzle on the gas plant, refinery, petrochemical and sales-gas parts.

## Proposed split
- **25a: the plants whose faces are already in code** (items 1, 2, 6). Each of the 30 part blocks implements `Nozzles` through
  the existing `PipePorts.at`; inlet faces that entities list outside `pipeInlets()` move into it, so arms are drawn, the readout
  names the ports, and other faces stop being ports. `pipePort` checks the pipe kind against the nozzle's product. No flow changes
  except where a pipe sat on a face that carried nothing anyway.
- **25b: water** (item 3) and the cracking furnace, as DECIDED A (a).
- **25c: the any-face and adjacency machines** (items 4 and 5): nozzles proposed one by one, with their real basis, for approval.

## DECIDED A (a) (Tim, 2026-12-15): pump water on the 28 parts
- **(a)** One water nozzle per part, on its feed side (the face its main inlet enters), bottom cell, with a stub drawn; the
  specs that say "any face" are changed. A table of all 28 faces comes for approval before 25b is built.
- **(b)** Keep water on any face as the specs say; draw an arm wherever a water pipe touches. Breaks the "real ports only" rule.

## DRAFT for approval (2026-12-17): the 28 water faces of 25b
**Not approved yet. Nothing of 25b is built until it is.** DECIDED A (a) gives the rule: one water nozzle per part, on its feed side
(the face its main inlet enters), bottom cell, with a stub drawn. This table applies it to every part, and calls out the parts
where the rule does not settle the face.

**How to read it.** Each part is drawn facing north: x east, z south, its main cell (0, 0, 0) at the north-west bottom corner. "N
(3, 0, 0)" is the north face of the cell x 3, y 0, z 0. The whole cell face takes the pipe, the stub is drawn at its centre, and no
other face of the part takes water.

**Which bottom cell** *(proposed)*. A feed face is often several cells wide and already takes a steel pipe on each of them (DECIDED B
(a)). The water nozzle takes the nearest bottom cell that the drawn feed stub does not touch, on the side away from the motor's box.
So the water run and the feed run stand side by side. That face takes a steel pipe as before, so nothing already piped moves.

### The rule settles these 13
| # | Part (cells) | Main inlet | Water nozzle | Note |
|---|---|---|---|---|
| 1 | `ccd_thickener` (12 x 4 x 12) | slurry, N | **N (7, 0, 0)** | The slurry's stub is between x 5 and x 6. |
| 2 | `steam_reformer` (3 x 8 x 4) | gas, E | **E (2, 0, 3)** | The fuel's stub is between z 1 and z 2. |
| 3 | `fluorine_cell_house` (6 x 4 x 12) | HF, N | **N (4, 0, 0)** | The HF's stub is between x 2 and x 3. |
| 4 | `idr_kiln` (3 x 4 x 10) | hydrogen, E | **E (2, 0, 2)** | The hydrogen's stub is between z 0 and z 1. The HF condenser stands against the same side, at its back end. |
| 5 | `borax_dissolver` (3 x 4 x 3) | sulfuric acid, E | **E (2, 0, 2)** | The acid's stub is at z 1. |
| 6 | `mud_washer` (10 x 4 x 10) | mud, N | **N (6, 0, 0)** | The model draws a wash header at the top of the far corner (8, 3, 9). It would be joined to the new stub. |
| 7 | `package_boiler` (4 x 5 x 9) | gas, E | **E (3, 0, 3)** | The gas's stub is between z 1 and z 2. |
| 8 | `nitric_acid_unit` (4 x 12 x 4) | ammonia, E | **E (3, 0, 2)** | The ammonia's stub is between z 0 and z 1. The water goes to the absorption tower at the back. |
| 9 | `emulsion_blender` (3 x 3 x 4) | AN solution and diesel, E | **E (2, 0, 2)** | Their stubs are at z 0 and z 1. |
| 10 | `potash_dissolver` (4 x 5 x 4) | steam, S | **S (3, 0, 3)** | Its ore comes by hopper; steam is its only pipe inlet. The steam's stub is between x 1 and x 2. |
| 11 | `brine_saturator` (4 x 5 x 4) | well brine, N | **N (3, 0, 0)** | The brine's stub is between x 1 and x 2. |
| 12 | `frasch_water_heater` (4 x 6 x 8) | gas, E | **E (3, 0, 0)** | Gas stubs at z 2 and z 5. z 0 is beside the softeners, which the water goes through first. |
| 13 | `spent_fuel_pool` (4 x 3 x 4) | circulating water, W | **W (0, 0, 1)** | Make-up water, beside the cleanup skid. The cable's box is on the same face at z 0. |

### Exceptions: no pipe inlet, so no feed side to follow (9)
They are fed by a hopper or by the part touching them. The faces are *(proposed)*.

| # | Part (cells) | How it is fed | Water nozzle *(proposed)* | Why there |
|---|---|---|---|---|
| 14 | `waste_heat_boiler` (3 x 4 x 8) | the sulfur furnace touching its north | **W (0, 0, 2)** | Its model already draws the feedwater stub there. The furnace covers the feed side. |
| 15 | `final_absorber` (3 x 20 x 3) | the converter touching its west | **E (2, 0, 1)** | **The model draws the stub on the west, which the converter covers** when the plant is laid out as its spec shows. The stub moves across to the free side. |
| 16 | `sag_mill` (7 x 7 x 5) | the jaw crusher touching its north | **N (6, 0, 0)** | Still the feed side: the crusher is 3 wide on a 7 wide front, and the motor is drawn at x 4 and x 5. Set hard against the east end, the crusher would cover it. |
| 17 | `cvcs_skid` (3 x 3 x 6) | boric acid by hopper | **W (0, 0, 1)** | Beside the volume control tank. Its east side is against the vessel and a steam generator. |
| 18 | `deaerator` (3 x 5 x 8) | condensate from the pumps touching it | **E (2, 0, 2)** | Under the deaerating head. The condensate pumps are on its north side and the feed pumps on its west. |
| 19 | `chlor_alkali_cell` (3 x 3 x 6) | salt by hopper | **W (0, 0, 0)** | Beside the brine tank. Hydrogen leaves by the north, chlorine by the south, and the DC terminals are on the east. Caustic leaves by the west too, at z 5. |
| 20 | `coke_pit` (6 x 4 x 8) | the drums standing on it | **S (4, 0, 7)** | At the jet pump house. The heater stands against its east side. |
| 21 | `coke_quench_tower` (5 x 20 x 5) | the oven battery touching its east | **W (0, 0, 2)** | Opposite the battery. The quench car's track runs out of the north and south. |
| 22 | `phosphate_mill` (3 x 4 x 6) | rock by hopper | **E (2, 0, 2)** | Its model already draws the water stub there. |

### Exceptions: the rule points at a face that does not work, or a spec already says another (6)
| # | Part (cells) | What the rule gives | Water nozzle *(proposed)* | Why |
|---|---|---|---|---|
| 23 | `tilting_pan_filter` (6 x 4 x 10) | its west, where the reactor feeds it | **E (5, 0, 2)** | The reactor covers the west, and the gypsum tails leave there. The box is on the north and the acid leaves by the south. |
| 24 | `aux_feed_pump` (2 x 2 x 4) | water is its main inlet, with no face set | **E (1, 0, 2)** | The suction end of the pump barrel. The box is on the west, the motor fills the north and the discharge is on the south. |
| 25 | `hcl_synthesis_unit` (2 x 8 x 2) | it has two feeds: hydrogen N, chlorine E | **E (1, 0, 0)** | The hydrogen's stub touches both cells of the north face. The chlorine's is at z 1, so z 0 is free. |
| 26 | `cracking_furnace` (4 x 14 x 6) | its north, where the feed enters | **W (0, 0, 2)** | Its approved spec (cracker.md) puts the water on the west face of its bottom cells, and the stub is drawn there. Today the code takes it on any face. |
| 27 | `bess_container` (3 x 3 x 6) | no feed at all: it is fire water | **N (2, 0, 0)** | Its spec (grid-batteries.md) puts the connection on its **end**; **the model draws it on the long east side**, which the next container covers when two stand side by side. The south end has the chiller and touches the PCS. The north end also has the doors, so it goes at their side. |
| 28 | `natural_draft_tower` (4 x 3 x 4) | its top, where the hot water enters the riser | **S (1, 0, 3)** | The rule asks for a bottom cell, and the inlet is on the top at y 2. The north is the sluice gate to the basin, so the make-up comes in at the back. |

### What building it would change
- **Models:** 23 parts gain a stub. Two stubs are recentred on their cell (`waste_heat_boiler`, `phosphate_mill`), one moves
  (`final_absorber`) and the BESS connection moves to the end. The cracking furnace's stub is recentred too.
- **Specs that say any face, or none:** acid-plant.md (boiler, absorber), acid-plant-steam.md (the boiler's feedwater nozzle is this
  same one), uranium-mill.md, ports.md, and each part's own nozzle list.
- **Existing worlds:** a water pipe on any other face of these parts stops filling them and has to be moved. The changelog must say so.
- **Not in the 28:** the injection pump and the day tank use pump water too, but got real nozzles in Phase 24a.

### To settle with the table
1. **The BESS container, the spent fuel pool and the natural-draft tower** are counted in the 28, and the list of 25c machines (item 5
   above) names them as well. Recommended: do them here, and take them off 25c.
2. **The cell rule** (nearest bottom cell clear of the feed stub, away from the box) is a proposal, as is every face in the two exception
   tables.

## DECIDED B (a) (Tim, 2026-12-15): where the code's faces are wider than the drawn stub
The code often takes an inlet on a whole face of cells (for example "the east face of every bottom cell") while the model draws one
stub on one cell.
- **(a)** Keep the code's faces and draw an arm on any of them (no existing world or scene breaks; the stub is one of several).
- **(b)** Narrow to the drawn stub's cell (what is drawn is what flows; runs on the other cells stop connecting; scenes move).

## DECIDED C (Tim, 2026-12-17): steel pipe on slurry nozzles
**Steel pipe may keep joining slurry nozzles**, as built in 25a and as it did before. The steel pipe carries slurries in the plants
already, and the decant tower's spigot takes either pipe (DECIDED, docs/ports.md), so existing steel runs on those nozzles stay
connected. Only the other way round is refused: the 600 mm slurry pipe carries no gas, so it never joins a gas nozzle or a gas inlet.

## Tests
- `PortScenes.machine_port_faces` gains one part of each of the 30 classes: every face of every cell, so only its nozzles take a pipe.
- A scene for the gas/slurry mix-up: a slurry pipe on a gas nozzle joins nothing.
- 25b and 25c add their own scenes; existing scenes that pipe a face which stops being a port move to the real port (listed in
  PROGRESS).
- Done when the build, the full NeoForge suite and the full Fabric client suite pass, and the Field Manual's PORTS page is updated.
