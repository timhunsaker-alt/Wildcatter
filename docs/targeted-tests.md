# Targeted test runs

The full suites take 1–3 hours on the shared Mac, waits for the lock included. The Fabric client test alone takes about an hour. While working on a fix, don't run them on every iteration. Run the common unit tests, plus only the game test scenes for the systems the change touches.

**Before a merge to master, the full NeoForge and Fabric suites still run**, once each, on the branch as it will merge. A nightly run may stand in when nothing has changed since it.

## On each iteration

1. `./gradlew :common:test`: the solver, protection and other unit tests. These take minutes and need no client.
2. The change's own new scenes, plus the scenes of every system it touches, through `WILDCATTER_ONLY`:

```
python3 tools/scenes.py rectifier chlor-alkali     # prints NEOFORGE_ONLY=... and FABRIC_ONLY=...
WILDCATTER_ONLY=<NEOFORGE_ONLY list>,<the new scenes> ./gradlew :neoforge:runGameTestServer
WILDCATTER_ONLY=<FABRIC_ONLY list> ./gradlew :fabric:runClientGameTest
```

**What `WILDCATTER_ONLY` does**
- On NeoForge (`WildcatterNeoForgeGameTests.only`), it registers just the named scenes, each in its usual batch and environment.
- On Fabric (`WildcatterClientGameTest.only`), it runs just the named client scenes, in the usual order, in one test world.
- A name that one loader doesn't know is ignored by it.
- On Fabric, put `lowVoltageLoop` in a list that has any of the scenes after it. It leaves the test player in creative mode; without it the
  player stays in survival, its falls from the camera spots add up, and once it is dead `gensetParts` or `substationParts`
  fails on something unrelated ("That position is not loaded", a missing part). "Player0 fell from a high place" in the log is the sign.

On the Mac, run Gradle through `/Volumes/KINGSTON/home/minecraft-mods/tools/maclock.sh`. It queues for the shared test lock first come, first served, and sets JDK 25, the client heap and caffeinate (see the README next to it):

```
maclock.sh "<agent>: <what>" <log> WILDCATTER_ONLY=<list> -- <worktree> :neoforge:runGameTestServer
```

**Choosing systems.** Pick every system whose machines, parts or code the change touches, and add a system on each side of an interface the change crosses. For example, a rectifier fix on a chlor-alkali cell room runs `rectifier chlor-alkali protection`.

## Systems

`tools/scenes.py` holds the map. It reads the scene names from the sources: the names each `neoforge/.../gametest/*Scenes.java` class puts in its scene map, and the `only("...")` names in `WildcatterClientGameTest.runTest`. A system that names a NeoForge class takes every scene in it, so new scenes in that class join the system without an edit.

- `python3 tools/scenes.py --list` prints every system's full lists, and warns about any name that is no longer in the sources.
- `python3 tools/scenes.py --unmapped` prints the scenes that no system names yet. Keep it empty: when you add a scene in a new class, or a new Fabric client scene, add it to a system.

