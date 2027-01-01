package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import wayfarer.client.PauseControls;
import wayfarer.client.road.Torches;
import wayfarer.core.road.RoadProgress;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.awaitWhileConfirmed;
import static wayfarer.gametest.BlockScene.awaitWhileUndone;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.ABOVE;
import static wayfarer.gametest.RockScene.CORNER;
import static wayfarer.gametest.RockScene.DEPTH;
import static wayfarer.gametest.RockScene.OPPOSITE;
import static wayfarer.gametest.RockScene.SIDE;
import static wayfarer.gametest.RockScene.SOUTH;
import static wayfarer.gametest.RockScene.TUNNEL;
import static wayfarer.gametest.RockScene.TUNNEL_LENGTH;
import static wayfarer.gametest.RockScene.checkCount;
import static wayfarer.gametest.RockScene.checkTunnelIsLit;
import static wayfarer.gametest.RockScene.count;
import static wayfarer.gametest.RockScene.fill;
import static wayfarer.gametest.RockScene.rock;
import static wayfarer.gametest.RockScene.tunnel;

/**
 * {@code make_path} in a rock high in the air: it digs a way out of a pit that can be walked in both directions, goes around lava
 * and blocks that do not break or that hold up a torch, digs plants that are in front, walks on out of a fire, puts out those in the way, places a bridge 3 blocks wide over a gap and
 * over a lake and a wide sea of lava, says when there are no blocks for one, lights a dark tunnel and gets back into it at a torch, answers after a part of a long way, leaves alone what a player has built,
 * and stops when paused.
 * Which way it takes is not checked, only what holds for every good one.
 */
