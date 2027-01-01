package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import wayfarer.client.PauseControls;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.BREAK_IT;
import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.NOWHERE;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * What the tools that need something within reach do when it is too far away or behind something: they walk to where they reach it on the ways that goto goes, dig
 * and place nothing for it, and say why they do not get there. That each of these tools does so is checked by its own test.
 */
public class ApproachGameTest implements FabricClientGameTest {
	/** Where the floor ends. */
	private static final int END = 45;
	private static final BlockPos FAR = new BlockPos(0, FEET, 14);
	private static final String FAR_AWAY = text(FAR) + " is too far away; you reach 4.5 blocks from your eyes";
	private static final String NO_WAY = "ERR CANNOT_REACH | " + FAR_AWAY + "; no way was found to a safe place from which you reach it | hint=call goto to a place beside it, then"
		+ " call it again";
	private static final String ON_THE_WAY = "; you were on the way to it, and this call has done nothing else yet";
	/** A fifth of the way. */
	private static final int SOME_STEPS = 2;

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
			lay(ctx, server);
			walksOnlyAsFarAsNeeded(ctx, server, mcp);
			staysWhereItIsWhenItReaches(ctx, server, mcp);
			walksAroundWhatIsInFront(ctx, server, mcp);
			saysWhenThereIsNoWayAround(ctx, server, mcp);
			walksNoLongWayAround(ctx, server, mcp);
			walksThroughADoorAndClosesIt(ctx, server, mcp);
			keepsAwayFromLava(ctx, server, mcp);
			digsAndPlacesNothing(ctx, server, mcp);
			saysWhatIsInTheWayThere(ctx, server, mcp);
			walksNotTooFar(ctx, server, mcp);
			doesNotWalkForNothing(ctx, server, mcp);
			walksOnlyWhenThePlayerCan(ctx, server, mcp);
			comesDownFirstWhenThePlayerFlies(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			stopsWhenCancelled(ctx, server, mcp);
			stopsWhenAttacked(ctx, server, mcp);
		}
	}

	private static void walksOnlyAsFarAsNeeded(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		String reply = mcp.call(ctx, "chest", target(FAR));
		checkKeyboard(ctx, "after walking to a chest");
		// Derived: the eyes are 1.62 blocks above the floor, and the lid is at 0.875. From the middle of z=10 its near side is 3.56 blocks away, from that of z=9 4.56.
		check(text(new BlockPos(0, FEET, 10)), text(ctx.computeOnClient(mc -> mc.player.blockPosition())), "where the walk ends");
		expectWalked(ctx, server, "OK chest_free=27 ", reply, "chest from afar");
		reset(ctx, server);
	}

	private static void staysWhereItIsWhenItReaches(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		standAt(ctx, server, 0.3, FEET, 0.3);
		String reply = mcp.call(ctx, "chest", target(FLOOR));
		if (reply.contains(" you=")) throw new AssertionError("without a walk the reply should say nothing about it, but was: " + reply);
		if (!ctx.computeOnClient(mc -> mc.player.getX() == 0.3 && mc.player.getZ() == 0.3)) throw new AssertionError("the player should not have moved");
		reset(ctx, server);
	}

	private static void walksAroundWhatIsInFront(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		fill(ctx, server, new BlockPos(-1, FEET, 1), new BlockPos(1, FEET + 2, 1));
		expectWalked(ctx, server, "OK chest_free=27 ", mcp.call(ctx, "chest", target(FLOOR)), "chest with a wall in front");
		expectOnServer(server, FLOOR.north().above(), "stone", "the wall in front");
		reset(ctx, server);
	}

	private static void saysWhenThereIsNoWayAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		fill(ctx, server, new BlockPos(-3, FEET, 1), new BlockPos(3, FEET + 2, 1));
		check("ERR CANNOT_REACH | stone at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR) + NOWHERE + BREAK_IT,
			mcp.call(ctx, "chest", target(FLOOR)), "with a wall from side to side");
		checkStillThere(ctx, "with a wall from side to side");
		// Nobody breaks that.
		for (int up = 0; up <= 2; up++) place(ctx, server, FLOOR.north().above(up), "bedrock");
		check("ERR CANNOT_REACH | bedrock at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR) + NOWHERE
			+ " | hint=call goto to a place from which you see the block, then call it again", mcp.call(ctx, "chest", target(FLOOR)), "with bedrock in front");
		reset(ctx, server);
	}

	/** The chest is right behind a long wall. The error names the place, so that goto gets there. */
	private static void walksNoLongWayAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos chest = new BlockPos(2, FEET, 0);
		place(ctx, server, chest, "chest");
		fill(ctx, server, new BlockPos(1, FEET, -3), new BlockPos(1, FEET + 2, 30));
		Matcher reply = Pattern.compile("ERR CANNOT_REACH \\| stone at \\S+ is in front of " + text(chest) + "; it works from (\\S+),(\\S+),(\\S+), but the way there is \\d+ blocks"
			+ " long, and one call walks at most 32 for this \\| hint=call goto to \\1,\\2,\\3, then call it again").matcher(mcp.call(ctx, "chest", target(chest)));
		if (!reply.matches()) throw new AssertionError("chest behind a long wall: " + reply);
		checkStillThere(ctx, "behind a long wall");
		GotoDriver.teleport(ctx, server, Integer.parseInt(reply.group(1)), Integer.parseInt(reply.group(2)), Integer.parseInt(reply.group(3)));
		String there = mcp.call(ctx, "chest", target(chest));
		if (!there.startsWith("OK chest_free=27 ") || there.contains(" you=")) throw new AssertionError("chest from the place that the error names: " + there);
		reset(ctx, server);
	}

	private static void walksThroughADoorAndClosesIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos door = new BlockPos(0, FEET, 6);
		wall(ctx, server, door.getZ());
		placeDoor(ctx, server, door, "oak_door", "facing=south");
		place(ctx, server, FAR, "chest");
		expectWalked(ctx, server, "OK chest_free=27 ", mcp.call(ctx, "chest", target(FAR)), "chest behind a door");
		if (server.computeOnServer(s -> s.overworld().getBlockState(door).toString()).contains("open=true")) throw new AssertionError("the door should be closed again");
		reset(ctx, server);
	}

	/** It is all around the chest, up to where the player would reach it. */
	private static void keepsAwayFromLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		server.runCommand("fill -3 " + Y + " 9 3 " + Y + " 13 lava strict");
		ctx.waitFor(mc -> !mc.level.getFluidState(new BlockPos(3, Y, 13)).isEmpty());
		check(NO_WAY, mcp.call(ctx, "chest", target(FAR)), "with lava in front of it");
		checkStillThere(ctx, "with lava in front of it");
		server.runCommand("fill -3 " + Y + " 9 3 " + Y + " 13 stone strict");
		ctx.waitFor(mc -> mc.level.getFluidState(new BlockPos(3, Y, 13)).isEmpty());
		reset(ctx, server);
	}

	private static void digsAndPlacesNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 64", "iron_pickaxe"));
		place(ctx, server, FAR, "chest");
		wall(ctx, server, 6);
		check(NO_WAY, mcp.call(ctx, "chest", target(FAR)), "behind a wall");
		checkStillThere(ctx, "behind a wall");
		expectOnServer(server, new BlockPos(0, FEET, 6), "stone", "the wall");
		reset(ctx, server);
		place(ctx, server, FAR, "chest");
		server.runCommand("fill -3 " + Y + " 5 3 " + Y + " 8 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(3, Y, 8)));
		check(NO_WAY, mcp.call(ctx, "chest", target(FAR)), "behind a gap");
		checkStillThere(ctx, "behind a gap");
		expectCarried(ctx, server, "dirt 64, iron_pickaxe 1", "after no way was found");
		reset(ctx, server);
	}

	/** All around it and not only on one side, because the walk would end on another. */
	private static void saysWhatIsInTheWayThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String box = " 1 " + (FEET + 1) + " 15 glass";
		server.runCommand("fill -1 " + FEET + " 13" + box);
		place(ctx, server, FAR, "chest");
		String reply = mcp.call(ctx, "chest", target(FAR));
		if (!reply.matches("ERR CANNOT_REACH \\| " + FAR_AWAY + "; from the nearest place that you can walk to, glass at \\S+ is in front of " + text(FAR)
				+ BREAK_IT.replace("|", "\\|"))) {
			throw new AssertionError("chest in a box of glass: " + reply);
		}
		checkStillThere(ctx, "in a box of glass");
		reset(ctx, server);
	}

	private static void walksNotTooFar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos farther = new BlockPos(0, FEET, 42);
		place(ctx, server, farther, "chest");
		check("ERR CANNOT_REACH | " + text(farther) + " is too far away; you reach 4.5 blocks from your eyes; the way there is at least 37 blocks long, and one call walks at"
			+ " most 32 to get closer | hint=go closer with goto, then call it again", mcp.call(ctx, "chest", target(farther)), "from too far away");
		checkStillThere(ctx, "from too far away");
		place(ctx, server, farther, "air");
		BlockPos last = new BlockPos(0, FEET, 36);
		place(ctx, server, last, "chest");
		expectWalked(ctx, server, "OK chest_free=27 ", mcp.call(ctx, "chest", target(last)), "chest from as far as it walks");
		reset(ctx, server);
	}

	private static void doesNotWalkForNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no chest at " + text(FAR) + ", but air | hint=name the position of a chest, or place one with place_block",
			mcp.call(ctx, "chest", target(FAR)), "without a chest");
		checkStillThere(ctx, "without a chest");
		place(ctx, server, FAR, "bedrock");
		String reply = mcp.call(ctx, "break_block", target(FAR));
		if (!reply.startsWith("ERR NOT_ALLOWED | ")) throw new AssertionError("break_block on bedrock far away: " + reply);
		checkStillThere(ctx, "for bedrock");
		reset(ctx, server);
	}

	private static void walksOnlyWhenThePlayerCan(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		server.runCommand("summon oak_boat 0.5 " + FEET + " 0.5");
		server.runCommand("ride @p mount @e[type=oak_boat,limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		String reply = mcp.call(ctx, "chest", target(FAR));
		if (!reply.startsWith("ERR CANNOT_REACH | " + FAR_AWAY + "; you cannot walk to another place: ")) throw new AssertionError("chest from a boat: " + reply);
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=oak_boat]");
		ctx.waitFor(mc -> !mc.player.isPassenger());
		reset(ctx, server);
	}

	/** Down on the ground they reach it without a step. */
	private static void comesDownFirstWhenThePlayerFlies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		gameMode(ctx, server, GameType.CREATIVE);
		ctx.runOnClient(mc -> {
			mc.player.setPos(0.5, FEET + 8, 0.5);
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
		});
		ctx.waitTicks(2);
		String reply = mcp.call(ctx, "chest", target(FLOOR));
		if (!reply.startsWith("OK chest_free=27 ") || !reply.lines().findFirst().orElseThrow().endsWith(" you=" + text(START))) {
			throw new AssertionError("chest for a player who flies: " + reply);
		}
		gameMode(ctx, server, GameType.SURVIVAL);
		reset(ctx, server);
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		var walking = walkSomeSteps(ctx, mcp);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStopped("ERR PAUSED | the user paused you; stopped at ", " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "chest", walking));
		checkKeyboard(ctx, "after pausing on the way");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		expectWalked(ctx, server, "OK chest_free=27 ", mcp.call(ctx, "chest", target(FAR)), "chest after the pause");
		reset(ctx, server);
	}

	private static void stopsWhenCancelled(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		var walking = walkSomeSteps(ctx, mcp);
		mcp.cancelLast();
		checkStopped("ERR STUCK | the call was cancelled; stopped at ", "", mcp.await(ctx, "chest", walking));
		checkKeyboard(ctx, "after cancelling on the way");
		reset(ctx, server);
	}

	private static void stopsWhenAttacked(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "chest");
		MobScene.allowMonsters(server);
		MobScene.summon(ctx, server, "husk", new BlockPos(3, FEET, 0), "NoAI:1b");
		var walking = walkSomeSteps(ctx, mcp);
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		String reply = mcp.await(ctx, "chest", walking);
		if (!reply.startsWith("ERR ATTACKED | ") || !reply.contains(ON_THE_WAY)) throw new AssertionError("chest when attacked on the way: " + reply);
		MobScene.removeMobs(ctx, server);
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput);
		reset(ctx, server);
	}

	private static CompletableFuture<HttpResponse<String>> walkSomeSteps(ClientGameTestContext ctx, McpTestClient mcp) {
		var walking = mcp.send("chest", target(FAR));
		ctx.waitFor(mc -> walking.isDone() || mc.player.getBlockZ() >= SOME_STEPS);
		if (walking.isDone()) throw new AssertionError("the player should be on the way, but was: " + mcp.await(ctx, "chest", walking));
		return walking;
	}

	private static void checkStopped(String begin, String hint, String reply) {
		if (!reply.startsWith(begin) || !reply.contains(ON_THE_WAY + hint)) throw new AssertionError("expected <" + begin + "..." + ON_THE_WAY + hint + "> but was <" + reply + ">");
	}

	private static void checkStillThere(ClientGameTestContext ctx, String when) {
		String you = ctx.computeOnClient(mc -> text(mc.player.blockPosition()));
		check(text(START), you, "where the player is " + when);
	}

	/** Stone from one corner to the other. */
	private static void fill(ClientGameTestContext ctx, TestServerContext server, BlockPos low, BlockPos high) {
		server.runCommand("fill " + low.getX() + " " + low.getY() + " " + low.getZ() + " " + high.getX() + " " + high.getY() + " " + high.getZ() + " stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(high));
	}

	/** Two blocks high, across the whole floor. */
	private static void wall(ClientGameTestContext ctx, TestServerContext server, int z) {
		server.runCommand("fill -3 " + FEET + " " + z + " 3 " + (FEET + 1) + " " + z + " stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(3, FEET + 1, z)));
	}

	/** A long floor with nothing on it. */
	private static void lay(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -3 " + Y + " -3 3 " + Y + " " + END + " stone");
		server.runCommand("fill -3 " + FEET + " -3 3 " + (FEET + 3) + " " + END + " air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-3, FEET, -3, 3, FEET + 3, END).allMatch(mc.level::isEmptyBlock)
			&& BlockPos.betweenClosedStream(-3, Y, -3, 3, Y, END).noneMatch(mc.level::isEmptyBlock));
	}

	private static void reset(ClientGameTestContext ctx, TestServerContext server) {
		lay(ctx, server);
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("out of reach " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
