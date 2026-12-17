# Real ports only (approved by Tim 2026-12-02, branch `ports-wrench`)

Viewers' feedback: the pump and the small steam turbine, among others, do not look connected to anything, and a pipe or cable laid
past a machine joined it on whatever face it touched. Tim's choice (2026-12-02): **real ports only**, landed now, with the episode
worlds fixed to match.

## The rule
- **Pipes** join a machine only at one of its real nozzles (`PipeBlock.Nozzles#nozzleAt`). The same check decides the drawn arm,
  the flow (`Plumbing.network`, `boilers`, `machines`), the runs a machine is on (`Lines.line`, `Line.touches`) and what a run
  carries, so what is drawn and what flows always agree. A pipe touching any other face draws no arm and carries nothing to or from
  that machine.
- **Cables and wires** land on a machine only at its terminal box face (`CircuitPart#hasPortAt` and the terminals it builds). A
  routed conduit is drawn from the cell face to the box (`TerminalBox`, `client/TerminalRenderer`).
- **Existing worlds:** a pipe or cable on a face that is not a port stops connecting. Most machines' readouts name their ports
  ("discharge: top", "terminal box: east"), so the run can be moved.

Faces below are written for the machine facing north (its front to the north): left is west, right is east. They turn with it.

## Machines given real ports
| Machine | Pipe nozzles | Terminal box | Real-world basis |
|---|---|---|---|
| Water pump (`pump`, 750 W) and process water pump (`process_water_pump`) | **Discharge: the top** (centre of the top face). The suction is the back end, open to the water the pump stands in: it takes no pipe. | **Right side** (the motor's conduit box) | An end-suction centrifugal pump (ISO 2858 / ASME B73.1 end-suction pattern): axial suction at the end of the casing, discharge vertical, top centreline. The motor's conduit box sits on one side of the frame (an F1 or F2 assembly). |
| Steam turbine-generator (`steam_turbine`, 2 kW set) | **Exhaust and drain: the left side.** The steam comes straight from the boiler beside it (as before; it takes no pipe). | **Right side** (the generator's terminal box) | A single-stage steam turbine-generator on one skid: steam in through the governor valve on top, exhaust flange off the side of the casing, the generator's terminal box on the other side of the frame, away from the hot exhaust. |
| Vertical boiler (`boiler`) | **Feedwater: the left side of its bottom cell** (the feed check valve). The steam leaves to the turbine beside it; the blowdown valve is drawn but takes no pipe. | none | A small vertical fire-tube boiler's feed connection, with a check valve and a stop valve on the feed line as ASME Section I requires; one feed nozzle. |
| Separator (`separator`) | Inlet: the north face of either front cell, either layer. Gas: the top of either back cell of layer 1. Oil: the south face of either back cell of layer 1. Water: the south face of either back cell of layer 0. | none | A horizontal three-phase production separator: inlet at the front head, gas off the top, oil over the weir and water off the bottom at the back (docs/multiblocks/lease.md). |
| Stock tank, water tank (`stock_tank`, `water_tank`), LPG bullet | The side faces of the bottom ring. | none | API 12F tank shell nozzles near the bottom. |
| Flare stack (`flare_stack`) | The side faces of the bottom cell (the knockout pot's inlet). | none | The flare header enters the knockout drum at the stack's foot. |
| Injection pump (`injection_pump`) | Suction: the south face of the main column's cell at z5 (also takes a water pump's fresh water there). Discharge: the top of the main column's cell at z3. Both are drawn at that cell's centre (2026-12-02; they were drawn on the seam between the two columns, so a pipe on either cell landed half a block off). | north and west faces of the main cell (unchanged) | A horizontal multistage H-pump: suction at the barrel's end, discharge on top near the thrust chamber. |

The lease parts already pulled and gave only on these faces (docs/multiblocks/lease.md); now their drawn arms agree.

## The remaining machines (Phase 24a, approved by Tim 2026-12-13, branch `phase24a`)
| Machine | Pipe nozzles | Real-world basis |
|---|---|---|
| Firebox | Gas: the back, opposite the fire door. | A gas burner fired through the back wall, the fire door kept clear. |
| Day tank | Water: the four side faces. | Shell nozzles; as the other shop tanks. |
| Cooling tower basin | Water: any side face of the basin. | Suction nozzles through the basin wall. |
| Oil wellhead | The front (the face toward the player who set it). | One wing valve with its flowline and check valve. |
| Gas wellhead | The front of the bottom cell. | The wing valve's flowline, brought down from the choke. |
| Disposal wellhead | The front. | One injection line. |
| Rig mud tanks | Water: the west side of the cell at z11. Diesel (steel, oil-based mud): the west side of the cell at z10, one cell over (**DECIDED, Tim 2026-12-13**). | The suction header to the mud pumps (the model draws it there); a flanged fill nozzle beside it. |
| Genset gas engine | Gas: the north (front) face of its front-west cell, where the drawn gas train starts (**DECIDED, Tim 2026-12-13**). | The engine's gas train inlet flange. |
| Genset sub-base fuel tank | Diesel (steel): the north (front) face of the cell under the fill cap, x4 (**DECIDED, Tim 2026-12-13**). | A sub-base tank's fill connection under its lockable cap. |
| Decant tower (now has a facing; older worlds' towers face north) | Slurry (steel or 600 mm slurry pipe): its front, the spigot. Decant water: its bottom, a water pipe down through the liner to the pump. It joins nothing else (**DECIDED, Tim 2026-12-13**). | A tailings decant riser: tails come in by spigot, the clear water leaves down its outlet pipe under the cell. |
| Steam plant burner | Gas: the north face of the bottom cell at x0. | The gas train at the burner front. |
| Steam plant condenser | Water: both end faces (west of x0, east of x2), all four cells of each. | A shell-and-tube condenser with a water box at each end. |
| Gas plant, refinery, petrochemical, gas turbine and aeroderivative parts; sales gas station | The inlet and outlet faces the part already flowed on; no others. The sales-gas regulator skid's outlet now draws its arm. The cracking furnace also takes its dilution water on any face. | docs/multiblocks/gas-plant.md and the other specs' face lists. |
| LPG bullet | Side faces of the bottom ring (it took every face by mistake). | As the stock tanks. |

| Machine | Terminal box | Real-world basis |
|---|---|---|
| Instrument air compressor (now has a facing) | Right side. | The motor's conduit box. |
| 24 V control power supply (now has a facing) | Back. | Mains terminals behind the front with its lamp. |
| Motor-operated valve | The actuator's face: the top on a level run, else the first side with no pipe (north, east, south, west). | An electric actuator stands at right angles to the pipe; its terminal compartment is on it. |

Instrument air tubing draws its arm to an air-actuated valve again (the arm check had made that case unreachable).

## The later plants (Phase 25a, approved by Tim 2026-12-15, branch `phase25`; spec docs/phase25-real-nozzles.md)
| Machine | Pipe nozzles | Basis |
|---|---|---|
| Every part of the acid, ammonia, alumina, boron, carbon, chemical (chlor-alkali, titanium, lithium, graphite, cell), conversion, enrichment, ferroalloy, fuel, fuel handling, uranium mill, mud, nickel, oilfield, phosphate, potline, reactor, turbine island, wellfield, zirconium, BESS, containment and fuel storage blocks, and the natural-draft tower | Steel and slurry pipe: the part's outlets (`nozzle`) and every inlet face its block entity draws on, now all listed in `pipeInlets()` (DECIDED B (a): the code's faces kept, even where wider than the drawn stub). No other face. | The faces each spec and entity already flowed on; a nozzle schedule pipes a vessel only at its flanges. |
| Turbine valve chest | Main steam (steel): the top of its top cells, where the HP turbine draws it. | The main steam lead to the stop valves. |
| Slurry pipe on any process part (all phases) | Joins an outlet of a liquid or slurry and an inlet that takes one; never a gas outlet or an inlet that takes only gases (`gasInlets()`). Steel pipe joins every nozzle as before, slurry nozzles included (**DECIDED, Tim 2026-12-17**). | The 600 mm slurry pipe carries no gas (docs/questions/answers-grid.md 4). |

- **Pump water, unchanged until 25b:** a part that uses pump water (`WaterUser`: 27 parts, and the BESS container's sprinkler, the
  spent fuel pool and the natural-draft tower's make-up) still takes it on any face of any cell, with no arm drawn
  (`PipeBlock.Nozzles#anyFace`). DECIDED A (a) gives each one water nozzle in 25b, from a face table still to be approved. The
  cracking furnace (Phase 24a) keeps its water on any face with arms, as before.
- **Any face until 25c:** the enrichment centrifuges, the product and tails take-offs, the cascade cooling skid, the choke manifold,
  the BOP stack and the sulfur vat (`PipePorts.AnyFace`): every pipe kind on every face, no arm, as before.
- **Readout:** a part's readout ends "ports: north inlet; south sulfuric acid" (each face with an outlet, named by its product, or an
  inlet), then "pump water: any face" or "pipes: any face" where that still holds (`PipePorts.named`).
- **Existing worlds:** a steel or slurry pipe on a face that is not an outlet or inlet stops connecting; it carried nothing there.

## Not changed yet (still join on every face)
- **Cables:** lamps, heaters, the three-phase heater and receptacles are wall, floor or ceiling gear: the run is carried across their
  cell to their box from any side, as a box with knockouts on every side takes it.

## Look
- `tools/models/starter_plant.py`: the pump's discharge now rises from the volute and ends on the centre of the top face; the
  turbine's exhaust leaves the casing's left side and ends on the centre of the left face, so the flange of a pipe there meets it.
  Only the pump and turbine models are regenerated.
- `TerminalBox` (pump, turbine): the box's centre in the cell. Where a cable or wire lands on that face, `TerminalRenderer` draws a
  galvanized conduit from the cell face to the box, routed along the face then across, ending in a connector at the box; the gland
  or lug sits at the face as before.

## Tests (NeoForge, `PortScenes`)
- `machine_port_faces`: every face of every cell of each machine above, so no face but its ports takes a pipe.
- `machine_ports`: a pipe on the pump's discharge (top) flows to a boiler and one on its side does not; a cable on the turbine's
  terminal face lands and one on another face does not; the readouts name the ports.
- Every existing scene that piped or wired one of these machines on another face is re-routed to the real port (listed in PROGRESS).
- Fabric client (`WireLookClientScenes`): screenshots of a blind tee, and of the pump and turbine with conduit and pipe.
