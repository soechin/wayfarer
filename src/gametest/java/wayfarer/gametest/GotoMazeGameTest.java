package wayfarer.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

import static wayfarer.gametest.GotoDriver.target;

/**
 * {@code goto} through a maze of five floors full of false shortcuts and things that hurt, drawn in {@code maze.txt}.
 * Each leg between two named places is one situation; the player has to arrive unhurt and get the keyboard back. A leg
 * that fails does not stop the others, so one run shows everything that goes wrong.
 */
public class GotoMazeGameTest implements FabricClientGameTest {
	/** High above any terrain, so only the blocks of the maze matter. */
	private static final Pos CORNER = new Pos(0, 250, 0);
	/** Longer than the server takes to notice that the player touched something. */
	private static final int SETTLE_TICKS = 10;

	/** A walk from one named place to another, and what is special about the way. */
	private record Leg(String from, String to, String way) {
		@Override
		public String toString() {
			return from + " to " + to + ", " + way;
		}
	}

	/** Mostly in walking order, so that a leg starts where the last one came to rest, not in the middle of a block. */
	private static final List<Leg> LEGS = List.of(
		new Leg("0A", "0B", "a labyrinth past a door, a fence, a chest, brittle ice and a gap one block high"),
		new Leg("0C", "0D", "a winding causeway over lava, past a gap, magma and water"),
		new Leg("0D", "1A", "stairs"),
		new Leg("1A", "1N", "a hedge spiral that starts by leading away"),
		new Leg("1A", "1C", "a hairpin around fire"),
		new Leg("1C", "1D", "a hairpin around soul fire"),
		new Leg("1D", "1E", "a hairpin around cactus"),
		new Leg("1E", "1F", "a hairpin around a campfire"),
		new Leg("1F", "1G", "a hairpin around sweet berries"),
		new Leg("1G", "1H", "a hairpin around a wither rose"),
		new Leg("1C", "1M", "a stop in a corner"),
		new Leg("1M", "1D", "a start from where it stopped, past soul fire beside the way"),
		new Leg("1H", "1I", "grass, torches, rails, vines and other things to walk through"),
		new Leg("1I", "1J", "a minefield"),
		new Leg("1K", "2A", "stairs right after a corner"),
		new Leg("2A", "2D", "drops of 3, 2 and 1 with fire straight ahead"),
		new Leg("2D", "2E", "a drop of 3 onto slime"),
		new Leg("2E", "2N", "up onto slime, along it and down again"),
		new Leg("2N", "2F", "steps up with fire straight ahead"),
		new Leg("2F", "2G", "a ridge with corners, steps and drops, open on both sides"),
		new Leg("2G", "3A", "stairs under a cobweb, with a turn at the top"),
		new Leg("3A", "3B", "a long run on blue ice into a corner"),
		new Leg("3B", "3C", "a turn on every block of ice"),
		new Leg("3C", "3D", "a turn on every block of blue ice"),
		new Leg("3D", "3E", "a step down onto ice with fire straight ahead"),
		new Leg("3E", "3F", "a stop after a long run on blue ice"),
		new Leg("3F", "3G", "hairpins around fire on ice"),
		new Leg("3G", "3H", "a bridge"),
		new Leg("3H", "0I", "a well with a ledge for every drop"),
		new Leg("0I", "0J", "a low ceiling, past a step it leaves no room to climb"),
		new Leg("0J", "2H", "a spiral staircase to the place straight above"),
		new Leg("2H", "0A", "the whole way back to the start"),
		new Leg("2E", "2A", "to the same floor by way of the roof and the cellar"),
		new Leg("3R", "3P", "into a pit"),
		new Leg("4A", "4T", "a street of dirt paths and grass"),
		new Leg("4T", "4L", "slabs half a block up and down, with a turn and fire straight ahead"),
		new Leg("4L", "4O", "a stop half a block down before fire"),
		new Leg("4O", "4C", "straight over a hill of stairs to a stop before fire"),
		new Leg("4C", "4E", "winding stairs up and down"),
		new Leg("4E", "4F", "carpet, snow and a closed trapdoor"),
		new Leg("4F", "4Y", "up into a field of wheat"),
		new Leg("4Y", "4S", "soul sand"),
		new Leg("4S", "4G", "onto stairs from the side and from behind"),
		new Leg("4G", "4H", "stairs at an outer and an inner corner"),
		new Leg("4H", "4A", "the whole way back through the village"));

