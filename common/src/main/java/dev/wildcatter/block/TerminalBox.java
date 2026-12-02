package dev.wildcatter.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A machine whose cables land on one face, at its terminal box (docs/ports.md). {@code client/TerminalRenderer} draws a conduit from
 * that face of the cell to the box.
 */
public interface TerminalBox {
	/** The face of the cell the box's conduit comes out on (where a wire or cable lands). */
	Direction terminalFace(BlockState state);

	/** The box's centre in its cell, 0 to 1 on each axis, turned the way the machine faces. */
	Vec3 terminalBox(BlockState state);

	/** A point drawn facing north (tools/models) at {@code x, y, z}, turned to {@code facing} about the cell's vertical centre line. */
	static Vec3 turned(double x, double y, double z, Direction facing) {
		return switch (facing) {
			case EAST -> new Vec3(1 - z, y, x);
			case SOUTH -> new Vec3(1 - x, y, 1 - z);
			case WEST -> new Vec3(z, y, 1 - x);
			default -> new Vec3(x, y, z);
		};
	}
}
