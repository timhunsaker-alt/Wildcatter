package dev.wildcatter.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A big part's block entity that names its own nozzles (docs/ports.md): {@code side} of {@code cell} takes a pipe of {@code kind}. */
public interface PipePorts {
	boolean pipePort(BlockPos cell, Direction side, PipeBlock.Kind kind);
}
