package dev.wildcatter.neoforge.gametest;

import dev.wildcatter.Wildcatter;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.LoadBlock;
import dev.wildcatter.energy.Inspectable;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The NeoForge smoke scenes (Phase 9b): the mod registers, a starter plant lights a lamp through the circuit manager's block entity
 * hook, a plug fills a real FE storage, and the ores reach their biomes. The physics is covered by the Fabric client game
 * test. Run with {@code ./gradlew :neoforge:runGameTestServer}.
 */
@Mod("wildcatter_gametest")
public class WildcatterNeoForgeGameTests {
	private static final String[] SCENES = {"registers", "lamp", "plug", "ores"};
	/** The ammonia plant's scenes (AmmoniaPlantScenes): big, so each gets room round it, and long, for the gensets to start. */
	private static final String[] PLANT_SCENES = {"ammonia_loop", "nitric_acid", "an_emulsion", "crane_siting", "quench_sump", "stabilizer_fuel", "cog_engine", "pot_aux", "burner_hopper"};
	/** Phase 14b-14d's scenes (GasPowerScenes): longer still, for the acid plant to raise steam and the turbine to take the plant. */
	/** Phase 18's scenes (PhosphateScenes): wide, so each gets room round it, and long, for four sets and the bags. */
	private static final String[] PHOSPHATE_SCENES = {"phosphoric", "potash", "phosphate_uranium", "phosphate_auc"};
	private static final String[] GAS_POWER_SCENES = {"sales_gas", "acid_steam", "biogas"};

	/** Phase 17a's scenes (FerroalloyScenes): a peaker and its substation round the furnace, so room round them and time for the turbine. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> FERRO_SCENES = new java.util.LinkedHashMap<>(FerroalloyScenes.scenes());
	static {
		FERRO_SCENES.putAll(NickelScenes.scenes());   // Phase 17b: the nickel smelter, refinery and melt shop, as big as the ferroalloy scenes
	}
	/** Phase 20's scenes (ChemicalScenes): a peaker and its substation round the plant, as the ferroalloys scene. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> CHEM_SCENES = ChemicalScenes.scenes();
	/** Phase 15's oilfield scenes (OilfieldScenes): spread out round a dome or a land rig, so each gets room, and long, for the drilling. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> OILFIELD_SCENES = OilfieldScenes.scenes();
	/** Phase 23's oilfield follow-ons (OilfieldFollowOnScenes): a new world's oilfield rules with chokeKill and cavernStability. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> OILFIELD_23_SCENES = OilfieldFollowOnScenes.scenes();

	/** The protection gap wave's grid scenes (docs/questions/protection-gaps.md), each group in its own class, all run as plant scenes. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> GRID_SCENES = new java.util.LinkedHashMap<>();

	static {
		GRID_SCENES.putAll(RelayScenes.scenes());
		GRID_SCENES.putAll(MiscGapScenes.scenes());
		GRID_SCENES.putAll(DifferentialScenes.scenes());
		GRID_SCENES.putAll(ArcShockScenes.scenes());
		GRID_SCENES.putAll(PanelScenes.scenes());
		GRID_SCENES.putAll(DistributionScenes.scenes());
		GRID_SCENES.putAll(PlcLimitScenes.scenes());
		GRID_SCENES.putAll(PlcPowerScenes.scenes());
		GRID_SCENES.putAll(PlcPlantScenes.scenes());
		GRID_SCENES.putAll(UraniumScenes.scenes());
		GRID_SCENES.putAll(GridAnswerScenes.scenes());
		GRID_SCENES.putAll(WaveAScenes.scenes());
		GRID_SCENES.putAll(DryTypeScenes.scenes());   // the dry-type as a delta-wye unit (Tim, 2026-12-02)
		GRID_SCENES.putAll(ReadoutScenes.scenes());   // the transformer readout's L-L and L-N labels and its use (Tim, 2026-12-02)
		GRID_SCENES.putAll(FloatingReferenceScenes.scenes());   // floating islands' voltage to earth (PhasorSolver, Tim, 2026-12-03)
		GRID_SCENES.putAll(CrossarmScenes.scenes());   // pins on one crossarm do not short each other (2026-12-05)
		GRID_SCENES.putAll(FeederRelayScenes.scenes());   // the yard's feeder relay is primary, the transformer relay backup (Tim, 2026-12-05)
		GRID_SCENES.putAll(CableHeatScenes.scenes());   // overloads keep the 120 s rule; faults burn on their I²t withstand (Tim, 2026-12-06)
		GRID_SCENES.putAll(UngroundedScenes.scenes());   // Phase 24c (Tim, 2026-12-14)
		GRID_SCENES.putAll(TerminationScenes.scenes()); // Phase 24b (Tim, 2026-12-14)
		GRID_SCENES.putAll(ThinWireScenes.scenes());   // thin wires and the triplex service drop (docs/thin-wires-plan.md, Tim 2026-12-16)
		GRID_SCENES.putAll(BlueprintScenes.scenes()); // 0.12.0's new blocks in a blueprint
		GRID_SCENES.putAll(StreetLightScenes.scenes()); // docs/street-light.md (Tim, 2026-12-15)
		GRID_SCENES.putAll(FloodlightScenes.scenes()); // docs/yard-light.md, the flare's light (Tim, 2026-12-15)
	}

	/** A stand-in for Tailings' zircon concentrate: in #wildcatter:zircon_feed at 50 kg by this mod's data (GridAnswerScenes.zirconFeed). */
	static net.minecraft.world.item.Item ZIRCON_CONCENTRATE;
	/** A stand-in for Tailings' scheelite concentrate: in #wildcatter:scheelite_feed at 47.125 kg by this mod's data (FerroalloyScenes.scheeliteHopper). */
	static net.minecraft.world.item.Item SCHEELITE_CONCENTRATE;

