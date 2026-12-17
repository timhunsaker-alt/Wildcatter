package dev.wildcatter.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.ChokePanelBlockEntity;
import dev.wildcatter.client.ChokePanelScreen;
import dev.wildcatter.client.PlcScreen;
import dev.wildcatter.client.quest.QuestScreen;
import dev.wildcatter.control.PlcCabinetBlockEntity;
import dev.wildcatter.multiblock.BigParts;
import dev.wildcatter.plc.lang.Project;
import dev.wildcatter.quest.QuestClient;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLKeycode;

/**
 * The screens that read the keyboard themselves, driven by key presses: the PLC editor's text and its block diagram, the quest book's
 * sheets and the remote choke panel's lever. Each press goes to the game's own keyboard handler as the window's event would, with the
 * key's place, the letter it types and the modifiers held (the test API's own pressKey sends no modifiers). What a press did is read
 * from what the screen then holds, or for the choke from the panel on the server.
 */
final class KeyClientScenes {
	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final int up;

	KeyClientScenes(ClientGameTestContext context, TestServerContext server, int up) {
		this.context = context;
		this.server = server;
		this.up = up;
	}

	void keys() {
		questBook();
		int z = -17600;
		server.runCommand("tp @p 12 " + up + " " + (z + 3) + " 180 0");
		context.waitTicks(40);
		server.runCommand("fill 4 " + (up - 1) + " " + (z - 3) + " 20 " + (up - 1) + " " + (z + 5) + " minecraft:stone");
		server.runCommand("fill 4 " + up + " " + (z - 3) + " 20 " + (up + 4) + " " + (z + 5) + " minecraft:air");
		plcEditor(new BlockPos(10, up, z));
		chokePanel(new BlockPos(14, up, z));
		System.out.println("[wildcatter-test] keys ok");
	}

	private static void check(boolean ok, String message) {
		QuestClientScenes.check(ok, message);
	}

	/**
	 * One press and release of the key at {@code key}, with {@code modifiers} held (SDL's bits, one for each side of the keyboard). A
	 * letter's key types its letter, whatever layout the computer has.
	 */
	private void press(int key, int modifiers) {
		boolean letter = key >= InputConstants.KEY_A && key <= InputConstants.KEY_Z;
		context.runOnClient(client -> {
			int types = letter ? InputConstants.KEYCODE_A + key - InputConstants.KEY_A : SDLKeyboard.SDL_GetKeyFromScancode(key, (short) 0, true);
			KeyEvent event = new KeyEvent(key, types, modifiers);
			client.keyboardHandler.keyPress(client.getWindow().handle(), InputConstants.PRESS, event);
			client.keyboardHandler.keyPress(client.getWindow().handle(), InputConstants.RELEASE, event);
		});
		context.waitTick();
	}

	private void press(int key) {
		press(key, 0);
	}

	private void place(BlockState state, BlockPos at) {
		server.runOnServer(srv -> {
			ServerLevel level = srv.overworld();
			level.setBlock(at, state, 3);
			BigParts.grow(level, at, state);
		});
	}

	// ---- the PLC editor ---------------------------------------------------------------------------------------------------------------

	private PlcScreen plc(net.minecraft.client.Minecraft client) {
		return (PlcScreen) client.gui.screen();
	}

	private String text() {
		return context.computeOnClient(client -> plc(client).savedForTest());
	}

	private void expect(String want, String what) {
		String have = text();
		check(have.equals(want), what + ": want " + show(want) + ", have " + show(have));
	}

	private static String show(String text) {
		return '"' + text.replace("\n", "\\n").replace("\t", "\\t") + '"';
	}

