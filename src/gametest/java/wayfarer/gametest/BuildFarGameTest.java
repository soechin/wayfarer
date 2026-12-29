package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.fill;

/** {@code build} gets into a large building whose way in is so long that a search all around the player ends before it is found. */
public class BuildFarGameTest implements FabricClientGameTest {
	/** On the ground of a flat world. */
	private static final int FLOOR = -60;
	/**
	 * How many chunks the player sees to each side. As long as the search takes in open ground that far away, it has more places to try than it may: that is a
	 * circle around them of 90 blocks.
	 */
	private static final int VIEW = 8;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		int before = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
		ctx.runOnClient(mc -> mc.options.renderDistance().set(VIEW));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			atTheEndOfTenCorridors(ctx, server, mcp);
		} finally {
			ctx.runOnClient(mc -> mc.options.renderDistance().set(before));
		}
	}

	/**
	 * Each leads back beside the one before it. The player stands right outside of the last one, and the way in is on the other side. Measured: with eight
	 * of them a search all around the player still gets in, so this would also pass if {@code Look.way} did not go to the building first.
	 */
	private static void atTheEndOfTenCorridors(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> walls = new ArrayList<>(List.of("-12,-60..-58,-9..9", "12,-60..-58,-9..9"));
		for (int i = 0; i <= 10; i++) {
			int z = 2 * i - 10;
			// The gap at the end of each is where the next one begins.
			walls.add(i == 10 ? "-12..12,-60..-58," + z : i % 2 == 0 ? "-12,-60..-58," + z + ";-10..12,-60..-58," + z : "-12..10,-60..-58," + z + ";12,-60..-58," + z);
		}
		teleport(ctx, server, 0, FLOOR, 13);
		fill(server, new BlockPos(-12, FLOOR, -10), new BlockPos(12, FLOOR + 2, 10), "oak_planks");
		for (int i = 0; i < 10; i++) {
			int z = 2 * i - 10;
			int gap = i % 2 == 0 ? -11 : 11;
			fill(server, new BlockPos(-11, FLOOR, z + 1), new BlockPos(11, FLOOR + 2, z + 1), "air");
			fill(server, new BlockPos(gap, FLOOR, z), new BlockPos(gap, FLOOR + 2, z), "air");
		}
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(11, FLOOR, 8)) && mc.level.getChunkSource().hasChunk(0, VIEW - 1) && mc.level.getChunkSource().hasChunk(0, 1 - VIEW));
		server.runCommand("gamemode survival @a");
		carry(ctx, server, 0, List.of("crafting_table 1"));
		String design = "oak_planks at=" + String.join(";", walls) + "\ncrafting_table at=-11,-60,9";
		checkStart("OK built=1 pos=", mcp.call(ctx, "build", blocks(design)), "a table at the end of ten corridors");
	}
}
