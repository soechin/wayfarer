package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;

/** {@code goto} up walls that are too high for a jump, onto a plateau that begins two blocks in front of the player. */
public class GotoClimbsGameTest implements FabricClientGameTest {
	private static final BlockPos FOOT = new BlockPos(0, FEET, 1);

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
			climbs(ctx, server, mcp);
			staysBelow(ctx, server, mcp);
			takesTheStairs(ctx, server, mcp);
			keepsAwayFromWater(ctx, server, mcp);
			leavesBlocksWhenPaused(ctx, server, mcp);
			tellsOfBlocksThatAreOutOfReach(ctx, server, mcp);
		}
	}

	/** Nothing is left of the blocks under the feet, and nothing of the wall is gone. */
	private static void climbs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int height = 2; height <= 3; height++) {
			for (String block : List.of("dirt", "cobblestone")) {
				plateau(ctx, server, height);
				carry(ctx, server, 0, List.of("stone_pickaxe", block + " 5"));
				teleport(ctx, server, 0, FEET, 0);
				BlockPos end = new BlockPos(0, FEET + height, 4);
				String when = "up a wall of " + height + " with " + block;
				check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), when);
				checkKeyboard(ctx, when);
				int used = height - 1;
				if (ctx.computeOnClient(mc -> count(mc.player, block)) != 5 - used) throw new AssertionError("goto " + when + " should take " + used);
				checkAsBefore(server, height, when);
			}
		}
	}

	private static void staysBelow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		refuses(ctx, server, mcp, 4, "dirt 5", "up a wall of 4");
		refuses(ctx, server, mcp, 3, "dirt", "up a wall of 3 with one block");
		refuses(ctx, server, mcp, 2, "stick", "up a wall of 2 without a block");
	}

	private static void refuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int height, String item, String when) {
		plateau(ctx, server, height);
		carry(ctx, server, 0, List.of(item));
		teleport(ctx, server, 0, FEET, 0);
		BlockPos end = new BlockPos(0, FEET + height, 4);
		checkStart("ERR NO_PATH | no walking route to " + text(end), mcp.call(ctx, "goto", target(end)), when);
		checkAsBefore(server, height, when);
	}

	/** They are three blocks to the side. Beyond them the floor goes on, because beside the deep drop there a step counts so much that climbing the wall is better. */
	private static void takesTheStairs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 2);
		server.runCommand("fill 4 " + (FEET - 1) + " -1 4 " + (FEET - 1) + " 6 stone");
		place(ctx, server, FOOT.east(3), "stone");
		carry(ctx, server, 0, List.of("dirt 5"));
		teleport(ctx, server, 0, FEET, 0);
		BlockPos end = new BlockPos(3, FEET + 2, 4);
		check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), "up a step beside a wall");
		if (ctx.computeOnClient(mc -> count(mc.player, "dirt")) != 5) throw new AssertionError("goto should not take a block where there is a step");
		place(ctx, server, FOOT.east(3), "air");
		server.runCommand("fill 4 " + (FEET - 1) + " -1 4 " + (FEET - 1) + " 6 air");
	}

	/** Beside water the blocks could not be taken away again. The full side of the stairs keeps it off the shortest way. */
	private static void keepsAwayFromWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 2);
		place(ctx, server, FOOT.east(2), "stone");
		place(ctx, server, FOOT.east().north(), "stone");
		place(ctx, server, FOOT.east(), "oak_stairs[facing=west,waterlogged=true]");
		carry(ctx, server, 0, List.of("dirt 5"));
		teleport(ctx, server, 0, FEET, 0);
		BlockPos end = new BlockPos(0, FEET + 2, 4);
		check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), "up a wall with water beside its foot");
		place(ctx, server, FOOT.east(), "air");
		place(ctx, server, FOOT.east().north(), "air");
	}

	private static void leavesBlocksWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 3);
		carry(ctx, server, 0, List.of("dirt 5"));
		teleport(ctx, server, 0, FEET, 0);
		var going = mcp.send("goto", target(new BlockPos(0, FEET + 3, 4)));
		ctx.waitFor(mc -> mc.level.getBlockState(FOOT).is(Blocks.DIRT) && mc.player.onGround());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "goto", going);
		checkStart("ERR PAUSED | the user paused you; stopped at " + text(FOOT.above()) + "; blocks that you placed to climb and that are still there: "
			+ text(FOOT), reply, "when paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** From the top, where the player has yet to take the blocks away, to where they are out of reach. */
	private static void tellsOfBlocksThatAreOutOfReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 3);
		carry(ctx, server, 0, List.of("dirt 5"));
		teleport(ctx, server, 0, FEET, 0);
		var going = mcp.send("goto", target(new BlockPos(0, FEET + 3, 4)));
		ctx.waitFor(mc -> mc.player.getBlockY() == FEET + 3 && mc.player.isShiftKeyDown());
		teleport(ctx, server, -3, FEET + 3, 6);
		String blocks = text(FOOT) + ";" + text(FOOT.above());
		check("OK pos=" + text(new BlockPos(0, FEET + 3, 4)) + " left_blocks=" + blocks, mcp.await(ctx, "goto", going), "after a push away from the edge");
	}

	private static void plateau(ClientGameTestContext ctx, TestServerContext server, int height) {
		teleport(ctx, server, 0, FEET, 0);
		server.runCommand("fill -3 " + FEET + " 1 3 " + (FEET + 5) + " 6 air");
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + height - 1) + " 6 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(3, FEET + height - 1, 6)).is(Blocks.STONE)
			&& List.of(new BlockPos(3, FEET + height, 6), FOOT, FOOT.above()).stream().allMatch(at -> mc.level.getBlockState(at).isAir()));
	}

	private static void checkAsBefore(TestServerContext server, int height, String when) {
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-3, FEET, 0), new BlockPos(3, FEET + 5, 6))) {
			boolean stone = pos.getZ() >= 2 && pos.getY() < FEET + height;
			BlockPos at = pos.immutable();
			if (!server.computeOnServer(s -> s.overworld().getBlockState(at).is(stone ? Blocks.STONE : Blocks.AIR))) {
				throw new AssertionError("goto " + when + " should leave " + text(at) + " as it was");
			}
		}
	}
}
