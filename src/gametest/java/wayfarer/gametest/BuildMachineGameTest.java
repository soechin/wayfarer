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
		int inside = server.computeOnServer(s -> BlockPos.betweenClosedStream(-4, FEET, -2, 4, FEET, -2).mapToInt(pos -> s.overworld().getBlockEntity(pos) instanceof Container hopper
			&& !hopper.isEmpty() ? 1 : 0).sum());
		if (inside > 0) throw new AssertionError("a column beside hoppers: something is in " + inside + " of them");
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
}