	private void plcEditor(BlockPos at) {
		place(WildcatterBlocks.PLC_CABINET.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.SOUTH), at);
		context.waitTicks(5);
		server.runOnServer(srv -> ((PlcCabinetBlockEntity) srv.overworld().getBlockEntity(at)).open(srv.getPlayerList().getPlayers().get(0)));
		context.waitTicks(20);
		check(context.computeOnClient(client -> client.gui.screen() instanceof PlcScreen), "the cabinet's screen should open");
		String clipboard = context.computeOnClient(client -> client.keyboardHandler.getClipboard());   // the computer's own: put back at the end
		try {
			diagramKeys();
			context.runOnClient(client -> plc(client).selectUnitForTest("MAIN"));
			context.waitTick();
			textKeys();
		} finally {
			context.runOnClient(client -> client.keyboardHandler.setClipboard(clipboard));
		}
		press(InputConstants.KEY_ESCAPE);
		check(context.computeOnClient(client -> client.gui.screen() == null), "Escape should close the PLC editor");
		textInput(false, "text input should go off with the PLC editor");
		System.out.println("[wildcatter-test] keys: PLC editor ok");
	}

	/** Asks SDL itself: typeChars, below, hands the screen its letters whether text input is on or not. */
	private void textInput(boolean want, String what) {
		context.waitTicks(2);
		check(context.computeOnClient(client -> org.lwjgl.sdl.SDLKeyboard.SDL_TextInputActive(client.getWindow().handle())) == want, what);
	}

	/** The structured text editor, its caret shown by what is typed at it. */
	private void textKeys() {
		textInput(true, "the code editor should have the game's text input on, or typed letters never reach it");
		context.runOnClient(client -> plc(client).replaceForTest("AB\nCD\nEF"));   // the caret at the start
		press(InputConstants.KEY_END);
		press(InputConstants.KEY_RETURN);
		context.getInput().typeChars("x");
		expect("AB\nx\nCD\nEF", "End, Enter and x");
		press(InputConstants.KEY_BACKSPACE);
		expect("AB\n\nCD\nEF", "Backspace takes the x");
		press(InputConstants.KEY_BACKSPACE);
		expect("AB\nCD\nEF", "Backspace joins the lines");
		press(InputConstants.KEY_HOME);
		press(InputConstants.KEY_DELETE);
		expect("B\nCD\nEF", "Home and Delete");

		// undo and redo, with Ctrl and with Cmd, the right and the left of each
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_LCTRL);
		expect("AB\nCD\nEF", "Ctrl+Z");
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_RCTRL | SDLKeycode.SDL_KMOD_RSHIFT);
		expect("B\nCD\nEF", "Ctrl+Shift+Z");
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_LGUI);
		expect("AB\nCD\nEF", "Cmd+Z");
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_RGUI | SDLKeycode.SDL_KMOD_LSHIFT);
		expect("B\nCD\nEF", "Cmd+Shift+Z");
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_LCTRL);
		expect("AB\nCD\nEF", "Ctrl+Z again");

		// the arrows and the page keys, from the start of the text
		press(InputConstants.KEY_DOWN);
		press(InputConstants.KEY_RIGHT);
		context.getInput().typeChars("1");
		expect("AB\nC1D\nEF", "Down, Right and 1");
		press(InputConstants.KEY_UP);
		press(InputConstants.KEY_LEFT);
		context.getInput().typeChars("2");
		expect("A2B\nC1D\nEF", "Up, Left and 2");
		press(InputConstants.KEY_PAGEDOWN);
		press(InputConstants.KEY_END);
		context.getInput().typeChars("3");
		expect("A2B\nC1D\nEF3", "Page Down, End and 3");
		press(InputConstants.KEY_PAGEUP);
		press(InputConstants.KEY_HOME);
		context.getInput().typeChars("4");
		expect("4A2B\nC1D\nEF3", "Page Up, Home and 4");
		press(InputConstants.KEY_TAB);
		press(InputConstants.KEY_NUMPADENTER);
		expect("4\t\nA2B\nC1D\nEF3", "Tab and the keypad's Enter");

		// select with either Shift, then copy, cut and paste
		context.runOnClient(client -> plc(client).replaceForTest("ONE\nTWO"));
		press(InputConstants.KEY_END, SDLKeycode.SDL_KMOD_LSHIFT);
		press(InputConstants.KEY_C, SDLKeycode.SDL_KMOD_LCTRL);
		check(context.computeOnClient(client -> client.keyboardHandler.getClipboard()).equals("ONE"), "Shift+End and Ctrl+C should copy the line");
		expect("ONE\nTWO", "a copy changes nothing");
		press(InputConstants.KEY_DOWN);
		press(InputConstants.KEY_V, SDLKeycode.SDL_KMOD_LCTRL);
		expect("ONE\nTWOONE", "Ctrl+V");
		press(InputConstants.KEY_LEFT, SDLKeycode.SDL_KMOD_RSHIFT);
		press(InputConstants.KEY_LEFT, SDLKeycode.SDL_KMOD_RSHIFT);
		press(InputConstants.KEY_X, SDLKeycode.SDL_KMOD_LGUI);
		expect("ONE\nTWOO", "Shift+Left twice and Cmd+X");
		check(context.computeOnClient(client -> client.keyboardHandler.getClipboard()).equals("NE"), "and the cut text on the clipboard");
		press(InputConstants.KEY_HOME);
		press(InputConstants.KEY_V, SDLKeycode.SDL_KMOD_RGUI);
		expect("ONE\nNETWOO", "Cmd+V");
		press(InputConstants.KEY_A, SDLKeycode.SDL_KMOD_LCTRL);
		press(InputConstants.KEY_DELETE);
		expect("", "Ctrl+A and Delete");
		press(InputConstants.KEY_Z, SDLKeycode.SDL_KMOD_LCTRL);
		expect("ONE\nNETWOO", "Ctrl+Z brings it back");

		// a letter key alone, and Shift with one, do nothing by themselves: the letter comes as typed text
		for (int key : new int[] {InputConstants.KEY_A, InputConstants.KEY_C, InputConstants.KEY_X, InputConstants.KEY_V, InputConstants.KEY_Z}) {
			press(key);
			press(key, SDLKeycode.SDL_KMOD_RSHIFT);
		}
		expect("ONE\nNETWOO", "the letters of the shortcuts without Ctrl or Cmd");
	}

	/** A block diagram: Delete and Backspace take the selected block, Ctrl+Z puts it back, and Left and Right scroll the sheet. */
	private void diagramKeys() {
		context.runOnClient(client -> plc(client).loadUnitForTest(Project.Language.FBD, "KEYS", """
				PROGRAM KEYS
				VAR
					a : BOOL;
					b : BOOL;
				END_VAR
				---
				("B" "1" "IN_VAR" "a" "40" "8")
				("B" "2" "OUT_VAR" "b" "240" "8" ("IN" "@1.OUT"))
				"""));
		context.waitTick();
		String whole = text();
		check(whole.contains("\"IN_VAR\"") && whole.contains("@1.OUT"), "the diagram should load: " + whole);
		press(InputConstants.KEY_RIGHT);
		check(context.computeOnClient(client -> plc(client).fbdScrollForTest()) == 24, "Right should scroll the sheet");
		press(InputConstants.KEY_LEFT);
		check(context.computeOnClient(client -> plc(client).fbdScrollForTest()) == 0, "and Left should scroll it back");
		for (int key : new int[] {InputConstants.KEY_DELETE, InputConstants.KEY_BACKSPACE}) {
			int[] pin = context.computeOnClient(client -> plc(client).fbdPinForTest(1, "OUT", true));
			click(pin[0] - 38, pin[1] - 14);   // the block's title
			press(key);
			check(!text().contains("\"IN_VAR\"") && !text().contains("@1.OUT"), "key " + key + " should delete the block and its wire: " + text());
			press(InputConstants.KEY_Z, key == InputConstants.KEY_DELETE ? SDLKeycode.SDL_KMOD_LCTRL : SDLKeycode.SDL_KMOD_LGUI);
			check(text().equals(whole), "undo should put it back: " + text());
		}
	}

	private void click(int x, int y) {
		double toWindow = context.computeOnClient(client -> (double) client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth());
		context.getInput().setCursorPos(x * toWindow, y * toWindow);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	// ---- the quest book ---------------------------------------------------------------------------------------------------------------

	private void questBook() {
		QuestScreen[] screen = new QuestScreen[1];
		context.runOnClient(client -> {
			screen[0] = new QuestScreen();
			client.setScreenAndShow(screen[0]);
		});
		context.waitTicks(5);
		// a quest long enough for a second sheet
		String quest = context.computeOnClient(client -> {
			for (Identifier id : QuestClient.book().quests().keySet()) {
				screen[0].open(id, false);
				screen[0].turn(1);
				if (screen[0].sheet() == 1) {
					screen[0].turn(-1);
					return id.toString();
				}
			}
			return "";
		});
		check(!quest.isEmpty(), "some quest should run to two sheets");
		press(InputConstants.KEY_RIGHT);
		check(context.computeOnClient(client -> screen[0].sheet()) == 1, "Right should turn to the second sheet of " + quest);
		press(InputConstants.KEY_LEFT);
		check(context.computeOnClient(client -> screen[0].sheet()) == 0, "and Left back to the first");
		press(InputConstants.KEY_ESCAPE);
		check(context.computeOnClient(client -> client.gui.screen() == null), "Escape should close the quest book");
		System.out.println("[wildcatter-test] keys: quest book ok, " + quest);
	}

	// ---- the remote choke panel -------------------------------------------------------------------------------------------------------

	/** O and C held move the lever on the server's panel, and letting go lets it stand. */
	private void chokePanel(BlockPos at) {
		place(WildcatterBlocks.REMOTE_CHOKE_PANEL.defaultBlockState(), at);
		context.waitTicks(5);
		server.runOnServer(srv -> ((ChokePanelBlockEntity) srv.overworld().getBlockEntity(at)).open(srv.getPlayerList().getPlayers().get(0)));
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.gui.screen() instanceof ChokePanelScreen), "the choke panel's screen should open");
		check(target(at) == 0.5, "the lever should stand: " + target(at));
		hold(InputConstants.KEY_O, true);
		check(target(at) == 1, "O held should open the choke: " + target(at));
		hold(InputConstants.KEY_O, false);
		check(target(at) == 0.5, "O let go should stop it: " + target(at));
		hold(InputConstants.KEY_C, true);
		check(target(at) == 0, "C held should close the choke: " + target(at));
		hold(InputConstants.KEY_C, false);
		check(target(at) == 0.5, "C let go should stop it: " + target(at));
		press(InputConstants.KEY_ESCAPE);
		check(context.computeOnClient(client -> client.gui.screen() == null), "Escape should close the choke panel");
		System.out.println("[wildcatter-test] keys: choke panel ok");
	}

	private void hold(int key, boolean down) {
		if (down) {
			context.getInput().holdKey(key);
		} else {
			context.getInput().releaseKey(key);
		}
		context.waitTicks(5);
	}

	/** Where the server's panel would send a half-open choke: 1 opening, 0 closing, 0.5 with the lever let go. */
	private double target(BlockPos at) {
		return server.computeOnServer(srv -> ((ChokePanelBlockEntity) srv.overworld().getBlockEntity(at)).chokeTarget(srv.overworld().getGameTime(), 0.5));
	}
}
