package dev.wildcatter.mc;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen that draws with the mouse position. Up to 26.3 the game passes the position to its draw methods; from 26.4 the graphics
 * object holds it. Subclasses override {@link #draw} and {@link #drawBackground}, whose defaults draw what the game does.
 */
public abstract class McScreen extends Screen {
	protected McScreen(Component title) {
		super(title);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		draw(graphics, mouseX, mouseY, partial);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		drawBackground(graphics, mouseX, mouseY, partial);
	}

	/** The screen's own drawing; the default draws its widgets. */
	protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
	}

	/** What is behind the screen; the default is the game's blur or menu background. */
	protected void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractBackground(graphics, mouseX, mouseY, partial);
	}
}
