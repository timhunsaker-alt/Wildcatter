package dev.wildcatter.gametest;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;

/** The game calls the client tests and films make that differ between Minecraft lines. */
final class TestLine {
	private TestLine() {
	}

	/** Draws over a screen, with the mouse position and the frame's place between two ticks. */
	interface OverScreen {
		void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial);
	}

	static void afterDraw(Screen screen, OverScreen over) {
		ScreenEvents.afterExtract(screen).register((s, graphics) -> over.draw(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks()));
	}

	/** A key pressed once, not held. */
	static KeyEvent key(int key, int scancode, int modifiers) {
		return new KeyEvent(key, scancode, modifiers, false);
	}

	/** The generator's biome there, without loading the chunk. */
	static Holder<Biome> biome(LevelReader level, int x, int y, int z) {
		return level.getUncachedBiome(x, y, z);
	}

	/** Copies a texture into a buffer and runs {@code done} once the graphics card has finished. */
	static void copy(GpuTexture texture, GpuBuffer buffer, Runnable done) {
		RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, 0);
		RenderSystem.queueFencedTask(done);
	}
}
