package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import wayfarer.client.PauseControls;
import wayfarer.core.road.RoadProgress;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.awaitWhileConfirmed;
import static wayfarer.gametest.BlockScene.awaitWhileUndone;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code make_path} in a rock high in the air: it digs a way out of a pit that can be walked in both directions, goes around lava
 * and blocks that do not break, digs plants that are in front, answers after a part of a long way, leaves alone what a player has
 * built, and stops when paused. Which way it takes is not checked, only what holds for every good one.
 */
public class MakePathGameTest implements FabricClientGameTest {
	/** The rock reaches this far to the west, north and east of the middle, and its top is the floor at {@link BlockScene#Y}. */
	private static final int SIDE = 8;
	private static final int SOUTH = 12;
	private static final int DEPTH = 12;
	/** As high as anything that a scenario builds on the rock. */
	private static final int ABOVE = 8;
	private static final BlockPos CORNER = new BlockPos(-SIDE, Y - DEPTH, -SIDE);
	private static final BlockPos OPPOSITE = new BlockPos(SIDE, Y + ABOVE, SOUTH);
	/** Too deep to jump out, and for a fall that does not hurt. */
	private static final int PIT = 6;
	private static final BlockPos BOTTOM = new BlockPos(0, FEET - PIT, 0);
	private static final BlockPos BESIDE_THE_PIT = new BlockPos(6, FEET, 0);
	/** Longer than stone takes with a wooden pickaxe (23 ticks). */
	private static final int SETTLE_TICKS = 40;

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
			climbsOutOfAPit(ctx, server, mcp);
			digsWithTheServerNearby(ctx, server, mcp);
			goesAroundLavaInTheRock(ctx, server, mcp);
			goesAroundABlockThatDoesNotBreak(ctx, server, mcp);
			digsThePlantInFrontFirst(ctx, server, mcp);
			setsOutFromAPortal(ctx, server, mcp);
			answersAfterAPartOfALongWay(ctx, server, mcp);
			leavesAloneWhatPlayersBuild(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
		}
	}

	/** Then {@code goto}, which never digs, takes the player down to the bottom and up again: the way is there for any player. */
	private static void climbsOutOfAPit(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkArrived(BESIDE_THE_PIT, makePath(ctx, mcp, BESIDE_THE_PIT), "out of a pit");
		checkKeyboard(ctx, "out of a pit");
		for (BlockPos end : List.of(BOTTOM, BESIDE_THE_PIT)) {
			GotoDriver.check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), "along the way out of a pit");
		}
	}

	/** Then the player begins with a block in the same tick in which the one before is done. */
	private static void digsWithTheServerNearby(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkArrived(BESIDE_THE_PIT, awaitWhileConfirmed(ctx, mcp, "make_path", mcp.send("make_path", target(BESIDE_THE_PIT)), CORNER, OPPOSITE),
			"with the server nearby");
	}

	/** Through a wall as wide as the rock, with lava in the middle of the straight way. */
	private static void goesAroundLavaInTheRock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		BlockPos lava = new BlockPos(0, FEET + 1, wall + 2);
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall + 4), "stone");
		BlockScene.place(ctx, server, lava, "lava");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 7);
		checkArrived(behind, makePath(ctx, mcp, behind), "through a wall with lava in it");
		// Vanilla: so long after a block beside it has changed, lava flows.
		ctx.waitTicks(server.computeOnServer(s -> Fluids.LAVA.getTickDelay(s.overworld())) + 1);
		expectOnServer(server, lava, "lava", "in the wall");
		checkCount(server, Blocks.LAVA, 1, "lava should not flow");
	}

	/** Straight on through a wall, where one block comes back each time that it is dug. */
	private static void goesAroundABlockThatDoesNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		BlockPos kept = new BlockPos(0, FEET + 1, wall);
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(kept).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 3);
		checkArrived(behind, awaitWhileUndone(ctx, mcp, "make_path", mcp.send("make_path", target(behind)), kept), "past a block that comes back");
	}

	/**
	 * Through a wall that is all covered with vines, which a player walks through but cannot reach through. Below it there are planks,
	 * which keep the player from digging a way under it.
	 */
	private static void digsThePlantInFrontFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		fill(server, new BlockPos(-SIDE, FEET, wall - 1), new BlockPos(SIDE, Y + ABOVE, wall - 1), "vine[south=true]");
		fill(server, new BlockPos(-SIDE, Y - DEPTH, wall), new BlockPos(SIDE, Y, wall), "oak_planks");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET, wall - 1)).is(Blocks.VINE));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 3);
		checkArrived(behind, makePath(ctx, mcp, behind), "through a wall behind vines");
	}

	/** As after coming to the Nether, with rock right in front of the portal. */
	private static void setsOutFromAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-SIDE, FEET, 1), new BlockPos(SIDE, Y + ABOVE, 1), "stone");
		fill(server, new BlockPos(-1, Y, 0), new BlockPos(2, FEET + 3, 0), "obsidian");
		fill(server, new BlockPos(0, FEET, 0), new BlockPos(1, FEET + 2, 0), "nether_portal[axis=x]");
		// So that the player stays in this world, however long they stand in the portal.
		server.runCommand("gamerule players_nether_portal_default_delay 1000000");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET, 0)).is(Blocks.NETHER_PORTAL));
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		teleport(ctx, server, 0, FEET, 0);
		BlockPos outside = new BlockPos(0, FEET, 4);
		checkArrived(outside, makePath(ctx, mcp, outside), "out of a portal");
	}

	private static void answersAfterAPartOfALongWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int end = RoadProgress.MAX_DISTANCE + 14;
		fill(server, new BlockPos(SIDE, Y, -1), new BlockPos(end, Y, 1), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(end, Y, 0)).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
		String answer = makePath(ctx, mcp, new BlockPos(end, FEET, 0));
		int x = ctx.computeOnClient(mc -> mc.player.getBlockX());
		if (x <= RoadProgress.MAX_DISTANCE) throw new AssertionError("make_path on a long way ended at x=" + x + ": " + answer);
		check("OK pos=" + text(new BlockPos(x, FEET, 0)) + " left=" + (end - x), answer, "on a long way");
	}

	private static void leavesAloneWhatPlayersBuild(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		teleport(ctx, server, 0, FEET, 0);
		// All around, with the floor and the ceiling, and room for one place to each side of the player.
		fill(server, new BlockPos(-2, Y, -2), new BlockPos(2, Y + 4, 2), "oak_planks hollow");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, 0)).is(Blocks.OAK_PLANKS));
		carry(ctx, server, 0, List.of("iron_axe", "iron_pickaxe"));
		int planks = count(server, Blocks.OAK_PLANKS);
		BlockPos outside = new BlockPos(0, FEET, SOUTH);
		check("ERR NO_PATH | no way to " + text(outside) + " by walking and digging; the nearest place it can get to is "
			+ text(new BlockPos(0, FEET, 1)) + "; what it left alone, not always in the way: blocks that are not natural | hint=call make_path to"
			+ " that place, then place_block where a floor is missing or break_block what it left alone, or pick another target", makePath(ctx, mcp, outside), "out of a house of planks");
		checkCount(server, Blocks.OAK_PLANKS, planks, "no planks should be broken");
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("wooden_pickaxe"));
		var making = mcp.send("make_path", target(BESIDE_THE_PIT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		int stone = count(server, Blocks.STONE);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "make_path", making);
		String prefix = "ERR PAUSED | the player paused the AI while making a path to " + text(BESIDE_THE_PIT) + ", at ";
		if (!paused.startsWith(prefix)) throw new AssertionError("make_path when paused: expected <" + prefix + "...> but was <" + paused + ">");
		checkKeyboard(ctx, "after pausing");
		ctx.waitTicks(SETTLE_TICKS);
		checkCount(server, Blocks.STONE, stone, "a paused AI should leave the block");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** The rock with nothing on it, and the player on the bottom of a pit in it. */
	private static void pit(ClientGameTestContext ctx, TestServerContext server) {
		rock(server);
		fill(server, BOTTOM.offset(-1, 0, -1), new BlockPos(1, Y, 1), "air");
		teleport(ctx, server, BOTTOM.getX(), BOTTOM.getY(), BOTTOM.getZ());
	}

	private static void rock(TestServerContext server) {
		fill(server, CORNER, new BlockPos(SIDE, Y, SOUTH), "stone");
		fill(server, new BlockPos(-SIDE, FEET, -SIDE), OPPOSITE, "air");
	}

	private static void fill(TestServerContext server, BlockPos from, BlockPos to, String block) {
		server.runCommand("fill " + text(from).replace(',', ' ') + " " + text(to).replace(',', ' ') + " " + block);
	}

	/** How many of these blocks there are in the rock and above it, on the server. */
	private static int count(TestServerContext server, Block block) {
		return server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(CORNER, OPPOSITE).filter(pos -> s.overworld().getBlockState(pos).is(block))
			.count());
	}

	private static void checkCount(TestServerContext server, Block block, int expected, String what) {
		int count = count(server, block);
		if (count != expected) throw new AssertionError(what + ": expected " + expected + " but there are " + count);
	}

	private static String makePath(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mcp.call(ctx, "make_path", target(pos));
	}

	/** How many blocks it dug depends on the way it took. */
	private static void checkArrived(BlockPos expected, String actual, String when) {
		check("OK pos=" + text(expected) + " dug=n", actual.replaceFirst(" dug=[1-9]\\d*$", " dug=n"), when);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) {
			throw new AssertionError("make_path " + when + ": expected <" + expected + "> but was <" + actual + ">");
		}
	}
}
