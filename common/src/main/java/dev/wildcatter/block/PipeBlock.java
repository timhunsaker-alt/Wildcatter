package dev.wildcatter.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A water pipe or a steel pipe. It grows an arm toward every pipe of its kind and every machine of its kind next to it. The pipes carry
 * nothing themselves: a pump pushes water through the whole connected run to the boilers touching it, and a turbine's
 * drain sends its condensate back the same way (see {@link Plumbing}). Each joined run of steel pipe carries the one product its
 * sources put on it, or is BLOCKED where two meet (see {@link Lines}); the Power Meter on any pipe says which.
 */
public class PipeBlock extends Block {
	/** Drawn at its real diameter (docs/multiblocks/well-site.md), but clicked and walked into as 0.25 m so it can be hit. */
	private static final VoxelShape CORE = Block.box(6, 6, 6, 10, 10, 10);
	private static final Map<Direction, VoxelShape> ARM_SHAPES = arms(6, 10);
	/** The 600 mm slurry pipe and air header: clicked and walked into at their size. */
	private static final VoxelShape BIG_CORE = Block.box(3, 3, 3, 13, 13, 13);
	private static final Map<Direction, VoxelShape> BIG_ARM_SHAPES = arms(3, 13);
	/**
	 * Every shape a pipe can have, made once, by which sides have an arm (one bit per {@link Direction#ordinal()}). A pipe has 4,096
	 * states (four ends on each of six sides) and the game asks for each state's shape many times while it loads, so the states share
	 * these 64.
	 */
	private static final VoxelShape[] SHAPES = shapes(CORE, ARM_SHAPES);
	private static final VoxelShape[] BIG_SHAPES = shapes(BIG_CORE, BIG_ARM_SHAPES);

	private static Map<Direction, VoxelShape> arms(int a, int b) {
		Map<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
		out.put(Direction.NORTH, Block.box(a, a, 0, b, b, a));
		out.put(Direction.SOUTH, Block.box(a, a, b, b, b, 16));
		out.put(Direction.WEST, Block.box(0, a, a, a, b, b));
		out.put(Direction.EAST, Block.box(b, a, a, 16, b, b));
		out.put(Direction.DOWN, Block.box(a, 0, a, b, a, b));
		out.put(Direction.UP, Block.box(a, b, a, b, 16, b));
		return out;
	}

	private static VoxelShape[] shapes(VoxelShape core, Map<Direction, VoxelShape> arms) {
		VoxelShape[] out = new VoxelShape[64];
		for (int mask = 0; mask < out.length; mask++) {
			VoxelShape shape = core;
			for (Direction side : Direction.values()) {
				if ((mask & 1 << side.ordinal()) != 0) {
					shape = Shapes.or(shape, arms.get(side));
				}
			}
			out[mask] = shape;
		}
		return out;
	}

	/**
	 * Water pipes link boilers, turbines and pumps; gas lines link wells and fireboxes. The two never join. SLURRY is the 600 mm
	 * large-bore slurry pipe: a run of its own, as steel pipe's, rated about 1 m3/s ({@link Lines#capacityPerTick}). AIR_HEADER is the
	 * 600 mm flotation air header: blower air for another mod's cells, a network of its own ({@link Plumbing#network}).
	 */
	public enum Kind {
		WATER, GAS, AIR, NETWORK, SLURRY, AIR_HEADER
	}

	/**
	 * A machine with real nozzles (docs/ports.md): a pipe joins it only on a face where it has one. {@code face} is the face of the
	 * machine's cell at {@code pos} that the pipe touches (it points from the machine to the pipe). The same check decides the drawn
	 * arm and the flow ({@link Lines}, {@link Plumbing}), so the two always agree.
	 */
	public interface Nozzles {
		boolean nozzleAt(BlockGetter level, BlockPos pos, BlockState state, Direction face, Kind kind);
	}

	/**
	 * True if the machine at {@code pos} takes a pipe of {@code kind} on {@code face}: always, for a machine without real nozzles
	 * (its old any-face behaviour); otherwise only at one of them.
	 */
	public static boolean port(BlockGetter level, BlockPos pos, Direction face, Kind kind) {
		BlockState state = level.getBlockState(pos);
		return !(state.getBlock() instanceof Nozzles nozzles) || nozzles.nozzleAt(level, pos, state, face, kind);
	}

