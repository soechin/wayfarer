package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.buildFrame;
import static wayfarer.gametest.BlockScene.buildRing;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;

/** {@code enter_portal} in a real world: to the nether and the end and back again, and what keeps the player on this side. */
public class EnterPortalGameTest implements FabricClientGameTest {
	private static final Pattern THROUGH = Pattern.compile("OK dim=minecraft:(\\w+) pos=(-?\\d+),(-?\\d+),(-?\\d+)");
	/** The spawn point: on the floor of {@link BlockScene}, but not where the player goes into the portals. */
	private static final BlockPos SPAWN = new BlockPos(-2, FEET, 0);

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
			BlockScene.build(ctx, server);
			check("ERR INVALID_ARGUMENT | air at " + text(FLOOR) + " is no open nether_portal or end_portal | hint=call get_surroundings: it lists the portals near"
				+ " you. To open one, call use with flint_and_steel in an obsidian frame, or with ender_eye on an end_portal_frame",
				mcp.call(ctx, "enter_portal", target(FLOOR)), "without a portal");
			buildFrame(ctx, server);
			light(ctx, server);
			leavesByTheOtherHalf(ctx, server, mcp);
			leavesThroughADoor(ctx, server, mcp);
			triesOnlyOnceToStepUpToADoor(ctx, server, mcp);
			opensAGateFromInside(ctx, server, mcp);
			staysWhereNobodyMayGoThrough(ctx, server, mcp);
			staysWhenThePortalGoesOut(ctx, server, mcp);
			light(ctx, server);
			stopsOnAWayThatTakesTooLong(ctx, server, mcp);
			tellsOfADeathOnTheWay(ctx, server, mcp);
			goesToTheNetherAndBack(ctx, server, mcp);
			clear(ctx, server);
			goesToTheEndAndBack(ctx, server, mcp);
		}
	}

	private static void light(ClientGameTestContext ctx, TestServerContext server) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("fill " + corners(FLOOR, FLOOR.east().above(2)) + " nether_portal[axis=x]");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR.east().above(2)).is(Blocks.NETHER_PORTAL));
	}

	/** Between walls that leave only the block in front of its other half open. */
	private static void leavesByTheOtherHalf(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standInPortal(ctx, server);
		for (int up = 0; up <= 1; up++) place(ctx, server, FLOOR.north().east().above(up), "air");
		GotoDriver.check("OK pos=" + text(START), mcp.call(ctx, "goto", target(START)), "out by the other half of a portal");
		leave(ctx, server);
	}

	/** Right in front of the half in which the player stands. */
	private static void leavesThroughADoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standInPortal(ctx, server);
		placeDoor(ctx, server, FLOOR.north(), "oak_door", "facing=south");
		GotoDriver.check("OK pos=" + text(START), mcp.call(ctx, "goto", target(START)), "out of a portal through a closed door");
		if (server.computeOnServer(s -> s.overworld().getBlockState(FLOOR.north()).getValue(BlockStateProperties.OPEN))) {
			throw new AssertionError("the door in front of the portal should be closed again");
		}
		leave(ctx, server);
	}

	/** Something holds the player back in the middle of the portal, from where the crosshair does not meet the door. */
	private static void triesOnlyOnceToStepUpToADoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		standInPortal(ctx, server);
		placeDoor(ctx, server, FLOOR.north(), "oak_door", "facing=south");
		server.runCommand("attribute @p movement_speed base set 0");
		ctx.waitTicks(5);
		String reply = mcp.call(ctx, "goto", target(START));
		GotoDriver.checkStart("ERR NO_PATH | ", reply, "out of a portal when something holds the player back");
		if (!reply.contains("oak_door at " + text(FLOOR.north()) + " did not open: ")) throw new AssertionError("it should name the door that did not open: " + reply);
		server.runCommand("attribute @p movement_speed base reset");
		leave(ctx, server);
	}

	/** With a gate in front of each half. In the middle of a block of the portal, where the player stands, the crosshair meets nothing but the portal. */
	private static void opensAGateFromInside(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos gate : List.of(FLOOR.north(), FLOOR.north().east())) {
			standInPortal(ctx, server);
			for (BlockPos front : List.of(FLOOR.north(), FLOOR.north().east())) {
				place(ctx, server, front, "oak_fence_gate");
				place(ctx, server, front.above(), "air");
			}
			JsonObject open = target(gate);
			open.addProperty("state", "open");
			check("OK block=oak_fence_gate pos=" + text(gate) + " state=open you=" + text(FLOOR), mcp.call(ctx, "switch_block", open), "switch_block from inside");
			GotoDriver.check("OK pos=" + text(START), mcp.call(ctx, "goto", target(START)), "out through a gate opened from inside");
			leave(ctx, server);
		}
	}

	/** In the middle of one half of the portal, with stone in front of it and behind it, and for as long as it takes. */
	private static void standInPortal(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("gamerule players_nether_portal_default_delay 1000000");
		for (int z : new int[] {FLOOR.getZ() - 1, FLOOR.getZ() + 1}) server.runCommand("fill -1 " + FEET + " " + z + " 2 " + (FEET + 2) + " " + z + " stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(2, FEET + 2, FLOOR.getZ() + 1)).is(Blocks.STONE));
		GotoDriver.teleport(ctx, server, FLOOR.getX(), FLOOR.getY(), FLOOR.getZ());
	}

	/** Takes that away again. */
	private static void leave(ClientGameTestContext ctx, TestServerContext server) {
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
		for (int z : new int[] {FLOOR.getZ() - 1, FLOOR.getZ() + 1}) server.runCommand("fill -1 " + FEET + " " + z + " 2 " + (FEET + 2) + " " + z + " air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(2, FEET + 2, FLOOR.getZ() + 1)));
		server.runCommand("gamerule players_nether_portal_default_delay 80");
	}

	private static void staysWhereNobodyMayGoThrough(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("gamerule allow_entering_nether_using_portals false");
		check("ERR TIMEOUT | the portal did not take you away in 30 seconds; this server may not allow it | hint=leave it with goto and call enter_portal again;"
			+ " when that fails too, tell the user", mcp.call(ctx, "enter_portal", target(FLOOR)), "where the server lets nobody through");
		GotoDriver.checkKeyboard(ctx, "after waiting in vain");
		server.runCommand("gamerule allow_entering_nether_using_portals true");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static void staysWhenThePortalGoesOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var call = mcp.send("enter_portal", target(FLOOR));
		ctx.waitFor(mc -> mc.player.blockPosition().equals(FLOOR));
		server.runCommand("fill " + corners(FLOOR, FLOOR.east().above(2)) + " air");
		check("ERR STUCK | something moved you out of the portal, or it is gone; stopped at " + text(FLOOR) + " | hint=call enter_portal again",
			mcp.await(ctx, "enter_portal", call), "when the portal goes out");
	}

	/** With Slowness VI a block takes about 46 ticks (measured), so 41 of them take longer than {@code PortalProgress.WALKING}. */
	private static void stopsOnAWayThatTakesTooLong(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int far = FLOOR.getZ() - 41;
		server.runCommand("fill 0 " + BlockScene.Y + " " + far + " 0 " + BlockScene.Y + " -4 stone");
		GotoDriver.teleport(ctx, server, 0, FEET, far);
		server.runCommand("effect give @a slowness infinite 5");
		ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
		String reply = mcp.call(ctx, "enter_portal", target(FLOOR));
		String at = text(ctx.computeOnClient(mc -> mc.player.blockPosition()));
		check("ERR STUCK | the way to the portal at " + text(FLOOR) + " takes longer than one call; stopped at " + at
			+ " | hint=call enter_portal again to go on from there", reply, "over a row that takes too long");
		GotoDriver.checkKeyboard(ctx, "after a way that takes too long");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/**
	 * In a world that brings the player back at once. The client hears of the death before the next tick of the server, as it can over a fast connection, and asks
	 * at once to come back. The server answers that first, so that it never tells that the player has no health left, and there is only a new player.
	 */
	private static void tellsOfADeathOnTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("spawnpoint @a " + SPAWN.getX() + " " + SPAWN.getY() + " " + SPAWN.getZ());
		server.runCommand("gamerule immediate_respawn true");
		ctx.waitFor(mc -> !mc.player.shouldShowDeathScreen());
		var call = mcp.send("enter_portal", target(FLOOR));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("kill @a");
		Delivery.toClient();
		check("ERR DEAD | you died while going into the portal at " + text(FLOOR) + " | hint=call respawn", mcp.await(ctx, "enter_portal", call).lines().findFirst().orElseThrow(),
			"when the player dies on the way");
		// The next reply, whichever it is, tells of the death as well.
		mcp.call(ctx, "get_status");
		server.runCommand("gamerule immediate_respawn false");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/**
	 * Goes through an open door in front of the portal, and in by a block of it that is not the lowest. The call comes while the player is in the air, as
	 * after a hit, so they have to come down first. Then out of the portal there, and through it again.
	 */
	private static void goesToTheNetherAndBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -3 " + FEET + " 1 3 " + (FEET + 2) + " 1 stone");
		placeDoor(ctx, server, FLOOR.north(), "oak_door", "facing=south,open=true");
		GotoDriver.lift(ctx, server, FEET);
		var call = mcp.send("enter_portal", target(FLOOR.above()));
		ctx.waitFor(mc -> call.isDone() || !(mc.player.input instanceof KeyboardInput));
		server.runCommand("effect clear @a");
		BlockPos feet = checkThrough(ctx, mcp.await(ctx, "enter_portal", call), "the_nether");
		check("ERR NOT_ALLOWED | you are in a portal already | hint=when you have just come through it, leave it with goto, then call enter_portal; otherwise call"
			+ " get_status, because it takes you away after 4 seconds", mcp.call(ctx, "enter_portal", target(feet)), "in a portal");

		BlockPos outside = digOutOfThePortal(ctx, server, feet);
		String walked = mcp.call(ctx, "goto", target(outside));
		GotoDriver.check("OK pos=" + text(outside), walked, "out of the portal");
		BlockPos back = goThrough(ctx, mcp, feet, "overworld");
		if (back.getY() != FEET || back.getZ() != FLOOR.getZ()) throw new AssertionError("should be in the first portal again, but is at " + back);
	}

	/** Makes a passage out of the portal, whatever is there, and answers its end. */
	private static BlockPos digOutOfThePortal(ClientGameTestContext ctx, TestServerContext server, BlockPos feet) {
		boolean alongX = server.computeOnServer(s -> s.getLevel(Level.NETHER).getBlockState(feet).getValue(BlockStateProperties.HORIZONTAL_AXIS))
			== Direction.Axis.X;
		Direction out = alongX ? Direction.SOUTH : Direction.EAST;
		Direction aside = out.getClockWise();
		BlockPos end = feet.relative(out, 2);
		String inNether = "execute in minecraft:the_nether run fill ";
		server.runCommand(inNether + corners(feet.relative(out).relative(aside).below(), feet.relative(out, 3).relative(aside, -1).above(2)) + " stone");
		server.runCommand(inNether + corners(feet.relative(out), end.above()) + " air");
		ctx.waitFor(mc -> mc.level.getBlockState(end).isAir() && mc.level.getBlockState(end.above(2)).is(Blocks.STONE));
		return end;
	}

	/** Over the frames around the portal, below which there is lava as in a stronghold. On the way back the credits come, because the player has not seen them yet. */
	private static void goesToTheEndAndBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		buildRing(ctx, server);
		place(ctx, server, FLOOR, "end_portal_frame[facing=south,eye=true]");
		BlockPos middle = FLOOR.south(2);
		BlockPos corner = middle.north().west();
		BlockPos across = middle.south().east();
		server.runCommand("fill " + corners(corner.north().west().below(3), across.south().east().below(2)) + " stone");
		server.runCommand("fill " + corners(corner.below(2), across.below(2)) + " lava");
		server.runCommand("fill " + corners(corner.below(), across.below()) + " air");
		server.runCommand("fill " + corners(corner, across) + " end_portal");
		ctx.waitFor(mc -> mc.level.getBlockState(across).is(Blocks.END_PORTAL));
		BlockPos feet = goThrough(ctx, mcp, middle, "the_end");
		if (server.computeOnServer(s -> BlockScene.player(s).isOnFire())) throw new AssertionError("the lava should not reach the player");

		server.runCommand("execute in minecraft:overworld run spawnpoint @a " + SPAWN.getX() + " " + SPAWN.getY() + " " + SPAWN.getZ());
		// The portal back is there only once the dragon is dead, so this one lies in the floor that players come to.
		BlockPos portal = feet.below().relative(Direction.NORTH, 2);
		server.runCommand("execute in minecraft:the_end run setblock " + portal.getX() + " " + portal.getY() + " " + portal.getZ() + " end_portal");
		ctx.waitFor(mc -> mc.level.getBlockState(portal).is(Blocks.END_PORTAL));
		BlockPos back = goThrough(ctx, mcp, portal, "overworld");
		if (!back.equals(SPAWN)) throw new AssertionError("should be at the spawn point, but is at " + back);
	}

	private static BlockPos goThrough(ClientGameTestContext ctx, McpTestClient mcp, BlockPos portal, String dimension) {
		return checkThrough(ctx, mcp.call(ctx, "enter_portal", target(portal)), dimension);
	}

	/** Answers where the player is on the other side, as the reply says. They can go on there at once. */
	private static BlockPos checkThrough(ClientGameTestContext ctx, String reply, String dimension) {
		Matcher through = THROUGH.matcher(reply);
		if (!through.matches() || !through.group(1).equals(dimension)) throw new AssertionError("enter_portal to " + dimension + ": was <" + reply + ">");
		BlockPos told = new BlockPos(Integer.parseInt(through.group(2)), Integer.parseInt(through.group(3)), Integer.parseInt(through.group(4)));
		BlockPos feet = ctx.computeOnClient(mc -> mc.player.blockPosition());
		if (!told.equals(feet)) throw new AssertionError("enter_portal to " + dimension + ": the player is at " + feet + " but the reply was <" + reply + ">");
		GotoDriver.checkKeyboard(ctx, "in " + dimension);
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("no screen should be open in " + dimension);
		return feet;
	}

	private static String corners(BlockPos from, BlockPos to) {
		return from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " " + to.getY() + " " + to.getZ();
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("enter_portal " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
