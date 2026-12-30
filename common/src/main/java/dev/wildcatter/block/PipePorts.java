package dev.wildcatter.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A big part's block entity that names its own nozzles (docs/ports.md): {@code side} of {@code cell} takes a pipe of {@code kind}. */
public interface PipePorts {
	boolean pipePort(BlockPos cell, Direction side, PipeBlock.Kind kind);

	/**
	 * A part that still takes any pipe on any face, found by adjacency or on every side, until Phase 25c proposes its nozzles
	 * (docs/phase25-real-nozzles.md, items 4 and 5). Its block keeps it as it was: every face flows, none draws an arm.
	 */
	interface AnyFace {
	}

	/** A big part's arm check: its main cell's block entity says whether {@code face} of the cell at {@code pos} is one of its nozzles. */
	static boolean at(BlockGetter level, BlockPos pos, BlockState state, Direction face, PipeBlock.Kind kind) {
		BlockEntity main = level.getBlockEntity(dev.wildcatter.multiblock.BigParts.main(pos, state));
		return main instanceof PipePorts ports ? ports.pipePort(pos, face, kind)
				: main instanceof PlantUnitBlockEntity unit && unit.pipePort(pos, face, kind);
	}

	/**
	 * Phase 25a (docs/phase25-real-nozzles.md): what a later plant's part still takes on any face, as before real ports, with no arm
	 * drawn. Pump water reaches a part that uses it ({@link WaterUser}) on any face of any cell, exactly as before: DECIDED A (a)
	 * gives each one water nozzle in Phase 25b, from a face table still to be approved. A part marked {@link AnyFace} keeps every
	 * kind on every face until 25c.
	 */
	static boolean anyFace(BlockGetter level, BlockPos pos, BlockState state, PipeBlock.Kind kind) {
		BlockEntity main = level.getBlockEntity(dev.wildcatter.multiblock.BigParts.main(pos, state));
		return kind == PipeBlock.Kind.WATER && main instanceof WaterUser || main instanceof AnyFace;
	}

	/**
	 * Its readout with its pipe ports named (docs/ports.md), as the machines of Phase 24a name theirs: the main cell's readout, then
	 * "; ports: ..." for a process part.
	 */
	static net.minecraft.network.chat.Component named(@org.jspecify.annotations.Nullable BlockEntity main, net.minecraft.network.chat.Component readout) {
		String ports = main instanceof PlantUnitBlockEntity unit ? unit.portNames() : main instanceof AnyFace ? "pipes: any face" : "";
		if (main instanceof WaterUser && !(main instanceof PlantUnitBlockEntity)) {
			ports = "pump water: any face";
		}
		return ports.isEmpty() ? readout : net.minecraft.network.chat.Component.literal(readout.getString() + "; " + ports);
	}
}
