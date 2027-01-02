package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.PenScene.CORNER;
import static wayfarer.gametest.PenScene.GATE;
import static wayfarer.gametest.PenScene.GATE_TEXT;
import static wayfarer.gametest.PenScene.INSIDE;
import static wayfarer.gametest.PenScene.MEADOW;
import static wayfarer.gametest.PenScene.call;
import static wayfarer.gametest.PenScene.one;
import static wayfarer.gametest.PenScene.summon;
import static wayfarer.gametest.UseDriver.check;

/** Why {@code pen_animal} does not set out: what it reads of the pen, of the animals and of what the player carries. */
public class PenAnimalRefusalGameTest implements FabricClientGameTest {
	private static final String INSIDE_TEXT = text(INSIDE);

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
			MobScene.widen(ctx, server);
			PenScene.build(ctx, server);
			carry(ctx, server, 0, List.of("stick", "lead"));
			needsAnAnimalThatFits(ctx, server, mcp);
			leavesTheUnfitWhereTheyAre(ctx, server, mcp);
			leadsOneAtATime(ctx, server, mcp);
			needsALead(ctx, server, mcp);
			needsAPen(ctx, server, mcp);
			needsAWay(ctx, server, mcp);
			doesNothingAsASpectator(ctx, server, mcp);
		}
	}

	private static void needsAnAnimalThatFits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR INVALID_ARGUMENT | there is no animal cwo | hint=write its id, such as cow; get_surroundings lists the ids of what is around you", call(ctx, mcp, "cwo"),
			"with a wrong name");
		check("ERR CANNOT_REACH | there is no cow near you | hint=call find_mobs with cow to look for one farther away, then go beside it with goto; when it finds none, "
			+ "go somewhere else and call it again", call(ctx, mcp, "cow"), "without a cow");
		check("ERR NOT_ALLOWED | a horse is 1.4 blocks wide and does not fit through a fence gate, which is 1 wide | hint=name another kind, such as cow, sheep, pig or "
			+ "chicken; tell the user that this tool cannot bring a horse into a pen", call(ctx, mcp, "horse"), "with a horse");
		summon(ctx, server, "villager", MEADOW, "Age:0");
		check("ERR NOT_ALLOWED | no villager near you is to be led into the pen (not to be put on a lead: 1) | hint=go on with goto, and call get_surroundings to look for "
			+ "others; no mob of that kind follows on a lead, or not now", call(ctx, mcp, "villager"), "with a villager");
		MobScene.removeMobs(ctx, server);
	}

	private static void leavesTheUnfitWhereTheyAre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos post = new BlockPos(8, FEET, -3);
		BlockPos otherPen = new BlockPos(-8, FEET, -8);
		server.runCommand("fill -9 " + FEET + " -9 -7 " + FEET + " -7 oak_fence");
		place(ctx, server, otherPen, "air");
		// The player could hop over the fence there, but the wolf does not.
		place(ctx, server, otherPen.offset(1, 1, 0), "white_carpet");
		place(ctx, server, post, "oak_fence");
		PenScene.waitForBlocks(ctx, server);
		summon(ctx, server, "wolf", MEADOW, "Age:-24000");
		summon(ctx, server, "wolf", MEADOW.south(), "Owner:[I;1,2,3,4]");
		summon(ctx, server, "wolf", post.west(2), "leash:[I;" + post.getX() + "," + post.getY() + "," + post.getZ() + "]");
		summon(ctx, server, "wolf", CORNER, "Age:0");
		summon(ctx, server, "wolf", otherPen, "Age:0");
		check("ERR NOT_ALLOWED | no wolf near you is to be led into the pen (too young: 1, tame: 1, on a lead already: 1, in this pen already: 1, cut off from you, as in "
			+ "a pen: 1) | hint=go on with goto, and call get_surroundings to look for others; it grows up within 20 minutes; that one belongs to a player; somebody else "
			+ "holds that lead, or it is tied to a fence", call(ctx, mcp, "wolf"), "with nothing but unfit ones");
		PenScene.build(ctx, server);
	}

	private static void leadsOneAtATime(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summon(ctx, server, "cow", MEADOW, "Age:0");
		summon(ctx, server, "pig", MEADOW.south(), "Age:0");
		server.runOnServer(s -> one(s, "pig").setLeashedTo(player(s), true));
		ctx.waitTicks(2);
		String pig = server.computeOnServer(s -> text(one(s, "pig").blockPosition()));
		check("ERR NOT_ALLOWED | you hold the lead of pig at " + pig + " already, and this tool leads one animal at a time | hint=call it with kind=pig first",
			call(ctx, mcp, "cow"), "with a pig on the lead");
		MobScene.removeMobs(ctx, server);
		summon(ctx, server, "horse", MEADOW, "Age:0");
		server.runOnServer(s -> one(s, "horse").setLeashedTo(player(s), true));
		ctx.waitTicks(2);
		String horse = server.computeOnServer(s -> text(one(s, "horse").blockPosition()));
		check("ERR NOT_ALLOWED | you hold the lead of horse at " + horse + " already, and this tool leads one animal at a time | hint=ask the user to take it off the lead, "
			+ "then call it again", call(ctx, mcp, "cow"), "with a horse on the lead");
		MobScene.removeMobs(ctx, server);
	}

	private static void needsALead(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick"));
		summon(ctx, server, "cow", MEADOW, "Age:0");
		check("ERR NO_ITEM | you carry no lead | hint=call craft with item=lead, then call it again", call(ctx, mcp, "cow"), "without a lead");
		server.runCommand("summon item -4.5 " + FEET + " -2.5 {Item:{id:\"lead\",count:1}}");
		ctx.waitTicks(5);
		check("ERR NO_ITEM | you carry no lead, but one lies at " + text(new BlockPos(-5, FEET, -3)) + " | hint=call goto to there, which picks it up, then call it again",
			call(ctx, mcp, "cow"), "with one that lies around");
		PenScene.build(ctx, server);
		carry(ctx, server, 0, List.of("stick", "lead"));
	}

	private static void needsAPen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summon(ctx, server, "cow", MEADOW, "Age:0");
		BlockPos beside = GATE.east();
		check("ERR INVALID_ARGUMENT | no animal can stand at " + text(beside) + " | hint=name a block of air right above the ground inside of the fence",
			mcp.call(ctx, "pen_animal", PenScene.target("cow", beside)), "with a place in the fence");
		place(ctx, server, beside, "air");
		check("ERR NOT_ALLOWED | the fence around " + INSIDE_TEXT + " is not closed, or it is larger than 1024 blocks: an animal gets from there to " + text(GATE.south())
			+ " | hint=call inspect_area to find the gap, close it with place_block, such as with an oak_fence, then call it again", call(ctx, mcp, "cow"), "with a gap");
		place(ctx, server, beside, "oak_fence_gate[open=true]");
		place(ctx, server, GATE, "oak_fence_gate[open=true]");
		String either = call(ctx, mcp, "cow");
		if (!either.matches("ERR NOT_ALLOWED \\| the gates of the pen at \\S+ and \\S+ are open \\| hint=close all but one with switch_block, then call it again")) {
			throw new AssertionError("with two open gates: was <" + either + ">");
		}
		place(ctx, server, beside, "oak_fence");
		place(ctx, server, GATE, "oak_fence");
		check("ERR NOT_ALLOWED | the fence around " + INSIDE_TEXT + " has no fence gate with a place to stand right in front of it and behind it | hint=break one block of the "
			+ "fence with break_block where the ground is level, place a fence gate there with place_block, such as oak_fence_gate, then call it again",
			call(ctx, mcp, "cow"), "without a gate");
		place(ctx, server, GATE, "oak_fence_gate");
		server.runCommand("fill -2 " + FEET + " -9 2 " + FEET + " -9 oak_fence");
		PenScene.waitForBlocks(ctx, server);
		check("ERR NOT_ALLOWED | the pen is too small: an animal on a lead stays up to 4 blocks behind you, so that it would stop in the gate at " + GATE_TEXT
			+ " | hint=make the pen at least 4 blocks deep behind that gate, then call it again",
			mcp.call(ctx, "pen_animal", PenScene.target("cow", GATE.north())), "with a pen of two rows");
		PenScene.build(ctx, server);
	}

	/** A fence from one side of the floor to the other, between the player with the cow and the pen. */
	private static void needsAWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summon(ctx, server, "cow", MEADOW, "Age:0");
		server.runCommand("fill -12 " + FEET + " -4 12 " + FEET + " -4 oak_fence");
		PenScene.waitForBlocks(ctx, server);
		String reply = call(ctx, mcp, "cow");
		if (!reply.startsWith("ERR NO_PATH | ") || !reply.contains("call goto to there, which opens doors on the way, then call pen_animal again")) {
			throw new AssertionError("without a way to the pen: was <" + reply + ">");
		}
		// The lead would break on the way of goto.
		server.runOnServer(s -> one(s, "cow").setLeashedTo(player(s), true));
		ctx.waitTicks(2);
		String held = call(ctx, mcp, "cow");
		if (!held.startsWith("ERR NO_PATH | ") || held.contains("goto") || !held.contains("call inspect_area around that nearest place")) {
			throw new AssertionError("without a way to the pen, with the cow on the lead: was <" + held + ">");
		}
		PenScene.build(ctx, server);
	}

	private static void doesNothingAsASpectator(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockScene.gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot lead animals in spectator mode | hint=ask the user to change that, then call it again", call(ctx, mcp, "cow"), "in spectator mode");
	}
}
