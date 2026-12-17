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
 * One part of the fuel plant at true size (docs/multiblocks/fuel.md): the line from the UF6 autoclave to the assembly fixture, each
 * against the next; and the helium recovery unit that stands at the gas plant (gas-plant.md) and fills the welder's cylinders.
 */
public class FuelPartBlock extends BigPartBlock implements net.minecraft.world.WorldlyContainerHolder, PipeBlock.Nozzles {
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
		UF6_AUTOCLAVE("uf6_autoclave", Footprint.box(3, 3, 4, 0, 0)),
		IDR_KILN("idr_kiln", Footprint.box(3, 4, 10, 0, 0)),
		GRANULATOR("granulator", Footprint.box(3, 4, 4, 0, 0)),
		PELLET_PRESS("pellet_press", Footprint.box(3, 3, 4, 0, 0)),
		SINTERING_FURNACE("sintering_furnace", Footprint.box(3, 3, 12, 0, 0)),
		PELLET_GRINDER("pellet_grinder", Footprint.box(3, 3, 4, 0, 0)),
		ROD_LOADER("rod_loader", Footprint.box(3, 3, 10, 0, 0)),
		ROD_WELDER("rod_welder", Footprint.box(3, 3, 6, 0, 0)),
		ASSEMBLY_FIXTURE("assembly_fixture", Footprint.box(3, 6, 10, 0, 0)),
		HELIUM_RECOVERY_UNIT("helium_recovery_unit", Footprint.box(3, 6, 4, 0, 0)),
		// 19c1 (docs/multiblocks/fuel-fabrication-extensions.md)
		PELLET_INSPECTION("pellet_inspection", Footprint.box(2, 3, 4, 0, 0)),
		ROD_INSPECTION("rod_inspection", Footprint.box(3, 3, 10, 0, 0)),
		SCRAP_OXIDIZER("scrap_oxidizer", Footprint.box(2, 3, 4, 0, 0)),
		// 19c2
		HF_RECOVERY_CONDENSER("hf_recovery_condenser", Footprint.box(2, 6, 2, 0, 0)),
		IFBA_COATER("ifba_coater", Footprint.box(3, 3, 6, 0, 0));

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

	public FuelPartBlock(Properties properties, Part part) {
		super(properties, part.footprint, part.id);
		this.part = part;
	}

	public Part part() {
		return part;
	}

	@Override
	protected BlockEntity createMain(BlockPos pos, BlockState state) {
		return switch (part) {
			case ROD_WELDER -> new RodWelderBlockEntity(pos, state);
			case ASSEMBLY_FIXTURE -> new AssemblyFixtureBlockEntity(pos, state);
			case HELIUM_RECOVERY_UNIT -> new HeliumRecoveryBlockEntity(pos, state);
			case PELLET_INSPECTION -> new PelletInspectionBlockEntity(pos, state);
			case ROD_INSPECTION -> new RodInspectionBlockEntity(pos, state);
			case SCRAP_OXIDIZER -> new ScrapOxidizerBlockEntity(pos, state);
			case HF_RECOVERY_CONDENSER -> new HfRecoveryCondenserBlockEntity(pos, state);
			case IFBA_COATER -> new IfbaCoaterBlockEntity(pos, state);
			default -> new FuelLineBlockEntity(pos, state);
		};
	}

	private BlockEntityType<? extends UnitMotorBlockEntity> type() {
		return switch (part) {
			case ROD_WELDER -> WildcatterBlocks.ROD_WELDER_ENTITY;
			case ASSEMBLY_FIXTURE -> WildcatterBlocks.ASSEMBLY_FIXTURE_ENTITY;
			case HELIUM_RECOVERY_UNIT -> WildcatterBlocks.HELIUM_RECOVERY_ENTITY;
			case PELLET_INSPECTION -> WildcatterBlocks.PELLET_INSPECTION_ENTITY;
			case ROD_INSPECTION -> WildcatterBlocks.ROD_INSPECTION_ENTITY;
			case SCRAP_OXIDIZER -> WildcatterBlocks.SCRAP_OXIDIZER_ENTITY;
			case HF_RECOVERY_CONDENSER -> WildcatterBlocks.HF_RECOVERY_CONDENSER_ENTITY;
			case IFBA_COATER -> WildcatterBlocks.IFBA_COATER_ENTITY;
			default -> WildcatterBlocks.FUEL_LINE_ENTITY;
		};
	}

	@Override
	@SuppressWarnings("unchecked")
	protected <T extends BlockEntity> BlockEntityTicker<T> mainTicker(Level level, BlockState state, BlockEntityType<T> type) {
		BlockEntityType<UnitMotorBlockEntity> mine = (BlockEntityType<UnitMotorBlockEntity>) type();
		if (level.isClientSide()) {
			return createTickerHelper(type, mine, (l, p, s, e) -> dev.wildcatter.kinetic.RunningSound.clientTick(e));
		}
		return createTickerHelper(type, mine, UnitMotorBlockEntity::tick);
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
		if (player.isShiftKeyDown() && entity instanceof FuelLineBlockEntity loader && loader.kind().equals("rod_loader")) {
			player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(loader.nextIfba()));   // 19c2
			return InteractionResult.SUCCESS;
		}
		if (entity instanceof AssemblyFixtureBlockEntity fixture && fixture.finished() > 0) {
			fixture.giveAll(player);
			return InteractionResult.SUCCESS;
		}
		if (entity instanceof dev.wildcatter.energy.Inspectable machine) {
			boolean shocked = entity instanceof UnitMotorBlockEntity motor && Shock.touch((ServerLevel) level, pos, player, motor.motor().voltage(), motor.isLive());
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