	/** Phase 19's reactor scenes (ReactorExtensionScenes): a scene that switches a reactor rule on runs in a batch of its own. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> REACTOR_SCENES = ReactorExtensionScenes.scenes();
	/** Phase 19c's scenes (FuelExtensionScenes): each switches its rule on, so each in a batch of its own. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> FUEL_X_SCENES = FuelExtensionScenes.scenes();

	/** WILDCATTER_ONLY=a,b registers just those scenes while working on them (a trailing * matches a prefix: ungrounded_*); unset, every scene runs. */
	private static boolean only(String scene) {
		String only = System.getenv("WILDCATTER_ONLY");
		return only == null || only.isBlank() || java.util.Arrays.stream(only.split(","))
				.anyMatch(want -> want.endsWith("*") ? scene.startsWith(want.substring(0, want.length() - 1)) : want.equals(scene));
	}

	/** The world rules' scenes (RuleScenes): each in a batch of its own, as it switches rules on and off. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> RULE_SCENES = RuleScenes.scenes();
	/** Scenes that set something every circuit in the world feels (the clock, the standard, a deferred solve): each in a batch of its own. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> OWN_BATCH_SCENES = new java.util.LinkedHashMap<>(FloodlightScenes.ownBatch());
	static {
		OWN_BATCH_SCENES.putAll(UngroundedScenes.ownBatch());
		OWN_BATCH_SCENES.putAll(FeederRelayScenes.ownBatch());   // a deferred solve after a relay has cleared the fault (2026-12-17)
	}
	/** Phases 17c, 19d, 16c2 and 16d2 (track w-17c): each scene in a batch of its own, with the world rules it names on. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> TRACK_17C_SCENES = new java.util.LinkedHashMap<>();
	private static final java.util.Map<String, java.util.List<String>> TRACK_17C_RULES = new java.util.HashMap<>();

	static {
		TRACK_17C_SCENES.putAll(ZirconiumScenes.scenes());
		TRACK_17C_RULES.putAll(ZirconiumScenes.RULES);
		TRACK_17C_SCENES.putAll(RodScenes.scenes());
		TRACK_17C_RULES.putAll(RodScenes.RULES);
	}

	/** Phase 21's quest book scenes (QuestScenes): small and quick, against the test chapters in this mod's data. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> QUEST_SCENES = QuestScenes.scenes();

	static {
		QUEST_SCENES.putAll(Bfs01Scenes.scenes());   // Built From Scratch ep 1: the Getting started chapter and steel in the blast furnace
		QUEST_SCENES.putAll(Bfs03Scenes.scenes());   // Built From Scratch ep 3: the seismograph's readings and Find a field
		QUEST_SCENES.putAll(Bfs04Scenes.scenes());   // Built From Scratch ep 4: the episode's crafting grids
		QUEST_SCENES.putAll(Bfs05Scenes.scenes());   // Built From Scratch ep 5: the episode's crafting grids
		QUEST_SCENES.putAll(RecipeScenes.scenes());   // no two crafting recipes give different things for the same grid
		QUEST_SCENES.putAll(PipeShapeScenes.scenes());   // a pipe's states share their shapes, and each is the shape its sides give
	}
	/** Phase 21.2's milestone scenes (QuestScenes.machineScenes): a plant each, so room round them and time for a set to start. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> QUEST_MACHINE_SCENES = QuestScenes.machineScenes();

	static {
		QUEST_MACHINE_SCENES.putAll(Bfs02Scenes.scenes());   // Built From Scratch ep 2: the First power chapter on the episode's layout
		QUEST_MACHINE_SCENES.putAll(Bfs03Scenes.machineScenes());
		QUEST_MACHINE_SCENES.putAll(Bfs04Scenes.machineScenes());   // Built From Scratch ep 4: the gas genset, the rig on a starter, the pole line
		QUEST_MACHINE_SCENES.putAll(Bfs05Scenes.machineScenes());   // Built From Scratch ep 5: the unit substation in the stand-in's place, feeding the line
		QUEST_MACHINE_SCENES.putAll(WrenchScenes.scenes());   // the pipe wrench and the terminal screwdriver (docs/wrench.md)
		QUEST_MACHINE_SCENES.putAll(PortScenes.scenes());   // real ports only (docs/ports.md)
		QUEST_MACHINE_SCENES.putAll(WireLookScenes.scenes());   // single-phase cable, sizes drawn, the undersized warning, fittings on placement   // Built From Scratch ep 3: the lease on the dry-type, no flare then a flare, crude
	}

	/** Built From Scratch ep 5's steam plant from cold (Bfs05Scenes.longScenes): its 5 minute heat-up and the drum filled in normal play. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> BFS_LONG_SCENES = Bfs05Scenes.longScenes();
	/** Built From Scratch ep 6's plant scenes (Bfs06Scenes.longScenes): the gas plant and cracker before cable, the crude unit's diesel. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> BFS06_SCENES = Bfs06Scenes.longScenes();
	private static final java.util.Map<String, Consumer<GameTestHelper>> BFS06_RIG_SCENES = Bfs06Scenes.rigScenes();

	/** The residence holds' scene (ResidenceScenes): in a batch whose world has realResidenceTimes on. */
	private static final java.util.Map<String, Consumer<GameTestHelper>> RESIDENCE_SCENES = ResidenceScenes.scenes();

