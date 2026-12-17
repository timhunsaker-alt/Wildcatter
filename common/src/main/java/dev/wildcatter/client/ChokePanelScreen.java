package dev.wildcatter.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wildcatter.control.PlcNet;
import dev.wildcatter.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The remote choke panel's screen (docs/multiblocks/oilfield-follow-ons.md, 23b), in the ISA-101 manner of the HMI: the kill sheet, the
 * gauges, the choke's position, the pump, and the drill pipe pressure against its schedule as a chart. The choke lever is held: press
 * and hold OPEN or CLOSE (or the keys O and C) and the hydraulic choke moves 10 % a second.
 */
public class ChokePanelScreen extends Screen {
	private static final int BACK = 0xF0303438;
	private static final int PANEL = 0xFF3C4147;
	private static final int TEXT = 0xFFE4E6E8;
	private static final int MUTED = 0xFFA0A6AC;
	private static final int ALARM = 0xFFE05050;
	private static final int WARN = 0xFFE0B040;
	private static final int TRACE = 0xFF7FD0FF;
	private static final int SCHED = 0xFFB0B0B0;
	private static final int CASING = 0xFFE0B040;

	private final int x;
	private final int y;
	private final int z;
	private CompoundTag state;
	private int jog;
	private int openX, openY, closeX, closeY;

	private ChokePanelScreen(CompoundTag state) {
		super(Component.literal("Remote choke panel"));
		this.state = state;
		x = state.getIntOr("x", 0);
		y = state.getIntOr("y", 0);
		z = state.getIntOr("z", 0);
	}

