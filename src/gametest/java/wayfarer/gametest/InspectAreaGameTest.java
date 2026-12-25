package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;

/**
 * {@code inspect_area} refuses outside a world, and in one tells which block is where in a box: what is on a small floor high in the air,
 * with equal neighbors joined, and with that part of the state that is not the default. It says what is above the world or not loaded, and
 * refuses a box that is too large.
 */
public class InspectAreaGameTest implements FabricClientGameTest {
	private static final int HEAD = FEET + 1;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the player to open a world, then call get_status", inspect(ctx, mcp, 0, Y, 0, 0, Y, 0),
			"on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			placeAsGenerated(ctx, server, new BlockPos(1, Y, 1), "farmland[moisture=7]");
			placeAsGenerated(ctx, server, new BlockPos(2, Y, 1), "farmland");
			placeAsGenerated(ctx, server, new BlockPos(1, FEET, 1), "wheat[age=7]");
			placeAsGenerated(ctx, server, new BlockPos(2, FEET, 1), "wheat");
			placeAsGenerated(ctx, server, new BlockPos(3, FEET, -3), "oak_leaves[distance=3,persistent=true]");
			placeAsGenerated(ctx, server, new BlockPos(3, HEAD, -3), "oak_leaves[distance=4,persistent=true]");
			placeAsGenerated(ctx, server, new BlockPos(-2, FEET, 2), "oak_door[facing=east,open=true]");
			placeAsGenerated(ctx, server, new BlockPos(-2, HEAD, 2), "oak_door[facing=east,half=upper,open=true]");
			place(ctx, server, new BlockPos(-3, FEET, 6), OtherModsStone.ID);
			placeAsGenerated(ctx, server, new BlockPos(0, HEAD, -1), "cave_air");
			// A trough for two blocks of water, one of them flowing.
			server.runCommand("fill -1 " + FEET + " 4 2 " + FEET + " 6 andesite");
			server.runCommand("fill 0 " + FEET + " 5 1 " + FEET + " 5 air");
			server.runCommand("setblock 0 " + FEET + " 5 water");
			ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET, 5)).is(Blocks.WATER));

			check(("OK from=-3,Y,-3 to=3,HEAD,6 air=121"
				+ "\n- stone n=68 at=-3..3,Y,-3..0;-3..0,Y,1..6;3,Y,1..6;1..2,Y,2..6"
				+ "\n- farmland[moisture=7] at=1,Y,1"
				+ "\n- farmland at=2,Y,1"
				+ "\n- oak_leaves[persistent=true] n=2 at=3,FEET..HEAD,-3"
				+ "\n- wheat[age=7] at=1,FEET,1"
				+ "\n- wheat at=2,FEET,1"
				+ "\n- oak_door[facing=east,open=true] at=-2,FEET,2"
				+ "\n- andesite n=10 at=-1..2,FEET,4;-1,FEET,5..6;2,FEET,5..6;0..1,FEET,6"
				+ "\n- water at=0,FEET,5"
				+ "\n- water[level=1] at=1,FEET,5"
				+ "\n- " + OtherModsStone.ID + " at=-3,FEET,6"
				+ "\n- oak_door[facing=east,half=upper,open=true] at=-2,HEAD,2")
				.replace("HEAD", "" + HEAD).replace("FEET", "" + FEET).replace("Y", "" + Y),
				inspect(ctx, mcp, 3, Y, 6, -3, HEAD, -3), "of the scene");

			int top = ctx.computeOnClient(mc -> mc.level.getMaxY());
			check("OK from=0," + top + ",0 to=0," + (top + 2) + ",0 air=1\noutside_world n=2 at=0," + (top + 1) + ".." + (top + 2) + ",0",
				inspect(ctx, mcp, 0, top, 0, 0, top + 2, 0), "at the top of the world");
			check("ERR INVALID_ARGUMENT | a box of 10 by 11 by 10 has more than 1000 blocks | hint=ask for a smaller box, or for one part after the other",
				inspect(ctx, mcp, 0, 0, 0, 9, 10, 9), "of too many blocks");

			// As when the server does not send it, because the view distance is too short.
			BlockPos west = new BlockPos(-1, Y, 0);
			ctx.runOnClient(mc -> mc.level.getChunkSource().drop(ChunkPos.containing(west)));
			ctx.waitFor(mc -> mc.level.getBlockState(west).isAir());
			check("OK from=-3," + Y + ",0 to=0," + Y + ",0 air=0\n- stone at=0," + Y + ",0\nnot_loaded n=3 at=-3..-1," + Y + ",0",
				inspect(ctx, mcp, -3, Y, 0, 0, Y, 0), "with a chunk that is not loaded");
		}
	}

	private static String inspect(ClientGameTestContext ctx, McpTestClient mcp, int x1, int y1, int z1, int x2, int y2, int z2) {
		JsonObject args = new JsonObject();
		args.addProperty("x1", x1);
		args.addProperty("y1", y1);
		args.addProperty("z1", z1);
		args.addProperty("x2", x2);
		args.addProperty("y2", y2);
		args.addProperty("z2", z2);
		return mcp.call(ctx, "inspect_area", args);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("inspect_area " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
