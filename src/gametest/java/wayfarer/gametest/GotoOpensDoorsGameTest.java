package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.PauseControls;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;

/** {@code goto} opens the closed doors on the way and closes them behind the player. The start is north of a wall across the whole floor. */
public class GotoOpensDoorsGameTest implements FabricClientGameTest {
	private static final BlockPos START = new BlockPos(0, FEET, 0);
	private static final BlockPos BEFORE = FLOOR.north();
	private static final BlockPos BEHIND = FLOOR.south();
	private static final BlockPos BEYOND = new BlockPos(0, FEET, 4);
	private static final String DOOR = "oak_door at " + text(FLOOR);
	/** The error when the wall shuts the player in. */
	private static final String SHUT_IN = "ERR NO_PATH | no walking route to " + text(BEYOND)
		+ ": you cannot walk out of the area you are in; the nearest place you can reach is " + text(BEFORE);
	private static final String ANOTHER_WAY = "call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks";
	private static final String MAKE_PATH = " | hint=" + ANOTHER_WAY;
	private static final String IN_VAIN = ", then call goto again; when that fails too, " + ANOTHER_WAY;
	private static final String OPEN_IT = " | hint=open the door that is named here with switch_block" + IN_VAIN;
	/** Blocks that the server lets nobody use, as in a protected area of a server. The client does not know of it. */
	private static final Set<BlockPos> PROTECTED = ConcurrentHashMap.newKeySet();

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseBlockCallback.EVENT.register((_, level, _, hit) ->
			!level.isClientSide() && PROTECTED.contains(hit.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			goesIntoAClosedRoomAndOut(ctx, server, mcp);
			goesThroughOneDoorAfterTheOther(ctx, server, mcp);
			closesTheDoorsBeforeACorner(ctx, server, mcp);
			goesOverAStepWithADoorOnIt(ctx, server, mcp);
			setsOutInTheDoorway(ctx, server, mcp);
			getsOutOfTheDoorwayOfAnIronDoor(ctx, server, mcp);
			goesPastTheLeafFromBehindTheDoor(ctx, server, mcp);
			leavesADoorOpenThatWasOpen(ctx, server, mcp);
			waitsOnAPressurePlate(ctx, server, mcp);
			tellsOfADoorThatDoesNotOpenFromBehind(ctx, server, mcp);
			leavesAnIronDoorClosedThatHoldsATorch(ctx, server, mcp);
			closesAWoodenDoorFromAPressurePlate(ctx, server, mcp);
			looksForAnotherWayWhenAPressurePlateDoesNothing(ctx, server, mcp);
			takesAShortDetourInstead(ctx, server, mcp);
			doesNotOpenOtherDoors(ctx, server, mcp);
			namesTheGateOfAPen(ctx, server, mcp);
			looksForAnotherWayWhenTheServerKeepsItClosed(ctx, server, mcp);
			looksForAnotherWayWhenAMobIsInFrontOfIt(ctx, server, mcp);
			tellsOfADoorThatItCannotClose(ctx, server, mcp);
			tellsOfADoorThatAPauseLeavesOpen(ctx, server, mcp);
			doesNotTellOfADoorThatSomebodyElseHasClosed(ctx, server, mcp);
			aClosedDoorIsNoTarget(ctx, server, mcp);
		}
	}

