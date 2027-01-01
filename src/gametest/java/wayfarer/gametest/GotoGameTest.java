package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Stride;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} on a stone platform high in the air: it walks around a wall and up a one-block step to the target,
 * refuses targets it cannot use, goes to a far one in parts, stops when the player pauses the AI, handing the keyboard back,
 * and ends when the player changes dimension or leaves the world. The wall runs north to south through the middle, with the start and the step on
 * either side; the paused walk uses a row clear of it.
 */
public class GotoGameTest implements FabricClientGameTest {
	/** The hint when no way is open. */
	private static final String MAKE_PATH = "call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks";
	/** The error for who stands on no floor, up to the name of what is under them. */
	private static final String NO_FLOOR = "ERR NO_PATH | you are not standing on a floor goto can walk on, with room above it; under you is ";
	/** The hint for that. */
	private static final String MAKE_A_FLOOR = " | hint=break the block under you with break_block, or the one above you when there are less than 2 blocks of room,"
		+ " then call it again; when that block has to stay, such as a chest or a bed, call place_block for a block such as dirt right above it instead,"
		+ " then call it again; when that fails too, ask the user to move you";
	private static final int X = 12;
	private static final int Z = -5;
	/** High above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	private static final int PLATFORM_HALF_WIDTH = 6;
	private static final int WALL_HALF_LENGTH = 3;
	/** One block too high to climb, so the route has to go around. */
	private static final int WALL_HEIGHT = 2;
	private static final int SIDE = 3;
	private static final int FREE_ROW = Z + 5;
	private static final int ROW_START = X - 5;
	private static final int ROW_END = X + 5;
	/** Beside the platform, so far away that nothing on it matters. */
	private static final int OPEN_Z = Z + 30;
	/** Two blocks to the east for each one to the south. */
	private static final int OPEN_EAST = 16;
	private static final int OPEN_SOUTH = 8;
	/** The walk is under way, and far from its end, after this many blocks. */
	private static final int PAUSE_AFTER = 2;
	private static final int LONG_WALK = 20;
	/** The end of a row of blocks that is longer than one call goes. */
	private static final int BEYOND = 10;
	private static final int FAR_X = ROW_END + PathFinder.MAX_DISTANCE + BEYOND;
	/** The row is one block wide and high in the air. */
	private static final String GO_ON = " hint=\"call goto again with the same target and anyway=true to go on from there\"";
	private static final int CHUNK = 16;
	/** In the open air above the platform, where nobody can stand. */
	private static final int AIR_Y = Y + 10;
	/** Far beyond the largest vanilla render distance (32 chunks, 512 blocks), so never loaded. */
	private static final int UNLOADED_X = X + 10_000;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp = connect();

		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status",
			mcp.call(ctx, "goto", target(X, FEET, Z)), "on the title screen");

		CompletableFuture<HttpResponse<String>> left;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			server.runCommand("time set noon");
			server.runCommand("fill " + (X - PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z - PLATFORM_HALF_WIDTH) + " "
				+ (X + PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z + PLATFORM_HALF_WIDTH) + " stone");
			server.runCommand("fill " + X + " " + FEET + " " + (Z - WALL_HALF_LENGTH) + " " + X + " " + (FEET + WALL_HEIGHT - 1)
				+ " " + (Z + WALL_HALF_LENGTH) + " stone");
			server.runCommand("setblock " + (X + SIDE) + " " + FEET + " " + Z + " stone");

			teleport(ctx, server, X - SIDE, FEET, Z);
			readsStairs(ctx, server);
			boolean seesUnloaded = ctx.computeOnClient(mc -> new LevelGrid(mc.player).cell(UNLOADED_X, FEET, Z) == Cell.UNLOADED
				&& new LevelGrid(mc.player).cell(X, FEET, Z) == Cell.SOLID);
			if (!seesUnloaded) throw new AssertionError("a far chunk should be unloaded and the wall solid");
			int stepTop = FEET + 1;
			check("OK pos=" + (X + SIDE) + "," + stepTop + "," + Z, mcp.call(ctx, "goto", target(X + SIDE, stepTop, Z)),
				"around the wall and up the step");
			boolean there = ctx.computeOnClient(mc -> mc.player.blockPosition().getX() == X + SIDE
				&& mc.player.blockPosition().getY() == stepTop && mc.player.blockPosition().getZ() == Z);
			if (!there) throw new AssertionError("the player is not on the step after goto said so");
			check("OK pos=" + (X + SIDE) + "," + stepTop + "," + Z, mcp.call(ctx, "goto", target(X + SIDE, stepTop, Z)), "to where they are");

			check("ERR NO_PATH | " + (X + SIDE) + "," + AIR_Y + "," + Z + " is not a place to stand | hint=call goto with y="
				+ stepTop + ", the height there that you can walk to; when it has to be y=" + AIR_Y + ", " + MAKE_PATH, mcp.call(ctx, "goto", target(X + SIDE, AIR_Y, Z)), "for a target in the air above the player");
			check("ERR NO_PATH | " + (X - SIDE) + "," + AIR_Y + "," + Z + " is not a place to stand | hint=call goto with y="
				+ FEET + ", the height there that you can walk to; when it has to be y=" + AIR_Y + ", " + MAKE_PATH, mcp.call(ctx, "goto", target(X - SIDE, AIR_Y, Z)), "for a target in the air behind the wall");
			String wallAtAnyHeight = "ERR NO_PATH | no walking route to x=" + X + " z=" + Z + " at any height: you cannot walk out of the area you"
				+ " are in; the nearest place you can reach is " + (X + 1) + "," + FEET + "," + Z + " | hint=";
			check(wallAtAnyHeight + MAKE_PATH, mcp.call(ctx, "goto", target(X, AIR_Y, Z)), "for a target in the air above the wall");
			check("OK pos=" + (X - SIDE) + "," + FEET + "," + Z, mcp.call(ctx, "goto", target(X - SIDE, Z)), "back down, without a height");

			straightAcross(ctx, server, mcp);
			overTheEaves(ctx, server, mcp);
			overBlocksWithWaterInThem(ctx, server, mcp);

			// A fence is higher than its block, and not a floor goto walks on. The player falls onto it, because right after a
			// teleport on the ground the client still has the block that held the player up before.
			server.runCommand("setblock " + ROW_START + " " + FEET + " " + Z + " oak_fence");
			server.runCommand("tp @a " + (ROW_START + 0.5) + " " + (FEET + 2) + " " + (Z + 0.5));
			ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == FEET + 1.5);
			walls(ctx, server, "stone");
			check(NO_FLOOR + "oak_fence" + MAKE_A_FLOOR, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "on a fence between walls");
			walls(ctx, server, "air");
			check("OK pos=" + ROW_START + "," + FEET + "," + (Z + 1), mcp.call(ctx, "goto", target(ROW_START, FEET, Z + 1)), "down from the fence");
			checkStart("OK broke=oak_fence", mcp.call(ctx, "break_block", target(ROW_START, FEET, Z)), "the fence");
			check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "after what the hint says");
			getsDownFromAChest(ctx, server, mcp);
			getsDownFromAnEdge(ctx, server, mcp, "chest", 1.2, 0.875);
			getsDownFromAnEdge(ctx, server, mcp, "chest", 0.9, 0.875);
			getsDownFromAnEdge(ctx, server, mcp, "cobblestone_wall", 1.02, 1.5);
			getsDownFromAShulker(ctx, server, mcp);

			teleport(ctx, server, ROW_START, FEET, FREE_ROW);
			var walk = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			String paused = mcp.await(ctx, "goto", walk);
			String prefix = "ERR PAUSED | the user paused you; stopped at ";
			checkStart(prefix, paused, "when paused");
			checkKeyboard(ctx, "after pausing");
			boolean shortOfTarget = ctx.computeOnClient(mc -> mc.player.blockPosition().getX() < ROW_END);
			if (!shortOfTarget) throw new AssertionError("after pausing, the player should be short of the target");

			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)),
				"after resuming");

			teleport(ctx, server, ROW_START, FEET, FREE_ROW);
			var unwanted = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			mcp.cancelLast();
			// Asking for something else right away works: the walk that was cancelled is over.
			check("OK pos=" + ROW_START + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_START, FEET, FREE_ROW)),
				"back after cancelling");
			checkStart("ERR STUCK | the call was cancelled; stopped at ", mcp.await(ctx, "goto", unwanted), "when cancelled");
			checkKeyboard(ctx, "after cancelling");

			var abandoned = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			McpTestClient again = connect();
			check("OK pos=" + ROW_START + "," + FEET + "," + FREE_ROW, again.call(ctx, "goto", target(ROW_START, FEET, FREE_ROW)),
				"back after connecting again");
			checkStart("ERR STUCK | the call was cancelled; stopped at ", mcp.await(ctx, "goto", abandoned), "of the old connection");
			mcp = again;
			teleport(ctx, server, ROW_END, FEET, FREE_ROW);

			int wallTop = FEET + WALL_HEIGHT;
			String noRoute = "ERR NO_PATH | no walking route to " + X + "," + wallTop + "," + Z;
			String nearest = "; the nearest place you can reach is " + (X + 1) + "," + FEET + "," + Z;
			check(noRoute + ": you cannot walk out of the area you are in" + nearest + " | hint=" + MAKE_PATH,
				mcp.call(ctx, "goto", target(X, wallTop, Z)), "for the top of the wall, with no way off the platform");
			check(wallAtAnyHeight + "call sail when water is in the way, otherwise make_path with the same x and z and with the y where your feet are to be, which digs and places blocks",
				mcp.call(ctx, "goto", target(X, Z)), "for the wall, without a height");

			givesUpAfterTheSearchLimit(ctx, server, mcp);
			teleport(ctx, server, ROW_END, FEET, FREE_ROW);

			goesALongWayInParts(ctx, server, mcp);
			teleport(ctx, server, ROW_END, FEET, FREE_ROW);
			ctx.waitFor(mc -> new LevelGrid(mc.player).cell(X, FEET, Z) == Cell.SOLID && new LevelGrid(mc.player).cell(FAR_X, FEET, FREE_ROW) == Cell.UNLOADED);
			check(noRoute + " in the loaded area" + nearest + " | hint=" + MAKE_PATH,
				mcp.call(ctx, "goto", target(X, wallTop, Z)), "for the top of the wall, with a way into the area that is not loaded");

			teleport(ctx, server, ROW_START, FEET, FREE_ROW);
			var ended = mcp.send("goto", target(ROW_END, FEET, FREE_ROW));
			ctx.waitFor(mc -> mc.player.getX() >= ROW_START + PAUSE_AFTER);
			GotoDriver.teleportAboveTheNether(ctx, server, X, Z);
			check("ERR STUCK | the walk ended because you respawned or changed dimension | hint=call get_status to see where you are now, then call again what you still need there",
				mcp.await(ctx, "goto", ended), "when the player changes dimension");

			// Long enough to be under way still when the world is closed. The area around the player is still loading.
			ctx.waitFor(mc -> new LevelGrid(mc.player).cell(X + LONG_WALK, GotoDriver.ABOVE_THE_NETHER - 1, Z) == Cell.SOLID);
			left = mcp.send("goto", target(X + LONG_WALK, GotoDriver.ABOVE_THE_NETHER, Z));
			ctx.waitFor(mc -> mc.player.getX() >= X + PAUSE_AFTER);
		}
		check("ERR NOT_IN_WORLD | left the world while walking | hint=ask the user to open a world, then call get_status", mcp.await(ctx, "goto", left),
			"when the player leaves the world");
	}

	/** Along a row of blocks, once where all of it is loaded and once with the smallest render distance, 2 chunks. */
	private static void goesALongWayInParts(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill " + ROW_END + " " + Y + " " + FREE_ROW + " " + FAR_X + " " + Y + " " + FREE_ROW + " stone");
		ctx.waitFor(mc -> new LevelGrid(mc.player).cell(FAR_X, Y, FREE_ROW) == Cell.SOLID);
		check("OK pos=" + (ROW_END + PathFinder.MAX_DISTANCE) + "," + FEET + "," + FREE_ROW + " left=" + BEYOND + GO_ON, mcp.call(ctx, "goto", target(FAR_X, FEET, FREE_ROW)),
			"on the way to a target too far away for one call");
		check("OK pos=" + FAR_X + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(FAR_X, FEET, FREE_ROW)), "for the rest of the way");

		teleport(ctx, server, ROW_END, FEET, FREE_ROW);
		ctx.runOnClient(mc -> mc.options.renderDistance().set(2));
		ctx.waitFor(mc -> new LevelGrid(mc.player).cell(FAR_X, FEET, FREE_ROW) == Cell.UNLOADED);
		int calls = 0;
		int at = ROW_END;
		while (at < FAR_X) {
			// What is ahead comes from the server while the player walks, and a test is much faster than an AI.
			int ahead = Math.min(FAR_X, at + CHUNK);
			ctx.waitFor(mc -> new LevelGrid(mc.player).cell(ahead, Y, FREE_ROW) == Cell.SOLID);
			String reply = mcp.call(ctx, "goto", target(FAR_X, FEET, FREE_ROW));
			int now = ctx.computeOnClient(mc -> mc.player.getBlockX());
			if (now <= at) throw new AssertionError("goto should get nearer to what is not loaded, but went from x=" + at + " to " + now + ": " + reply);
			check("OK pos=" + now + "," + FEET + "," + FREE_ROW + (now == FAR_X ? "" : " left=" + (FAR_X - now) + GO_ON), reply, "toward a target that is not loaded");
			at = now;
			calls++;
		}
		if (calls < 2) throw new AssertionError("a target that is not loaded should take more than one call");
	}

	/** Stairs with water in them are avoided, an inner corner is high on every side, and upside down they are like a full block, with water or without. */
	private static void readsStairs(ClientGameTestContext ctx, TestServerContext server) {
		BlockPos pos = new BlockPos(X, AIR_Y, Z);
		Map.of("waterlogged=true", Cell.AVOID, "shape=inner_left", Cell.stairs(0, 0), "shape=inner_right", Cell.stairs(0, 0),
			"half=top", Cell.SOLID, "half=top,waterlogged=true", Cell.SOLID)
			.forEach((properties, expected) -> {
				// As generated, they keep the shape and the water does not flow.
				BlockScene.placeAsGenerated(ctx, server, pos, "oak_stairs[" + properties + "]");
				Cell read = ctx.computeOnClient(mc -> new LevelGrid(mc.player).cell(X, AIR_Y, Z));
				if (!read.equals(expected)) throw new AssertionError("stairs with " + properties + " should be " + expected + ", but are " + read);
				BlockScene.placeAsGenerated(ctx, server, pos, "air");
			});
	}

	/** Along the straight line, which is a quarter shorter than one row to the east and one to the south. The player looks down at first, as after digging. */
	private static void straightAcross(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill " + X + " " + Y + " " + OPEN_Z + " " + (X + OPEN_EAST) + " " + Y + " " + (OPEN_Z + OPEN_SOUTH) + " stone");
		teleport(ctx, server, X, FEET, OPEN_Z);
		ctx.runOnClient(mc -> mc.player.setXRot(90));
		var walk = mcp.send("goto", target(X + OPEN_EAST, FEET, OPEN_Z + OPEN_SOUTH));
		int ticks = 0;
		while (!walk.isDone()) {
			ctx.waitTick();
			if (!ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) ticks++;
			Vec3 at = ctx.computeOnClient(mc -> mc.player.position()).subtract(X + 0.5, FEET, OPEN_Z + 0.5);
			double beside = Math.abs(at.x * OPEN_SOUTH - at.z * OPEN_EAST) / Math.hypot(OPEN_EAST, OPEN_SOUTH);
			if (beside > 1) throw new AssertionError("goto should walk straight across, but was " + beside + " blocks beside the line");
		}
		check("OK pos=" + (X + OPEN_EAST) + "," + FEET + "," + (OPEN_Z + OPEN_SOUTH), mcp.await(ctx, "goto", walk), "straight across");
		float pitch = ctx.computeOnClient(mc -> mc.player.getXRot());
		if (pitch != 0) throw new AssertionError("goto should look straight ahead on level ground, but looks " + pitch + " degrees down");
		double alongTheRows = (OPEN_EAST + OPEN_SOUTH) * Moves.ticks(0) / Stride.SPRINT;
		if (ticks >= alongTheRows) throw new AssertionError("goto took " + ticks + " ticks straight across; along the rows a sprint would take " + alongTheRows);
	}

	/** Up and along upside-down stairs, as on the edge of a roof: from their open side, from behind and from the side. */
	private static void overTheEaves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int z = Z - 5;
		BlockScene.place(ctx, server, new BlockPos(ROW_START + 1, FEET, z), "oak_stairs[half=top,facing=east]");
		BlockScene.place(ctx, server, new BlockPos(ROW_START + 2, FEET + 1, z), "oak_stairs[half=top,facing=west]");
		BlockScene.place(ctx, server, new BlockPos(ROW_START + 3, FEET + 1, z), "oak_stairs[half=top,facing=north]");
		teleport(ctx, server, ROW_START, FEET, z);
		check("OK pos=" + (ROW_START + 3) + "," + (FEET + 2) + "," + z, mcp.call(ctx, "goto", target(ROW_START + 3, FEET + 2, z)),
			"over upside-down stairs");
		check("OK pos=" + ROW_START + "," + FEET + "," + z, mcp.call(ctx, "goto", target(ROW_START, FEET, z)), "back down over them");
	}

	/** From one onto others beside it, as in a mangrove swamp. The top of each is as high as the block, so that the player stays dry. */
	private static void overBlocksWithWaterInThem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int z = Z + 3;
		// Persistent, as a player places leaves: others decay without a log near them.
		List<String> blocks = List.of("mangrove_roots[waterlogged=true]", "oak_slab[type=top,waterlogged=true]", "oak_leaves[persistent=true,waterlogged=true]");
		for (int i = 0; i < blocks.size(); i++) BlockScene.placeAsGenerated(ctx, server, new BlockPos(ROW_START + i, FEET, z), blocks.get(i));
		teleport(ctx, server, ROW_START, FEET + 1, z);
		String far = (ROW_START + 2) + "," + (FEET + 1) + "," + z;
		check("OK pos=" + far, mcp.call(ctx, "goto", target(ROW_START + 2, FEET + 1, z)), "over blocks with water in them");
		check("OK pos=" + ROW_START + "," + FEET + "," + (z - 2), mcp.call(ctx, "goto", target(ROW_START, FEET, z - 2)), "down from them");
		for (int i = 0; i < blocks.size(); i++) BlockScene.placeAsGenerated(ctx, server, new BlockPos(ROW_START + i, FEET, z), "air");
	}

	/** Beside where the player stands on something that is no floor, so that they do not get down from it. */
	private static void walls(ClientGameTestContext ctx, TestServerContext server, String block) {
		for (int[] side : new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
			for (int up = 0; up < 4; up++) BlockScene.place(ctx, server, new BlockPos(ROW_START + side[0], FEET + up, Z + side[1]), block);
		}
	}

	/** By themselves, and between walls with dirt on top of it, so that the chest stays. */
	private static void getsDownFromAChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos chest = new BlockPos(ROW_START, FEET, Z);
		BlockScene.place(ctx, server, chest, "chest");
		BlockScene.carry(ctx, server, 0, List.of("dirt 1"));
		server.runCommand("tp @a " + (chest.getX() + 0.5) + " " + (chest.getY() + 2) + " " + (chest.getZ() + 0.5));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.blockPosition().equals(chest));
		walls(ctx, server, "stone");
		check(NO_FLOOR + "chest" + MAKE_A_FLOOR, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "on a chest between walls");
		JsonObject dirt = BlockScene.target(chest.above());
		dirt.addProperty("block", "dirt");
		checkStart("OK placed=dirt", mcp.call(ctx, "place_block", dirt), "the dirt on the chest");
		walls(ctx, server, "air");
		check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "down from the dirt on the chest");
		BlockScene.expectOnServer(server, chest, "chest", "after the player got down");
		for (BlockPos pos : List.of(chest.above(), chest)) BlockScene.placeAsGenerated(ctx, server, pos, "air");
	}

	/**
	 * From where only a part of the body is above that block, which is no floor.
	 *
	 * @param east how far the middle of the body is from the west side of the block
	 * @param top  how high the block is
	 */
	private static void getsDownFromAnEdge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String block, double east, double top) {
		BlockPos at = new BlockPos(ROW_START, FEET, Z);
		BlockScene.place(ctx, server, at, block);
		server.runCommand("tp @a " + (at.getX() + east) + " " + (FEET + 2) + " " + (Z + 0.5));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == FEET + top);
		check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "from the edge of " + block + " at " + east);
		BlockScene.placeAsGenerated(ctx, server, at, "air");
	}

	/** It holds up whoever is above it as a block does, but is none. */
	private static void getsDownFromAShulker(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos at = new BlockPos(ROW_START, FEET, Z);
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("difficulty normal");
		MobScene.summon(ctx, server, "shulker", at, "NoAI:1b,Silent:1b");
		server.runCommand("tp @a " + (at.getX() + 0.5) + " " + (FEET + 2) + " " + (Z + 0.5));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == FEET + 1);
		check("OK pos=" + ROW_END + "," + FEET + "," + FREE_ROW, mcp.call(ctx, "goto", target(ROW_END, FEET, FREE_ROW)), "from a shulker");
		server.runCommand("difficulty peaceful");
		server.runCommand("kill @e[type=shulker]");
	}

	/** On the ground, where there is more to search than goto does, to the top of a pillar that cannot be climbed. */
	private static void givesUpAfterTheSearchLimit(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int pillar = ROW_END + SIDE;
		// Beside the platform far above, not below it.
		int z = FREE_ROW + 20;
		int ground = server.computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, ROW_END, z));
		server.runCommand("fill " + pillar + " " + ground + " " + z + " " + pillar + " " + (ground + WALL_HEIGHT - 1) + " " + z + " stone");
		teleport(ctx, server, ROW_END, ground, z);
		check("ERR NO_PATH | no walking route to " + pillar + "," + (ground + WALL_HEIGHT) + "," + z + " found within the search limit;"
			+ " the nearest place found is " + (pillar - 1) + "," + ground + "," + z
			+ " | hint=call goto to that nearest place first, then call it again; when that fails too, " + MAKE_PATH,
			mcp.call(ctx, "goto", target(pillar, ground + WALL_HEIGHT, z)), "for the top of a pillar");
		// From that nearest place, another walk to it changes nothing.
		teleport(ctx, server, pillar - 1, ground, z);
		check("ERR NO_PATH | no walking route to " + pillar + "," + (ground + WALL_HEIGHT) + "," + z + " found within the search limit;"
			+ " the nearest place found is " + (pillar - 1) + "," + ground + "," + z + " | hint=" + MAKE_PATH,
			mcp.call(ctx, "goto", target(pillar, ground + WALL_HEIGHT, z)), "for the top of a pillar from beside it");
	}

	private static McpTestClient connect() {
		try {
			return McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
	}
}
