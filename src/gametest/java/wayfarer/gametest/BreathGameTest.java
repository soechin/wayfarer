package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * {@code goto} and {@code make_path} lead around dragon's breath, also when it comes while the player walks, and say so at once when it is on the only way. Whoever got
 * into it would be hurt, and the reply would be about that.
 */
public class BreathGameTest implements FabricClientGameTest {
	private static final BlockPos END = new BlockPos(0, FEET, 24);
	/** Half of the wide floor, with room around the cloud and beside it. */
	private static final int WIDE = 9;
	private static final int RADIUS = 3;
	/** The middle of the cloud, between the start and the end. */
	private static final int CLOUD = 13;
	private static final String GOES_AWAY = " | hint=dragon's breath is gone after a while: ";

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
			for (String tool : new String[] {"goto", "make_path"}) {
				goesAround(ctx, server, mcp, tool);
				goesAroundWhatComesOnTheWay(ctx, server, mcp, tool);
				saysThatItIsOnTheOnlyWay(ctx, server, mcp, tool);
			}
		}
	}

	private static void goesAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		floor(ctx, server, WIDE);
		breathe(ctx, server);
		expectThere(ctx, mcp.call(ctx, tool, target(END)), tool + " with dragon's breath between the player and the target");
		disperse(ctx, server);
	}

	private static void goesAroundWhatComesOnTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		floor(ctx, server, WIDE);
		var walk = mcp.send(tool, target(END));
		ctx.waitFor(mc -> mc.player.getZ() > 2);
		breathe(ctx, server);
		expectThere(ctx, mcp.await(ctx, tool, walk), tool + " when dragon's breath comes on the way");
		disperse(ctx, server);
	}

	/** On a bridge that is as wide as a path, and without blocks to make another one. */
	private static void saysThatItIsOnTheOnlyWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		floor(ctx, server, 1);
		breathe(ctx, server);
		String reply = mcp.call(ctx, tool, target(END));
		String expected = tool.equals("goto")
			? "ERR NO_PATH \\| no walking route to " + text(END) + ".*; the nearest place you can reach is \\S+; dragon's breath is in the way \\" + GOES_AWAY.strip()
				+ " call it again, or pick another target"
			: "ERR NO_PATH \\| no way to " + text(END) + " .*; what it left alone, not always in the way: .*dragon's breath.* \\" + GOES_AWAY.strip()
				+ " call make_path again with the same target; when that fails too, .*";
		String when = tool + " with dragon's breath on the only way";
		if (!reply.matches(expected)) throw new AssertionError(when + ": " + reply);
		if (ctx.computeOnClient(mc -> mc.player.getZ()) > CLOUD - RADIUS) throw new AssertionError(when + ": the player should stay in front of it");
		checkKeyboard(ctx, when);
		disperse(ctx, server);
		expectThere(ctx, mcp.call(ctx, tool, target(END)), tool + " after dragon's breath is gone");
	}

	private static void expectThere(ClientGameTestContext ctx, String reply, String when) {
		if (!reply.startsWith("OK pos=" + text(END)) || reply.contains("attacked")) throw new AssertionError(when + ": " + reply);
		if (ctx.computeOnClient(mc -> mc.player.getHealth() < mc.player.getMaxHealth())) throw new AssertionError(when + ": the player is hurt");
		checkKeyboard(ctx, when);
	}

	/** Lays a floor from the start to the end, so many blocks to each side of the middle, and puts the player at the start. */
	private static void floor(ClientGameTestContext ctx, TestServerContext server, int half) {
		int z = END.getZ() + 1;
		server.runCommand("fill -" + WIDE + " " + Y + " 1 " + WIDE + " " + Y + " " + z + " air");
		server.runCommand("fill -" + half + " " + Y + " 0 " + half + " " + Y + " " + z + " stone");
		BlockPos corner = new BlockPos(WIDE, Y, z);
		ctx.waitFor(mc -> mc.level.isEmptyBlock(corner) == half < WIDE && !mc.level.isEmptyBlock(END.below()));
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	private static void breathe(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("summon area_effect_cloud 0.5 " + FEET + " " + (CLOUD + 0.5) + " {Radius:" + RADIUS + "f," + DragonGameTest.BREATH + "}");
		ctx.waitFor(mc -> isThere(mc.level, mc.player));
	}

	private static void disperse(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("kill @e[type=area_effect_cloud]");
		ctx.waitFor(mc -> !isThere(mc.level, mc.player));
	}

	private static boolean isThere(Level level, Player player) {
		return !level.getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(END.getZ())).isEmpty();
	}
}
