package dev.wildcatter.neoforge.client;

import dev.wildcatter.WildcatterParticles;
import dev.wildcatter.client.ArcChannelParticle;
import dev.wildcatter.client.ArcFlashParticle;
import dev.wildcatter.client.BlowoutSprayParticle;
import dev.wildcatter.client.ReadoutOverlay;
import dev.wildcatter.client.SteamPlumeParticle;
import dev.wildcatter.client.WildcatterClient;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The client registrations that differ between Minecraft lines: 26.4 keeps block entity renderers in a client registry and particles too, and no longer
 * passes the frame's time to what draws on the screen.
 */
final class ClientLine {
	private ClientLine() {
	}

	static void init(IEventBus modBus) {
		modBus.addListener(RegisterEvent.class, event -> {
			if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)) {
				renderers(event);
			} else if (event.getRegistryKey().equals(ClientRegistries.PARTICLE_PROVIDER)) {
				particle(event, WildcatterParticles.STEAM_PLUME, SteamPlumeParticle.Provider::new);
				particle(event, WildcatterParticles.BLOWOUT_SPRAY, BlowoutSprayParticle.Provider::new);
				particle(event, WildcatterParticles.ARC_FLASH, ArcFlashParticle.Provider::new);
				particle(event, WildcatterParticles.ARC_CHANNEL, ArcChannelParticle.Provider::new);
			}
		});
		// a long readout wrapped onto several lines and held long enough to read (ReadoutOverlay); a short one is the game's own line
		modBus.addListener(RegisterHudLayersEvent.class, event -> event.wrapLayer(VanillaHudLayers.OVERLAY_MESSAGE,
				old -> graphics -> ReadoutOverlay.draw(graphics, () -> old.render(graphics))));
	}

	/** A renderer's name in the client registry is its block entity type's. */
	private static void renderers(RegisterEvent event) {
		WildcatterClient.renderers(new WildcatterClient.RendererSink() {
			@Override
			public <T extends BlockEntity, S extends BlockEntityRenderState> void accept(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
				event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), () -> provider);
			}
		});
	}

	/** A particle provider's name in the client registry is its particle type's. */
	private static <O extends ParticleOptions> void particle(RegisterEvent event, ParticleType<O> type, ParticleResources.SpriteParticleRegistration<O> provider) {
		event.register(ClientRegistries.PARTICLE_PROVIDER, BuiltInRegistries.PARTICLE_TYPE.getKey(type),
				() -> ParticleResources.instantiateSpriteParticleRegistration(type, provider));
	}
}
