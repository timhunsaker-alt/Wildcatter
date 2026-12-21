package dev.wildcatter.mc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block entity that sends a tag of its own to clients: subclasses override {@link #updateTag}. The game's own method,
 * {@code getUpdateTag}, takes a {@code HolderLookup.Provider} up to 26.3 and a {@code HolderGetter.Provider} from 26.4.
 */
public abstract class McBlockEntity extends BlockEntity {
	protected McBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return updateTag(registries instanceof HolderLookup.Provider lookup ? lookup : level.registryAccess());
	}

	/** What a client is told when it loads the chunk or the block entity changes; nothing by default, as the game's. */
	protected CompoundTag updateTag(HolderLookup.Provider registries) {
		return new CompoundTag();
	}
}
