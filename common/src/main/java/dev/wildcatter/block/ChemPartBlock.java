package dev.wildcatter.block;

import dev.wildcatter.item.PowerMeterItem;
import dev.wildcatter.multiblock.Footprint;
import dev.wildcatter.safety.Shock;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
 * One part of Phase 20 at true size (docs/multiblocks/chlor-alkali-plant.md, titanium-pigment.md, lithium.md): the chlor-alkali plant,
 * the titanium pigment plant and the lithium hydroxide plant. Joined by steel pipe, or by touching where the spec says so.
 */
public class ChemPartBlock extends BigPartBlock implements net.minecraft.world.WorldlyContainerHolder, PipeBlock.Nozzles {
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
		// 20a, the chlor-alkali plant
		BRINE_SATURATOR("brine_saturator", Footprint.box(4, 5, 4, 0, 0), BrineSaturatorBlockEntity::new),
		BRINE_TREATMENT("brine_treatment", Footprint.box(4, 6, 8, 0, 0), BrineTreatmentBlockEntity::new),
		MEMBRANE_CELL_ROOM("membrane_cell_room", Footprint.box(6, 4, 16, 0, 0), MembraneCellRoomBlockEntity::new),
		CHLORINE_TRAIN("chlorine_train", Footprint.box(4, 6, 10, 0, 0), ChlorineTrainBlockEntity::new),
		CAUSTIC_EVAPORATOR("caustic_evaporator", Footprint.box(3, 10, 3, 0, 0), CausticEvaporatorBlockEntity::new),
		HCL_SYNTHESIS_UNIT("hcl_synthesis_unit", Footprint.box(2, 8, 2, 0, 0), HclSynthesisBlockEntity::new),
		// 20b, the titanium pigment plant
		TI_CHLORINATOR("ti_chlorinator", Footprint.box(4, 12, 4, 0, 0), TiChlorinatorBlockEntity::new),
		TICL4_PURIFICATION("ticl4_purification", Footprint.box(3, 12, 3, 0, 0), TiCl4PurificationBlockEntity::new),
		TICL4_OXIDISER("ticl4_oxidiser", Footprint.box(3, 4, 10, 0, 0), TiCl4OxidiserBlockEntity::new),
		VPSA_OXYGEN("vpsa_oxygen", Footprint.box(3, 4, 6, 0, 0), VpsaOxygenBlockEntity::new),
		PIGMENT_FINISHING("pigment_finishing", Footprint.box(4, 5, 10, 0, 0), PigmentFinishingBlockEntity::new),
		// 20c, lithium hydroxide
		DECREPITATION_KILN("decrepitation_kiln", Footprint.box(3, 4, 12, 0, 0), DecrepitationKilnBlockEntity::new),
		ACID_ROAST_KILN("acid_roast_kiln", Footprint.box(3, 3, 8, 0, 0), AcidRoastKilnBlockEntity::new),
		LITHIUM_LEACH("lithium_leach", Footprint.box(4, 5, 6, 0, 0), LithiumLeachBlockEntity::new),
		LIOH_CRYSTALLIZER("lioh_crystallizer", Footprint.box(3, 10, 4, 0, 0), LiohCrystallizerBlockEntity::new),
		LITHIUM_CARBONATOR("lithium_carbonator", Footprint.box(2, 4, 3, 0, 0), LithiumCarbonatorBlockEntity::new),
		// 22a, the LFP cell plant (docs/multiblocks/grid-batteries.md)
		GRAPHITE_LINE("graphite_line", Footprint.box(3, 6, 6, 0, 0), GraphiteLineBlockEntity::new),
		GRAPHITE_FURNACE("graphite_furnace", Footprint.box(4, 5, 8, 0, 0), GraphiteFurnaceBlockEntity::new),
		LFP_KILN("lfp_kiln", Footprint.box(3, 4, 12, 0, 0), LfpKilnBlockEntity::new),
		CELL_LINE("cell_line", Footprint.box(4, 5, 16, 0, 0), CellLineBlockEntity::new);

		private final String id;
		private final Footprint footprint;
		private final BiFunction<BlockPos, BlockState, BlockEntity> make;

		Part(String id, Footprint footprint, BiFunction<BlockPos, BlockState, BlockEntity> make) {
			this.id = id;
			this.footprint = footprint;
			this.make = make;
		}

		public String id() {
			return id;
		}
	}

	private final Part part;

	public ChemPartBlock(Properties properties, Part part) {
		super(properties, part.footprint, part.id);
		this.part = part;
	}

	public Part part() {
		return part;
	}

	@Override
	protected BlockEntity createMain(BlockPos pos, BlockState state) {
		return part.make.apply(pos, state);
	}

	@Override
	protected <T extends BlockEntity> BlockEntityTicker<T> mainTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return (l, p, s, e) -> {
				if (e instanceof UnitMotorBlockEntity motor) {
					dev.wildcatter.kinetic.RunningSound.clientTick(motor);
				}
			};
		}
		return (l, p, s, e) -> {
			if (e instanceof UnitMotorBlockEntity motor) {
				UnitMotorBlockEntity.tick(l, p, s, motor);
			} else if (e instanceof MembraneCellRoomBlockEntity room) {
				MembraneCellRoomBlockEntity.tick(l, p, s, room);
			} else if (e instanceof ProcessPartBlockEntity process) {
				ProcessPartBlockEntity.tick(l, p, s, process);
			}
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, main(pos, state), player);
		if (read != null) {
			return read;
		}
		// what a hopper on top would put in, clicked in by hand
		if (level.getBlockEntity(main(pos, state)) instanceof HopperFed fed && fed.takes(stack)) {
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			for (int slot = 0; slot < fed.slots().size(); slot++) {
				if (!fed.canPlaceItem(slot, stack)) {
					continue;
				}
				ItemStack held = fed.slots().get(slot);
				if (held.isEmpty() || (ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize())) {
					if (held.isEmpty()) {
						fed.slots().set(slot, stack.copyWithCount(1));
					} else {
						held.grow(1);
					}
					stack.consume(1, player);
					fed.setChanged();
					player.sendOverlayMessage(Component.literal("Loaded: " + fed.slots().get(slot).getCount() + " in its bin"));
				}
				break;
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockEntity entity = level.getBlockEntity(main(pos, state));
		if (player.isShiftKeyDown() && entity instanceof SneakAction action) {
			player.sendOverlayMessage(Component.literal(action.sneakClick()));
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

	/** A hopper on top of the part works its main cell's bin. */
	@Override
	public net.minecraft.world.WorldlyContainer getContainer(BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
		return level instanceof Level l && l.getBlockEntity(main(pos, state)) instanceof HopperFed fed ? fed : null;
	}

	/** A part a sneak-click works (the cell room's membranes, a crystallizer's switch); returns what to tell the player. */
	public interface SneakAction {
		String sneakClick();
	}
}
