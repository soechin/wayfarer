package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.PauseControls;
import wayfarer.client.escaping.Escaping;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;

/**
 * The player gets into lava, on a block of stone high in the air: they get out by themselves, whatever the AI does then, and it is told. They have
 * so much health that they live through all of it.
 */
public class LavaGameTest implements FabricClientGameTest {
	private static final String LOWER_THE_EDGE = "hint=\"lower the edge to the height of the lava with break_block, then call get_status until it says that you are out\"";
	/** The end of a reply when there is no shore, and nothing that the player can do about it by themselves. */
	private static final String NO_SHORE = "\n- in_lava way_out=false " + LOWER_THE_EDGE;
	private static final String AGAINST_FIRE = "potion[potion_contents=fire_resistance]";
	private static final int HALF = 12;
	private static final int DEPTH = 9;
	/** Lava from here to here, 3 blocks deep and level with the floor. */
	private static final int POOL = 3;
	private static final int HEALTH = 200;
	/** The nearest places from the east of the pool with no lava beside them. */
	private static final BlockPos AWAY = new BlockPos(POOL + 2, FEET, 0);
	private static final BlockPos TARGET = new BlockPos(9, FEET, 0);
	/** Lava runs 1 block in 30 ticks (vanilla: {@code LavaFluid.getTickDelay}), and 3 blocks far on level ground. */
	private static final int RUNS = 100;
	/** Longer than getting out takes. */
	private static final int ESCAPE = 300;
	private static final String BUSY = " | hint=call get_status until it says that you are out, then call get_surroundings and go on";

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
			BlockScene.build(ctx, server);
			allowMonsters(server);
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("attribute @p max_health base set " + HEALTH);
			interruptsWhatTheAiDoes(ctx, server, mcp);
			getsOutAtOnceWhileTheAiThinks(ctx, server, mcp);
			getsOutFromTheBottom(ctx, server, mcp);
			getsOutOfLavaThatFlowsOverTheFloor(ctx, server, mcp);
			putsOutTheFireWithABucketOfWater(ctx, server, mcp);
			tellsWhereTheWaterIsThatItDidNotTakeBack(ctx, server, mcp);
			walksIntoWaterToPutOutTheFire(ctx, server, mcp);
			eatsWhereThereIsNoWater(ctx, server, mcp);
			livesThroughTheFireWithAGoldenApple(ctx, server, mcp);
			comesBeforeAFight(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			leavesThePlayerAlone(ctx, server, mcp);
			saysWhenThereIsNoShore(ctx, server, mcp);
			digsIntoTheEdge(ctx, server, mcp);
			digsWhatIsBuiltOnlyIfNothingElseHelps(ctx, server, mcp);
			drinksFirstWhereTheShoreIsFar(ctx, server, mcp);
			getsOutOnceTheEdgeIsLowered(ctx, server, mcp);
			tellsWhenThePlayerIsInAnotherDimension(ctx, server, mcp);
			keepsTheWaterInTheNether(ctx, server, mcp);
		}
	}

	private static void interruptsWhatTheAiDoes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		carry(ctx, server, 0, List.of("golden_apple"));
		mcp.call(ctx, "get_status");
		JsonObject apple = new JsonObject();
		apple.addProperty("item", "golden_apple");
		CompletableFuture<HttpResponse<String>> eating = mcp.send("eat", apple);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		// Nearer to the shore in the east than to the others.
		into(ctx, server, 1, Y);
		check("ERR IN_LAVA | you got into lava while eating golden_apple; you are getting out of it" + BUSY,
			mcp.await(ctx, "eat", eating), "a call during which the player gets into lava");
		check("ERR IN_LAVA | you are getting out of lava" + BUSY, mcp.call(ctx, "goto", target(TARGET)), "a call meanwhile");
		checkEvent("in_lava escaping=true", mcp.call(ctx, "get_surroundings"), "a look meanwhile");
		checkOut(mcp.call(ctx, "get_status"), "a status that was asked for meanwhile");
		checkKeyboard(ctx, "after getting out of lava");
		check("OK pos=" + text(TARGET), mcp.call(ctx, "goto", target(TARGET)), "a call after that");
	}

	/**
	 * One block from the shore they are in lava for 14 ticks (measured), which hurts at once and again after 10 ticks, by 4 each time (vanilla:
	 * {@code Entity.lavaHurt}, {@code LivingEntity.hurtServer}). Then the fire takes 1 a second until they are away from the edge.
	 */
	private static void getsOutAtOnceWhileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		stand(ctx, server);
		// What has hurt them before would put off the first burn.
		ctx.waitTicks(20);
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		awaitKeyboardAgain(ctx);
		check("ERR IN_LAVA | you have been in lava | hint=call get_status to see how it went, then go on", mcp.call(ctx, "goto", target(TARGET)),
			"a call after getting out");
		double health = checkOut(mcp.call(ctx, "get_status"), "a look after that");
		if (health < HEALTH - 2 * 4 - 2) throw new AssertionError("one block from the shore: too much health was lost, " + health + " is left");
	}

	private static void getsOutFromTheBottom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 1, Y - 2);
		awaitKeyboardAgain(ctx);
		checkOut(mcp.call(ctx, "get_status"), "from the bottom");
	}

	/** It comes to the player, who stands still. */
	private static void getsOutOfLavaThatFlowsOverTheFloor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		solid(server);
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		place(ctx, server, TARGET.west(2), "lava");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput), RUNS);
		awaitKeyboard(ctx);
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("- in_lava out=true ")) throw new AssertionError("when lava comes over the floor: " + told);
		if (ctx.computeOnClient(mc -> mc.player.isInLava())) throw new AssertionError("the player is still in the lava that flows");
	}

	/** The bucket is not in the hotbar. */
	private static void putsOutTheFireWithABucketOfWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		carry(ctx, server, 0, List.of());
		server.runCommand("item replace entity @p inventory.5 with water_bucket");
		ctx.waitFor(mc -> BlockScene.count(mc.player, "water_bucket") == 1);
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		awaitKeyboardAgain(ctx);
		checkPutOut(ctx, mcp.call(ctx, "get_status"), "with a bucket of water");
		expectCarried(ctx, server, "water_bucket 1", "after putting out the fire");
		if (ctx.computeOnClient(mc -> !mc.level.isEmptyBlock(AWAY))) throw new AssertionError("no water should be left");
		carry(ctx, server, 0, List.of());
	}

	/** The player is out of the lava by then, and pauses the AI as soon as the water is there. */
	private static void tellsWhereTheWaterIsThatItDidNotTakeBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		carry(ctx, server, 0, List.of("water_bucket"));
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		ctx.waitFor(mc -> mc.level.getFluidState(AWAY).isSource());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkKeyboard(ctx, "after pausing beside the water");
		String told = mcp.call(ctx, "get_status");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		if (!told.matches("(?s).*\\n- in_lava stopped=paused pos=" + text(AWAY) + " health=\\S+ (burning=true )?poured=" + text(AWAY)
			+ " hint=\"your water still lies at poured=: take it back by calling use with bucket there\"")) {
			throw new AssertionError("with water that is still there: " + told);
		}
		place(ctx, server, AWAY, "air");
		carry(ctx, server, 0, List.of());
	}

	private static void walksIntoWaterToPutOutTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		server.runCommand("fill 9 " + (Y - 2) + " 4 11 " + Y + " 6 water");
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		awaitKeyboardAgain(ctx);
		checkPutOut(ctx, mcp.call(ctx, "get_status"), "in water nearby");
	}

	/** They have enough health, so they eat until they are full and keep the golden apple. */
	private static void eatsWhereThereIsNoWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		carry(ctx, server, 0, List.of("golden_apple", "cooked_beef 3"));
		feed(ctx, server, 10);
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		awaitKeyboardAgain(ctx);
		checkAte("cooked_beef,cooked_beef", mcp.call(ctx, "get_status"), "a hungry player");
		expectCarried(ctx, server, "cooked_beef 1, golden_apple 1", "after eating against the fire");
		feed(ctx, server, 20);
	}

	/**
	 * With 20 health and without getting any back, the fire kills them: one block from the shore, lava takes 8, and the fire 14 more (measured). The
	 * apple gives 8.
	 */
	private static void livesThroughTheFireWithAGoldenApple(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		stand(ctx, server);
		carry(ctx, server, 0, List.of("golden_apple"));
		ordinary(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, POOL, Y);
		awaitKeyboardAgain(ctx);
		checkAte("golden_apple", mcp.call(ctx, "get_status"), "a player who would die");
		ctx.waitFor(mc -> !mc.player.isOnFire() || mc.player.isDeadOrDying(), ESCAPE);
		if (ctx.computeOnClient(mc -> mc.player.isDeadOrDying())) throw new AssertionError("the golden apple should have saved the player");
		server.runCommand("effect clear @p");
	}

	private static void comesBeforeAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", TARGET.south(2), "NoAI:1b,Health:1000f,attributes:[{id:max_health,base:1000}]");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		into(ctx, server, 1, Y);
		// They begin to get out in the tick after they got in.
		ctx.waitTick();
		check("ERR IN_LAVA | you are getting out of lava" + BUSY, mcp.call(ctx, "goto", target(TARGET)), "a call after lava has ended a fight");
		// Far away from the husk, no other fight begins.
		awaitKeyboardAgain(ctx);
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\\n- attacked by=husk stopped=in_lava [^\\n]*\\n- in_lava out=true [^\\n]*")) {
			throw new AssertionError("a fight during which the player gets into lava: " + told);
		}
		removeMobs(ctx, server);
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 0, Y);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkKeyboard(ctx, "after pausing in lava");
		stand(ctx, server);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkEvent("in_lava stopped=paused pos=", mcp.call(ctx, "get_status"), "after pausing in lava");
	}

	/** Whoever sits there gets the player with any key that moves them, and nothing happens while the AI is paused. */
	private static void leavesThePlayerAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		ctx.getInput().holdKey(options -> options.keyDown);
		ctx.waitTicks(2);
		into(ctx, server, 0, Y);
		checkLeftAlone(ctx, "while a key is held");
		stand(ctx, server);
		ctx.getInput().releaseKey(options -> options.keyDown);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		into(ctx, server, 0, Y);
		checkLeftAlone(ctx, "while paused");
		stand(ctx, server);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
	}

	/** The edge is one block higher than a swimmer gets, and nobody digs stone by hand there. The player stays at the surface, and the AI can act. */
	private static void saysWhenThereIsNoShore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		edge(server, 1, "stone");
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 0, Y);
		// Longer than it takes until they bob up into the air and fall back into the lava, which is about 25 ticks (measured).
		ctx.waitTicks(40);
		String told = mcp.call(ctx, "get_status");
		if (!endsWithNoShoreOnce(told)) throw new AssertionError("without a shore: " + told);
		double y = ctx.computeOnClient(mc -> mc.player.getY());
		if (y < Y) throw new AssertionError("without a shore the player should stay at the surface, but is at y=" + y);
		check("ERR NO_PATH | you are not standing on a floor goto can walk on, with room above it; under you is lava | hint=lower the edge to the height of"
			+ " the lava with break_block, then call get_status until it says that you are out", mcp.call(ctx, "goto", target(TARGET)), "without a shore");
		stand(ctx, server);
	}

	/** With walls 3 blocks high around the pool, and the health of an ordinary player: they drink, dig room for the body, and climb into it. */
	private static void digsIntoTheEdge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		edge(server, 3, "stone");
		stand(ctx, server);
		carry(ctx, server, 0, List.of("diamond_pickaxe", AGAINST_FIRE));
		ordinary(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 1, Y);
		awaitKeyboardAgain(ctx);
		checkDrunk("pos=" + text(AWAY), "dug=2 ", mcp.call(ctx, "get_status"), "between high walls");
		server.runCommand("effect clear @p");
	}

	/** The edge is of cobblestone, but for one block of stone in the west, which is farther away than the east. */
	private static void digsWhatIsBuiltOnlyIfNothingElseHelps(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int west = -AWAY.getX();
		pool(ctx, server);
		edge(server, 1, "cobblestone");
		place(ctx, server, new BlockPos(west + 1, FEET, 0), "stone");
		digsOneBlock(ctx, server, mcp, new BlockPos(west, FEET, 0), "with one natural block");
		pool(ctx, server);
		edge(server, 1, "cobblestone");
		digsOneBlock(ctx, server, mcp, AWAY, "with none");
	}

	private static void digsOneBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos out, String when) {
		stand(ctx, server);
		carry(ctx, server, 0, List.of("diamond_pickaxe", AGAINST_FIRE));
		mcp.call(ctx, "get_status");
		into(ctx, server, 1, Y);
		awaitKeyboardAgain(ctx);
		checkDrunk("pos=" + text(out), "dug=1 ", mcp.call(ctx, "get_status"), when);
		server.runCommand("effect clear @p");
	}

	/** From 4 steps away the lava alone would kill them on the way. */
	private static void drinksFirstWhereTheShoreIsFar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		carry(ctx, server, 0, List.of(AGAINST_FIRE));
		ordinary(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 0, Y);
		awaitKeyboardAgain(ctx);
		checkDrunk("pos=\\S+", "", mcp.call(ctx, "get_status"), "far from the shore");
		server.runCommand("effect clear @p");
	}

	/**
	 * Between barrels, which the player leaves alone by themselves. What get_status and goto tell the AI to do there helps: the player looks for a way
	 * again and swims ashore.
	 */
	private static void getsOutOnceTheEdgeIsLowered(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		edge(server, 1, "barrel");
		stand(ctx, server);
		carry(ctx, server, 0, List.of("diamond_axe", AGAINST_FIRE));
		mcp.call(ctx, "get_status");
		into(ctx, server, 1, Y);
		// They begin to get out in the tick after they got in.
		ctx.waitTick();
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\\n- in_lava stopped=no_shore pos=\\S+ health=\\S+ ate=potion\\[fire_resistance\\] " + LOWER_THE_EDGE)) {
			throw new AssertionError("between barrels: " + told);
		}
		String broken = mcp.call(ctx, "break_block", target(new BlockPos(POOL + 1, FEET, 0)));
		if (!broken.startsWith("OK broke=barrel ")) throw new AssertionError("the edge from within the lava: " + broken);
		// Not until the input is another one than the keyboard: it is already, because it keeps them at the surface.
		ctx.waitFor(mc -> mc.player.onGround() && !mc.player.isInLava(), Escaping.LEFT_ALONE + ESCAPE);
		checkEvent("in_lava out=true ", mcp.call(ctx, "get_status"), "after lowering the edge");
		server.runCommand("effect clear @p");
		carry(ctx, server, 0, List.of());
	}

	/** The place in the lava is not told, because the player is in the nether by then. */
	private static void tellsWhenThePlayerIsInAnotherDimension(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pool(ctx, server);
		stand(ctx, server);
		mcp.call(ctx, "get_status");
		into(ctx, server, 0, Y);
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		checkEvent("in_lava stopped=other_dimension health=", mcp.call(ctx, "get_status"), "a look from the nether");
	}

	/** Water evaporates there. This comes last, because the player stays there: on a block of stone above the bedrock. */
	private static void keepsTheWaterInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int surface = GotoDriver.ABOVE_THE_NETHER + 2;
		String inNether = "execute in minecraft:the_nether run ";
		stand(ctx, server);
		carry(ctx, server, 0, List.of("water_bucket"));
		GotoDriver.teleportAboveTheNether(ctx, server, TARGET.getX(), TARGET.getZ());
		server.runCommand(inNether + "fill -5 " + GotoDriver.ABOVE_THE_NETHER + " -5 5 " + surface + " 5 stone");
		server.runCommand(inNether + "fill -1 " + surface + " -1 1 " + surface + " 1 lava");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, surface, 0)).is(Blocks.LAVA));
		mcp.call(ctx, "get_status");
		server.runCommand(inNether + "tp @a 1.5 " + (surface + 0.1) + " 0.5");
		ctx.waitFor(mc -> mc.player.isInLava());
		awaitKeyboardAgain(ctx);
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\\n- in_lava out=true pos=\\S+ health=\\S+ burning=true$")) throw new AssertionError("in the nether: " + told);
		expectCarried(ctx, server, "water_bucket 1", "in the nether");
	}

	private static void solid(TestServerContext server) {
		server.runCommand("fill -" + HALF + " " + FEET + " -" + HALF + " " + HALF + " " + (FEET + 2) + " " + HALF + " air");
		server.runCommand("fill -" + HALF + " " + (Y - DEPTH) + " -" + HALF + " " + HALF + " " + Y + " " + HALF + " stone");
	}

	private static void pool(ClientGameTestContext ctx, TestServerContext server) {
		solid(server);
		server.runCommand("fill -" + POOL + " " + (Y - 2) + " -" + POOL + " " + POOL + " " + Y + " " + POOL + " lava");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, 0)).is(Blocks.LAVA));
	}

	/** Raises the edge of the {@link #pool} by so many blocks. */
	private static void edge(TestServerContext server, int height, String block) {
		int edge = POOL + 1;
		int top = Y + height;
		server.runCommand("fill -" + edge + " " + FEET + " -" + edge + " " + edge + " " + top + " " + edge + " " + block);
		server.runCommand("fill -" + POOL + " " + FEET + " -" + POOL + " " + POOL + " " + top + " " + POOL + " air");
	}

	/** Gives the player 20 health, of which nothing comes back, and lets the last burn pass, which would put off the first one. */
	private static void ordinary(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> {
			BlockScene.player(s).setHealth(20);
			BlockScene.player(s).getFoodData().setSaturation(0);
		});
		ctx.waitTicks(20);
	}

	/** Puts the player beside the pool, with full health and without fire. */
	private static void stand(ClientGameTestContext ctx, TestServerContext server) {
		GotoDriver.teleport(ctx, server, TARGET.getX(), TARGET.getY(), TARGET.getZ());
		server.runOnServer(s -> {
			BlockScene.player(s).clearFire();
			BlockScene.player(s).setHealth(HEALTH);
		});
		ctx.waitFor(mc -> mc.player.getHealth() == HEALTH && !mc.player.isOnFire());
	}

	/** Puts the player into the lava, with the feet in that block. */
	private static void into(ClientGameTestContext ctx, TestServerContext server, int x, int y) {
		server.runCommand("tp @a " + (x + 0.5) + " " + (y + 0.1) + " 0.5");
		ctx.waitFor(mc -> mc.player.isInLava());
	}

	private static void awaitKeyboard(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, ESCAPE);
	}

	/** Waits until the player has begun to move by themselves and is done. */
	private static void awaitKeyboardAgain(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		awaitKeyboard(ctx);
	}

	private static void checkLeftAlone(ClientGameTestContext ctx, String when) {
		for (int i = 0; i < 20; i++) {
			ctx.waitTick();
			checkKeyboard(ctx, "in lava " + when);
		}
	}

	private static void feed(ClientGameTestContext ctx, TestServerContext server, int points) {
		server.runOnServer(s -> {
			BlockScene.player(s).getFoodData().setFoodLevel(points);
			BlockScene.player(s).getFoodData().setSaturation(0);
		});
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == points);
	}

	/** That the player is out, still burns, and has eaten just this. */
	private static void checkAte(String ate, String actual, String when) {
		if (!actual.matches("(?s).*\\n- in_lava out=true pos=" + text(AWAY) + " health=\\S+ burning=true ate=" + ate + "$")) {
			throw new AssertionError(when + ": expected to have eaten " + ate + " but was <" + actual + ">");
		}
	}

	/** That the player is out and alive, and has drunk against the fire. */
	private static void checkDrunk(String place, String dug, String actual, String when) {
		if (!actual.matches("(?s).*\\n- in_lava out=true " + place + " health=[\\d.]+ " + dug + "ate=potion\\[fire_resistance\\]$")) {
			throw new AssertionError(when + ": the player should have drunk and be out, but was <" + actual + ">");
		}
	}

	/** That the player is out and does not burn any more. */
	private static void checkPutOut(ClientGameTestContext ctx, String actual, String when) {
		if (!actual.matches("(?s).*\\n- in_lava out=true pos=\\S+ health=\\S+$")) throw new AssertionError(when + ": the player should be out, without fire, but was <" + actual + ">");
		ctx.waitTicks(5);
		if (ctx.computeOnClient(mc -> mc.player.isOnFire())) throw new AssertionError(when + ": the player still burns");
	}

	/** That there is no shore is told again only when the player has looked again. */
	private static boolean endsWithNoShoreOnce(String told) {
		return told.endsWith(NO_SHORE) && told.indexOf(NO_SHORE) == told.lastIndexOf(NO_SHORE);
	}

	/** That the last line begins with this event. */
	private static void checkEvent(String event, String actual, String when) {
		if (!actual.substring(actual.lastIndexOf('\n') + 1).startsWith("- " + event)) throw new AssertionError(when + ": expected " + event + " but was <" + actual + ">");
	}

	/** That the last line says that the player got out at {@link #AWAY}; answers the health then. */
	private static double checkOut(String actual, String when) {
		Matcher out = Pattern.compile("\\n- in_lava out=true pos=" + text(AWAY) + " health=([\\d.]+) burning=true$").matcher(actual);
		if (!out.find()) throw new AssertionError(when + ": expected that the player is out at " + text(AWAY) + " but was <" + actual + ">");
		return Double.parseDouble(out.group(1));
	}
}
