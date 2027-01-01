package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.fill;

/** Which blocks {@code build} stands on or places others against for a while, that it takes them away again, and what it says when there are too few. */
public class BuildHelpersGameTest implements FabricClientGameTest {
	/** As high as the player gets from 3 blocks above the floor, from where they click on the top of the block below the last one. */
	private static final String COLUMN = "oak_planks at=0,251..255,0";
	private static final String TOO_FEW = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
	private static final String GET_SOME = "when it is too high to reach from the ground, get as many blocks such as dirt or cobblestone as the highest of these places is above the ground, and 3 more, besides what the building takes, as helper"
		+ " blocks, otherwise call goto to a place beside it, or name stairs that lead up to it as well, then call build again with the same arguments";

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
			keepsWhatTheBuildingTakes(ctx, server, mcp);
			standsOnWhatIsLeftOver(ctx, server, mcp);
			tellsThatThereAreTooFew(ctx, server, mcp);
			takesThemAwayWhenTheBlocksRunOut(ctx, server, mcp);
			placesNoneInWater(ctx, server, mcp);
			tellsWhatTouchesNothing(ctx, server, mcp);
			standsBetweenTorches(ctx, server, mcp);
			standsHigherForWhatIsLeft(ctx, server, mcp);
			goesDownToWhereAHighPillarStands(ctx, server, mcp);
			connectsWhatIsHighUp(ctx, server, mcp);
			takesOneAwayBeforeItIsHidden(ctx, server, mcp);
			laysLogsOnPosts(ctx, server, mcp);
			leavesALogWithTooFew(ctx, server, mcp);
			getsOverAnEaveOfSlabs(ctx, server, mcp);
			comesDownFromARoofOfSlabs(ctx, server, mcp);
			towerInTheMiddleOfARoof(ctx, server, mcp);
			topOfATowerInTheMiddleOfARoof(ctx, server, mcp);
			buildsAHipRoof(ctx, server, mcp);
			laysBeams(ctx, server, mcp);
			buildsWhatHangsFromAbove(ctx, server, mcp);
			looksForThemWithoutHoldingTheGame(ctx, server, mcp);
		}
	}

	/** They could be lost: without a pickaxe cobblestone drops nothing, and what drops can fall where nobody picks it up. */
	private static void keepsWhatTheBuildingTakes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("cobblestone 5"));
		String reply = mcp.call(ctx, "build", blocks("cobblestone at=0,251..255,0"));
		checkStart("OK built=2 left=3 pos=", reply, "a column without a block to spare");
		checkEnd(" hint=\"" + GET_SOME + "\"\nleft\n- cobblestone n=3 at=0,253..255,0 why=\"no open way leads to a place from which you see and reach it" + TOO_FEW + "\"",
			reply, "a column without a block to spare");
		checkThere(server, "a column without a block to spare", "cobblestone at=0,251..252,0");
		expectCarried(ctx, server, "cobblestone 3", "after a column without a block to spare");
	}

	/** Of a kind that the building takes, too. */
	private static void standsOnWhatIsLeftOver(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("cobblestone 8", "stone_pickaxe"));
		String column = "cobblestone at=0,251..255,0";
		checkFinished(5, mcp.call(ctx, "build", blocks(column)), "a column with blocks to spare");
		checkThere(server, "a column with blocks to spare", column);
	}

	/** One is there to stand on, and not enough. */
	private static void tellsThatThereAreTooFew(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 5", "dirt 1"));
		String reply = mcp.call(ctx, "build", blocks(COLUMN));
		checkStart("OK built=3 left=2 pos=", reply, "a column with one block to spare");
		checkEnd("\nleft\n- oak_planks n=2 at=0,254..255,0 why=\"no open way leads to a place from which you see and reach it, also not on a pillar of 1 block" + TOO_FEW + "\"",
			reply, "a column with one block to spare");
		checkThere(server, "a column with one block to spare", "oak_planks at=0,251..253,0");
	}

	private static void takesThemAwayWhenTheBlocksRunOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 4", "dirt 8"));
		String reply = mcp.call(ctx, "build", blocks(COLUMN));
		checkStart("OK built=4 left=1 stopped=no_blocks ", reply, "a column with a block too few");
		checkEnd("\nleft\n- oak_planks at=0,255,0\nmissing\n- oak_planks n=1", reply, "a column with a block too few");
		checkThere(server, "a column with a block too few", "oak_planks at=0,251..254,0");
	}

	/** Water stands beside every place of a pillar, and in the only place for a block that connects another. It does not flow until something changes. */
	private static void placesNoneInWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		String pool = "water at=-12..12,251,-12..12\nopen at=0,251,-3..-1\nstone at=0,251,0";
		server.runCommand("fill -12 251 -12 12 251 12 water strict");
		server.runCommand("fill 0 251 -3 0 251 -1 air strict");
		BlockScene.placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "stone");
		carry(ctx, server, 0, List.of("oak_planks 4", "dirt 8"));
		checkStart("OK built=1 left=3 pos=0,251,-", mcp.call(ctx, "build", blocks("oak_planks at=0,252..255,0")), "a column in a pool");
		checkThere(server, "a column in a pool", pool, "oak_planks at=0,252,0");
		mcp.call(ctx, "build", flag("forget"));

		build(ctx, server, 0, -3);
		// Vanilla: water that was beside others that went is looked at again 5 ticks later (WaterFluid.getTickDelay), and new water there would flow then.
		ctx.waitTicks(6);
		// From beyond its rim, a row of 3 helper blocks does not get to the middle.
		server.runCommand("fill -1 251 -1 1 251 1 water strict");
		BlockScene.placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "water");
		carry(ctx, server, 0, List.of("oak_planks 1", "dirt 8"));
		checkStart("ERR NOT_BUILT | no block was placed, and 1 is left: nothing is next to it to place it against; ", mcp.call(ctx, "build", blocks("oak_planks at=0,252,0")),
			"a block above water");
		checkThere(server, "a block above water", "water at=-1..1,251,-1..1");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void tellsWhatTouchesNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9", "dirt 8"));
		checkStart("ERR NOT_BUILT | no block was placed, and 9 are left: nothing is next to it to place it against; you are at ",
			mcp.call(ctx, "build", blocks("oak_planks at=0..2,255,0..2")), "a platform in the air");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** A helper block does not come to where a torch is. */
	private static void standsBetweenTorches(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		String torches = "torch at=-3..3,251,-3..3\nopen at=0,251,0;-2,251,-2";
		fill(server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET, 3), "torch");
		for (BlockPos free : List.of(new BlockPos(0, FEET, 0), new BlockPos(-2, FEET, -2))) fill(server, free, free, "air");
		carry(ctx, server, 0, List.of("oak_planks 5", "dirt 8"));
		String column = "oak_planks at=0,251..255,0";
		checkFinished(5, mcp.call(ctx, "build", blocks(column)), "a column between torches");
		checkThere(server, "a column between torches", torches, column);
	}

	/** Nothing of the building leads up to it. */
	private static void standsHigherForWhatIsLeft(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 20", "dirt 21"));
		String column = "oak_planks at=0,251..270,0";
		checkFinished(20, mcp.call(ctx, "build", blocks(column)), "a column of 20 blocks");
		checkThere(server, "a column of 20 blocks", column);
		digAsUsual(ctx, server);
	}

	/** From up there it is only 3 blocks to the top of the post, but it stands too far from the rock. */
	private static void goesDownToWhereAHighPillarStands(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		digAtOnce(ctx, server);
		String rock = "stone at=-10..-8,251..258,-10..-8;-9,257,-7;-9,256,-6;-9,255,-5;-9,254,-4;-9,253,-3;-9,252,-2;-9,251,-1";
		String post = "stone at=8,251..260,0";
		BuildScene.fill(ctx, server, new BlockPos(-10, FEET, -10), new BlockPos(-8, 258, -8), "stone");
		for (int step = 0; step < 7; step++) BuildScene.fill(ctx, server, new BlockPos(-9, FEET + step, -1 - step), new BlockPos(-9, FEET + step, -1 - step), "stone");
		BuildScene.fill(ctx, server, new BlockPos(8, FEET, 0), new BlockPos(8, 260, 0), "stone");
		GotoDriver.teleport(ctx, server, -9, 259, -9);
		carry(ctx, server, 0, List.of("oak_planks 1", "dirt 14"));
		checkFinished(1, mcp.call(ctx, "build", blocks("oak_planks at=8,261,0")), "a block on a post, from a rock");
		checkThere(server, "a block on a post, from a rock", rock, post, "oak_planks at=8,261,0");
		digAsUsual(ctx, server);
	}

	/** The helper block goes on top of the post, which one sees only from 4 blocks above the floor. */
	private static void connectsWhatIsHighUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		String post = "stone at=0,251..254,0";
		fill(server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 3, 0), "stone");
		carry(ctx, server, 0, List.of("oak_planks 1", "dirt 8"));
		checkFinished(1, mcp.call(ctx, "build", blocks("oak_planks at=0,256,0")), "a block above a gap");
		checkThere(server, "a block above a gap", post, "oak_planks at=0,256,0");
		digAsUsual(ctx, server);
	}

	/**
	 * The row begins at a helper block behind it, below a roof. Once the row is there, that one could be reached only from a platform on the other side for which the
	 * blocks are lacking.
	 */
	private static void takesOneAwayBeforeItIsHidden(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		digAtOnce(ctx, server);
		String there = "stone at=-1,251..259,0;5,251..259,0;0..4,259,0;-1..7,256,-3..-2";
		for (int x = -1; x <= 5; x += 6) fill(server, new BlockPos(x, FEET, 0), new BlockPos(x, FEET + 8, 0), "stone");
		fill(server, new BlockPos(0, FEET + 8, 0), new BlockPos(4, FEET + 8, 0), "stone");
		fill(server, new BlockPos(-1, FEET + 5, -3), new BlockPos(7, FEET + 5, -2), "stone");
		teleport(ctx, server, 2, FEET + 6, -3);
		carry(ctx, server, 0, List.of("oak_planks 5", "dirt 4"));
		String row = "oak_planks at=0..4,258,-1";
		String reply = mcp.call(ctx, "build", blocks(row + "\ngold_block at=6..7,256,-1..3;0..5,256,2..3"));
		checkStart("OK built=5 left=22 stopped=no_blocks pos=", reply, "a row that hides its helper block");
		checkThere(server, "a row that hides its helper block", there, row);
		mcp.call(ctx, "build", flag("forget"));
		digAsUsual(ctx, server);
	}

	/** Each takes a row of two helper blocks. The player gets up to the second one over a pillar that is not in its way, and begins no other row before. */
	private static void laysLogsOnPosts(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		String posts = "stone at=-6,251..255,0;0,251..255,0;6,251..255,0";
		for (int x = -6; x <= 6; x += 6) fill(server, new BlockPos(x, FEET, 0), new BlockPos(x, FEET + 4, 0), "stone");
		// Enough for all three, even when none is picked up again: what drops flies off to a side by chance.
		carry(ctx, server, 0, List.of("oak_log 3", "dirt 18"));
		var building = mcp.send("build", blocks("oak_log[axis=x] at=-6,256,0;0,256,0;6,256,0"));
		Set<BlockPos> beside = new HashSet<>();
		while (!building.isDone()) {
			ctx.waitTick();
			server.runOnServer(s -> BlockPos.betweenClosedStream(-8, FEET + 4, 0, 8, FEET + 5, 0).filter(pos -> s.overworld().getBlockState(pos).is(Blocks.DIRT))
				.forEach(pos -> beside.add(pos.immutable())));
		}
		checkFinished(3, mcp.await(ctx, "build", building), "logs on posts");
		checkThere(server, "logs on posts", posts, "oak_log[axis=x] at=-6,256,0;0,256,0;6,256,0");
		if (beside.size() != 6) throw new AssertionError("logs on posts: expected 2 helper blocks beside each of the 3 posts, but there were some at " + beside);
		digAsUsual(ctx, server);
	}

	/** Two go beside the post, and four under the feet of who places the second one. With one less, the player does not even begin. */
	private static void leavesALogWithTooFew(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		fill(server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 4, 0), "stone");
		carry(ctx, server, 0, List.of("oak_log", "dirt 5"));
		checkStart("ERR NOT_BUILT | no block was placed, and 1 is left: it can only become oak_log[axis=y] and not oak_log[axis=x] with the blocks that are there now" + TOO_FEW,
			mcp.call(ctx, "build", blocks("oak_log[axis=x] at=0,256,0")), "a log on a post with too few helper blocks");
		checkThere(server, "a log on a post with too few helper blocks", "stone at=0,251..255,0");
		expectCarried(ctx, server, "dirt 5, oak_log 1", "after a log on a post with too few helper blocks");
		mcp.call(ctx, "build", flag("forget"));
		digAsUsual(ctx, server);
	}

	/** From the block below, a jump does not get onto a slab, so the pillar is one higher than for the roof itself. */
	private static void getsOverAnEaveOfSlabs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -10);
		fill(server, new BlockPos(-6, FEET + 4, -6), new BlockPos(6, FEET + 4, 6), "smooth_stone_slab");
		fill(server, new BlockPos(-5, FEET, -5), new BlockPos(5, FEET + 4, 5), "stone");
		carry(ctx, server, 0, List.of("oak_planks 2", "dirt 5"));
		checkFinished(2, mcp.call(ctx, "build", blocks("oak_planks at=0,256..257,0")), "blocks on a roof with an eave of slabs");
	}

	/** The player gets up and down over a pillar under the eave. With a slab on top of it they could still stand there, but not take it away any more. */
	private static void comesDownFromARoofOfSlabs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("iron_shovel", "stone_bricks 64", "stone_bricks 14", "stone_brick_slab 63", "oak_door 1", "torch 4", "dirt 8"));
		String hut = """
			stone_bricks at=-2..2,251..254,-3..3
			open at=-1..1,251..254,-2..2
			oak_door[facing=south] at=0,251,-3
			stone_brick_slab at=-3..3,255,-4..4
			torch at=-5,251,-5;5,251,-5;-5,251,5;5,251,5""";
		checkFinished(146, mcp.call(ctx, "build", blocks(hut)), "a roof of slabs");
		checkThere(server, "a roof of slabs", hut);
		digAsUsual(ctx, server);
	}

	/** Beside the tower there is only the roof, so the way up to it is at the edge of that, which is no part of the design. */
	private static void towerInTheMiddleOfARoof(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -10);
		fill(server, new BlockPos(-6, FEET, -6), new BlockPos(6, FEET + 4, 6), "stone");
		carry(ctx, server, 0, List.of("oak_planks 27", "dirt 8"));
		checkFinished(27, mcp.call(ctx, "build", blocks("oak_planks at=-1..1,256..258,-1..1")), "a tower in the middle of a roof");
	}

	/** The tower stands but for its top, which is out of reach from the roof. So it takes one pillar up to the roof, and another one on it. */
	private static void topOfATowerInTheMiddleOfARoof(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -8);
		fill(server, new BlockPos(-5, FEET, -5), new BlockPos(5, FEET + 4, 5), "stone");
		fill(server, new BlockPos(-1, FEET + 5, -1), new BlockPos(1, FEET + 10, 1), "stone");
		carry(ctx, server, 0, List.of("oak_planks 9", "dirt 16"));
		checkFinished(9, mcp.call(ctx, "build", blocks("oak_planks at=-1..1,262,-1..1")), "the top of a tower in the middle of a roof");
		checkThere(server, "the top of a tower in the middle of a roof", "stone at=-5..5,251..255,-5..5;-1..1,256..261,-1..1", "oak_planks at=-1..1,262,-1..1");
	}

	/** On top of a house without a way up. Its rows touch only at their edges, so that the upper ones begin with helper blocks, which come out again before the roof is closed. */
	private static void buildsAHipRoof(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		digAtOnce(ctx, server);
		String house = "stone at=-3..3,251..256,-3..3";
		fill(server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET + 5, 3), "stone");
		carry(ctx, server, 0, List.of("oak_stairs 40", "oak_planks 9", "dirt 15"));
		String roof = """
			oak_stairs[facing=south] at=-3..3,257,-3;-2..2,258,-2
			oak_stairs[facing=north] at=-3..3,257,3;-2..2,258,2
			oak_stairs[facing=east] at=-3,257,-2..2;-2,258,-1..1
			oak_stairs[facing=west] at=3,257,-2..2;2,258,-1..1
			oak_planks at=-1..1,259,-1..1""";
		checkFinished(49, mcp.call(ctx, "build", blocks(roof)), "a hip roof");
		checkThere(server, "a hip roof", house, roof);
		digAsUsual(ctx, server);
	}

	/** A log only comes to lie when it is placed against something in its line. Before the first one, there is nothing: the posts and the wall are below. */
	private static void laysBeams(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 11", "oak_log 7", "dirt 8"));
		String gate = "oak_planks at=-3,251..252,0;3,251..252,0;-3..3,254,0\noak_log[axis=x] at=-3..3,253,0";
		checkFinished(18, mcp.call(ctx, "build", blocks(gate)), "a beam between two posts");
		checkThere(server, "a beam between two posts", gate);

		build(ctx, server, -3, 0);
		carry(ctx, server, 0, List.of("oak_planks 14", "oak_log 7", "dirt 8"));
		String wall = "oak_planks at=0,251..252,-3..3\noak_log[axis=z] at=0,253,-3..3";
		checkFinished(21, mcp.call(ctx, "build", blocks(wall)), "a beam on a wall");
		checkThere(server, "a beam on a wall", wall);
	}

	/**
	 * They get at the only block that something holds from the top of a pillar that ends right below the roof. There is too little for all of it, so the
	 * lowest layer that is held comes first, and the pillar that touches a lower one does not make it that one.
	 * Measured: under a roof of 3 by 3, or one that is only 3 thick, this also passes when the pillar does make it that one.
	 */
	private static void buildsWhatHangsFromAbove(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		digAtOnce(ctx, server);
		BuildScene.fill(ctx, server, new BlockPos(0, 264, 0), new BlockPos(0, 264, 0), "stone");
		carry(ctx, server, 0, List.of("oak_planks 4", "dirt 12"));
		String reply = mcp.call(ctx, "build", blocks("oak_planks at=-2..2,259..263,-2..2"));
		checkStart("OK built=4 left=121 stopped=no_blocks ", reply, "a roof below a block");
		checkThere(server, "a roof below a block", "stone at=0,264,0", "oak_planks at=0,260..263,0");
		digAsUsual(ctx, server);
		mcp.call(ctx, "build", flag("forget"));
	}

	/** Beside thousands of places there is room for one, but nothing to place it against. */
	private static void looksForThemWithoutHoldingTheGame(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		carry(ctx, server, 0, List.of("oak_planks 64", "dirt 8"));
		long begin = System.nanoTime();
		checkStart("ERR NOT_BUILT | no block was placed, and 3125 are left: nothing is next to it to place it against; ",
			mcp.call(ctx, "build", blocks("oak_planks at=-12..12,259..263,-12..12")), "a large roof in the air");
		long ms = (System.nanoTime() - begin) / 1_000_000;
		// Measured: 600 ms, 3,200 when the rows of helper blocks were worked out anew for each stage, and 6,300 when each of these places was looked at from everywhere on the floor.
		if (ms > 3_000) throw new AssertionError("a large roof in the air: the game stood still for up to " + ms + " ms");
		mcp.call(ctx, "build", flag("forget"));
	}
}