| System | NeoForge (classes and scenes) | Fabric client scenes |
|---|---|---|
| `core` | registers, lamp, plug, ores, recipes_unique | lowVoltageLoop, plugs, ores, readout |
| `power` | GasPowerScenes, MiscGapScenes, PlantGapScenes, overfrequency_ride_through, sales_gas_surplus, firebox_heat_rate, rig_own_set (a rig on its own set) | transformerChain, steamLoop, frequency, threePhase, industrial, gensets, synchronizing, steamPlant, gensetParts, gensetFrameRate, statorLimit, gasTurbine, peaker, salesGas, acidSteam, biogas, teamRebornEnergy, solverBudget |
| `motors` | plc_motor_faults | motors, motorControlCenter, motorStarter, drives |
| `distribution` | DistributionScenes, CrossarmScenes, DryTypeScenes, ReadoutScenes, guy_wire, pole_unit_facing | distribution, spans, poleTransformer, serviceDrop, overheadThreePhase, lineParts, towerParts, substationParts, guyWire, dryType, transformerChain |
| `cables` | WireLookScenes, CrossarmScenes, ThinWireScenes, TerminationScenes, span_burns, mv_span_flashover, big_radial_grid_solves, drawn_runs, clamp_burn | wireLook, thinWires, conductorSizes, spans, serviceDrop, distribution, terminations |
| `protection` | RelayScenes, DifferentialScenes, ArcShockScenes, PanelScenes, FeederRelayScenes, FloatingReferenceScenes, UngroundedScenes, plc_switchgear, plc_ats | feederRelay, busProtection, switchgear, panels, ats, ungrounded |
| `rectifier` | ConversionLargeScenes, plc_rectifier, chlor_alkali, lithium, nickel_refinery, dc_ground_detector | dcTier, conversion, potline, bayer, nickelSmelter, chlorAlkali, lithium, zirconium, plcPower, substationParts, drives |
| `chlor-alkali` | ChemicalScenes, cell_plant | chlorAlkali, cellPlant, tiPigment, lithium |
| `bess` | BessScenes | bessParts |
| `drilling` | OilfieldScenes, OilfieldFollowOnScenes (with rig_own_set), bfs03_pumpjack_on_wellhead, bfs03_lease, bfs04_rig_start, plc_rig, dry_type_runs_rig | wells, landRig, lease, chokePanel, keys |
| `drilling-long` | bfs06_land_rig, bfs06_plant_rig (episode 6's rigs, 64,000–164,000 ticks: only when the rig changes) | - |
| `refining` | bfs06_plastic, bfs06_crude_unit, bfs06_kiln, stabilizer_fuel, cracker_pump | refining, gasPlant, toppingUnit, crudeUnit, cracker |
| `quests` | QuestScenes, Bfs01Scenes to Bfs05Scenes, RecipeScenes | questBook, dryType, keys |
| `plc` | PlcLimitScenes, PlcPlantScenes, PlcPowerScenes, WaveAScenes | plc, plcSfc, hoaOverlay, plcAnalog, plcPower, plcNetwork, keys |
| `nuclear` | ReactorExtensionScenes, FuelExtensionScenes, RodScenes, UraniumScenes, ZirconiumScenes | boron, reactor, turbineIsland, coolingTower, reactorSafety, fuelHandling, reactorContainment, uraniumMill, isrWellfield, conversion, aduYellowcake, cascade, cascadeCrash, pidgeon, zirconium, fuel, fuelInspection, tailingsCell |
| `plants` | AmmoniaPlantScenes, PhosphateScenes, FerroalloyScenes, NickelScenes, CraneScenes, decant_rate, slurry_pipe, thick_tails_cell, air_header, zircon_feed, cog_derate, aero_lean_gas | ammoniaPlant, phosphatePlant, acidPlant, ferroalloys, nickelSmelter, coker, cokeOvens, anodes, alf3Lime, bayer, potline, cranes, heavyLift, ringTravel |
| `multiblocks` | bfs03_big_part_grounded, bfs03_meter_on_terminal_box | bigParts, buildingGear, blueprints |
| `ports` | PortScenes, WrenchScenes, PipeShapeScenes, power_meter_sneak_pickup | toolIcons |
| `rules` | RuleScenes, ResidenceScenes | - |

The film scenes (bfs01 and later, trailer, shorts, film60) aren't part of the suites, and they aren't listed here.

## Writing scenes that run side by side

The NeoForge scenes of a batch run at the same time in one world, and the Fabric scenes run one after another in one world. A test hook held in a static field reaches every scene running then, not just the scene that set it. Examples are `InsulatorBlockEntity.testAmpacity`, `ClampHeating.testLimit`, `ReservoirData.testDomeBiome` and `CircuitManager.watchPos`.

So:
- Keep a hook to the scene's own area. `InsulatorBlockEntity.TestAmpacity` takes a bounding box: span_burns once shrank every span in the world, and burnt down mv_span_flashover's fault span next to it.
- Alternatively, run the scene in a batch of its own.
- Don't let a scene read the world's own seed. Every run puts the tests at a new random place in a desert flat world, so anything the scene takes from the world's seed changes from run to run. A `ReservoirData.TestRegion` forces the fields under a scene and has no roll-fronts. well_control's rig used to meet the world's own roll-front now and then, and it completed an ISR well short of its field.

Timing checks read a median of several samples, never a single one, because the Mac is shared and loaded. Examples are big_radial_grid_solves and solverBudget.
