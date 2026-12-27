package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BuildScene.SIDE;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.fill;

/** {@code build} places all blocks of a design, whatever its shape, and leaves nothing else there. {@link BuildStopsGameTest} has what keeps it from that. */
public class BuildGameTest implements FabricClientGameTest {
	/** Floor, walls and a flat roof, with a doorway in the north and two windows. */
	private static final String HOUSE = "cobblestone at=-2..2,251..255,0..4\nopen at=-1..1,252..254,1..3;0,252..253,0\nglass at=-2,253,2;2,253,2";
	private static final int HOUSE_BLOCKS = 96;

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
			wallInACorridor(ctx, server, mcp);
			portalFrame(ctx, server, mcp);
			portalFrameWithoutCorners(ctx, server, mcp);
			fillsAPool(ctx, server, mcp);
			digsPlants(ctx, server, mcp);
			digsLeavesOfATree(ctx, server, mcp);
			shelterFromInside(ctx, server, mcp);
			closesATunnel(ctx, server, mcp);
			comesDownToGoOn(ctx, server, mcp);
			buildsOverAnEdge(ctx, server, mcp);
			goesOnAfterAPushIntoWater(ctx, server, mcp);
			house(ctx, server, mcp);
			houseInCreativeMode(ctx, server, mcp);
		}
	}

	private static void house(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("cobblestone 64", "cobblestone 30", "dirt 16", "glass 2"));
		checkFinished(HOUSE_BLOCKS, mcp.call(ctx, "build", blocks(HOUSE)), "a house");
		checkThere(server, "a house", HOUSE);
		checkKeyboard(ctx, "after a house");
		digAsUsual(ctx, server);
	}

	/** The player carries nothing, and may not use commands. */
	private static void houseInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		carry(ctx, server, 0, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		JsonObject counting = blocks(HOUSE);
		counting.addProperty("only_count", true);
		GotoDriver.check("OK blocks=96 left=96\nneeded\n- cobblestone n=94 left=94 carried=unlimited\n- glass n=2 left=2 carried=unlimited",
			mcp.call(ctx, "build", counting), "counting a house in creative mode");
		checkFinished(HOUSE_BLOCKS, mcp.call(ctx, "build", blocks(HOUSE)), "a house in creative mode");
		checkThere(server, "a house in creative mode", HOUSE);
		checkKeyboard(ctx, "after a house in creative mode");
	}

	/** From a rock beside the place, from which they reach a part of it. Nobody jumps up there again. */
	private static void comesDownToGoOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int height = 2; height <= 3; height++) {
			build(ctx, server, 0, -3);
			String rock = "stone at=0,251.." + (Y + height) + ",-3";
			fill(server, new BlockPos(0, FEET, -3), new BlockPos(0, Y + height, -3), "stone");
			teleport(ctx, server, 0, FEET + height, -3);
			carry(ctx, server, 0, List.of("oak_planks 18", "dirt 8"));
			String wall = "oak_planks at=-4..4,251..252,-1";
			checkFinished(18, mcp.call(ctx, "build", blocks(wall)), "a wall from a rock " + height + " high");
			checkThere(server, "a wall from a rock " + height + " high", wall, rock);
		}
	}

	/** Off the floor, where the only side to place the first block against is that of the block below the player. */
	private static void buildsOverAnEdge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, SIDE - 2, 0);
		carry(ctx, server, 0, List.of("oak_planks 3"));
		BlockPos first = new BlockPos(SIDE + 1, Y, 0);
		checkFinished(3, mcp.call(ctx, "build", blocks("oak_planks at=13..15,250,0")), "a plank over the edge");
		checkThere(server, "beside a plank over the edge");
		if (!server.computeOnServer(s -> BlockPos.betweenClosedStream(first, first.east(2)).allMatch(pos -> s.overworld().getBlockState(pos).is(Blocks.OAK_PLANKS)))) {
			throw new AssertionError("three planks should reach out over the edge");
		}
		fill(server, first, first.east(2), "air");
	}

	/** Something pushes the player into a pool, which is deep enough to swim, while they build a wall. */
	private static void goesOnAfterAPushIntoWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		String pool = "water at=-9..-7,249..250,-1..1";
		fill(server, new BlockPos(-10, Y - 2, -2), new BlockPos(-6, Y - 2, 2), "stone");
		fill(server, new BlockPos(-9, Y - 1, -1), new BlockPos(-7, Y, 1), "water");
		carry(ctx, server, 0, List.of("oak_planks 18"));
		String wall = "oak_planks at=-4..4,251..252,0";
		var building = mcp.send("build", blocks(wall));
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-4, FEET, 0, 4, FEET, 0).anyMatch(pos -> !mc.level.isEmptyBlock(pos)));
		server.runCommand("tp @a -7.5 " + (Y - 1) + " 0.5");
		checkFinished(18, mcp.await(ctx, "build", building), "a wall after a push into water");
		checkThere(server, "a wall after a push into water", pool, wall);
	}

	private static void wallInACorridor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		String corridor = "stone at=-12..-3,251..253,-6..6;3..12,251..253,-6..6;-12..12,254,-6..6";
		fill(server, new BlockPos(-SIDE, FEET, -6), new BlockPos(SIDE, FEET + 3, 6), "stone");
		fill(server, new BlockPos(-2, FEET, -6), new BlockPos(2, FEET + 2, 6), "air");
		teleport(ctx, server, 0, FEET, -4);
		carry(ctx, server, 0, List.of("oak_planks 16"));
		String wall = "oak_planks at=-2..2,251..253,0\nopen at=0,251..252,0";
		checkFinished(13, mcp.call(ctx, "build", blocks(wall)), "a wall in a corridor");
		checkThere(server, "a wall in a corridor", corridor, wall);
	}

	private static void portalFrame(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		carry(ctx, server, 0, List.of("obsidian 14", "dirt 8"));
		String frame = "obsidian at=0..3,251..255,0\nopen at=1..2,252..254,0";
		checkFinished(14, mcp.call(ctx, "build", blocks(frame)), "a portal frame");
		checkThere(server, "a portal frame", frame);
	}

	/** Its sides touch nothing until a helper block stands in the corner. */
	private static void portalFrameWithoutCorners(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		carry(ctx, server, 0, List.of("obsidian 10", "dirt 8"));
		String frame = "obsidian at=1..2,251,0;0,252..254,0;3,252..254,0;1..2,255,0";
		checkFinished(10, mcp.call(ctx, "build", blocks(frame)), "a portal frame without corners");
		checkThere(server, "a portal frame without corners", frame);
	}

	private static void fillsAPool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(server, new BlockPos(-2, Y, -1), new BlockPos(2, Y, 3), "water");
		carry(ctx, server, 0, List.of("oak_planks 25"));
		String floor = "oak_planks at=-2..2,250,-1..3";
		checkFinished(25, mcp.call(ctx, "build", blocks(floor)), "a pool");
		checkThere(server, "a pool", floor);
	}

	/** Grass gives way to a block, and a flower does not. */
	private static void digsPlants(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(server, new BlockPos(-1, Y, 0), new BlockPos(1, Y, 0), "grass_block");
		fill(server, new BlockPos(-1, FEET, 0), new BlockPos(-1, FEET, 0), "poppy");
		fill(server, new BlockPos(1, FEET, 0), new BlockPos(1, FEET, 0), "short_grass");
		carry(ctx, server, 0, List.of("oak_planks 3"));
		String row = "oak_planks at=-1..1,251,0";
		checkFinished(3, mcp.call(ctx, "build", blocks(row)), "a row on plants");
		checkThere(server, "a row on plants", "grass_block at=-1..1,250,0", row);
	}

	/** Those in places of the wall go. The one among them that somebody has placed stays, as do the others of the tree. */
	private static void digsLeavesOfATree(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(server, new BlockPos(0, FEET, 1), new BlockPos(0, FEET + 2, 1), "oak_log");
		fill(server, new BlockPos(-2, FEET + 1, 0), new BlockPos(2, FEET + 2, 0), "oak_leaves[persistent=false,distance=1]");
		fill(server, new BlockPos(1, FEET + 1, 1), new BlockPos(2, FEET + 2, 1), "oak_leaves[persistent=false,distance=1]");
		place(ctx, server, new BlockPos(2, FEET + 1, 0), "oak_leaves[persistent=true]");
		carry(ctx, server, 0, List.of("oak_planks 15", "dirt 8"));
		String reply = mcp.call(ctx, "build", blocks("oak_planks at=-2..2,251..253,0"));
		checkStart("OK built=14 left=1 pos=", reply, "a wall among leaves");
		checkEnd("\nleft\n- oak_planks at=2,252,0 why=\"oak_leaves is there, and build does not dig that\"", reply, "a wall among leaves");
		checkThere(server, "a wall among leaves", "oak_planks at=-2..2,251,0;-2..1,252,0;-2..2,253,0\noak_leaves at=2,252,0;1..2,252..253,1\noak_log at=0,251..253,1");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** The player stands where the room will be. Nothing forces them to stay in there. */
	private static void shelterFromInside(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 9", "dirt 8"));
		String shelter = "oak_planks at=-2..2,251..254,-2..2\nopen at=-1..1,251..253,-1..1";
		checkFinished(73, mcp.call(ctx, "build", blocks(shelter)), "a room without a door");
		checkThere(server, "a room without a door", shelter);
		digAsUsual(ctx, server);
	}

	/** From inside of it, although the way out is longer. */
	private static void closesATunnel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -8);
		String rock = "stone at=-3..3,251..254,0..8\nopen at=0,251..252,0..5";
		fill(server, new BlockPos(-3, FEET, 0), new BlockPos(3, FEET + 3, 8), "stone");
		fill(server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 1, 5), "air");
		teleport(ctx, server, 0, FEET, 4);
		carry(ctx, server, 0, List.of("oak_planks 2"));
		String mouth = "oak_planks at=0,251..252,0";
		checkFinished(2, mcp.call(ctx, "build", blocks(mouth)), "the mouth of a tunnel");
		checkThere(server, "the mouth of a tunnel", rock, mouth);
	}
}
