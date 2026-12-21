package dev.wildcatter.fabric.client;

import dev.wildcatter.client.ReadoutOverlay;
import dev.wildcatter.client.WildcatterClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The client registrations that differ between Minecraft lines: 26.4 keeps block entity renderers in a client registry, and no longer
 * passes the frame's time to what draws on the screen.
 */
final class ClientLine {
	private ClientLine() {
	}

	/** A renderer's name in the client registry is its block entity type's. */
	static void renderers() {
		WildcatterClient.renderers(new WildcatterClient.RendererSink() {
			@Override
			public <T extends BlockEntity, S extends BlockEntityRenderState> void accept(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
				Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
			}
		});
	}

	/** A long readout wrapped onto several lines and held long enough to read (ReadoutOverlay); a short one is the game's own line. */
	static void readout() {
		HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE,
				old -> graphics -> ReadoutOverlay.draw(graphics, () -> old.extractRenderState(graphics)));
	}
}
