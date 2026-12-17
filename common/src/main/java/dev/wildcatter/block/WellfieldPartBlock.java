package dev.wildcatter.block;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.item.PowerMeterItem;
import dev.wildcatter.multiblock.Footprint;
import dev.wildcatter.safety.Shock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A surface part of an ISR wellfield at true size (docs/multiblocks/isr-wellfield.md): the header house with the oxygen generator
 * against it, and the IX columns, on steel pipe. 16d1 (docs/multiblocks/isr-operations.md) adds the CO2 liquefier against a lime kiln and
 * the CO2 storage tank against the header house.
 */
public class WellfieldPartBlock extends BigPartBlock implements net.minecraft.world.WorldlyContainerHolder, PipeBlock.Nozzles {
	/**
	 * Real ports (docs/ports.md, Phase 25a): each part's own outlets and the inlet faces its block entity draws on, as it names them
	 * ({@link PipePorts#at}); no other face takes a pipe or draws an arm.
	 */
	@Override
	public boolean nozzleAt(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
			net.minecraft.core.Direction face, PipeBlock.Kind kind) {
		return PipePorts.at(level, pos, state, face, kind);
	}

	/**
	 * Pump water as before real ports, until Phase 25b: a part that uses it takes it on any face of any cell, with no arm drawn
	 * (DECIDED A (a) gives it one water nozzle in 25b); a part found by adjacency keeps any face until 25c ({@link PipePorts#anyFace}).
	 */
	@Override
	public boolean anyFace(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
			PipeBlock.Kind kind) {
		return PipePorts.anyFace(level, pos, state, kind);
	}

	public enum Part {
		HEADER_HOUSE("header_house", Footprint.box(4, 4, 10, 0, 0)),
		OXYGEN_GENERATOR("oxygen_generator", Footprint.box(3, 3, 6, 0, 0)),
		IX_COLUMNS("ix_columns", Footprint.box(8, 6, 4, 0, 0)),
		CO2_LIQUEFIER("co2_liquefier", Footprint.box(3, 4, 6, 0, 0)),
		CO2_STORAGE_TANK("co2_storage_tank", Footprint.box(3, 3, 8, 0, 0)),
		RO_UNIT("ro_unit", Footprint.box(3, 3, 8, 0, 0));

		private final String id;
		private final Footprint footprint;

		Part(String id, Footprint footprint) {
			this.id = id;
			this.footprint = footprint;
		}

		public String id() {
			return id;
		}
	}

	private final Part part;

	public WellfieldPartBlock(Properties properties, Part part) {
		super(properties, part.footprint, part.id);
		this.part = part;
	}

	public Part part() {
		return part;
	}

	@Override
	protected BlockEntity createMain(BlockPos pos, BlockState state) {
		return switch (part) {
			case HEADER_HOUSE -> new HeaderHouseBlockEntity(pos, state);
			case OXYGEN_GENERATOR -> new OxygenGeneratorBlockEntity(pos, state);
			case IX_COLUMNS -> new IxColumnsBlockEntity(pos, state);
			case CO2_LIQUEFIER -> new Co2LiquefierBlockEntity(pos, state);
			case CO2_STORAGE_TANK -> new Co2StorageTankBlockEntity(pos, state);
			case RO_UNIT -> new RoUnitBlockEntity(pos, state);
		};
	}

	@Override
	protected <T extends BlockEntity> BlockEntityTicker<T> mainTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return part == Part.OXYGEN_GENERATOR ? createTickerHelper(type, WildcatterBlocks.OXYGEN_GENERATOR_ENTITY, (l, p, s, e) -> dev.wildcatter.kinetic.RunningSound.clientTick(e))
					: part == Part.CO2_LIQUEFIER ? createTickerHelper(type, WildcatterBlocks.CO2_LIQUEFIER_ENTITY, (l, p, s, e) -> dev.wildcatter.kinetic.RunningSound.clientTick(e))
					: part == Part.RO_UNIT ? createTickerHelper(type, WildcatterBlocks.RO_UNIT_ENTITY, (l, p, s, e) -> dev.wildcatter.kinetic.RunningSound.clientTick(e)) : null;
		}
		return switch (part) {
			case HEADER_HOUSE -> createTickerHelper(type, WildcatterBlocks.HEADER_HOUSE_ENTITY, HeaderHouseBlockEntity::tick);
			case OXYGEN_GENERATOR -> createTickerHelper(type, WildcatterBlocks.OXYGEN_GENERATOR_ENTITY, UnitMotorBlockEntity::tick);
			case IX_COLUMNS -> createTickerHelper(type, WildcatterBlocks.IX_COLUMNS_ENTITY, IxColumnsBlockEntity::tick);
			case CO2_LIQUEFIER -> createTickerHelper(type, WildcatterBlocks.CO2_LIQUEFIER_ENTITY, UnitMotorBlockEntity::tick);
			case CO2_STORAGE_TANK -> createTickerHelper(type, WildcatterBlocks.CO2_STORAGE_TANK_ENTITY, Co2StorageTankBlockEntity::tick);
			case RO_UNIT -> createTickerHelper(type, WildcatterBlocks.RO_UNIT_ENTITY, UnitMotorBlockEntity::tick);
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, main(pos, state), player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockEntity entity = level.getBlockEntity(main(pos, state));
		if (entity instanceof HeaderHouseBlockEntity house && player.isShiftKeyDown()) {   // 16d2: restoration
			player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(house.nextMode()));
			return InteractionResult.SUCCESS;
		}
		if (entity instanceof IxColumnsBlockEntity ix && player.isShiftKeyDown()) {   // 16d1: SATELLITE or ELUTION
			player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("IX columns: " + ix.toggleSatellite()));
			return InteractionResult.SUCCESS;
		}
		if (entity instanceof dev.wildcatter.energy.Inspectable machine) {
			boolean shocked = entity instanceof UnitMotorBlockEntity motor && Shock.touch((ServerLevel) level, pos, player, motor.motor().voltage(), motor.isLive())
					|| entity instanceof GasCompressorBlockEntity c && Shock.touch((ServerLevel) level, pos, player, c.motor().voltage(), c.isLive());
			if (!shocked) {
				player.sendOverlayMessage(PipePorts.named((BlockEntity) machine, machine.inspect()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** A hopper on top of the part, or under it, works its main cell's bins. */
	@Override
	public net.minecraft.world.WorldlyContainer getContainer(BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
		return level instanceof Level l && l.getBlockEntity(main(pos, state)) instanceof HopperFed fed ? fed : null;
	}
}
