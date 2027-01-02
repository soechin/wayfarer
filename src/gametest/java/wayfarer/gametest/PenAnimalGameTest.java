package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.PathFinder;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.PenScene.CORNER;
import static wayfarer.gametest.PenScene.GATE;
import static wayfarer.gametest.PenScene.GATE_TEXT;
import static wayfarer.gametest.PenScene.INSIDE;
import static wayfarer.gametest.PenScene.MEADOW;
import static wayfarer.gametest.PenScene.OTHER_CORNER;
import static wayfarer.gametest.PenScene.all;
import static wayfarer.gametest.PenScene.call;
import static wayfarer.gametest.PenScene.isIn;
import static wayfarer.gametest.PenScene.isOpen;
import static wayfarer.gametest.PenScene.isPlayerIn;
import static wayfarer.gametest.PenScene.one;
import static wayfarer.gametest.PenScene.send;
import static wayfarer.gametest.PenScene.summon;
import static wayfarer.gametest.PenScene.until;

/** {@code pen_animal} brings an animal in, lets no other one out, and leaves no gate open when something comes in between. */
public class PenAnimalGameTest implements FabricClientGameTest {
	private static final String POS = "-?\\d+,-?\\d+,-?\\d+";
	private static final String GOES_ON = " | hint=call pen_animal again with the same arguments: it goes on from there";
	/** In the way of the animal that comes in. */
	private static final BlockPos DOORWAY = GATE.north();
	/** Where the player sets out for {@link #leadsOneOverALongWay}: farther from the gate than one walk goes. */
	private static final BlockPos FAR_AWAY = GATE.south(PathFinder.MAX_DISTANCE + 20);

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
			MobScene.dropLoot(server, false);
			bringsOneIn(ctx, server, mcp);
			leadsOneAroundTheCornerToTheGate(ctx, server, mcp);
			walksOnADirtPath(ctx, server, mcp);
			takesACarpetOnTheFenceForNoGap(ctx, server, mcp);
			getsOneOutOfAHollow(ctx, server, mcp);
			leadsItToAPlaceThatThePlayerGetsTo(ctx, server, mcp);
			shutsTheGateBeforeAnotherOneGetsOut(ctx, server, mcp);
			tellsWhoGotOut(ctx, server, mcp);
			goesOnAfterAPauseAtTheOpenGate(ctx, server, mcp);
			goesOnAfterAPauseInThePen(ctx, server, mcp);
			closesTheGateAfterAPauseOnTheWayOut(ctx, server, mcp);
			getsOutWhenTheLeadComesOff(ctx, server, mcp);
			closesAnOpenGateBeforeGoingInWithTheAnimal(ctx, server, mcp);
			goesInToAnAnimalThatIsInAlready(ctx, server, mcp);
			drawsNoAnimalToTheGateWithFood(ctx, server, mcp);
			givesUpAnAnimalThatCannotFollow(ctx, server, mcp);
			tellsWhenTheGateCannotBeClosed(ctx, server, mcp);
			usesItemsOverTheFence(ctx, server, mcp);
			leadsOneOverALongWay(ctx, server, mcp);
			closesTheGateWhenAttacked(ctx, server, mcp);
		}
	}

	private static void begin(ClientGameTestContext ctx, TestServerContext server) {
		PenScene.build(ctx, server);
		carry(ctx, server, 0, List.of("stick", "lead"));
	}

	private static void bringsOneIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String kind : List.of("cow", "chicken")) {
			begin(ctx, server);
			summon(ctx, server, kind, MEADOW, "Age:0");
			summon(ctx, server, "sheep", CORNER, "Age:0");
			summon(ctx, server, "pig", OTHER_CORNER, "Age:0");
			expectPenned(ctx, server, kind, 3, "", call(ctx, mcp, kind));
		}
	}

	/**
	 * The pen ends right beside the gate, so that the player cannot stand on that side of it. On the lead, an animal on the other side of the gate would go
	 * around the corner of the fence there, and never to the gate.
	 */
	private static void leadsOneAroundTheCornerToTheGate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (BlockPos from : List.of(GATE.offset(5, 0, -3), GATE.offset(-3, 0, -3))) {
			begin(ctx, server);
			moveGateToCorner(ctx, server);
			summon(ctx, server, "cow", from, "Age:0");
			expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
			if (server.computeOnServer(s -> one(s, "cow").getX() < -0.5)) throw new AssertionError("the cow from " + text(from) + " should be in the pen");
		}
	}

	/** The pen is only as wide as from the gate to its east side then. */
	private static void moveGateToCorner(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -3 " + FEET + " -12 -1 " + FEET + " -6 air");
		server.runCommand("fill -1 " + FEET + " -12 -1 " + FEET + " -6 oak_fence");
		PenScene.waitForBlocks(ctx, server);
	}

	/** It is a little lower than the ground under the gate, on both sides of it. */
	private static void walksOnADirtPath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		List<BlockPos> path = List.of(GATE.offset(0, -1, 2), GATE.offset(0, -1, 1), GATE.offset(0, -1, -1));
		path.forEach(at -> BlockScene.place(ctx, server, at, "dirt_path"));
		summon(ctx, server, "cow", MEADOW, "Age:0");
		expectPenned(ctx, server, "cow", 1, GATE.offset(0, -1, 1), "", call(ctx, mcp, "cow"));
		path.forEach(at -> BlockScene.place(ctx, server, at, "stone"));
	}

	/** The player could hop over the fence there. */
	private static void takesACarpetOnTheFenceForNoGap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		BlockScene.place(ctx, server, GATE.offset(2, 1, 0), "white_carpet");
		summon(ctx, server, "cow", MEADOW, "Age:0");
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	/** It is one block high, so that a pig has room in it and the player has not, and the ground in front of it is one block lower. */
	private static void getsOneOutOfAHollow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		BlockPos hollow = new BlockPos(7, FEET + 1, -2);
		server.runCommand("fill 7 " + FEET + " -3 8 " + (FEET + 2) + " -1 stone");
		BlockScene.place(ctx, server, hollow, "air");
		PenScene.waitForBlocks(ctx, server);
		summon(ctx, server, "pig", hollow, "Age:0");
		expectPenned(ctx, server, "pig", 1, "", call(ctx, mcp, "pig"));
		server.runCommand("fill 7 " + FEET + " -3 8 " + (FEET + 2) + " -1 air");
	}

	/**
	 * An animal gets onto a cauldron. This one is where the player would wait otherwise, and the cow stops in the gate unless they go on from where they have
	 * opened it.
	 */
	private static void leadsItToAPlaceThatThePlayerGetsTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		moveGateToCorner(ctx, server);
		BlockScene.place(ctx, server, GATE.offset(2, 0, -3), "cauldron");
		summon(ctx, server, "cow", GATE.south(3), "Age:0");
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	private static void expectPenned(ClientGameTestContext ctx, TestServerContext server, String kind, int animals, String more, String reply) {
		expectPenned(ctx, server, kind, animals, GATE.south(), more, reply);
	}

	/** The one on the lead is in the pen without it, the gate is closed, and the player is outside with the lead. */
	private static void expectPenned(ClientGameTestContext ctx, TestServerContext server, String kind, int animals, BlockPos you, String more, String reply) {
		expect("OK penned=" + kind + " pos=" + POS + " gate=" + GATE_TEXT + " animals=" + animals + " you=" + text(you) + more, reply);
		expectClosed(server);
		if (!server.computeOnServer(s -> isIn(one(s, kind).getBoundingBox()) && !one(s, kind).isLeashed())) throw new AssertionError("the " + kind + " should be in the pen");
		if (server.computeOnServer(PenScene::isPlayerIn)) throw new AssertionError("the player should be outside");
		expectCarried(ctx, server, "lead 1, stick 1", "after bringing in a " + kind);
	}

	private static void expect(String pattern, String reply) {
		if (!Pattern.matches(pattern, reply)) throw new AssertionError("pen_animal: expected <" + pattern + "> but was <" + reply + ">");
	}

	private static void expectClosed(TestServerContext server) {
		if (server.computeOnServer(PenScene::isOpen)) throw new AssertionError("the gate should be closed");
	}

	/** The gate is open for the cow, and the player is in the pen. */
	private static boolean isOpenForIt(MinecraftServer server) {
		return isOpen(server) && isPlayerIn(server) && player(server).getZ() < GATE.getZ() - 1;
	}

	/** A chicken gets into the way of the cow as soon as the gate opens for that, stays there until it is closed, and goes away again. It stands clear of the gate. */
	private static void shutsTheGateBeforeAnotherOneGetsOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		summon(ctx, server, "chicken", CORNER, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, PenAnimalGameTest::isOpenForIt, "the gate was open for the cow");
		move(server, "chicken", DOORWAY);
		int open = until(ctx, server, bringing, s -> !isOpen(s), "the gate was closed in front of the chicken");
		if (open >= WaitLimits.BLOCKED) throw new AssertionError("the gate should be closed at once, and not only when the cow does not come, but it was open for " + open + " ticks");
		Vec3 chicken = server.computeOnServer(s -> one(s, "chicken").position());
		if (!chicken.closerThan(Vec3.atBottomCenterOf(DOORWAY), 0.01)) throw new AssertionError("the player should not push the chicken, but it is at " + chicken);
		move(server, "chicken", CORNER);
		expectPenned(ctx, server, "cow", 2, "", mcp.await(ctx, "pen_animal", bringing));
	}

	private static void move(TestServerContext server, String kind, BlockPos to) {
		server.runOnServer(s -> one(s, kind).teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5));
	}

	private static void tellsWhoGotOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		summon(ctx, server, "sheep", OTHER_CORNER, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, s -> one(s, "cow").isLeashed(), "the cow was on the lead");
		// As when the player comes from so far away that the server has not told of it before.
		summon(ctx, server, "pig", CORNER, "Age:0");
		until(ctx, server, bringing, PenAnimalGameTest::isOpenForIt, "the gate was open for the cow");
		BlockPos away = new BlockPos(-6, FEET, -3);
		move(server, "pig", away);
		expectPenned(ctx, server, "cow", 2, "\nescaped\n- pig pos=" + text(away), mcp.await(ctx, "pen_animal", bringing));
	}

	private static String paused(ClientGameTestContext ctx, McpTestClient mcp, CompletableFuture<HttpResponse<String>> bringing) {
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "pen_animal", bringing);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		return reply;
	}

	private static void goesOnAfterAPauseAtTheOpenGate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, PenAnimalGameTest::isOpenForIt, "the gate was open for the cow");
		expect("ERR PAUSED \\| the user paused you while bringing cow into the pen with the gate at " + GATE_TEXT + "; the cow is at " + POS + ", on your lead; the gate at "
			+ GATE_TEXT + " was open, and you have clicked on it to close it just now; you are at " + POS + " \\| hint=.*", paused(ctx, mcp, bringing));
		expectClosed(server);
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	private static void goesOnAfterAPauseInThePen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, s -> isIn(one(s, "cow").getBoundingBox()) && !isOpen(s), "the cow was in the pen");
		expect("ERR PAUSED \\| the user paused you while bringing cow into the pen with the gate at " + GATE_TEXT + "; the cow is at " + POS + " in the pen, on your lead; "
			+ "the gate at " + GATE_TEXT + " is closed; you are at " + POS + " \\| hint=.*", paused(ctx, mcp, bringing));
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	/** The cow is in then, and no other one is to be brought. The next call closes the gate all the same. */
	private static void closesTheGateAfterAPauseOnTheWayOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, s -> isIn(one(s, "cow").getBoundingBox()) && !one(s, "cow").isLeashed() && isOpen(s)
			&& new AABB(GATE).contains(player(s).position()), "the player stood in the gate on the way out");
		expect("ERR PAUSED \\| the user paused you while bringing cow into the pen with the gate at " + GATE_TEXT + "; the cow is at " + POS + " in the pen, not on your "
			+ "lead; the gate at " + GATE_TEXT + " is open; you are at " + GATE_TEXT + " \\| hint=.*", paused(ctx, mcp, bringing));
		expect("ERR NOT_ALLOWED \\| no cow near you is to be led into the pen \\(in this pen already: 1\\); the gate at " + GATE_TEXT + " is closed; you are at " + POS
			+ " \\| hint=.*", call(ctx, mcp, "cow"));
		expectClosed(server);
		if (server.computeOnServer(PenScene::isPlayerIn)) throw new AssertionError("the player should be out of the pen");
	}

	/** Somebody cuts the lead while the gate is open. The player is shut in with the pen then, and the next call gets them out. */
	private static void getsOutWhenTheLeadComesOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, PenAnimalGameTest::isOpenForIt, "the gate was open for the cow");
		server.runOnServer(s -> {
			one(s, "cow").dropLeash();
			one(s, "cow").teleportTo(MEADOW.getX() + 0.5, FEET, MEADOW.getZ() + 0.5);
		});
		expect("ERR NOT_PENNED \\| it has come off the lead; the cow is at " + text(MEADOW) + ", not on your lead; the gate at " + GATE_TEXT + " is closed; you are at " + POS
			+ "; a lead lies at " + POS + Pattern.quote(GOES_ON), mcp.await(ctx, "pen_animal", bringing));
		expectClosed(server);
		// On their way out they could walk over it.
		server.runCommand("kill @e[type=item]");
		String reply = call(ctx, mcp, "cow");
		if (!reply.contains("you carry no lead")) throw new AssertionError("without the lead: was <" + reply + ">");
		expectClosed(server);
		if (server.computeOnServer(PenScene::isPlayerIn)) throw new AssertionError("the player should be out of the pen after: " + reply);
	}

	/** With a cow on the lead, which is the one that the player gets back at the end. */
	private static void beginHolding(ClientGameTestContext ctx, TestServerContext server, BlockPos at, BlockPos you) {
		carry(ctx, server, 0, List.of("stick"));
		GotoDriver.teleport(ctx, server, you.getX(), FEET, you.getZ());
		summon(ctx, server, "cow", at, "Age:0");
		server.runOnServer(s -> one(s, "cow").setLeashedTo(player(s), true));
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(at).inflate(3)).stream().anyMatch(mob -> mob.getLeashHolder() == mc.player));
	}

	private static void closesAnOpenGateBeforeGoingInWithTheAnimal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		PenScene.build(ctx, server);
		beginHolding(ctx, server, MEADOW, BlockScene.START);
		summon(ctx, server, "sheep", CORNER, "Age:0");
		BlockScene.place(ctx, server, GATE, "oak_fence_gate[open=true]");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, s -> !isOpen(s), "the gate was closed");
		if (server.computeOnServer(PenScene::isPlayerIn)) throw new AssertionError("the gate should be closed before the player goes in");
		expectPenned(ctx, server, "cow", 2, "", mcp.await(ctx, "pen_animal", bringing));
	}

	/** As when the user has led it in, gone out and closed the gate. */
	private static void goesInToAnAnimalThatIsInAlready(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		PenScene.build(ctx, server);
		beginHolding(ctx, server, INSIDE, GATE.offset(3, 0, 2));
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	/** An animal with a will of its own would come to the gate for it. */
	private static void drawsNoAnimalToTheGateWithFood(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		PenScene.build(ctx, server);
		beginHolding(ctx, server, MEADOW, BlockScene.START);
		summon(ctx, server, "sheep", CORNER, "Age:0");
		carry(ctx, server, 0, List.of("wheat", "stick"));
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, PenScene::isOpen, "the gate was open");
		if (server.computeOnServer(s -> player(s).getMainHandItem().is(Items.WHEAT))) throw new AssertionError("the player should not hold wheat while the gate is open");
		server.runCommand("clear @a wheat");
		expectPenned(ctx, server, "cow", 2, "", mcp.await(ctx, "pen_animal", bringing));
	}

	/** It is on the lead, but in a fence of its own that is as wide as itself. */
	private static void givesUpAnAnimalThatCannotFollow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		PenScene.build(ctx, server);
		BlockPos alone = new BlockPos(9, FEET, -3);
		server.runCommand("fill 8 " + FEET + " -4 10 " + FEET + " -2 oak_fence");
		BlockScene.place(ctx, server, alone, "air");
		PenScene.waitForBlocks(ctx, server);
		beginHolding(ctx, server, alone, alone.west(4));
		expect("ERR NOT_PENNED \\| it does not follow you; the cow is at " + text(alone) + ", on your lead; the gate at " + GATE_TEXT + " is closed; you are at " + POS
			+ Pattern.quote(GOES_ON), call(ctx, mcp, "cow"));
	}

	/** It is no animal of the pen, and nobody can push it. The gate comes first, so that no cow has been chosen yet. */
	private static void tellsWhenTheGateCannotBeClosed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		summon(ctx, server, "cow", MEADOW, "Age:0");
		BlockScene.place(ctx, server, GATE, "oak_fence_gate[open=true]");
		MobScene.summon(ctx, server, "villager", GATE, "NoAI:1b");
		expect("ERR NOT_PENNED \\| somebody stands in the gate or in front of it, and this tool closes it on nobody, because they could come out on the wrong side; the gate at "
			+ GATE_TEXT + " is open; you are at " + POS + " \\| hint=.*", call(ctx, mcp, "cow"));
		JsonObject gate = BlockScene.target(GATE);
		gate.addProperty("state", "closed");
		String closed = mcp.call(ctx, "switch_block", gate);
		if (!closed.equals("OK block=oak_fence_gate pos=" + GATE_TEXT + " state=closed")) throw new AssertionError("closing the gate on the villager: was <" + closed + ">");
		expectClosed(server);
		server.runOnServer(s -> all(s, mob -> mob.getType().toShortString().equals("villager")).forEach(Mob::discard));
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}

	/** So nobody has to open the gate for it. Two blocks behind the fence is as far as the player reaches. */
	private static void usesItemsOverTheFence(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		PenScene.build(ctx, server);
		BlockPos behind = GATE.offset(1, 0, -2);
		carry(ctx, server, 0, List.of("shears", "wheat", "bucket"));
		summon(ctx, server, "sheep", behind, "Age:0");
		expectUsed(ctx, server, mcp, "shears", "sheep", behind);
		MobScene.removeMobs(ctx, server);
		summon(ctx, server, "cow", behind, "Age:0");
		expectUsed(ctx, server, mcp, "bucket", "cow", behind);
		expectUsed(ctx, server, mcp, "wheat", "cow", behind);
	}

	private static void expectUsed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String item, String kind, BlockPos at) {
		JsonObject args = new JsonObject();
		args.addProperty("item", item);
		args.addProperty("entity", kind);
		String reply = mcp.call(ctx, "use", args);
		if (!reply.startsWith("OK used=" + item + " on=" + kind + " pos=" + text(at))) throw new AssertionError("use over the fence: was <" + reply + ">");
		expectClosed(server);
		if (server.computeOnServer(PenScene::isPlayerIn)) throw new AssertionError("the player should be outside");
	}

	/** By somebody who does not come nearer, so that it does not matter who wins. */
	private static void closesTheGateWhenAttacked(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		MobScene.allowMonsters(server);
		server.runCommand("attribute @p knockback_resistance base set 1");
		summon(ctx, server, "cow", MEADOW, "Age:0");
		MobScene.summon(ctx, server, "zombified_piglin", new BlockPos(-6, FEET, -3), "NoAI:1b");
		var bringing = send(mcp, "cow");
		until(ctx, server, bringing, PenAnimalGameTest::isOpenForIt, "the gate was open for the cow");
		server.runCommand("damage @p 1 mob_attack by @e[type=zombified_piglin,limit=1]");
		expect("ERR ATTACKED \\| a mob attacked you while bringing cow into the pen with the gate at " + GATE_TEXT + "; you are fighting it off; the cow is at " + POS
			+ ", on your lead; the gate at " + GATE_TEXT + " was open, and you have clicked on it to close it just now; you are at " + POS + " \\| hint=.*",
			mcp.await(ctx, "pen_animal", bringing));
		ctx.waitTicks(2);
		expectClosed(server);
	}

	/** The player leads it there in one call, in several walks. */
	private static void leadsOneOverALongWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server);
		server.runCommand("fill -2 " + BlockScene.Y + " 7 2 " + BlockScene.Y + " " + (FAR_AWAY.getZ() + 2) + " stone");
		GotoDriver.teleport(ctx, server, FAR_AWAY.getX(), FEET, FAR_AWAY.getZ());
		summon(ctx, server, "cow", FAR_AWAY.offset(1, 0, -2), "Age:0");
		expectPenned(ctx, server, "cow", 1, "", call(ctx, mcp, "cow"));
	}
}
