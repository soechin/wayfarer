package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.PauseControls;

import java.util.stream.Collectors;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.GotoDriver.ABOVE_THE_NETHER;

/**
 * A player who died comes back to life at their spawn point, also from another dimension, can go on at once, and learns what killed them,
 * also when they come back without the tool. Not while the player has paused the AI, not in a hardcore world, and not when they are alive.
 */
public class RespawnGameTest implements FabricClientGameTest {
	/** How the hint of the event begins, which can be told before the player is back. */
	private static final String FIRST = "when health=0, call respawn first; ";
	private static final String LIES = " hint=\"%2$scall get_status to see what you still have; the rest of what you carried lies at %1$spos= in the dimension %1$sdim=, and disappears after 5"
		+ " minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension\"";
	private static final String GONE = " hint=\"%scall get_status to see what you still have; the rest of what you carried is gone\"";
	/** The spawn point: on the floor of {@link BlockScene}, but not where the player stands at first. */
	private static final int X = 2;
	private static final int Z = 3;
	private static final String DAMAGE = "damage @p 1000 minecraft:";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", mcp.call(ctx, "respawn"), "on the title screen");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			BlockScene.build(ctx, server);
			check("ERR NOT_ALLOWED | you are not dead | hint=call get_status to see where you are", mcp.call(ctx, "respawn"), "when alive");
			comesBackFromTheNether(ctx, server, mcp);
			tellsWhatKilledThePlayer(ctx, server, mcp);
			leavesItToThePlayerWhenPaused(ctx, server, mcp);
			tellsOfADeathInAWorldThatRespawnsAtOnce(ctx, server, mcp);
			saysWhenTheServerDoesNotAnswer(ctx, mcp);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(settings -> settings.setGameMode(SelectedGameMode.HARDCORE)).create()) {
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			die(ctx, world.getServer());
			check("ERR NOT_ALLOWED | you cannot come back to life in a hardcore world | hint=ask the user what to do",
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
		check("- died of=generic_kill dim=minecraft:the_nether pos=5," + ABOVE_THE_NETHER + ",-6" + LIES.formatted("", FIRST), deaths(status), "told by get_status when dead");
		check("", deaths(mcp.call(ctx, "get_status")), "told by get_status a second time when dead");
		check("OK dim=minecraft:overworld pos=" + X + "," + FEET + "," + Z + " died_dim=minecraft:the_nether died_pos=5," + ABOVE_THE_NETHER + ",-6"
			+ " died_of=generic_kill" + LIES.formatted("died_", ""),
			mcp.call(ctx, "respawn"), "after dying in the nether");
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("no screen should be open after respawning");
		String walked = mcp.call(ctx, "goto", GotoDriver.target(0, FEET, 0));
		GotoDriver.check("OK pos=0," + FEET + ",0", walked, "right after respawning");
	}

	private static void tellsWhatKilledThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Vanilla: on peaceful no mob hurts the player (Player.hurtServer), and there are no husks.
		MobScene.allowMonsters(server);
		check(" died_of=lava" + GONE.formatted(""), causeOfDeath(ctx, server, mcp, DAMAGE + "lava"), "after dying in lava");
		MobScene.summon(ctx, server, "husk", FLOOR, "NoAI:1b,CustomName:\"Steve\"");
		String byHusk = " by @e[type=husk,limit=1]";
		check(" died_of=mob killer=husk" + LIES.formatted("died_", ""), causeOfDeath(ctx, server, mcp, DAMAGE + "mob_attack" + byHusk), "after a husk with a name killed them");
		check(" died_of=player killer=self" + LIES.formatted("died_", ""), causeOfDeath(ctx, server, mcp, DAMAGE + "player_attack by @p"), "after they killed themselves");
		check("", deaths(mcp.call(ctx, "get_status")), "told by get_status after respawn told it");
		// Vanilla: an anvil does 2 damage for each block it falls after the first (AnvilBlock.falling), and the player has 20 health.
		check(" died_of=anvil" + LIES.formatted("died_", ""), causeOfDeath(ctx, server, mcp, "setblock 0 " + (FEET + 20) + " 0 anvil"), "after an anvil fell on them");
		server.runCommand("setblock 0 " + FEET + " 0 air");
		MobScene.removeMobs(ctx, server);
		server.runCommand("gamerule show_death_messages false");
		check(LIES.formatted("died_", ""), causeOfDeath(ctx, server, mcp, DAMAGE + "lava"), "in a world without death messages");
		server.runCommand("gamerule show_death_messages true");
		server.runCommand("difficulty peaceful");
	}

	/** Dies of what this command does and comes back. The end of the first line of the reply, after where the player died; other events may follow. */
	private static String causeOfDeath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String command) {
		standWhereItHurts(ctx, server);
		die(ctx, server, command);
		String reply = mcp.call(ctx, "respawn");
		check("", deaths(reply), "told as an event of the reply that says it");
		String told = reply.lines().findFirst().orElseThrow();
		String start = "OK dim=minecraft:overworld pos=" + X + "," + FEET + "," + Z + " died_dim=minecraft:overworld died_pos=0," + FEET + ",0";
		if (!told.startsWith(start)) throw new AssertionError("expected <" + start + "...> but was <" + told + ">");
		return told.substring(start.length());
	}

	/** Vanilla: nothing hurts the player until the client has told that it has loaded the world ({@code ServerPlayer.isInvulnerableTo}). */
	private static void standWhereItHurts(ClientGameTestContext ctx, TestServerContext server) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		while (!server.computeOnServer(s -> BlockScene.player(s).connection.hasClientLoaded())) ctx.waitTick();
	}

	/** The pause key works in the death screen, but does not resume there: the player respawns themselves first. */
	private static void leavesItToThePlayerWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		die(ctx, server);
		for (int i = 1; i <= 2; i++) {
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			check("ERR PAUSED | the user paused you | hint=call get_status until it no longer says paused=true, then go on", mcp.call(ctx, "respawn"),
				"after press " + i + " in the death screen");
		}
		expectDead(ctx, "while paused");
		ctx.clickScreenButton("deathScreen.respawn");
		ctx.waitFor(mc -> !mc.player.isDeadOrDying() && mc.gui.screen() == null);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		check("ERR NOT_ALLOWED | you are not dead | hint=call get_status to see where you are", mcp.call(ctx, "respawn"),
			"after the player did it themselves");
		check("- died of=generic_kill dim=minecraft:overworld pos=" + X + "," + FEET + "," + Z + LIES.formatted("", FIRST), deaths(mcp.call(ctx, "get_status")),
			"told by get_status after the player respawned by themselves");
	}

	/** There is no death screen, and when the AI calls the tool the player is alive. */
	private static void tellsOfADeathInAWorldThatRespawnsAtOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("gamerule immediate_respawn true");
		ctx.waitFor(mc -> !mc.player.shouldShowDeathScreen());
		standWhereItHurts(ctx, server);
		LocalPlayer died = ctx.computeOnClient(mc -> mc.player);
		server.runCommand(DAMAGE + "lava");
		ctx.waitFor(mc -> mc.player != died && !mc.player.isDeadOrDying() && mc.gui.screen() == null);
		check("ERR NOT_ALLOWED | you are not dead | hint=call get_status to see where you are", mcp.call(ctx, "respawn"),
			"in a world that respawns at once");
		check("- died of=lava dim=minecraft:overworld pos=0," + FEET + ",0" + GONE.formatted(FIRST), deaths(mcp.call(ctx, "get_status")),
			"told by get_status in a world that respawns at once");
		check("", deaths(mcp.call(ctx, "get_status")), "told by get_status a second time");
		server.runCommand("gamerule immediate_respawn false");
		ctx.waitFor(mc -> mc.player.shouldShowDeathScreen());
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

	/** The events of a reply that tell of a death. */
	private static String deaths(String reply) {
		if (!reply.startsWith("OK")) throw new AssertionError("expected a success but was <" + reply + ">");
		return reply.lines().filter(line -> line.startsWith("- died")).collect(Collectors.joining("\n"));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("respawn " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