public class MakePathGameTest implements FabricClientGameTest {
	/** Too deep to jump out, and for a fall that does not hurt. */
	private static final int PIT = 6;
	private static final BlockPos BOTTOM = new BlockPos(0, FEET - PIT, 0);
	private static final BlockPos BESIDE_THE_PIT = new BlockPos(6, FEET, 0);
	/** From here to there the rock is cut through from side to side: wider than the 4 blocks that a running jump gets across. */
	private static final int GAP = 3;
	private static final int GAP_END = 8;
	private static final BlockPos BEFORE_THE_GAP = new BlockPos(0, FEET, 0);
	private static final BlockPos BEHIND_THE_GAP = new BlockPos(0, FEET, GAP_END + 3);
	/** Longer than stone takes with a wooden pickaxe (23 ticks). */
	private static final int SETTLE_TICKS = 40;
	/** At the end of the reply when the player has only walked. */
	static final String WAS_OPEN = " hint=\"this way was open, goto walks it as well; also to get back, call goto first, and make_path when goto finds no way\"";
	private static final String GO_ON_OTHERWISE = " | hint=call make_path to that nearest place, then break_block what is not natural in the way, or place_block"
		+ " where a floor is missing; when that fails too, make the path to a place more than 16 blocks to one side first";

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
			climbsOutOfAPit(ctx, server, mcp);
			digsWithTheServerNearby(ctx, server, mcp);
			goesAroundLavaInTheRock(ctx, server, mcp);
			goesAroundABlockThatDoesNotBreak(ctx, server, mcp);
			goesAroundABlockWithATorchOnIt(ctx, server, mcp);
			digsThePlantInFrontFirst(ctx, server, mcp);
			setsOutFromAPortal(ctx, server, mcp);
			walksOnOutOfAFire(ctx, server, mcp);
			putsOutFires(ctx, server, mcp);
			bridgesAGap(ctx, server, mcp);
			bridgesAGapWithStoneOfOtherDimensions(ctx, server, mcp);
			tellsToGetBlocksForAGap(ctx, server, mcp);
			bridgesAGapWithoutBlocksInCreativeMode(ctx, server, mcp);
			tellsWhyABlockCannotBePlaced(ctx, server, mcp);
			widensTheRoadAtATargetInGrass(ctx, server, mcp);
			bridgesALakeOfLava(ctx, server, mcp);
			bridgesASeaOfLava(ctx, server, mcp);
			lightsADarkTunnel(ctx, server, mcp);
			joinsAWayAtATorch(ctx, server, mcp);
			goesOnWhenATorchIsTakenBack(ctx, server, mcp);
			answersAfterAPartOfALongWay(ctx, server, mcp);
			staysWithinTheBorder(ctx, server, mcp);
			saysWhatIsAtTheTarget(ctx, server, mcp);
			leavesAloneWhatPlayersBuild(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
		}
	}

	/** Then {@code goto}, which never digs, takes the player down to the bottom and up again: the way is there for any player. */
	private static void climbsOutOfAPit(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkArrived(BESIDE_THE_PIT, makePath(ctx, mcp, BESIDE_THE_PIT), "out of a pit");
		checkKeyboard(ctx, "out of a pit");
		for (BlockPos end : List.of(BOTTOM, BESIDE_THE_PIT)) {
			GotoDriver.check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), "along the way out of a pit");
		}
	}

	/** Then the player begins with a block in the same tick in which the one before is done. */
	private static void digsWithTheServerNearby(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		checkArrived(BESIDE_THE_PIT, awaitWhileConfirmed(ctx, mcp, "make_path", mcp.send("make_path", target(BESIDE_THE_PIT)), CORNER, OPPOSITE),
			"with the server nearby");
	}

	/** Through a wall as wide as the rock, with lava in the middle of the straight way. */
	private static void goesAroundLavaInTheRock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		BlockPos lava = new BlockPos(0, FEET + 1, wall + 2);
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall + 4), "stone");
		BlockScene.place(ctx, server, lava, "lava");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 7);
		checkArrived(behind, makePath(ctx, mcp, behind), "through a wall with lava in it");
		waitForLava(ctx, server);
		expectOnServer(server, lava, "lava", "in the wall");
		checkCount(server, Blocks.LAVA, 1, "lava should not flow");
	}

	/** Straight on through a wall, where one block comes back each time that it is dug. */
	private static void goesAroundABlockThatDoesNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		BlockPos kept = new BlockPos(0, FEET + 1, wall);
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(kept).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 3);
		checkArrived(behind, awaitWhileUndone(ctx, mcp, "make_path", mcp.send("make_path", target(behind)), kept), "past a block that comes back");
	}

	/** Straight on through a wall, where the block at the height of the head has a torch on its far side, as at a room with light. */
	private static void goesAroundABlockWithATorchOnIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		BlockPos torch = new BlockPos(0, FEET + 1, wall + 1);
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		BlockScene.place(ctx, server, torch, "wall_torch[facing=south]");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 3);
		checkArrived(behind, makePath(ctx, mcp, behind), "past a block with a torch on it");
		expectOnServer(server, torch, "wall_torch", "on the block that holds it");
	}

	/**
	 * Through a wall that is all covered with vines, which a player walks through but cannot reach through. Below it there are planks,
	 * which keep the player from digging a way under it.
	 */
	private static void digsThePlantInFrontFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		fill(server, new BlockPos(-SIDE, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		fill(server, new BlockPos(-SIDE, FEET, wall - 1), new BlockPos(SIDE, Y + ABOVE, wall - 1), "vine[south=true]");
		fill(server, new BlockPos(-SIDE, Y - DEPTH, wall), new BlockPos(SIDE, Y, wall), "oak_planks");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET, wall - 1)).is(Blocks.VINE));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		BlockPos behind = new BlockPos(0, FEET, wall + 3);
		checkArrived(behind, makePath(ctx, mcp, behind), "through a wall behind vines");
	}

	/** As after coming to the Nether, with rock right in front of the portal. */
	private static void setsOutFromAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		fill(server, new BlockPos(-SIDE, FEET, 1), new BlockPos(SIDE, Y + ABOVE, 1), "stone");
		portal(ctx, server, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		teleport(ctx, server, 0, FEET, 0);
		BlockPos outside = new BlockPos(0, FEET, 4);
		checkArrived(outside, makePath(ctx, mcp, outside), "out of a portal");
	}

	/** The fire comes to where the player is on the way, as from the fireball of a blaze. Slowly, so that they are still there then. */
	private static void walksOnOutOfAFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a slowness infinite 3");
		ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
		BlockPos on = new BlockPos(0, FEET, 2);
		BlockPos end = new BlockPos(0, FEET, 6);
		var making = mcp.send("make_path", target(end));
		ctx.waitFor(mc -> mc.player.blockPosition().equals(on));
		BlockScene.place(ctx, server, on, "fire");
		if (!ctx.computeOnClient(mc -> mc.player.blockPosition().equals(on))) throw new AssertionError("the fire should come to where the player is");
		check("OK pos=" + text(end) + WAS_OPEN, mcp.await(ctx, "make_path", making), "with a fire on the way");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
	}

	/** One on open ground, three between walls that the player could climb with the blocks they carry, and one that comes when they are on the way. */
	private static void putsOutFires(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos end = new BlockPos(0, FEET, 10);
		rock(server);
		light(server, 5, 5);
		putsOut(ctx, server, mcp.send("make_path", setOutTo(ctx, server, end)), mcp, end, 1, "on open ground");
		rock(server);
		for (int x : new int[] {-1, 1}) fill(server, new BlockPos(x, FEET, -2), new BlockPos(x, FEET + 1, SOUTH), "obsidian");
		light(server, 5, 7);
		putsOut(ctx, server, mcp.send("make_path", setOutTo(ctx, server, end)), mcp, end, 3, "between walls");
		rock(server);
		var making = mcp.send("make_path", setOutTo(ctx, server, end));
		ctx.waitFor(mc -> mc.player.getZ() > 2);
		light(server, 7, 7);
		putsOut(ctx, server, making, mcp, end, 1, "that comes later");
	}

	/** Fires in a row to the south, on ground on which they do not go out. */
	private static void light(TestServerContext server, int from, int to) {
		fill(server, new BlockPos(0, Y, from), new BlockPos(0, Y, to), "netherrack");
		fill(server, new BlockPos(0, FEET, from), new BlockPos(0, FEET, to), "fire");
	}

	private static JsonObject setOutTo(ClientGameTestContext ctx, TestServerContext server, BlockPos end) {
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 32"));
		return target(end);
	}

	private static void putsOut(ClientGameTestContext ctx, TestServerContext server, CompletableFuture<HttpResponse<String>> making, McpTestClient mcp, BlockPos end, int fires, String when) {
		check("OK pos=" + text(end) + " dug=" + fires, mcp.await(ctx, "make_path", making), "through fire " + when);
		checkCount(server, Blocks.FIRE, 0, "fires " + when);
		// Who touches one burns for 8 seconds, which is longer than the way.
		if (ctx.computeOnClient(mc -> mc.player.isOnFire())) throw new AssertionError("through fire " + when + ": the player should not touch it");
	}

	/** Then {@code goto}, which never places a block, takes the player back over the bridge and there again. */
	private static void bridgesAGap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Deep enough that no step goes down there, and not too deep to count as something that hurts.
		gap(ctx, server, Y - 3);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		int lava = count(server, Blocks.LAVA);
		checkBridged(makePath(ctx, mcp, BEHIND_THE_GAP), "over a gap");
		checkBridge(server, Blocks.COBBLESTONE);
		waitForLava(ctx, server);
		checkCount(server, Blocks.LAVA, lava, "lava below a bridge should not flow");
		for (BlockPos end : List.of(BEFORE_THE_GAP, BEHIND_THE_GAP)) {
			GotoDriver.check("OK pos=" + text(end), mcp.call(ctx, "goto", target(end)), "over a bridge");
		}
	}

	/** With what digging brings in basalt deltas and in the end, where there is hardly any other stone. It takes 18 blocks, so some of each. */
	private static void bridgesAGapWithStoneOfOtherDimensions(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y - 3);
		carry(ctx, server, 0, List.of("iron_pickaxe", "basalt 6", "blackstone 6", "end_stone 64"));
		checkBridged(makePath(ctx, mcp, BEHIND_THE_GAP), "with stone of other dimensions");
		checkBridge(server, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.END_STONE);
		checkCount(server, Blocks.BASALT, 6, "basalt in the bridge");
		checkCount(server, Blocks.BLACKSTONE, 6, "blackstone in the bridge");
	}

	private static void tellsToGetBlocksForAGap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y - 3);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		int air = count(server, Blocks.AIR);
		check("ERR NO_PATH | no way to " + text(BEHIND_THE_GAP) + " by walking, digging and placing; the nearest place it can get to is "
			+ text(new BlockPos(0, FEET, GAP - 1)) + "; what it left alone, not always in the way: blocks that are not natural, places without a"
			+ " floor, for which you carry too few blocks | hint=get more blocks to place (cobblestone, cobbled_deepslate, andesite, diorite, granite, tuff,"
			+ " basalt, blackstone, end_stone, dirt, netherrack), then"
			+ " call make_path again; when that fails too, pick another target", makePath(ctx, mcp, BEHIND_THE_GAP), "without blocks");
		checkCount(server, Blocks.AIR, air, "nothing should be dug or placed");
	}

	private static void bridgesAGapWithoutBlocksInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y - 3);
		carry(ctx, server, 0, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		checkBridged(makePath(ctx, mcp, BEHIND_THE_GAP), "over a gap in creative mode");
		checkBridge(server, Blocks.COBBLESTONE);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** In a portal on a ledge 1 block wide, where the portal is in front of every place for a floor. */
	private static void tellsWhyABlockCannotBePlaced(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y - 3);
		int ledge = GAP - 1;
		fill(server, new BlockPos(-SIDE, Y - 2, -SIDE), new BlockPos(SIDE, Y, ledge - 1), "air");
		portal(ctx, server, ledge);
		teleport(ctx, server, 0, FEET, ledge);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		check("ERR NO_PATH | no way to " + text(BEHIND_THE_GAP) + " by walking, digging and placing; the nearest place it can get to is "
			+ text(new BlockPos(0, FEET, ledge)) + "; what it left alone, not always in the way: blocks that you cannot break; one block could not be"
			+ " placed: you would have to lean out over the edge to see where to place it, and into nether_portal at " + text(new BlockPos(0, FEET, ledge))
			+ GO_ON_OTHERWISE,
			makePath(ctx, mcp, BEHIND_THE_GAP), "out of a portal on a ledge");
	}

	/** At the edge of the gap: the grass is dug, because it can hide where to click, and then the block beyond the edge placed. */
	private static void widensTheRoadAtATargetInGrass(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y - 3);
		BlockPos edge = new BlockPos(0, FEET, GAP - 1);
		BlockScene.place(ctx, server, edge.below(), "grass_block");
		BlockScene.place(ctx, server, edge, "short_grass");
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		check("OK pos=" + text(edge) + " dug=1 placed=1", makePath(ctx, mcp, edge), "to the edge of a gap");
		expectOnServer(server, edge.below().south(), "cobblestone", "beyond the edge");
	}

	/**
	 * Under planks that leave room for a player and no more, so that the blocks have to go into the lava itself. From the planks hangs
	 * moss at the height of the eyes, which hides where to click.
	 */
	private static void bridgesALakeOfLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gap(ctx, server, Y);
		fill(server, new BlockPos(-SIDE, FEET + 2, GAP), new BlockPos(SIDE, Y + ABOVE, GAP_END), "oak_planks");
		fill(server, new BlockPos(-SIDE, FEET + 1, GAP), new BlockPos(SIDE, FEET + 1, GAP_END), "pale_hanging_moss");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET + 1, GAP_END)).is(Blocks.PALE_HANGING_MOSS));
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64"));
		checkBridged(makePath(ctx, mcp, BEHIND_THE_GAP), "over a lake of lava");
		checkBridge(server, Blocks.COBBLESTONE);
		waitForLava(ctx, server);
		int flowing = server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(CORNER, OPPOSITE).map(pos -> s.overworld().getFluidState(pos))
			.filter(fluid -> !fluid.isEmpty() && !fluid.isSource()).count());
		if (flowing > 0) throw new AssertionError("the lava of a lake should not flow, but it does in " + flowing + " places");
	}

	/**
	 * So wide to each side and so far across that nothing but a bridge leads over it, and that whoever looks from its shore, or from the middle of the
	 * bridge, does not see how it ends. All around it is made of what a road does not dig, and there are more blocks than the bridge takes.
	 */
	private static void bridgesASeaOfLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int side = 16;
		int end = GAP + 33;
		BlockPos behind = new BlockPos(0, FEET, end + 2);
		fill(server, CORNER, new BlockPos(SIDE, Y, GAP - 1), "oak_planks");
		fill(server, new BlockPos(-side - 1, Y - 1, GAP - 1), new BlockPos(side + 1, Y, end + 4), "oak_planks");
		fill(server, new BlockPos(-side, Y, GAP), new BlockPos(side, Y, end), "lava");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(side, Y, end)).is(Blocks.LAVA));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 64", "cobblestone 64", "cobblestone 64"));
		checkBridged(behind, makePath(ctx, mcp, behind), "over a sea of lava");
		fill(server, new BlockPos(-side, Y, GAP), new BlockPos(side, Y + ABOVE, end), "air");
		fill(server, new BlockPos(-side - 1, Y - 1, GAP - 1), new BlockPos(side + 1, Y, end + 4), "air");
	}

	/** Straight on through the rock, with more torches than it takes. */
	private static void lightsADarkTunnel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		tunnel(ctx, server, 1);
		carry(ctx, server, 0, List.of("iron_pickaxe", "torch 5"));
		BlockPos end = TUNNEL.south(TUNNEL_LENGTH - 1);
		check("OK pos=" + text(end) + " dug=" + 2 * (TUNNEL_LENGTH - 1) + " torches=2", makePath(ctx, mcp, end), "through the dark");
		checkTunnelIsLit(server);
	}

	/** From a hole in the rock beside the tunnel of the scenario before, to the torch that {@code find_blocks} names, and on along the tunnel. */
	private static void joinsAWayAtATorch(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos torch = TUNNEL.south(Torches.LIGHT);
		BlockPos hole = torch.offset(-5, 0, -4);
		fill(server, hole, hole.above(), "air");
		teleport(ctx, server, hole.getX(), hole.getY(), hole.getZ());
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		JsonObject blocks = new JsonObject();
		blocks.addProperty("blocks", "torch");
		String found = mcp.call(ctx, "find_blocks", blocks);
		if (!found.contains("- torch n=2 pos=" + text(torch) + " ")) throw new AssertionError("the nearest torch should be at " + text(torch) + ": " + found);
		checkArrived(torch, makePath(ctx, mcp, torch), "to a torch");
		check("OK pos=" + text(TUNNEL), mcp.call(ctx, "goto", target(TUNNEL)), "along the tunnel with the torch");
		checkTunnelIsLit(server);
	}

	/** As on a server that does not allow it: the player digs on, and does not try it again and again. */
	private static void goesOnWhenATorchIsTakenBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		tunnel(ctx, server, 1);
		carry(ctx, server, 0, List.of("iron_pickaxe", "torch 5"));
		BlockPos end = TUNNEL.south(3);
		check("OK pos=" + text(end) + " dug=6", awaitWhileUndone(ctx, mcp, "make_path", mcp.send("make_path", target(end)), TUNNEL), "without its torch");
	}

	private static void answersAfterAPartOfALongWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int end = RoadProgress.MAX_DISTANCE + 14;
		fill(server, new BlockPos(SIDE, Y, -1), new BlockPos(end, Y, 1), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(end, Y, 0)).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
		String answer = makePath(ctx, mcp, new BlockPos(end, FEET, 0));
		int x = ctx.computeOnClient(mc -> mc.player.getBlockX());
		if (x <= RoadProgress.MAX_DISTANCE) throw new AssertionError("make_path on a long way ended at x=" + x + ": " + answer);
		check("OK pos=" + text(new BlockPos(x, FEET, 0)) + " left=" + (end - x), answer, "on a long way");
	}

	/** A wall across the rock that does not break within the border, and would beyond it. */
	private static void staysWithinTheBorder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		int wall = 3;
		int border = 6;
		fill(server, new BlockPos(-SIDE, Y - DEPTH, wall), new BlockPos(border - 1, Y + ABOVE, wall), "bedrock");
		fill(server, new BlockPos(border, FEET, wall), new BlockPos(SIDE, Y + ABOVE, wall), "stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(SIDE, Y + ABOVE, wall)).is(Blocks.STONE));
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		GotoDriver.border(ctx, server, 2 * border);
		BlockPos behind = new BlockPos(0, FEET, border - 1);
		check("ERR NO_PATH | no way to " + text(behind) + " by walking, digging and placing; the nearest place it can get to is "
			+ text(new BlockPos(0, FEET, wall - 1)) + "; what it left alone, not always in the way: blocks that you cannot break, places without a"
			+ " floor, for which you carry too few blocks | hint=get more blocks to place (cobblestone, cobbled_deepslate, andesite, diorite, granite, tuff,"
			+ " basalt, blackstone, end_stone, dirt, netherrack), then"
			+ " call make_path again; when that fails too, pick another target", makePath(ctx, mcp, behind), "behind a wall as wide as the world");
		BlockPos beyond = new BlockPos(0, FEET, -border - 1);
		check("ERR NO_PATH | " + text(beyond) + " is beyond the border of the world | hint=call get_surroundings to look around, then pick another target",
			makePath(ctx, mcp, beyond), "beyond the border");
		GotoDriver.noBorder(ctx, server);
	}

	/** Without that, it would look for a way around the block in vain. The one in the rock beside it leads there. */
	private static void saysWhatIsAtTheTarget(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		BlockPos target = new BlockPos(0, Y - 3, 4);
		place(ctx, server, target.above(), "oak_planks");
		teleport(ctx, server, 0, FEET, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		String at = " | hint=call make_path with a place beside it as the target";
		check("ERR NO_PATH | no way ends at " + text(target) + ", because oak_planks at " + text(target.above()) + " is in that place, and make_path digs only natural blocks"
			+ at + "; when you want to stand in its place, call break_block for it from there", makePath(ctx, mcp, target), "to planks at the height of the head");
		place(ctx, server, target, "bedrock");
		check("ERR NO_PATH | no way ends at " + text(target) + ", because bedrock at " + text(target) + " is in that place, and you cannot break it" + at, makePath(ctx, mcp, target), "to bedrock");
		BlockPos beside = target.north();
		String way = makePath(ctx, mcp, beside);
		if (!way.startsWith("OK pos=" + text(beside) + " dug=")) throw new AssertionError("make_path to beside the bedrock: " + way);
	}

	private static void leavesAloneWhatPlayersBuild(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		rock(server);
		teleport(ctx, server, 0, FEET, 0);
		// All around, with the floor and the ceiling, and room for one place to each side of the player.
		fill(server, new BlockPos(-2, Y, -2), new BlockPos(2, Y + 4, 2), "oak_planks hollow");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, 0)).is(Blocks.OAK_PLANKS));
		carry(ctx, server, 0, List.of("iron_axe", "iron_pickaxe", "cobblestone 64"));
		placeDoor(ctx, server, new BlockPos(0, FEET, 2), "oak_door", "facing=south,open=true");
		int planks = count(server, Blocks.OAK_PLANKS);
		BlockPos outside = new BlockPos(0, FEET, SOUTH);
		check("ERR NO_PATH | no way to " + text(outside) + " by walking, digging and placing; the nearest place it can get to is "
			+ text(new BlockPos(0, FEET, 1)) + "; what it left alone, not always in the way: blocks that are not natural"
			+ GO_ON_OTHERWISE, makePath(ctx, mcp, outside), "out of a house of planks with an open door");
		checkCount(server, Blocks.OAK_PLANKS, planks, "no planks should be broken");
		teleport(ctx, server, 0, FEET, 2);
		check("ERR NO_PATH | you are in a doorway, and make_path leads around doors | hint=call goto to a place in front of the door or behind it first, then"
			+ " call it again", makePath(ctx, mcp, outside), "from a doorway");
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pit(ctx, server);
		carry(ctx, server, 0, List.of("wooden_pickaxe"));
		var making = mcp.send("make_path", target(BESIDE_THE_PIT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		int stone = count(server, Blocks.STONE);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "make_path", making);
		String prefix = "ERR PAUSED | the user paused you while making a path to " + text(BESIDE_THE_PIT) + ", at ";
		if (!paused.startsWith(prefix)) throw new AssertionError("make_path when paused: expected <" + prefix + "...> but was <" + paused + ">");
		checkKeyboard(ctx, "after pausing");
		ctx.waitTicks(SETTLE_TICKS);
		checkCount(server, Blocks.STONE, stone, "a paused AI should leave the block");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** A portal from west to east, with the place in the middle in it. */
	private static void portal(ClientGameTestContext ctx, TestServerContext server, int z) {
		fill(server, new BlockPos(-1, Y, z), new BlockPos(2, FEET + 3, z), "obsidian");
		fill(server, new BlockPos(0, FEET, z), new BlockPos(1, FEET + 2, z), "nether_portal[axis=x]");
		// So that the player stays in this world, however long they stand in the portal.
		server.runCommand("gamerule players_nether_portal_default_delay 1000000");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET, z)).is(Blocks.NETHER_PORTAL));
	}

	/** The rock with nothing on it, and the player on the bottom of a pit in it. */
	private static void pit(ClientGameTestContext ctx, TestServerContext server) {
		rock(server);
		fill(server, BOTTOM.offset(-1, 0, -1), new BlockPos(1, Y, 1), "air");
		teleport(ctx, server, BOTTOM.getX(), BOTTOM.getY(), BOTTOM.getZ());
	}

	/**
	 * The rock with a gap in it, which is full of lava up to {@code top}, and the player in front of it. That side is of planks, so
	 * that no way can be dug down there and no cobblestone be found.
	 */
	private static void gap(ClientGameTestContext ctx, TestServerContext server, int top) {
		rock(server);
		fill(server, CORNER, new BlockPos(SIDE, Y, GAP - 1), "oak_planks");
		fill(server, new BlockPos(-SIDE + 1, Y - DEPTH + 1, GAP), new BlockPos(SIDE - 1, top, GAP_END), "lava");
		if (top < Y) fill(server, new BlockPos(-SIDE, top + 1, GAP), new BlockPos(SIDE, Y, GAP_END), "air");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, GAP_END)).is(top < Y ? Blocks.AIR : Blocks.LAVA));
		teleport(ctx, server, BEFORE_THE_GAP.getX(), BEFORE_THE_GAP.getY(), BEFORE_THE_GAP.getZ());
	}

	/** Vanilla: so long after a block beside it has changed, lava flows. */
	private static void waitForLava(ClientGameTestContext ctx, TestServerContext server) {
		ctx.waitTicks(server.computeOnServer(s -> Fluids.LAVA.getTickDelay(s.overworld())) + 1);
	}

	/** That each row of the gap has a place to walk with a floor of these blocks on both sides of it, at whatever height the bridge is. */
	private static void checkBridge(TestServerContext server, Block... of) {
		for (int z = GAP; z <= GAP_END; z++) {
			int row = z;
			List<String> floors = server.computeOnServer(s -> IntStream.rangeClosed(Y, Y + ABOVE).mapToObj(y -> IntStream.rangeClosed(-SIDE, SIDE)
				.mapToObj(x -> List.of(of).contains(s.overworld().getBlockState(new BlockPos(x, y, row)).getBlock()) ? "#" : ".").collect(Collectors.joining())).toList());
			if (floors.stream().noneMatch(floor -> floor.contains("###"))) {
				throw new AssertionError("the bridge should be 3 blocks wide, but at z=" + row + " it is, from the ground up, " + floors);
			}
		}
	}

	private static String makePath(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mcp.call(ctx, "make_path", target(pos));
	}

	/** How many blocks it dug depends on the way it took, and whether it placed some of what it had picked up by then. */
	private static void checkArrived(BlockPos expected, String actual, String when) {
		check("OK pos=" + text(expected) + " dug=n", actual.replaceFirst(" dug=[1-9]\\d*( placed=[1-9]\\d*)?$", " dug=n"), when);
	}

	/** How many blocks it placed, and whether it dug some, depends on the way it took. */
	private static void checkBridged(String actual, String when) {
		checkBridged(BEHIND_THE_GAP, actual, when);
	}

	private static void checkBridged(BlockPos expected, String actual, String when) {
		check("OK pos=" + text(expected) + " placed=n", actual.replaceFirst("( dug=[1-9]\\d*)? placed=[1-9]\\d*$", " placed=n"), when);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) {
			throw new AssertionError("make_path " + when + ": expected <" + expected + "> but was <" + actual + ">");
		}
	}
}
