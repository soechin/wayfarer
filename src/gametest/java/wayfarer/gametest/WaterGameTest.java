package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PotentSulfurBlock;
import net.minecraft.world.level.block.state.properties.PotentSulfurState;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkInside;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/**
 * The player in water, on a block of stone high in the air: they stay at the surface while the AI thinks, and {@code goto} and {@code make_path}
 * get them out of a deep river from the north to the south edge of the block, out of bubble columns, around a geyser, out of a stream and out of a waterfall.
 */
public class WaterGameTest implements FabricClientGameTest {
	private static final int HALF = 12;
	private static final int DEPTH = 9;
	/** Deep enough for a player who sinks to have the head under water. */
	private static final int BOTTOM = Y - 7;
	private static final int RIVER_HALF_WIDTH = 5;
	private static final BlockPos EAST_BANK = new BlockPos(9, FEET, 0);
	private static final BlockPos WEST_BANK = new BlockPos(-9, FEET, 0);
	/** Whoever sinks has the head under water after a second. */
	private static final int THINKS = 100;
	/** Water runs 1 block in 5 ticks (vanilla: {@code WaterFluid.getTickDelay}), and at most 7 blocks far on level ground, and then down 4. */
	private static final int RUNS = 80;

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
			river(ctx, server);
			staysAtTheSurface(ctx, server, mcp);
			leavesTheKeyboardToThePlayer(ctx, server, mcp);
			swimsToTheShoreOnTheSideOfTheTarget(ctx, server, mcp);
			swimsToTheShoreInCreativeMode(ctx, server, mcp);
			makesAPathFromTheBottom(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			getsOutOfABubbleColumn(ctx, server, mcp);
			getsOutAtTheTopOfAWaterElevator(ctx, server, mcp);
			swimsAroundAGeyser(ctx, server, mcp);
			saysHowToMakeAShore(ctx, server, mcp);
			findsNoWayOutUnderIce(ctx, server, mcp);
			swimsAgainstAStream(ctx, server, mcp);
			getsAwayFromTheFootOfAWaterfall(ctx, server, mcp);
			walksOutOfAFloodedTunnel(ctx, server, mcp);
		}
	}

	private static void staysAtTheSurface(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		into(ctx, server, 0, Y, 0);
		mcp.call(ctx, "get_status");
		ctx.waitTicks(THINKS);
		checkAfloat(ctx, "while the AI thinks");
		carry(ctx, server, 0, List.of("golden_apple"));
		JsonObject apple = new JsonObject();
		apple.addProperty("item", "golden_apple");
		checkStart("OK ate=golden_apple", mcp.call(ctx, "eat", apple), "while swimming");
		checkAfloat(ctx, "after eating");
	}

	/** Whoever sits there can dive, and nothing swims for them while the AI is paused. */
	private static void leavesTheKeyboardToThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		into(ctx, server, 0, Y, 0);
		mcp.call(ctx, "get_status");
		ctx.getInput().holdKey(options -> options.keyShift);
		ctx.waitFor(mc -> mc.player.getY() < Y - 1);
		ctx.getInput().releaseKey(options -> options.keyShift);
		ctx.waitFor(mc -> mc.player.getY() > Y);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitFor(mc -> mc.player.getY() < Y - 1);
		checkKeyboard(ctx, "in water while paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitFor(mc -> mc.player.getY() > Y);
	}

	/** Also where the other shore is nearer. */
	private static void swimsToTheShoreOnTheSideOfTheTarget(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos bank : List.of(EAST_BANK, WEST_BANK)) {
			into(ctx, server, 3, Y, 0);
			arrives(ctx, mcp, "goto", bank, "from the river");
		}
		check("ERR NO_PATH | no walking route to " + text(EAST_BANK) + ": you cannot walk out of the area you are in; the nearest place you can reach is "
			+ text(new BlockPos(-RIVER_HALF_WIDTH - 1, FEET, 0)) + " | hint=call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks", mcp.call(ctx, "goto", target(EAST_BANK)), "over the river");
	}

	/**
	 * Who may fly takes off only when they press jump twice themselves, and not because the player has just pressed it to stay at the surface. The walks
	 * begin at different heights there: up and down takes 13 ticks (measured), and in 6 of them in a row a walk took off.
	 */
	private static void swimsToTheShoreInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.CREATIVE);
		for (int thinks : new int[] {40, 44, 48, 52}) {
			into(ctx, server, 0, Y, 0);
			ctx.waitTicks(thinks);
			arrives(ctx, mcp, "goto", EAST_BANK, "in creative mode, after " + thinks + " ticks in the water");
		}
		into(ctx, server, 3, Y, 0);
		mcp.call(ctx, "get_status");
		// The first can come while jump is pressed for them already.
		for (int press = 0; press < 3 && !flies(ctx); press++) {
			ctx.getInput().holdKeyFor(options -> options.keyJump, 2);
			ctx.waitTicks(2);
		}
		if (!flies(ctx)) throw new AssertionError("the player should take off from the water with the jump key");
		arrives(ctx, mcp, "goto", EAST_BANK, "flying above the river");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static boolean flies(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> mc.player.getAbilities().flying);
	}

	private static void makesAPathFromTheBottom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String tool : List.of("goto", "make_path")) {
			into(ctx, server, 0, BOTTOM, 0);
			arrives(ctx, mcp, tool, EAST_BANK, "from the bottom");
		}
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		into(ctx, server, -4, Y, 0);
		var walk = mcp.send("goto", target(EAST_BANK));
		ctx.waitFor(mc -> mc.player.getX() > 0);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | the user paused you; stopped at ", mcp.await(ctx, "goto", walk), "when paused in water");
		checkKeyboard(ctx, "after pausing in water");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
	}

	/** Magma pulls whoever is above it down, and soul sand carries them up and out of the water. One block wide and three, from the bottom, the middle and the top. */
	private static void getsOutOfABubbleColumn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String below : List.of("magma_block", "soul_sand")) {
			for (int side : new int[] {0, 1}) {
				server.runCommand("fill -" + side + " " + BOTTOM + " -" + side + " " + side + " " + BOTTOM + " " + side + " " + below);
				ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(side, Y, side)).is(Blocks.BUBBLE_COLUMN));
				for (int y : new int[] {BOTTOM + 1, Y - 3, Y}) {
					for (String tool : List.of("goto", "make_path")) {
						into(ctx, server, 0, y, 0);
						arrives(ctx, mcp, tool, EAST_BANK, "with " + tool + " from y=" + y + " above " + (2 * side + 1) + " blocks of " + below);
					}
				}
				river(ctx, server);
			}
		}
	}

	/** Between walls all the way up, so that there is no way out but at the top. */
	private static void getsOutAtTheTopOfAWaterElevator(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		solid(server);
		server.runCommand("fill 0 " + BOTTOM + " 0 0 " + Y + " 0 water");
		place(ctx, server, new BlockPos(0, BOTTOM, 0), "soul_sand");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, 0)).is(Blocks.BUBBLE_COLUMN));
		into(ctx, server, 0, BOTTOM + 1, 0);
		arrives(ctx, mcp, "goto", EAST_BANK, "up a water elevator");
		river(ctx, server);
	}

	/** Potent sulfur above lava throws up whoever is in the water above it, all the time. Above magma it does so now and then. */
	private static void swimsAroundAGeyser(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos sulfur = new BlockPos(3, Y - 3, 0);
		// Lava turns into obsidian in the water.
		server.runCommand("fill 2 " + (Y - 4) + " -1 4 " + (Y - 4) + " 1 stone");
		place(ctx, server, sulfur, "potent_sulfur");
		place(ctx, server, sulfur.below(), "lava");
		ctx.waitFor(mc -> mc.level.getBlockState(sulfur).getValue(PotentSulfurBlock.STATE) == PotentSulfurState.CONTINUOUS);
		for (String tool : List.of("goto", "make_path")) {
			into(ctx, server, 0, Y, 0);
			double highest = Y;
			var swims = mcp.send(tool, target(EAST_BANK));
			for (; !swims.isDone(); ctx.waitTick()) highest = Math.max(highest, ctx.computeOnClient(mc -> mc.player.getY()));
			String when = "with " + tool + " around a geyser";
			checkArrived(ctx, tool, EAST_BANK, mcp.await(ctx, tool, swims), when);
			if (highest > FEET + 1) throw new AssertionError(when + ": it threw the player up to y=" + highest);
		}
		river(ctx, server);
	}

	/** The edge is one block higher than a swimmer gets. */
	private static void saysHowToMakeAShore(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int edge = RIVER_HALF_WIDTH + 1;
		server.runCommand("fill " + edge + " " + FEET + " -" + HALF + " " + edge + " " + FEET + " " + HALF + " stone");
		server.runCommand("fill -" + edge + " " + FEET + " -" + HALF + " -" + edge + " " + FEET + " " + HALF + " stone");
		server.runCommand("fill -" + edge + " " + FEET + " -" + HALF + " " + edge + " " + FEET + " -" + HALF + " stone");
		server.runCommand("fill -" + edge + " " + FEET + " " + HALF + " " + edge + " " + FEET + " " + HALF + " stone");
		carry(ctx, server, 0, List.of("iron_pickaxe", "stone"));
		for (String tool : List.of("goto", "make_path")) {
			into(ctx, server, 4, Y, 0);
			check("ERR NO_PATH | you are in water, and no shore was found that you can swim to | hint=break_block the edge down to the"
				+ " height of the water, or place_block a block into the water at the edge, then call it again",
				mcp.call(ctx, tool, target(EAST_BANK)), "with " + tool + " without a shore");
		}
		into(ctx, server, 4, Y, 0);
		checkStart("OK broke=stone", mcp.call(ctx, "break_block", target(edge, FEET, 0)), "breaking the edge");
		arrives(ctx, mcp, "goto", EAST_BANK, "over the edge that is broken");
		into(ctx, server, -4, Y, 0);
		JsonObject block = target(-RIVER_HALF_WIDTH, Y, 0);
		block.addProperty("block", "stone");
		checkStart("OK placed=stone", mcp.call(ctx, "place_block", block), "placing a block at the edge");
		arrives(ctx, mcp, "goto", new BlockPos(-edge, FEET + 1, 0), "over the block that is placed");
		river(ctx, server);
	}

	private static void findsNoWayOutUnderIce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -" + (RIVER_HALF_WIDTH - 1) + " " + Y + " -4 " + (RIVER_HALF_WIDTH - 1) + " " + Y + " 4 ice");
		into(ctx, server, 0, Y - 3, 0);
		checkStart("ERR NO_PATH | you are in water, and no shore was found", mcp.call(ctx, "goto", target(EAST_BANK)), "under ice");
	}

	private static void swimsAgainstAStream(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		solid(server);
		server.runCommand("fill -4 " + Y + " 0 3 " + Y + " 0 air");
		// Between walls, so that the only shore is at the spring.
		server.runCommand("fill -4 " + FEET + " -1 4 " + FEET + " 1 stone");
		server.runCommand("fill -4 " + FEET + " 0 3 " + FEET + " 0 air");
		place(ctx, server, new BlockPos(-4, Y, 0), "water");
		ctx.waitTicks(RUNS);
		into(ctx, server, 0, Y, 0);
		arrives(ctx, mcp, "goto", new BlockPos(-6, FEET, 0), "against a stream");
	}

	/** The water carries the player while the AI thinks: from the foot they get up into the middle of it, over the top and into the air beside it. */
	private static void getsAwayFromTheFootOfAWaterfall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		solid(server);
		int foot = Y - 4;
		server.runCommand("fill 1 " + foot + " -4 9 " + Y + " 4 air");
		server.runCommand("fill -1 " + Y + " 0 0 " + Y + " 0 air");
		place(ctx, server, new BlockPos(-1, Y, 0), "water");
		ctx.waitTicks(RUNS);
		for (String tool : List.of("goto", "make_path")) {
			for (int thinks : new int[] {0, 5, 10, 20, 40, 50, 60, 100}) {
				into(ctx, server, 1, foot, 0);
				ctx.waitTicks(thinks);
				arrives(ctx, mcp, tool, new BlockPos(9, foot, 4), "with " + tool + " from the foot of a waterfall, after " + thinks + " ticks there");
			}
			into(ctx, server, 0, Y, 0);
			arrives(ctx, mcp, tool, new BlockPos(9, foot, 4), "with " + tool + " from the stream above a waterfall");
		}
	}

	/** Two blocks high, with a spring in the wall at the end and dry where the stream ends. */
	private static void walksOutOfAFloodedTunnel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		solid(server);
		int floor = Y - 4;
		server.runCommand("fill -11 " + floor + " 0 11 " + (floor + 1) + " 0 air");
		place(ctx, server, new BlockPos(-11, floor, 0), "water");
		ctx.waitTicks(RUNS);
		for (int x : new int[] {-10, -5}) {
			into(ctx, server, x, floor, 0);
			arrives(ctx, mcp, "goto", new BlockPos(9, floor, 0), "out of a flooded tunnel");
		}
	}

	private static void solid(TestServerContext server) {
		server.runCommand("fill -" + HALF + " " + FEET + " -" + HALF + " " + HALF + " " + (FEET + 1) + " " + HALF + " air");
		server.runCommand("fill -" + HALF + " " + (Y - DEPTH) + " -" + HALF + " " + HALF + " " + Y + " " + HALF + " stone");
	}

	/** Still water between walls at the ends that hold it, and nothing on the banks. Nobody gets over the walls, or around them. */
	private static void river(ClientGameTestContext ctx, TestServerContext server) {
		solid(server);
		server.runCommand("fill -" + RIVER_HALF_WIDTH + " " + BOTTOM + " -" + (HALF - 1) + " " + RIVER_HALF_WIDTH + " " + Y + " " + (HALF - 1) + " water");
		for (int end : new int[] {-HALF, HALF}) {
			server.runCommand("fill -" + RIVER_HALF_WIDTH + " " + FEET + " " + end + " " + RIVER_HALF_WIDTH + " " + (FEET + 1) + " " + end + " stone");
		}
		ctx.waitFor(mc -> mc.level.isWaterAt(new BlockPos(0, Y, 0)) && mc.level.isEmptyBlock(new BlockPos(RIVER_HALF_WIDTH + 1, FEET, 0)));
	}

	/** Puts the player into the water with the feet in the middle of that block. */
	private static void into(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("tp @a " + (x + 0.5) + " " + (y + 0.1) + " " + (z + 0.5));
		BlockPos feet = new BlockPos(x, y, z);
		ctx.waitFor(mc -> mc.player.isInWater() && mc.player.blockPosition().equals(feet));
	}

	private static void arrives(ClientGameTestContext ctx, McpTestClient mcp, String tool, BlockPos end, String when) {
		checkArrived(ctx, tool, end, mcp.call(ctx, tool, target(end)), when);
	}

	private static void checkArrived(ClientGameTestContext ctx, String tool, BlockPos end, String reply, String when) {
		check("OK pos=" + text(end) + (tool.equals("make_path") ? MakePathGameTest.WAS_OPEN : ""), reply, when);
		checkInside(ctx, end.getX(), end.getY(), end.getZ(), when);
		checkKeyboard(ctx, when);
	}

	private static JsonObject target(BlockPos pos) {
		return GotoDriver.target(pos.getX(), pos.getY(), pos.getZ());
	}

	private static JsonObject target(int x, int y, int z) {
		return GotoDriver.target(x, y, z);
	}

	private static void checkAfloat(ClientGameTestContext ctx, String when) {
		boolean breathes = ctx.computeOnClient(mc -> mc.player.getAirSupply() == mc.player.getMaxAirSupply() && mc.player.getY() > Y);
		if (!breathes) throw new AssertionError(when + ": the player should be at the surface, but is at " + ctx.computeOnClient(mc -> mc.player.position()));
	}
}
