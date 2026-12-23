package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;

import java.util.Optional;

import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkInside;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} where walking on blindly would hurt: beside lava and a deep drop, on narrow ice in the air, down drops with
 * fire behind the landing, and when the walk is disturbed. Each scenario has its own row.
 */
public class GotoSafetyGameTest implements FabricClientGameTest {
	/** High above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	/** Long enough to reach full speed on ice (about 95% after 26 ticks, some 4 blocks). */
	private static final int LENGTH = 9;
	private static final int ICE_ROW = 0;
	private static final int DROP_ROW = 30;
	private static final int STONE_ROW = 40;
	private static final int DANGER_ROW = 60;
	/** The walk is under way, and far from its end, after this many blocks. */
	private static final int UNDER_WAY = 2;
	/** Longer than a slide or a fall off the row takes to show. */
	private static final int SETTLE_TICKS = 40;
	/** Longer than one step may take (40 ticks), so counting ticks while paused would end the walk. */
	private static final int PAUSED_TICKS = 60;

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
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			keepsAwayFromDanger(ctx, server, mcp);
			stopsAndTurnsOnIce(ctx, server, mcp);
			turnsAtAnySpeed(ctx, server, mcp);
			dropsLandShortOfTheFire(ctx, server, mcp);
			row(server, "stone", 0, LENGTH, STONE_ROW);
			startsAtTheEdgeOfABlock(ctx, server, mcp);
			goesInsideTheBlockItIsIn(ctx, server, mcp);
			waitsWhileTheGameIsPaused(ctx, server, mcp);
			endsWhenDisturbed(ctx, server, mcp);
			refusesWhenThePlayerCannotWalk(ctx, server, mcp);
			endsWhenThePlayerDies(ctx, server, mcp);
		}
	}

	/** The straight way runs beside a trench, once with lava in it and once open to the ground far below. */
	private static void keepsAwayFromDanger(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int trench = DANGER_ROW + 1;
		for (int z = DANGER_ROW - 4; z <= DANGER_ROW + 4; z++) row(server, "stone", -2, LENGTH + 2, z);
		for (String danger : new String[] {"lava", "air"}) {
			row(server, danger, 2, LENGTH - 2, trench);
			teleport(ctx, server, 0, FEET, DANGER_ROW);
			var walk = mcp.send("goto", target(LENGTH, FEET, DANGER_ROW));
			while (!walk.isDone()) {
				ctx.waitTick();
				boolean beside = ctx.computeOnClient(mc -> mc.player.getBlockX() >= 2 && mc.player.getBlockX() <= LENGTH - 2
					&& mc.player.getBlockZ() == DANGER_ROW);
				if (beside) throw new AssertionError("goto should keep away from a trench of " + danger);
			}
			check("OK pos=" + LENGTH + "," + FEET + "," + DANGER_ROW, mcp.await(ctx, "goto", walk), "past a trench of " + danger);
		}
	}

	/** One block wide with nothing beside it: sliding off the row is a fall. */
	private static void stopsAndTurnsOnIce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String ice : new String[] {"ice", "blue_ice"}) {
			row(server, ice, 0, LENGTH, ICE_ROW);
			server.runCommand("fill " + LENGTH + " " + Y + " " + ICE_ROW + " " + LENGTH + " " + Y + " " + (ICE_ROW + LENGTH) + " " + ice);
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW, "to the end of a row of " + ice);
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW + LENGTH, "around a corner of " + ice);
		}
	}

	/** The same way, of stone, under a potion that makes the player faster and one that makes them slower. */
	private static void turnsAtAnySpeed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		row(server, "stone", 0, LENGTH, ICE_ROW);
		server.runCommand("fill " + LENGTH + " " + Y + " " + ICE_ROW + " " + LENGTH + " " + Y + " " + (ICE_ROW + LENGTH) + " stone");
		for (String effect : new String[] {"speed infinite 1", "slowness infinite 3"}) {
			server.runCommand("effect give @a " + effect);
			ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
			teleport(ctx, server, 0, FEET, ICE_ROW);
			arrivesAndStays(ctx, mcp, LENGTH, FEET, ICE_ROW + LENGTH, "around a corner with " + effect);
			server.runCommand("effect clear @a");
			ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
		}
	}

	/** Drops of 1, 2 and 3 in a row, and right behind the last landing a fire level with the feet. */
	private static void dropsLandShortOfTheFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int drop = 1; drop <= 3; drop++) {
			int z = DROP_ROW + 2 * drop;
			row(server, "stone", 0, 2, z);
			server.runCommand("fill 3 " + (Y - drop) + " " + z + " 4 " + (Y - drop) + " " + z + " netherrack");
			server.runCommand("setblock 4 " + (FEET - drop) + " " + z + " fire");
			teleport(ctx, server, 0, FEET, z);
			arrivesAndStays(ctx, mcp, 3, FEET - drop, z, "down a drop of " + drop);
			boolean unhurt = ctx.computeOnClient(mc -> !mc.player.isOnFire() && mc.player.getHealth() == mc.player.getMaxHealth());
			if (!unhurt) throw new AssertionError("a drop of " + drop + " should not touch the fire behind the landing");
		}
	}

	/**
	 * The middle of the body is over the drop, past the end of the row and past its corner, and only the edge holds it up. The
	 * player falls onto the edge, because right after a teleport on the ground the client still has the block that held it up before.
	 */
	private static void startsAtTheEdgeOfABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var end = Optional.of(new BlockPos(LENGTH, Y, STONE_ROW));
		for (double pastSide : new double[] {0.5, 1.2}) {
			for (int target : new int[] {0, LENGTH}) {
				server.runCommand("tp @a " + (LENGTH + 1.2) + " " + (FEET + 0.5) + " " + (STONE_ROW + pastSide));
				ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH + 1 && mc.player.getY() == FEET && mc.player.onGround()
					&& mc.player.mainSupportingBlockPos.equals(end));
				arrivesAndStays(ctx, mcp, target, FEET, STONE_ROW, "from the edge at z+" + pastSide + " to x=" + target);
			}
		}
	}

	/** In the target already, but with a part of the body over the block beside it. */
	private static void goesInsideTheBlockItIsIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("tp @a " + (LENGTH - 0.9) + " " + FEET + " " + (STONE_ROW + 0.5));
		ctx.waitFor(mc -> mc.player.getBlockX() == LENGTH - 1 && mc.player.getBoundingBox().minX < LENGTH - 1 && mc.player.onGround());
		arrivesAndStays(ctx, mcp, LENGTH - 1, FEET, STONE_ROW, "to the block it is in");
	}

	private static void waitsWhileTheGameIsPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		ctx.runOnClient(mc -> mc.player.setSprinting(true));
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> mc.player.isSprinting())) throw new AssertionError("goto should walk, not sprint");
		ctx.setScreen(() -> new PauseScreen(true));
		ctx.waitFor(mc -> mc.isPaused());
		ctx.waitTicks(PAUSED_TICKS);
		if (walk.isDone()) throw new AssertionError("goto should wait while the game is paused");
		ctx.setScreen(() -> null);
		check("OK pos=" + LENGTH + "," + FEET + "," + STONE_ROW, mcp.await(ctx, "goto", walk), "after the pause menu");
	}

	private static void endsWhenDisturbed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		check("ERR BUSY | already walking to " + LENGTH + "," + FEET + "," + STONE_ROW + " | hint=wait for the current action to finish",
			mcp.call(ctx, "goto", target(0, FEET, STONE_ROW)), "during a goto");
		server.runCommand("setblock " + (LENGTH - 1) + " " + Y + " " + STONE_ROW + " air");
		checkStart("ERR STUCK | the blocks on the way changed; stopped at " + (LENGTH - 2) + "," + FEET + "," + STONE_ROW,
			mcp.await(ctx, "goto", walk), "with a hole in the way");
		checkKeyboard(ctx, "after the way changed");
		row(server, "stone", 0, LENGTH, STONE_ROW);

		row(server, "stone", 0, LENGTH, STONE_ROW + 3);
		teleport(ctx, server, 0, FEET, STONE_ROW);
		walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		server.runCommand("tp @a 5.5 " + FEET + " " + (STONE_ROW + 3 + 0.5));
		checkStart("ERR STUCK | something moved you off the route; stopped at 5," + FEET + "," + (STONE_ROW + 3),
			mcp.await(ctx, "goto", walk), "after a teleport");

		teleport(ctx, server, 0, FEET, STONE_ROW);
		server.runCommand("attribute @p minecraft:movement_speed base set 0");
		ctx.waitFor(mc -> mc.player.getSpeed() == 0);
		check("ERR STUCK | stuck at 0," + FEET + "," + STONE_ROW + " on the way to " + LENGTH + "," + FEET + "," + STONE_ROW
			+ " | hint=call goto again, or pick another target", mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "when unable to move");
		checkKeyboard(ctx, "after getting stuck");
		server.runCommand("attribute @p minecraft:movement_speed base reset");
	}

	private static void refusesWhenThePlayerCannotWalk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, STONE_ROW);
		server.runCommand("summon pig 0.5 " + FEET + " " + (STONE_ROW + 0.5) + " {NoAI:1b}");
		server.runCommand("ride @p mount @e[type=pig,limit=1,sort=nearest]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		check("ERR NO_PATH | you are riding something | hint=ask the player, then try again",
			mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "while riding");
		server.runCommand("ride @p dismount");
		server.runCommand("gamemode spectator @a");
		ctx.waitFor(mc -> mc.player.isSpectator());
		check("ERR NO_PATH | you are in spectator mode | hint=ask the player, then try again",
			mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "as a spectator");
	}

	private static void endsWhenThePlayerDies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=ask the player to respawn, then call status to see where you are";
		server.runCommand("gamemode survival @a");
		teleport(ctx, server, 0, FEET, STONE_ROW);
		var walk = mcp.send("goto", target(LENGTH, FEET, STONE_ROW));
		ctx.waitFor(mc -> mc.player.getX() >= UNDER_WAY);
		server.runCommand("kill @a");
		String died = mcp.await(ctx, "goto", walk);
		checkStart("ERR DEAD | you died while walking at ", died, "when the player dies");
		if (!died.endsWith(hint)) throw new AssertionError("goto should ask for a respawn, but was <" + died + ">");
		check("ERR DEAD | you are dead" + hint, mcp.call(ctx, "goto", target(LENGTH, FEET, STONE_ROW)), "when dead");
	}

	private static void arrivesAndStays(ClientGameTestContext ctx, McpTestClient mcp, int x, int y, int z, String when) {
		check("OK pos=" + x + "," + y + "," + z, mcp.call(ctx, "goto", target(x, y, z)), when);
		checkKeyboard(ctx, when);
		ctx.waitTicks(SETTLE_TICKS);
		checkInside(ctx, x, y, z, when);
	}

	private static void row(TestServerContext server, String block, int fromX, int toX, int z) {
		server.runCommand("fill " + fromX + " " + Y + " " + z + " " + toX + " " + Y + " " + z + " " + block);
	}
}
