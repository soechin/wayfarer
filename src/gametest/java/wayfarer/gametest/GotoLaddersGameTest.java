package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkInside;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} up and down what is climbed, between the floor and an upper one that begins in front of the player, with a hole in it. No fall in here may hurt the
 * player, and they do not heal.
 */
public class GotoLaddersGameTest implements FabricClientGameTest {
	private static final BlockPos FOOT = START.south();
	/** How many blocks of a ladder lead up through the hole. */
	private static final int RUNGS = 6;
	private static final BlockPos TOP_RUNG = FOOT.above(RUNGS - 1);
	private static final BlockPos UPSTAIRS = new BlockPos(0, FEET + RUNGS, 4);
	/** So high that a fall from there hurts. */
	private static final int HIGH = FEET + 4;
	/** Derived: without holding on, the player slides down 6 blocks in that time. */
	private static final int SETTLE_TICKS = 40;
	private static final String LADDER = "ladder[facing=north]";
	private static final String TRAPDOOR = "oak_trapdoor[facing=north,open=true]";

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
			server.runCommand("gamerule natural_health_regeneration false");
			climbsALadder(ctx, server, mcp);
			climbsThroughATrapdoor(ctx, server, mcp);
			climbsVines(ctx, server, mcp);
			climbsScaffolding(ctx, server, mcp);
			getsOffInTheMiddle(ctx, server, mcp);
			climbsNoLadderWithAGap(ctx, server, mcp);
			getsOutOfWater(ctx, server, mcp);
			holdsOnWhenPaused(ctx, server, mcp);
			letsGoForTheKeyboard(ctx, mcp);
			holdsOnWhenPausedAboveTheLadder(ctx, server, mcp);
			getsDownFromTheUpperEdge(ctx, server, mcp);
			getsOffForWhatDoesNotClimb(ctx, server, mcp);
			climbsToWhatIsOutOfReach(ctx, server, mcp);
			tellsWhoeverHangsWithNoWayOff(ctx, server, mcp);
			getsOutOfAnArmOfScaffolding(ctx, server, mcp);
			getsDownWithAWaterBucket(ctx, server, mcp);
			givesTheKeyboardBackOnALadder(ctx, server, mcp);
		}
	}

	private static void climbsALadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		upAndDown(ctx, mcp, UPSTAIRS, "a ladder");
		place(ctx, server, FOOT, "air");
		upAndDown(ctx, mcp, UPSTAIRS, "a ladder that begins a block above the floor");
	}

	/** One that is closed is for {@link GotoTrapdoorsGameTest}. The ladder faces the same way, or nobody could climb on in it. */
	private static void climbsThroughATrapdoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		place(ctx, server, TOP_RUNG, TRAPDOOR);
		upAndDown(ctx, mcp, UPSTAIRS, "a ladder with an open trapdoor above it");
		place(ctx, server, TOP_RUNG, TRAPDOOR.replace("north", "east"));
		refuses(ctx, mcp, "up to an open trapdoor on another side");
	}

	private static void climbsVines(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, "vine[south=true]");
		upAndDown(ctx, mcp, UPSTAIRS, "vines on a wall");
		clear(ctx, server);
		BlockPos ledge = new BlockPos(0, FEET + 4, 2);
		place(ctx, server, ledge.below(), "stone");
		for (int i = 0; i < 4; i++) placeAsGenerated(ctx, server, FOOT.above(i), "twisting_vines_plant");
		placeAsGenerated(ctx, server, FOOT.above(4), "twisting_vines[age=25]");
		upAndDown(ctx, mcp, ledge, "vines without a wall behind them");
	}

	/** On top of it the player stands. */
	private static void climbsScaffolding(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		clear(ctx, server);
		for (int i = 0; i < RUNGS; i++) place(ctx, server, FOOT.above(i), "scaffolding[distance=0]");
		upAndDown(ctx, mcp, FOOT.above(RUNGS), "scaffolding");
		// Vanilla: whoever crosses only the top does not get into it.
		place(ctx, server, FOOT.above(RUNGS - 1).south(), "scaffolding[distance=1,bottom=true]");
		upAndDown(ctx, mcp, FOOT.above(RUNGS).south(), "scaffolding with some beside it that nothing is under");
	}

	/** Under a ceiling, so that they fit there only with the feet right above the ledge. */
	private static void getsOffInTheMiddle(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		BlockPos ledge = new BlockPos(1, FEET + 3, 1);
		place(ctx, server, ledge.below(), "stone");
		place(ctx, server, ledge.above(2), "stone");
		upAndDown(ctx, mcp, ledge, "a ladder to a ledge in the middle of it");
		goes(ctx, mcp, ledge, "up to the ledge again");
		goes(ctx, mcp, UPSTAIRS, "on from the ledge");
		goes(ctx, mcp, ledge, "down to the ledge");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** Down across it the player only falls onto the next rung. */
	private static void climbsNoLadderWithAGap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		place(ctx, server, FOOT.above(2), "air");
		refuses(ctx, mcp, "up a ladder with a gap");
		teleport(ctx, server, UPSTAIRS.getX(), UPSTAIRS.getY(), UPSTAIRS.getZ());
		goes(ctx, mcp, START, "down a ladder with a gap");
	}

	/** Out of a well, two blocks deep, up the ladder on its wall. */
	private static void getsOutOfWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		teleport(ctx, server, 0, FEET, -2);
		for (BlockPos wall : List.of(FOOT.north(), FOOT.east(), FOOT.west())) {
			for (int i = 0; i < 3; i++) place(ctx, server, wall.above(i), "stone");
		}
		for (int i = 0; i < 2; i++) place(ctx, server, FOOT.above(i), LADDER.replace("]", ",waterlogged=true]"));
		server.runCommand("tp @a " + (FOOT.getX() + 0.5) + " " + FEET + " " + (FOOT.getZ() + 0.4));
		ctx.waitFor(mc -> mc.player.isInWater());
		goes(ctx, mcp, UPSTAIRS, "out of water up a ladder");
	}

	/** Also after the user has let the AI go on, while that thinks. */
	private static void holdsOnWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		var going = mcp.send("goto", target(UPSTAIRS));
		ctx.waitFor(mc -> mc.player.getY() > HIGH);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | the user paused you; stopped at " + FOOT.getX() + "," + HIGH + "," + FOOT.getZ(), mcp.await(ctx, "goto", going), "when paused on a ladder");
		staysThere(ctx, "while paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		staysThere(ctx, "while the AI thinks");
		mcp.call(ctx, "get_status");
		staysThere(ctx, "after a look");
		goes(ctx, mcp, UPSTAIRS, "on from the middle of a ladder");
		going = mcp.send("goto", target(START));
		ctx.waitFor(mc -> mc.player.getY() < HIGH + 1);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		mcp.await(ctx, "goto", going);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		staysThere(ctx, "on the way down");
		goes(ctx, mcp, START, "down from the middle of a ladder");
	}

	private static void staysThere(ClientGameTestContext ctx, String when) {
		// A push can go on for a moment.
		ctx.waitTicks(2);
		double before = ctx.computeOnClient(mc -> mc.player.getY());
		ctx.waitTicks(SETTLE_TICKS);
		double now = ctx.computeOnClient(mc -> mc.player.getY());
		if (now != before || now < HIGH - 1) throw new AssertionError(when + ": the player should hold on at " + before + ", but is at " + now);
	}

	/** Whoever has pressed a key plays by hand from then on, for as long as the AI is paused. */
	private static void letsGoForTheKeyboard(ClientGameTestContext ctx, McpTestClient mcp) {
		var going = mcp.send("goto", target(UPSTAIRS));
		ctx.waitFor(mc -> mc.player.getY() > HIGH);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		mcp.await(ctx, "goto", going);
		ctx.getInput().holdKeyFor(options -> options.keyUp, 2);
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getBlockY() == FEET);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		unhurt(ctx, "after the user has let go of the ladder");
	}

	/** While they still stand on the upper edge of a ladder that ends above a hole, and then slide onto it. */
	private static void holdsOnWhenPausedAboveTheLadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		for (int i = -1; i < 2; i++) place(ctx, server, FOOT.above(i), "air");
		BlockPos ledge = new BlockPos(1, FEET + 3, 1);
		place(ctx, server, ledge.below(), "stone");
		teleport(ctx, server, UPSTAIRS.getX(), UPSTAIRS.getY(), UPSTAIRS.getZ());
		var going = mcp.send("goto", target(ledge));
		// Derived: they slow down before the hole, and from here they slide off its edge within the next ticks.
		ctx.waitFor(mc -> mc.player.getZ() < 1.9);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED", mcp.await(ctx, "goto", going), "when paused above a ladder");
		ctx.waitFor(mc -> mc.player.onClimbable());
		staysThere(ctx, "after sliding onto the ladder");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		goes(ctx, mcp, ledge, "on from the highest rung");
		place(ctx, server, FOOT.below(), "stone");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** The edge of a ladder that ends in the middle of a wall holds the player up, but leads nowhere except down the ladder. */
	private static void getsDownFromTheUpperEdge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		clear(ctx, server);
		int rungs = RUNGS - 2;
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + RUNGS - 1) + " 2 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(3, FEET + RUNGS - 1, 2)).is(Blocks.STONE));
		for (int i = 0; i < rungs; i++) place(ctx, server, FOOT.above(i), LADDER);
		for (String tool : List.of("goto", "make_path")) {
			server.runCommand("tp @a " + (FOOT.getX() + 0.5) + " " + (FEET + rungs) + " " + (FOOT.getZ() + 0.7));
			ctx.waitFor(mc -> mc.player.onGround() && mc.player.getBlockY() == FEET + rungs);
			String when = "by " + tool + " from the upper edge of a ladder";
			checkStart("OK pos=" + text(START), mcp.call(ctx, tool, target(START)), when);
			unhurt(ctx, when);
		}
	}

	/** They hang below the upper floor, over a drop that would hurt. */
	private static void getsOffForWhatDoesNotClimb(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		carry(ctx, server, 0, List.of("stone_pickaxe", "dirt 9"));
		mcp.call(ctx, "get_status");
		for (int gone : new int[] {0, 4}) {
			for (int i = 0; i < gone; i++) place(ctx, server, FOOT.above(i), "air");
			BlockPos end = gone == 0 ? new BlockPos(0, FEET, -2) : UPSTAIRS;
			server.runCommand("tp @a " + (FOOT.getX() + 0.5) + " " + (HIGH + 0.2) + " " + (FOOT.getZ() + 0.4));
			ctx.waitFor(mc -> mc.player.onClimbable() && mc.player.isShiftKeyDown());
			String when = "a road from a ladder that ends " + gone + " blocks above the floor";
			checkStart("OK pos=" + text(end), mcp.call(ctx, "make_path", target(end)), when);
			unhurt(ctx, when);
		}
		teleport(ctx, server, 0, FEET, 0);
	}

	/** The tools that walk to where they reach something climb as well. */
	private static void climbsToWhatIsOutOfReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		place(ctx, server, UPSTAIRS, "lever[face=floor]");
		String reply = mcp.call(ctx, "switch_block", target(UPSTAIRS));
		checkStart("OK", reply, "to a lever upstairs");
		if (ctx.computeOnClient(mc -> mc.player.getBlockY()) != UPSTAIRS.getY()) throw new AssertionError("the player should be upstairs, but: " + reply);
		unhurt(ctx, "after climbing to a lever");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** Below a closed trapdoor that {@code goto} does not open, because of the torch on it, and above a hole in the floor. What the hint names works from there. */
	private static void tellsWhoeverHangsWithNoWayOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		for (int i = -1; i < 3; i++) place(ctx, server, FOOT.above(i), "air");
		place(ctx, server, TOP_RUNG, TRAPDOOR.replace("open=true", "open=false,half=top"));
		place(ctx, server, TOP_RUNG.above(), "torch");
		// With something in hand, one who sneaks would use that on the trapdoor.
		carry(ctx, server, 0, List.of("stone_pickaxe", "ladder 1"));
		mcp.call(ctx, "get_status");
		BlockPos hangs = FOOT.above(3);
		server.runCommand("tp @a " + (FOOT.getX() + 0.5) + " " + (hangs.getY() + 0.1) + " " + (FOOT.getZ() + 0.4));
		ctx.waitFor(mc -> mc.player.onClimbable() && mc.player.isShiftKeyDown());
		String expected = "ERR NO_PATH | you hang on ladder at " + text(hangs) + ", and no way was found from there to a place to stand";
		String hint = " | hint=call get_surroundings";
		checkStart(expected + "; oak_trapdoor at " + text(TOP_RUNG) + " stays closed, because torch at " + text(TOP_RUNG.above())
			+ " would come off or down with it; switch_block opens it all the same" + hint, mcp.call(ctx, "goto", target(UPSTAIRS)), "on a ladder with no way off it");
		checkStart(expected + hint, mcp.call(ctx, "make_path", target(UPSTAIRS)), "make_path from there");
		JsonObject ladder = target(hangs.below());
		ladder.addProperty("block", "ladder");
		checkStart("OK", mcp.call(ctx, "place_block", ladder), "another ladder below");
		ctx.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		ctx.waitFor(mc -> mc.player.getMainHandItem().is(Items.STONE_PICKAXE));
		JsonObject trapdoor = target(TOP_RUNG);
		trapdoor.addProperty("state", "open");
		checkStart("OK", mcp.call(ctx, "switch_block", trapdoor), "the trapdoor above");
		goes(ctx, mcp, UPSTAIRS, "through the trapdoor that is open now");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** Whoever sneaks at the end of an arm, as to place a block, sinks into it, and its bottom holds them up. */
	private static void getsOutOfAnArmOfScaffolding(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FOOT.below(), "stone");
		for (String tool : List.of("goto", "make_path")) {
			teleport(ctx, server, 0, FEET, 0);
			clear(ctx, server);
			for (int i = 0; i < 3; i++) place(ctx, server, FOOT.above(i), "scaffolding[distance=0]");
			for (int i = 1; i < 3; i++) place(ctx, server, FOOT.above(2).south(i), "scaffolding[distance=" + i + ",bottom=true]");
			BlockPos end = FOOT.above(3).south(2);
			teleport(ctx, server, end.getX(), end.getY(), end.getZ());
			ctx.getInput().holdKeyFor(options -> options.keyShift, 10);
			ctx.waitFor(mc -> mc.player.onGround() && mc.player.getBlockY() == end.getY() - 1);
			checkStart("OK pos=" + text(START), mcp.call(ctx, tool, target(START)), "by " + tool + " out of an arm of scaffolding");
			unhurt(ctx, "after " + tool + " out of an arm of scaffolding");
		}
	}

	/** The water is for a fall, and whoever climbs does not fall. */
	private static void getsDownWithAWaterBucket(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		carry(ctx, server, 0, List.of("water_bucket"));
		mcp.call(ctx, "get_status");
		upAndDown(ctx, mcp, UPSTAIRS, "a ladder with a water bucket");
		clear(ctx, server);
		for (int i = 0; i < RUNGS; i++) place(ctx, server, FOOT.above(i), "scaffolding[distance=0]");
		upAndDown(ctx, mcp, FOOT.above(RUNGS), "scaffolding with a water bucket");
	}

	/** Also when the call ends in the middle of the way down and they still carry the bucket. */
	private static void givesTheKeyboardBackOnALadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		house(ctx, server, LADDER);
		teleport(ctx, server, UPSTAIRS.getX(), UPSTAIRS.getY(), UPSTAIRS.getZ());
		mcp.send("goto", target(START));
		ctx.waitFor(mc -> mc.player.onClimbable() && mc.player.getY() < HIGH + 1);
		mcp.cancelLast();
		staysThere(ctx, "after a cancelled call");
		// Or they would hold on again as soon as the key is up.
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.getInput().holdKeyFor(options -> options.keyDown, 2);
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getBlockY() == FEET);
		double before = ctx.computeOnClient(mc -> mc.player.getZ());
		ctx.getInput().holdKeyFor(options -> options.keyDown, 10);
		double walked = Math.abs(ctx.computeOnClient(mc -> mc.player.getZ()) - before);
		if (walked < 1 || ctx.computeOnClient(mc -> mc.player.isShiftKeyDown())) {
			throw new AssertionError("the keyboard should move the player after a cancelled call, but they walked " + walked);
		}
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		teleport(ctx, server, 0, FEET, 0);
	}

	private static void upAndDown(ClientGameTestContext ctx, McpTestClient mcp, BlockPos end, String on) {
		goes(ctx, mcp, end, "up " + on);
		goes(ctx, mcp, START, "down " + on);
	}

	private static void goes(ClientGameTestContext ctx, McpTestClient mcp, BlockPos end, String when) {
		check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), when);
		checkInside(ctx, end.getX(), end.getY(), end.getZ(), when);
		unhurt(ctx, when);
	}

	private static void unhurt(ClientGameTestContext ctx, String when) {
		if (ctx.computeOnClient(mc -> mc.player.getHealth() < mc.player.getMaxHealth())) throw new AssertionError(when + ": the player should not have fallen");
	}

	/** From the floor, where the player stays. */
	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		checkStart("ERR NO_PATH | no walking route to " + text(UPSTAIRS), mcp.call(ctx, "goto", target(UPSTAIRS)), when);
		if (ctx.computeOnClient(mc -> mc.player.getBlockY()) != FEET) throw new AssertionError("goto " + when + ": the player should stay below");
	}

	/** A wall behind the ladder, or what else is climbed, and an upper floor, both with the hole that it leads through. */
	private static void house(ClientGameTestContext ctx, TestServerContext server, String climbed) {
		// Where nothing of the last house is.
		teleport(ctx, server, -2, FEET, -2);
		clear(ctx, server);
		teleport(ctx, server, 0, FEET, 0);
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + RUNGS - 1) + " 2 stone");
		server.runCommand("fill -3 " + (FEET + RUNGS - 1) + " 1 3 " + (FEET + RUNGS - 1) + " 6 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(3, FEET + RUNGS - 1, 6)).is(Blocks.STONE));
		for (int i = RUNGS - 1; i >= 0; i--) place(ctx, server, FOOT.above(i), climbed);
	}
}
