package dev.wildcatter.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A big part's block entity that names its own nozzles (docs/ports.md): {@code side} of {@code cell} takes a pipe of {@code kind}. */
public interface PipePorts {
	boolean pipePort(BlockPos cell, Direction side, PipeBlock.Kind kind);

	/** A big part's arm check: its main cell's block entity says whether {@code face} of the cell at {@code pos} is one of its nozzles. */
	static boolean at(net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Direction face,
			PipeBlock.Kind kind) {
		net.minecraft.world.level.block.entity.BlockEntity main = level.getBlockEntity(dev.wildcatter.multiblock.BigParts.main(pos, state));
		return main instanceof PipePorts ports ? ports.pipePort(pos, face, kind)
				: main instanceof PlantUnitBlockEntity unit && unit.pipePort(pos, face, kind);
	}
}
