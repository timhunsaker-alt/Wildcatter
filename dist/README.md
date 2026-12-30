# Wildcatter test build

The latest build for testers, updated with each commit that changes the game. Tagged builds are also on the GitHub Releases page.
There is one jar for each mod loader; use the one your instance runs, not both.

## Installing
**Fabric:** put `wildcatter-fabric-<version>.jar` in your instance's `mods` folder next to:
- Minecraft 26.3 (the jar ending in `+26.3`), or 26.4 and 26.4.1 (`+26.4`)
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 25

**NeoForge:** put `wildcatter-neoforge-<version>.jar` in `mods` with NeoForge 26.3.0.101 or newer (26.4.0.34-beta or newer on 26.4) and
Java 25. On NeoForge plugs feed FE
machines (Mekanism and others) at 1 W = 1 FE/t.

Optional on Fabric: **Tech Reborn** 6.2.1 with RebornCore 6.2.0 (Fabric, 26.3). Set a plug adapter against its receptacle and put a Tech
Reborn machine, battery or cable beside the plug: it takes the plug's power at 1 W = 1 E/t. Team Reborn Energy is already inside
the Wildcatter jar.

## What's in it
- Power from a 120 V starter turbine up to a 138 kV substation.
- Gensets, a 1 MW steam plant with its cooling tower, oil wells and a refinery.
- The gensets, the steam plant, the cooling tower, the substation yard, the generator step-up transformer, the overhead line (wood
  poles, crossarms, insulators, H-frames), the pole transformer, the pad-mounts, the unit substation, the motor control center, the
  boiler and starter turbine, the drilling rig, the pumpjack and the wellheads are built at their real size (1 block = 1 m). The
  pumpjack's beam rocks and the rig's drill pipe turns while they work. A late-game 1,000 hp land rig, fed 4.16 kV, is the only
  rig that reaches the new deep fields; well casing can't be broken. Breakers, receptacles, lamps and heaters are drawn at
  their real size and mount on the wall, floor or ceiling you click. Overhead spans are measured at 1 m per block.
- The lease: wells now bring up oil, water and gas together. A separator splits them; oil goes to stock tanks, gas to engines,
  burners and a flare, and produced water to a water tank, an injection pump and a disposal well on a dry hole. Each run of steel
  pipe carries one product; the Power Meter on a pipe says what, or BLOCKED where two meet.
- The gas plant: a 4.16 kV gas compressor, a glycol dehydrator, an NGL chiller with its refrigeration compressor and a
  stabilizer turn separator gas into pipeline gas, LPG (in an LPG bullet) and natural gasoline. The steam plant burner now
  needs pipeline gas.
- Refining: a 1,000 bbl/day topping unit (early) and a 20,000 bbl/day crude unit (late) split crude into LPG, gasoline,
  kerosene, diesel and residue. A steam cracker and a polyethylene reactor make plastic sheets from LPG or gasoline. The old
  one-block refinery is gone: in an older world it disappears.
- A 16.5 MW gas turbine at 13.8 kV, with a heat recovery steam generator and a 5 MW steam turbine for combined cycle, a 25 MVA
  step-up to 138 kV, generator bus duct and breakers, and a load bank for commissioning.
- A 45 MW aeroderivative peaker that is at full load about five minutes after you start it, with a 3,000 A breaker and bus duct,
  a 60 MVA step-up, and a 60 MVA substation transformer from 138 kV down to 12.47 kV. Both gas turbines now take load at a
  limited rate after they close their breaker.
- New art on the oil, gas, refinery and turbine parts: louvred enclosures, filter houses, radiator fins, grating,
  finned coolers, silver stacks and heaters, hazard signs, rating plates and pipe markers.
