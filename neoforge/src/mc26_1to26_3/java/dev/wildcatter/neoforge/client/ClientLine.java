package dev.wildcatter.neoforge.client;

import dev.wildcatter.WildcatterParticles;
import dev.wildcatter.client.ArcChannelParticle;
import dev.wildcatter.client.ArcFlashParticle;
import dev.wildcatter.client.BlowoutSprayParticle;
import dev.wildcatter.client.ReadoutOverlay;
import dev.wildcatter.client.SteamPlumeParticle;
import dev.wildcatter.client.WildcatterClient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The client registrations that differ between Minecraft lines: 26.4 keeps block entity renderers in a client registry and particles too, and no longer
 * passes the frame's time to what draws on the screen.
 */
final class ClientLine {
	private ClientLine() {
	}

	static void init(IEventBus modBus) {
		modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> WildcatterClient.renderers(event::registerBlockEntityRenderer));
		// a long readout wrapped onto several lines and held long enough to read (ReadoutOverlay); a short one is the game's own line
		modBus.addListener(RegisterGuiLayersEvent.class, event -> event.wrapLayer(VanillaGuiLayers.OVERLAY_MESSAGE,
				old -> (graphics, delta) -> ReadoutOverlay.draw(graphics, () -> old.render(graphics, delta))));
		modBus.addListener(RegisterParticleProvidersEvent.class, event -> {
			event.registerSpriteSet(WildcatterParticles.STEAM_PLUME, SteamPlumeParticle.Provider::new);
			event.registerSpriteSet(WildcatterParticles.BLOWOUT_SPRAY, BlowoutSprayParticle.Provider::new);
			event.registerSpriteSet(WildcatterParticles.ARC_FLASH, ArcFlashParticle.Provider::new);
			event.registerSpriteSet(WildcatterParticles.ARC_CHANNEL, ArcChannelParticle.Provider::new);
		});
	}
}