	public WildcatterNeoForgeGameTests(IEventBus modBus) {
		// the test world starts as an existing world would, every rule off: the scenes switch on the rules they test
		dev.wildcatter.RulesData.testWorldsAsExisting = true;
		modBus.addListener(RegisterEvent.class, event -> {
			// the stand-in gas source: a block of this mod offering a product on Wildcatter's steel pipe, as another mod would (docs/biogas.md)
			event.register(Registries.BLOCK, helper -> helper.register(id("gas_source"), new TestGasSource.SourceBlock(
					net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id("gas_source"))))));
			event.register(Registries.ITEM, helper -> {
				ResourceKey<net.minecraft.world.item.Item> key = ResourceKey.create(Registries.ITEM, id("zircon_concentrate"));
				ZIRCON_CONCENTRATE = new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().setId(key));
				helper.register(id("zircon_concentrate"), ZIRCON_CONCENTRATE);
				ResourceKey<net.minecraft.world.item.Item> scheelite = ResourceKey.create(Registries.ITEM, id("scheelite_concentrate"));
				SCHEELITE_CONCENTRATE = new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().setId(scheelite));
				helper.register(id("scheelite_concentrate"), SCHEELITE_CONCENTRATE);
			});
			event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
				TestGasSource.TYPE = new net.minecraft.world.level.block.entity.BlockEntityType<>(TestGasSource.SourceEntity::new,
						java.util.Set.of(BuiltInRegistries.BLOCK.getValue(id("gas_source"))));
				helper.register(id("gas_source"), TestGasSource.TYPE);
			});
		});
		modBus.addListener(RegisterEvent.class, event -> event.register(Registries.TEST_FUNCTION, helper -> {
			helper.register(id("registers"), (Consumer<GameTestHelper>) WildcatterNeoForgeGameTests::registers);
			helper.register(id("lamp"), (Consumer<GameTestHelper>) WildcatterNeoForgeGameTests::lamp);
			helper.register(id("plug"), (Consumer<GameTestHelper>) WildcatterNeoForgeGameTests::plug);
			helper.register(id("ores"), (Consumer<GameTestHelper>) WildcatterNeoForgeGameTests::ores);
			helper.register(id("ammonia_loop"), (Consumer<GameTestHelper>) AmmoniaPlantScenes::ammoniaLoop);
			helper.register(id("nitric_acid"), (Consumer<GameTestHelper>) AmmoniaPlantScenes::nitricAcid);
			helper.register(id("an_emulsion"), (Consumer<GameTestHelper>) AmmoniaPlantScenes::anEmulsion);
			helper.register(id("crane_siting"), (Consumer<GameTestHelper>) CraneScenes::craneSiting);
			helper.register(id("ring_travel"), (Consumer<GameTestHelper>) CraneScenes::ringTravel);
			helper.register(id("quench_sump"), (Consumer<GameTestHelper>) PlantGapScenes::quenchSump);
			helper.register(id("stabilizer_fuel"), (Consumer<GameTestHelper>) PlantGapScenes::stabilizerFuel);
			helper.register(id("cog_engine"), (Consumer<GameTestHelper>) PlantGapScenes::cogEngine);
			helper.register(id("pot_aux"), (Consumer<GameTestHelper>) PlantGapScenes::potAux);
			helper.register(id("burner_hopper"), (Consumer<GameTestHelper>) PlantGapScenes::burnerHopper);
			helper.register(id("sales_gas"), (Consumer<GameTestHelper>) GasPowerScenes::salesGas);
			helper.register(id("acid_steam"), (Consumer<GameTestHelper>) GasPowerScenes::acidSteam);
			helper.register(id("biogas"), (Consumer<GameTestHelper>) GasPowerScenes::biogas);
			helper.register(id("phosphoric"), (Consumer<GameTestHelper>) PhosphateScenes::phosphoric);
			helper.register(id("potash"), (Consumer<GameTestHelper>) PhosphateScenes::potash);
			helper.register(id("phosphate_uranium"), (Consumer<GameTestHelper>) PhosphateScenes::phosphateUranium);
			helper.register(id("phosphate_auc"), (Consumer<GameTestHelper>) PhosphateScenes::phosphateAuc);
			GRID_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			FERRO_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			CHEM_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			ReadoutScenes.bigScenes().forEach((name, scene) -> helper.register(id(name), scene));
			REACTOR_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			FUEL_X_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			OILFIELD_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			OILFIELD_23_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			RULE_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			OWN_BATCH_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			RESIDENCE_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			TRACK_17C_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			QUEST_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			QUEST_MACHINE_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			BFS_LONG_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			BFS06_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
			BFS06_RIG_SCENES.forEach((name, scene) -> helper.register(id(name), scene));
		}));
		modBus.addListener(RegisterCapabilitiesEvent.class, event -> event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, entity, side) -> STORAGE, Blocks.GOLD_BLOCK));
		modBus.addListener(RegisterGameTestsEvent.class, event -> {
			Holder<TestEnvironmentDefinition<?>> plain = event.registerEnvironment(id("plain"));
			for (String scene : SCENES) {
				if (!only(scene)) {
					continue;
				}
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, Identifier.withDefaultNamespace("empty"), 400, 1, true)));
			}
			for (String scene : java.util.stream.Stream.concat(java.util.Arrays.stream(PLANT_SCENES), GRID_SCENES.keySet().stream()).filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 3000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 40)));
			}
			// the ring crane's travel runs 200 m down its rails: room round it, as the sales scene has
			if (only("ring_travel")) event.registerTest(id("ring_travel"), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id("ring_travel")),
					new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 3000, 1, true,
							net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 240)));
			for (String scene : ReadoutScenes.bigScenes().keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {   // episode 7's chain
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 6000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 120)));
			}
			for (String scene : CHEM_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				int ticks = scene.equals("chlor_train_supplies") ? 10000 : 6000;   // its 2 AWG drop burns on the 120 s rule alone: up to about 280 s from cold
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), ticks, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 120)));
			}
			for (String scene : FERRO_SCENES.keySet()) {
				if (!only(scene)) {
					continue;
				}
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 6000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 120)));
			}
			// Phase 15's scenes run in a batch whose world has its rules on (a new world's): the dome grid, the mud's gel and well control
			Holder<TestEnvironmentDefinition<?>> oilfield = OILFIELD_SCENES.keySet().stream().anyMatch(WildcatterNeoForgeGameTests::only)
					? event.registerEnvironment(id("rules_oilfield"), new RuleScenes.RulesOn(java.util.List.of("saltDomeGrid192", "mudGel", "wellControl"))) : plain;
			for (String scene : RESIDENCE_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(event.registerEnvironment(id("rules_" + scene), scene.equals("time_scale_holds")
								? new RuleScenes.RulesOnAtScale(java.util.List.of("realResidenceTimes"), 50) : new RuleScenes.RulesOn(java.util.List.of("realResidenceTimes"))),
								net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 4000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 60)));
			}
			for (String scene : TRACK_17C_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				java.util.List<String> rules = TRACK_17C_RULES.getOrDefault(scene, java.util.List.of());
				Holder<TestEnvironmentDefinition<?>> env = rules.isEmpty() ? plain : event.registerEnvironment(id("rules_" + scene), new RuleScenes.RulesOn(rules));
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(env, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 4000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 80)));
			}
			for (String scene : QUEST_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 400, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 8)));
			}
			for (String scene : QUEST_MACHINE_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 1200, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 140)));
			}
			for (String scene : BFS06_RIG_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(event.registerEnvironment(id("rules_" + scene), new RuleScenes.RulesOn(OilfieldFollowOnScenes.RULES)), net.minecraft.world.level.Level.OVERWORLD,
								Identifier.withDefaultNamespace("empty"), 164000, 1, true, net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 120)));
			}
			for (String scene : BFS06_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 64000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 90)));   // padding: the plant scenes are 55 blocks across
			}
			for (String scene : BFS_LONG_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 24000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 60)));
			}
			for (String scene : OWN_BATCH_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(event.registerEnvironment(id("own_" + scene)), net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 4000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 40)));
			}
			for (String scene : RULE_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(event.registerEnvironment(id("rules_" + scene)), net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 1200, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 40)));
			}
			Holder<TestEnvironmentDefinition<?>> oilfield23 = OILFIELD_23_SCENES.keySet().stream().anyMatch(WildcatterNeoForgeGameTests::only)
					? event.registerEnvironment(id("rules_oilfield23"), new RuleScenes.RulesOn(OilfieldFollowOnScenes.RULES)) : plain;
			for (String scene : OILFIELD_23_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(oilfield23, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 12000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 160)));   // padding: gas_storage's peaker reaches 72 blocks west, the rigs 52 east
			}
			for (String scene : OILFIELD_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(oilfield, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 6000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 120)));
			}
			for (String scene : PHOSPHATE_SCENES) {
				if (!only(scene)) {
					continue;
				}
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 6000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 90)));   // padding: the phosphoric scene is 64 blocks across
			}
			for (String scene : REACTOR_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				Holder<TestEnvironmentDefinition<?>> env = ReactorExtensionScenes.RULE_SCENES.contains(scene) ? event.registerEnvironment(id("rules_" + scene)) : plain;
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(env, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 4000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 40)));
			}
			for (String scene : FUEL_X_SCENES.keySet().stream().filter(WildcatterNeoForgeGameTests::only).toList()) {
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(event.registerEnvironment(id("rules_" + scene)), net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 4000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 60)));
			}
			for (String scene : GAS_POWER_SCENES) {
				if (!only(scene)) {
					continue;
				}
				event.registerTest(id(scene), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(scene)),
						new TestData<>(plain, net.minecraft.world.level.Level.OVERWORLD, Identifier.withDefaultNamespace("empty"), 12000, 1, true,
								net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 240)));   // padding: the sales scene's delivery station is 200 blocks off
			}
		});
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("wildcatter_gametest", path);
	}

	private static void check(GameTestHelper helper, boolean ok, String message) {
		helper.assertTrue(ok, Component.literal(message));
	}

	private static String read(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof Inspectable i ? i.inspect().getString() : "(no readout)";
	}

	/** Every block, item and block entity type is registered, and the Field Manual has its pages. */
	private static void registers(GameTestHelper helper) {
		long blocks = BuiltInRegistries.BLOCK.keySet().stream().filter(k -> k.getNamespace().equals(Wildcatter.MOD_ID)).count();
		long items = BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals(Wildcatter.MOD_ID)).count();
		long entities = BuiltInRegistries.BLOCK_ENTITY_TYPE.keySet().stream().filter(k -> k.getNamespace().equals(Wildcatter.MOD_ID)).count();
		check(helper, blocks > 250 && items > 300 && entities > 100, "registered " + blocks + " blocks, " + items + " items, " + entities + " block entity types");
		check(helper, BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(Wildcatter.id("wildcatter")), "the creative tab is registered");
		check(helper, new ItemStack(WildcatterItems.FIELD_MANUAL).has(DataComponents.WRITTEN_BOOK_CONTENT), "the Field Manual carries its pages");
		java.util.List<String> xray = occludingButNotCube();
		check(helper, xray.isEmpty(), "a block whose model is smaller than a cube must be noOcclusion, or the world shows through around it: " + xray);
		System.out.println("[wildcatter-neoforge-test] registers ok: " + blocks + " blocks, " + items + " items, " + entities + " block entity types");
		helper.succeed();
	}

	/** The mod's blocks that still occlude although one of their models is not a whole cube (read from the jar's blockstates and models). */
	private static java.util.List<String> occludingButNotCube() {
		java.util.List<String> bad = new java.util.ArrayList<>();
		for (var entry : BuiltInRegistries.BLOCK.entrySet()) {
			Identifier key = entry.getKey().identifier();
			if (!key.getNamespace().equals(Wildcatter.MOD_ID) || entry.getValue().getStateDefinition().getPossibleStates().stream().noneMatch(s -> s.canOcclude())) {
				continue;
			}
			com.google.gson.JsonElement states = json("assets/wildcatter/blockstates/" + key.getPath() + ".json");
			java.util.Set<String> models = new java.util.HashSet<>();
			collectModels(states, models);
			for (String model : models) {
				if (!fullCube(model, 0)) {
					bad.add(key.getPath() + " (" + model + ")");
					break;
				}
			}
		}
		return bad;
	}

	private static com.google.gson.JsonElement json(String path) {
		try (var in = WildcatterNeoForgeGameTests.class.getClassLoader().getResourceAsStream(path)) {
			return in == null ? null : com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
		} catch (java.io.IOException e) {
			return null;
		}
	}

	private static void collectModels(com.google.gson.JsonElement e, java.util.Set<String> out) {
		if (e == null) {
			return;
		}
		if (e.isJsonObject()) {
			var o = e.getAsJsonObject();
			if (o.has("model") && o.get("model").isJsonPrimitive()) {
				out.add(o.get("model").getAsString());
			}
			o.entrySet().forEach(x -> collectModels(x.getValue(), out));
		} else if (e.isJsonArray()) {
			e.getAsJsonArray().forEach(x -> collectModels(x, out));
		}
	}

	/** A model is a whole cube when it, or the parent it inherits elements from, has an element from 0,0,0 to 16,16,16 (vanilla cube parents count). */
	private static boolean fullCube(String ref, int depth) {
		String ns = ref.contains(":") ? ref.substring(0, ref.indexOf(':')) : "minecraft";
		String path = ref.contains(":") ? ref.substring(ref.indexOf(':') + 1) : ref;
		if (!ns.equals(Wildcatter.MOD_ID)) {
			return path.startsWith("block/cube") || path.equals("block/orientable") || path.equals("block/block");
		}
		com.google.gson.JsonElement model = json("assets/wildcatter/models/" + path + ".json");
		if (model == null || depth > 8) {
			return true;   // nothing to judge by
		}
		var o = model.getAsJsonObject();
		if (o.has("elements")) {
			for (var el : o.getAsJsonArray("elements")) {
				var from = el.getAsJsonObject().getAsJsonArray("from");
				var to = el.getAsJsonObject().getAsJsonArray("to");
				if (from.get(0).getAsDouble() <= 0 && from.get(1).getAsDouble() <= 0 && from.get(2).getAsDouble() <= 0
						&& to.get(0).getAsDouble() >= 16 && to.get(1).getAsDouble() >= 16 && to.get(2).getAsDouble() >= 16) {
					return true;
				}
			}
			return false;
		}
		return !o.has("parent") || fullCube(o.get("parent").getAsString(), depth + 1);
	}

	/** The 120 V starter plant: a boiler on a campfire and its turbine (facing north: its terminal box on its east side). */
	private static void plant(GameTestHelper helper) {
		for (int x = -1; x <= 6; x++) {
			for (int z = -1; z <= 2; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
		helper.setBlock(0, 1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		helper.setBlock(0, 2, 0, WildcatterBlocks.BOILER);
		helper.setBlock(1, 2, 0, WildcatterBlocks.STEAM_TURBINE);
		helper.getBlockEntity(new BlockPos(0, 2, 0), BoilerBlockEntity.class).addWater(4000);
	}

	private static void wire(GameTestHelper helper, int x, int z, String id) {
		helper.setBlock(x, 2, z, BuiltInRegistries.BLOCK.getValue(Wildcatter.id(id)));
	}

	/** The plant lights a lamp: the block entity hook, the solver and the ticking all work on NeoForge. */
	private static void lamp(GameTestHelper helper) {
		plant(helper);
		// real ports only (docs/ports.md): a single-phase cable on the turbine's terminal box (its east side), split into hot and neutral
		wire(helper, 2, 0, "single_phase_cable");
		wire(helper, 3, 0, "wool_wire_hot");
		wire(helper, 4, 0, "wool_wire_hot");
		helper.setBlock(5, 2, 0, WildcatterBlocks.ELECTRIC_LAMP);
		for (int x = 2; x <= 5; x++) {
			wire(helper, x, 1, "wool_wire_neutral");
		}
		BlockPos lamp = new BlockPos(5, 2, 0);
		helper.succeedWhen(() -> {
			check(helper, helper.getLevel().getBlockState(helper.absolutePos(lamp)).getValue(LoadBlock.LIT), "the lamp should light: " + read(helper, lamp));
			String reading = read(helper, lamp);
			check(helper, reading.matches(".*\\b(11[0-9]|120) V, 0\\.[45]\\d A.*"), "lamp volts and amps look wrong: " + reading);
			System.out.println("[wildcatter-neoforge-test] lamp ok: " + reading);
		});
	}

	/** A real NeoForge energy handler on a gold block: 1,000,000 FE, taking 1,000 FE a tick (a stand-in for a Mekanism cube). */
	private static final SimpleEnergyHandler STORAGE = new SimpleEnergyHandler(1_000_000, 1000, 0);

	/** A NEMA 5-15 plug fills the FE storage beside it, and draws nothing once it is full. */
	private static void plug(GameTestHelper helper) {
		plant(helper);
		wire(helper, 2, 0, "single_phase_cable");   // on the turbine's terminal box, split into hot and neutral (docs/ports.md)
		for (int x = 2; x <= 3; x++) {
			wire(helper, x, 1, "wool_wire_neutral");
		}
		wire(helper, 3, 0, "receptacle_nema_5_15");
		wire(helper, 4, 0, "plug_nema_5_15");
		helper.setBlock(5, 2, 0, Blocks.GOLD_BLOCK);
		helper.runAfterDelay(160, () -> {
			long before = STORAGE.getAmountAsLong();
			helper.runAfterDelay(100, () -> {
				long gained = STORAGE.getAmountAsLong() - before;
				String plug = read(helper, new BlockPos(4, 2, 0));
				check(helper, plug.contains("FE/t") && gained > 70_000 && gained < 120_000, "the plug should fill the FE storage at about 930 FE a tick (" + gained + " in 100 ticks): " + plug);
				fill();
				helper.runAfterDelay(80, () -> {
					String full = read(helper, new BlockPos(4, 2, 0));
					check(helper, full.contains("delivering 0 W") && full.contains(", 0.0 A"), "a full storage should draw nothing: " + full);
					System.out.println("[wildcatter-neoforge-test] plug ok: " + plug + " | full: " + full + " | FE gained " + gained);
					helper.succeed();
				});
			});
		});
	}

	private static void fill() {
		try (Transaction t = Transaction.openRoot()) {
			while (STORAGE.insert(Integer.MAX_VALUE, t) > 0) {
				// the handler takes at most 1,000 a call: fill it the rest of the way
			}
			t.commit();
		}
	}

	/** The biome modifiers load, one per placed ore feature, and put the salt domes into the plains. */
	private static void ores(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		long modifiers = access.lookupOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS).listElementIds()
				.filter(k -> k.identifier().getNamespace().equals(Wildcatter.MOD_ID)).count();
		check(helper, modifiers == dev.wildcatter.ore.OreGen.placements().size(), modifiers + " biome modifiers, expected " + dev.wildcatter.ore.OreGen.placements().size());
		ResourceKey<PlacedFeature> saltDome = ResourceKey.create(Registries.PLACED_FEATURE, Wildcatter.id("salt_dome"));
		boolean inPlains = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value().getGenerationSettings().features().stream()
				.anyMatch(step -> step.stream().anyMatch(f -> f.is(saltDome)));
		check(helper, inPlains, "the salt domes should generate in the plains");
		System.out.println("[wildcatter-neoforge-test] ores ok: " + modifiers + " biome modifiers; salt domes in the plains");
		helper.succeed();
	}
}