- Real ores: uranium (and rich pitchblende deep down), salt domes with sulfur caps, fluorspar, zircon sands, bauxite, lead,
  zinc, tin, nickel, chromium, platinum, molybdenum, lithium, boron, silver, tungsten, cobalt, manganese, phosphate and more,
  each where the real ore is found, richer than real. A furnace makes lead, tin, zinc and silver ingots. A scintillometer finds
  uranium. Only newly explored chunks have the ores.
- A sulfuric acid plant (150 t a day from sulfur) and a uranium mill: crush, grind, leach, wash, solvent extraction and
  precipitation with magnesia, into 400 kg drums of yellowcake. Hoppers feed the ore and reagents.
- In-situ recovery: roll-front uranium under deserts, found by the gamma log of a drilled hole, won by 5-spot well patterns,
  a header house with an oxygen generator, and ion-exchange columns whose eluate feeds the mill's precipitation tank.
- Conversion to UF6: reduction, hydrofluorination and fluorination in fluid beds, cold traps and distillation, into 48Y
  cylinders; hydrogen from a steam reformer, HF from fluorspar, fluorine from 12 cells on a 4.16 kV rectifier.
- A centrifuge cascade: true-size gas centrifuges on one header pipe with a feed station, product and tails take-offs and a
  12.47 kV frequency converter, enriching natural UF6 to 4.95 % in 30B cylinders. It needs at least 11 machines, each 571 kW:
  power it from the aeroderivative.
- A zirconium plant: zircon from beach sand, chlorinated, freed of hafnium, reduced with magnesium by the Kroll process, melted
  into Zircaloy-4, extruded and pilgered into fuel cladding and guide thimbles; a magnesium cell and a chlor-alkali cell on
  rectifiers keep it in chlorine and magnesium.
- A fuel plant: the 30B's UF6 turned to UO2 by the dry route, pressed and sintered into pellets, loaded into Zircaloy rods filled
  with helium from a recovery unit at the gas plant, and built into true-size 17x17 assemblies that stand 4 m tall.
- A boron plant: borax and sulfuric acid into boric acid bags, and boron carbide pellets from an arc furnace built into control
  rod clusters (RCCAs).
- A pressurized water reactor's nuclear island: a vessel of 9 assemblies (155 MW of heat), the CRDM head, two loops of steam
  generator and 4.16 kV coolant pump, the pressurizer, the CVCS that sets the boron, the console and an aux feed pump. It goes
  critical and makes steam.
- The turbine island: HP and LP turbines with a moisture separator reheater, a 60 MVA generator onto 13.8 kV, a condenser
  cooled once-through by circulating water pumps standing in a lake, the condensate and feed trains, and a unit auxiliary
  transformer for the plant's own 4.16 kV. 51 MW at full power.
- An 88 m hyperbolic natural-draft cooling tower that rises lift by lift as you feed it concrete and steel, its basin a real pond
  for the circulating water pumps; it cools the condenser's water toward the biome's wet bulb, with a plume over the top.
- After a trip the core keeps making decay heat and xenon builds. The console's COOLDOWN takes the plant down on the dump valves
  to the RHR and cold shutdown. Lose all cooling and the core is damaged, and its hydrogen can explode round the vessel.
- Refuelling: a refuelling machine runs the outage (REFUEL a third of the core, or DEFUEL it all), sending spent fuel down a
  transfer tube to a 12 m deep spent fuel pool. Radiation is real: carry a dosimeter, and keep the fuel under water.
- The Field Manual item explains how to build each machine.

## Older worlds
A world made with an older build loses some machines' parts when it loads in this one. Their layouts changed when they
went to real size, so their parts drop as items. A chat message says where. Rebuild those machines. Old one-block poles and crossarms keep working with their spans, but new lines use the true-size poles. Old one-block MCC buckets drop as bucket items: click them into a starter section. An old pumpjack becomes an oil wellhead
and drops as an item: click the wellhead with it to set it over the well. Since 5a a pumpjack's stream needs a separator before a
refinery, and gas gensets need separated gas (a gas well's wet gas is refused); fireboxes still burn a well's stream directly.
