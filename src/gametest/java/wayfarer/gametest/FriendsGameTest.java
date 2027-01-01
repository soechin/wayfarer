package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;

/** get_surroundings lists the other players, near and far, who stands in the way of something is named, and the next reply tells who has come, died or left. */
public class FriendsGameTest implements FabricClientGameTest {
	private static final BlockPos EAST = new BlockPos(3, FEET, 0);
	private static final String FLOOR_TEXT = text(FLOOR);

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
			if (mcp.call(ctx, "get_surroundings").contains("\nplayers")) throw new AssertionError("nobody else is in the game");
			Friend alex = Friend.joins(ctx, server, "Alex", EAST);
			expectEvent(ctx, mcp, "player_joined name=Alex");
			listsOneWhoIsNear(ctx, server, mcp, alex);
			listsOneWhoIsFar(ctx, server, mcp, alex);
			namesWhoIsInTheWay(ctx, server, mcp, alex);
			tellsWhoDied(ctx, server, mcp, alex);
			alex.leaves(ctx, server);
			expectEvent(ctx, mcp, "player_left name=Alex");
			if (mcp.call(ctx, "get_surroundings").contains("\nplayers")) throw new AssertionError("Alex has left the game");
		}
	}

	private static void listsOneWhoIsNear(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		expectPlayers(ctx, mcp, "- Alex pos=3," + FEET + ",0 dir=e dist=3 health=20/20", "near");
		server.runOnServer(_ -> alex.player().setHealth(7));
		ctx.waitFor(mc -> alex.seen(mc.level.players()).getHealth() == 7);
		expectPlayers(ctx, mcp, "- Alex pos=3," + FEET + ",0 dir=e dist=3 health=7/20", "hurt");
		server.runOnServer(_ -> alex.player().setHealth(20));
		ctx.waitFor(mc -> alex.seen(mc.level.players()).getHealth() == 20);
	}

	/** First in a chunk that the client has no more, then so far away that the server tells only the direction, then sneaking, which hides them. */
	private static void listsOneWhoIsFar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		BlockPos far = new BlockPos(0, FEET, -300);
		alex.goes(server, far);
		waitForWaypoint(ctx, alex, "ChunkWaypoint");
		BlockPos middle = ChunkPos.containing(far).getMiddleBlockPosition(0);
		expectPlayers(ctx, mcp, "- Alex near=" + middle.getX() + "," + middle.getZ() + " dir=n dist=" + Math.round(Math.hypot(middle.getX() - 0.5, middle.getZ() - 0.5)), "far away");

		alex.goes(server, new BlockPos(-1000, FEET, 0));
		waitForWaypoint(ctx, alex, "AzimuthWaypoint");
		expectPlayers(ctx, mcp, "- Alex dir=w far=true", "very far away");

		server.runOnServer(_ -> alex.player().setShiftKeyDown(true));
		waitForWaypoint(ctx, alex, null);
		expectPlayers(ctx, mcp, "- Alex where=unknown", "sneaking far away");
		server.runOnServer(_ -> alex.player().setShiftKeyDown(false));
	}

	private static void namesWhoIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		alex.goes(server, FLOOR);
		ctx.waitFor(mc -> alex.seen(mc.level.players()) != null && alex.seen(mc.level.players()).blockPosition().equals(FLOOR));
		carry(ctx, server, 0, List.of("dirt 3"));
		var args = target(FLOOR);
		args.addProperty("block", "dirt");
		check("ERR NOT_PLACED | Alex at " + FLOOR_TEXT + " is in the way of dirt at " + FLOOR_TEXT
			+ " | hint=call place_block again; when that fails too, pick another place", mcp.call(ctx, "place_block", args), "where Alex stands");
	}

	private static void tellsWhoDied(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Friend alex) {
		server.runOnServer(s -> alex.player().hurtServer(s.overworld(), s.overworld().damageSources().lava(), 100));
		ctx.waitFor(mc -> !(alex.seen(mc.level.players()) instanceof Player there) || there.isDeadOrDying());
		expectEvent(ctx, mcp, "player_died name=Alex of=lava");
	}

	/** That the next reply has just this event, and the one after it none. */
	private static void expectEvent(ClientGameTestContext ctx, McpTestClient mcp, String line) {
		String reply = mcp.call(ctx, "get_status");
		if (!reply.endsWith("\nevents\n- " + line)) throw new AssertionError("expected the event <" + line + "> but was <" + reply + ">");
		reply = mcp.call(ctx, "get_status");
		if (reply.contains("\nevents")) throw new AssertionError("the event <" + line + "> should come once, but was <" + reply + ">");
	}

	private static void waitForWaypoint(ClientGameTestContext ctx, Friend friend, String kind) {
		ctx.waitFor(mc -> {
			AtomicReference<TrackedWaypoint> found = new AtomicReference<>();
			mc.player.connection.getWaypointManager().forEachWaypoint(mc.player, one -> {
				if (one.id().left().filter(friend.player().getUUID()::equals).isPresent()) found.set(one);
			});
			return found.get() == null ? kind == null : found.get().getClass().getSimpleName().equals(kind);
		});
	}

	/** That the list has just this line. */
	private static void expectPlayers(ClientGameTestContext ctx, McpTestClient mcp, String line, String when) {
		String reply = mcp.call(ctx, "get_surroundings");
		if (!reply.contains("\nplayers\n" + line + "\nmobs ")) throw new AssertionError("get_surroundings with a friend " + when + ": expected <" + line + "> but was <" + reply + ">");
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
