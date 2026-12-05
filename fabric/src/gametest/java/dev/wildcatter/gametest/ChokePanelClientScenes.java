package dev.wildcatter.gametest;

import dev.wildcatter.block.RigSubstructureBlockEntity;
import dev.wildcatter.client.ChokePanelScreen;
import dev.wildcatter.client.ReadoutOverlay;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * The remote choke panel's screen (docs/multiblocks/oilfield-follow-ons.md, 23b) laid out at the films' size and at smaller GUI sizes:
 * a kill under way, the same kill with the panel's hydraulic pump unpowered (NO HYDRAULICS) before the pump is brought up, and the
 * panel after WELL DEAD. The screen is opened from the state the panel sends (the readings of episode 6's kill), so each layout is
 * shown without a rig drilling into a kick first. Every shot is checked by eye: no text over a button or other text, nothing cut off.
 * Each panel opens over a long action bar, which must not show through beside it; and at each size the console's shut-in line is shown
 * on the action bar alone, one line inside the screen at the films' GUI.
 */
final class ChokePanelClientScenes {
	private final ClientGameTestContext context;

	ChokePanelClientScenes(ClientGameTestContext context) {
		this.context = context;
	}

	/** Window width, height and GUI scale (0: the game's own choice, as the films leave it). */
	private static final int[][] SIZES = {{1920, 1080, 0}, {1920, 1080, 3}, {1920, 1080, 2}, {1280, 720, 0}, {960, 720, 0}};

	void chokePanel() {
		int[] old = context.computeOnClient(client -> new int[] {client.getWindow().getWidth(), client.getWindow().getHeight(), client.options.guiScale().get()});
		for (int[] size : SIZES) {
			context.getInput().resizeWindow(size[0], size[1]);
			context.waitTicks(5);
			context.runOnClient(client -> {
				client.options.guiScale().set(size[2]);
				client.resizeGui();
			});
			context.waitTicks(2);
			String gui = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth() + "x" + client.getWindow().getGuiScaledHeight());
			String tag = size[0] + "x" + size[1] + "-gui" + gui;
			shutInLine(tag);
			shot("wildcatter-choke-panel-kill-" + tag, killing(true));
			shot("wildcatter-choke-panel-no-hydraulics-" + tag, killing(false));
			shot("wildcatter-choke-panel-well-dead-" + tag, dead());
			System.out.println("[wildcatter-test] chokePanel: " + size[0] + " x " + size[1] + ", GUI " + gui + " (scale " + size[2] + ")");
		}
		context.setScreen(() -> null);
		context.runOnClient(client -> client.gui.hud.setOverlayMessage(Component.empty(), false));
		context.getInput().resizeWindow(old[0], old[1]);
		context.waitTicks(5);
		context.runOnClient(client -> {
			client.options.guiScale().set(old[2]);
			client.resizeGui();
		});
		context.waitTicks(2);
		System.out.println("[wildcatter-test] chokePanel ok");
	}

	/** Episode 6's shut-in line (SIDPP 13, SICP 18, kill weight 13.8 ppg) as the console sends it to the action bar. */
	private static final String SHUT_IN = RigSubstructureBlockEntity.shutInLine(13, 18, 13.8);
	/** The whole sheet as episode 6's action bar carried it, before it went to chat: wider than the screen. */
	private static final String SHEET = "Annular and rams closed. SHUT IN: SIDPP 13 psi, SICP 18 psi, kill weight 13.8 ppg (mud 12.87 ppg, 0.07 m3 pit gain), MAASP 49 psi";

	/** The shut-in line on the action bar, no screen open: one line of the game's own, inside the screen at the films' GUI (480 wide). */
	private void shutInLine(String tag) {
		context.setScreen(() -> null);
		context.runOnClient(client -> client.gui.hud.setOverlayMessage(Component.literal(SHUT_IN), false));
		context.waitTicks(3);
		int gw = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
		int w = context.computeOnClient(client -> client.font.width(SHUT_IN));
		if (gw >= 480) {
			QuestClientScenes.check(w <= gw - 24, "the shut-in line should fit the action bar at GUI width " + gw + " (" + w + "): " + SHUT_IN);
			QuestClientScenes.check(context.computeOnClient(client -> ReadoutOverlay.shown(gw)).isEmpty(), "the shut-in line should be the game's own one line at GUI width " + gw);
		}
		context.takeScreenshot("wildcatter-choke-shut-in-line-" + tag);
		System.out.println("[wildcatter-test] chokePanel: shut-in line " + w + " of " + gw + ": " + SHUT_IN);
	}

	private void shot(String name, CompoundTag state) {
		context.setScreen(() -> null);
		// an action bar up as the panel opens (the long sheet, held and wrapped): none of it should show beside the panel
		context.runOnClient(client -> client.gui.hud.setOverlayMessage(Component.literal(SHEET), false));
		context.waitTicks(2);
		context.runOnClient(client -> ChokePanelScreen.fromServer(state));
		context.waitTicks(5);
		boolean open = context.computeOnClient(client -> client.gui.screen() instanceof ChokePanelScreen);
		QuestClientScenes.check(open, "the choke panel's screen should open from its state: " + name);
		int gw = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
		QuestClientScenes.check(context.computeOnClient(client -> ReadoutOverlay.shown(gw)).isEmpty(), "no action bar should be drawn behind the open choke panel: " + name);
		context.takeScreenshot(name);
	}

	private static CompoundTag base(boolean powered, String note) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("chokePanel", true);
		tag.putBoolean("open", true);
		tag.putInt("x", 0);
		tag.putInt("y", -60);
		tag.putInt("z", 0);
		tag.putString("note", note);
		tag.putBoolean("powered", powered);
		tag.putDouble("mud", 12.87);
		tag.putDouble("gain", 0.07);
		tag.putBoolean("choke", true);
		tag.putBoolean("separator", true);
		tag.putInt("method", 0);
		return tag;
	}

	/**
	 * Episode 6's kill (SIDPP 13, SICP 18, kill weight 13.8 ppg, ICP 163, FCP 161, MAASP 49 psi): under way with the choke held on the
	 * schedule, or (hydraulics off) the moment the kill sheet is up and the pump not yet brought up.
	 */
	private static CompoundTag killing(boolean powered) {
		CompoundTag tag = base(powered, powered ? "hold drill pipe pressure on the schedule with the choke"
				: "bring the pump up to SCR on the panel, opening the choke to hold casing pressure at SICP");
		tag.putBoolean("pumpOn", powered);
		tag.putBoolean("kill", true);
		tag.putDouble("chokePos", powered ? 0.13 : 0);
		tag.putDouble("spm", powered ? 30 : 0);
		tag.putDouble("strokes", powered ? 612 : 0);
		tag.putDouble("dpp", powered ? 202 : 13);
		tag.putDouble("casing", powered ? 64 : 18);
		tag.putDouble("schedule", powered ? 161 : 163);
		tag.putDouble("sidpp", 13);
		tag.putDouble("sicp", 18);
		tag.putDouble("kmw", 13.8);
		tag.putDouble("icp", 163);
		tag.putDouble("fcp", 161);
		tag.putDouble("maasp", 49);
		tag.putInt("toBit", 1184);
		tag.putInt("toShoe", 1652);
		tag.putInt("toSurface", 2471);
		tag.putDouble("shoeEmw", 13.1);
		tag.putDouble("fg", 14.0);
		int n = powered ? 240 : 0;
		int[] dpp = new int[n], sched = new int[n], casing = new int[n];
		for (int i = 0; i < n; i++) {
			double rise = Math.min(1, i / 40.0);
			dpp[i] = (int) Math.round((13 + (205 - 13) * rise - 3.0 * i / n) * 10);
			sched[i] = (int) Math.round((163 - 2.0 * i / n) * 10);
			casing[i] = (int) Math.round((18 + (64 - 18) * rise) * 10);
		}
		tag.putIntArray("hDpp", dpp);
		tag.putIntArray("hSched", sched);
		tag.putIntArray("hCasing", casing);
		return tag;
	}

	/** After WELL DEAD: the rig drilling on, no kill, the panel's pump unpowered as in episode 6. */
	private static CompoundTag dead() {
		CompoundTag tag = base(false, "no kill: DRILLING");
		tag.putDouble("mud", 13.8);
		tag.putDouble("gain", 0);
		tag.putBoolean("pumpOn", false);
		return tag;
	}
}
