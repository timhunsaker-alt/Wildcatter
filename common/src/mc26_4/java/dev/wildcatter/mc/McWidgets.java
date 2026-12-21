package dev.wildcatter.mc;

import net.minecraft.client.gui.components.AbstractWidget;

/** Shows and hides a widget: its {@code visible} field is public up to 26.3, and has a getter and setter from 26.4. */
public final class McWidgets {
	private McWidgets() {
	}

	public static boolean isVisible(AbstractWidget widget) {
		return widget.isVisible();
	}

	public static void setVisible(AbstractWidget widget, boolean visible) {
		widget.setVisible(visible);
	}
}