	/** A target that can be seen but not reached; the nearest place that can is {@code west} blocks west of it. */
	private record NoWay(Leg leg, int west) {
	}

	private static final List<NoWay> NO_WAY = List.of(
		new NoWay(new Leg("3P", "3R", "out of a pit two blocks deep"), 2),
		new NoWay(new Leg("0C", "0N", "an island in the lava"), 3));

	private final Maze maze = new Maze(CORNER);
	private final List<String> problems = new ArrayList<>();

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
			// Where nobody may change blocks the fires stay, so that the hairpins around them are some.
			server.runCommand("gamemode adventure @a");
			// Wither roses do nothing on peaceful, and healing would hide that the player was hurt.
			server.runCommand("difficulty easy");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule natural_health_regeneration false");
			// Ice near fire would melt, and berries and fire would spread.
			server.runCommand("gamerule random_tick_speed 0");
			server.runOnServer(this::build);

			for (Leg leg : LEGS) walk(ctx, server, mcp, leg, "OK pos=" + text(maze.place(leg.to)));
			for (NoWay no : NO_WAY) {
				Pos to = maze.place(no.leg.to);
				walk(ctx, server, mcp, no.leg, "ERR NO_PATH | no walking route to " + text(to) + ": you cannot walk out of the area you are in"
					+ "; the nearest place you can reach is " + text(to.offset(-no.west, 0, 0)) + " | hint=call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks");
			}
			findsAnotherWayWhenAWallAppears(ctx, server, mcp);
			walksOverStairsWithoutAJump(ctx, server, mcp);
			findsThePlaceNearby(ctx, server, mcp);
			if (trampled(server)) problems.add("the field of wheat was trampled");
			if (firesPutOut(server)) problems.add("a fire was put out");
		}
		if (!problems.isEmpty()) throw new AssertionError(problems.size() + " problems in the maze:\n" + String.join("\n", problems));
	}

	/** Places every block without telling its neighbors: lava stays where it is drawn, and a cactus may touch a wall. */
	private void build(MinecraftServer server) {
		for (Maze.Block b : maze.blocks()) {
			server.overworld().setBlock(new BlockPos(b.pos().x(), b.pos().y(), b.pos().z()), state(b.state()),
				Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
		}
	}

	private static BlockState state(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (CommandSyntaxException e) {
			throw new AssertionError("no such block: " + text, e);
		}
	}

	/** Walks a leg and answers whether the player jumped on the way. */
	private boolean walk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Leg leg, String expected) {
		Pos from = maze.place(leg.from);
		Pos to = maze.place(leg.to);
		if (!standsAt(ctx, from)) GotoDriver.teleport(ctx, server, from.x(), from.y(), from.z());
		harm(server);

		var reply = mcp.send("goto", target(to.x(), to.y(), to.z()));
		String harm = null;
		boolean jumped = false;
		while (!reply.isDone()) {
			ctx.waitTick();
			jumped |= ctx.computeOnClient(mc -> mc.player.input.keyPresses.jump());
			String now = harm(server);
			if (harm == null) harm = now;
		}
		String answer = mcp.await(ctx, "goto", reply);
		ctx.waitTicks(SETTLE_TICKS);
		if (harm == null) harm = harm(server);

		expect(leg, expected, answer);
		if (harm != null) problems.add(leg + ": hurt at " + harm);
		boolean stayed = GotoDriver.standsInside(ctx, to.x(), to.y(), to.z());
		if (answer.startsWith("OK") && !stayed) problems.add(leg + ": did not stay with the whole body in the target");
		GotoDriver.checkKeyboard(ctx, leg.toString());
		return jumped;
	}

	private void walksOverStairsWithoutAJump(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		Leg leg = new Leg("4C", "4O", "back over the hill of stairs");
		// With auto-jump on, vanilla would jump there by itself.
		ctx.runOnClient(mc -> mc.options.autoJump().set(true));
		if (walk(ctx, server, mcp, leg, "OK pos=" + text(maze.place(leg.to)))) problems.add(leg + ": jumped");
		ctx.runOnClient(mc -> mc.options.autoJump().set(false));
	}

	/** The feet or the target are not exactly at a place to stand, but at the side of one or half a block off. */
	private void findsThePlaceNearby(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		Pos foot = maze.place("4A");
		Pos stairs = foot.offset(1, 0, 0);
		// So close to the side where they start that the feet are on the lower half.
		server.runCommand("tp @a " + (stairs.x() + 0.1) + " " + (stairs.y() + 0.5) + " " + (stairs.z() + 0.5));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == stairs.y() + 0.5);
		expect(new Leg("4A", "4A", "from the lower half of stairs"), "OK pos=" + text(foot),
			mcp.call(ctx, "goto", target(foot.x(), foot.y(), foot.z())));
		expect(new Leg("4A", "4A", "to the block of the stairs"), "OK pos=" + text(stairs.up(1)),
			mcp.call(ctx, "goto", target(stairs.x(), stairs.y(), stairs.z())));
		Pos path = maze.place("4T");
		expect(new Leg("4A", "4T", "to the block above a dirt path"), "OK pos=" + text(path),
			mcp.call(ctx, "goto", target(path.x(), path.y() + 1, path.z())));
	}

	private boolean firesPutOut(TestServerContext server) {
		return server.computeOnServer(s -> maze.blocks().stream().filter(b -> state(b.state()).getBlock() instanceof BaseFireBlock)
			.anyMatch(b -> s.overworld().isEmptyBlock(new BlockPos(b.pos().x(), b.pos().y(), b.pos().z()))));
	}

	private boolean trampled(TestServerContext server) {
		return server.computeOnServer(s -> maze.blocks().stream().filter(b -> b.state().startsWith("farmland"))
			.anyMatch(b -> !s.overworld().getBlockState(new BlockPos(b.pos().x(), b.pos().y(), b.pos().z())).is(Blocks.FARMLAND)));
	}

	/** The direct way gets blocked during the walk; asking again leads around by the other way. */
	private void findsAnotherWayWhenAWallAppears(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		Leg leg = new Leg("1J", "1K", "a wall that appears on the way");
		Pos from = maze.place(leg.from);
		Pos to = maze.place(leg.to);
		Pos wall = to.offset(-3, 0, 0);
		GotoDriver.teleport(ctx, server, from.x(), from.y(), from.z());
		var reply = mcp.send("goto", target(to.x(), to.y(), to.z()));
		ctx.waitFor(mc -> mc.player.getX() >= from.x() + 2);
		server.runCommand("fill " + wall.x() + " " + wall.y() + " " + wall.z() + " " + wall.x() + " " + (wall.y() + 2) + " " + wall.z()
			+ " stone_bricks");
		expect(leg, "ERR STUCK | the blocks on the way changed; stopped at " + text(wall.offset(-1, 0, 0))
			+ " | hint=call it again with the same target; when that fails too, pick another target", mcp.await(ctx, "goto", reply));
		expect(leg, "OK pos=" + text(to), mcp.call(ctx, "goto", target(to.x(), to.y(), to.z())));
	}

	private void expect(Leg leg, String expected, String actual) {
		if (!actual.equals(expected)) problems.add(leg + ": expected <" + expected + "> but was <" + actual + ">");
	}

	/** Where the player is if something has hurt them, or null. Heals them, so that a mistake does not spoil the next leg. */
	private static String harm(TestServerContext server) {
		return server.computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			boolean unhurt = p.getHealth() == p.getMaxHealth() && !p.isOnFire() && p.getActiveEffects().isEmpty();
			if (unhurt) return null;
			p.setHealth(p.getMaxHealth());
			p.clearFire();
			p.removeAllEffects();
			return p.getBlockX() + "," + p.getBlockY() + "," + p.getBlockZ();
		});
	}

	private static boolean standsAt(ClientGameTestContext ctx, Pos p) {
		return ctx.computeOnClient(mc -> mc.player.onGround() && mc.player.blockPosition().equals(new BlockPos(p.x(), p.y(), p.z())));
	}

	private static String text(Pos p) {
		return p.x() + "," + p.y() + "," + p.z();
	}
}
