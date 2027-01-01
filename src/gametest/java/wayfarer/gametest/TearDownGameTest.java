package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.fill;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/** What {@code tear_down} takes away, what it leaves and why, and that the player gets up to it, down again and away from it. */
public class TearDownGameTest implements FabricClientGameTest {
	private static final String AGAIN = ", then call tear_down again with the same arguments";
	private static final String NATURAL = "the world itself makes blocks of this kind, and natural=true is not set";
	private static final String CAN_HOLD = "it can have something in it";
	/** How many chunks the player sees to each side of a bridge that is longer than that. */
	private static final int VIEW = 3;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			digAtOnce(ctx, server);
			takesDownAHouseAndLeavesTheChest(ctx, server, mcp);
			takesDownABridgeFromItsFarEnd(ctx, server, mcp);
			comesDownWithThePoleUnderTheirFeet(ctx, server, mcp);
			takesDownATowerOnlyFromWhereItsTopIsInReach(ctx, server, mcp);
			takesDownAWallFromAHighPillar(ctx, server, mcp);
			takesDownOneTowerAfterTheOther(ctx, server, mcp);
			staysOnALongBridgeUntilItIsGone(ctx, server, mcp);
			staysUpForWhatIsFarAwayUpThere(ctx, server, mcp);
			beginsAtTheTopWhenAWayHasToGo(ctx, server, mcp);
			takesDownABridgeWhoseOtherEndIsOutOfSight(ctx, server, mcp);
			leavesTheFloorUnderAPillarUntilTheTopsAreGone(ctx, server, mcp);
			standsOnAPillarInsteadOfGoingAllTheWayRound(ctx, server, mcp);
			picksUpOnOneSideOfAWallBeforeTheOther(ctx, server, mcp);
			picksUpOnAHeightBeforeGoingDown(ctx, server, mcp);
			takesTheHelperBlocksAwayAgain(ctx, server, mcp);
			comesDownFromASlab(ctx, server, mcp);
			leavesAWayOutOfATrench(ctx, server, mcp);
			takesDownALitPortal(ctx, server, mcp);
			picksUpWhatHungOnABlock(ctx, server, mcp);
			getsPastWhatHangsAndStandsInFront(ctx, server, mcp);
			getsPastItemFramesOnBothSides(ctx, server, mcp);
			waitsForAMobInTheWay(ctx, server, mcp);
			countsWhatFallsOnce(ctx, server, mcp);
			digAsUsual(ctx, server);
			leavesWhatItHasNoToolFor(ctx, server, mcp);
			picksUpWhatLiesHighUpAndFarIn(ctx, server, mcp);
			leavesLogsUnlessTheAiSaysSo(ctx, server, mcp);
			leavesWhatHoldsWaterBack(ctx, server, mcp);
			leavesIceThatWouldBecomeWater(ctx, server, mcp);
			leavesWhatCarriesSomethingElse(ctx, server, mcp);
			leavesADoorOfWhichOneHalfIsToStay(ctx, server, mcp);
			letsNothingFallOnThePlayer(ctx, server, mcp);
			stopsBeforeAnythingIsLeftBehind(ctx, server, mcp);
			needsNoRoomInCreativeMode(ctx, server, mcp);
			goesOnAfterAPause(ctx, server, mcp);
			comesDownFromAHighPillarAfterAPause(ctx, server, mcp);
			tellsThatTheBuildingIsStillRemembered(ctx, server, mcp);
			tellsThatNothingOfItStands(ctx, server, mcp);
		}
	}

	private static JsonObject natural(String blocks) {
		JsonObject o = blocks(blocks);
		o.addProperty("natural", true);
		return o;
	}

	/** One box around all of it for each kind, and the ground in the same list, as when all lines of {@code inspect_area} are pasted. */
	private static void takesDownAHouseAndLeavesTheChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -6);
		fill(ctx, server, new BlockPos(-6, Y, -2), new BlockPos(6, Y, 10), "grass_block");
		fill(ctx, server, new BlockPos(-4, FEET, 0), new BlockPos(4, FEET + 5, 8), "cobblestone");
		fill(ctx, server, new BlockPos(-3, FEET + 1, 1), new BlockPos(3, FEET + 4, 7), "air");
		for (int x : new int[] {-4, 4}) placeAsGenerated(ctx, server, new BlockPos(x, FEET + 2, 4), "glass");
		fill(ctx, server, new BlockPos(0, FEET + 1, 0), new BlockPos(0, FEET + 2, 0), "air");
		placeDoor(ctx, server, new BlockPos(0, FEET + 1, 0), "oak_door", "facing=south");
		placeAsGenerated(ctx, server, new BlockPos(-3, FEET + 3, 4), "wall_torch[facing=east]");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET + 3, -1), "wall_torch[facing=north]");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET + 1, 1), "torch");
		fill(ctx, server, new BlockPos(-1, FEET + 1, 4), new BlockPos(0, FEET + 1, 5), "red_carpet");
		placeAsGenerated(ctx, server, new BlockPos(-3, FEET + 1, 7), "red_bed[part=foot,facing=east]");
		placeAsGenerated(ctx, server, new BlockPos(-2, FEET + 1, 7), "red_bed[part=head,facing=east]");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET + 1, 7), "crafting_table");
		BlockPos chest = new BlockPos(2, FEET + 1, 7);
		placeAsGenerated(ctx, server, chest, "chest");
		server.runCommand("item replace block " + chest.getX() + " " + chest.getY() + " " + chest.getZ() + " container.0 with diamond 5");
		carry(ctx, server, 0, List.of("diamond_pickaxe", "dirt 4"));
		placeAsGenerated(ctx, server, new BlockPos(1, FEET + 1, 7), "furnace");
		server.runCommand("item replace block 1 " + (FEET + 1) + " 7 container.1 with coal 5");
		String around = " at=-5..5,251..256,-1..9\n";
		String reply = mcp.call(ctx, "tear_down", blocks("cobblestone" + around + "glass" + around + "torch" + around + "oak_door" + around + "red_carpet" + around + "red_bed" + around
			+ "crafting_table" + around + "furnace" + around + "chest" + around + "- grass_block n=81 at=-4..4,250,0..8"));
		// Floor and roof of 9 by 9, walls of 32 by 4 less the doorway and two windows, which is 286, the windows, and 10 things in and at them.
		checkStart("OK broke=298 left=83 pos=", reply, "a house");
		checkEnd("\nleft\n- furnace at=1,252,7 why=\"" + CAN_HOLD + "\"\n- chest at=2,252,7 why=\"" + CAN_HOLD + "\"\n- grass_block n=81 at=-4..4,250,0..8 why=\"" + NATURAL + "\"", reply, "a house");
		checkThere(server, "after a house", "grass_block at=-6..6,250,-2..10", "furnace at=1,252,7", "chest at=2,252,7");
		if (!server.computeOnServer(s -> s.overworld().getBlockEntity(chest) instanceof Container box && box.getItem(0).getCount() == 5)) {
			throw new AssertionError("a house: the chest should still have what was in it");
		}
		expectCarried(ctx, server, "cobblestone 286, crafting_table 1, diamond_pickaxe 1, dirt 4, oak_door 1, red_bed 1, red_carpet 4, torch 3", "after a house");
	}

	/**
	 * Between two hills that are too high to come down from. Whoever begins with the nearest block leaves the far end where they do not reach it any more. The
	 * list names a box with both hills in it.
	 */
	private static void takesDownABridgeFromItsFarEnd(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -10);
		fill(ctx, server, new BlockPos(-11, FEET, -2), new BlockPos(-7, FEET + 4, 2), "stone");
		fill(ctx, server, new BlockPos(7, FEET, -2), new BlockPos(11, FEET + 4, 2), "stone");
		fill(ctx, server, new BlockPos(-6, FEET + 4, 0), new BlockPos(6, FEET + 4, 0), "oak_planks");
		GotoDriver.teleport(ctx, server, 0, FEET + 5, 0);
		carry(ctx, server, 0, List.of("iron_axe"));
		checkStart("OK broke=13 pos=", mcp.call(ctx, "tear_down", blocks("oak_planks at=-11..11,255,-2..2")), "a bridge under the player");
		checkThere(server, "after a bridge", "stone at=-11..-7,251..255,-2..2;7..11,251..255,-2..2");
	}

	private static void comesDownWithThePoleUnderTheirFeet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 3, 3);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 11, 0), "cobblestone");
		GotoDriver.teleport(ctx, server, 0, FEET + 12, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK broke=12 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=0,251..262,0")), "a pole under the player");
		checkThere(server, "after a pole");
		expectCarried(ctx, server, "cobblestone 12, iron_pickaxe 1", "after a pole");
	}

	/** From the ground, its lower part would be in reach, and it takes 6 blocks to get at its top. The way up stays, because it is natural. */
	private static void takesDownATowerOnlyFromWhereItsTopIsInReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -9, 3);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 11, 0), "cobblestone");
		carry(ctx, server, 0, List.of("iron_pickaxe", "dirt 4"));
		JsonObject tower = blocks("cobblestone at=0,251..262,0");
		String reply = mcp.call(ctx, "tear_down", tower);
		checkStart("ERR NOT_TORN_DOWN | nothing was taken down, and 12 blocks are left, such as cobblestone at=0,262,0 why=\"no open way leads to a place from which you see "
			+ "and reach it, also not on a pillar of 4 blocks; it takes a pillar of 6 blocks such as dirt, and you carry 4\"", reply, "a tower without a way up");
		checkEnd(" | hint=get 2 more blocks such as dirt or cobblestone to stand on" + AGAIN, reply, "a tower without a way up");
		checkThere(server, "after a tower without a way up", "cobblestone at=0,251..262,0");
		StringBuilder steps = new StringBuilder("stone at=");
		for (int height = 1; height <= 7; height++) {
			fill(ctx, server, new BlockPos(height - 8, FEET, 0), new BlockPos(height - 8, Y + height, 0), "stone");
			steps.append(height == 1 ? "" : ";").append(height - 8).append(",251..").append(Y + height).append(",0");
		}
		checkStart("OK broke=12 pos=", mcp.call(ctx, "tear_down", tower), "a tower with a way up");
		checkThere(server, "after a tower with a way up", steps.toString());
	}

	/** With no block more than it takes to get at its top. What it is made of drops in front of it. */
	private static void takesDownAWallFromAHighPillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-4, FEET, 0), new BlockPos(4, FEET + 10, 0), "dirt");
		carry(ctx, server, 0, List.of("iron_shovel", "dirt 5"));
		String reply = mcp.call(ctx, "tear_down", natural("dirt at=-4..4,251..261,0"));
		checkStart("OK broke=99 pos=", reply, "a high wall");
		if (!reply.matches("(?s)OK broke=99 pos=-?\\d+,251,.*")) throw new AssertionError("a high wall: the player should be back on the ground: " + reply);
		checkThere(server, "after a high wall");
		expectCarried(ctx, server, "dirt 104, iron_shovel 1", "after a high wall");
	}

	/** Whoever went by the highest blocks of both would go to and fro between them, and stand on a pillar for each time. */
	private static void takesDownOneTowerAfterTheOther(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -11, 2);
		for (int x : new int[] {-11, 11}) fill(ctx, server, new BlockPos(x, FEET, 0), new BlockPos(x, FEET + 9, 0), "cobblestone");
		carry(ctx, server, 0, List.of("iron_pickaxe", "iron_shovel", "dirt 8"));
		var tearing = mcp.send("tear_down", blocks("cobblestone at=-11,251..260,0;11,251..260,0"));
		BlockPos first = new BlockPos(-11, FEET, 0);
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(11, FEET + 9, 0)), 1200);
		if (!ctx.computeOnClient(mc -> mc.level.isEmptyBlock(first))) throw new AssertionError("two towers: the second one has begun before the first one was gone");
		if (!ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(first).inflate(6)).isEmpty())) {
			throw new AssertionError("two towers: the player has left blocks of the first one lying there");
		}
		checkStart("OK broke=20 pos=", mcp.await(ctx, "tear_down", tearing), "two towers");
		checkThere(server, "after two towers");
	}

	/**
	 * It is longer than one stretch. Whoever went down in between for what has dropped would have to get at the rest from below, also when there is something to
	 * take down there. Stairs lead down from both ends.
	 */
	private static void staysOnALongBridgeUntilItIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		// Out of reach from the ground.
		int top = FEET + 9;
		for (int end : new int[] {-11, 11}) fill(ctx, server, new BlockPos(end - 1, FEET, -1), new BlockPos(end + 1, top, 1), "stone");
		for (int step = 0; step < 9; step++) fill(ctx, server, new BlockPos(-11, FEET, 2 + step), new BlockPos(-11, top - 1 - step, 2 + step), "stone");
		fill(ctx, server, new BlockPos(-9, top, 0), new BlockPos(9, top, 0), "oak_planks");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 6), "lantern");
		GotoDriver.teleport(ctx, server, -9, top + 1, 0);
		carry(ctx, server, 0, List.of("iron_axe", "iron_shovel", "dirt 16"));
		var tearing = mcp.send("tear_down", blocks("oak_planks at=-9..9,260,0\nlantern at=0,251,6"));
		while (!tearing.isDone()) {
			ctx.waitTick();
			boolean left = ctx.computeOnClient(mc -> mc.player.getY() < top && BlockPos.betweenClosedStream(-9, top, 0, 9, top, 0).anyMatch(pos -> !mc.level.isEmptyBlock(pos)));
			if (left) throw new AssertionError("a long bridge: the player went down before all of it was gone");
		}
		String reply = mcp.await(ctx, "tear_down", tearing);
		checkStart("OK broke=20 pos=", reply, "a long bridge");
		if (!reply.contains("\n- oak_planks n=19") || reply.contains("\ndrops\n")) throw new AssertionError("a long bridge: the player should have picked up all of it in the end: " + reply);
	}

	/** The next place is far away, but some of the work is right below the player, so that they get to what has fallen down there anyway. */
	private static void staysUpForWhatIsFarAwayUpThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		// What falls at the end of the wall stays on the ground, and a way leads around that end.
		BlockPos[] ground = {new BlockPos(-15, Y, -3), new BlockPos(-13, Y, 4)};
		fill(ctx, server, ground[0], ground[1], "stone");
		// Out of reach from the ground.
		int top = FEET + 9;
		fill(ctx, server, new BlockPos(-12, FEET, 0), new BlockPos(9, top, 0), "stone");
		fill(ctx, server, new BlockPos(10, FEET, -1), new BlockPos(12, top, 1), "stone");
		for (int step = 0; step < 9; step++) fill(ctx, server, new BlockPos(11, FEET, 2 + step), new BlockPos(11, top - 1 - step, 2 + step), "stone");
		BlockPos last = new BlockPos(11, top + 1, 0);
		placeAsGenerated(ctx, server, new BlockPos(-12, top, -1), "oak_planks");
		placeAsGenerated(ctx, server, last, "oak_planks");
		placeAsGenerated(ctx, server, new BlockPos(-12, FEET, 3), "lantern");
		GotoDriver.teleport(ctx, server, -12, top + 1, 0);
		carry(ctx, server, 0, List.of("iron_axe", "iron_shovel", "dirt 16"));
		var tearing = mcp.send("tear_down", blocks("oak_planks at=-12,260,-1\noak_planks at=11,261,0\nlantern at=-12,251,3"));
		while (!tearing.isDone()) {
			ctx.waitTick();
			boolean left = ctx.computeOnClient(mc -> mc.player.getY() < top && !mc.level.isEmptyBlock(last));
			if (left) throw new AssertionError("on a height: the player went down before all up there was gone");
		}
		String reply = mcp.await(ctx, "tear_down", tearing);
		checkStart("OK broke=3 pos=", reply, "on a height");
		if (!reply.contains("\n- oak_planks n=2") || reply.contains("\ndrops\n")) throw new AssertionError("on a height: the player should have picked up all of it in the end: " + reply);
		fill(ctx, server, ground[0], ground[1], "air");
	}

	/**
	 * Stairs lead up to a beam, and at its far end stands the rest of a wall that is too low to get back from. So every block that is left is a way to another
	 * one. From the ground the stairs are nearer, but without them nobody gets up to the beam any more.
	 */
	private static void beginsAtTheTopWhenAWayHasToGo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		// Out of reach from the ground.
		int top = FEET + 8;
		fill(ctx, server, new BlockPos(0, top - 3, -2), new BlockPos(0, top - 1, -2), "oak_planks");
		fill(ctx, server, new BlockPos(0, top, -1), new BlockPos(0, top, 0), "oak_planks");
		for (int step = 0; step < 8; step++) fill(ctx, server, new BlockPos(0, top - 1 - step, 1 + step), new BlockPos(0, top - 1 - step, 1 + step), "oak_planks");
		GotoDriver.teleport(ctx, server, 3, FEET, 5);
		carry(ctx, server, 0, List.of("iron_axe"));
		checkStart("OK broke=13 pos=", mcp.call(ctx, "tear_down", blocks("oak_planks at=0,251..259,-2..8")), "a beam with stairs");
	}

	/**
	 * From where the player begins they do not see whether they get down at the other end. At that one they have to know that they do where they have come from,
	 * which is out of sight by then, and from the middle that it is a long way round from one end to the other.
	 */
	private static void takesDownABridgeWhoseOtherEndIsOutOfSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		takesDownABridgeThatIsLongerThanTheView(ctx, server, mcp, "a long bridge that ends in the air", -1);
		takesDownABridgeThatIsLongerThanTheView(ctx, server, mcp, "a long bridge with stairs at both ends", -1, 1);
	}

	/** @param ends at which of the two ends stairs lead down */
	private static void takesDownABridgeThatIsLongerThanTheView(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String what, int... ends) {
		int half = 40;
		int top = FEET + 9;
		build(ctx, server, 0, 0);
		fill(ctx, server, new BlockPos(-half - 4, FEET - 1, -3), new BlockPos(half + 4, FEET - 1, 12), "stone");
		for (int end : ends) {
			for (int step = 0; step <= 9; step++) fill(ctx, server, new BlockPos(end * (half + 1), FEET, step), new BlockPos(end * (half + 1), top - step, step), "stone");
		}
		fill(ctx, server, new BlockPos(-half, top, 0), new BlockPos(half, top, 0), "oak_planks");
		int before = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
		ctx.runOnClient(mc -> mc.options.renderDistance().set(VIEW));
		try {
			GotoDriver.teleport(ctx, server, -half, top + 1, 0);
			ctx.waitFor(mc -> mc.options.getEffectiveRenderDistance() == VIEW && !mc.level.getChunkSource().hasChunk(2, 0));
			carry(ctx, server, 0, List.of("iron_axe"));
			String reply = mcp.call(ctx, "tear_down", blocks("oak_planks at=" + -half + ".." + half + "," + top + ",0"));
			checkStart("OK broke=81 pos=", reply, what);
			if (reply.contains("\nleft\n")) throw new AssertionError(what + ": nothing of it is left: " + reply);
		} finally {
			ctx.runOnClient(mc -> mc.options.renderDistance().set(before));
		}
	}

	/** Two columns on an upper floor, each too high for a player without a pillar. Over that floor they get from the one to the other. */
	private static void leavesTheFloorUnderAPillarUntilTheTopsAreGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 11, 1);
		BlockPos low = new BlockPos(-5, FEET + 4, -2);
		BlockPos high = new BlockPos(5, FEET + 4, 2);
		fill(ctx, server, low, high, "oak_planks");
		for (int step = 0; step < 5; step++) fill(ctx, server, new BlockPos(6 + step, FEET, 0), new BlockPos(6 + step, FEET + 4 - step, 0), "stone");
		List<BlockPos> tops = Stream.of(-3, 3).map(x -> new BlockPos(x, FEET + 12, 0)).toList();
		for (BlockPos top : tops) fill(ctx, server, top.below(7), top, "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe", "iron_shovel", "dirt 6"));
		var tearing = mcp.send("tear_down", blocks("oak_planks at=-5..5,255..263,-2..2"));
		while (!tearing.isDone()) {
			ctx.waitTick();
			boolean cut = ctx.computeOnClient(mc -> tops.stream().anyMatch(top -> !mc.level.isEmptyBlock(top)) && BlockPos.betweenClosedStream(low, high).anyMatch(mc.level::isEmptyBlock));
			if (cut) throw new AssertionError("columns on an upper floor: the floor has gone before the top of both");
		}
		checkStart("OK broke=71 pos=", mcp.await(ctx, "tear_down", tearing), "columns on an upper floor");
	}

	/** Stairs behind the wall lead up to it. To walk over them takes several times as long as the few helper blocks in front of it. */
	private static void standsOnAPillarInsteadOfGoingAllTheWayRound(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 3);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET + 7, 0), "cobblestone");
		for (int step = 0; step < 8; step++) placeAsGenerated(ctx, server, new BlockPos(11 - step, FEET + step, -10), "stone");
		fill(ctx, server, new BlockPos(0, FEET + 7, -10), new BlockPos(3, FEET + 7, -10), "stone");
		fill(ctx, server, new BlockPos(0, FEET + 7, -9), new BlockPos(0, FEET + 7, -1), "stone");
		carry(ctx, server, 0, List.of("iron_pickaxe", "iron_shovel", "dirt 8"));
		var tearing = mcp.send("tear_down", blocks("cobblestone at=-1..1,251..258,0"));
		while (!tearing.isDone()) {
			ctx.waitTick();
			if (ctx.computeOnClient(mc -> mc.player.getZ() < -5)) throw new AssertionError("a wall with stairs behind it: the player went round to the stairs");
		}
		checkStart("OK broke=24 pos=", mcp.await(ctx, "tear_down", tearing), "a wall with stairs behind it");
	}

	/**
	 * Planks on both sides of a wall of stone that is too high to climb, 2 blocks across it from each other and 4 along it. Once they have taken down those on
	 * the other side, the player gets back only for what lies on the first one.
	 */
	private static void picksUpOnOneSideOfAWallBeforeTheOther(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 3);
		fill(ctx, server, new BlockPos(-10, FEET, 0), new BlockPos(10, FEET + 2, 0), "stone");
		for (int x = -6; x <= 6; x += 4) for (int z : new int[] {-1, 1}) placeAsGenerated(ctx, server, new BlockPos(x, FEET + 2, z), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe"));
		var tearing = mcp.send("tear_down", blocks("oak_planks at=-6..6,253,-1..1"));
		int side = 1;
		int changes = 0;
		while (!tearing.isDone()) {
			ctx.waitTick();
			int now = ctx.computeOnClient(mc -> Integer.signum(mc.player.getBlockZ()));
			if (now == -side) {
				side = now;
				changes++;
			}
		}
		String reply = mcp.await(ctx, "tear_down", tearing);
		checkStart("OK broke=8 pos=", reply, "planks on both sides of a wall");
		if (!reply.endsWith("\ngot\n- oak_planks n=8")) throw new AssertionError("planks on both sides of a wall: the player should have picked up all: " + reply);
		if (changes > 2) throw new AssertionError("planks on both sides of a wall: the player went around it " + changes + " times");
	}

	/** Nothing leads up there again, because the player carries no helper blocks. */
	private static void picksUpOnAHeightBeforeGoingDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		fill(ctx, server, new BlockPos(-4, FEET, -4), new BlockPos(4, FEET + 2, 4), "stone");
		fill(ctx, server, new BlockPos(-3, FEET + 3, 0), new BlockPos(3, FEET + 4, 0), "oak_planks");
		placeAsGenerated(ctx, server, new BlockPos(-8, FEET, 0), "oak_planks");
		GotoDriver.teleport(ctx, server, 0, FEET + 3, 2);
		carry(ctx, server, 0, List.of("iron_axe"));
		String reply = mcp.call(ctx, "tear_down", blocks("oak_planks at=-8..3,251..255,0"));
		checkStart("OK broke=15 pos=", reply, "planks on a height and at its foot");
		if (!reply.endsWith("\ngot\n- oak_planks n=15")) throw new AssertionError("planks on a height and at its foot: the player should have picked up all: " + reply);
	}

	/** The next call takes over the pillar on which the player stands. */
	private static void comesDownFromAHighPillarAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 11, 0), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe", "dirt 6"));
		JsonObject tower = blocks("oak_planks at=0,251..262,0");
		var tearing = mcp.send("tear_down", tower);
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(0, FEET + 11, 0)), 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "tear_down", tearing);
		checkStart("ERR PAUSED | the user paused you while taking down blocks at 0,251..262,0; so far broke=", paused, "pausing on a high pillar");
		if (!paused.contains("dirt n=6 at=")) throw new AssertionError("pausing on a high pillar: it should name the pillar of 6 blocks: " + paused);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK broke=", mcp.call(ctx, "tear_down", tower), "down from a high pillar");
		checkThere(server, "down from a high pillar");
		expectCarried(ctx, server, "dirt 6, iron_axe 1, oak_planks 12", "down from a high pillar");
	}

	/** As high as the hand gets from on top of three helper blocks. */
	private static void takesTheHelperBlocksAwayAgain(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 8, 0), "oak_planks");
		carry(ctx, server, 0, List.of("iron_shovel", "dirt 8"));
		checkStart("OK broke=1 pos=", mcp.call(ctx, "tear_down", blocks("oak_planks at=0,259,0")), "a block high up");
		checkThere(server, "after a block high up");
		expectCarried(ctx, server, "dirt 8, iron_shovel 1, oak_planks 1", "after a block high up");
	}

	/** Whose feet are in the slab, not on top of it. */
	private static void comesDownFromASlab(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 3, 3);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 6, 0), "cobblestone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 7, 0), "oak_slab");
		BlockScene.standAt(ctx, server, 0.5, FEET + 7.5, 0.5);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK broke=8 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=0,251..258,0\noak_slab at=0,251..258,0")), "a pole with a slab");
		checkThere(server, "after a pole with a slab");
	}

	/** Filled with cobblestone up to the top, 5 deep. The player stands beside it. */
	private static void leavesAWayOutOfATrench(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		RockScene.rock(server);
		fill(ctx, server, new BlockPos(0, Y - 4, 0), new BlockPos(0, Y, 2), "cobblestone");
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		JsonObject trench = blocks("cobblestone at=0,246..250,0..2");
		String reply = mcp.call(ctx, "tear_down", trench);
		checkStart("OK broke=", reply, "a trench");
		if (!reply.contains(" why=\"it is a part of the last way down or away from there\"")) throw new AssertionError("a trench: it should say that a way out is left, but was <" + reply + ">");
		mcp.call(ctx, "tear_down", trench);
		check("OK pos=5,251,5", mcp.call(ctx, "goto", GotoDriver.target(5, FEET, 5)), "out of the trench");
	}

	/** The light in it goes with the first block of the frame. The obsidian takes the only free slot, and the light none. */
	private static void takesDownALitPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-2, FEET, 0), new BlockPos(1, FEET + 4, 0), "obsidian");
		BlockPos low = new BlockPos(-1, FEET + 1, 0);
		BlockPos high = new BlockPos(0, FEET + 3, 0);
		fill(ctx, server, low, high, "nether_portal[axis=x] strict");
		List<String> items = new ArrayList<>(List.of("diamond_pickaxe"));
		while (items.size() < Inventory.INVENTORY_SIZE - 1) items.add("stone_sword");
		carry(ctx, server, 0, items);
		String light = mcp.call(ctx, "tear_down", blocks("nether_portal at=-1..0,252..254,0"));
		check("ERR NOT_TORN_DOWN | nothing was taken down, and 6 blocks are left: nether_portal n=6 at=-1..0,252..254,0 why=\"nothing breaks it, but it goes with the frame that it"
			+ " is in\"; you are at 0,251,-4 | hint=name the obsidian of its frame in blocks as well and call tear_down again", light, "only the light of a portal");
		checkStart("OK broke=14 pos=", mcp.call(ctx, "tear_down", blocks("obsidian at=-2..1,251..255,0")), "a lit portal");
		checkThere(server, "after a lit portal");
	}

	/** It comes off a moment after the last block is gone. */
	private static void picksUpWhatHungOnABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 1, 0), "cobblestone");
		server.runCommand("summon item_frame 0 " + FEET + " 1 {Facing:3b,block_pos:[I;0," + FEET + ",1],Item:{id:\"minecraft:diamond\",count:1}}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ItemFrame.class, new AABB(new BlockPos(0, FEET, 1))).size() == 1);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK broke=2 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=0,251..252,0")), "blocks with an item frame");
		expectCarried(ctx, server, "cobblestone 2, diamond 1, iron_pickaxe 1, item_frame 1", "after blocks with an item frame");
	}

	/** On this side of the wall. The other side is free. */
	private static void getsPastWhatHangsAndStandsInFront(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET + 1, 0), "cobblestone");
		server.runCommand("summon painting 0 " + (FEET + 1) + " -1 {facing:2b,block_pos:[I;0," + (FEET + 1) + ",-1],variant:\"minecraft:kebab\"}");
		server.runCommand("summon armor_stand 1.5 " + FEET + " -0.5");
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, new AABB(new BlockPos(0, FEET, 0)).inflate(2)).size() == 2);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK broke=6 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=-1..1,251..252,0")), "a wall behind a painting and an armor stand");
		expectCarried(ctx, server, "cobblestone 6, iron_pickaxe 1, painting 1", "after a wall behind a painting and an armor stand");
		server.runCommand("kill @e[type=armor_stand]");
	}

	/** In front of every block there is one, until those beside it are gone. */
	private static void getsPastItemFramesOnBothSides(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-4, FEET, 0), new BlockPos(4, FEET + 3, 0), "cobblestone");
		for (BlockPos pos : BlockPos.betweenClosed(-4, FEET, 0, 4, FEET + 3, 0)) {
			summonItemFrame(server, pos.north(), 2);
			summonItemFrame(server, pos.south(), 3);
		}
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ItemFrame.class, new AABB(new BlockPos(0, FEET, 0)).inflate(9)).size() == 72);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkStart("OK broke=36 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=-4..4,251..254,0")), "a wall with item frames on both sides");
		expectCarried(ctx, server, "cobblestone 36, iron_pickaxe 1, item_frame 72", "after a wall with item frames on both sides");
	}

	/** @param facing vanilla: 2 to the north, 3 to the south ({@code Direction}) */
	private static void summonItemFrame(TestServerContext server, BlockPos pos, int facing) {
		String at = pos.getX() + "," + pos.getY() + "," + pos.getZ();
		server.runCommand("summon item_frame " + at.replace(',', ' ') + " {Facing:" + facing + "b,block_pos:[I;" + at + "]}");
	}

	/** At the end of a tunnel, so that there is no other side. */
	private static void waitsForAMobInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET + 2, 7), "stone");
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, FEET + 1, 5), "air");
		fill(ctx, server, new BlockPos(0, FEET, 6), new BlockPos(0, FEET + 1, 6), "cobblestone");
		GotoDriver.teleport(ctx, server, 0, FEET, 2);
		BlockPos before = new BlockPos(0, FEET, 5);
		summonVillager(ctx, server, before);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		JsonObject end = blocks("cobblestone at=0,251..252,6");
		String reply = mcp.call(ctx, "tear_down", end);
		checkStart("ERR NOT_TORN_DOWN | nothing was taken down, and 2 blocks are left: cobblestone n=2 at=0,251..252,6 why=\"villager at 0,251,5 does not go away from in front of it\"",
			reply, "a mob that stays");
		checkEnd(" | hint=go on with something else; when that has gone away, call tear_down again with the same arguments", reply, "a mob that stays");
		var tearing = mcp.send("tear_down", end);
		ctx.waitTicks(20);
		removeVillager(ctx, server, before);
		checkStart("OK broke=2 pos=", mcp.await(ctx, "tear_down", tearing), "a mob that goes away");
	}

	/** The sand comes down when the block below it goes, and is dug where it lies then. */
	private static void countsWhatFallsOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 2, 0), "oak_planks");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 3, 0), "sand");
		carry(ctx, server, 0, List.of("iron_shovel"));
		checkStart("OK broke=2 pos=", mcp.call(ctx, "tear_down", natural("oak_planks at=0,251..254,0\nsand at=0,251..254,0")), "sand on a block");
		checkThere(server, "after sand on a block");
	}

	/** The planks have a gap beside them, because the cobweb would catch what they drop. */
	private static void leavesWhatItHasNoToolFor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		placeAsGenerated(ctx, server, new BlockPos(-1, FEET, 0), "cobblestone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "snow_block");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET, 0), "cobweb");
		placeAsGenerated(ctx, server, new BlockPos(3, FEET, 0), "oak_planks");
		carry(ctx, server, 0, List.of());
		String nothing = "with what you carry, it would break and drop nothing; it takes a ";
		String reply = mcp.call(ctx, "tear_down", natural("snow_block at=-1..3,251,0\ncobblestone at=-1..3,251,0\ncobweb at=-1..3,251,0\noak_planks at=-1..3,251,0"));
		checkStart("OK broke=1 left=3 pos=", reply, "blocks that need a tool");
		checkEnd("\nleft\n- cobblestone at=-1,251,0 why=\"" + nothing + "wooden_pickaxe or a better one\"\n- snow_block at=0,251,0 why=\"" + nothing
			+ "wooden_shovel or a better one\"\n- cobweb at=1,251,0 why=\"" + nothing + "wooden_sword or a better one\"", reply, "blocks that need a tool");
		checkEnd(" | hint=craft a wooden_shovel or a better one" + AGAIN + ", or leave it there", mcp.call(ctx, "tear_down", natural("snow_block at=0,251,0")), "snow by hand");
	}

	/**
	 * Planks appear while the player digs others, so they count as dropped. They lie on two blocks, at the far end of a niche, so that the player walks there
	 * and then sneaks closer. But they reach so high only once they stand upright again.
	 */
	private static void picksUpWhatLiesHighUpAndFarIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		BlockPos niche = new BlockPos(0, FEET + 2, 1);
		fill(ctx, server, niche.offset(-1, -2, 0), niche.offset(1, 1, 1), "stone");
		placeAsGenerated(ctx, server, niche, "air");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, -2), "oak_planks");
		carry(ctx, server, 0, List.of());
		var tearing = mcp.send("tear_down", blocks("oak_planks at=0,251,-2"));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		server.runCommand("summon item 0.5 " + niche.getY() + " 1.875 {Item:{id:oak_planks}}");
		String reply = mcp.await(ctx, "tear_down", tearing);
		checkStart("OK broke=1 pos=", reply, "planks in front of a niche");
		checkEnd("\ngot\n- oak_planks n=2", reply, "planks in front of a niche");
	}

	private static void leavesLogsUnlessTheAiSaysSo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-2, FEET, 0), new BlockPos(2, FEET + 1, 0), "oak_log");
		fill(ctx, server, new BlockPos(-2, FEET + 2, 0), new BlockPos(2, FEET + 2, 0), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe"));
		String wall = "oak_log at=-2..2,251..253,0\noak_planks at=-2..2,251..253,0";
		String reply = mcp.call(ctx, "tear_down", blocks(wall));
		checkStart("OK broke=5 left=10 pos=", reply, "a log wall");
		checkEnd(" hint=\"leave what belongs to the ground or to a tree; to take down the others, call tear_down with natural=true and lines for only these\"\ngot\n- oak_planks n=5"
			+ "\nleft\n- oak_log n=10 at=-2..2,251..252,0 why=\"" + NATURAL + "\"", reply, "a log wall");
		checkThere(server, "after a log wall", "oak_log at=-2..2,251..252,0");
		checkStart("OK broke=10 pos=", mcp.call(ctx, "tear_down", natural(wall)), "a log wall with natural=true");
		checkThere(server, "after a log wall with natural=true");
	}

	private static void leavesWhatHoldsWaterBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -5, 0);
		fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, FEET + 1, 1), "cobblestone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 1, 0), "air");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET, 0), "water");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "tear_down", blocks("cobblestone at=-1..1,251..252,-1..1\nwater at=0,251,0"));
		checkStart("OK broke=12 left=5 pos=", reply, "a well");
		checkEnd(" hint=\"place a block such as dirt into that water or lava with place_block" + AGAIN + ", or leave it there\"\ngot\n- cobblestone n=12\nleft\n"
			+ "- cobblestone n=4 at=0,251,-1;-1,251,0;1,251,0;0,251,1 why=\"water is beside it, which would flow out\"\n- water at=0,251,0 why=\"tear_down takes away no water\"", reply, "a well");
		checkThere(server, "after a well", "cobblestone at=0,251,-1;-1,251,0;1,251,0;0,251,1", "water at=0,251,0");
	}

	/** Three blocks of it on the floor, and a roof over nothing but air. Only the roof leaves no water. In creative mode no ice does. */
	private static void leavesIceThatWouldBecomeWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET, 0), "ice");
		fill(ctx, server, new BlockPos(-1, FEET + 2, 0), new BlockPos(1, FEET + 2, 0), "ice");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "tear_down", blocks("ice at=-1..1,251..253,0"));
		checkStart("OK broke=3 left=3 pos=", reply, "ice");
		checkEnd(" hint=\"take it up with break_block and enchantment=silk_touch, which leaves no water, or leave it there\"\nleft\n"
			+ "- ice n=3 at=-1..1,251,0 why=\"water would be left in its place, which would flow out\"", reply, "ice");
		checkThere(server, "after ice", "ice at=-1..1,251,0");
		gameMode(ctx, server, GameType.CREATIVE);
		checkStart("OK broke=3 pos=", mcp.call(ctx, "tear_down", blocks("ice at=-1..1,251,0")), "ice in creative mode");
		checkThere(server, "after ice in creative mode");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void leavesWhatCarriesSomethingElse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -4);
		fill(ctx, server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET + 1, 0), "cobblestone");
		placeAsGenerated(ctx, server, new BlockPos(0, FEET + 1, -1), "wall_torch[facing=north]");
		placeAsGenerated(ctx, server, new BlockPos(1, FEET + 2, 0), "poppy");
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String reply = mcp.call(ctx, "tear_down", blocks("cobblestone at=-1..1,251..252,0"));
		checkStart("OK broke=5 left=1 pos=", reply, "a wall with a torch");
		checkEnd("\nleft\n- cobblestone at=0,252,0 why=\"wall_torch at 0,252,-1 would come off or down with it\"", reply, "a wall with a torch");
		checkThere(server, "after a wall with a torch", "cobblestone at=0,252,0", "wall_torch at=0,252,-1");
	}

	/** The two halves come off together, so a line with open for either of them holds for both. */
	private static void leavesADoorOfWhichOneHalfIsToStay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int stays : new int[] {FEET, FEET + 1}) {
			int named = stays == FEET ? FEET + 1 : FEET;
			String when = "a door whose half at y=" + stays + " is to stay";
			build(ctx, server, 0, -4);
			fill(ctx, server, new BlockPos(1, FEET, 0), new BlockPos(1, FEET + 1, 0), "cobblestone");
			placeDoor(ctx, server, new BlockPos(0, FEET, 0), "oak_door", "facing=south");
			carry(ctx, server, 0, List.of("iron_pickaxe"));
			String reply = mcp.call(ctx, "tear_down", blocks("cobblestone at=0..1,251..252,0 oak_door at=0..1,251..252,0 open at=0," + stays + ",0"));
			checkStart("OK broke=2 left=1 pos=", reply, when);
			checkEnd("\nleft\n- oak_door at=0," + named + ",0 why=\"oak_door at 0," + stays + ",0 would come off or down with it\"", reply, when);
			checkThere(server, when, "oak_door[facing=south] at=0,251,0");
			checkStart("OK broke=1 pos=", mcp.call(ctx, "tear_down", blocks("oak_door at=0," + named + ",0")), "one half of a door alone");
			checkThere(server, "after one half of a door alone");
		}
	}

	/** The sand is not in the list, so it only comes down. */
	private static void letsNothingFallOnThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		fill(ctx, server, new BlockPos(-1, FEET + 3, -1), new BlockPos(1, FEET + 3, 1), "oak_planks");
		fill(ctx, server, new BlockPos(-1, FEET + 4, -1), new BlockPos(1, FEET + 4, 1), "sand");
		carry(ctx, server, 0, List.of("iron_axe"));
		checkStart("OK broke=9 pos=", mcp.call(ctx, "tear_down", blocks("oak_planks at=-1..1,254,-1..1")), "a ceiling with sand on it");
		checkThere(server, "after a ceiling with sand on it", "sand at=-1..1,251,-1..1");
		if (!server.computeOnServer(s -> player(s).getHealth() == player(s).getMaxHealth())) throw new AssertionError("a ceiling with sand on it: the player should not be hurt");
	}

	/** It has room for two more of 64 cobblestones. Glass drops nothing, so it needs none. */
	private static void stopsBeforeAnythingIsLeftBehind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		fill(ctx, server, new BlockPos(-2, FEET, 0), new BlockPos(2, FEET, 0), "cobblestone");
		fill(ctx, server, new BlockPos(-2, FEET + 1, 0), new BlockPos(2, FEET + 1, 0), "glass");
		List<String> items = new ArrayList<>(Collections.nCopies(36, "stick 64"));
		items.set(0, "iron_pickaxe");
		items.set(1, "cobblestone 62");
		carry(ctx, server, 0, items);
		JsonObject wall = blocks("cobblestone at=-2..2,251..252,0\nglass at=-2..2,251..252,0");
		checkStart("OK broke=7 left=3 stopped=inventory_full pos=", mcp.call(ctx, "tear_down", wall), "with room for two");
		expectCarried(ctx, server, "cobblestone 64, iron_pickaxe 1, stick 2176", "with room for two");
		String full = mcp.call(ctx, "tear_down", wall);
		checkStart("ERR NOT_TORN_DOWN | nothing was taken down, and 3 blocks are left: ", full, "with a full inventory");
		checkEnd(" | hint=put things into a chest or drop some" + AGAIN, full, "with a full inventory");
	}

	private static void needsNoRoomInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		fill(ctx, server, new BlockPos(-2, FEET, 0), new BlockPos(2, FEET, 0), "cobblestone");
		carry(ctx, server, 0, Collections.nCopies(36, "stick 64"));
		gameMode(ctx, server, GameType.CREATIVE);
		checkStart("OK broke=5 pos=", mcp.call(ctx, "tear_down", blocks("cobblestone at=-2..2,251,0")), "with a full inventory in creative mode");
	}

	private static void goesOnAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, -4, 0);
		fill(ctx, server, new BlockPos(-2, FEET, -1), new BlockPos(2, FEET, 1), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe"));
		JsonObject floor = blocks("oak_planks at=-2..2,251,-1..1");
		var tearing = mcp.send("tear_down", floor);
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-2, FEET, -1, 2, FEET, 1).filter(mc.level::isEmptyBlock).count() >= 4);
		check("ERR BUSY | already taking blocks down | hint=call it again when the other call has answered", mcp.call(ctx, "build", blocks("dirt at=0,252,0")), "building meanwhile");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "tear_down", tearing);
		checkStart("ERR PAUSED | the user paused you while taking down blocks at -2..2,251,-1..1; so far broke=", paused, "pausing in the middle");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK broke=", mcp.call(ctx, "tear_down", floor), "after a pause");
		checkThere(server, "after a pause");
		expectCarried(ctx, server, "iron_axe 1, oak_planks 15", "after a pause");
	}

	private static void tellsThatTheBuildingIsStillRemembered(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(1, FEET, 0), "oak_planks");
		carry(ctx, server, 0, List.of("iron_axe"));
		JsonObject counting = blocks("oak_planks at=0..4,251,0");
		counting.addProperty("only_count", true);
		checkStart("OK blocks=5 left=3", mcp.call(ctx, "build", counting), "a building to remember");
		String reply = mcp.call(ctx, "tear_down", blocks("oak_planks at=0..1,251,0"));
		checkStart("OK broke=2 pos=", reply, "a part of a building");
		checkEnd("\nunfinished_build at=0..4,251,0 dim=minecraft:overworld still_remembered=true hint=\"to no longer remember it, call build with only forget=true; to go on with it, call"
			+ " build without blocks\"", reply, "a part of a building");
		checkStart("OK forgotten=true", mcp.call(ctx, "build", flag("forget")), "the building");
	}

	private static void tellsThatNothingOfItStands(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		placeAsGenerated(ctx, server, new BlockPos(2, FEET, 0), "oak_planks");
		carry(ctx, server, 0, List.of());
		check("OK broke=0 none_there=true pos=0,251,0", mcp.call(ctx, "tear_down", blocks("cobblestone at=-3..3,251..254,-3..3")), "a house that is gone");
		check("ERR INVALID_ARGUMENT | there is no block cobbelstone | hint=write the id of the block, as inspect_area tells it",
			mcp.call(ctx, "tear_down", blocks("cobbelstone at=0,251,0")), "a block that does not exist");
	}
}
