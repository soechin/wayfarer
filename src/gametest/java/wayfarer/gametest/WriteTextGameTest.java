package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockChanges;

import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * {@code write_text} in a real world: it writes on the side of a sign that the player stands before, for signs of each kind, puts back
 * nothing and uses up nothing, replaces a text only when it is told to, and says why the player cannot write there. The screen of the sign
 * closes again, also when it opens too late. The pause key works in it, and is a letter on a sign that the player writes on themselves.
 */
public class WriteTextGameTest implements FabricClientGameTest {
	private static final String AT = " pos=" + text(FLOOR);
	/** One whose front faces the player. */
	private static final String SIGN = "oak_sign[rotation=8]";
	private static final List<String> EMPTY = List.of("", "", "", "");
	/** Longer than the server takes to open the sign after a click. */
	private static final int LATE = 10;
	private static final String REPLACE = " | hint=call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise place another sign with place_block, and write on that";
	private static final String LOOK = " | hint=call read_text to see what is there now";

	/** What the player types as soon as a sign opens, or 0. */
	private static char typed;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		ctx.runOnClient(_ -> ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
			if (typed != 0 && screen instanceof AbstractSignEditScreen) type(screen, typed);
		}));
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", write(ctx, mcp, "Home"), "on the title screen");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			writesOnSignsOfEachKind(ctx, server, mcp);
			writesOnTheSideThatThePlayerStandsBefore(ctx, server, mcp);
			breaksWideLines(ctx, server, mcp);
			replacesATextOnlyWhenToldTo(ctx, server, mcp);
			usesNothingUp(ctx, server, mcp);
			refusesWhereThePlayerCannotWrite(ctx, server, mcp);
			saysWhenAnotherPlayerWritesThere(ctx, server, mcp);
			saysWhenTheServerDoesNotTakeTheText(ctx, server, mcp);
			saysThatTheTextMayBeThere(ctx, server, mcp);
			pausesWhileTheSignOpens(ctx, server, mcp);
			closesASignThatOpensTooLate(ctx, server, mcp);
			leavesTheSignToThePlayer(ctx, server, mcp);
		}
	}

	private static void writesOnSignsOfEachKind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = "with the mouse " + (grabbed ? "in the game" : "free");
			holdMouse(ctx, grabbed);
			place(ctx, server, FLOOR, SIGN);
			check("OK sign=oak_sign" + AT + " side=front text=\"Keep out of the / mine\"", write(ctx, mcp, "Keep out of the mine"), when);
			checkNoScreen(ctx, grabbed, when);
			checkKeyboard(ctx, when);
			checkSign(server, SignTextSlot.FRONT, List.of("Keep out of the", "mine", "", ""), when);
			clear(ctx, server);
		}
		place(ctx, server, FLOOR.south(), "stone");
		place(ctx, server, FLOOR, "oak_wall_sign[facing=north]");
		check("OK sign=oak_wall_sign" + AT + " side=front text=\"1 / 2 / 3 / 4\"", write(ctx, mcp, "1\n2\n3\n4"), "a sign flat on a wall");
		checkSign(server, SignTextSlot.FRONT, List.of("1", "2", "3", "4"), "a sign flat on a wall");
		clear(ctx, server);
		place(ctx, server, FLOOR.above(), "stone");
		place(ctx, server, FLOOR, "oak_hanging_sign[rotation=8]");
		check("OK sign=oak_hanging_sign" + AT + " side=front text=\"Keep out of / the mine\"", write(ctx, mcp, "Keep out of the mine"), "a sign that hangs");
		checkSign(server, SignTextSlot.FRONT, List.of("Keep out of", "the mine", "", ""), "a sign that hangs");
		clear(ctx, server);
	}

	private static void writesOnTheSideThatThePlayerStandsBefore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "oak_sign[rotation=0]");
		check("ERR CANNOT_REACH | the front of the oak_sign at " + text(FLOOR) + " faces s, and you do not stand before it"
				+ " | hint=go to the s of it with goto, then call it again",
			write(ctx, mcp, "Home", args -> args.addProperty("side", "front")), "on the other side");
		check("OK sign=oak_sign" + AT + " side=back text=\"Home\"", write(ctx, mcp, "Home"), "on the back");
		checkSign(server, SignTextSlot.BACK, List.of("Home", "", "", ""), "on the back");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "after writing on the back");
		clear(ctx, server);
	}

	private static void breaksWideLines(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		check("ERR INVALID_ARGUMENT | the text takes 5 lines, and a sign has 4, each with room for about 15 letters"
			+ " | hint=shorten it, or write the rest on another sign", write(ctx, mcp, "1\n2\n3\n4\n5"), "with five lines");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "with five lines");
		// Ten of these letters are as wide as a sign.
		String wide = "\u7926".repeat(10);
		check("OK sign=oak_sign" + AT + " side=front text=\"" + wide + " / \u7926\"", write(ctx, mcp, wide + "\u7926"), "without spaces");
		checkSign(server, SignTextSlot.FRONT, List.of(wide, "\u7926", "", ""), "without spaces");
		clear(ctx, server);
	}

	private static void replacesATextOnlyWhenToldTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN + "{front_text:{messages:[\"Old\",\"text\",\"\",\"\"],color:\"red\"}}");
		check("ERR NOT_ALLOWED | the front of the oak_sign at " + text(FLOOR) + " has a text already" + REPLACE, write(ctx, mcp, "New"), "over a text");
		checkSign(server, SignTextSlot.FRONT, List.of("Old", "text", "", ""), "over a text");
		check("OK sign=oak_sign" + AT + " side=front already=true text=\"Old / text\"", write(ctx, mcp, "Old\ntext"), "with the same text");
		check("OK sign=oak_sign" + AT + " side=front text=\"New\"", write(ctx, mcp, "New", args -> args.addProperty("replace", true)), "with replace");
		checkSign(server, SignTextSlot.FRONT, List.of("New", "", "", ""), "with replace");
		clear(ctx, server);
	}

	/** Vanilla: a click with dye or honeycomb in hand changes the sign, and one with a block can place that. */
	private static void usesNothingUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String item : List.of("red_dye", "honeycomb", "stone", "glow_ink_sac")) {
			String when = "with " + item + " in hand";
			place(ctx, server, FLOOR, SIGN);
			carry(ctx, server, 0, List.of(item));
			check("OK sign=oak_sign" + AT + " side=front text=\"Home\"", write(ctx, mcp, "Home"), when);
			expectCarried(ctx, server, item + " 1", when);
			String look = server.computeOnServer(s -> {
				SignBlockEntity sign = sign(s);
				return sign.isWaxed() + " " + sign.getText(SignTextSlot.FRONT).getColor() + " " + sign.getText(SignTextSlot.FRONT).hasGlowingText();
			});
			check("false black false", look, when);
			clear(ctx, server);
		}
		place(ctx, server, FLOOR, SIGN);
		carry(ctx, server, 0, Collections.nCopies(36, "stone"));
		String refused = write(ctx, mcp, "Home");
		if (!refused.startsWith("ERR NOT_ALLOWED | with anything you carry in hand, a click on the sign could do something else, such as place a block")) {
			throw new AssertionError("write_text with nothing but blocks: " + refused);
		}
		checkSign(server, SignTextSlot.FRONT, EMPTY, "with nothing but blocks");
		carry(ctx, server, 0, List.of());
		clear(ctx, server);
	}

	private static void refusesWhereThePlayerCannotWrite(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stone");
		check("ERR CANNOT_REACH | there is no sign at " + text(FLOOR) + ", but stone | hint=name the position of a sign, or place one with place_block",
			write(ctx, mcp, "Home"), "on a stone");
		clear(ctx, server);
		place(ctx, server, FLOOR, SIGN + "{is_waxed:1b}");
		check("ERR NOT_ALLOWED | the oak_sign at " + text(FLOOR) + " is waxed, so nobody can write on it"
				+ " | hint=place another sign with place_block, and write on that", write(ctx, mcp, "Home"),
			"on a waxed sign");
		clear(ctx, server);
		place(ctx, server, FLOOR, SIGN + "{front_text:{messages:[{translate:\"block.minecraft.stone\"},\"\",\"\",\"\"]}}");
		check("ERR NOT_ALLOWED | the front of the oak_sign at " + text(FLOOR) + " has a text that only commands can change"
				+ " | hint=place another sign with place_block, and write on that",
			write(ctx, mcp, "Home", args -> args.addProperty("replace", true)), "over a text of a command");
		clear(ctx, server);
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "oak_sign[rotation=8]");
		JsonObject away = arguments("Home");
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK ", mcp.call(ctx, "write_text", away), "write_text from afar");
		place(ctx, server, FLOOR, SIGN);
		check("ERR INVALID_ARGUMENT | side must be front or back", write(ctx, mcp, "Home", args -> args.addProperty("side", "north")), "on a side that there is not");
		check("ERR INVALID_ARGUMENT | the text has a character that the game does not allow in one | hint=leave out \u00A7 and control characters",
			write(ctx, mcp, "\u00A7cHome"), "with a color");
		gameMode(ctx, server, GameType.ADVENTURE);
		check("ERR NOT_ALLOWED | you cannot change blocks in adventure mode"
				+ " | hint=ask the user to change that, then call it again", write(ctx, mcp, "Home"), "in adventure mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		checkSign(server, SignTextSlot.FRONT, EMPTY, "after all that was refused");
		clear(ctx, server);
	}

	private static void saysWhenAnotherPlayerWritesThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		UUID other = new UUID(0, 1);
		var writing = mcp.send("write_text", arguments("Home"));
		while (!writing.isDone()) {
			// The sign forgets a player who is not in the world.
			server.runOnServer(s -> sign(s).setAllowedPlayerEditor(other));
			ctx.waitTick();
		}
		check("ERR NOT_WRITTEN | the server does not let you write on it; another player may be writing there now, or this place is protected"
			+ " | hint=call write_text again; when that fails too, write on another sign", mcp.await(ctx, "write_text", writing), "while another player writes there");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "while another player writes there");
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotTakeTheText(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		var writing = sendAndWaitForTheServer(ctx, server, mcp);
		server.runOnServer(s -> sign(s).setWaxed(true));
		check("ERR NOT_WRITTEN | the server did not confirm the text; it may not allow it" + LOOK, mcp.await(ctx, "write_text", writing), "when it is waxed meanwhile");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "when it is waxed meanwhile");
		checkNoScreen(ctx, false, "when it is waxed meanwhile");
		clear(ctx, server);
	}

	/** The player pauses the AI after the text was sent. */
	private static void saysThatTheTextMayBeThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		var writing = sendAndWaitForTheServer(ctx, server, mcp);
		server.runOnServer(s -> sign(s).setWaxed(true));
		ctx.waitTicks(3);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while writing on the sign at " + text(FLOOR)
			+ "; the text may be there | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "write_text", writing), "when paused after the text was sent");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	/** The player presses the key in the very tick in which the sign opens, and its letter comes after that. */
	private static void pausesWhileTheSignOpens(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		holdMouse(ctx, false);
		var writing = sendAndWaitForTheServer(ctx, server, mcp);
		typed = 'b';
		ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while writing on the sign at " + text(FLOOR)
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "write_text", writing), "when paused");
		typed = 0;
		ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(LATE);
		checkNoScreen(ctx, false, "when paused");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "when paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	/** The call is over when the server has got the click but has not opened the sign. */
	private static void closesASignThatOpensTooLate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, SIGN);
		holdMouse(ctx, false);
		int before = ctx.computeOnClient(mc -> ((BlockChanges) mc.level).wayfarer$lastSent());
		mcp.send("write_text", arguments("Home"));
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$lastSent() > before);
		mcp.cancelLast();
		ctx.waitTicks(LATE);
		checkNoScreen(ctx, false, "a sign after the call was cancelled");
		checkSign(server, SignTextSlot.FRONT, EMPTY, "after the call was cancelled");
		clear(ctx, server);
	}

	/** On a sign that the player has placed, B is a letter, also while the AI waits until its screen is closed. What they write there stays. */
	private static void leavesTheSignToThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_sign 2"));
		ctx.getInput().lookAt(FLOOR.below());
		ctx.waitTick();
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitForScreen(AbstractSignEditScreen.class);
		check("ERR NOT_WRITTEN | the user has a screen open" + LOOK, write(ctx, mcp, "Home"), "before the player writes");
		var writing = mcp.send("write_text", arguments("Home"));
		// It waits up to 3 seconds for the screen to close.
		ctx.waitTicks(10);
		typeB(ctx);
		check("ERR NOT_ALLOWED | the front of the oak_sign at " + text(FLOOR) + " has a text already" + REPLACE, mcp.await(ctx, "write_text", writing),
			"while the player writes");
		JsonObject another = target(FLOOR.east());
		another.addProperty("block", "oak_sign");
		var placing = mcp.send("place_block", another);
		ctx.waitTicks(10);
		typeB(ctx);
		String placed = mcp.await(ctx, "place_block", placing);
		if (!placed.startsWith("ERR NOT_PLACED | the user has a screen open")) throw new AssertionError("place_block while the player writes: " + placed);
		if (!ctx.computeOnClient(mc -> mc.gui.screen() instanceof AbstractSignEditScreen)) throw new AssertionError("the sign of the player should stay open");
		ctx.runOnClient(mc -> mc.gui.screen().onClose());
		ctx.waitTicks(LATE);
		checkSign(server, SignTextSlot.FRONT, List.of("bb", "", "", ""), "what the player has typed");
		clear(ctx, server);
	}

	private static void typeB(ClientGameTestContext ctx) {
		ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
		ctx.getInput().typeChar('b');
		ctx.waitTick();
		ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
	}

	/** Up to when the server has opened the sign; the client hears of it in the next tick. */
	private static CompletableFuture<HttpResponse<String>> sendAndWaitForTheServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var writing = mcp.send("write_text", arguments("Home"));
		while (server.computeOnServer(s -> sign(s).getPlayerWhoMayEdit() == null)) ctx.waitTick();
		return writing;
	}

	/** As vanilla does with a letter ({@code KeyboardHandler.charTyped}), which is too late when the test does it after the tick. */
	private static void type(Screen screen, char letter) {
		CharacterEvent event = new CharacterEvent(letter);
		if (ScreenKeyboardEvents.allowCharType(screen).invoker().allowCharType(screen, event)) screen.charTyped(event);
	}

	private static JsonObject arguments(String text) {
		JsonObject args = target(FLOOR);
		args.addProperty("text", text);
		return args;
	}

	private static String write(ClientGameTestContext ctx, McpTestClient mcp, String text) {
		return write(ctx, mcp, text, _ -> {
		});
	}

	private static String write(ClientGameTestContext ctx, McpTestClient mcp, String text, Consumer<JsonObject> more) {
		JsonObject args = arguments(text);
		more.accept(args);
		return mcp.call(ctx, "write_text", args);
	}

	private static SignBlockEntity sign(MinecraftServer server) {
		return (SignBlockEntity) server.overworld().getBlockEntity(FLOOR);
	}

	private static void checkSign(TestServerContext server, SignTextSlot side, List<String> expected, String when) {
		check(expected.toString(), server.computeOnServer(s -> sign(s).getText(side).getMessages(false).stream()
			.map(Component::getString).toList().toString()), "what the server has " + when);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("write_text " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
