package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BaseFireBlock;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.RockScene.fill;

/**
 * Fires that are in the way, which {@code goto} puts out: one after a run, several in a row, around a corner, up and down, at the head, where the player is to stand
 * and one that comes while they walk. So do {@code attack} and a tool that walks closer. A campfire stays, and so does every fire where the player may not change blocks.
 */
public class GotoFireGameTest implements FabricClientGameTest {
	/** Where the ways begin, which lead to the south. */
	private static final BlockPos START = new BlockPos(0, Y, -8);
	private static final int LENGTH = 16;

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
			// Otherwise what burns the player has healed again when a scenario looks, and the fires spread and go out.
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("gamerule fire_spread_radius_around_player 0");
			putsOutFiresInARow(ctx, server, mcp);
			putsOutFiresUpAndDown(ctx, server, mcp);
			putsOutAFireAtTheHead(ctx, server, mcp);
			goesStraightThroughOnOpenGround(ctx, server, mcp);
			putsOutAFireThatComesLater(ctx, server, mcp);
			putsOutAFireOnTheWayToWork(ctx, server, mcp);
			putsOutAFireInAFight(ctx, server, mcp);
			leavesWhatIsNoFire(ctx, server, mcp);
			leavesFiresWhereNothingMayBeChanged(ctx, server, mcp);
		}
	}

	/** One after a run, three in a row of both kinds, and one right behind a corner, in which the player is to stand. */
	private static void putsOutFiresInARow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, LENGTH);
		BlockPos corner = START.south(LENGTH);
		fill(server, corner, corner.east(2), "stone");
		light(server, START.south(8), "netherrack");
		light(server, START.south(12), "netherrack");
		light(server, START.south(13), "soul_soil");
		light(server, START.south(14), "netherrack");
		light(server, corner.east(1), "netherrack");
		walks(ctx, server, mcp, corner.east(1), "through fires in a row");
	}

	/** Up a step, and down drops of 1 and 2. The edge hides one that is 3 blocks lower. */
	private static void putsOutFiresUpAndDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int step : new int[] {1, -1, -2, -3}) {
			way(server, 3);
			BlockPos landing = START.offset(0, step, 4);
			fill(server, landing, landing.south(2), "stone");
			light(server, landing, "netherrack");
			if (step > -3) walks(ctx, server, mcp, landing.south(2), "onto a place with fire " + step + " blocks up");
		}
		stand(ctx, server);
		checkStart("ERR NO_PATH | ", mcp.call(ctx, "goto", target(START.offset(0, -2, 6))), "onto a place with fire 3 blocks down");
	}

	/** It hangs on wood beside the way, at the height of the head. */
	private static void putsOutAFireAtTheHead(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, 6);
		BlockPos head = START.offset(0, 2, 3);
		fill(server, head.east(), head.east(), "oak_planks");
		fill(server, head, head, "fire[east=true]");
		walks(ctx, server, mcp, START.south(6), "through a fire at the head");
	}

	/** The way around would be 2 blocks longer. */
	private static void goesStraightThroughOnOpenGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		clear(server);
		fill(server, START.west(4), START.offset(4, 0, 10), "stone");
		light(server, START.south(5), "netherrack");
		walks(ctx, server, mcp, START.south(10), "over open ground with a fire in the middle");
	}

	private static void putsOutAFireThatComesLater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, LENGTH);
		BlockPos ground = START.south(10);
		fill(server, ground, ground, "netherrack");
		stand(ctx, server);
		var reply = mcp.send("goto", target(START.offset(0, 1, LENGTH)));
		ctx.waitFor(mc -> mc.player.getZ() > START.getZ() + 4);
		fill(server, ground.above(), ground.above(), "fire");
		GotoDriver.check("OK pos=" + text(START.offset(0, 1, LENGTH)), mcp.await(ctx, "goto", reply), "past a fire that comes later");
		checkAfter(ctx, server, "past a fire that comes later");
	}

	/** The stone at the end is too far away to break from where the player is. */
	private static void putsOutAFireOnTheWayToWork(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, 10);
		light(server, START.south(4), "netherrack");
		BlockPos stone = START.offset(0, 1, 10);
		fill(server, stone, stone, "dirt");
		stand(ctx, server);
		checkStart("OK broke=dirt pos=" + text(stone), mcp.call(ctx, "break_block", target(stone)), "behind a fire");
		checkAfter(ctx, server, "break_block behind a fire");
	}

	/** One that stays where it is. To an animal they would not go through anything that closes it in. */
	private static void putsOutAFireInAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, 10);
		light(server, START.south(4), "netherrack");
		stand(ctx, server);
		allowMonsters(server);
		carry(ctx, server, 0, List.of("diamond_sword"));
		summon(ctx, server, "enderman", START.offset(0, 1, 9), "NoAI:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "enderman");
		checkStart("OK killed=enderman ", mcp.call(ctx, "attack", args), "behind a fire");
		checkAfter(ctx, server, "attack behind a fire");
		removeMobs(ctx, server);
		server.runCommand("difficulty peaceful");
	}

	private static void leavesWhatIsNoFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, 8);
		BlockPos at = START.offset(0, 1, 4);
		fill(server, at, at, "campfire");
		stand(ctx, server);
		checkStart("ERR NO_PATH | ", mcp.call(ctx, "goto", target(START.offset(0, 1, 8))), "past a campfire");
		BlockScene.expectOnServer(server, at, "campfire", "after goto");
	}

	private static void leavesFiresWhereNothingMayBeChanged(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		way(server, 8);
		light(server, START.south(4), "netherrack");
		stand(ctx, server);
		gameMode(ctx, server, GameType.ADVENTURE);
		checkStart("ERR NO_PATH | ", mcp.call(ctx, "goto", target(START.offset(0, 1, 8))), "past a fire in adventure mode");
		BlockScene.expectOnServer(server, START.offset(0, 1, 4), "fire", "after goto");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** Only one block wide and with nothing around it, so that there is no other way. */
	private static void way(TestServerContext server, int length) {
		clear(server);
		fill(server, START, START.south(length), "stone");
	}

	private static void clear(TestServerContext server) {
		fill(server, START.offset(-6, -6, -2), START.offset(6, 6, LENGTH + 2), "air");
	}

	/** Lights a fire on that ground, which decides what kind it is. */
	private static void light(TestServerContext server, BlockPos at, String ground) {
		fill(server, at, at, ground);
		fill(server, at.above(), at.above(), ground.startsWith("soul") ? "soul_fire" : "fire");
	}

	private static void walks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos to, String when) {
		stand(ctx, server);
		GotoDriver.check("OK pos=" + text(to.above()), mcp.call(ctx, "goto", target(to.above())), when);
		checkAfter(ctx, server, when);
	}

	private static void stand(ClientGameTestContext ctx, TestServerContext server) {
		teleport(ctx, server, START.getX(), FEET, START.getZ());
		// The client gets what a command fills a little later than the server.
		ctx.waitTicks(5);
	}

	/** That no fire is left, that none of them has touched the player, and that the keyboard is back. */
	private static void checkAfter(ClientGameTestContext ctx, TestServerContext server, String when) {
		// The client learns of it a little later.
		ctx.waitTicks(5);
		checkKeyboard(ctx, when);
		boolean unhurt = ctx.computeOnClient(mc -> !mc.player.isOnFire() && mc.player.getHealth() == mc.player.getMaxHealth());
		if (!unhurt) throw new AssertionError(when + ": the player should not touch the fire");
		long fires = server.computeOnServer(s -> BlockPos.betweenClosedStream(START.offset(-6, -6, -2), START.offset(6, 6, LENGTH + 2))
			.filter(at -> s.overworld().getBlockState(at).getBlock() instanceof BaseFireBlock).count());
		if (fires > 0) throw new AssertionError(when + ": " + fires + " fires still burn");
	}
}
