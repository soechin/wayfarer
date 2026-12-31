package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import wayfarer.client.PauseControls;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** cut_stone lists what can be made, cuts all or nothing, and gives everything back whatever happens. */
public class CutStoneGameTest implements FabricClientGameTest {
	private static final String LOOK = " | hint=call get_status to see what you carry";
	private static final String PAUSED = "ERR PAUSED | the user paused you while using the stonecutter at " + text(FLOOR);
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	private static final String MAYBE = "; you took the stone_slab, so it may be done already; it is not if you still carry 7 stone";
	private static final String KNOWN = "; before that 5 stone became 10 stone_slab";
	private static final String DONE = "OK made=stone_slab n=10 carry=10 cut=stone used=5 left=2";
	private static final String FEWER = " | hint=cut fewer, or get more first; blocks with a name do not count";
	private static final String ROOM = " | hint=cut fewer, or put in, place or drop something you carry first";

	/** Whether the server lets players use blocks, as a protected area does not. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseBlockCallback.EVENT.register((_, level, _, _) -> level.isClientSide() || serverAllows ? InteractionResult.PASS : InteractionResult.FAIL);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			listsWhatCanBeMade(ctx, server, mcp);
			cutsTheSmallestStacksFirst(ctx, server, mcp);
			cutsAWholeStack(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			needsRoomForEverything(ctx, server, mcp);
			saysWhatCannotBeCut(ctx, server, mcp);
			needsAStonecutter(ctx, server, mcp);
			waitsForASlowServer(ctx, server, mcp);
			saysHowMuchIsCutWhenTheRoomIsGone(ctx, server, mcp);
			saysWhatFellOnTheGround(ctx, server, mcp);
			saysWhenTheServerIsSilentOrRefuses(ctx, server, mcp);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeDoneRightAfterTaking(ctx, server, mcp);
		}
	}

	private static void listsWhatCanBeMade(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("stone 64", "stone[custom_name=\"mine\"]", "stone 3"));
		// Vanilla: the stonecutting recipes with stone.
		check("OK item=stone carried=67\nresults\n- chiseled_stone_bricks n=1\n- cobblestone n=1\n- cobblestone_slab n=2\n- cobblestone_stairs n=1"
			+ "\n- cobblestone_wall n=1\n- stone_brick_slab n=2\n- stone_brick_stairs n=1\n- stone_brick_wall n=1\n- stone_bricks n=1\n- stone_slab n=2"
			+ "\n- stone_stairs n=1", cut(ctx, mcp, "stone", null, null), "without a result");
		check("OK item=copper_block carried=0\nresults\n- chiseled_copper n=4\n- copper_grate n=4\n- cut_copper n=4\n- cut_copper_slab n=8\n- cut_copper_stairs n=4",
			cut(ctx, mcp, "minecraft:copper_block", null, null), "without a result, for what the player does not carry");
		check("OK item=white_concrete carried=0\nresults\n- white_concrete_slab n=2\n- white_concrete_stairs n=1", cut(ctx, mcp, "white_concrete", null, null),
			"without a result, for concrete");
		check("OK item=packed_ice carried=0\nresults\n- chiseled_packed_ice n=1\n- packed_ice_brick_slab n=2\n- packed_ice_brick_stairs n=1"
			+ "\n- packed_ice_brick_wall n=1\n- packed_ice_bricks n=1", cut(ctx, mcp, "packed_ice", null, null), "without a result, for packed ice");
		expectCarried(ctx, server, "stone 68", "after the lists");
		clear(ctx, server);
	}

	private static void cutsTheSmallestStacksFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("stone 64", "stone[custom_name=\"mine\"]", "stone 3"));
		holdMouse(ctx, false);
		check("OK made=stone_slab n=10 carry=10 cut=stone used=5 left=62", cut(ctx, mcp, "stone", "minecraft:stone_slab", 5), "with five out of two stacks");
		expectCarried(ctx, server, "stone 63, stone_slab 10", "after cutting five");
		check("62 1", server.computeOnServer(s -> player(s).getInventory().getItem(0).getCount() + " " + player(s).getInventory().getItem(1).getCount()),
			"the large stack and the renamed one");
		checkKeyboard(ctx, "after cutting");
		checkNoScreen(ctx, false, "cutting");
		check("OK made=stone_brick_stairs n=1 carry=1 cut=stone used=1 left=61", cut(ctx, mcp, "stone", "stone_brick_stairs", null), "without a count");
		check("OK made=stone_slab n=2 carry=12 cut=stone used=1 left=60", cut(ctx, mcp, "stone", "stone_slab", 1), "with more of the same");
		expectCarried(ctx, server, "stone 61, stone_brick_stairs 1, stone_slab 12", "after cutting three times");
		clear(ctx, server);
	}

	private static void cutsAWholeStack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("copper_block 40", "copper_block 40"));
		check("OK made=cut_copper_slab n=512 carry=512 cut=copper_block used=64 left=16", cut(ctx, mcp, "copper_block", "cut_copper_slab", 64), "with a whole stack");
		expectCarried(ctx, server, "copper_block 16, cut_copper_slab 512", "after cutting a whole stack");
		clear(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("stone 4", "stone[custom_name=\"mine\"] 9", "andesite[custom_name=\"mine\"] 9"));
		server.runCommand("item replace entity @a weapon.offhand with granite 9");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		check("ERR NO_ITEM | you carry only 4 of 5 stone" + FEWER, cut(ctx, mcp, "stone", "stone_slab", 5), "with one too few");
		check("ERR NO_ITEM | you carry no andesite in the inventory that may be cut" + FEWER, cut(ctx, mcp, "andesite", "andesite_slab", 1), "with only renamed ones");
		check("ERR NO_ITEM | you carry no granite in the inventory that may be cut" + FEWER, cut(ctx, mcp, "granite", "granite_slab", 1), "with some in the off hand");
		expectCarried(ctx, server, "andesite 9, stone 13", "after saying what is missing");
		server.runCommand("item replace entity @a weapon.offhand with air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty());
		clear(ctx, server);
	}

	private static void needsRoomForEverything(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		// Every slot is taken, and one more slab finds room.
		carry(ctx, server, 0, Stream.concat(Stream.of("stone 3", "stone_slab 63"), Collections.nCopies(34, "dirt 64").stream()).toList());
		check("ERR NOT_ALLOWED | you have room for only 1 of 4 stone_slab" + ROOM, cut(ctx, mcp, "stone", "stone_slab", 2), "with room for one slab");
		check("ERR NOT_ALLOWED | you have room for only 0 of 1 stone_bricks" + ROOM, cut(ctx, mcp, "stone", "stone_bricks", null), "without room");
		expectCarried(ctx, server, "dirt 2176, stone 3, stone_slab 63", "after refusing for want of room");
		// The last stone leaves its slot.
		check("OK made=stone_slab n=6 carry=69 cut=stone used=3 left=0" + InventoryFullGameTest.FULL, cut(ctx, mcp, "stone", "stone_slab", 3),
			"when the blocks make room");
		expectCarried(ctx, server, "dirt 2176, stone_slab 69", "when the blocks make room");
		clear(ctx, server);
	}

	private static void saysWhatCannotBeCut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("dirt 5", "stone 5"));
		String nothing = "ERR NO_RECIPE | a stonecutter makes nothing out of dirt"
			+ " | hint=call craft for this one; a stonecutter takes for example stone, bricks, copper, concrete and packed_ice";
		check(nothing, cut(ctx, mcp, "dirt", null, null), "with a list for dirt");
		check(nothing, cut(ctx, mcp, "dirt", "stone_slab", 1), "with dirt");
		check("ERR NO_RECIPE | a stonecutter does not make oak_slab out of stone | hint=call cut_stone without result to see what it makes of stone",
			cut(ctx, mcp, "stone", "oak_slab", 1), "with a wrong result");
		check("ERR INVALID_ARGUMENT | there is no item stones" + BlockScene.NO_SUCH_ITEM, cut(ctx, mcp, "stones", null, null), "with a wrong block");
		check("ERR INVALID_ARGUMENT | there is no item slab" + BlockScene.NO_SUCH_ITEM, cut(ctx, mcp, "stone", "slab", 1), "with a result that does not exist");
		check("ERR INVALID_ARGUMENT | count needs result, which says what to make", cut(ctx, mcp, "stone", null, 1), "with a count alone");
		for (int count : new int[]{0, 65}) {
			check("ERR INVALID_ARGUMENT | count must be from 1 to 64", cut(ctx, mcp, "stone", "stone_slab", count), "with " + count);
		}
		expectCarried(ctx, server, "dirt 5, stone 5", "after refusing what cannot be cut");
		clear(ctx, server);
	}

	private static void needsAStonecutter(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone 7"));
		check("ERR CANNOT_REACH | there is no stonecutter at " + text(FLOOR) + ", but air | hint=name the position of a stonecutter, or place one with place_block",
			cut(ctx, mcp, "stone", null, null), "without a stonecutter");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "stonecutter");
		JsonObject away = arguments("stone", null, null);
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK ", mcp.call(ctx, "cut_stone", away), "cut_stone from afar");
		place(ctx, server, FLOOR, "stonecutter");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a stonecutter in spectator mode"
				+ " | hint=ask the user to change that, then call it again", slabs(ctx, mcp), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		serverAllows = false;
		try {
			check("ERR NOT_CUT | the stonecutter did not open" + LOOK, slabs(ctx, mcp), "in a protected area");
		} finally {
			serverAllows = true;
		}
		expectCut(ctx, server, false, "after a server that does not open it");
		clear(ctx, server);
	}

	/** Over a slow connection, the client hears of dirt that the player picks up before the server has cut anything. That is no answer. */
	private static void waitsForASlowServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String reply = pickUpMeanwhile(ctx, server, mcp, List.of("stone 7"), Items.DIRT.getDefaultInstance());
		check(DONE, reply, "when it takes long to cut");
		expectCarried(ctx, server, "dirt 1, stone 2, stone_slab 10", "when it takes long to cut");
		clear(ctx, server);
	}

	private static void saysHowMuchIsCutWhenTheRoomIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> full = Collections.nCopies(33, "dirt 64");
		// The dirt takes the last free slot, and there is room for four slabs.
		String partly = pickUpMeanwhile(ctx, server, mcp, Stream.concat(Stream.of("stone 7", "stone_slab 60"), full.stream()).toList(), new ItemStack(Items.DIRT, 64));
		check("ERR NOT_CUT | only 2 of 5 stone are cut, into 4 stone_slab, because you picked up something and there was no room any more; "
			+ "some of it may lie on the ground | hint=make room with drop, then call cut_stone for the rest", partly, "when the room is gone meanwhile");
		expectCarried(ctx, server, "dirt 2176, stone 5, stone_slab 64", "when the room is gone meanwhile");
		clear(ctx, server);

		String none = pickUpMeanwhile(ctx, server, mcp, Stream.concat(Stream.of("stone 7", "stone_slab 64"), full.stream()).toList(), new ItemStack(Items.DIRT, 64));
		check("ERR NOT_CUT | the server did not do it, so nothing is cut; it may not allow it" + LOOK, none, "when there is no room at all any more");
		expectCarried(ctx, server, "dirt 2176, stone 7, stone_slab 64", "when there is no room at all any more");
		clear(ctx, server);
	}

	/** The room ends in the middle of what comes out of the last block, so all of them are cut, and one slab falls on the ground. */
	private static void saysWhatFellOnTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String fell = "ERR NOT_CUT | 5 stone became 10 stone_slab, but you picked up something and there was no room any more for 1 of them, "
			+ "which fell on the ground | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up";
		// The dirt takes the last free slot, and there is room for nine slabs.
		List<String> dirt = Collections.nCopies(33, "dirt 64");
		check(fell, pickUpMeanwhile(ctx, server, mcp, Stream.concat(Stream.of("stone 7", "stone_slab 55"), dirt.stream()).toList(), new ItemStack(Items.DIRT, 64)),
			"when the room for one slab is gone meanwhile");
		expectOneSlabOnTheGround(ctx, server, "when the room for one slab is gone meanwhile");
		// One slab more takes that room, too. It is none of those that were cut.
		List<String> full = Collections.nCopies(34, "dirt 64");
		check(fell, pickUpMeanwhile(ctx, server, mcp, Stream.concat(Stream.of("stone 7", "stone_slab 54"), full.stream()).toList(), new ItemStack(Items.STONE_SLAB)),
			"when the player picks up a slab meanwhile");
		expectOneSlabOnTheGround(ctx, server, "when the player picks up a slab meanwhile");
	}

	private static void expectOneSlabOnTheGround(ClientGameTestContext ctx, TestServerContext server, String when) {
		expectCarried(ctx, server, "dirt 2176, stone 2, stone_slab 64", when);
		check("1 minecraft:stone_slab", server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(5)).stream()
			.map(item -> item.getItem().toString()).collect(Collectors.joining(", "))), "what lies on the ground " + when);
		clear(ctx, server);
	}

	/** The reply for five stone into slabs when the server hears of taking them only after the player has picked up something. */
	private static String pickUpMeanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items, ItemStack found) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, items);
		server.runOnServer(_ -> SlowServer.holdFrom(slot -> slot == StonecutterMenu.RESULT_SLOT));
		var using = mcp.send("cut_stone", arguments("stone", "stone_slab", 5));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		server.runOnServer(s -> player(s).getInventory().add(found.copy()));
		// Half a second. The client knows of what was found after a tick.
		ctx.waitTicks(10);
		boolean early = using.isDone();
		server.runOnServer(_ -> SlowServer.goOn());
		String reply = mcp.await(ctx, "cut_stone", using);
		if (early) throw new AssertionError("cut_stone should not have answered before the server, but did with <" + reply + ">");
		return reply;
	}

	private static void saysWhenTheServerIsSilentOrRefuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String silent = "ERR NOT_CUT | the server did not answer; it may not allow using this stonecutter";
		Map<Runnable, String> servers = Map.of(() -> SlowServer.holdFrom(_ -> true), silent + LOOK,
			() -> SlowServer.holdFrom(slot -> slot == StonecutterMenu.RESULT_SLOT), silent + MAYBE + LOOK,
			SlowServer::refuseAll, "ERR NOT_CUT | the server put the items back; it may not allow using this stonecutter" + LOOK);
		servers.forEach((strict, expected) -> {
			place(ctx, server, FLOOR, "stonecutter");
			carry(ctx, server, 0, List.of("stone 7"));
			server.runOnServer(_ -> strict.run());
			String reply = slabs(ctx, mcp);
			// Vanilla ignores clicks into a menu that is closed by now.
			server.runOnServer(_ -> SlowServer.goOn());
			check(expected, reply, "when the server is silent or refuses");
			expectCut(ctx, server, false, "after <" + expected + ">");
			clear(ctx, server);
		});
	}

	/** B works while the stonecutter is open. Whenever that is, nothing is lost, and the reply says so if the stone can be cut already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("stone 7"));
		var using = mcp.send("cut_stone", arguments("stone", "stone_slab", 5));
		ctx.waitForScreen(StonecutterScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "cut_stone", using);
		String when = "when paused " + ticks + " ticks after the stonecutter opened";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		boolean cut = server.computeOnServer(s -> count(player(s), "stone_slab")) > 0;
		expectOneOf(cut ? List.of(PAUSED + MAYBE + RESUME, PAUSED + KNOWN + RESUME, DONE) : List.of(PAUSED + RESUME, PAUSED + MAYBE + RESUME), reply, when);
		expectCut(ctx, server, cut, when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	private static void saysThatItMayBeDoneRightAfterTaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "stonecutter");
		carry(ctx, server, 0, List.of("stone 7"));
		var using = mcp.send("cut_stone", arguments("stone", "stone_slab", 5));
		// The client closes the stonecutter before it hears of the slabs.
		while (!using.isDone() && server.computeOnServer(s -> count(player(s), "stone_slab")) == 0) ctx.waitTick();
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String reply = mcp.await(ctx, "cut_stone", using);
		String closed = "ERR NOT_CUT | the stonecutter was closed; the user did it, or it is out of reach or gone";
		String when = "when closed right after taking the slabs";
		expectOneOf(List.of(closed + MAYBE + LOOK, closed + KNOWN + LOOK, DONE), reply, when);
		ctx.waitTicks(2);
		expectCut(ctx, server, true, when);
		clear(ctx, server);
	}

	private static void expectOneOf(List<String> possible, String reply, String when) {
		if (!possible.contains(reply)) throw new AssertionError("cut_stone " + when + ": expected one of " + possible + " but was <" + reply + ">");
	}

	/** That the seven stone are as before, or five of them were cut. */
	private static void expectCut(ClientGameTestContext ctx, TestServerContext server, boolean cut, String when) {
		expectCarried(ctx, server, cut ? "stone 2, stone_slab 10" : "stone 7", when);
	}

	/** Five stone into slabs. */
	private static String slabs(ClientGameTestContext ctx, McpTestClient mcp) {
		return cut(ctx, mcp, "stone", "stone_slab", 5);
	}

	private static String cut(ClientGameTestContext ctx, McpTestClient mcp, String item, String result, Integer count) {
		String reply = mcp.call(ctx, "cut_stone", arguments(item, result, count));
		// Until the server has closed the stonecutter, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static JsonObject arguments(String item, String result, Integer count) {
		JsonObject o = target(FLOOR);
		o.addProperty("item", item);
		if (result != null) o.addProperty("result", result);
		if (count != null) o.addProperty("count", count);
		return o;
	}

	private static void check(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("cut_stone " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
