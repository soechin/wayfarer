package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import wayfarer.core.sailing.Voyage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.SailScene.check;
import static wayfarer.gametest.SailScene.checkRides;
import static wayfarer.gametest.SailScene.draw;
import static wayfarer.gametest.SailScene.river;
import static wayfarer.gametest.SailScene.sails;
import static wayfarer.gametest.SailScene.sit;

/** The player goes over water by boat with {@code sail}, over rivers of real blocks, and has the boat again afterwards. */
public class SailGameTest implements FabricClientGameTest {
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
			crossesARiver(ctx, server, mcp);
			goesAroundAnIsland(ctx, server, mcp);
			comesOutOfABend(ctx, server, mcp);
			takesAChestBoatAndARaft(ctx, server, mcp);
			takesTheBoatAlongFromBehindSugarCane(ctx, server, mcp);
			launchesWhereNothingIsInTheWay(ctx, server, mcp);
			beginsWhereItSwims(ctx, server, mcp);
			goesOnFromTheBoat(ctx, server, mcp);
			comesOutFromUnderABranch(ctx, server, mcp);
			leavesTheBoatWhereItHasTo(ctx, server, mcp);
			getsOutOfABoatOnLand(ctx, server, mcp);
			staysOnTheWater(ctx, server, mcp);
			staysNowhereInACurrent(ctx, server, mcp);
			breaksTheBoatWithNoSpear(ctx, server, mcp);
			goesFarInParts(ctx, server, mcp);
		}
	}

	/** Carries the boat outside the hotbar. */
	private static void crossesARiver(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, BlockScene.inTheInventory("oak_boat"));
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "over a river");
		expectCarried(ctx, server, "oak_boat 1, stick 9", "over a river");
		check("ERR NO_PATH | no way over the water was found that takes you nearer to x=7 z=19 than you are and is quicker than to walk | hint=call goto with the same target, and make_path when goto finds no way",
			mcp.call(ctx, "sail", target(7, 19)), "on the other side");
	}

	/** The bank of the island is too high to get out onto it. */
	private static void goesAroundAnIsland(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(river(14));
		Collections.fill(rows.subList(8, 12), "#~~~~WWWWW~~~~#");
		draw(ctx, server, rows);
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		sails(ctx, mcp, target(7, 22), 17, "oak_boat", "around an island");
	}

	/** The way leads away from the target first. */
	private static void comesOutOfABend(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, List.of(
			"WWWWWWWWWWWWW",
			"W~~~~~~~~~~~W",
			"W~~~~~~~~~~~W",
			"W~~~WWWWW~~~W",
			"W~~WWWWWWW~~W",
			"W~~WWWWWWW~~W",
			"W~~WWWWWWW~~W",
			"W##WWWWWWW##W",
			"W##WWWWWWW##W",
			"WWWWWWWWWWWWW"));
		teleport(ctx, server, 1, FEET, 8);
		carry(ctx, server, 0, List.of("oak_boat"));
		sails(ctx, mcp, target(11, 8), 7, "oak_boat", "out of a bend");
	}

	/** From a bank that is one block higher, onto one that is as high as the water. */
	private static void takesAChestBoatAndARaft(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(river(6));
		Collections.fill(rows.subList(0, 3), "H".repeat(15));
		for (String kind : List.of("oak_chest_boat", "bamboo_raft")) {
			draw(ctx, server, rows);
			teleport(ctx, server, 7, FEET + 1, 1);
			carry(ctx, server, 0, List.of(kind));
			sails(ctx, mcp, target(7, 11), 9, kind, "with " + kind);
			expectCarried(ctx, server, kind + " 1", "with " + kind);
		}
	}

	/**
	 * Vanilla: still water with lower water beside it pulls a boat along as well ({@code FlowingFluid.getFlow}). The gap is two blocks wide, so that the boat would
	 * drift into it if it stayed there.
	 */
	private static void staysNowhereInACurrent(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(river(6));
		rows.set(9, "#######oo######");
		draw(ctx, server, rows);
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "oak_boat", 8, 4, "");
		sails(ctx, mcp, target(8, 8), 9, "oak_boat", "to water that flows away");
	}

	/** Nobody hits a boat through that, so they swim to it. Nobody puts one onto the water through it either, so they go back from where there is none. */
	private static void takesTheBoatAlongFromBehindSugarCane(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(river(6));
		rows.set(9, "#" + "c".repeat(12) + "##");
		draw(ctx, server, rows);
		teleport(ctx, server, 7, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		sails(ctx, mcp, target(7, 13), 9, "oak_boat", "to a shore with sugar cane");
		sails(ctx, mcp, target(7, 0), 2, "oak_boat", "from a shore with sugar cane");
	}

	/** Vanilla puts no boat where a lily pad or a mob is, but one that floats already pushes lily pads away. */
	private static void launchesWhereNothingIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// With walls at both ends of the river, so that they neither walk around it nor get out there.
		draw(ctx, server, river(12).stream().map(row -> row.contains("~") ? row.replace('#', 'W') : row).toList());
		// Along the bank, one block away from it and not at its eastern end, and all across the river.
		server.runCommand("fill 1 " + FEET + " 4 10 " + FEET + " 4 lily_pad");
		BlockPos last = new BlockPos(13, FEET, 9);
		server.runCommand("fill 1 " + FEET + " 8 " + last.getX() + " " + FEET + " " + last.getZ() + " lily_pad");
		ctx.waitFor(mc -> mc.level.getBlockState(last).is(Blocks.LILY_PAD));
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "between lily pads");

		draw(ctx, server, river(12));
		// Where they would come to the water the soonest.
		MobScene.summon(ctx, server, "cow", new BlockPos(7, Y, 4), "NoAI:1b");
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "beside a cow in the water");
	}

	/** Vanilla: a boat forgets the hits of a wooden one faster than it can hit again. */
	private static void breaksTheBoatWithNoSpear(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(6));
		carry(ctx, server, 0, List.of("wooden_spear"));
		sit(ctx, server, "oak_boat", 7, 5, "");
		sails(ctx, mcp, target(7, 13), 9, "oak_boat", "with a spear in hand");
	}

	private static void beginsWhereItSwims(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("oak_boat"));
		server.runCommand("tp @a 7.5 " + Y + " 6.5");
		ctx.waitFor(mc -> mc.player.isInWater());
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "out of the water");

		// A shaft in the bed of the river.
		draw(ctx, server, river(12));
		server.runCommand("fill 6 " + (Y - 6) + " 5 8 " + (Y - 1) + " 7 stone");
		server.runCommand("fill 7 " + (Y - 5) + " 6 7 " + (Y - 1) + " 6 water");
		carry(ctx, server, 0, List.of("oak_boat"));
		server.runCommand("tp @a 7.5 " + (Y - 5) + " 6.5");
		ctx.waitFor(mc -> mc.player.isUnderWater());
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "from under water");
		server.runCommand("fill 6 " + (Y - 6) + " 5 8 " + (Y - 2) + " 7 air");
	}

	/** In a boat that somebody else has put there, but in which the player sits. */
	private static void goesOnFromTheBoat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "spruce_boat", 7.3, 6.6, "");
		String status = mcp.call(ctx, "get_status");
		if (!status.lines().findFirst().orElseThrow().endsWith(" riding=spruce_boat")) throw new AssertionError("it should say what the player sits in: " + status);
		sails(ctx, mcp, target(7, 19), 15, "spruce_boat", "from the boat");
		status = mcp.call(ctx, "get_status");
		if (status.contains("riding=")) throw new AssertionError("they have got out: " + status);
	}

	private static void leavesTheBoatWhereItHasTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " hint=\"call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again\"";
		draw(ctx, server, river(12));
		sit(ctx, server, "oak_chest_boat", 7, 6, "");
		check("OK pos=7," + FEET + ",15 left=4 left_boat=\"oak_chest_boat at 7," + Y + ",14\" why=\"there may be something in its chest\"" + hint,
			mcp.call(ctx, "sail", target(7, 19)), "a boat with a chest that is not the player's");
		draw(ctx, server, river(12));
		sit(ctx, server, "oak_boat", 7, 6, "Passengers:[{id:pig,NoAI:1b}]");
		check("OK pos=7," + FEET + ",15 left=4 left_boat=\"oak_boat at 7," + Y + ",14\" why=\"somebody else sits in it\"" + hint, mcp.call(ctx, "sail", target(7, 19)),
			"with a pig in it");
		draw(ctx, server, river(12));
		carry(ctx, server, 0, Collections.nCopies(36, "stick 64"));
		// Takes the news of that.
		mcp.call(ctx, "get_status");
		sit(ctx, server, "oak_boat", 7, 6, "");
		check("OK pos=7," + FEET + ",15 left=4 left_boat=\"oak_boat at 7," + Y + ",14\" why=\"there is no room for it in the inventory\"" + hint,
			mcp.call(ctx, "sail", target(7, 19)), "with no room for it");
	}

	private static void getsOutOfABoatOnLand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "oak_boat", 7, FEET, 17, "");
		String reply = mcp.call(ctx, "sail", target(7, 19));
		if (!reply.startsWith("OK pos=") || !reply.endsWith("\ngot\n- oak_boat n=1")) throw new AssertionError("in a boat on land: " + reply);
		checkRides(ctx, false, "in a boat on land");
		expectCarried(ctx, server, "oak_boat 1, stick 1", "in a boat on land");
	}

	private static void staysOnTheWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(20));
		teleport(ctx, server, 7, FEET, 0);
		carry(ctx, server, 0, List.of("oak_boat"));
		String reply = mcp.call(ctx, "sail", target(7, 12));
		String at = ctx.computeOnClient(mc -> BlockScene.text(mc.player.blockPosition()));
		check("OK pos=" + at + " riding=oak_boat", reply, "to a target on the water");
		checkRides(ctx, true, "at a target on the water");
		sails(ctx, mcp, target(7, 26), 23, "oak_boat", "from there to the shore");
	}

	/** Where no way over the water leads through, because their head would hit it. */
	private static void comesOutFromUnderABranch(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		draw(ctx, server, river(12));
		carry(ctx, server, 0, List.of("stick"));
		sit(ctx, server, "oak_boat", 7, 5, "");
		// Over one of the four blocks in which the boat is.
		BlockPos branch = new BlockPos(7, FEET + 1, 4);
		server.runCommand("setblock " + branch.getX() + " " + branch.getY() + " " + branch.getZ() + " oak_leaves[persistent=true]");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(branch));
		sails(ctx, mcp, target(7, 19), 15, "oak_boat", "from under a branch");
	}

	/** The end of the water is not loaded at first. */
	private static void goesFarInParts(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int length = Voyage.FARTHEST + 40;
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=!player]");
		String level = " " + Y + " ";
		server.runCommand("forceload add -8 0 0 " + (length + 8));
		server.runCommand("fill -8 " + (Y - 1) + " 0 0" + level + (length + 8) + " stone");
		server.runCommand("fill -7" + level + "4 -1" + level + length + " water");
		teleport(ctx, server, -4, FEET, 2);
		carry(ctx, server, 0, List.of("oak_boat"));
		String reply = mcp.call(ctx, "sail", target(-4, length + 5));
		BlockPos at = ctx.computeOnClient(mc -> mc.player.blockPosition());
		check("OK pos=" + BlockScene.text(at) + " left=" + (length + 5 - at.getZ()) + " riding=oak_boat hint=\"call sail again with the same target to go on from there\"", reply,
			"on a far way");
		if (at.getZ() < Voyage.FARTHEST || at.getZ() > Voyage.FARTHEST + 10) throw new AssertionError("a call should go " + Voyage.FARTHEST + " blocks, but it is at " + at);
		sails(ctx, mcp, target(-4, length + 5), length + 1, "oak_boat", "for the rest of a far way");

		// Beside the place where the call has ended, one that is after them. It would be gone in peaceful, and burn by day.
		MobScene.allowMonsters(server);
		server.runCommand("summon skeleton 0.5 " + FEET + " " + at.getZ() + " {NoAI:1b,PersistenceRequired:1b,equipment:{mainhand:{id:bow}}}");
		server.runOnServer(s -> MobScene.archers(s, new BlockPos(0, FEET, at.getZ())).forEach(archer -> archer.setAggressive(true)));
		teleport(ctx, server, -4, FEET, 2);
		// The first reply after that tells that night has fallen.
		mcp.call(ctx, "get_status");
		sails(ctx, mcp, target(-4, length + 5), length + 1, "oak_boat", "on a far way that would end where somebody shoots at them");
		server.runCommand("forceload remove all");
	}
}
