package dev.wildcatter.fabric.client;

import dev.wildcatter.client.ReadoutOverlay;
import dev.wildcatter.client.WildcatterClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * The client registrations that differ between Minecraft lines: 26.4 keeps block entity renderers in a client registry, and no longer
 * passes the frame's time to what draws on the screen.
 */
final class ClientLine {
	private ClientLine() {
	}

	static void renderers() {
		WildcatterClient.renderers(BlockEntityRenderers::register);
	}

	/** A long readout wrapped onto several lines and held long enough to read (ReadoutOverlay); a short one is the game's own line. */
	static void readout() {
		HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE,
				old -> (graphics, delta) -> ReadoutOverlay.draw(graphics, () -> old.extractRenderState(graphics, delta)));
	}
}
