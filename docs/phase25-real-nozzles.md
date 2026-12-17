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