	/** How a face reads in a machine's readout: "top", "bottom" or the compass side. */
	public static String faceName(Direction face) {
		return face == Direction.UP ? "top" : face == Direction.DOWN ? "bottom" : face.getName();
	}

	/** Another mod's block that draws an arm toward a pipe of these kinds (a slurry pump's nozzle, a blower's outlet). */
	public interface Joins {
		boolean joinsPipe(BlockState state, Kind kind);
	}

	/**
	 * How a pipe ends on one side: no arm, an arm to another pipe, an arm to a machine's nozzle, bolted with a flange pair, or a blind
	 * (docs/wrench.md): its arm ends in a flange closed by a blind plate, and nothing passes. Saved as "false", "true", "flange" and
	 * "blind", so a pipe from a world before flanges or blinds loads with its arms.
	 */
	public enum End implements net.minecraft.util.StringRepresentable {
		NONE("false"), PIPE("true"), FLANGE("flange"), BLIND("blind");

		private final String id;

		End(String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return id;
		}
	}

	/** One property per side, named as the wire arms are. */
	public static final Map<Direction, net.minecraft.world.level.block.state.properties.EnumProperty<End>> ENDS = new EnumMap<>(Direction.class);

	static {
		for (Direction side : Direction.values()) {
			ENDS.put(side, net.minecraft.world.level.block.state.properties.EnumProperty.create(side.getName(), End.class));
		}
	}

	/** True if a pipe has an arm on {@code side} (to a pipe or a machine). */
	public static boolean joined(BlockState state, Direction side) {
		return state.getBlock() instanceof PipeBlock && state.getValue(ENDS.get(side)) != End.NONE;
	}

	/** How the pipe ends on {@code side}. */
	public static End end(BlockState state, Direction side) {
		return state.getValue(ENDS.get(side));
	}

	/** True if a pipe is blinded on {@code side} (docs/wrench.md). */
	public static boolean blind(BlockState state, Direction side) {
		return state.getBlock() instanceof PipeBlock && state.getValue(ENDS.get(side)) == End.BLIND;
	}

	/**
	 * True if nothing is blinded between {@code pos} and its neighbour on {@code side}: neither the pipe at {@code pos} on that side,
	 * nor a pipe there on the side facing back. The run walkers ({@link Lines}, {@link Plumbing}) cross a joint only where it is open.
	 */
	public static boolean open(BlockGetter level, BlockPos pos, Direction side) {
		return !blind(level.getBlockState(pos), side) && !blind(level.getBlockState(pos.relative(side)), side.getOpposite());
	}

	/** The sides blinded, for a readout: "blind: east, north", or empty. */
	public static String blinds(BlockState state) {
		java.util.List<String> sides = new java.util.ArrayList<>();
		for (Direction side : Direction.values()) {
			if (blind(state, side)) {
				sides.add(side.getName());
			}
		}
		return sides.isEmpty() ? "" : "blind: " + String.join(", ", sides);
	}

	/** Pipes with flanges, that a blind can close: water, steel, slurry pipe and the air header (and the valves on them). */
	public boolean flanged() {
		return kind == Kind.WATER || kind == Kind.GAS || kind == Kind.SLURRY || kind == Kind.AIR_HEADER;
	}

