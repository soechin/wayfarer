package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.PauseControls;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockChanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.FRONT_TEXT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.awaitWhileUndone;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.target;
import static wayfarer.gametest.UseDriver.use;

/**
 * {@code use} in a real world: it takes water and lava with a bucket and pours them, whatever is in the crosshair, only where it
 * may, and says why it cannot.
 */
public class UseGameTest implements FabricClientGameTest {
	/** A hole in the floor in front of the player, so that what is poured does not flow away, and the one beside it. */
	private static final BlockPos HOLE = new BlockPos(0, Y, 2);
	private static final BlockPos BESIDE = HOLE.west();
	private static final String HOLE_TEXT = text(HOLE);
	private static final String AGAIN = " | hint=call use again; when that fails too, pick another place";
	/** Shorter than use waits for something in the way (60 ticks), and longer than it takes to use a bucket. */
	private static final int WAIT_TICKS = 20;
	/** As many as it takes to sneak, to look and to click. */
	private static final int TICKS_IN_A_FRAME = 3;

	/** Whether the server lets players use items, as a protected area does not. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseItemCallback.EVENT.register((_, level, _) -> level.isClientSide() || serverAllows ? InteractionResult.PASS : InteractionResult.FAIL);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			server.runCommand("fill -3 " + (Y - 1) + " -3 3 " + (Y - 1) + " 6 stone");
			takesWater(ctx, server, mcp);
			takesWaterThatFlowsBack(ctx, server, mcp);
			takesNoWaterThatFlows(ctx, server, mcp);
			namesWhatIsInFront(ctx, server, mcp);
			needsRoomForTheFullBucket(ctx, server, mcp);
			fillsBottles(ctx, server, mcp);
			poursWaterBesideAChest(ctx, server, mcp);
			poursThereWhenTheGameLags(ctx, server, mcp);
			makesObsidian(ctx, server, mcp);
			refusesWhatWouldFallOnThePlayer(ctx, server, mcp);
			refusesWhereItMayNotPour(ctx, server, mcp);
			listsWhatThePlayerCanUse(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			// After it, because water that has touched new obsidian flows some ticks later, also where water is placed again until then.
			waitsForAMob(ctx, server, mcp);
			saysWhenTheServerUndoesIt(ctx, server, mcp);
			poursNoWaterInTheNether(ctx, server, mcp);
		}
	}

	private static void takesWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = grabbed ? "with the mouse in the game" : "with the mouse free";
			holdMouse(ctx, grabbed);
			place(ctx, server, HOLE, "water");
			carry(ctx, server, 0, List.of("stick", "bucket"));
			var using = mcp.send("use", target("bucket", HOLE));
			while (!using.isDone()) {
				// As a player who moves the mouse would.
				ctx.runOnClient(mc -> mc.player.turn(200, 100));
				ctx.waitTick();
			}
			check("OK used=bucket pos=" + HOLE_TEXT + " now=air carry=water_bucket", mcp.await(ctx, "use", using), when);
			checkKeyboard(ctx, when);
			expectOnServer(server, HOLE, "air", when);
			expectCarried(ctx, server, "stick 1, water_bucket 1", when);
		}
		// The crosshair meets nothing here, not even behind the water.
		placeAsGenerated(ctx, server, FRONT, "water");
		carry(ctx, server, 0, List.of("bucket"));
		check("OK used=bucket pos=" + FRONT_TEXT + " now=air carry=water_bucket", use(ctx, mcp, "bucket", FRONT), "with nothing behind the water");
		expectOnServer(server, FRONT, "air", "with nothing behind the water");
		place(ctx, server, HOLE, "lava");
		carry(ctx, server, 0, List.of("bucket"));
		check("OK used=bucket pos=" + HOLE_TEXT + " now=air carry=lava_bucket", use(ctx, mcp, "bucket", HOLE), "on lava");
	}

	/**
	 * Between sources, water is back after some ticks. A client that lags gets that together with the answer to its click, which
	 * cannot be brought about here with a server that takes turns with it. So this does to the client what the packets do
	 * ({@code ClientPacketListener.handleBlockUpdate} and {@code handleBlockChangedAck}).
	 */
	private static void takesWaterThatFlowsBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "water");
		carry(ctx, server, 0, List.of("bucket"));
		BlockState water = ctx.computeOnClient(mc -> mc.level.getBlockState(HOLE));
		var using = mcp.send("use", target("bucket", HOLE));
		ctx.waitFor(mc -> {
			if (mc.level.getBlockState(HOLE).equals(water)) return false;
			int changed = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
			mc.level.setServerVerifiedBlockState(HOLE, Blocks.AIR.defaultBlockState(), changed);
			mc.level.handleBlockChangedAck(((BlockChanges) mc.level).wayfarer$lastSent());
			mc.level.setServerVerifiedBlockState(HOLE, water, changed);
			return true;
		});
		check("OK used=bucket pos=" + HOLE_TEXT + " now=air carry=water_bucket", mcp.await(ctx, "use", using), "on water that flows back");
	}

	private static void takesNoWaterThatFlows(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bucket"));
		place(ctx, server, HOLE, "air");
		place(ctx, server, BESIDE, "water");
		ctx.waitFor(mc -> !mc.level.getFluidState(HOLE).isEmpty());
		String hint = " | hint=use the bucket on a source that you see: water at " + text(BESIDE);
		check("ERR NOT_ALLOWED | water at " + HOLE_TEXT + " flows, and a bucket takes only a source" + hint, use(ctx, mcp, "bucket", HOLE),
			"on water that flows");
		check("ERR NOT_ALLOWED | stone at " + text(HOLE.east()) + " is no source of water or lava" + hint, use(ctx, mcp, "bucket", HOLE.east()),
			"on stone");
		fillHoles(ctx, server);
	}

	private static void namesWhatIsInFront(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bucket", "water_bucket"));
		place(ctx, server, HOLE, "water");
		BlockPos wall = FLOOR.north();
		place(ctx, server, wall, "stone");
		check("ERR CANNOT_REACH | stone at " + text(wall) + " is in front of " + HOLE_TEXT
			+ " | hint=break that first with break_block, or go with goto to where you can see the block", use(ctx, mcp, "bucket", HOLE), "behind a stone");
		clear(ctx, server);
		// The water below does not flow up, so this one may be broken, too.
		place(ctx, server, FLOOR, "stone");
		check("ERR CANNOT_REACH | stone at " + text(FLOOR) + " is in front of " + HOLE_TEXT
			+ " | hint=break that first with break_block, or go with goto to where you can see the block", use(ctx, mcp, "bucket", HOLE), "below a stone");
		check("ERR NOT_ALLOWED | stone is already there | hint=name the empty place beside it instead, or break it first",
			use(ctx, mcp, "water_bucket", FLOOR), "on a stone above water");
		// To break one with water beside it is refused, because that would flow out.
		placeAsGenerated(ctx, server, FLOOR.east(), "water");
		check("ERR NOT_ALLOWED | stone is already there | hint=name the empty place beside it instead", use(ctx, mcp, "water_bucket", FLOOR),
			"on a stone beside water");
		clear(ctx, server);
		placeAsGenerated(ctx, server, FRONT, "water");
		placeAsGenerated(ctx, server, FRONT.north(), "water");
		check("ERR CANNOT_REACH | water at " + text(FRONT.north()) + " is in front of " + FRONT_TEXT
			+ " | hint=take that one instead, or go with goto to where you can see the one you want", use(ctx, mcp, "bucket", FRONT), "behind other water");
		clear(ctx, server);
	}

	private static void needsRoomForTheFullBucket(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "water");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stone_pickaxe"));
		items.set(3, "bucket 2");
		carry(ctx, server, 0, items);
		check("ERR NOT_USED | there is no room for water_bucket in the inventory | hint=make room with drop, then call it again",
			use(ctx, mcp, "bucket", HOLE), "with two buckets and no room");
		items.set(3, "bucket");
		carry(ctx, server, 0, items);
		// The first success since the inventory became full also tells of that.
		check("OK used=bucket pos=" + HOLE_TEXT + " now=air carry=water_bucket\nevents\n- inventory_full", use(ctx, mcp, "bucket", HOLE),
			"with one bucket and no room");
	}

	private static void fillsBottles(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String filled = "OK used=glass_bottle pos=" + HOLE_TEXT + " now=water carry=potion left=";
		place(ctx, server, HOLE, "water");
		carry(ctx, server, 0, List.of("stick", "glass_bottle 4"));
		check(filled + 3, use(ctx, mcp, "glass_bottle", HOLE), "with four bottles");
		check(filled.replace(" pos", " n=3 pos") + 0, use(ctx, mcp, "glass_bottle", HOLE, 5), "until every bottle is full");
		expectOnServer(server, HOLE, "water", "with bottles");
		expectCarried(ctx, server, "potion 4, stick 1", "with bottles");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stone_pickaxe"));
		items.set(3, "glass_bottle 2");
		carry(ctx, server, 0, items);
		check("ERR NOT_USED | there is no room for potion in the inventory | hint=make room with drop, then call it again",
			use(ctx, mcp, "glass_bottle", HOLE), "with two bottles and no room");

		carry(ctx, server, 0, List.of("glass_bottle"));
		place(ctx, server, HOLE, "lava");
		check("ERR NOT_ALLOWED | lava at " + HOLE_TEXT + " is no source of water | hint=call get_surroundings: it tells where water is",
			use(ctx, mcp, "glass_bottle", HOLE), "with a bottle on lava");
		place(ctx, server, HOLE, "air");
		place(ctx, server, BESIDE, "water");
		ctx.waitFor(mc -> !mc.level.getFluidState(HOLE).isEmpty());
		check("ERR NOT_ALLOWED | water at " + HOLE_TEXT + " flows, and a glass_bottle takes only a source"
			+ " | hint=use the glass_bottle on a source that you see: water at " + text(BESIDE), use(ctx, mcp, "glass_bottle", HOLE), "with a bottle on water that flows");
		fillHoles(ctx, server);
	}

	/** The chest would take the water in, or open. */
	private static void poursWaterBesideAChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "air");
		BlockPos chest = HOLE.south();
		place(ctx, server, chest, "chest");
		carry(ctx, server, 0, List.of("water_bucket"));
		holdMouse(ctx, true);
		check("OK used=water_bucket pos=" + HOLE_TEXT + " now=water carry=bucket", use(ctx, mcp, "water_bucket", HOLE), "beside a chest");
		ctx.waitTicks(2);
		checkNoScreen(ctx, true, "after pouring water beside a chest");
		expectOnServer(server, HOLE, "water", "beside a chest");
		if (server.computeOnServer(s -> s.overworld().getBlockState(chest).getValue(BlockStateProperties.WATERLOGGED))) {
			throw new AssertionError("the water should not be in the chest");
		}
		expectCarried(ctx, server, "bucket 1", "after pouring water");
		fillHoles(ctx, server);
	}

	/**
	 * At 10 frames a second, to which vanilla goes down when nobody touches the mouse or keyboard for 10 minutes, the client does several
	 * ticks in a row, and the server gets all that they send at once. So it hears of the click before it has lowered the eyes of the player
	 * who sneaks, and looks from there for what the bucket meets.
	 */
	private static void poursThereWhenTheGameLags(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos far = FLOOR.south();
		carry(ctx, server, 0, List.of("water_bucket"));
		var using = mcp.send("use", target("water_bucket", far));
		ctx.runOnClient(mc -> {
			mc.managedBlock(() -> mc.player.input instanceof SneakInput);
			for (int i = 0; i < TICKS_IN_A_FRAME; i++) mc.tick();
		});
		check("OK used=water_bucket pos=" + text(far) + " now=water carry=bucket", mcp.await(ctx, "use", using), "when the game lags");
		clear(ctx, server);
	}

	private static void makesObsidian(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Both holes before there is water, which would be in the second one before the client has seen it empty.
		place(ctx, server, HOLE, "air");
		place(ctx, server, HOLE.east(), "air");
		placeAsGenerated(ctx, server, BESIDE, "lava");
		carry(ctx, server, 0, List.of("water_bucket", "lava_bucket"));
		check("OK used=water_bucket pos=" + HOLE_TEXT + " now=water carry=bucket", use(ctx, mcp, "water_bucket", HOLE), "beside lava");
		expectOnServer(server, BESIDE, "obsidian", "beside poured water");
		ctx.waitFor(mc -> !mc.level.getFluidState(HOLE.east()).isEmpty());
		check("OK used=lava_bucket pos=" + text(HOLE.east()) + " now=obsidian carry=bucket", use(ctx, mcp, "lava_bucket", HOLE.east()),
			"beside water");
		expectOnServer(server, HOLE.east(), "obsidian", "poured lava beside water");
		fillHoles(ctx, server);
	}

	/** A cave ceiling of gravel from above the head to beside the water. It floats until a block beside it changes. */
	private static void refusesWhatWouldFallOnThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bucket"));
		BlockPos ceiling = new BlockPos(0, FEET + 3, 0);
		placeAsGenerated(ctx, server, ceiling, "gravel");
		placeAsGenerated(ctx, server, ceiling.south(), "gravel");
		placeAsGenerated(ctx, server, ceiling.south(2), "water");
		check("ERR NOT_ALLOWED | gravel at " + text(ceiling) + " would fall on you | hint=pick another place", use(ctx, mcp, "bucket", ceiling.south(2)),
			"on water that holds up gravel");
		clear(ctx, server);
	}

	private static void refusesWhereItMayNotPour(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("water_bucket", "lava_bucket"));
		check("ERR NOT_ALLOWED | the lava would not turn into obsidian there, but flow on and burn things"
			+ " | hint=pour it where water is right above the place or on one of its four sides", use(ctx, mcp, "lava_bucket", FLOOR), "without water");
		place(ctx, server, FLOOR, "snow");
		check("ERR CANNOT_REACH | snow at " + text(FLOOR) + " covers what the water would be poured against | hint=break it first, or pick another place",
			use(ctx, mcp, "water_bucket", FLOOR), "on snow");
		place(ctx, server, FLOOR, "torch");
		check("ERR NOT_ALLOWED | torch is already there | hint=name the empty place beside it instead, or break it first",
			use(ctx, mcp, "water_bucket", FLOOR), "on a torch");
		clear(ctx, server);
		place(ctx, server, HOLE, "water");
		check("ERR NOT_ALLOWED | water is already there | hint=pick another place", use(ctx, mcp, "water_bucket", HOLE), "on water");
		place(ctx, server, HOLE, "lava");
		check("ERR NOT_ALLOWED | the water would take the place of the lava there and make no obsidian of it"
			+ " | hint=pour it beside or above the lava, which turns the lava into obsidian", use(ctx, mcp, "water_bucket", HOLE), "on lava");
		fillHoles(ctx, server);
		// It would become obsidian, but only once it has burned the player.
		BlockPos feet = new BlockPos(0, FEET, 0);
		placeAsGenerated(ctx, server, feet.south(), "water");
		check("ERR NOT_ALLOWED | you are in that place, and lava would hurt you | hint=pick another place", use(ctx, mcp, "lava_bucket", feet),
			"on the player");
		clear(ctx, server);
	}

	private static void listsWhatThePlayerCanUse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bucket", "dirt", "iron_helmet"));
		check("ERR NO_ITEM | you carry no water_bucket; you carry to use: bucket | hint=use one of those, or get it first",
			use(ctx, mcp, "water_bucket", FLOOR), "without a water bucket");
		String others = "; of what you carry it works with: bucket | hint=";
		check("ERR INVALID_ARGUMENT | use does not work with dirt" + others + "call place_block for it", use(ctx, mcp, "dirt", FLOOR), "with a block");
		check("ERR INVALID_ARGUMENT | use does not work with iron_helmet" + others + "call equip for it", use(ctx, mcp, "iron_helmet", FLOOR), "with armor");
	}

	/** The lava turns into a block, which must not bury the villager. */
	private static void waitsForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "air");
		placeAsGenerated(ctx, server, BESIDE, "water");
		carry(ctx, server, 0, List.of("lava_bucket"));
		summonVillager(ctx, server, HOLE);
		check("ERR NOT_USED | something is in the way of using lava_bucket at " + HOLE_TEXT + ", such as a mob" + AGAIN,
			use(ctx, mcp, "lava_bucket", HOLE), "where a villager stands");
		expectOnServer(server, HOLE, "air", "where a villager stands");
		var using = mcp.send("use", target("lava_bucket", HOLE));
		ctx.waitTicks(WAIT_TICKS);
		if (using.isDone()) throw new AssertionError("use should wait for the villager to go away");
		removeVillager(ctx, server, HOLE);
		check("OK used=lava_bucket pos=" + HOLE_TEXT + " now=obsidian carry=bucket", mcp.await(ctx, "use", using), "once the villager is gone");
		fillHoles(ctx, server);
	}

	/** While it waits for a villager to go away. */
	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "air");
		placeAsGenerated(ctx, server, BESIDE, "water");
		carry(ctx, server, 0, List.of("lava_bucket"));
		summonVillager(ctx, server, HOLE);
		var using = mcp.send("use", target("lava_bucket", HOLE));
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while using lava_bucket at " + HOLE_TEXT
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "use", using), "when paused");
		checkKeyboard(ctx, "after pausing");
		removeVillager(ctx, server, HOLE);
		ctx.waitTicks(WAIT_TICKS);
		expectOnServer(server, HOLE, "air", "a paused AI should pour nothing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		fillHoles(ctx, server);
	}

	private static void saysWhenTheServerUndoesIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HOLE, "water");
		String undone = "ERR NOT_USED | the server undid using bucket at " + HOLE_TEXT + "; it may not allow it here" + AGAIN;
		serverAllows = false;
		try {
			carry(ctx, server, 0, List.of("bucket"));
			check(undone, use(ctx, mcp, "bucket", HOLE), "in a protected area");
			carry(ctx, server, 0, List.of("bucket"));
			check(undone, awaitWhileUndone(ctx, mcp, "use", mcp.send("use", target("bucket", HOLE)), HOLE), "in a protected area nearby");
			// The client fills it by itself first.
			carry(ctx, server, 0, List.of("glass_bottle"));
			check(undone.replace("bucket", "glass_bottle"), use(ctx, mcp, "glass_bottle", HOLE), "with a bottle in a protected area");
		} finally {
			serverAllows = true;
		}
	}

	private static void poursNoWaterInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("water_bucket"));
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		BlockPos beside = ctx.computeOnClient(mc -> mc.player.blockPosition().south());
		check("ERR NOT_ALLOWED | water evaporates at once in this dimension | hint=use it in the overworld", use(ctx, mcp, "water_bucket", beside),
			"in the nether");
	}

	/** Closes the holes in the floor again. */
	private static void fillHoles(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -3 " + Y + " -3 3 " + Y + " 6 stone");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-3, Y, -3, 3, Y, 6).allMatch(pos -> mc.level.getBlockState(pos).is(Blocks.STONE)));
	}
}
