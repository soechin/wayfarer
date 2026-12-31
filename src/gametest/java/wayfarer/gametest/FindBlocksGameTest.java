package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.tools.FindBlocksTool;
import wayfarer.client.world.BlockSearch;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.text;

/**
 * {@code find_blocks} refuses outside a world, and in one tells where the nearest blocks of the kinds that the AI names are, high in the
 * air where there are no others: also those in the middle of stone, but only the sources of water. It says which kinds there are none of,
 * and when a part of the area is not loaded. A search that takes many frames answers the same as one that takes a single one.
 */
public class FindBlocksGameTest implements FabricClientGameTest {
	private static final int WATER_WEST = 11;
	private static final BlockPos CLAY = new BlockPos(0, FEET, 20);
	private static final BlockPos OTHER_STONE = new BlockPos(0, FEET, -30);
	/** The farthest that count, each in the last chunk or section that has any. */
	private static final BlockPos FAR_CLAY = new BlockPos(BlockSearch.RADIUS, FEET, 0);
	private static final BlockPos BRICKS = new BlockPos(0, FEET - BlockSearch.RADIUS, 0);
	/** As near along each axis, but 65 blocks away in a straight line. */
	private static final BlockPos TOO_FAR = new BlockPos(46, FEET, 46);
	private static final int FLOOR_BLOCKS = 7 * 10;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", find(ctx, mcp, "stone"), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			ctx.waitFor(mc -> ChunkPos.rangeClosed(ChunkPos.ZERO, ChunkPos.containing(FAR_CLAY).x())
				.allMatch(chunk -> mc.level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null));
			// A trough with a source at its far end, which flows toward the player.
			server.runCommand("fill " + (-WATER_WEST - 1) + " " + Y + " -1 -6 " + FEET + " 1 andesite");
			server.runCommand("fill " + -WATER_WEST + " " + FEET + " 0 -7 " + FEET + " 0 air");
			server.runCommand("setblock " + -WATER_WEST + " " + FEET + " 0 water");
			ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(-7, FEET, 0)).is(Blocks.WATER));
			placeAsGenerated(ctx, server, CLAY, "clay");
			placeAsGenerated(ctx, server, FAR_CLAY, "clay");
			placeAsGenerated(ctx, server, TOO_FAR, "spawner");
			place(ctx, server, OTHER_STONE, OtherModsStone.ID);
			server.runCommand("fill " + corner(BRICKS, -1) + " " + corner(BRICKS, 1) + " andesite");
			place(ctx, server, BRICKS, "nether_bricks");

			String first = "OK pos=0," + FEET + ",0 r=" + BlockSearch.RADIUS;
			String ids = "clay, minecraft:nether_bricks,water,spawner,lava," + OtherModsStone.ID;
			String water = "\n- water pos=" + -WATER_WEST + "," + FEET + ",0 dir=w dist=" + WATER_WEST;
			String others = "\n- " + OtherModsStone.ID + " pos=" + text(OTHER_STONE) + " dir=n dist=30"
				+ "\n- nether_bricks pos=" + text(BRICKS) + " dir=here dist=" + BlockSearch.RADIUS
				+ "\nnot_found blocks=spawner,lava";
			String everything = first + water + "\n- clay n=2 pos=" + text(CLAY) + " dir=s dist=20 others=" + text(FAR_CLAY) + others;
			check(everything, find(ctx, mcp, ids), "with everything loaded");
			check(everything, findSlowly(ctx, ids), "with everything loaded, one chunk in each frame");
			if (ctx.computeOnClient(mc -> new BlockSearch(mc.level, mc.player.blockPosition(), List.of(Blocks.CLAY)).goOn(0))) {
				throw new AssertionError("a search should stop after the first chunk when the frame has no more time for it");
			}

			String floor = find(ctx, mcp, "stone");
			String start = first + "\n- stone n=" + FLOOR_BLOCKS + " pos=0," + Y + ",0 dir=here dist=1 others=";
			if (!floor.startsWith(start) || floor.contains("not_found")) {
				throw new AssertionError("find_blocks for the floor: expected <" + start + "...> but was <" + floor + ">");
			}

			check("ERR INVALID_ARGUMENT | there is no block wheat_seeds, Stone | hint=write the id of the block, which can differ from that of its item, "
				+ "such as wheat for wheat_seeds", find(ctx, mcp, "stone,wheat_seeds,Stone"), "for what is no block");
			check("ERR INVALID_ARGUMENT | air is almost everywhere | hint=leave it out; to see which places are air, call inspect_area", find(ctx, mcp, "cave_air"), "for air");

			// As when the server does not send it, because the view distance is too short.
			ctx.runOnClient(mc -> mc.level.getChunkSource().drop(ChunkPos.containing(FAR_CLAY)));
			ctx.waitFor(mc -> !mc.level.getBlockState(FAR_CLAY).is(Blocks.CLAY));
			String partly = first + " partly_loaded=true hint=\"a part of the area is still unknown: when nothing here fits, call find_blocks again; when it still says so, go 30 blocks on with goto in the direction in"
				+ " which you want to look, then call it again\"" + water + "\n- clay pos=" + text(CLAY) + " dir=s dist=20" + others;
			check(partly, find(ctx, mcp, ids), "with a chunk that is not loaded");
			check(partly, findSlowly(ctx, ids), "with a chunk that is not loaded, one chunk in each frame");
		}
	}

	private static String find(ClientGameTestContext ctx, McpTestClient mcp, String blocks) {
		JsonObject args = new JsonObject();
		args.addProperty("blocks", blocks);
		return mcp.call(ctx, "find_blocks", args);
	}

	/** The reply when a frame has time for one chunk only. In this scene a search for the AI is over within one frame. */
	private static String findSlowly(ClientGameTestContext ctx, String blocks) {
		CompletableFuture<ToolResult> reply = CompletableFuture.supplyAsync(() -> {
			try {
				return FindBlocksTool.find(blocks, 0);
			} catch (Exception e) {
				throw new AssertionError("find_blocks did not answer", e);
			}
		});
		while (!reply.isDone()) ctx.waitTick();
		return reply.join().text();
	}

	private static String corner(BlockPos pos, int out) {
		return (pos.getX() + out) + " " + (pos.getY() + out) + " " + (pos.getZ() + out);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("find_blocks " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
