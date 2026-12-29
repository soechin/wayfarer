package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.checkStart;

/** What {@code build} heeds at machines, so that they run when they are finished. */
public class BuildMachineGameTest implements FabricClientGameTest {
	private static final String COLUMN = "oak_planks at=0,251..255,0";
	/** In the air beside a post. Each one hands on to the next, so none of them has anything to be placed against. */
	private static final String RING = "hopper[facing=east] at=1..2,253,0\nhopper[facing=south] at=3,253,0..1\nhopper[facing=west] at=2..3,253,2\nhopper[facing=north] at=1,253,1..2";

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
			standsAsideOfHoppers(ctx, server, mcp);
			leavesWhatOnlyAPillarBesideHoppersReaches(ctx, server, mcp);
			placesPistonsFromInsideFirst(ctx, server, mcp);
			closesARingOfHoppers(ctx, server, mcp);
			setsWhatClicksSet(ctx, server, mcp);
		}
	}

	/** Between the player and the column lies a row of hoppers, into which what drops from a pillar right beside it would fall. */
	private static void standsAsideOfHoppers(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		digAtOnce(ctx, server);
		String hoppers = "hopper at=-4..4,251,-2";
		BuildScene.fill(ctx, server, new BlockPos(-4, FEET, -2), new BlockPos(4, FEET, -2), "hopper");
		carry(ctx, server, 0, List.of("oak_planks 5", "dirt 8"));
		var building = mcp.send("build", blocks(COLUMN));
		Set<BlockPos> beside = new HashSet<>();
		while (!building.isDone()) {
			ctx.waitTick();
			server.runOnServer(s -> BlockPos.betweenClosedStream(-5, FEET + 1, -3, 5, FEET + 8, -1).filter(pos -> s.overworld().getBlockState(pos).is(Blocks.DIRT))
				.forEach(pos -> beside.add(pos.immutable())));
		}
		checkFinished(5, mcp.await(ctx, "build", building), "a column beside hoppers");
		checkThere(server, "a column beside hoppers", hoppers, COLUMN);
		if (!beside.isEmpty()) throw new AssertionError("a column beside hoppers: helper blocks would fall into them from " + beside);
		checkEmpty(server, "a column beside hoppers", new BlockPos(-4, FEET, -2), new BlockPos(4, FEET, -2));
		digAsUsual(ctx, server);
	}

	/** They lie all around the column, so that a pillar from which the player would reach its top stands beside one. */
	private static void leavesWhatOnlyAPillarBesideHoppersReaches(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		digAtOnce(ctx, server);
		BuildScene.fill(ctx, server, new BlockPos(-3, FEET, -3), new BlockPos(3, FEET, 3), "hopper");
		BuildScene.fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET, 0), "oak_planks");
		carry(ctx, server, 0, List.of("oak_planks 4", "dirt 8"));
		String reply = mcp.call(ctx, "build", blocks(COLUMN));
		checkStart("OK built=2 left=2 pos=", reply, "a column in the middle of hoppers");
		checkEnd("\nleft\n- oak_planks n=2 at=0,254..255,0 why=\"no open way leads to a place from which you see and reach it, also not on a pillar of 5 blocks; beside a hopper,"
			+ " a pillar ends no higher than the hopper, because its blocks would fall into it when you take them away\"", reply, "a column in the middle of hoppers");
		mcp.call(ctx, "build", flag("forget"));
		digAsUsual(ctx, server);
	}

	/** A piston faces whoever places it, so these three come from inside a room without a door. The last gap is one that is closed from outside, in the glass. */
	private static void placesPistonsFromInsideFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 7, 0);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("glass 36", "stone 12", "piston 3", "dirt 8"));
		String room = room("0..2,252,1");
		checkFinished(51, mcp.call(ctx, "build", blocks(room)), "a room with pistons in a wall");
		checkThere(server, "a room with pistons in a wall", room);
		// Both gaps of this one are two blocks high, and the player is at the one in the glass.
		build(ctx, server, 7, 0);
		BuildScene.fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(3, FEET + 3, 1), "glass");
		BuildScene.fill(ctx, server, new BlockPos(-1, FEET, 1), new BlockPos(3, FEET + 2, 1), "stone");
		BuildScene.fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(2, FEET + 2, 0), "air");
		BuildScene.fill(ctx, server, new BlockPos(3, FEET, 0), new BlockPos(3, FEET + 1, 0), "air");
		BuildScene.fill(ctx, server, new BlockPos(1, FEET, 1), new BlockPos(1, FEET + 1, 1), "air");
		room = room("1,251,1");
		String missing = "glass at=3,251..252,0\nstone at=1,252,1\npiston[facing=north] at=1,251,1";
		carry(ctx, server, 0, List.of("glass 2", "stone", "piston", "dirt 8"));
		checkFinished(4, mcp.call(ctx, "build", blocks(missing)), "two gaps of a room");
		checkThere(server, "two gaps of a room", room);
		digAsUsual(ctx, server);
	}

	/** @param pistons where they are, in the wall in the south */
	private static String room(String pistons) {
		return "glass at=-1..3,251..253,-1;-1,251..253,0;3,251..253,0;-1..3,254,-1..1\nstone at=-1..3,251..253,1\npiston[facing=north] at=" + pistons;
	}

	/** A hopper is turned to what it is placed against, so the first one needs a helper block where another one is to be. */
	private static void closesARingOfHoppers(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String post = "oak_planks at=0,251..253,0";
		build(ctx, server, 1, -4);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("hopper 8", "oak_planks 3", "dirt 8"));
		checkFinished(11, mcp.call(ctx, "build", blocks(post + "\n" + RING)), "a ring of hoppers");
		checkThere(server, "a ring of hoppers", post, RING);
		checkEmpty(server, "a ring of hoppers", new BlockPos(1, FEET + 2, 0), new BlockPos(3, FEET + 2, 2));
		digAsUsual(ctx, server);
	}

	/** One repeater is there already, for which the player carries none. Another one is out of sight once the stone around it is there. */
	private static void setsWhatClicksSet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String set = "repeater[facing=north,delay=1] at=-4,251,0\nrepeater[facing=north,delay=2] at=-2,251,0\nrepeater[facing=east,delay=4] at=0,251,0\n"
			+ "comparator[facing=south,mode=subtract] at=2,251,0\ndaylight_detector[inverted=true] at=4,251,0\nlever[face=floor,facing=north,powered=true] at=6,251,0\n"
			+ "oak_trapdoor[facing=north,open=true] at=-4,251,3\noak_fence_gate[facing=north,open=true] at=-2,251,3\noak_door[facing=north,open=true] at=0,251,3";
		String hidden = "stone at=3..5,251..252,3..5\nrepeater[facing=north,delay=3] at=4,251,4";
		build(ctx, server, 0, -3);
		BuildScene.fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET, 0), "repeater[facing=east]");
		carry(ctx, server, 0, List.of("repeater 3", "comparator", "daylight_detector", "lever", "oak_trapdoor", "oak_fence_gate", "oak_door", "stone 17"));
		checkFinished(27, mcp.call(ctx, "build", blocks(set + "\n" + hidden)), "what clicks set");
		checkThere(server, "what clicks set", set, hidden);
	}

	private static void checkEmpty(TestServerContext server, String when, BlockPos from, BlockPos to) {
		int inside = server.computeOnServer(s -> BlockPos.betweenClosedStream(from, to).mapToInt(pos -> s.overworld().getBlockEntity(pos) instanceof Container hopper
			&& !hopper.isEmpty() ? 1 : 0).sum());
		if (inside > 0) throw new AssertionError(when + ": something is in " + inside + " of them");
	}
}