	/**
	 * The pipe wrench on {@code side} of the pipe at {@code pos} (docs/wrench.md): a blind goes on a side that joins, or comes off one
	 * that has it. Pipe to pipe, both pieces change together (a spectacle blind between their flanges). Returns what was done.
	 */
	public static String toggleBlind(Level level, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof PipeBlock pipe)) {
			return "";
		}
		if (!pipe.flanged()) {
			return "Instrument tubing and network cable push-fit: there is no flange to blind";
		}
		BlockPos nextPos = pos.relative(side);
		BlockState next = level.getBlockState(nextPos);
		boolean pairs = next.getBlock() instanceof PipeBlock other && other.kind == pipe.kind;
		if (end(state, side) == End.BLIND) {
			level.setBlock(pos, pipe.armToward(state.setValue(ENDS.get(side), End.NONE), level, pos, side), Block.UPDATE_ALL);
			if (pairs && end(next, side.getOpposite()) == End.BLIND) {
				PipeBlock other = (PipeBlock) next.getBlock();
				level.setBlock(nextPos, other.armToward(next.setValue(ENDS.get(side.getOpposite()), End.NONE), level, nextPos, side.getOpposite()), Block.UPDATE_ALL);
			}
			return "Blind off: " + side.getName() + " is open again";
		}
		if (end(state, side) == End.NONE) {
			return "Nothing joins on the " + side.getName() + " side to blind";
		}
		level.setBlock(pos, state.setValue(ENDS.get(side), End.BLIND), Block.UPDATE_ALL);
		if (pairs) {
			level.setBlock(nextPos, level.getBlockState(nextPos).setValue(ENDS.get(side.getOpposite()), End.BLIND), Block.UPDATE_ALL);
		}
		return "Blind on: " + side.getName() + " is closed";
	}

	private final Kind kind;

	public PipeBlock(Properties properties, Kind kind) {
		super(properties);
		this.kind = kind;
		BlockState start = stateDefinition.any();
		for (Direction side : Direction.values()) {
			start = start.setValue(ENDS.get(side), End.NONE);
		}
		registerDefaultState(start);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		ENDS.values().forEach(builder::add);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return withArms(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
			@Nullable Orientation orientation, boolean movedByPiston) {
		BlockState updated = withArms(state, level, pos);
		if (updated != state) {
			level.setBlock(pos, updated, 2);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// set by a command or a blueprint (not from its item), its arms are found here; set them with a neighbour update, since vanilla
		// skips the one for this placement once the state has changed under it, and the older neighbours would never reach back
		BlockState updated = withArms(state, level, pos);
		if (updated != state) {
			level.setBlock(pos, updated, Block.UPDATE_ALL);
		}
	}

	@Override
	protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
			net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
		if (!stack.is(dev.wildcatter.WildcatterItems.POWER_METER)) {
			return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			String blinds = blinds(state);
			player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(readout(level, pos) + (blinds.isEmpty() ? "" : "; " + blinds)));
		}
		return net.minecraft.world.InteractionResult.SUCCESS;
	}

	/** What the Power Meter says of this pipe (a blind is added after it). */
	public String readout(Level level, BlockPos pos) {
		if (kind == Kind.NETWORK) {
			return "Network cable: " + dev.wildcatter.control.NetworkNet.plcs(level, java.util.List.of(pos)).size() + " PLC(s) with a COMM module on it";
		} else if (kind == Kind.AIR) {
			return String.format(java.util.Locale.ROOT, "Instrument air tubing: %.1f bar", dev.wildcatter.control.AirCompressorBlockEntity.pressureAt(level, pos));
		} else if (kind == Kind.AIR_HEADER) {
			return String.format(java.util.Locale.ROOT, "Air header (600 mm, about %.1f m3/s of blower air): %d lengths joined",
					dev.wildcatter.Tuning.AIR_HEADER_M3_S, Plumbing.network(level, java.util.List.of(pos), Kind.AIR_HEADER).size() + 1);
		} else if (kind == Kind.SLURRY) {
			Lines.Line line = Lines.line(level, pos);
			String assay = Slurry.describe(line);
			return String.format(java.util.Locale.ROOT, "Slurry pipe (600 mm, rated %.0f m3/s): ", dev.wildcatter.Tuning.SLURRY_PIPE_M3_S)
					+ line.pipes().size() + " lengths joined, " + line.run().describe() + (assay == null ? "" : " (" + assay + ")");
		} else if (kind == Kind.WATER) {
			return "Water pipe (2 in): " + (Plumbing.network(level, java.util.List.of(pos)).size() + 1) + " lengths joined, carrying fresh water from a pump";
		}
		Lines.Line line = Lines.line(level, pos);
		String assay = Slurry.describe(line);
		return "Steel pipe (4 in): " + line.pipes().size() + " lengths joined, " + line.run().describe() + (assay == null ? "" : " (" + assay + ")");
	}

	public Kind kind() {
		return kind;
	}

	/** False at a shut valve, where a run of pipe stops. */
	public static boolean conducts(net.minecraft.world.level.Level level, BlockPos pos) {
		return !(level.getBlockEntity(pos) instanceof dev.wildcatter.control.ValveBlockEntity valve) || valve.position() > 0.001;
	}

	/** True if this pipe joins {@code neighbour}, the block at {@code there} on its {@code side}: a pipe of its kind, or a machine's nozzle. */
	private boolean joins(BlockGetter level, BlockPos there, BlockState neighbour, Direction side) {
		Block block = neighbour.getBlock();
		if (block instanceof PipeBlock pipe) {
			return pipe.kind == kind;
		}
		if (block instanceof Nozzles nozzles) {   // real ports only (docs/ports.md)
			return nozzles.nozzleAt(level, there, neighbour, side.getOpposite(), kind);
		}
		if (block instanceof Joins other && other.joinsPipe(neighbour, kind)) {
			return true;
		}
		if (kind == Kind.AIR_HEADER) {
			return false;
		}
		if (kind == Kind.SLURRY && block instanceof DecantTowerBlock) {
			return true;
		}
		if (kind == Kind.NETWORK) {
			return block instanceof dev.wildcatter.control.PlcCabinetBlock || block instanceof dev.wildcatter.control.HmiPanelBlock || block instanceof dev.wildcatter.control.RemoteIoDropBlock;
		}
		if (kind == Kind.AIR) {
			return block instanceof dev.wildcatter.control.AirDryerBlock || block instanceof dev.wildcatter.control.ValveBlock v && v.type() != dev.wildcatter.control.ValveBlock.Type.MOTOR_OPERATED;
		}
		return kind == Kind.WATER
				? block instanceof DayTankBlock || block instanceof BoilerBlock || block instanceof SteamTurbineBlock || block instanceof PumpBlock || block instanceof TowerBasinBlock
						|| block instanceof RigPartBlock rig && rig.part() == RigPartBlock.Part.MUD_TANKS
						|| block instanceof SteamPlantPartBlock plant && plant.part() == SteamPlantPartBlock.Part.CONDENSER
						|| block instanceof PetrochemPartBlock furnace && furnace.part() == PetrochemPartBlock.Part.CRACKING_FURNACE
				: block instanceof GasWellheadBlock gas && neighbour.getValue(gas.piece()) == 0 || block instanceof OilWellheadBlock || block instanceof FireboxBlock
						|| block instanceof LeasePartBlock || block instanceof DisposalWellheadBlock
						|| block instanceof GasPlantPartBlock gasPlant && gasPlant.part() != GasPlantPartBlock.Part.REFRIGERATION_COMPRESSOR
						|| block instanceof RefineryPartBlock refinery && refinery.part() != RefineryPartBlock.Part.CRUDE_CHARGE_PUMP
						|| block instanceof TurbinePartBlock turbine && (turbine.part() == TurbinePartBlock.Part.GAS_TURBINE || turbine.part() == TurbinePartBlock.Part.AERO_TURBINE)
						|| block instanceof PetrochemPartBlock petrochem && petrochem.part() != PetrochemPartBlock.Part.PELLETIZER
						|| block instanceof GensetPartBlock part && (part.part() == GensetPartBlock.Part.FUEL_TANK || part.part() == GensetPartBlock.Part.GAS_ENGINE)
						|| block instanceof SteamPlantPartBlock burner && burner.part() == SteamPlantPartBlock.Part.BURNER;
	}

	/**
	 * An arm toward each pipe of its kind; toward a machine's nozzle a flanged one (tubing and network cable just plug in). A blinded
	 * side is left as it is: only the pipe wrench takes a blind off.
	 */
	private BlockState withArms(BlockState state, BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (state.getValue(ENDS.get(side)) != End.BLIND) {
				state = armToward(state, level, pos, side);
			}
		}
		return state;
	}

	/** The arm on {@code side} as the neighbour there makes it. */
	private BlockState armToward(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		BlockState there = level.getBlockState(pos.relative(side));
		End end = !joins(level, pos.relative(side), there, side) ? End.NONE : there.getBlock() instanceof PipeBlock || kind == Kind.NETWORK || kind == Kind.AIR ? End.PIPE : End.FLANGE;
		return state.setValue(ENDS.get(side), end);
	}

	/** Turned with a blueprint: each side's end (a blind with it) goes to the turned side. */
	@Override
	protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
		BlockState out = state;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			out = out.setValue(ENDS.get(rotation.rotate(side)), state.getValue(ENDS.get(side)));
		}
		return out;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int mask = 0;
		for (Direction side : Direction.values()) {
			if (state.getValue(ENDS.get(side)) != End.NONE) {
				mask |= 1 << side.ordinal();
			}
		}
		return (kind == Kind.SLURRY || kind == Kind.AIR_HEADER ? BIG_SHAPES : SHAPES)[mask];
	}
}
