package wayfarer.gametest;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BuildScene.SIDE;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.fill;

/** {@code build} places nothing that keeps the player from what is still to come, helper blocks included, and does not hold up the game to find that out. */
public class BuildOrderGameTest implements FabricClientGameTest {
	/**
	 * Design choice: longer than this no tick of the game may take, in milliseconds. Measured with three games at the same time: 210 at most, and 800 to 1,130
	 * when every place was looked at anew for each question. Cost: the game can stutter without this test noticing.
	 */
	private static final long LONGEST = 500;

	private static volatile long begun;
	private static volatile long longest;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		Identifier first = Identifier.fromNamespaceAndPath("wayfarer", "before_all");
		ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		ClientTickEvents.START_CLIENT_TICK.register(first, _ -> begun = System.nanoTime());
		ClientTickEvents.END_CLIENT_TICK.register(_ -> longest = Math.max(longest, System.nanoTime() - begun));
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			gabledRoof(ctx, server, mcp);
			goesUpForTheRoofOnce(ctx, server, mcp);
			finishesOneLampPostFirst(ctx, server, mcp);
			finishesOnePierFirst(ctx, server, mcp);
			goesOnWithTheNearestPost(ctx, server, mcp);
			stepsOntoWhatIsBesideTheDesign(ctx, server, mcp);
			keepsRoomForTheHead(ctx, server, mcp);
			ladderToTheUpperFloor(ctx, server, mcp);
			ladderThroughClosedRooms(ctx, server, mcp);
			staysOutsideOfARoomThatLacksSomething(ctx, server, mcp);
			lampInAClosedRoom(ctx, server, mcp);
			lampsInAClosedTower(ctx, server, mcp);
			doorBetweenRoomsWithoutAWayIn(ctx, server, mcp);
			keepsTheWayOverARoof(ctx, server, mcp);
			keepsTheWayIntoARoomUpThere(ctx, server, mcp);
			cellar(ctx, server, mcp);
			furnaceWithItsFrontToAWall(ctx, server, mcp);
			looksIntoAHallWithoutHoldingTheGame(ctx, server, mcp);
			looksOverAGapWithoutHoldingTheGame(ctx, server, mcp);
		}
	}

	/**
	 * The edge of a roof leads up to the row that is still missing, as after an earlier part of a design. It begins outside of the box around that row. From one
	 * pillar only a part of the row is in reach, so whoever stayed on top of it would need several.
	 */
	private static void stepsOntoWhatIsBesideTheDesign(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 9);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		String roof = "stone at=-12..12,251..263,-1;-12..12,259,0..1;-12..12,258,1..2;-12..12,257,2..3";
		fill(server, new BlockPos(-12, FEET, -1), new BlockPos(12, 263, -1), "stone");
		for (int step = 0; step < 3; step++) fill(server, new BlockPos(-12, 259 - step, step), new BlockPos(12, 259 - step, step + 1), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(12, 257, 3)).is(Blocks.STONE));
		String row = "oak_planks at=-6..6,260,0";
		checkFinished(13, once(ctx, mcp, row, "a row above the edge of a roof"), "a row above the edge of a roof");
		checkThere(server, "a row above the edge of a roof", roof, row);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/**
	 * On the edge of a step, the player still sneaks from the first block when it is the turn of the one over their head, which only just fits there then.
	 * Whoever has it over them can neither stand up nor go on up the stairs, to where the last one belongs.
	 */
	private static void keepsRoomForTheHead(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		fill(server, new BlockPos(2, FEET, 0), new BlockPos(9, 251, 0), "stone");
		fill(server, new BlockPos(3, 252, 0), new BlockPos(9, 252, 0), "stone");
		fill(server, new BlockPos(4, 253, 0), new BlockPos(9, 253, 0), "stone");
		fill(server, new BlockPos(0, FEET, 1), new BlockPos(3, 255, 1), "stone");
		for (int step = 0; step < 3; step++) server.runCommand("setblock " + (1 + step) + " " + (FEET + step) + " 0 oak_stairs[facing=east]");
		server.runCommand("tp @a 1.9 252.5 0.5");
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == 252.5 && mc.level.getBlockState(new BlockPos(3, 253, 0)).is(Blocks.OAK_STAIRS));
		String scene = "stone at=2..9,251,0;3..9,252,0;4..9,253,0;0..3,251..255,1\noak_stairs[facing=east] at=1,251,0;2,252,0;3,253,0";
		String design = "oak_planks at=1,251,-2;1,254,0;9,254,0";
		checkFinished(3, mcp.call(ctx, "build", blocks(design)), "over the head on stairs");
		checkThere(server, "over the head on stairs", scene, design);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** Its stairs hang on each other, and each is seen only as long as others are missing. Helper blocks beside them have to come out again. */
	private static void gabledRoof(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 38", "oak_stairs 20", "oak_slab 5", "oak_door 1", "dirt 8"));
		String hut = """
			oak_planks at=-2..2,251..252,-2..2
			open at=-1..1,251..252,-1..1
			oak_planks at=-1..1,253,-2;-1..1,253,2;0,254,-2;0,254,2
			oak_stairs[facing=east] at=-2,253,-2..2;-1,254,-2..2
			oak_stairs[facing=west] at=2,253,-2..2;1,254,-2..2
			oak_slab at=0,255,-2..2
			oak_door[facing=south] at=0,251,-2""";
		checkFinished(64, mcp.call(ctx, "build", blocks(hut)), "a hut with a gabled roof");
		checkThere(server, "a hut with a gabled roof", hut);
		digAsUsual(ctx, server);
	}

	/** The corners and edges of the walls and the roof are done from where the player is, instead of from a pillar of their own for each of them. */
	private static void goesUpForTheRoofOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 7);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("cobblestone 35", "oak_planks 64", "oak_planks 64", "glass 2", "oak_door 1", "dirt 13"));
		String house = """
			cobblestone at=-2..2,251,-3..3
			oak_planks at=-2..2,252..256,-3..3
			open at=-1..1,252..255,-2..2
			glass at=-2,253,0;2,253,0
			oak_door[facing=north] at=0,252,3""";
		checkFinished(149, once(ctx, mcp, house, "a house with a flat roof"), "a house with a flat roof");
		checkThere(server, "a house with a flat roof", house);
		digAsUsual(ctx, server);
	}

	/** The reply of {@code build} for this, for which the player has to go up once. */
	private static String once(ClientGameTestContext ctx, McpTestClient mcp, String design, String when) {
		var building = mcp.send("build", blocks(design));
		int up = 0;
		boolean wasUp = false;
		while (!building.isDone()) {
			ctx.waitTick();
			double feet = ctx.computeOnClient(mc -> mc.player.getY());
			// Halfway up the walls and higher there is no floor but the pillar and the building.
			if (feet > FEET + 3 && !wasUp) up++;
			wasUp = feet > FEET + 3 || wasUp && feet > FEET + 1;
		}
		String reply = mcp.await(ctx, "build", building);
		if (up != 1) throw new AssertionError(when + ": expected that the player goes up once, but they did " + up + " times");
		return reply;
	}

	/** Its lamp and the slab on that take a pillar, so that the player would need two of them for each post if they went to the other one in between. */
	private static void finishesOneLampPostFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_fence 6", "sea_lantern 2", "oak_slab 2", "dirt 8"));
		String posts = "oak_fence at=-8,251..253,0;8,251..253,0\nsea_lantern at=-8,254,0;8,254,0\noak_slab at=-8,255,0;8,255,0";
		var building = mcp.send("build", blocks(posts));
		while (!building.isDone()) {
			ctx.waitTick();
			boolean both = ctx.computeOnClient(mc -> Stream.of(-8, 8).allMatch(x -> !mc.level.isEmptyBlock(new BlockPos(x, FEET, 0)) && mc.level.isEmptyBlock(new BlockPos(x, FEET + 4, 0))));
			if (both) throw new AssertionError("two lamp posts: the second one has begun before the first one was finished");
		}
		checkFinished(10, mcp.await(ctx, "build", building), "two lamp posts");
		checkThere(server, "two lamp posts", posts);
		digAsUsual(ctx, server);
	}

	/** Whoever came down from the one halfway would need the same pillar once more for the rest of it. In creative mode, so that the blocks do for it. */
	private static void finishesOnePierFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		String piers = "stone_bricks at=-8,251..269,0;8,251..269,0";
		var building = mcp.send("build", blocks(piers));
		while (!building.isDone()) {
			ctx.waitTick();
			boolean both = ctx.computeOnClient(mc -> Stream.of(-8, 8).allMatch(x -> !mc.level.isEmptyBlock(new BlockPos(x, FEET, 0)) && mc.level.isEmptyBlock(new BlockPos(x, 269, 0))));
			if (both) throw new AssertionError("two piers: the second one has begun before the first one was finished");
		}
		checkFinished(38, mcp.await(ctx, "build", building), "two piers");
		checkThere(server, "two piers", piers);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** The one in the middle takes two helper blocks to stand on, because from the ground nobody sees the top of the stone below it. The one beyond it takes none. */
	private static void goesOnWithTheNearestPost(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 2);
		BlockPos middle = new BlockPos(0, FEET + 3, 0);
		BlockPos far = new BlockPos(8, FEET, 0);
		server.runCommand("fill 0 251 0 0 253 0 stone");
		carry(ctx, server, 0, List.of("iron_shovel", "cobblestone 6", "dirt 4"));
		String posts = "cobblestone at=-8,251..252,0;0,254..255,0;8,251..252,0";
		var building = mcp.send("build", blocks(posts));
		while (!building.isDone()) {
			ctx.waitTick();
			if (ctx.computeOnClient(mc -> mc.level.isEmptyBlock(middle) && !mc.level.isEmptyBlock(far))) throw new AssertionError("three posts: the player went past the one in the middle");
		}
		checkFinished(6, mcp.await(ctx, "build", building), "three posts");
		checkThere(server, "three posts", "stone at=0,251..253,0", posts);
	}

	/**
	 * From below, one piece of the ladder in the closed room above is only just in reach, and the one below it hides it. In creative mode, because in survival
	 * the hand does not get there at all, so that it is placed before the room is closed. Without commands, because with these nothing is built by hand.
	 */
	private static void ladderThroughClosedRooms(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -5);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		String tower = """
			oak_planks at=-3..3,251..262,-3;-3..3,251..262,3;-3,251..262,-2..2;3,251..262,-2..2;-2..2,254,-2..2;-2..2,258,-2..2;-2..2,262,-2..2
			ladder[facing=south] at=2,251..262,-2
			oak_door[facing=east] at=-3,251,0""";
		String reply = mcp.call(ctx, "build", blocks(tower));
		// One call can be too short for it.
		if (reply.contains(" stopped=time_up")) reply = mcp.call(ctx, "build", blocks(tower));
		if (!reply.startsWith("OK ") || reply.contains(" left=")) throw new AssertionError("a ladder through closed rooms: " + reply);
		checkThere(server, "a ladder through closed rooms", tower);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/**
	 * {@code build} does not climb the ladder, so the player has to be out of the upper room before the way they came is closed. With {@code goto} they get up there
	 * again, to build on.
	 */
	private static void ladderToTheUpperFloor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 5);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 29", "ladder 3", "oak_door 1", "torch 1", "dirt 8"));
		String tower = """
			oak_planks at=-2..2,251..256,-2..1
			open at=-1..1,251..252,-1..0;-1..1,254..255,-1..0;-1,253,-1
			ladder[facing=south] at=-1,251..253,-1
			oak_door[facing=north] at=0,251,1
			wall_torch[facing=north] at=1,254,0""";
		checkFinished(98, mcp.call(ctx, "build", blocks(tower)), "a tower with a ladder");
		checkThere(server, "a tower with a ladder", tower);
		place(ctx, server, new BlockPos(1, 254, 0), "air");
		carry(ctx, server, 0, List.of("torch 1", "dirt 8"));
		check("OK pos=0,254,0", mcp.call(ctx, "goto", target(new BlockPos(0, 254, 0))), "up into the closed tower");
		checkFinished(1, mcp.call(ctx, "build", blocks("wall_torch[facing=north] at=1,254,0")), "a torch in the upper room");
		checkThere(server, "a torch in the upper room", tower);
		digAsUsual(ctx, server);
	}

	/** From inside, too, where they would be walled in without a way to the chest that they lack. */
	private static void staysOutsideOfARoomThatLacksSomething(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 9", "dirt 8"));
		String room = "oak_planks at=-2..2,251..254,-2..2\nopen at=-1..1,251..253,-1..1\nchest[facing=south] at=-1,251,-1";
		String reply = mcp.call(ctx, "build", blocks(room));
		checkStart("OK built=70 left=4 pos=", reply, "a room without its chest");
		checkEnd(" why=\"it would close the way to other blocks that are still to be placed, so it comes last\"\nmissing\n- chest n=1", reply, "a room without its chest");
		if (!reply.lines().findFirst().orElse("").endsWith(" hint=\"get what is missing, then call build again with the same arguments\"")) {
			throw new AssertionError("a room without its chest: the next step should be to get it, but was <" + reply + ">");
		}
		carry(ctx, server, 0, List.of("oak_planks 3", "chest 1", "dirt 8"));
		checkFinished(4, mcp.call(ctx, "build", blocks(room)), "the chest and the last planks");
		checkThere(server, "the chest and the last planks", room);
		digAsUsual(ctx, server);
	}

	/** It hangs from the roof, so it cannot come before that, and once the last gap is closed nobody gets at its place any more. */
	private static void lampInAClosedRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -5);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 9", "lantern 1", "dirt 15"));
		String room = "oak_planks at=-2..2,251..254,-2..2\nopen at=-1..1,251..253,-1..1\nlantern[hanging=true] at=0,253,0";
		checkFinished(74, mcp.call(ctx, "build", blocks(room)), "a room without a door, and its lamp");
		checkThere(server, "a room without a door, and its lamp", room);
		digAsUsual(ctx, server);
	}

	/** Each of them waits for the ceiling from which it hangs, and is there before the last gap of its room is closed. */
	private static void lampsInAClosedTower(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -5);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 64", "oak_planks 43", "lantern 3", "dirt 20"));
		String tower = """
			oak_planks at=-2..2,251..259,-2..2
			open at=-1..1,251..252,-1..1;-1..1,254..255,-1..1;-1..1,257..258,-1..1
			lantern[hanging=true] at=0,252,0;0,255,0;0,258,0""";
		checkFinished(174, mcp.call(ctx, "build", blocks(tower)), "three closed rooms with lamps");
		checkThere(server, "three closed rooms with lamps", tower);
		digAsUsual(ctx, server);
	}

	/** Doors come last, but this one is out of reach by then. */
	private static void doorBetweenRoomsWithoutAWayIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -5);
		digAtOnce(ctx, server);
		String house = "stone at=-3..3,251..253,-2..2";
		fill(server, new BlockPos(-3, FEET, -2), new BlockPos(3, FEET + 2, 2), "stone");
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 38", "oak_door 1", "dirt 15"));
		String rooms = "oak_planks at=-3..3,254..257,-2..2\nopen at=-2..-1,254..256,-1..1;1..2,254..256,-1..1\noak_door[facing=east] at=0,254,0";
		checkFinished(103, mcp.call(ctx, "build", blocks(rooms)), "a door between two rooms upstairs");
		checkThere(server, "a door between two rooms upstairs", house, rooms);
		digAsUsual(ctx, server);
	}

	/** Through a gap in the roof one gets into the hut, but nobody stands on the edge of the gap once it is closed. */
	private static void keepsTheWayOverARoof(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 6);
		fill(server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET + 3, 2), "stone");
		fill(server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 2, 1), "air");
		fill(server, new BlockPos(-1, FEET + 3, 1), new BlockPos(1, FEET + 3, 1), "air");
		for (int i = 0; i < 3; i++) place(ctx, server, new BlockPos(i - 1, FEET + i, 1), "oak_stairs[facing=east]");
		for (int i = 0; i < 4; i++) place(ctx, server, new BlockPos(i - 5, FEET + i, -3), "oak_stairs[facing=east]");
		carry(ctx, server, 0, List.of("oak_planks 3", "dirt 8"));
		String reply = mcp.call(ctx, "build", blocks("oak_planks at=-1..1,254,1\nchest[facing=south] at=-1,251,-1"));
		checkStart("OK built=1 left=3 pos=", reply, "a gap in a roof");
		checkEnd("\nmissing\n- chest n=1", reply, "a gap in a roof");
		mcp.call(ctx, "build", flag("forget"));
	}

	/**
	 * The last gap in its wall is the only way in, and beside the pillar over which one gets up there. So one gets at the gap before one is up. When the
	 * design is only what is missing, nothing of it is between the gap and the slabs inside.
	 */
	private static void keepsTheWayIntoARoomUpThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String room = "stone at=-3..3,257..260,-4..4\nopen at=-2..2,257..260,-3..3\noak_slab at=2,257,-1..1";
		for (String design : List.of(room, "stone at=-3,258..260,1;-3,259..260,0;-3,260,-1\noak_slab at=2,257,-1..1")) {
			String when = "the last gap in the wall of a room on a rock, with " + design;
			build(ctx, server, -6, 0);
			digAtOnce(ctx, server);
			fill(server, new BlockPos(-3, FEET, -4), new BlockPos(3, FEET + 9, 4), "stone");
			fill(server, new BlockPos(-2, FEET + 6, -3), new BlockPos(2, FEET + 9, 3), "air");
			for (int i = 0; i < 3; i++) fill(server, new BlockPos(-3, FEET + 7 + i, 1 - i), new BlockPos(-3, FEET + 9, 1 - i), "air");
			carry(ctx, server, 0, List.of("stone 6", "oak_slab 3", "dirt 20"));
			checkFinished(9, mcp.call(ctx, "build", blocks(design)), when);
			checkThere(server, when, "stone at=-3..3,251..256,-4..4", room);
			digAsUsual(ctx, server);
		}
	}

	/** It is too deep to jump into, so its floor and walls come from its rim, with helper blocks only where they are of use. */
	private static void cellar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 5);
		digAtOnce(ctx, server);
		fill(server, new BlockPos(-4, Y - 7, -4), new BlockPos(4, Y, 4), "stone");
		fill(server, new BlockPos(-2, Y - 4, -2), new BlockPos(2, Y, 2), "air");
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 32", "dirt 8"));
		String cellar = "oak_planks at=-2..2,246..250,-2..2\nopen at=-1..1,247..249,-1..1;0..1,250,-1";
		checkFinished(96, mcp.call(ctx, "build", blocks(cellar)), "a cellar");
		boolean clear = server.computeOnServer(s -> BlockPos.betweenClosedStream(-4, Y - 7, -4, 4, FEET + 3, 4).noneMatch(pos -> s.overworld().getBlockState(pos).is(Blocks.DIRT)));
		if (!clear) throw new AssertionError("a cellar: a helper block is left in it");
		fill(server, new BlockPos(-4, Y - 7, -4), new BlockPos(4, Y - 2, 4), "air");
		digAsUsual(ctx, server);
	}

	/** It is placed from the side on which the wall comes, and from over the wall only as long as that is low. */
	private static void furnaceWithItsFrontToAWall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		carry(ctx, server, 0, List.of("oak_planks 28", "furnace 1", "dirt 8"));
		checkFinished(29, mcp.call(ctx, "build", blocks("oak_planks at=-3..3,251..254,0\nfurnace[facing=north] at=0,251,1")), "a furnace with its front to a wall");
		checkThere(server, "a furnace with its front to a wall", "oak_planks at=-3..3,251..254,0\nfurnace[facing=north] at=0,251,1");
	}

	/** Behind its door, which stays closed because of a torch on it, more than a thousand places wait for a block. */
	private static void looksIntoAHallWithoutHoldingTheGame(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 11);
		fill(server, new BlockPos(-11, FEET, -11), new BlockPos(11, FEET + 10, 9), "stone");
		fill(server, new BlockPos(-10, FEET, -10), new BlockPos(10, FEET + 9, 8), "air");
		placeDoor(ctx, server, new BlockPos(0, FEET, 9), "oak_door", "facing=north");
		place(ctx, server, new BlockPos(0, FEET + 1, 10), "wall_torch[facing=south]");
		carry(ctx, server, 0, List.of("oak_planks 64", "dirt 8"));
		longest = 0;
		String reply = mcp.call(ctx, "build", blocks("oak_planks at=-10..10,251..260,-10..8\nopen at=-9..9,252..259,-9..7;0,251..253,8"));
		checkLongest("a hall behind a door");
		checkStart("ERR NOT_BUILT | no block was placed, and 1403 are left: a door on the way to it did not open, or something would come off or down with it; it can be placed from ",
			reply, "a hall behind a door");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void looksOverAGapWithoutHoldingTheGame(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 11);
		fill(server, new BlockPos(-SIDE, Y - 1, 3), new BlockPos(SIDE, Y, 9), "air");
		teleport(ctx, server, 0, FEET, 11);
		carry(ctx, server, 0, List.of("oak_planks 64", "dirt 8"));
		longest = 0;
		checkStart("ERR NOT_BUILT | no block was placed, and 3750 are left: no open way leads to a place from which you see and reach it, ",
			mcp.call(ctx, "build", blocks("oak_planks at=-12..12,251..260,-12..2")), "beyond a gap");
		checkLongest("beyond a gap");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void checkLongest(String when) {
		long ms = longest / 1_000_000;
		if (ms > LONGEST) throw new AssertionError(when + ": the game stood still for " + ms + " ms");
	}
}
