package dev.wildcatter.fabric.client;

import dev.wildcatter.client.WildcatterClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** The Fabric client entry point: wires Fabric's client events to {@link WildcatterClient}. */
public class WildcatterFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WildcatterClient.init();
		WildcatterClient.renderers(BlockEntityRenderers::register);
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(dev.wildcatter.WildcatterParticles.STEAM_PLUME,
				sprites -> new dev.wildcatter.client.SteamPlumeParticle.Provider(sprites));
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(dev.wildcatter.WildcatterParticles.BLOWOUT_SPRAY,
				sprites -> new dev.wildcatter.client.BlowoutSprayParticle.Provider(sprites));
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(dev.wildcatter.WildcatterParticles.ARC_FLASH,
				sprites -> new dev.wildcatter.client.ArcFlashParticle.Provider(sprites));
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(dev.wildcatter.WildcatterParticles.ARC_CHANNEL,
				sprites -> new dev.wildcatter.client.ArcChannelParticle.Provider(sprites));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(dev.wildcatter.control.PlcNet.Payload.TYPE,
				(payload, context) -> context.client().execute(() -> dev.wildcatter.control.PlcNet.client.accept(payload.tag())));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(dev.wildcatter.quest.QuestNet.Payload.TYPE,
				(payload, context) -> context.client().execute(() -> dev.wildcatter.quest.QuestNet.client.accept(payload.tag())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> WildcatterClient.disconnected());
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> WildcatterClient.drawGizmos());
		// a long readout wrapped onto several lines and held long enough to read (ReadoutOverlay); a short one is the game's own line
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.OVERLAY_MESSAGE,
				old -> (graphics, delta) -> dev.wildcatter.client.ReadoutOverlay.draw(graphics, () -> old.extractRenderState(graphics, delta)));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			Runnable tick = WildcatterClient.screenOpened(screen, Screens.getWidgets(screen), Screens.getWidgets(screen)::add);
			if (tick != null) {
				ScreenEvents.afterTick(screen).register(s -> tick.run());
			}
		});
	}
}
