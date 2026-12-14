# Phase 24a build plan: real ports on the remaining machines

**Approved (Tim, 2026-12-13)** (spec: phase24-ports-terminations-substations.md). No new multiblock grids.

Decided: the burner, condenser and mud tanks follow their models. The genset and decant tower get real ports too: their
nozzles are proposed and approved before they are built.

## The four open nozzles: DECIDED (Tim, 2026-12-13)
1. **Genset gas engine:** gas joins only on the north face of the engine's front-west cell, where the drawn gas train starts.
2. **Genset diesel fuel tank:** diesel joins only on the north (front) face of the cell under the fill cap (x4).
3. **Decant tower:** a new model with a facing. The slurry spigot on its front; the decant water out of its bottom, toward the
   pump; it joins nothing else. Existing worlds' towers face north.
4. **Mud tanks:** a diesel fill nozzle modelled on the same side as the water suction, one cell over (z10, west); oil-mud diesel
   joins only there.

## Where the spec and the code disagree
| Item | Spec | Found | Proposed |
|---|---|---|---|
| Steam plant burner gas | back face | the model's gas train enters the front, near the west end | follow the model |
| Condenser water | underside and one side | the model has water boxes at both ends; an underside pipe would be buried | both end faces |
| Rig mud tanks | end faces | the model draws the pump suction on a side near one end; no doc gives faces | follow the model |
| Oil wellhead wing | face toward the player (decided) | the model draws the flowline east | rotate the model, as decided |
| "Already on face lists": genset, decant tower | arms only | they take pipe on every face | leave for a later phase (ROADMAP Ideas) |
| "Already on face lists": sales-gas skid | arms follow the list | it draws no arm at all | draw its arm |
| LPG bullet | (docs/ports.md: bottom-ring sides only) | takes every face | fix to match ports.md |
| Instrument air tubing | (not mentioned) | appears to draw no arm to a valve | check in game, fix if so |

## Changes
- **Pipes** (`PipeBlock.Nozzles`): firebox, day tank, tower basin, the three wellheads, mud tanks, condenser, burner.
  The day tank's outflow and the Frasch wellhead read their neighbours directly and need the same check.
- **Face-list machines:** gas plant, refinery, petrochemical and turbine parts implement `Nozzles` from the lists they already have.
- **Cables:** facings for the air compressor and 24 V supply; a side actuator face for the motor-operated valve (model,
  `client/ValveRenderer`). Blockstates through `tools/make_assets.py`.
- **Cap and unplug:** `PipeBlock.toggleBlind` allows air tubing; the screwdriver unplugs a network side.
- **Docs:** ports.md, wrench.md, the Field Manual's PORTS page, CHANGELOG (existing worlds: runs on old faces stop connecting),
  PROGRESS.md, ROADMAP (Phase 24 marked CURRENT).

## Tests
- `PortScenes.machine_ports` gains every machine above; a new scene for the capped tube and the unplugged port.
- About 25 existing scene placements pipe or wire a face that stops being a port (NeoForge: Wrench, GasPower, Bfs03-06,
  OilfieldFollowOn, Plc scenes and `PlcKit`; Fabric: the main, Trailer, PlcTrailer, PlcShorts and Films010 client tests).
  Each moves to the real port. The blueprints for the lease and steam plant are re-exported from them.
- Done when the build and both full suites pass.
