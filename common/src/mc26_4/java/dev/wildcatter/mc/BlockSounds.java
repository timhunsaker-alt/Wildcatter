package dev.wildcatter.mc;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The block sounds the mod uses. 26.4 moved them into a data registry ({@code BlockSoundSets}); before that they were
 * {@code SoundType}s. The type differs between lines, so shared code only passes these on or compares them.
 */
public final class BlockSounds {
	public static final ResourceKey<BlockSoundSet> ANVIL = BlockSoundSets.ANVIL;
	public static final ResourceKey<BlockSoundSet> AZALEA_LEAVES = BlockSoundSets.AZALEA_LEAVES;
	public static final ResourceKey<BlockSoundSet> BAMBOO_WOOD = BlockSoundSets.BAMBOO_WOOD;
	public static final ResourceKey<BlockSoundSet> BASALT = BlockSoundSets.BASALT;
	public static final ResourceKey<BlockSoundSet> CALCITE = BlockSoundSets.CALCITE;
	public static final ResourceKey<BlockSoundSet> CHAIN = BlockSoundSets.CHAIN;
	public static final ResourceKey<BlockSoundSet> CHERRY_LEAVES = BlockSoundSets.CHERRY_LEAVES;
	public static final ResourceKey<BlockSoundSet> CHERRY_WOOD = BlockSoundSets.CHERRY_WOOD;
	public static final ResourceKey<BlockSoundSet> COPPER = BlockSoundSets.COPPER;
	public static final ResourceKey<BlockSoundSet> COPPER_BULB = BlockSoundSets.COPPER_BULB;
	public static final ResourceKey<BlockSoundSet> COPPER_GRATE = BlockSoundSets.COPPER_GRATE;
	public static final ResourceKey<BlockSoundSet> CROP = BlockSoundSets.CROP;
	public static final ResourceKey<BlockSoundSet> DEEPSLATE = BlockSoundSets.DEEPSLATE;
	public static final ResourceKey<BlockSoundSet> DEEPSLATE_BRICKS = BlockSoundSets.DEEPSLATE_BRICKS;
	public static final ResourceKey<BlockSoundSet> DRIPSTONE_BLOCK = BlockSoundSets.DRIPSTONE_BLOCK;
	public static final ResourceKey<BlockSoundSet> GLASS = BlockSoundSets.GLASS;
	public static final ResourceKey<BlockSoundSet> GRASS = BlockSoundSets.GRASS;
	public static final ResourceKey<BlockSoundSet> GRAVEL = BlockSoundSets.GRAVEL;
	public static final ResourceKey<BlockSoundSet> IRON = BlockSoundSets.IRON;
	public static final ResourceKey<BlockSoundSet> METAL = BlockSoundSets.METAL;
	public static final ResourceKey<BlockSoundSet> MOSS_CARPET = BlockSoundSets.MOSS_CARPET;
	public static final ResourceKey<BlockSoundSet> MUD = BlockSoundSets.MUD;
	public static final ResourceKey<BlockSoundSet> MUD_BRICKS = BlockSoundSets.MUD_BRICKS;
	public static final ResourceKey<BlockSoundSet> NETHERITE_BLOCK = BlockSoundSets.NETHERITE_BLOCK;
	public static final ResourceKey<BlockSoundSet> NETHER_BRICKS = BlockSoundSets.NETHER_BRICKS;
	public static final ResourceKey<BlockSoundSet> NETHER_WOOD = BlockSoundSets.NETHER_WOOD;
	public static final ResourceKey<BlockSoundSet> POLISHED_DEEPSLATE = BlockSoundSets.POLISHED_DEEPSLATE;
	public static final ResourceKey<BlockSoundSet> SAND = BlockSoundSets.SAND;
	public static final ResourceKey<BlockSoundSet> SNOW = BlockSoundSets.SNOW;
	public static final ResourceKey<BlockSoundSet> STONE = BlockSoundSets.STONE;
	public static final ResourceKey<BlockSoundSet> TUFF = BlockSoundSets.TUFF;
	public static final ResourceKey<BlockSoundSet> TUFF_BRICKS = BlockSoundSets.TUFF_BRICKS;
	public static final ResourceKey<BlockSoundSet> WOOD = BlockSoundSets.WOOD;
	public static final ResourceKey<BlockSoundSet> WOOL = BlockSoundSets.WOOL;

	private BlockSounds() {
	}

	/** The state's sounds, to compare with the ones above; null when the block names none of its own. */
	public static @Nullable ResourceKey<BlockSoundSet> of(BlockState state) {
		return state.getSounds().orElse(null);
	}
}
