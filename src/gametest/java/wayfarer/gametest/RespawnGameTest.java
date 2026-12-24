package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import wayfarer.client.PauseControls;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.GotoDriver.ABOVE_THE_NETHER;

/**
 * A player who died comes back to life at their spawn point, also from another dimension, can go on at once, and learns what killed them.
 * Not while the player has paused the AI, not in a hardcore world, and not when they are alive.
 */
public class RespawnGameTest implements FabricClientGameTest {
	/** The spawn point: on the floor of {@link BlockScene}, but not where the player stands at first. */
	private static final int X = 2;
	private static final int Z = 3;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=wait for the player to open a world", mcp.call(ctx, "respawn"), "on the title screen");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			BlockScene.build(ctx, server);
			check("ERR NOT_ALLOWED | you are not dead | hint=call get_status to see where you are", mcp.call(ctx, "respawn"), "when alive");
			comesBackFromTheNether(ctx, server, mcp);
			tellsWhatKilledThePlayer(ctx, server, mcp);
			leavesItToThePlayerWhenPaused(ctx, server, mcp);
			saysWhenTheServerDoesNotAnswer(ctx, mcp);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(settings -> settings.setGameMode(SelectedGameMode.HARDCORE)).create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			die(ctx, world.getServer());
			check("ERR NOT_ALLOWED | you cannot come back to life in a hardcore world | hint=ask the player what to do",
				mcp.call(ctx, "respawn"), "in a hardcore world");
			expectDead(ctx, "in a hardcore world");
		}
	}

	private static void comesBackFromTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("spawnpoint @a " + X + " " + FEET + " " + Z);
		GotoDriver.teleportAboveTheNether(ctx, server, 5, -6);
		die(ctx, server);
		String status = mcp.call(ctx, "get_status");
		if (!status.contains(" health=0 ")) throw new AssertionError("get_status should tell that the player is dead, but was <" + status + ">");
		check("OK dim=minecraft:overworld pos=" + X + "," + FEET + "," + Z + " died_dim=minecraft:the_nether died_pos=5," + ABOVE_THE_NETHER + ",-6"
			+ " died_of=generic_kill",
			mcp.call(ctx, "respawn"), "after dying in the nether");
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("no screen should be open after respawning");
		String walked = mcp.call(ctx, "goto", GotoDriver.target(0, FEET, 0));
		GotoDriver.check("OK pos=0," + FEET + ",0", walked, "right after respawning");
	}

	private static void tellsWhatKilledThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Vanilla: on peaceful no mob hurts the player (Player.hurtServer), and there are no husks.
		MobScene.allowMonsters(server);
		check(" died_of=lava", causeOfDeath(ctx, server, mcp, "minecraft:lava"), "after dying in lava");
		MobScene.summon(ctx, server, "husk", FLOOR, "NoAI:1b,CustomName:\"Steve\"");
		String byHusk = " by @e[type=husk,limit=1]";
		check(" died_of=mob killer=husk", causeOfDeath(ctx, server, mcp, "minecraft:mob_attack" + byHusk), "after a husk with a name killed them");
		check(" died_of=player killer=self", causeOfDeath(ctx, server, mcp, "minecraft:player_attack by @p"), "after they killed themselves");
		MobScene.removeMobs(ctx, server);
		server.runCommand("gamerule show_death_messages false");
		check("", causeOfDeath(ctx, server, mcp, "minecraft:lava"), "in a world without death messages");
		server.runCommand("gamerule show_death_messages true");
		server.runCommand("difficulty peaceful");
	}

	/** Dies of this damage and comes back. The end of the first line of the reply, after where the player died; events may follow. */
	private static String causeOfDeath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String damage) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		// Vanilla: nothing hurts the player until the client has told that it has loaded the world (ServerPlayer.isInvulnerableTo).
		while (!server.computeOnServer(s -> BlockScene.player(s).connection.hasClientLoaded())) ctx.waitTick();
		die(ctx, server, "damage @p 1000 " + damage);
		String reply = mcp.call(ctx, "respawn").lines().findFirst().orElseThrow();
		String start = "OK dim=minecraft:overworld pos=" + X + "," + FEET + "," + Z + " died_dim=minecraft:overworld died_pos=0," + FEET + ",0";
		if (!reply.startsWith(start)) throw new AssertionError("expected <" + start + "...> but was <" + reply + ">");
		return reply.substring(start.length());
	}

	/** The pause key works in the death screen, but does not resume there: the player respawns themselves first. */
	private static void leavesItToThePlayerWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		die(ctx, server);
		for (int i = 1; i <= 2; i++) {
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			check("ERR PAUSED | the player paused the AI | hint=wait, and call get_status to see when you are resumed", mcp.call(ctx, "respawn"),
				"after press " + i + " in the death screen");
		}
		expectDead(ctx, "while paused");
		ctx.clickScreenButton("deathScreen.respawn");
		ctx.waitFor(mc -> !mc.player.isDeadOrDying() && mc.gui.screen() == null);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		check("ERR NOT_ALLOWED | you are not dead | hint=call get_status to see where you are", mcp.call(ctx, "respawn"),
			"after the player did it themselves");
	}

	/** The server ignores a player who is alive ({@code ServerGamePacketListenerImpl.handleClientCommand}), as this one is there. */
	private static void saysWhenTheServerDoesNotAnswer(ClientGameTestContext ctx, McpTestClient mcp) {
		ctx.runOnClient(mc -> mc.player.setHealth(0));
		check("ERR DEAD | you are still dead, because the server did not answer | hint=call respawn", mcp.call(ctx, "respawn"),
			"when the server does not answer");
	}

	private static void die(ClientGameTestContext ctx, TestServerContext server) {
		die(ctx, server, "kill @a");
	}

	private static void die(ClientGameTestContext ctx, TestServerContext server, String command) {
		server.runCommand(command);
		// The server tells the two in different ticks.
		ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen && mc.player.isDeadOrDying());
	}

	private static void expectDead(ClientGameTestContext ctx, String when) {
		if (!ctx.computeOnClient(mc -> mc.player.isDeadOrDying())) throw new AssertionError(when + ": the player should be dead");
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("respawn " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
