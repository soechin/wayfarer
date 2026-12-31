package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkInside;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code goto} through a closed trapdoor above a ladder that is so long that nobody reaches the trapdoor from the floor. No fall in here may hurt the player, and they
 * do not heal.
 */
public class GotoTrapdoorsGameTest implements FabricClientGameTest {
	private static final BlockPos FOOT = START.south();
	/** Higher than the hand reaches from the floor. */
	private static final int RUNGS = 9;
	private static final BlockPos HATCH = FOOT.above(RUNGS);
	private static final BlockPos UPSTAIRS = new BlockPos(0, HATCH.getY() + 1, 4);
	private static final BlockPos BESIDE = new BlockPos(2, HATCH.getY() + 1, 1);
	private static final String LADDER = "ladder[facing=north]";
	private static final String LOW = "oak_trapdoor[facing=north,half=bottom]";
	private static final String HIGH = "oak_trapdoor[facing=north,half=top]";
	private static final String HINT = " | hint=call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks";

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
			// With something in hand, one who sneaks would use that on the trapdoor.
			carry(ctx, server, 0, List.of("stone_pickaxe"));
			house(ctx, server);
			for (String trapdoor : List.of(LOW, HIGH)) {
				opensAndClosesIt(ctx, server, mcp, trapdoor);
				getsDownFromTopOfIt(ctx, server, mcp, trapdoor);
				walksOverIt(ctx, server, mcp, trapdoor);
			}
			leavesItOpenWhenPaused(ctx, server, mcp);
			climbsToWhatIsOutOfReach(ctx, server, mcp);
			endsOnIt(ctx, server, mcp);
			startsRightBelowIt(ctx, server, mcp);
			goesPastItOnALongLadder(ctx, server, mcp);
			saysWhyItStaysClosed(ctx, server, mcp);
		}
	}

	private static void opensAndClosesIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String trapdoor) {
		place(ctx, server, HATCH, trapdoor);
		goes(ctx, mcp, UPSTAIRS, "up through " + trapdoor);
		isClosed(server, "the trapdoor behind the player who went up");
		goes(ctx, mcp, START, "down through " + trapdoor);
		isClosed(server, "the trapdoor behind the player who went down");
	}

	private static void getsDownFromTopOfIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String trapdoor) {
		teleport(ctx, server, HATCH.getX(), HATCH.getY() + 1, HATCH.getZ());
		ctx.waitFor(mc -> mc.player.onGround());
		goes(ctx, mcp, START, "down from the top of " + trapdoor);
		isClosed(server, "the trapdoor on which the player stood");
	}

	/** For whoever crosses it, it is a floor. */
	private static void walksOverIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String trapdoor) {
		server.runCommand("fill -3 " + BESIDE.getY() + " 2 3 " + (BESIDE.getY() + 1) + " 2 stone");
		server.runCommand("fill -3 " + BESIDE.getY() + " 0 3 " + (BESIDE.getY() + 1) + " 0 stone");
		teleport(ctx, server, BESIDE.getX(), BESIDE.getY(), BESIDE.getZ());
		var going = mcp.send("goto", target(BESIDE.west(4)));
		ctx.waitFor(mc -> {
			if (mc.level.getBlockState(HATCH).getValue(BlockStateProperties.OPEN)) throw new AssertionError("nobody has to open " + trapdoor + " to walk over it");
			return mc.player.getX() < 0;
		});
		check("OK pos=" + text(BESIDE.west(4)), mcp.await(ctx, "goto", going), "over " + trapdoor);
		server.runCommand("fill -3 " + BESIDE.getY() + " 0 3 " + (BESIDE.getY() + 1) + " 2 air");
		teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	private static void leavesItOpenWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HATCH, LOW);
		var going = mcp.send("goto", target(UPSTAIRS));
		ctx.waitFor(mc -> mc.level.getBlockState(HATCH).getValue(BlockStateProperties.OPEN) && mc.player.getY() > HATCH.getY() - 1);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "goto", going);
		checkStart("ERR PAUSED | the user paused you; stopped at ", reply, "when paused in a trapdoor");
		if (!reply.contains("; left open: oak_trapdoor at " + text(HATCH))) throw new AssertionError("the reply should name the trapdoor, but: " + reply);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		goes(ctx, mcp, UPSTAIRS, "on from an open trapdoor");
		place(ctx, server, HATCH, LOW);
	}

	/** From upstairs. The tools that walk to where they reach something open it as well. */
	private static void climbsToWhatIsOutOfReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, START.east(2), "lever[face=floor]");
		checkStart("OK", mcp.call(ctx, "switch_block", target(START.east(2))), "to a lever below a trapdoor");
		isClosed(server, "the trapdoor on the way to a lever");
		unhurt(ctx, "after climbing to a lever");
		teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	private static void endsOnIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String trapdoor : List.of(LOW, HIGH)) {
			place(ctx, server, HATCH, trapdoor);
			goes(ctx, mcp, trapdoor.equals(LOW) ? HATCH : HATCH.above(), "onto " + trapdoor);
			isClosed(server, "the trapdoor under the player");
			teleport(ctx, server, START.getX(), START.getY(), START.getZ());
		}
	}

	/** From where only the upper half has room for the head: the player climbs down before they open it. */
	private static void startsRightBelowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HATCH, HIGH);
		BlockPos below = HATCH.below();
		server.runCommand("tp @a " + (below.getX() + 0.5) + " " + below.getY() + " " + (below.getZ() + 0.4) + " 0 0");
		ctx.waitFor(mc -> mc.player.blockPosition().equals(below));
		goes(ctx, mcp, UPSTAIRS, "from right below " + HIGH);
		isClosed(server, "the trapdoor right above the player");
		teleport(ctx, server, START.getX(), START.getY(), START.getZ());
	}

	/** The ladder goes on above it, so that it is in the middle of a long one, with a floor beside it. */
	private static void goesPastItOnALongLadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int top = HATCH.getY() + RUNGS;
		server.runCommand("fill 0 " + (HATCH.getY() + 1) + " 2 0 " + top + " 2 stone");
		for (int i = 1; i <= RUNGS; i++) place(ctx, server, HATCH.above(i), LADDER);
		BlockPos roof = new BlockPos(0, top + 1, 2);
		for (String trapdoor : List.of(LOW, HIGH)) {
			place(ctx, server, HATCH, trapdoor);
			goes(ctx, mcp, roof, "up past " + trapdoor);
			isClosed(server, "the trapdoor below the player on the ladder");
			goes(ctx, mcp, START, "down past " + trapdoor);
			isClosed(server, "the trapdoor above the player on the ladder");
			goes(ctx, mcp, BESIDE, "to the floor beside " + trapdoor);
			goes(ctx, mcp, roof, "on up from there with " + trapdoor);
			goes(ctx, mcp, BESIDE.west(4), "down to there with " + trapdoor);
			goes(ctx, mcp, START, "on down from there with " + trapdoor);
			isClosed(server, "the trapdoor after all ways");
		}
		for (int i = RUNGS; i >= 1; i--) place(ctx, server, HATCH.above(i), "air");
		server.runCommand("fill 0 " + (HATCH.getY() + 1) + " 2 0 " + top + " 2 air");
	}

	private static void saysWhyItStaysClosed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, HATCH, HIGH);
		place(ctx, server, HATCH.above(), "torch");
		refuses(ctx, mcp, "oak_trapdoor at " + text(HATCH) + " stays closed, because torch at " + text(HATCH.above())
			+ " would come off or down with it; switch_block opens it all the same | hint=open the trapdoor that is named here with switch_block, then call goto again;"
			+ " when that fails too, call sail", "with a torch on it");
		place(ctx, server, HATCH.above(), "air");
		place(ctx, server, HATCH, "iron_trapdoor[facing=north]");
		refuses(ctx, mcp, "iron_trapdoor at " + text(HATCH) + " stays closed, because it does not open by hand | hint=switch the lever beside the trapdoor that is named"
			+ " here with switch_block, or place one right beside it with place_block first, then call goto again; when that fails too, call sail", "of iron");
		place(ctx, server, HATCH, "oak_trapdoor[facing=east]");
		refuses(ctx, mcp, "oak_trapdoor at " + text(HATCH) + " is in the way, open or closed: nobody climbs on in it without a ladder right below that hangs on the side"
			+ " of its hinge" + HINT, "on another side");
		place(ctx, server, HATCH, "stone");
		String reply = mcp.call(ctx, "goto", target(UPSTAIRS));
		if (reply.contains("trapdoor")) throw new AssertionError("no trapdoor is in the way, but: " + reply);
	}

	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, String why, String when) {
		String reply = mcp.call(ctx, "goto", target(UPSTAIRS));
		checkStart("ERR NO_PATH | no walking route to " + text(UPSTAIRS), reply, "to a trapdoor " + when);
		if (!reply.contains("; " + why)) throw new AssertionError("a trapdoor " + when + " should be the reason: " + why + ", but: " + reply);
		if (ctx.computeOnClient(mc -> mc.player.getBlockY()) != FEET) throw new AssertionError("the player should stay below a trapdoor " + when);
	}

	private static void goes(ClientGameTestContext ctx, McpTestClient mcp, BlockPos end, String when) {
		check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), when);
		checkInside(ctx, end.getX(), end.getY(), end.getZ(), when);
		unhurt(ctx, when);
	}

	private static void isClosed(TestServerContext server, String which) {
		if (server.computeOnServer(s -> s.overworld().getBlockState(HATCH).getValue(BlockStateProperties.OPEN))) throw new AssertionError(which + " should be closed");
	}

	private static void unhurt(ClientGameTestContext ctx, String when) {
		if (ctx.computeOnClient(mc -> mc.player.getHealth() < mc.player.getMaxHealth())) throw new AssertionError(when + ": the player should not have fallen");
	}

	/** A wall with a ladder, and an upper floor, whose hole above the ladder is for the trapdoor. */
	private static void house(ClientGameTestContext ctx, TestServerContext server) {
		clear(ctx, server);
		int top = HATCH.getY();
		server.runCommand("fill -3 " + FEET + " 2 3 " + top + " 2 stone");
		server.runCommand("fill -3 " + top + " 0 3 " + top + " 6 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(3, top, 6)).is(Blocks.STONE));
		place(ctx, server, HATCH, "air");
		for (int i = 0; i < RUNGS; i++) place(ctx, server, FOOT.above(i), LADDER);
	}
}
