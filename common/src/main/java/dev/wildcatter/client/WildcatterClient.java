package dev.wildcatter.client;

import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.StandardData;
import dev.wildcatter.mc.McWidgets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;

/**
 * The client side, the same on every loader: the block entity renderers, the electrical standard selector on the Create World
 * screen (the choice is remembered until the new world loads, where it is stored with the world and can never change), and the
 * ghost outline. Each loader's client entry point calls these from its own events.
 */
public final class WildcatterClient {
	/** The box of a renderer that draws well past its own block: NeoForge never culls an all-infinite one (its AABB.INFINITE, which common code can't name). */
	public static final net.minecraft.world.phys.AABB EVERYWHERE = new net.minecraft.world.phys.AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
			Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

	private WildcatterClient() {
	}

	/** A loader's way to register a block entity renderer (vanilla's {@code BlockEntityRenderers.register} has this shape). */
	public interface RendererSink {
		<T extends BlockEntity, S extends BlockEntityRenderState> void accept(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider);
	}

	public static void init() {
		dev.wildcatter.kinetic.Sounding.Hook.start = MachineSound::start;
		dev.wildcatter.item.QuestBookItem.open = () -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new dev.wildcatter.client.quest.QuestScreen());
	}

	public static void renderers(RendererSink sink) {
		dev.wildcatter.control.PlcNet.client = tag -> {
			if (tag.contains("hoaView")) {
				HoaOverlay.fromServer(tag);
			} else if (tag.contains("chokePanel")) {
				ChokePanelScreen.fromServer(tag);
			} else if (tag.contains("hmi")) {
				HmiScreen.fromServer(tag);
			} else {
				PlcScreen.fromServer(tag);
			}
		};
		sink.accept(dev.wildcatter.WildcatterBlocks.INSULATOR_ENTITY, context -> new SpanRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.GUY_ANCHOR_ENTITY, context -> new GuyRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.NATURAL_DRAFT_TOWER_ENTITY, context -> new CoolingTowerRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.SPENT_FUEL_POOL_ENTITY, context -> new SpentFuelPoolRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.REACTOR_CONSOLE_ENTITY, context -> new ReactorConsoleRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.DAY_TANK_ENTITY, context -> new DayTankRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.VALVE_ENTITY, context -> new ValveRenderer());
		sink.accept(dev.wildcatter.WildcatterBlocks.WIRE_ENTITY, context -> new TerminalRenderer<>());   // terminals and glands at machines
		sink.accept(dev.wildcatter.WildcatterBlocks.MULTI_CABLE_ENTITY, context -> new TerminalRenderer<>());
		sink.accept(dev.wildcatter.WildcatterBlocks.CRANE_ENTITY, CraneRenderer::new);
		sink.accept(dev.wildcatter.WildcatterBlocks.PLC_CABINET_ENTITY, context -> new PlcRackRenderer<>());
		sink.accept(dev.wildcatter.WildcatterBlocks.REMOTE_IO_DROP_ENTITY, context -> new PlcRackRenderer<>());
		sink.accept(dev.wildcatter.WildcatterBlocks.GENSET_PART_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.COOLING_TOWER_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.STEAM_PLANT_PART_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.DISCONNECT_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.PUMPJACK_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.DRILLING_RIG_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.STEAM_TURBINE_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.PUMP_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.RIG_SUBSTRUCTURE_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.RIG_PART_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.INJECTION_PUMP_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.GAS_COMPRESSOR_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.UNIT_MOTOR_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.PE_REACTOR_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.PELLETIZER_ENTITY, context -> new KineticRenderer<>(context));
		sink.accept(dev.wildcatter.WildcatterBlocks.TURBINE_GENERATOR_ENTITY, context -> new RunsRenderer<>());   // the steam plant's feedwater line
	}

	/** Leaving a world: forget its machine loops. */
	public static void disconnected() {
		MachineSound.clearAll();
		dev.wildcatter.quest.QuestClient.clear();
	}

	/** Draws the ghost outline; each loader calls it just before this frame's gizmos are collected. */
	public static void drawGizmos() {
		net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
		try (var gizmos = client.levelRenderer.collectPerFrameRenderThreadGizmos()) {
			GhostOutline.draw(client);
			BlueprintGhost.draw(client);
			HoaOverlay.draw(client);
		}
	}

	/**
	 * A screen has opened with these widgets: on Create World, adds the standard selector with {@code add}. Returns what to run
	 * each tick while that screen is open, or null.
	 */
	public static @Nullable Runnable screenOpened(Screen screen, List<?> widgets, Consumer<AbstractWidget> add) {
		if (screen instanceof SelectWorldScreen || screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
			ElectricalStandard.setPending(null);   // a cancelled creation must not leak into the next world
			dev.wildcatter.NewWorldSetup.clear();
		} else if (screen instanceof CreateWorldScreen) {
			if (ElectricalStandard.pending() == null) {   // not again on coming back from the World Rules screen
				ElectricalStandard.setPending(StandardData.configDefault());
			}
			// It sits on the Game tab, under the Allow Commands button, lined up with the world name field.
			EditBox nameField = null;
			for (Object widget : widgets) {
				if (widget instanceof EditBox box) {
					nameField = box;
				}
			}
			if (nameField == null) {
				return null;
			}
			EditBox anchor = nameField;
			CycleButton<ElectricalStandard> button = CycleButton.<ElectricalStandard>builder(WildcatterClient::label, ElectricalStandard::pending)
					.withValues(ElectricalStandard.values())
					.withTooltip(value -> Tooltip.create(Component.literal("The electrical standard of this world: its voltages, frequency and equipment. It cannot be changed after the world is created.")))
					.create(anchor.getX(), anchor.getY() + 112, anchor.getWidth(), 20, Component.literal("Grid"), (b, value) -> ElectricalStandard.setPending(value));
			add.accept(button);
			// the time scale and the world rules of every mod that registers them (docs/time-scale.md)
			net.minecraft.client.gui.components.Button rules = net.minecraft.client.gui.components.Button.builder(rulesLabel(),
					b -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(new WorldRulesScreen(screen)))
					.bounds(anchor.getX(), anchor.getY() + 136, anchor.getWidth(), 20)
					.tooltip(Tooltip.create(Component.literal("The time scale (1:1 to 50:1, for the long waits) and the world rules of this world. Changeable later by /wildcatter rule.")))
					.build();
			add.accept(rules);
			return () -> {
				button.setX(anchor.getX());
				button.setY(anchor.getY() + 112);
				McWidgets.setVisible(button, McWidgets.isVisible(anchor));   // only on the Game tab
				rules.setX(anchor.getX());
				rules.setY(anchor.getY() + 136);
				McWidgets.setVisible(rules, McWidgets.isVisible(anchor));
				rules.setMessage(rulesLabel());
			};
		}
		return null;
	}

	private static Component rulesLabel() {
		return Component.literal("World Rules... (time " + dev.wildcatter.TimeScale.label(dev.wildcatter.NewWorldSetup.scale()) + ")");
	}

	private static Component label(ElectricalStandard standard) {
		return Component.literal(standard.displayName() + " (" + (int) standard.hertz() + " Hz)");
	}
}
