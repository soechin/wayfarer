package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Cell;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;

/** {@code goto} through the doorways of doors, in a wall across the whole floor. The start is north of it. */
public class GotoDoorwayGameTest implements FabricClientGameTest {
	private static final BlockPos NORTH_WEST = new BlockPos(-2, FEET, 0);
	private static final BlockPos NORTH_EAST = new BlockPos(2, FEET, 0);
	private static final BlockPos SOUTH_WEST = new BlockPos(-2, FEET, 4);
	private static final BlockPos SOUTH_EAST = new BlockPos(2, FEET, 4);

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
			readsDoors(ctx, server);
			goesPastTheLeaf(ctx, server, mcp);
			setsOutAndArrivesInADoorway(ctx, server, mcp);
			goesUpAStepIntoADoorway(ctx, server, mcp);
			goesAroundALeafInTheWay(ctx, server, mcp);
		}
	}

	/** A closed door has its leaf at the back, seen from the way it faces, and an open one on the side of its hinge. */
	private static void readsDoors(ClientGameTestContext ctx, TestServerContext server) {
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			checkLeaf(ctx, server, "facing=" + facing + ",hinge=left", facing.getOpposite());
			checkLeaf(ctx, server, "facing=" + facing + ",hinge=right", facing.getOpposite());
			checkLeaf(ctx, server, "facing=" + facing + ",hinge=left,open=true", facing.getCounterClockWise());
			checkLeaf(ctx, server, "facing=" + facing + ",hinge=right,open=true", facing.getClockWise());
		}
		clear(ctx, server);
	}

	private static void checkLeaf(ClientGameTestContext ctx, TestServerContext server, String properties, Direction leaf) {
		clear(ctx, server);
		placeDoor(ctx, server, FLOOR, "oak_door", properties);
		Cell expected = Cell.doorway(leaf.getStepX(), leaf.getStepZ());
		for (BlockPos half : List.of(FLOOR, FRONT)) {
			Cell read = ctx.computeOnClient(mc -> new LevelGrid(mc.player).cell(half.getX(), half.getY(), half.getZ()));
			if (!read.equals(expected)) throw new AssertionError("a door with " + properties + " should be " + expected + ", but is " + read);
		}
	}

	/** Both ways, and from both sides, so that the player has to line up before the door. */
	private static void goesPastTheLeaf(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String door : List.of("oak_door hinge=left", "oak_door hinge=right", "iron_door hinge=left")) {
			wall(ctx, server, 3);
			placeDoor(ctx, server, FLOOR, door.split(" ")[0], "facing=south,open=true," + door.split(" ")[1]);
			teleport(ctx, server, 0, FEET, 0);
			for (BlockPos end : List.of(SOUTH_EAST, NORTH_WEST, SOUTH_WEST, NORTH_EAST)) walk(ctx, mcp, end, "through an open " + door);
		}
		clear(ctx, server);
	}

	private static void setsOutAndArrivesInADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, 3);
		placeDoor(ctx, server, FLOOR, "oak_door", "facing=south,open=true");
		teleport(ctx, server, FLOOR.getX(), FLOOR.getY(), FLOOR.getZ());
		walk(ctx, mcp, SOUTH_EAST, "out of a doorway");
		walk(ctx, mcp, FLOOR, "into a doorway");
		walk(ctx, mcp, NORTH_WEST, "on to the other side");
		clear(ctx, server);
	}

	private static void goesUpAStepIntoADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, 4);
		placeDoor(ctx, server, FRONT, "oak_door", "facing=south,open=true");
		teleport(ctx, server, NORTH_WEST.getX(), FEET, NORTH_WEST.getZ());
		check("OK pos=" + text(SOUTH_EAST), mcp.call(ctx, "goto", target(SOUTH_EAST)), "over a step with a door on it");
		check("OK pos=" + text(NORTH_EAST), mcp.call(ctx, "goto", target(NORTH_EAST)), "back over it");
		clear(ctx, server);
	}

	/** The leaf of an open door is across the way when the door faces along the wall. */
	private static void goesAroundALeafInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String door : List.of("oak_door facing=east,open=true", "iron_door facing=south")) {
			wall(ctx, server, 3);
			placeDoor(ctx, server, FLOOR, door.split(" ")[0], door.split(" ")[1]);
			teleport(ctx, server, 0, FEET, 0);
			checkStart("ERR NO_PATH | no walking route to " + text(SOUTH_WEST) + ": you cannot walk out of the area", mcp.call(ctx, "goto", target(SOUTH_WEST)),
				"with only " + door);
			place(ctx, server, new BlockPos(3, FEET + 1, 2), "air");
			place(ctx, server, new BlockPos(3, FEET, 2), "air");
			walk(ctx, mcp, SOUTH_WEST, "around " + door);
		}
		clear(ctx, server);
	}

	private static void walk(ClientGameTestContext ctx, McpTestClient mcp, BlockPos end, String when) {
		var walk = mcp.send("goto", target(end));
		while (!walk.isDone()) {
			ctx.waitTick();
			if (ctx.computeOnClient(mc -> mc.player.horizontalCollision)) {
				throw new AssertionError("goto " + when + ": the player should run into nothing, but did at " + ctx.computeOnClient(mc -> mc.player.position()));
			}
		}
		check("OK pos=" + text(end), mcp.await(ctx, "goto", walk), when);
	}

	/** Without any door or gap from before. */
	private static void wall(ClientGameTestContext ctx, TestServerContext server, int height) {
		clear(ctx, server);
		BlockPos end = new BlockPos(3, FEET + height - 1, 2);
		server.runCommand("fill -3 " + FEET + " 2 " + end.getX() + " " + end.getY() + " " + end.getZ() + " stone");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(new BlockPos(-3, FEET, 2), end).noneMatch(pos -> mc.level.getBlockState(pos).isAir()));
	}
}