	/** With the leaf of the closed door on the far side and on the near side, and with the hinge on either side. */
	private static void goesIntoAClosedRoomAndOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos inside = new BlockPos(1, FEET, 5);
		for (String door : List.of("facing=south", "facing=south,hinge=right", "facing=north", "facing=north,hinge=right")) {
			clear(ctx, server);
			server.runCommand("fill -2 " + Y + " 2 2 " + (FEET + 2) + " 6 stone hollow");
			placeDoor(ctx, server, FLOOR, "oak_door", door);
			teleport(ctx, server, START.getX(), FEET, START.getZ());
			for (BlockPos end : List.of(inside, START)) {
				expectOpened(true, goes(ctx, mcp, end, "OK pos=" + text(end), "through a door with " + door), "a door with " + door);
				expectDoor(server, FLOOR, false, "a door with " + door + ", behind the player");
			}
		}
		clear(ctx, server);
	}

	/** With room between them to close the first one before the second, and right behind each other. */
	private static void goesThroughOneDoorAfterTheOther(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos second : List.of(new BlockPos(2, FEET, 4), FLOOR.south())) {
			wall(ctx, server, FLOOR);
			row(ctx, server, second.getZ());
			placeDoor(ctx, server, second, "copper_door", "facing=north");
			teleport(ctx, server, START.getX(), FEET, START.getZ());
			for (BlockPos end : List.of(new BlockPos(0, FEET, 6), START)) {
				goes(ctx, mcp, end, "OK pos=" + text(end), "through two doors");
				expectDoor(server, FLOOR, false, "the first of two doors");
				expectDoor(server, second, false, "the second of two doors");
			}
		}
		clear(ctx, server);
	}

	/** Three right behind each other. The way turns to the side in the last doorway, and from behind the corner the wall hides the first door. */
	private static void closesTheDoorsBeforeACorner(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos second = FLOOR.south();
		BlockPos third = second.south();
		wall(ctx, server, FLOOR);
		row(ctx, server, second.getZ());
		placeDoor(ctx, server, second, "oak_door", "facing=south");
		// Open, its leaf is to the west.
		placeDoor(ctx, server, third, "oak_door", "facing=south,hinge=right");
		place(ctx, server, third.south(), "stone");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		BlockPos end = new BlockPos(1, FEET, 6);
		goes(ctx, mcp, end, "OK pos=" + text(end), "through three doors and around the corner");
		for (BlockPos door : List.of(FLOOR, second, third)) expectDoor(server, door, false, "the door at " + text(door) + " before a corner");
		clear(ctx, server);
	}

	/** It is opened and closed from a block farther down. */
	private static void goesOverAStepWithADoorOnIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FRONT);
		place(ctx, server, FLOOR, "stone");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		for (BlockPos end : List.of(BEYOND, START)) {
			goes(ctx, mcp, end, "OK pos=" + text(end), "over a step with a closed door on it");
			expectDoor(server, FRONT, false, "a door on a step");
		}
		clear(ctx, server);
	}

	/** The leaf is on the side to the north. */
	private static void setsOutInTheDoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos end : List.of(START, BEYOND)) {
			wall(ctx, server, FLOOR);
			teleport(ctx, server, FLOOR.getX(), FEET, FLOOR.getZ());
			expectOpened(end.equals(START), goes(ctx, mcp, end, "OK pos=" + text(end), "out of the doorway of a closed door"), "a door on the way to " + text(end));
			expectDoor(server, FLOOR, false, "a door whose doorway the player has left");
		}
		clear(ctx, server);
	}

	/** To the side of the leaf, with the leaf on either side. Only a pressure plate opens it, so the player goes back onto the one on the other side first. */
	private static void getsOutOfTheDoorwayOfAnIronDoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos end : List.of(START, BEYOND)) {
			ironDoor(ctx, server, end.equals(START) ? "facing=south" : "facing=north", "stone_pressure_plate", BEFORE, BEHIND);
			teleport(ctx, server, FLOOR.getX(), FEET, FLOOR.getZ());
			String when = "out of the doorway of an iron door to " + text(end);
			expectOpened(true, goes(ctx, mcp, end, "OK pos=" + text(end), when), "the door " + when);
			awaitClosed(ctx, server);
		}
		clear(ctx, server);
	}

	/** To a hole in the wall beside the doorway, where the leaf is once the door is open, and back. So the player closes it from behind and goes back into the doorway. */
	private static void goesPastTheLeafFromBehindTheDoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		gap(ctx, server, 1);
		BlockPos hole = FLOOR.east();
		for (BlockPos side : List.of(hole.north(), hole.south())) {
			place(ctx, server, side, "stone");
			place(ctx, server, side.above(), "stone");
		}
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		for (BlockPos end : List.of(hole, START)) {
			expectOpened(true, goes(ctx, mcp, end, "OK pos=" + text(end), "past the leaf of a door"), "a door on the way to " + text(end));
			expectDoor(server, FLOOR, false, "a door beside whose leaf the player goes");
		}
		clear(ctx, server);
	}

	private static void leavesADoorOpenThatWasOpen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		placeDoor(ctx, server, FLOOR, "oak_door", "facing=south,open=true");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "through an open door");
		expectDoor(server, FLOOR, true, "a door that was open before");

		// Only the plate can open this one, and it closes the door again.
		wall(ctx, server, FLOOR);
		PROTECTED.addAll(List.of(FLOOR, FRONT));
		place(ctx, server, BEFORE, "stone_pressure_plate");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		expectOpened(true, goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "over a pressure plate"), "a door behind a pressure plate");
		ctx.waitFor(mc -> !isOpen(mc.level, FLOOR));
		PROTECTED.clear();
		clear(ctx, server);
	}

	/**
	 * An iron door with a pressure plate on both sides, with the leaf on the far side and on the near side and with the hinge on either side: straight
	 * through, back with a turn on the plate, and through once more from there. Each time the plates close it behind the player.
	 */
	private static void waitsOnAPressurePlate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String plate : List.of("stone_pressure_plate", "oak_pressure_plate")) {
			for (String door : List.of("facing=south", "facing=south,hinge=right", "facing=north", "facing=north,hinge=right")) {
				ironDoor(ctx, server, door, plate, BEFORE, BEHIND);
				teleport(ctx, server, START.getX(), FEET, START.getZ());
				for (BlockPos end : List.of(BEHIND.east(2), BEFORE.west(2), BEYOND)) {
					String when = "over a " + plate + " through a door with " + door + " to " + text(end);
					expectOpened(true, goes(ctx, mcp, end, "OK pos=" + text(end), when), "the door " + when);
					awaitClosed(ctx, server);
				}
			}
		}
		clear(ctx, server);
	}

	private static void tellsOfADoorThatDoesNotOpenFromBehind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		ironDoor(ctx, server, "facing=south", "stone_pressure_plate", BEFORE);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND) + " one_way=" + text(FLOOR), "through a door with a pressure plate only in front");
		awaitClosed(ctx, server);
		goes(ctx, mcp, START, "ERR NO_PATH | no walking route to " + text(START) + ": you cannot walk out of the area you are in; the nearest place you can reach is "
			+ text(BEHIND) + MAKE_PATH, "back from there");
		clear(ctx, server);
	}

	/** Nobody opens it by hand, so the hint is to take off the torch. Then the pressure plate opens the door. */
	private static void leavesAnIronDoorClosedThatHoldsATorch(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos torch = FRONT.north();
		ironDoor(ctx, server, "facing=south", "stone_pressure_plate", BEFORE);
		place(ctx, server, torch, "wall_torch[facing=north]");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		expectOpened(false, goes(ctx, mcp, BEYOND, SHUT_IN + "; iron_door at " + text(FLOOR) + " stays closed, because wall_torch at " + text(torch)
			+ " would come off or down with it | hint=call break_block for what would come off or down with the door that is named here" + IN_VAIN,
			"with a torch on an iron door"), "an iron door with a torch");
		GotoDriver.checkStart("OK broke=wall_torch pos=" + text(torch), mcp.call(ctx, "break_block", target(torch)), "for the torch on the door");
		expectOpened(true, goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND) + " one_way=" + text(FLOOR), "after what the hint says"), "the iron door without the torch");
		clear(ctx, server);
	}

	/** The plate behind it holds it open as well, but the player who stands there closes it, and it stays closed when they leave. */
	private static void closesAWoodenDoorFromAPressurePlate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		place(ctx, server, BEHIND, "stone_pressure_plate");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		expectOpened(true, goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "through a wooden door with a pressure plate behind it"), "a wooden door");
		expectDoor(server, FLOOR, false, "a wooden door with a pressure plate behind it");
		ctx.waitFor(mc -> !mc.level.getBlockState(BEHIND).getValue(BlockStateProperties.POWERED));
		expectDoor(server, FLOOR, false, "a wooden door after the pressure plate has gone up");
		clear(ctx, server);
	}

	/** The door has a signal already, so the plate changes nothing about it. */
	private static void looksForAnotherWayWhenAPressurePlateDoesNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		ironDoor(ctx, server, "facing=south,powered=true", "stone_pressure_plate", BEFORE);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, SHUT_IN + "; iron_door at " + text(FLOOR) + " did not open: the pressure plate in front of it did not open it; stopped at "
			+ text(BEFORE) + " | hint=switch the lever beside the door that is named here with switch_block, or place one right beside it with place_block first" + IN_VAIN,
			"with a pressure plate that does not open the door");

		ironDoor(ctx, server, "facing=south", "heavy_weighted_pressure_plate", BEFORE);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		expectOpened(false, goes(ctx, mcp, BEYOND, SHUT_IN + MAKE_PATH, "with a pressure plate of iron"), "a door with a pressure plate of iron");
		clear(ctx, server);
	}

	private static void takesAShortDetourInstead(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int gap : List.of(1, 3)) {
			wall(ctx, server, FLOOR);
			gap(ctx, server, gap);
			teleport(ctx, server, START.getX(), FEET, START.getZ());
			boolean opened = goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "past a gap " + gap + " blocks beside a door");
			expectOpened(gap == 3, opened, "a door " + gap + " blocks beside a gap");
			expectDoor(server, FLOOR, false, "a door beside a gap");
		}
		clear(ctx, server);
	}

	private static void doesNotOpenOtherDoors(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		placeDoor(ctx, server, FLOOR, "iron_door", "facing=south");
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, SHUT_IN + MAKE_PATH, "with an iron door");
		clear(ctx, server);

		wall(ctx, server, FLOOR);
		BlockPos torch = FRONT.north();
		place(ctx, server, torch, "wall_torch[facing=north]");
		expectOpened(false, goes(ctx, mcp, BEYOND, SHUT_IN + "; " + DOOR + " stays closed, because wall_torch at " + text(torch)
			+ " would come off or down with it; switch_block opens it all the same" + OPEN_IT, "with a torch on the door"), "a door with a torch");
		expectOnServer(server, torch, "wall_torch", "on a door that goto left alone");
		gap(ctx, server, 3);
		goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "around a door with a torch");
		expectOnServer(server, torch, "wall_torch", "on a door that goto went around");

		wall(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, -3);
		var walk = mcp.send("goto", target(BEYOND));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		place(ctx, server, torch, "wall_torch[facing=north]");
		check(SHUT_IN + "; " + DOOR + " did not open: wall_torch at " + text(torch) + " would come off or down with it; switch_block opens it all the same"
			+ "; stopped at " + text(BEFORE) + OPEN_IT, mcp.await(ctx, "goto", walk), "with a torch that somebody puts on the door meanwhile");
		expectOnServer(server, torch, "wall_torch", "on a door that goto left alone after all");
		clear(ctx, server);
	}

	private static void namesTheGateOfAPen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		clear(ctx, server);
		server.runCommand("fill -2 " + FEET + " -2 2 " + FEET + " 2 oak_fence hollow");
		server.runCommand("fill -1 " + FEET + " -1 1 " + FEET + " 1 air");
		place(ctx, server, FLOOR, "oak_fence_gate[facing=south]");
		teleport(ctx, server, 0, FEET, 0);
		String shut = ": you cannot walk out of the area you are in; the nearest place you can reach is " + text(BEFORE) + "; the fence gate at " + text(FLOOR)
			+ " stays closed, because animals could get out | hint=open the fence gate that is named here with switch_block" + IN_VAIN;
		goes(ctx, mcp, BEYOND, "ERR NO_PATH | no walking route to " + text(BEYOND) + shut, "in a pen");
		goes(ctx, mcp, BEYOND.above(3), "ERR NO_PATH | no walking route to x=" + BEYOND.getX() + " z=" + BEYOND.getZ() + " at any height" + shut, "in a pen, to a place in the air");
		BlockPos far = BEYOND.south(200);
		goes(ctx, mcp, far, "OK pos=" + text(BEFORE) + " left=" + (far.getZ() - BEFORE.getZ()) + " hint=\"call goto again with the same target to go on from there\"", "in a pen, to far away");
		goes(ctx, mcp, far, "ERR NO_PATH | no walking route to " + text(far) + shut, "in a pen, to far away once more");
		BlockPos chest = BEYOND.south(2);
		row(ctx, server, BEYOND.getZ() + 1);
		place(ctx, server, chest, "chest");
		check("ERR CANNOT_REACH | " + text(chest) + " is too far away; you reach 4.5 blocks from your eyes; no way was found to a safe place from which you reach it"
			+ " | hint=call goto to a place beside it, then call it again", mcp.call(ctx, "chest", target(chest)), "a chest outside of the pen");
		JsonObject open = target(FLOOR);
		open.addProperty("state", "open");
		check("OK block=oak_fence_gate pos=" + text(FLOOR) + " state=open", mcp.call(ctx, "switch_block", open), "switch_block from inside");
		goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "out of the pen through its open gate");
		clear(ctx, server);
	}

	private static void looksForAnotherWayWhenTheServerKeepsItClosed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		PROTECTED.addAll(List.of(FLOOR, FRONT));
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, SHUT_IN + "; " + DOOR + " did not open: the server has oak_door[facing=south,half=lower,hinge=left,open=false,powered=false]"
			+ " there after switching " + DOOR + " to open; it may not allow it; stopped at " + text(BEFORE) + OPEN_IT, "with a protected door");
		checkKeyboard(ctx, "goto in front of a protected door");
		gap(ctx, server, 3);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, "OK pos=" + text(BEYOND), "around a protected door");
		expectDoor(server, FLOOR, false, "a protected door");
		PROTECTED.clear();
		clear(ctx, server);
	}

	/** The leaf of this one is on the far side, so that there is room for a mob in front of it. The player waits for 3 seconds. */
	private static void looksForAnotherWayWhenAMobIsInFrontOfIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		placeDoor(ctx, server, FLOOR, "oak_door", "facing=north");
		BlockScene.summonVillager(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		goes(ctx, mcp, BEYOND, SHUT_IN + "; " + DOOR + " did not open: something is in the way of " + DOOR + ", such as a mob; stopped at " + text(BEFORE) + OPEN_IT,
			"with a villager in the doorway");
		expectDoor(server, FLOOR, false, "a door behind a villager");
		BlockScene.removeVillager(ctx, server, FLOOR);
		clear(ctx, server);
	}

	private static void tellsOfADoorThatItCannotClose(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		var walk = mcp.send("goto", target(BEYOND));
		while (!server.computeOnServer(s -> isOpen(s.overworld(), FLOOR))) ctx.waitTick();
		PROTECTED.addAll(List.of(FLOOR, FRONT));
		check("OK pos=" + text(BEYOND) + " left_open=" + text(FLOOR), mcp.await(ctx, "goto", walk), "when the server keeps the door open");
		expectDoor(server, FLOOR, true, "a door that the server keeps open");
		PROTECTED.clear();
		clear(ctx, server);
	}

	/** Right after the click, and on the way through. */
	private static void tellsOfADoorThatAPauseLeavesOpen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos place : List.of(BEFORE, FLOOR)) {
			wall(ctx, server, FLOOR);
			teleport(ctx, server, START.getX(), FEET, START.getZ());
			var walk = mcp.send("goto", target(BEYOND));
			ctx.waitFor(mc -> mc.player.blockPosition().equals(place) && isOpen(mc.level, FLOOR));
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			check("ERR PAUSED | the user paused you; stopped at " + text(place) + "; left open: " + DOOR
				+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "goto", walk), "when paused at " + text(place));
			checkKeyboard(ctx, "goto after a pause at " + text(place));
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTicks(2);
			expectDoor(server, FLOOR, true, "a door that a pause has left open");
		}
		clear(ctx, server);
	}

	/** Right after goto has opened it, which ends the walk, and behind the player when goto could not close it. */
	private static void doesNotTellOfADoorThatSomebodyElseHasClosed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		var walk = mcp.send("goto", target(BEYOND));
		ctx.waitFor(mc -> isOpen(mc.level, FLOOR) && mc.player.input.keyPresses.forward());
		placeDoor(ctx, server, FLOOR, "oak_door", "facing=south");
		check("ERR STUCK | the blocks on the way changed; stopped at " + text(BEFORE) + " | hint=call it again with the same target; when that fails too, pick another target",
			mcp.await(ctx, "goto", walk), "when somebody closes the door in front of the player");

		BlockPos end = new BlockPos(0, FEET, 6);
		wall(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		walk = mcp.send("goto", target(end));
		while (!server.computeOnServer(s -> isOpen(s.overworld(), FLOOR))) ctx.waitTick();
		PROTECTED.addAll(List.of(FLOOR, FRONT));
		// The player stops to close it a block before that.
		ctx.waitFor(mc -> mc.player.blockPosition().equals(BEYOND));
		expectDoor(server, FLOOR, true, "a door that the server keeps open");
		placeDoor(ctx, server, FLOOR, "oak_door", "facing=south");
		check("OK pos=" + text(end), mcp.await(ctx, "goto", walk), "when somebody closes the door behind the player");
		PROTECTED.clear();
		clear(ctx, server);
	}

	private static void aClosedDoorIsNoTarget(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		wall(ctx, server, FLOOR);
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		String closed = " is not a place to stand, because the oak_door there is closed | hint=pick a place in front of the door or behind it";
		for (BlockPos half : List.of(FLOOR, FRONT)) goes(ctx, mcp, half, "ERR NO_PATH | " + text(half) + closed, "to a closed door");
		String anyHeight = "ERR NO_PATH | x=" + FLOOR.getX() + " z=" + FLOOR.getZ() + closed;
		check(anyHeight, mcp.call(ctx, "goto", GotoDriver.target(FLOOR.getX(), FLOOR.getZ())), "to a closed door, at any height");
		for (BlockPos beside : List.of(FLOOR.below(), FRONT.above())) goes(ctx, mcp, beside, anyHeight, "to a block below or above a closed door");
		clear(ctx, server);
	}

	/** Checks the reply, and answers whether the door on the {@link BlockScene#FLOOR} was open at any time until then. */
	private static boolean goes(ClientGameTestContext ctx, McpTestClient mcp, BlockPos end, String reply, String when) {
		var walk = mcp.send("goto", target(end));
		boolean opened = false;
		while (!walk.isDone()) {
			ctx.waitTick();
			opened |= ctx.computeOnClient(mc -> isOpen(mc.level, FLOOR));
		}
		check(reply, mcp.await(ctx, "goto", walk), when);
		return opened;
	}

	/** A wall across the whole floor, with a closed door in it and nothing left from before. */
	private static void wall(ClientGameTestContext ctx, TestServerContext server, BlockPos door) {
		clear(ctx, server);
		row(ctx, server, door.getZ());
		placeDoor(ctx, server, door, "oak_door", "facing=south");
	}

	/** The same with an iron door and with pressure plates. */
	private static void ironDoor(ClientGameTestContext ctx, TestServerContext server, String properties, String plate, BlockPos... places) {
		wall(ctx, server, FLOOR);
		for (BlockPos pos : places) place(ctx, server, pos, plate);
		placeDoor(ctx, server, FLOOR, "iron_door", properties);
	}

	/** Until the pressure plate that opened it has gone up. */
	private static void awaitClosed(ClientGameTestContext ctx, TestServerContext server) {
		ctx.waitFor(mc -> !isOpen(mc.level, FLOOR));
		expectDoor(server, FLOOR, false, "a door behind a pressure plate");
	}

	private static void row(ClientGameTestContext ctx, TestServerContext server, int z) {
		server.runCommand("fill -3 " + FEET + " " + z + " 3 " + (FEET + 2) + " " + z + " stone");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-3, FEET, z, 3, FEET + 2, z).noneMatch(pos -> mc.level.getBlockState(pos).isAir()));
	}

	/** In the wall, so many blocks to the east of the door. */
	private static void gap(ClientGameTestContext ctx, TestServerContext server, int east) {
		place(ctx, server, FRONT.east(east), "air");
		place(ctx, server, FLOOR.east(east), "air");
	}

	private static boolean isOpen(Level level, BlockPos door) {
		return Stream.of(door, door.above()).map(level::getBlockState).anyMatch(GotoOpensDoorsGameTest::open);
	}

	private static boolean open(BlockState half) {
		return half.getValueOrElse(BlockStateProperties.OPEN, false);
	}

	private static void expectOpened(boolean expected, boolean opened, String what) {
		if (opened != expected) throw new AssertionError(what + " should " + (expected ? "" : "not ") + "have been opened");
	}

	/** Both halves of it. */
	private static void expectDoor(TestServerContext server, BlockPos door, boolean open, String what) {
		boolean right = server.computeOnServer(s -> Stream.of(door, door.above()).allMatch(half -> open(s.overworld().getBlockState(half)) == open));
		if (!right) throw new AssertionError(what + " should be " + (open ? "open" : "closed") + " on the server");
	}
}
