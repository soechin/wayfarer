package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.road.FloorBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.fill;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/** What {@code level_ground} digs and fills, what it leaves and why, and that the player gets up to it and away from it. */
public class LevelGroundGameTest implements FabricClientGameTest {
	private static final String AGAIN = ", then call level_ground again with the same arguments";
	private static final String FLUID = "place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			digsTheBlocksForTheHoles(ctx, server, mcp);
			takesAwayASlope(ctx, server, mcp);
			fillsHolesAndTakesATree(ctx, server, mcp);
			leavesWhatGoesByItself(ctx, server, mcp);
			digAtOnce(ctx, server);
			hollowsOutARoom(ctx, server, mcp);
			climbsAHillToDigItFromTheTop(ctx, server, mcp);
			climbsAroundWhatCarriesAChest(ctx, server, mcp);
			beginsNoPoleFromBelow(ctx, server, mcp);
			digsAPoleFromAHighPillar(ctx, server, mcp);
			leavesAWayOutOfAPit(ctx, server, mcp);
			digAsUsual(ctx, server);
			leavesWhatIsBuiltAndWhatCarriesIt(ctx, server, mcp);
			leavesWhatCarriesAHouseAbove(ctx, server, mcp);
			leavesAHouseThatTouchesATree(ctx, server, mcp);
			leavesStoneWithoutAPickaxe(ctx, server, mcp);
			knowsATreeUntilItIsGone(ctx, server, mcp);
			fillsHolesBeforeAnythingFallsIn(ctx, server, mcp);
			digsAHighWallInSeveralCalls(ctx, server, mcp);
			leavesWhatHoldsWaterBack(ctx, server, mcp);
			leavesWhatHoldsLavaBack(ctx, server, mcp);
			digsWhatFalls(ctx, server, mcp);
			stopsBeforeAnythingIsLeftBehind(ctx, server, mcp);
			climbsOnlyWithRoomForWhatItDigs(ctx, server, mcp);
			tellsThatBlocksForHolesAreMissing(ctx, server, mcp);
			fillsHolesWithoutBlocksInCreativeMode(ctx, server, mcp);
			needsNoRoomInCreativeMode(ctx, server, mcp);
			leavesAHoleWithSomebodyInIt(ctx, server, mcp);
			goesOnAfterAPause(ctx, server, mcp);
			tellsThatThereIsNoWayIn(ctx, server, mcp);
			tellsThatItIsFlatAlready(ctx, server, mcp);
		}
	}

	private static JsonObject area(int x1, int z1, int x2, int z2, int floor, int height) {
		JsonObject o = new JsonObject();
		o.addProperty("x1", x1);
		o.addProperty("z1", z1);
		o.addProperty("x2", x2);
		o.addProperty("z2", z2);
		o.addProperty("floor_y", floor);
		o.addProperty("height", height);
		return o;
	}

	/** One step up after the other, 1 + 2 + 3 high and 5 wide. The first shovel breaks after 10 of these blocks. */
	private static void takesAwayASlope(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -5, 0);
		for (int x = 1; x <= 3; x++) fill(ctx, server, new BlockPos(x, FEET, -2), new BlockPos(x, Y + x, 2), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel[damage=240]", "iron_shovel"));
		checkStart("OK dug=30 placed=0 pos=", mcp.call(ctx, "level_ground", area(-1, -2, 3, 2, Y, 3)), "a slope");
		checkThere(server, "after a slope");
		expectCarried(ctx, server, "dirt 30, iron_shovel 1", "after a slope");
	}

	/** Leaves outside of the area stay for as long as they do without a log. */
	private static void fillsHolesAndTakesATree(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		String leaves = "[persistent=false,distance=1]";
		fill(ctx, server, new BlockPos(1, FEET + 4, -2), new BlockPos(5, FEET + 5, 2), "oak_leaves" + leaves);
		fill(ctx, server, new BlockPos(3, FEET, 0), new BlockPos(3, FEET + 5, 0), "oak_log");
		placeAsGenerated(ctx, server, new BlockPos(0, Y, 0), "air");
		fill(ctx, server, new BlockPos(-3, Y, 1), new BlockPos(-1, Y, 3), "water");
		placeAsGenerated(ctx, server, new BlockPos(-2, FEET, -2), "poppy");
		carry(ctx, server, 0, List.of("iron_axe", "dirt 12"));
		String reply = mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 8));
		checkStart("OK dug=35 placed=10 with=dirt pos=", reply, "holes and a tree");
		checkThere(server, "after holes and a tree", "dirt at=0,250,0;-3..-1,250,1..3", "oak_leaves at=4..5,255..256,-2..2");
	}

	/** The first leaves are one block too high for a player on three helper blocks. */
	private static void leavesWhatGoesByItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET + 10, 0), new BlockPos(1, FEET + 10, 0), "oak_leaves[persistent=false,distance=1]");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "dirt");
		carry(ctx, server, 0, List.of("dirt 8"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 11));
		checkStart("OK dug=1 placed=0 left=2 pos=", reply, "leaves out of reach");
		checkEnd(" hint=\"go on with something else; when they are still there some minutes later, call level_ground again with the same arguments\"\ngot\n- dirt n=1\n"
			+ "left\n- oak_leaves n=2 at=0..1,261,0 why=\"it is out of reach, and leaves go by themselves when no log is near them\"", reply, "leaves out of reach");
	}

	/** The player comes through a tunnel. */
	private static void hollowsOutARoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		RockScene.rock(server);
		fill(ctx, server, new BlockPos(0, Y - 8, 4), new BlockPos(0, Y - 7, 10), "air");
		GotoDriver.teleport(ctx, server, 0, Y - 8, 9);
		carry(ctx, server, 0, List.of("iron_pickaxe", "torch 16"));
		String reply = mcp.call(ctx, "level_ground", area(3, 3, -3, -3, Y - 9, 3));
		checkStart("OK dug=147 placed=0 above=49 torches=", reply, "a room");
		if (server.computeOnServer(s -> BlockPos.betweenClosedStream(-3, Y - 8, -3, 3, Y - 8, 3).anyMatch(pos -> s.overworld().getBrightness(LightLayer.BLOCK, pos) == 0))) {
			throw new AssertionError("a room: it is dark in a part of it");
		}
		// The rock is 17 by 21 by 13 blocks large.
		RockScene.checkCount(server, Blocks.STONE, 17 * 21 * 13 - 14 - 147, "stone around the room");
	}

	private static void climbsAHillToDigItFromTheTop(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -2), new BlockPos(1, FEET + 7, 2), "stone");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK dug=120 placed=0 pos=", mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 8)), "a steep hill");
		checkThere(server, "after a steep hill");
		expectCarried(ctx, server, "cobblestone 120, iron_pickaxe 1", "after a steep hill");
	}

	/** What carries the chest is right in the middle, where the shortest way up would lead. */
	private static void climbsAroundWhatCarriesAChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 7, 1), "stone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 8, 0), "chest");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 10));
		checkStart("OK dug=64 placed=0 left=9 pos=", reply, "a hill with a chest on it");
		checkThere(server, "after a hill with a chest on it", "stone at=0,251..258,0", "chest at=0,259,0");
	}

	/** Its lower half is in reach. */
	private static void beginsNoPoleFromBelow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 11, 0), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 12));
		checkStart("ERR NOT_LEVELED | nothing was dug or placed, and 12 blocks are left, such as dirt at=0,262,0 why=\"no open way leads to a place from which you see and reach it; ", reply,
			"a pole of dirt");
		checkThere(server, "after a pole of dirt", "dirt at=0,251..262,0");
	}

	/** With no block more than it takes to get at its top. */
	private static void digsAPoleFromAHighPillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 11, 0), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel", "dirt 6"));
		checkStart("OK dug=12 placed=0 pos=", mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 12)), "a pole of dirt with dirt");
		checkThere(server, "after a pole of dirt with dirt");
		expectCarried(ctx, server, "dirt 18, iron_shovel 1", "after a pole of dirt with dirt");
	}

	/** By hand, that takes longer than one call. After each, the player walks away from there, no helper block is left, and none of the wall is up in the air. */
	private static void digsAHighWallInSeveralCalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-4, FEET, 0), new BlockPos(4, FEET + 10, 0), "dirt");
		carry(ctx, server, 0, List.of("dirt 5"));
		JsonObject area = area(-4, -1, 4, 1, Y, 11);
		int calls = 0;
		String reply;
		do {
			String when = "call " + ++calls + " for a high wall";
			reply = mcp.call(ctx, "level_ground", area);
			if (!reply.matches("(?s)OK dug=\\d+ placed=0 (left=\\d+ stopped=time_up )?pos=.*")) throw new AssertionError(when + ": " + reply);
			expectOnlyAWallFromTheGround(server, when);
			check("OK pos=0,251,-4", mcp.call(ctx, "goto", GotoDriver.target(0, FEET, -4)), "away after " + when);
		} while (reply.contains(" left=") && calls < 4);
		checkThere(server, "after a high wall");
		expectCarried(ctx, server, "dirt 104", "after a high wall");
	}

	private static void expectOnlyAWallFromTheGround(TestServerContext server, String when) {
		List<String> wrong = server.computeOnServer(s -> BlockPos.betweenClosedStream(-BuildScene.SIDE, FEET, -BuildScene.SIDE, BuildScene.SIDE, FEET + 18, BuildScene.SIDE)
			.filter(pos -> !s.overworld().isEmptyBlock(pos) && (pos.getZ() != 0 || !s.overworld().getBlockState(pos).is(Blocks.DIRT) || s.overworld().isEmptyBlock(pos.below())))
			.map(BlockScene::text).toList());
		if (!wrong.isEmpty()) throw new AssertionError(when + ": helper blocks, or a part of the wall up in the air: " + wrong);
	}

	/** The planks lie on the highest layer of the area. */
	private static void leavesWhatCarriesAHouseAbove(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 1, 1), "dirt");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 2, 0), "oak_planks");
		carry(ctx, server, 0, List.of("iron_shovel"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 2));
		checkStart("OK dug=16 placed=0 left=2 pos=", reply, "planks above the area");
		checkEnd(" hint=\"to dig below that, call level_ground with a smaller height, so that a layer of ground stays under it; when nobody needs it, take it away with "
			+ "break_block first" + AGAIN + "; otherwise leave it there\"\ngot\n- dirt n=16\nleft\n"
			+ "- dirt n=2 at=0,251..252,0 why=\"oak_planks above the area stands on it, which somebody may have built\"", reply, "planks above the area");
	}

	/** A log of the house touches the trunk at an edge. The planks beside that log are outside the area. */
	private static void leavesAHouseThatTouchesATree(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 1, 0), "oak_log");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 2, 0), "oak_leaves[persistent=false,distance=1]");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET, 1), "oak_log");
		placeAsGenerated(ctx, server, new BlockPos(2, FEET, 1), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 3));
		checkStart("OK dug=1 placed=0 left=3 pos=", reply, "a tree that touches a house");
		String why = "why=\"oak_planks at 2,251,1 touches it or a log connected with it, so it may be a part of a building\"";
		if (!reply.contains(why)) throw new AssertionError("a tree that touches a house: expected " + why + " in <" + reply + ">");
		checkThere(server, "after a tree that touches a house", "oak_log at=0,251..252,0;1,251,1", "oak_planks at=2,251,1");
	}

	/** Snow drops nothing either, but is gone at once. */
	private static void leavesStoneWithoutAPickaxe(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET, -1), new BlockPos(1, FEET, -1), "stone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "snow_block");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 1), "dirt");
		carry(ctx, server, 0, List.of());
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 2));
		checkStart("OK dug=2 placed=0 left=2 pos=", reply, "stone by hand");
		checkEnd(" hint=\"craft a wooden_pickaxe or a better one" + AGAIN + ", or leave it there\"\ngot\n- dirt n=1\nleft\n- stone n=2 at=0..1,251,-1 "
			+ "why=\"with what you carry, it would break and drop nothing; it takes a wooden_pickaxe or a better one\"", reply, "stone by hand");
	}

	/** It has room for two of the four logs. Then the leaves decay, and later a wall of the same logs is built where the tree was. */
	private static void knowsATreeUntilItIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		BlockPos leaves = new BlockPos(1, FEET + 3, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 3, 0), "oak_log");
		placeAsGenerated(ctx, server, leaves, "oak_leaves[persistent=false,distance=1]");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "iron_axe");
		items.set(1, "oak_log 62");
		carry(ctx, server, 0, items);
		JsonObject area = area(-1, -1, 1, 1, Y, 5);
		checkStart("OK dug=2 placed=0 left=3 stopped=inventory_full pos=", mcp.call(ctx, "level_ground", area), "half a tree");
		placeAsGenerated(ctx, server, leaves, "air");
		carry(ctx, server, 0, List.of("iron_axe"));
		checkStart("OK dug=2 placed=0 pos=", mcp.call(ctx, "level_ground", area), "the rest of the tree without leaves");
		GotoDriver.teleport(ctx, server, -4, FEET, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 1, 0), "oak_log");
		checkStart("ERR NOT_LEVELED | nothing was dug or placed, and 2 blocks are left: oak_log n=2 at=0,251..252,0 why=\"no leaves grow on it, so it may be a part of a building\"",
			mcp.call(ctx, "level_ground", area), "logs where the tree was");
	}

	/** There is no room for a block of stone until the dirt is in the holes. */
	private static void fillsHolesBeforeAnythingFallsIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(1, Y - 1, -1), new BlockPos(1, Y, 1), "air");
		fill(ctx, server, new BlockPos(0, FEET, -1), new BlockPos(0, FEET, 1), "stone");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "iron_pickaxe");
		items.set(1, "dirt 3");
		carry(ctx, server, 0, items);
		checkStart("OK dug=3 placed=3 with=dirt pos=", mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 2)), "holes over a cave");
		expectCarried(ctx, server, "cobblestone 3, iron_pickaxe 1, stick 2176", "holes over a cave");
	}

	private static void leavesWhatIsBuiltAndWhatCarriesIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET + 1, 2), "dirt");
		fill(ctx, server, new BlockPos(-2, FEET, 0), new BlockPos(2, FEET + 1, 0), "oak_planks");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET + 2, 2), "chest");
		placeAsGenerated(ctx, server, new BlockPos(-3, FEET + 1, -1), "wall_torch[facing=west]");
		placeAsGenerated(ctx, server, new BlockPos(-1, FEET, -3), "iron_ore");
		placeAsGenerated(ctx, server, new BlockPos(2, FEET, -3), "oak_log");
		carry(ctx, server, 0, List.of("iron_shovel"));
		String reply = mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 4));
		checkStart("OK dug=37 placed=0 left=17 pos=", reply, "what may be built");
		checkEnd("""

			left
			- dirt at=-2,252,-1 why="wall_torch at -3,252,-1 would come off or down with it"
			- iron_ore at=-1,251,-3 why="with what you carry, it would break and drop nothing; it takes a stone_pickaxe or a better one"
			- oak_log at=2,251,-3 why="no leaves grow on it, so it may be a part of a building"
			- wall_torch at=-3,252,-1 why="it is not natural, so somebody may have built it"
			- oak_planks n=10 at=-2..2,251..252,0 why="it is not natural, so somebody may have built it"
			- chest at=1,253,2 why="it is not natural, so somebody may have built it"
			- dirt n=2 at=1,251..252,2 why="chest stands on it, which somebody may have built\"""", reply, "what may be built");
		checkThere(server, "after what may be built", "oak_planks at=-2..2,251..252,0", "dirt at=1,251..252,2;-2,252,-1", "chest at=1,253,2", "wall_torch at=-3,252,-1",
			"iron_ore at=-1,251,-3", "oak_log at=2,251,-3");
	}

	private static void leavesWhatHoldsWaterBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		fill(ctx, server, new BlockPos(0, FEET, -2), new BlockPos(5, FEET + 1, 2), "stone");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET + 1, 0), "water");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET, -2), "water");
		fill(ctx, server, new BlockPos(1, FEET, -3), new BlockPos(1, FEET, -3), "stone");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "level_ground", area(0, -2, 2, 2, Y, 4));
		checkStart("OK dug=24 placed=0 left=6 pos=", reply, "water in and beside the area");
		checkEnd(" hint=\"" + FLUID + "\"\ngot\n- cobblestone n=24\nleft\n"
			+ "- stone n=5 at=0,251,-2;2,251,-2;1,251,-1;1,252,-2;2,252,0 why=\"water is beside it, which would flow out\"\n- water at=1,251,-2 why=\"level_ground takes away no water\"", reply, "water in and beside the area");
		checkThere(server, "after water in and beside the area", "stone at=3..5,251,-2..2;3..5,252,-2..-1;3..5,252,1..2;4..5,252,0;1,251,-3",
			"stone at=0,251,-2;2,251,-2;1,251,-1;1,252,-2;2,252,0", "water at=3,252,0;1,251,-2");
	}

	private static void leavesWhatHoldsLavaBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		RockScene.rock(server);
		fill(ctx, server, new BlockPos(0, Y - 8, 2), new BlockPos(0, Y - 7, 10), "air");
		placeAsGenerated(ctx, server, new BlockPos(2, Y - 7, 0), "lava");
		GotoDriver.teleport(ctx, server, 0, Y - 8, 9);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y - 9, 3));
		checkStart("OK dug=26 placed=0 left=1 above=9 pos=", reply, "lava in the wall");
		checkEnd(" hint=\"" + FLUID + "\"\ngot\n- cobblestone n=26\nleft\n"
			+ "- stone at=1,243,0 why=\"lava is beside it, which would flow out\"", reply, "lava in the wall");
		RockScene.checkCount(server, Blocks.LAVA, 1, "lava in the wall");
	}

	/** Sand that lies on the ground, and gravel that comes down from above the area. */
	private static void digsWhatFalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -8, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(2, FEET + 2, 2), "sand");
		fill(ctx, server, new BlockPos(0, FEET + 3, 0), new BlockPos(2, FEET + 4, 2), "gravel");
		carry(ctx, server, 0, List.of("iron_shovel"));
		String reply = mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 3));
		checkStart("OK dug=45 placed=0 pos=", reply, "sand below gravel");
		checkThere(server, "after sand below gravel");
	}

	private static void leavesAWayOutOfAPit(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		RockScene.rock(server);
		GotoDriver.teleport(ctx, server, 0, FEET, 6);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "level_ground", area(-2, -2, 2, 2, Y - 4, 4));
		checkStart("OK dug=97 placed=0 left=3 pos=", reply, "a pit");
		if (!reply.contains(" why=\"it is a step of the last way out of the area\"")) {
			throw new AssertionError("a pit: it should say that the steps lead out, but was <" + reply + ">");
		}
		check("OK pos=0,251,6", mcp.call(ctx, "goto", GotoDriver.target(0, FEET, 6)), "out of a pit");
	}

	/** It has room for two more of 64 cobblestones. */
	private static void stopsBeforeAnythingIsLeftBehind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(0, FEET, -2), new BlockPos(0, FEET, 2), "stone");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "iron_pickaxe");
		items.set(1, "cobblestone 62");
		carry(ctx, server, 0, items);
		String reply = mcp.call(ctx, "level_ground", area(0, -2, 0, 2, Y, 2));
		checkStart("OK dug=2 placed=0 left=3 stopped=inventory_full pos=", reply, "with room for two");
		expectCarried(ctx, server, "cobblestone 64, iron_pickaxe 1, stick 2176", "with room for two");
		String full = mcp.call(ctx, "level_ground", area(0, -2, 0, 2, Y, 2));
		checkStart("ERR NOT_LEVELED | nothing was dug or placed, and 3 blocks are left: ", full, "with a full inventory");
		checkEnd(" | hint=put things into a chest or drop some" + AGAIN, full, "with a full inventory");
	}

	/** Nor on the way up into a hill. */
	private static void climbsOnlyWithRoomForWhatItDigs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 7, 1), "stone");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "iron_pickaxe");
		items.set(1, "cobblestone 61");
		carry(ctx, server, 0, items);
		checkStart("OK dug=3 placed=0 left=69 stopped=inventory_full pos=", mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 8)), "a hill with room for three");
		expectCarried(ctx, server, "cobblestone 64, iron_pickaxe 1, stick 2176", "a hill with room for three");
	}

	/** More of them lie there, but the player may have thrown them away. */
	private static void tellsThatBlocksForHolesAreMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(0, Y, 0), new BlockPos(2, Y, 0), "air");
		carry(ctx, server, 0, List.of("dirt 1"));
		server.runCommand("summon item 2.5 " + FEET + " 2.5 {Item:{id:\"minecraft:dirt\",count:5}}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(new BlockPos(2, FEET, 2))).isEmpty());
		String reply = mcp.call(ctx, "level_ground", area(0, -2, 2, 2, Y, 2));
		checkStart("OK dug=0 placed=1 with=dirt left=2 stopped=no_blocks pos=", reply, "a block for three holes");
		checkEnd(" hint=\"get one of these for each hole: " + String.join(", ", FloorBlocks.ALL) + AGAIN + "\"\nleft\n- floor n=2 at=1..2,250,0", reply,
			"a block for three holes");
	}

	private static void fillsHolesWithoutBlocksInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		fill(ctx, server, new BlockPos(0, Y, 0), new BlockPos(2, Y, 0), "air");
		carry(ctx, server, 0, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		checkStart("OK dug=0 placed=3 with=cobblestone pos=", mcp.call(ctx, "level_ground", area(0, -2, 2, 2, Y, 2)), "holes in creative mode");
		checkThere(server, "after holes in creative mode", "cobblestone at=0..2,250,0");
	}

	private static void needsNoRoomInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET, 1), "dirt");
		carry(ctx, server, 0, Collections.nCopies(36, "stick 64"));
		gameMode(ctx, server, GameType.CREATIVE);
		checkStart("OK dug=9 placed=0 pos=", mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y, 2)), "with a full inventory in creative mode");
		expectCarried(ctx, server, "stick 2304", "with a full inventory in creative mode");
	}

	/** They are on the ground before the player has any. */
	private static void digsTheBlocksForTheHoles(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, Y, -1), new BlockPos(0, Y, 1), "air");
		fill(ctx, server, new BlockPos(2, FEET, -2), new BlockPos(2, FEET, 2), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel"));
		checkStart("OK dug=5 placed=3 with=dirt pos=", mcp.call(ctx, "level_ground", area(-1, -2, 2, 2, Y, 2)), "holes beside dirt");
		checkThere(server, "after holes beside dirt", "dirt at=0,250,-1..1");
	}

	private static void leavesAHoleWithSomebodyInIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -3, 0);
		BlockPos hole = new BlockPos(0, Y, 0);
		placeAsGenerated(ctx, server, hole, "air");
		placeAsGenerated(ctx, server, hole.east(2), "air");
		summonVillager(ctx, server, hole);
		carry(ctx, server, 0, List.of("dirt 8"));
		String reply = mcp.call(ctx, "level_ground", area(0, -2, 2, 2, Y, 2));
		checkStart("OK dug=0 placed=1 with=dirt left=1 pos=", reply, "a mob in a hole");
		checkEnd("\nleft\n- floor at=0,250,0 why=\"something is in the way of the block for the floor, such as a mob\"", reply, "a mob in a hole");
		removeVillager(ctx, server, hole);
	}

	private static void goesOnAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-2, FEET, -2), new BlockPos(2, FEET, 2), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel"));
		JsonObject area = area(-2, -2, 2, 2, Y, 2);
		var leveling = mcp.send("level_ground", area);
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-2, FEET, -2, 2, FEET, 2).filter(mc.level::isEmptyBlock).count() >= 5);
		check("ERR BUSY | already leveling the ground | hint=call it again when the other call has answered", mcp.call(ctx, "build", BuildScene.blocks("dirt at=0,252,0")),
			"building meanwhile");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "level_ground", leveling);
		checkStart("ERR PAUSED | the user paused you while leveling the ground at -2..2,250..252,-2..2; so far dug=", paused, "pausing in the middle");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK dug=", mcp.call(ctx, "level_ground", area), "after a pause");
		checkThere(server, "after a pause");
		expectCarried(ctx, server, "dirt 25, iron_shovel 1", "after a pause");
	}

	private static void tellsThatThereIsNoWayIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		RockScene.rock(server);
		GotoDriver.teleport(ctx, server, 0, FEET, 6);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "level_ground", area(-1, -1, 1, 1, Y - 9, 3));
		check("ERR NOT_LEVELED | nothing was dug or placed, and 27 blocks are left, such as stone n=9 at=-1..1,244,-1..1 why=\"no open way leads to a place from which "
			+ "you see and reach it\"; you are at 0,251,6 | hint=call goto to a place beside it" + AGAIN, reply, "a room without a way in");
	}

	private static void tellsThatItIsFlatAlready(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		carry(ctx, server, 0, List.of());
		check("OK dug=0 placed=0 already_level=true pos=0,251,0", mcp.call(ctx, "level_ground", area(-3, -3, 3, 3, Y, 4)), "a flat place");
		check("ERR INVALID_ARGUMENT | the area is 34 by 7 blocks, and at most 32 by 32 are allowed | hint=call level_ground once for each part of the area",
			mcp.call(ctx, "level_ground", area(-20, -3, 13, 3, Y, 4)), "a place that is too large");
	}
}
