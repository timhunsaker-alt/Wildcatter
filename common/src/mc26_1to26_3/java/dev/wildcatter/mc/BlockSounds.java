package dev.wildcatter.mc;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block sounds the mod uses. 26.4 moved them into a data registry ({@code BlockSoundSets}); before that they were
 * {@code SoundType}s. The type differs between lines, so shared code only passes these on or compares them.
 */
public final class BlockSounds {
	public static final SoundType ANVIL = SoundType.ANVIL;
	public static final SoundType AZALEA_LEAVES = SoundType.AZALEA_LEAVES;
	public static final SoundType BAMBOO_WOOD = SoundType.BAMBOO_WOOD;
	public static final SoundType BASALT = SoundType.BASALT;
	public static final SoundType CALCITE = SoundType.CALCITE;
	public static final SoundType CHAIN = SoundType.CHAIN;
	public static final SoundType CHERRY_LEAVES = SoundType.CHERRY_LEAVES;
	public static final SoundType CHERRY_WOOD = SoundType.CHERRY_WOOD;
	public static final SoundType COPPER = SoundType.COPPER;
	public static final SoundType COPPER_BULB = SoundType.COPPER_BULB;
	public static final SoundType COPPER_GRATE = SoundType.COPPER_GRATE;
	public static final SoundType CROP = SoundType.CROP;
	public static final SoundType DEEPSLATE = SoundType.DEEPSLATE;
	public static final SoundType DEEPSLATE_BRICKS = SoundType.DEEPSLATE_BRICKS;
	public static final SoundType DRIPSTONE_BLOCK = SoundType.DRIPSTONE_BLOCK;
	public static final SoundType GLASS = SoundType.GLASS;
	public static final SoundType GRASS = SoundType.GRASS;
	public static final SoundType GRAVEL = SoundType.GRAVEL;
	public static final SoundType IRON = SoundType.IRON;
	public static final SoundType METAL = SoundType.METAL;
	public static final SoundType MOSS_CARPET = SoundType.MOSS_CARPET;
	public static final SoundType MUD = SoundType.MUD;
	public static final SoundType MUD_BRICKS = SoundType.MUD_BRICKS;
	public static final SoundType NETHERITE_BLOCK = SoundType.NETHERITE_BLOCK;
	public static final SoundType NETHER_BRICKS = SoundType.NETHER_BRICKS;
	public static final SoundType NETHER_WOOD = SoundType.NETHER_WOOD;
	public static final SoundType POLISHED_DEEPSLATE = SoundType.POLISHED_DEEPSLATE;
	public static final SoundType SAND = SoundType.SAND;
	public static final SoundType SNOW = SoundType.SNOW;
	public static final SoundType STONE = SoundType.STONE;
	public static final SoundType TUFF = SoundType.TUFF;
	public static final SoundType TUFF_BRICKS = SoundType.TUFF_BRICKS;
	public static final SoundType WOOD = SoundType.WOOD;
	public static final SoundType WOOL = SoundType.WOOL;

	private BlockSounds() {
	}

	/** The state's sounds, to compare with the ones above. */
	public static SoundType of(BlockState state) {
		return state.getSoundType();
	}
}
