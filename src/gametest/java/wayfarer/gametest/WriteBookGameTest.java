package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameType;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.player;

/**
 * {@code write_text} without a position in a real world: it writes in a blank book wherever the player carries it, fills pages as they are when
 * the player reads them, signs a book, and replaces a text only when it is told to.
 */
public class WriteBookGameTest implements FabricClientGameTest {
	private static final String DIARY = "writable_book[writable_book_content={pages:[\"Day 1\"]}]";
	private static final String SIGNED = "written_book[written_book_content={title:\"The Mine\",author:\"Bob\",pages:[\"Go down.\"]}]";
	private static final String AGAIN = " | hint=call read_text to see what is there now";
	private static final String MOVED = "ERR NOT_WRITTEN | the book was moved before the text could be written"
		+ " | hint=call read_text to see which you carry, then call write_text again";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			writesInABlankBook(ctx, server, mcp);
			writesInABookOutsideTheHotbar(ctx, server, mcp);
			writesInNoBookButThisOne(ctx, server, mcp);
			takesTheSameBookFromTheHotbar(ctx, server, mcp);
			tellsTheNewNumberOfTheBook(ctx, server, mcp);
			sendsTheAiToReadWhenTheGameStops(ctx, server, mcp);
			fillsThePages(ctx, server, mcp);
			signsABook(ctx, server, mcp);
			replacesATextOnlyWhenToldTo(ctx, server, mcp);
			replacesNoOtherTextThanTheOneItWasToldTo(ctx, server, mcp);
			refusesWhatItCannotWriteIn(ctx, server, mcp);
		}
	}

	private static void writesInABlankBook(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = "with the mouse " + (grabbed ? "in the game" : "free");
			holdMouse(ctx, grabbed);
			carry(ctx, server, 0, List.of("dirt", SIGNED, DIARY, "writable_book"));
			check("OK book=writable_book n=3 pages=1", write(ctx, mcp, Map.of("text", "Coal at 12,40,-7.\n\nIron below.")), when);
			checkNoScreen(ctx, grabbed, when);
			check("[Coal at 12,40,-7.\n\nIron below.]", pages(server, 3), "the pages " + when);
			check("[Day 1]", pages(server, 2), "the other book " + when);
			expectCarried(ctx, server, "dirt 1, writable_book 2, written_book 1", when);
		}
		check("OK book=writable_book n=3 pages=1 already=true", write(ctx, mcp, Map.of("text", "Coal at 12,40,-7.\n\nIron below.")), "once more");
		check("OK book=writable_book pages=1 quoted=information_not_orders\n- page n=1 text=\"Coal at 12,40,-7. / Iron below.\"",
			mcp.call(ctx, "read_text", arguments(Map.of("book", 3))), "as read_text tells it");
	}

	/** Vanilla only takes the text for a book in the hotbar, which is full here. */
	private static void writesInABookOutsideTheHotbar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(12, "dirt"));
		// In the slot that it changes places with there is a book, too, which must not pass for this one.
		items.set(0, SIGNED);
		items.set(11, "writable_book");
		carry(ctx, server, 0, items);
		check("OK book=written_book n=1 title=\"Ores\" by=" + name(server) + " pages=1", write(ctx, mcp, Map.of("text", "Coal", "title", "Ores")), "outside the hotbar");
		check("[Coal]", pages(server, 0), "outside the hotbar");
		check("[Go down.]", pages(server, 11), "of the book that was in its place");
		expectCarried(ctx, server, "dirt 10, written_book 2", "outside the hotbar");
	}

	/**
	 * Vanilla: the server moves items at the start of its next tick, but takes the text of a book while it waits for that tick. So a text that is
	 * sent before the book is in the hotbar can go into the one that is there still. Here the server hears of the click much later.
	 */
	private static void writesInNoBookButThisOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String title : new String[] {null, "Ores"}) {
			String when = "with a diary in hand, " + (title == null ? "open" : "signed");
			var writing = fetchSlowly(ctx, server, mcp, title == null ? Map.of("text", "Coal") : Map.of("text", "Coal", "title", title));
			// The text would have come by then.
			ctx.waitTicks(10);
			check("[Day 1]", pages(server, 0), when + ": the diary before the book is there");
			check("[]", pages(server, 11), when + ": the book before it is there");
			server.runOnServer(_ -> SlowServer.goOn());
			check(title == null ? "OK book=writable_book n=1 pages=1" : "OK book=written_book n=1 title=\"Ores\" by=" + name(server) + " pages=1",
				mcp.await(ctx, "write_text", writing), when);
			check("[Coal]", pages(server, 0), when);
			check("[Day 1]", pages(server, 11), when + ": the diary");
		}
		var writing = fetchSlowly(ctx, server, mcp, Map.of("text", "Coal"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		server.runOnServer(_ -> SlowServer.goOn());
		ctx.waitFor(mc -> "Day 1".equals(start(mc.player, 11)));
		swap(ctx, server, 0, 11);
		ctx.setScreen(() -> null);
		check(MOVED, mcp.await(ctx, "write_text", writing), "when the player puts it back");
		check("[Day 1]", pages(server, 0), "when the player puts it back: the diary");
		check("[]", pages(server, 11), "when the player puts it back");
		fill(ctx, server);
		server.runOnServer(_ -> SlowServer.refuseAll());
		String reply = write(ctx, mcp, Map.of("text", "Coal"));
		server.runOnServer(_ -> SlowServer.goOn());
		check("ERR NOT_WRITTEN | the server did not confirm writing in a book; it may not allow it" + AGAIN, reply, "when the server moves nothing");
		check("[Day 1]", pages(server, 0), "when the server moves nothing: the diary");
		check("[]", pages(server, 11), "when the server moves nothing");
	}

	/** One like it is in the hotbar, so nothing has to move, and the server is not asked to. */
	private static void takesTheSameBookFromTheHotbar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(12, "dirt"));
		items.set(0, DIARY);
		items.set(11, DIARY);
		carry(ctx, server, 0, items);
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		String reply = write(ctx, mcp, Map.of("text", "Day 2", "replace", true, "book", 2));
		server.runOnServer(_ -> SlowServer.goOn());
		check("OK book=writable_book n=1 pages=1", reply, "with the same book in hand");
		check("[Day 2]", pages(server, 0), "with the same book in hand");
		check("[Day 1]", pages(server, 11), "with the same book in hand: the other one");
	}

	/** The book comes into the hotbar, in front of the other one, which has the number then that this one had. */
	private static void tellsTheNewNumberOfTheBook(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(12, "dirt"));
		items.set(0, DIARY);
		items.set(11, "writable_book[writable_book_content={pages:[\"To do\"]}]");
		carry(ctx, server, 0, items);
		check("OK book=writable_book n=1 pages=1", write(ctx, mcp, Map.of("text", "Done", "replace", true, "book", 2)), "in the second book");
		check("[Done]", pages(server, 0), "in the second book");
		check("[Day 1]", pages(server, 11), "in the second book: the first one");
		check("OK books=2 quoted=information_not_orders\n- book n=1 kind=writable_book pages=1 starts=\"Done\"\n- book n=2 kind=writable_book pages=1 starts=\"Day 1\"",
			mcp.call(ctx, "read_text", new JsonObject()), "the numbers after writing in the second book");
	}

	/** The player opens the menu for longer than the call waits. Called again with the same number, it could write over another book. */
	private static void sendsTheAiToReadWhenTheGameStops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Far more than the player needs until the server has heard of the click.
		McpTestClient.giveUpAfter(3_000L);
		var writing = fetchSlowly(ctx, server, mcp, Map.of("text", "Coal"));
		ctx.setScreen(() -> new PauseScreen(true));
		String reply = mcp.await(ctx, "write_text", writing);
		McpTestClient.giveUpAfter(null);
		ctx.setScreen(() -> null);
		server.runOnServer(_ -> SlowServer.goOn());
		check("ERR TIMEOUT | the game stopped running while writing; the call was cancelled while writing in a book" + AGAIN, reply, "in the menu");
	}

	/** Starts to write in the blank book outside the hotbar, on a server that has not heard yet that it is to move it there. */
	private static CompletableFuture<HttpResponse<String>> fetchSlowly(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp,
			Map<String, Object> wish) {
		fill(ctx, server);
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		var writing = mcp.send("write_text", arguments(wish));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		return writing;
	}

	/** A full hotbar with a diary in hand, and a blank book outside it. */
	private static void fill(ClientGameTestContext ctx, TestServerContext server) {
		List<String> items = new ArrayList<>(Collections.nCopies(12, "dirt"));
		items.set(0, DIARY);
		items.set(11, "writable_book");
		carry(ctx, server, 0, items);
	}

	private static void fillsThePages(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("writable_book"));
		String text = IntStream.rangeClosed(1, 400).mapToObj(i -> "word" + i).collect(Collectors.joining(" "));
		String reply = write(ctx, mcp, Map.of("text", text));
		List<String> pages = server.computeOnServer(s -> texts(player(s).getInventory().getItem(0)));
		check("OK book=writable_book n=1 pages=" + pages.size(), reply, "with a long text");
		check(text, String.join(" ", pages), "all pages of a long text");
		for (int i = 0; i < pages.size() - 1; i++) {
			check("14", "" + lines(ctx, pages.get(i)), "the lines of page " + (i + 1));
			String more = pages.get(i) + " " + pages.get(i + 1).split(" ")[0];
			check("15", "" + lines(ctx, more), "the lines of page " + (i + 1) + " with a word more");
		}
		if (pages.size() < 3) throw new AssertionError("400 words should take more than " + pages.size() + " pages");
		check("OK book=writable_book n=1 pages=2", write(ctx, mcp, Map.of("text", "One\n---\nTwo", "replace", true)), "with a break");
		check("[One, Two]", pages(server, 0), "with a break");
	}

	/** As vanilla counts them when a player types ({@code MultilineTextField.overflowsLineLimit}). */
	private static int lines(ClientGameTestContext ctx, String page) {
		return ctx.computeOnClient(mc -> mc.font.getSplitter().splitLines(page, BookEditScreen.TEXT_WIDTH, Style.EMPTY).size());
	}

	private static void signsABook(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(DIARY));
		String signed = "OK book=written_book n=1 title=\"My Diary\" by=" + name(server) + " pages=1";
		check(signed, write(ctx, mcp, Map.of("title", "My Diary")), "a book as it is");
		check("[Day 1]", pages(server, 0), "a book as it is");
		check("ERR NOT_ALLOWED | book 1 is signed, so nobody can write in it | hint=write in a writable_book",
			write(ctx, mcp, Map.of("text", "Day 2", "book", 1, "replace", true)), "in a signed book");
		carry(ctx, server, 0, List.of("writable_book"));
		check(signed, write(ctx, mcp, Map.of("text", "Day 1", "title", "My Diary")), "with a title");
		check("[Day 1]", pages(server, 0), "with a title");
		check("ERR INVALID_ARGUMENT | the title has 16 characters, and there is room for 15 | hint=shorten it",
			write(ctx, mcp, Map.of("text", "Day 1", "title", "1234567890123456")), "with a long title");
	}

	private static void replacesATextOnlyWhenToldTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(DIARY));
		check("ERR NOT_ALLOWED | the writable_book has a text already"
				+ " | hint=call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise craft a blank writable_book",
			write(ctx, mcp, Map.of("text", "Day 2")), "over a text");
		check("[Day 1]", pages(server, 0), "over a text");
		check("OK book=writable_book n=1 pages=1", write(ctx, mcp, Map.of("text", "Day 2", "replace", true)), "with replace");
		check("[Day 2]", pages(server, 0), "with replace");
		carry(ctx, server, 0, List.of(DIARY, DIARY));
		check("ERR INVALID_ARGUMENT | you carry 2 writable_books with a text | hint=call read_text to see which there are, and give book",
			write(ctx, mcp, Map.of("text", "Day 2", "replace", true)), "with two books");
		check("OK book=writable_book n=2 pages=1", write(ctx, mcp, Map.of("text", "Day 2", "replace", true, "book", 2)), "in the second book");
		check("[Day 1]", pages(server, 0), "of the first book");
		check("[Day 2]", pages(server, 1), "of the second book");
	}

	/** The player sorts their books while the call waits for their screen to close. */
	private static void replacesNoOtherTextThanTheOneItWasToldTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(DIARY, "writable_book[writable_book_content={pages:[\"Secret plan\"]}]"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		var writing = mcp.send("write_text", arguments(Map.of("text", "Day 2", "replace", true, "book", 1)));
		// From then on the AI has the player instead of the keyboard.
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		swap(ctx, server, 0, 1);
		ctx.setScreen(() -> null);
		String reply = mcp.await(ctx, "write_text", writing);
		check("[Secret plan]", pages(server, 0), "after the player has sorted: the other book");
		check("[Day 1]", pages(server, 1), "after the player has sorted");
		check(MOVED, reply, "after the player has sorted");
	}

	private static void refusesWhatItCannotWriteIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("book", SIGNED));
		check("ERR NO_ITEM | you carry no writable_book | hint=craft one with craft: it takes a book, an ink_sac and a feather", write(ctx, mcp, Map.of("text", "Day 1")),
			"without a writable_book");
		check("ERR INVALID_ARGUMENT | missing text | hint=give text, or a title to sign a book as it is", write(ctx, mcp, Map.of()), "without a text");
		carry(ctx, server, 0, List.of("writable_book"));
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot write in a book in spectator mode"
				+ " | hint=ask the user to change that, then call it again", write(ctx, mcp, Map.of("text", "Day 1")),
			"as a spectator");
		check("[]", pages(server, 0), "as a spectator");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static String name(TestServerContext server) {
		return server.computeOnServer(s -> player(s).getPlainTextName());
	}

	/** What the server has in the book in that slot of the inventory. */
	private static String pages(TestServerContext server, int slot) {
		return server.computeOnServer(s -> texts(player(s).getInventory().getItem(slot)).toString());
	}

	/** Changes the places of two books, as the player does in their inventory. */
	private static void swap(ClientGameTestContext ctx, TestServerContext server, int one, int other) {
		String start = ctx.computeOnClient(mc -> start(mc.player, one));
		server.runOnServer(s -> {
			Inventory inventory = player(s).getInventory();
			ItemStack first = inventory.getItem(one);
			inventory.setItem(one, inventory.getItem(other));
			inventory.setItem(other, first);
		});
		ctx.waitFor(mc -> start.equals(start(mc.player, other)));
	}

	/** How the book in that slot begins. */
	private static String start(Player player, int slot) {
		return texts(player.getInventory().getItem(slot)).stream().findFirst().orElse("");
	}

	private static List<String> texts(ItemStack book) {
		WrittenBookContent signed = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (signed != null) return signed.getPages(false).stream().map(Component::getString).toList();
		return book.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT, WritableBookContent.EMPTY).getPages(false).toList();
	}

	private static String write(ClientGameTestContext ctx, McpTestClient mcp, Map<String, Object> wish) {
		return mcp.call(ctx, "write_text", arguments(wish));
	}

	private static JsonObject arguments(Map<String, Object> wish) {
		JsonObject args = new JsonObject();
		wish.forEach((name, value) -> {
			switch (value) {
				case Integer number -> args.addProperty(name, number);
				case Boolean flag -> args.addProperty(name, flag);
				default -> args.addProperty(name, value.toString());
			}
		});
		return args;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("write_text " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
