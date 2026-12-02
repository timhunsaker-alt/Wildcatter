package dev.wildcatter;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * The mod's own particles (docs/kinetics-and-sound.md). Vanilla's are about half a block across, too small to read over an 88 m
 * cooling tower, so the tower's plume has its own: a puff of steam metres across that rises, spreads and thins out
 * ({@code client/SteamPlumeParticle}). Client-side only; the server never sends it.
 */
public final class WildcatterParticles {
	public static final SimpleParticleType STEAM_PLUME = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Wildcatter.id("steam_plume"),
			new SimpleParticleType(true) {
			});

	/** A blowout's spray: drops of mud and oil thrown up off the rig floor by the gas, falling back round the rig. Sent by the server. */
	public static final SimpleParticleType BLOWOUT_SPRAY = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Wildcatter.id("blowout_spray"),
			new SimpleParticleType(true) {
			});

	/** The glare of a power arc (grounding clamps closed onto a live line): a few ticks of blue-white light. Sent by the server. */
	public static final SimpleParticleType ARC_FLASH = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Wildcatter.id("arc_flash"),
			new SimpleParticleType(true) {
			});

	/**
	 * A point of a shock's arc channel (safety/Shock): a small blue-white spark at full brightness, gone in two or three ticks. The
	 * server sends a jagged line of them from the conductor to the body.
	 */
	public static final SimpleParticleType ARC_CHANNEL = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Wildcatter.id("arc_channel"),
			new SimpleParticleType(true) {
			});

	private WildcatterParticles() {
	}

	/** Touch this class early so the particles are registered. */
	public static void register() {
	}
}
