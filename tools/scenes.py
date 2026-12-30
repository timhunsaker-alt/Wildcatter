#!/usr/bin/env python3
"""Targeted game test runs: which scenes cover a system (docs/targeted-tests.md).

    python3 tools/scenes.py power protection        # the WILDCATTER_ONLY lists for those systems
    python3 tools/scenes.py --list                  # every system and its scenes
    python3 tools/scenes.py --unmapped              # scenes no system names yet

Scene names are read from the sources, so the lists follow the code:
  NeoForge: the names each neoforge/.../gametest/*Scenes.java class puts in its scene maps, and the ones
            WildcatterNeoForgeGameTests registers itself;
  Fabric:   the only("...") names in WildcatterClientGameTest.runTest.
A system lists NeoForge classes (every scene in them), single NeoForge scene names, and Fabric client scene names.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
NEO = ROOT / "neoforge/src/gametest/java/dev/wildcatter/neoforge/gametest"
FABRIC = ROOT / "fabric/src/gametest/java/dev/wildcatter/gametest/WildcatterClientGameTest.java"

# system -> (NeoForge classes, NeoForge scene names, Fabric client scenes)
SYSTEMS = {
    "core": ([], ["registers", "lamp", "plug", "ores", "recipes_unique"],
             ["lowVoltageLoop", "plugs", "ores", "readout"]),
    "power": (["GasPowerScenes", "MiscGapScenes", "PlantGapScenes"], ["overfrequency_ride_through", "sales_gas_surplus", "firebox_heat_rate", "rig_own_set"],
              ["transformerChain", "steamLoop", "frequency", "threePhase", "industrial", "gensets", "synchronizing", "steamPlant",
               "gensetParts", "gensetFrameRate", "statorLimit", "gasTurbine", "peaker", "salesGas", "acidSteam", "biogas",
               "teamRebornEnergy", "solverBudget"]),
    "motors": ([], ["plc_motor_faults"], ["motors", "motorControlCenter", "motorStarter", "drives", "filmClock"]),
    "distribution": (["DistributionScenes", "CrossarmScenes", "DryTypeScenes", "ReadoutScenes", "StreetLightScenes", "BlueprintScenes"], ["guy_wire", "pole_unit_facing"],
                     ["distribution", "spans", "poleTransformer", "serviceDrop", "overheadThreePhase", "lineParts", "towerParts",
                      "substationParts", "guyWire", "dryType", "transformerChain", "streetLights"]),
    "cables": (["WireLookScenes", "CrossarmScenes", "ThinWireScenes", "TerminationScenes"], ["span_burns", "mv_span_flashover", "big_radial_grid_solves", "drawn_runs", "clamp_burn"],
               ["wireLook", "thinWires", "conductorSizes", "spans", "serviceDrop", "distribution", "terminations"]),
    "protection": (["RelayScenes", "DifferentialScenes", "ArcShockScenes", "PanelScenes", "FeederRelayScenes", "FloatingReferenceScenes",
                    "UngroundedScenes"],
                   ["plc_switchgear", "plc_ats"],
                   ["feederRelay", "busProtection", "switchgear", "panels", "ats", "ungrounded"]),
    "rectifier": (["ConversionLargeScenes"], ["plc_rectifier", "chlor_alkali", "lithium", "nickel_refinery", "dc_ground_detector"],
                  ["dcTier", "conversion", "potline", "bayer", "nickelSmelter", "chlorAlkali", "lithium", "zirconium", "plcPower",
                   "substationParts", "drives"]),
    "chlor-alkali": (["ChemicalScenes"], ["cell_plant"], ["chlorAlkali", "cellPlant", "tiPigment", "lithium"]),
    "bess": (["BessScenes"], [], ["bessParts"]),
    "drilling": (["OilfieldScenes", "OilfieldFollowOnScenes"], ["bfs03_pumpjack_on_wellhead", "bfs03_lease", "bfs04_rig_start", "plc_rig", "dry_type_runs_rig"],
                 ["wells", "landRig", "lease", "chokePanel", "keys"]),
    "drilling-long": ([], ["bfs06_land_rig", "bfs06_plant_rig"], []),
    "refining": ([], ["bfs06_plastic", "bfs06_crude_unit", "bfs06_kiln", "stabilizer_fuel", "cracker_pump"],
                 ["refining", "gasPlant", "toppingUnit", "crudeUnit", "cracker"]),
    "quests": (["QuestScenes", "Bfs01Scenes", "Bfs02Scenes", "Bfs03Scenes", "Bfs04Scenes", "Bfs05Scenes", "RecipeScenes"], [],
               ["questBook", "dryType", "keys"]),
    "plc": (["PlcLimitScenes", "PlcPlantScenes", "PlcPowerScenes", "WaveAScenes"], [],
            ["plc", "plcSfc", "hoaOverlay", "plcAnalog", "plcPower", "plcNetwork", "keys"]),
    "nuclear": (["ReactorExtensionScenes", "FuelExtensionScenes", "RodScenes", "UraniumScenes", "ZirconiumScenes"], [],
                ["boron", "reactor", "turbineIsland", "coolingTower", "reactorSafety", "fuelHandling", "reactorContainment", "uraniumMill",
                 "isrWellfield", "conversion", "aduYellowcake", "cascade", "cascadeCrash", "pidgeon", "zirconium", "fuel",
                 "fuelInspection", "tailingsCell"]),
    "plants": (["AmmoniaPlantScenes", "PhosphateScenes", "FerroalloyScenes", "NickelScenes", "CraneScenes"],
               ["decant_rate", "slurry_pipe", "thick_tails_cell", "air_header", "zircon_feed", "cog_derate", "aero_lean_gas"],
               ["ammoniaPlant", "phosphatePlant", "acidPlant", "ferroalloys", "nickelSmelter", "coker", "cokeOvens", "anodes",
                "alf3Lime", "bayer", "potline", "cranes", "heavyLift", "ringTravel"]),
    "multiblocks": ([], ["bfs03_big_part_grounded", "bfs03_meter_on_terminal_box"], ["bigParts", "buildingGear", "blueprints"]),
    "ports": (["PortScenes", "WrenchScenes", "PipeShapeScenes"], ["power_meter_sneak_pickup"], ["toolIcons"]),
    "rules": (["RuleScenes", "ResidenceScenes"], [], []),
}


def neo_scenes():
    """{class name: [scene names]} from the NeoForge scene classes and the registering class."""
    out = {}
    for f in sorted(NEO.glob("*.java")):
        text = f.read_text()
        names = re.findall(r'\.put\("([a-z0-9_]+)"', text)
        if names:
            out[f.stem] = list(dict.fromkeys(names))
    reg = (NEO / "WildcatterNeoForgeGameTests.java").read_text()
    for name, cls in re.findall(r'register\(id\("([a-z0-9_]+)"\), \(Consumer<GameTestHelper>\) ([A-Za-z]+)::', reg):
        out.setdefault(cls, [])
        if name not in out[cls]:
            out[cls].append(name)
    return out


def fabric_scenes():
    text = FABRIC.read_text()
    body = text[text.index("public void runTest("):]
    body = body[:body.index("private static boolean only(")]
    return list(dict.fromkeys(re.findall(r'only\("([A-Za-z0-9]+)"\)', body)))


def resolve(systems, neo, fab):
    all_neo = {s for names in neo.values() for s in names}
    n, f, warn = [], [], []
    for sys_name in systems:
        if sys_name not in SYSTEMS:
            sys.exit(f"unknown system {sys_name!r}; known: {', '.join(SYSTEMS)}")
        classes, singles, client = SYSTEMS[sys_name]
        for c in classes:
            if c not in neo:
                warn.append(f"{sys_name}: no NeoForge class {c}")
            n += neo.get(c, [])
        for s in singles:
            (n.append(s) if s in all_neo else warn.append(f"{sys_name}: no NeoForge scene {s}"))
        for s in client:
            (f.append(s) if s in fab else warn.append(f"{sys_name}: no Fabric client scene {s}"))
    return list(dict.fromkeys(n)), list(dict.fromkeys(f)), warn


def main(args):
    neo, fab = neo_scenes(), fabric_scenes()
    if not args or args[0] in ("-h", "--help"):
        print(__doc__.strip())
        print("\nsystems: " + ", ".join(SYSTEMS))
        return
    if args[0] == "--list":
        for name in SYSTEMS:
            n, f, warn = resolve([name], neo, fab)
            print(f"{name}\n  neoforge: {','.join(n) or '-'}\n  fabric:   {','.join(f) or '-'}")
            for w in warn:
                print("  WARNING " + w)
        return
    if args[0] == "--unmapped":
        n, f, _ = resolve(list(SYSTEMS), neo, fab)
        films = {"saltDomeFilm"}
        print("neoforge: " + ", ".join(s for names in neo.values() for s in names if s not in n))
        print("fabric:   " + ", ".join(s for s in fab if s not in f and s not in films))
        return
    n, f, warn = resolve(args, neo, fab)
    for w in warn:
        print("WARNING " + w, file=sys.stderr)
    print(f"# {' '.join(args)}: {len(n)} NeoForge scenes, {len(f)} Fabric client scenes")
    print(f"NEOFORGE_ONLY={','.join(n)}")
    print(f"FABRIC_ONLY={','.join(f)}")


if __name__ == "__main__":
    main(sys.argv[1:])