	public static void fromServer(CompoundTag state) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gui.screen() instanceof ChokePanelScreen open && open.x == state.getIntOr("x", 0) && open.y == state.getIntOr("y", 0) && open.z == state.getIntOr("z", 0)) {
			open.state = state;
		} else if (state.getBooleanOr("open", false)) {
			minecraft.gui.setScreen(new ChokePanelScreen(state));
		}
	}

	private void ask(String cmd, int value) {
		CompoundTag out = new CompoundTag();
		out.putInt("x", x);
		out.putInt("y", y);
		out.putInt("z", z);
		out.putString("chokeCmd", cmd);
		out.putInt("jog", value);
		Platform.INSTANCE.sendToServer(new PlcNet.Payload(out));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		if (jog != 0) {
			ask("jog", 0);
		}
		ask("close", 0);
		super.onClose();
	}

	@Override
	protected void init() {
		int bx = colX();
		addRenderableWidget(Button.builder(Component.literal("PUMP"), b -> ask("pump", 0)).bounds(bx, 30, 60, 18).build());
		addRenderableWidget(Button.builder(Component.literal("METHOD"), b -> ask("method", 0)).bounds(bx + 64, 30, 60, 18).build());
		openX = bx;
		openY = 56;
		closeX = bx + 64;
		closeY = 56;
	}

	private boolean in(double mx, double my, int bx, int by) {
		return mx >= bx && mx < bx + 60 && my >= by && my < by + 28;
	}

	private void setJog(int j) {
		if (j != jog) {
			jog = j;
			ask("jog", j);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (in(event.x(), event.y(), openX, openY)) {
			setJog(1);
			return true;
		}
		if (in(event.x(), event.y(), closeX, closeY)) {
			setJog(-1);
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		setJog(0);
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (event.key() == InputConstants.KEY_O) {
			setJog(1);
			return true;
		}
		if (event.key() == InputConstants.KEY_C) {
			setJog(-1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(net.minecraft.client.input.KeyEvent event) {
		if (event.key() == InputConstants.KEY_O || event.key() == InputConstants.KEY_C) {
			setJog(0);
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		graphics.fill(0, 0, width, height, BACK);
	}

	private double d(String key) {
		return state.getDoubleOr(key, 0);
	}

	/** The panel's right-hand column (the pump, method and choke controls, then the status lines): two buttons wide. */
	private static final int COL_W = 124;
	private static final int MARGIN = 8;
	private static final int LINE = 11;

	/** Where the right-hand column starts; everything else stays left of it. */
	private int colX() {
		return width - MARGIN - COL_W;
	}

	/** The width of the left-hand part, from the margin to a gap before the right-hand column. */
	private int leftW() {
		return colX() - MARGIN - MARGIN;
	}

	/** Text wrapped to a width. */
	private List<FormattedCharSequence> wrap(String text, int w) {
		return font.split(Component.literal(text), Math.max(1, w));
	}

	/** Readings laid end to end with a separator, a new line before one that would not fit (and a reading wider than the line wrapped). */
	private List<FormattedCharSequence> flow(List<String> parts, String sep, int w) {
		List<FormattedCharSequence> out = new ArrayList<>();
		String line = "";
		for (String part : parts) {
			String next = line.isEmpty() ? part : line + sep + part;
			if (!line.isEmpty() && font.width(next) > w) {
				out.addAll(wrap(line, w));
				line = part;
			} else {
				line = next;
			}
		}
		if (!line.isEmpty()) {
			out.addAll(wrap(line, w));
		}
		return out;
	}

	/** Draws wrapped lines from y down; returns the y under the last. */
	private int lines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int lx, int ly, int colour) {
		for (FormattedCharSequence line : lines) {
			graphics.text(font, line, lx, ly, colour, false);
			ly += LINE;
		}
		return ly;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.extractRenderState(graphics, mouseX, mouseY, partial);
		int lw = leftW();
		graphics.text(font, "REMOTE CHOKE PANEL", MARGIN, 8, TEXT, false);
		String note = state.getStringOr("note", "");
		int ly = lines(graphics, wrap(note, lw), MARGIN, 20, note.startsWith("GAS") || note.startsWith("NOT") ? ALARM : MUTED);
		boolean kill = state.getBooleanOr("kill", false);
		// the choke lever
		graphics.fill(openX, openY, openX + 60, openY + 28, jog > 0 ? 0xFF5A8A5A : PANEL);
		graphics.fill(closeX, closeY, closeX + 60, closeY + 28, jog < 0 ? 0xFF8A5A5A : PANEL);
		graphics.text(font, "OPEN (O)", openX + (60 - font.width("OPEN (O)")) / 2, openY + 10, TEXT, false);
		graphics.text(font, "CLOSE (C)", closeX + (60 - font.width("CLOSE (C)")) / 2, closeY + 10, TEXT, false);
		// the status column, under the buttons and wrapped to their width
		int rx = colX();
		int ry = openY + 28 + 8;
		boolean powered = state.getBooleanOr("powered", false);
		ry = lines(graphics, wrap(powered ? "HYDRAULICS OK" : "NO HYDRAULICS: manual choke", COL_W), rx, ry, powered ? MUTED : WARN);
		ry = lines(graphics, flow(List.of(state.getBooleanOr("choke", false) ? "manifold OK," : "NO CHOKE,", state.getBooleanOr("separator", false) ? "separator OK" : "NO SEPARATOR"), " ", COL_W),
				rx, ry, state.getBooleanOr("separator", false) ? MUTED : WARN);
		ry = lines(graphics, wrap("METHOD: " + switch (state.getIntOr("method", 0)) {
			case 1 -> "DRILLER'S (1st)";
			case 2 -> "DRILLER'S (2nd)";
			default -> "WAIT AND WEIGHT";
		}, COL_W), rx, ry, MUTED);
		ry = lines(graphics, wrap(String.format("PUMP %s", state.getBooleanOr("pumpOn", false) ? "ON" : "OFF"), COL_W), rx, ry, MUTED);
		ry = lines(graphics, wrap(String.format("MUD %.2f ppg", d("mud")), COL_W), rx, ry, MUTED);
		lines(graphics, wrap(String.format("PIT %+.2f m3", d("gain")), COL_W), rx, ry, MUTED);
		if (!kill) {
			lines(graphics, wrap("No kill under way. The panel works a shut-in well.", lw), MARGIN, ly + 9, MUTED);
			return;
		}
		// the gauges: four in a row as wide as the left part allows (at most 88), or two rows of two when a row of four would not hold them
		String[] labels = {"DRILL PIPE", "CASING", "CHOKE", "PUMP"};
		double[] values = {d("dpp"), d("casing"), d("chokePos") * 100, d("spm")};
		String[] units = {"psi", "psi", "%", "spm"};
		int[] colours = {TRACE, d("casing") > d("maasp") ? ALARM : CASING, TEXT, TEXT};
		int need = 0;
		for (int i = 0; i < 4; i++) {
			need = Math.max(need, Math.max(font.width(labels[i]), font.width(String.format("%.0f %s", values[i], units[i]))) + 8);
		}
		int perRow = (lw - 3 * 4) / 4 >= need ? 4 : 2;
		int gw = Math.min(88, (lw - (perRow - 1) * 4) / perRow);
		int gh = perRow == 4 ? 38 : 28;
		int gy = ly + 4;
		for (int i = 0; i < 4; i++) {
			gauge(graphics, MARGIN + (i % perRow) * (gw + 4), gy + (i / perRow) * (gh + 4), gw, gh, labels[i], values[i], units[i], colours[i]);
		}
		// the kill sheet, its readings wrapped to the left part
		int ky = gy + (4 / perRow) * (gh + 4) + 2;
		ky = lines(graphics, flow(List.of("KILL SHEET", String.format("SIDPP %.0f", d("sidpp")), String.format("SICP %.0f", d("sicp")), String.format("KMW %.1f ppg", d("kmw")),
				String.format("ICP %.0f", d("icp")), String.format("FCP %.0f psi", d("fcp")), String.format("MAASP %.0f psi", d("maasp"))), "  ", lw), MARGIN, ky, TEXT);
		ky = lines(graphics, flow(List.of(String.format("STROKES %.0f", d("strokes")), String.format("to bit %d", state.getIntOr("toBit", 0)), String.format("to shoe %d", state.getIntOr("toShoe", 0)),
				String.format("to surface %d", state.getIntOr("toSurface", 0)), String.format("schedule %.0f psi", d("schedule")), String.format("shoe %.1f / %.1f ppg", d("shoeEmw"), d("fg"))), "   ", lw),
				MARGIN, ky, d("shoeEmw") > d("fg") ? ALARM : MUTED);
		// the chart: drill pipe pressure against its schedule, casing pressure; left out when the window leaves no room for it
		int cx = MARGIN, cy = ky + 6, cw = lw, ch = height - cy - 8;
		if (ch < 5 * LINE) {
			return;
		}
		graphics.fill(cx, cy, cx + cw, cy + ch, PANEL);
		int[] dpp = state.getIntArray("hDpp").orElse(new int[0]);
		int[] sched = state.getIntArray("hSched").orElse(new int[0]);
		int[] cas = state.getIntArray("hCasing").orElse(new int[0]);
		double top = Math.max(50, Math.max(d("icp"), d("fcp")) * 1.3);
		for (int[] a : new int[][] {dpp, sched, cas}) {
			for (int v : a) {
				top = Math.max(top, v / 10.0 * 1.05);
			}
		}
		String topLabel = String.format("%.0f psi", top);
		graphics.text(font, topLabel, cx + 2, cy + 2, MUTED, false);
		// the legend, right-aligned on the top line, or on the line under it when the scale's label leaves no room; the traces are
		// plotted under this header, so none runs through its text
		String[] keys = {"DRILL PIPE", "SCHEDULE", "CASING"};
		int[] keyColours = {TRACE, SCHED, CASING};
		int legendW = -6;
		for (String k : keys) {
			legendW += font.width(k) + 6;
		}
		int lx = cx + cw - 2 - legendW;
		int legendY = lx < cx + 2 + font.width(topLabel) + 8 ? cy + 2 + LINE : cy + 2;
		lx = Math.max(cx + 2, lx);
		for (int i = 0; i < keys.length; i++) {
			graphics.text(font, keys[i], lx, legendY, keyColours[i], false);
			lx += font.width(keys[i]) + 6;
		}
		int header = legendY + LINE - cy;
		plot(graphics, sched, cx, cy + header, cw, ch - header, top, SCHED);
		plot(graphics, cas, cx, cy + header, cw, ch - header, top, CASING);
		plot(graphics, dpp, cx, cy + header, cw, ch - header, top, TRACE);
	}

	private void gauge(GuiGraphicsExtractor graphics, int gx, int gy, int gw, int gh, String label, double value, String unit, int colour) {
		graphics.fill(gx, gy, gx + gw, gy + gh, PANEL);
		graphics.text(font, label, gx + 4, gy + 4, MUTED, false);
		graphics.text(font, String.format("%.0f %s", value, unit), gx + 4, gy + gh - 4 - 8, colour, false);
	}

	private void plot(GuiGraphicsExtractor graphics, int[] values, int cx, int cy, int cw, int ch, double top, int colour) {
		int n = values.length;
		for (int i = 0; i < n; i++) {
			int px = cx + (int) ((double) i / Math.max(1, 239) * (cw - 2)) + 1;
			int py = cy + ch - 1 - (int) Math.min(ch - 2, values[i] / 10.0 / top * (ch - 2));
			graphics.fill(px, py, px + 2, py + 2, colour);
		}
	}
}
