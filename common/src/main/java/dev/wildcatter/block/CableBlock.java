package dev.wildcatter.block;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A thin wire that carries one conductor (A, B, C, N or G). The block you place starts as red (A) or black (N), and a right-click
 * with an empty hand steps it through the others; the coloured band shows which. A circuit needs its conductors running out
 * to the load and back. Grows an arm toward every neighbour with a terminal of the same conductor and voltage.
 *
 * Bare wire is cheap and live to the touch. Wool-wrapped wire is safe until the wool wears through (WEAR 3),
 * and then it is bare wire again.
 */
public class CableBlock extends BaseEntityBlock {
	/** 0 fresh, up to 3 worn out. Only wool-insulated wire ever leaves 0. */
	public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 3);
	/** Which conductor this piece of wire carries. */
	public static final EnumProperty<Conductor> CONDUCTOR = EnumProperty.create("conductor", Conductor.class);

	private final Voltage voltage;
	private final boolean wool;

	private final boolean plastic;

	public CableBlock(Properties properties, Voltage voltage, Conductor conductor, boolean wool) {
		this(properties, voltage, conductor, wool, false);
	}

	/** Plastic insulation never wears out, at any voltage. */
	public CableBlock(Properties properties, Voltage voltage, Conductor conductor, boolean wool, boolean plastic) {
		super(properties);
		this.plastic = plastic;
		this.voltage = voltage;
		this.wool = wool;
		BlockState start = WireShape.noArms(stateDefinition.any()).setValue(CONDUCTOR, conductor).setValue(WireShape.GAUGE, dev.wildcatter.energy.ConductorSize.Gauge.SMALL);
		registerDefaultState(start.hasProperty(WEAR) ? start.setValue(WEAR, 0) : start);
	}

	/** Wool-wrapped wire: the one kind that wears, so the one kind with a {@link #WEAR} property. */
	public static class Wool extends CableBlock {
		public Wool(Properties properties, Voltage voltage, Conductor conductor) {
			super(properties, voltage, conductor, true);
		}
	}

	public Voltage voltage() {
		return voltage;
	}

	/** The conductor of a placed piece of wire. */
	public static Conductor conductorOf(BlockState state) {
		return state.getValue(CONDUCTOR);
	}

	public boolean plastic() {
		return plastic;
	}

	/**
	 * The wire's name with its colour in the world's standard, "Plastic Wire, black (LV)" or "Plastic Wire, brown (LV)" (DECIDED T5 (c)):
	 * the lang text has a gap for it. The colour is that of the conductor the wire is placed as, as on its item and the one it drops: a
	 * block's name is asked without its state, so a wire stepped to another conductor says which in its readout, not here.
	 */
	@Override
	public net.minecraft.network.chat.MutableComponent getName() {
		return Component.translatable(getDescriptionId(), ConductorColours.name(conductorOf(defaultBlockState())));
	}

	public boolean wool() {
		return wool;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		WireShape.ARMS.values().forEach(builder::add);
		builder.add(CONDUCTOR, WireShape.GAUGE, WireShape.COLOURS);   // COLOURS: the band in the world's standard (DECIDED T5 (c))
		if (this instanceof Wool) {   // only wool wears: bare and plastic wire keep their state count down
			builder.add(WEAR);
		}
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		dev.wildcatter.energy.ConductorSize size = dev.wildcatter.item.ConductorItem.size(context.getItemInHand(), voltage, dev.wildcatter.energy.ConductorSize.Kind.WIRE);
		return withArms(WireShape.colours(defaultBlockState().setValue(WireShape.GAUGE, size.gauge())), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
			@Nullable Orientation orientation, boolean movedByPiston) {
		BlockState updated = withArms(state, level, pos);
		if (updated != state) {
			level.setBlock(pos, updated, 2);
		}
		CircuitManager.markDirty(level);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// set by a command or a blueprint (not from its item), its arms are found here; set them with a neighbour update, since vanilla
		// skips the one for this placement once the state has changed under it, and the older neighbours would never reach back
		BlockState updated = withArms(level.isClientSide() ? state : WireShape.colours(state), level, pos);
		if (updated != state) {
			level.setBlock(pos, updated, Block.UPDATE_ALL);
		}
		CircuitManager.markDirty(level);
	}

	BlockState withArms(BlockState state, BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			boolean joins = !Leads.liftedAt(level, pos, side) && CircuitPart.portAt(level, pos.relative(side), side.getOpposite(), state.getValue(CONDUCTOR), voltage);
			state = state.setValue(WireShape.ARMS.get(side), joins);
		}
		return state;
	}

	/** Right-click with an empty hand: the wire carries the next conductor. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			Conductor next = state.getValue(CONDUCTOR).next();
			BlockState changed = withArms(state.setValue(CONDUCTOR, next), level, pos);
			level.setBlock(pos, changed, 3);
			CircuitManager.markDirty(level);
			player.sendOverlayMessage(Component.literal(next.label() + " (" + ConductorColours.name(next) + " band)"));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return WireShape.of(state);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WireBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, WildcatterBlocks.WIRE_ENTITY, WireBlockEntity::tick);
	}
	/** A broken conductor drops with its size (the size lives in the block entity, not the block state). */
	@Override
	protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
		java.util.List<net.minecraft.world.item.ItemStack> drops = super.getDrops(state, params);
		net.minecraft.world.level.block.entity.BlockEntity be = params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
		dev.wildcatter.energy.ConductorSize size = be instanceof WireBlockEntity wire ? wire.size() : be instanceof MultiCableBlockEntity cable ? cable.size() : null;
		if (size != null) {
			for (net.minecraft.world.item.ItemStack drop : drops) {
				if (drop.is(asItem())) {
					drop.set(dev.wildcatter.WildcatterComponents.CONDUCTOR_SIZE, size);
				}
			}
		}
		return drops;
	}
}
