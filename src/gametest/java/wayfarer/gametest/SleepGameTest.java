package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.client.world.Nearby;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** sleep brings the morning and sets the spawn, says why the player cannot sleep, and never leaves them in bed. */
public class SleepGameTest implements FabricClientGameTest {
	private static final BlockPos FOOT = FLOOR;
	private static final BlockPos HEAD = FOOT.south();
	private static final String BED = "red_bed at " + text(FOOT);
	private static final String SPAWN = "; the bed is your spawn now";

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
			holdMouse(ctx, false);
			byDayItOnlySetsTheSpawn(ctx, server, mcp);
			server.runCommand("gamerule advance_time true");
			sleepsUntilTheMorning(ctx, server, mcp);
			aStrawBedIsGoneAfterwards(ctx, server, mcp);
			saysWhyThePlayerCannotSleep(ctx, server, mcp);
			namesAFreeBed(ctx, server, mcp);
			namesTheMonsters(ctx, server, mcp);
			getsUpWhenPausedOrCancelled(ctx, server, mcp);
			getsUpWhenTheNightStays(ctx, server, mcp);
			saysWhenSomethingWokeThePlayer(ctx, server, mcp);
			wakesUpInTheSameNightWhenTimeStandsStill(ctx, server, mcp);
			server.runCommand("time set day");
			refusesBedsInTheNether(ctx, server, mcp);
		}
	}

	private static void byDayItOnlySetsTheSpawn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("time set noon");
		ctx.waitFor(mc -> !mc.level.isDarkOutside());
		bed(ctx, server, "red_bed");
		check("OK slept=false spawn=set", sleep(ctx, mcp, HEAD), "by day, at the head of the bed");
		expectSpawn(server, HEAD, "by day");
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		check("OK slept=false spawn=set", sleep(ctx, mcp, FOOT), "by day, at its foot");
		expectSpawn(server, HEAD, "by day, at its foot");
		checkNoScreen(ctx, false, "sleep by day");
	}

	private static void sleepsUntilTheMorning(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		night(ctx, server);
		check("OK slept=true spawn=set", mcp.await(ctx, "sleep", sendAndSleep(ctx, server, mcp)), "at night");
		if (server.computeOnServer(s -> s.overworld().isDarkOutside())) throw new AssertionError("it should be day after sleeping");
		expectSpawn(server, HEAD, "after the night");
		expectUp(ctx, server, "after the night");
	}

	private static void aStrawBedIsGoneAfterwards(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		bed(ctx, server, "straw_bed");
		check("ERR NOT_ALLOWED | you can sleep only at night or in a thunderstorm, and straw_bed at " + text(FOOT)
			+ " does not become your spawn | hint=go on, and sleep when time in get_surroundings is dusk or night", sleep(ctx, mcp, FOOT), "in straw by day");
		night(ctx, server);
		check("OK slept=true spawn=unchanged bed=gone", sleep(ctx, mcp, FOOT), "in straw");
		expectOnServer(server, FOOT, "air", "the foot of the straw bed");
		expectOnServer(server, HEAD, "air", "the head of the straw bed");
		expectSpawn(server, new BlockPos(0, FEET, 0), "after the straw bed");
		expectUp(ctx, server, "after the straw bed");
	}

	private static void saysWhyThePlayerCannotSleep(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		BlockPos floor = FOOT.below().north();
		check("ERR CANNOT_REACH | there is no bed at " + text(floor) + ", but stone | hint=name the position of a bed, or place one with"
			+ " place_block", sleep(ctx, mcp, floor), "on the floor");
		bed(ctx, server, "red_bed");
		BlockPos cover = HEAD.above();
		place(ctx, server, cover, "stone");
		check("ERR NOT_ALLOWED | stone at " + text(cover) + " leaves no room above " + BED + " | hint=break that block first, or use another bed",
			sleep(ctx, mcp, FOOT), "with a block above the bed");
		place(ctx, server, cover, "air");
		// Near enough to click on the bed, but not to lie down in it.
		standAt(ctx, server, 0.5, FEET, -1);
		expectWalked(ctx, server, "OK slept=true ", sleep(ctx, mcp, FOOT), "sleep from too far away");
		expectUp(ctx, server, "when the player cannot sleep");
	}

	/** Of the beds around, the nearer ones are taken or have no room above them, and the free one is the farthest. */
	private static void namesAFreeBed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		String taken = ",occupied=true";
		bed(ctx, server, "red_bed", taken);
		check("ERR NOT_ALLOWED | somebody sleeps in " + BED + ", and no other bed within 32 blocks of you is free | hint=place one with place_block and call sleep with it,"
			+ " or go on without sleeping", sleep(ctx, mcp, FOOT), "in the only bed, with somebody in it");
		BlockPos free = FOOT.offset(3, 0, 2);
		putBed(ctx, server, FOOT.east(), "white_bed", taken);
		putBed(ctx, server, FOOT.west(), "black_bed", "");
		place(ctx, server, HEAD.west().above(), "stone");
		putBed(ctx, server, free, "blue_bed", "");
		for (BlockPos half : List.of(FOOT, HEAD)) {
			check("ERR NOT_ALLOWED | somebody sleeps in red_bed at " + text(half) + " | hint=call sleep with the nearest free bed, blue_bed at " + text(free),
				sleep(ctx, mcp, half), "in a bed of somebody else");
		}
		expectUp(ctx, server, "when somebody else lies in the bed");
		expectWalked(ctx, server, "OK slept=true spawn=set", sleep(ctx, mcp, free), "sleep in the free bed");
	}

	private static void namesTheMonsters(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		bed(ctx, server, "red_bed");
		night(ctx, server);
		server.runCommand("spawnpoint @a 0 " + FEET + " 0");
		server.runCommand("difficulty easy");
		server.runCommand("summon zombie 3.5 " + FEET + " 0.5 {NoAI:1b}");
		ctx.waitFor(mc -> !zombies(mc.level).isEmpty());
		check("ERR NOT_ALLOWED | you cannot sleep while monsters are near " + BED + ": zombie pos=3," + FEET + ",0 dir=e dist=3" + SPAWN
			+ " | hint=attack them, then call sleep again; when that fails too, sleep in a bed that is farther than 8 blocks away from them",
			sleep(ctx, mcp, FOOT), "with a monster near");
		expectSpawn(server, HEAD, "with a monster near");
		expectUp(ctx, server, "with a monster near");
		// It takes the zombie away.
		server.runCommand("difficulty peaceful");
		ctx.waitFor(mc -> zombies(mc.level).isEmpty());
	}

	private static void getsUpWhenPausedOrCancelled(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		getsUpWhenPaused(ctx, server, mcp, BED + SPAWN);
		bed(ctx, server, "straw_bed");
		getsUpWhenPaused(ctx, server, mcp, "straw_bed at " + text(FOOT) + "; the bed is gone");
		expectOnServer(server, FOOT, "air", "the straw bed when paused");

		bed(ctx, server, "red_bed");
		var sleeping = sendAndSleep(ctx, server, mcp);
		mcp.cancelLast();
		ctx.waitFor(mc -> !mc.player.isSleeping());
		sleeping.cancel(true);
		expectUp(ctx, server, "when cancelled");

		sleeping = sendAndSleep(ctx, server, mcp);
		ctx.getInput().typeChars("hello ");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		if (sleeping.isDone()) throw new AssertionError("the pause key should be a letter in a chat message");
		mcp.cancelLast();
		ctx.waitFor(mc -> !mc.player.isSleeping());
		sleeping.cancel(true);
		if (!ctx.computeOnClient(mc -> mc.gui.screen() instanceof ChatScreen && !(mc.gui.screen() instanceof InBedChatScreen))) {
			throw new AssertionError("the chat message that the player writes should stay open");
		}
		ctx.setScreen(() -> null);
		// Vanilla keeps a message that was not sent, in the next world as well, and the pause key would be a letter in it the next time in bed.
		ctx.runOnClient(mc -> mc.gui.hud.getChat().discardDraft());
		holdMouse(ctx, false);
		expectUp(ctx, server, "when cancelled while the player writes a message");
	}

	/** @param bed how the reply names it, and what it says that it is now */
	private static void getsUpWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String bed) {
		var sleeping = sendAndSleep(ctx, server, mcp);
		ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
		// The letter that comes with the key.
		ctx.getInput().typeChar('b');
		ctx.waitTick();
		ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while sleeping in " + bed + " | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "sleep", sleeping), "when paused");
		expectUp(ctx, server, "when paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	private static void getsUpWhenTheNightStays(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		var sleeping = sendAndSleep(ctx, server, mcp);
		// As if others were awake: more than all players would have to sleep.
		server.runCommand("gamerule players_sleeping_percentage 101");
		check("ERR NOT_SLEPT | you lay in " + BED + ", but the night does not pass while others are awake" + SPAWN
			+ " | hint=go on without sleeping, or call sleep again when they go to bed", mcp.await(ctx, "sleep", sleeping), "while others are awake");
		expectUp(ctx, server, "while others are awake");
		check("ERR NOT_ALLOWED | nobody can sleep through the night in this world" + SPAWN + " | hint=go on without sleeping",
			sleep(ctx, mcp, FOOT), "where the night never passes");
		expectUp(ctx, server, "where the night never passes");
		server.runCommand("gamerule players_sleeping_percentage 100");
	}

	private static void saysWhenSomethingWokeThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		night(ctx, server);
		var sleeping = sendAndSleep(ctx, server, mcp);
		server.runCommand("damage @p 1");
		check("ERR NOT_SLEPT | you woke up in " + BED + " before the night was over, such as because something hurt you or the user got up"
			+ SPAWN + " | hint=call sleep again; when that fails too, go on without sleeping", mcp.await(ctx, "sleep", sleeping), "when hurt");
		expectUp(ctx, server, "when hurt");
		clear(ctx, server);
	}

	/** The server gets the player up as if the night were over, but it is not. */
	private static void wakesUpInTheSameNightWhenTimeStandsStill(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("gamerule advance_time false");
		bed(ctx, server, "red_bed");
		night(ctx, server);
		check("ERR NOT_ALLOWED | nobody can sleep through the night in this world" + SPAWN + " | hint=go on without sleeping", sleep(ctx, mcp, FOOT),
			"where time stands still");
		expectUp(ctx, server, "where time stands still");
		clear(ctx, server);
	}

	private static void refusesBedsInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		refusesInTheNether(ctx, server, mcp, "red_bed", "a bed explodes");
		refusesInTheNether(ctx, server, mcp, "straw_bed", "a straw_bed breaks");
	}

	private static void refusesInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String bed, String why) {
		BlockPos foot = new BlockPos(0, GotoDriver.ABOVE_THE_NETHER, 2);
		String setblock = "execute in minecraft:the_nether run setblock 0 " + foot.getY() + " ";
		server.runCommand(setblock + "2 " + half(bed, "foot", "") + " strict");
		server.runCommand(setblock + "3 " + half(bed, "head", "") + " strict");
		ctx.waitFor(mc -> isBed(mc.level, foot, bed) && isBed(mc.level, foot.south(), bed));
		check("ERR NOT_ALLOWED | " + why + " when you use it in minecraft:the_nether | hint=sleep in the overworld", sleep(ctx, mcp, foot), "in the nether in a " + bed);
		// Longer than a click would take to reach the server.
		ctx.waitTicks(5);
		if (!server.computeOnServer(s -> isBed(s.getLevel(Level.NETHER), foot, bed))) throw new AssertionError("the " + bed + " should still be there");
	}

	private static boolean isBed(Level level, BlockPos pos, String id) {
		return BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath().equals(id);
	}

	/** Puts the player back to where they stood before they got out of the last bed, and a bed in front of them, with its head away from them. */
	private static void bed(ClientGameTestContext ctx, TestServerContext server, String id) {
		bed(ctx, server, id, "");
	}

	private static void bed(ClientGameTestContext ctx, TestServerContext server, String id, String properties) {
		clear(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		putBed(ctx, server, FOOT, id, properties);
	}

	/** A bed with its head south of its foot. */
	private static void putBed(ClientGameTestContext ctx, TestServerContext server, BlockPos foot, String id, String properties) {
		// As generated, because half a bed does not stay.
		placeAsGenerated(ctx, server, foot, half(id, "foot", properties));
		placeAsGenerated(ctx, server, foot.south(), half(id, "head", properties));
	}

	private static String half(String id, String part, String properties) {
		return id + "[facing=south,part=" + part + properties + "]";
	}

	/** Makes it night, and waits until the client knows it. */
	private static void night(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("time set midnight");
		ctx.waitFor(mc -> mc.level.isDarkOutside());
	}

	private static List<Zombie> zombies(Level level) {
		return level.getEntitiesOfClass(Zombie.class, new AABB(FOOT).inflate(Nearby.RADIUS));
	}

	/** Has the player sleep, and waits until they lie in bed on the client and on the server. */
	private static CompletableFuture<HttpResponse<String>> sendAndSleep(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var sleeping = mcp.send("sleep", BlockScene.target(FOOT));
		ctx.waitFor(mc -> mc.gui.screen() instanceof InBedChatScreen);
		if (!server.computeOnServer(s -> player(s).isSleeping())) throw new AssertionError("the player should sleep on the server");
		return sleeping;
	}

	/** That the player is out of bed on the client and on the server, and stays so, with the mouse and the keys as before. */
	private static void expectUp(ClientGameTestContext ctx, TestServerContext server, String when) {
		for (int i = 0; i < 10; i++) {
			if (ctx.computeOnClient(mc -> mc.player.isSleeping())) throw new AssertionError("sleep " + when + ": the player should be up");
			checkNoScreen(ctx, false, "sleep " + when);
			ctx.waitTick();
		}
		if (server.computeOnServer(s -> player(s).isSleeping())) throw new AssertionError("sleep " + when + ": the player should be up on the server");
		checkKeyboard(ctx, "sleep " + when);
	}

	private static void expectSpawn(TestServerContext server, BlockPos expected, String when) {
		BlockPos spawn = server.computeOnServer(s -> player(s).getRespawnConfig().respawnData().pos());
		if (!spawn.equals(expected)) throw new AssertionError("sleep " + when + ": the spawn should be at " + text(expected) + " but is at " + text(spawn));
	}

	private static String sleep(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mcp.await(ctx, "sleep", mcp.send("sleep", BlockScene.target(pos)));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("sleep " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
