package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockChanges;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.FRONT_TEXT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.awaitWhileUndone;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectSwapped;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.id;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.BlockScene.withoutDetails;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code break_block} in a real world: it breaks a block with the best tool the player carries whatever the player does with
 * the mouse, picks up what floats, stops when paused or when it must not go on, says when the server keeps the block, and leaves alone what it must
 * not break.
 */
public class BreakBlockGameTest implements FabricClientGameTest {
	/** The hint where there is no block. */
	private static final String LOOK = " | hint=call inspect_area around it to see which block is where";
	/** The floor under the player, with nothing below it. */
	private static final BlockPos UNDER = new BlockPos(0, Y, 0);
	private static final int AXE_SLOT = 3;
	/** Shorter than break_block waits for something in the way (60 ticks). */
	private static final int SCREEN_TICKS = 20;
	/** Longer than an oak log takes by hand (60 ticks). */
	private static final int SETTLE_TICKS = 80;

	/** Whether the server lets players break blocks, as a protected area does not. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		PlayerBlockBreakEvents.BEFORE.register((_, _, _, _, _) -> serverAllows);
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", breakBlock(ctx, mcp, FRONT), "on the title screen");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			refusesWhatItCannotReach(ctx, server, mcp);
			breaksAnyKindOfBlock(ctx, server, mcp);
			picksUpWhatDrops(ctx, server, mcp);
			picksUpWhatFloats(ctx, server, mcp);
			leavesWhatItCannotPickUp(ctx, server, mcp);
			saysThatItBrokeWhenPausedAfterwards(ctx, server, mcp);
			leavesAloneWhatIsBeyondTheBorder(ctx, server, mcp);
			tellsOfTheLastHitWhenCancelledRightAfterIt(ctx, server, mcp);
			leavesAloneWhatItMustNotBreak(ctx, server, mcp);
			breaksWhatIsAboveWaterOrLava(ctx, server, mcp);
			knowsWhatElseHoldsThePlayer(ctx, server, mcp);
			knowsThatACobwebHoldsThePlayer(ctx, server, mcp);
			digsDown(ctx, server, mcp);
			fallsThroughVines(ctx, server, mcp);
			digsOutOfGravel(ctx, server, mcp);
			refusesWithoutAGoodTool(ctx, server, mcp);
			givesUpBehindAMob(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			stopsWhenLavaComesBesideTheBlock(ctx, server, mcp);
			stopsWhenTheBlockChanges(ctx, server, mcp);
			givesUpWhenItTakesTooLong(ctx, server, mcp);
			goesOnBehindAScreen(ctx, server, mcp);
			waitsWhileThePlayerUsesAnItem(ctx, server, mcp);
			breaksWithTheBestTool(ctx, server, mcp);
			choosesTheTool(ctx, server, mcp);
			fetchesAToolFromTheInventory(ctx, server, mcp);
			emptiesTheHand(ctx, server, mcp);
			saysWhenTheServerKeepsTheBlock(ctx, server, mcp);
			goesByTheGameMode(ctx, server, mcp);
			endsWhenThePlayerDies(ctx, server, mcp);
		}
	}

	private static void refusesWhatItCannotReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no block at " + FRONT_TEXT + LOOK, breakBlock(ctx, mcp, FRONT), "in the air");
		BlockPos far = FRONT.south(4);
		place(ctx, server, far, "oak_log");
		expectWalked(ctx, server, "OK broke=oak_log ", breakBlock(ctx, mcp, far), "break_block out of reach");
		// A look or a way that goes there block by block would take minutes, and the reply would be TIMEOUT.
		BlockPos farthest = new BlockPos(Integer.MAX_VALUE, FEET + 1, 0);
		check("ERR CANNOT_REACH | " + text(farthest) + " is too far away; you reach 4.5 blocks from your eyes; the way there is at least 2147483642 blocks long, and one"
				+ " call walks at most 32 to get closer | hint=go closer with goto, then call it again",
			breakBlock(ctx, mcp, farthest), "as far away as a number can say");
		// The near side of this place is in reach, but not the ladder on its far side.
		BlockPos aside = new BlockPos(2, FEET + 1, 4);
		place(ctx, server, aside.south(), "stone");
		place(ctx, server, aside, "ladder[facing=north]");
		expectWalked(ctx, server, "OK broke=ladder ", breakBlock(ctx, mcp, aside), "break_block on a ladder out of reach");
		BlockPos behind = FRONT.south();
		place(ctx, server, behind, "oak_log");
		place(ctx, server, FRONT, "oak_leaves[persistent=true]");
		expectWalked(ctx, server, "OK broke=oak_log ", breakBlock(ctx, mcp, behind), "break_block behind leaves");
		clear(ctx, server);
		// It does not flow.
		placeAsGenerated(ctx, server, FRONT, "water");
		check("ERR CANNOT_REACH | there is no block at " + FRONT_TEXT + ", only water" + LOOK, breakBlock(ctx, mcp, FRONT),
			"in water");
		clear(ctx, server);
		// In an inner corner: the middle of the block is empty, and what there is of it is at the far sides.
		place(ctx, server, FRONT.south(), "stone");
		place(ctx, server, FRONT.east(), "stone");
		place(ctx, server, FRONT, "vine[south=true,east=true]");
		checkBroke("vine", FRONT, breakBlock(ctx, mcp, FRONT), "a vine on two walls");
		clear(ctx, server);
	}

	private static void breaksAnyKindOfBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String block : List.of("chest", OtherModsStone.ID)) {
			place(ctx, server, FRONT, block);
			String reply = breakBlock(ctx, mcp, FRONT);
			if (block.equals(OtherModsStone.ID)) checkBroke(block, FRONT, reply, block);
			else checkBroke(block, FRONT, reply, block, block);
			expectOnServer(server, FRONT, "air", block);
		}
		place(ctx, server, FRONT, "dirt");
		place(ctx, server, FRONT.above(), "torch");
		checkBroke("dirt", FRONT, breakBlock(ctx, mcp, FRONT), "with a torch on it", "torch", "dirt");
		clear(ctx, server);
		// Above another block, it becomes water.
		place(ctx, server, FRONT.below(), "stone");
		place(ctx, server, FRONT, "ice");
		checkBroke("ice", FRONT, breakBlock(ctx, mcp, FRONT), "ice");
		expectOnServer(server, FRONT, "water", "ice");
		clear(ctx, server);
	}

	/** The player goes for what has dropped, leaves what lay there before, and goes back: otherwise the reply would tell where they are. */
	private static void picksUpWhatDrops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// On the floor two blocks in front of the player.
		BlockPos low = FRONT.below().south();
		server.runCommand("kill @e[type=item]");
		server.runCommand("summon item 0.5 " + FEET + " 5.5 {Item:{id:coal,count:7},PickupDelay:32767}");
		place(ctx, server, low, "chest");
		server.runCommand("item replace block " + text(low).replace(',', ' ') + " container.0 with coal 64");
		server.runCommand("item replace block " + text(low).replace(',', ' ') + " container.5 with stick 3");
		checkBroke("chest", low, breakBlock(ctx, mcp, low), "a chest with something in it and coal behind it", "coal n=64", "stick n=3", "chest");

		// What is above comes down one after the other.
		server.runCommand("kill @e[type=item]");
		for (int i = 0; i < 3; i++) placeAsGenerated(ctx, server, low.above(i), "sugar_cane");
		checkBroke("sugar_cane", low, breakBlock(ctx, mcp, low), "sugar cane three blocks high", "sugar_cane n=3");
		server.runCommand("kill @e[type=item]");
		// Glass drops nothing, and the dripstone only when it has landed.
		place(ctx, server, FRONT.above(2), "glass");
		place(ctx, server, FRONT.above(), "pointed_dripstone[vertical_direction=down]");
		checkBroke("glass", FRONT.above(2), breakBlock(ctx, mcp, FRONT.above(2)), "with dripstone on it", "pointed_dripstone");
		server.runCommand("kill @e[type=item]");
		// The longest arm that vanilla holds. It comes down from the near end to the far one.
		BlockPos base = new BlockPos(2, FEET, -1);
		placeAsGenerated(ctx, server, base, "scaffolding[distance=0]");
		for (int i = 0; i <= 6; i++) placeAsGenerated(ctx, server, base.above().south(i), "scaffolding[distance=" + i + ",bottom=" + (i > 0) + "]");
		checkBroke("scaffolding", base, breakBlock(ctx, mcp, base), "with an arm six blocks long", "scaffolding n=8");
		server.runCommand("kill @e[type=item]");
	}

	/** Water in the floor, and the block on it between four others, so that what drops can only fall in. The player gets at it from a corner. */
	private static void picksUpWhatFloats(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos lid = new BlockPos(0, FEET, 3);
		BlockPos water = lid.below();
		place(ctx, server, water.below(), "stone");
		placeAsGenerated(ctx, server, water, "water");
		for (BlockPos wall : List.of(lid.north(), lid.south(), lid.east(), lid.west())) place(ctx, server, wall, "stone");
		place(ctx, server, lid, "dirt");
		// So near that they see the block over the one in front of it.
		teleport(ctx, server, 0, FEET, 1);
		checkBroke("dirt", lid, breakBlock(ctx, mcp, lid), "on water", "dirt");
		place(ctx, server, water, "stone");
		place(ctx, server, water.below(), "air");
		clear(ctx, server);
		teleport(ctx, server, 0, FEET, 0);
	}

	private static void leavesWhatItCannotPickUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// A shaft three blocks deep, out of which nobody gets by jumping. The dirt is in the middle of it, because what drops can hop 0.01 blocks higher than
		// the top of its block (vanilla Block.popResource and ItemEntity): from the top of the shaft, 14 of 2600 landed on the floor beside it.
		BlockPos top = FLOOR.below();
		BlockPos dirt = top.below();
		BlockPos bottom = dirt.below();
		for (BlockPos deep : List.of(dirt, bottom)) {
			for (BlockPos wall : List.of(deep.north(), deep.south(), deep.east(), deep.west())) place(ctx, server, wall, "stone");
		}
		place(ctx, server, bottom.below(), "stone");
		place(ctx, server, top, "air");
		place(ctx, server, dirt, "dirt");
		// So near that they see the dirt over the edge.
		teleport(ctx, server, 0, FEET, 1);
		checkLeft("dirt", dirt, breakBlock(ctx, mcp, dirt), "in a shaft", "dirt pos=" + text(bottom) + " why=\"there is no safe way there and back\"");
		teleport(ctx, server, 0, FEET, 0);
		for (BlockPos deep : List.of(dirt, bottom)) {
			for (BlockPos wall : List.of(deep.north(), deep.south(), deep.east(), deep.west())) place(ctx, server, wall, "air");
		}
		place(ctx, server, bottom.below(), "air");
		place(ctx, server, top, "stone");

		carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE, "stick 64"));
		place(ctx, server, FRONT, "dirt");
		String full = breakBlock(ctx, mcp, FRONT);
		checkLeft("dirt", FRONT, full.replaceFirst(" pos=\\S+ why", " why"), "with a full inventory", "dirt why=\"there is no room for it in the inventory\"" + InventoryFullGameTest.FULL);
		carry(ctx, server, 0, List.of());
	}

	/** The block is gone already, so pausing only ends the look at what it drops. */
	private static void saysThatItBrokeWhenPausedAfterwards(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		ctx.waitFor(mc -> mc.level.getBlockState(FRONT).isAir()
			&& ((BlockChanges) mc.level).wayfarer$acknowledged() >= ((BlockChanges) mc.level).wayfarer$lastSent());
		ctx.waitTicks(2);
		if (breaking.isDone()) throw new AssertionError("break_block should wait until the log lies on the ground");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkLeft("oak_log", FRONT, mcp.await(ctx, "break_block", breaking).replaceFirst("(?m)^- oak_log pos=\\S+$", "- oak_log"), "when paused while the log falls", "oak_log");
		server.runCommand("kill @e[type=item]");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** Vanilla does nothing there and does not say so. */
	private static void leavesAloneWhatIsBeyondTheBorder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Not where one was broken just now: vanilla goes on with such a place without looking for the border.
		BlockPos beyond = FRONT.above();
		place(ctx, server, beyond, "oak_log");
		GotoDriver.border(ctx, server, 2 * beyond.getZ());
		refuses(ctx, mcp, beyond, "that is outside the world");
		GotoDriver.noBorder(ctx, server);
		checkBroke("oak_log", beyond, breakBlock(ctx, mcp, beyond), "after the border has moved away", "oak_log");
		clear(ctx, server);
	}

	/** The block is gone only on the client so far. The server breaks it all the same, so the reply must not sound as if it stayed. */
	private static void tellsOfTheLastHitWhenCancelledRightAfterIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		ctx.waitFor(mc -> mc.level.getBlockState(FRONT).isAir());
		mcp.cancelLast();
		String cancelled = mcp.await(ctx, "break_block", breaking);
		if (!cancelled.startsWith("OK broke=oak_log pos=" + FRONT_TEXT) && !cancelled.equals("ERR NOT_BROKEN | the call was cancelled while breaking oak_log at "
			+ FRONT_TEXT + ", after the last hit, which the server had not confirmed yet | hint=call break_block again; when that fails too, pick another block")) {
			throw new AssertionError("a call that is cancelled after the last hit should not hide it, but the reply was " + cancelled);
		}
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$acknowledged() == ((BlockChanges) mc.level).wayfarer$lastSent());
		expectOnServer(server, FRONT, "air", "after a cancel right after the last hit");
		clear(ctx, server);
	}

	private static void leavesAloneWhatItMustNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "bedrock");
		refuses(ctx, mcp, FRONT, "nothing you carry can break bedrock");
		clear(ctx, server);

		refusesToDrop(ctx, mcp, UNDER, "you would fall 4 blocks or more");
		breaksFromBeside(ctx, mcp, "stone", UNDER, lost("stone"));
		place(ctx, server, UNDER, "stone");
		teleport(ctx, server, 0, FEET, 0);
		placeAsGenerated(ctx, server, UNDER.below(3), "magma_block");
		refusesToDrop(ctx, mcp, UNDER, "you would fall onto magma_block at " + text(UNDER.below(3)));
		placeAsGenerated(ctx, server, UNDER.below(), "stone");
		placeAsGenerated(ctx, server, UNDER, "ice");
		refusesToDrop(ctx, mcp, UNDER, "you would fall onto water at " + text(UNDER));
		placeAsGenerated(ctx, server, UNDER, "stone");
		placeAsGenerated(ctx, server, UNDER.below(), "gravel");
		refusesToDrop(ctx, mcp, UNDER, "gravel at " + text(UNDER.below()) + " would give way under you");
		placeAsGenerated(ctx, server, UNDER.below(), "air");
		placeAsGenerated(ctx, server, UNDER.below(3), "air");
		// On top of a ladder, which comes off with the block beside the player.
		placeAsGenerated(ctx, server, UNDER, "ladder[facing=north]");
		server.runCommand("tp @a 0.5 " + FEET + " 0.6");
		ctx.waitFor(mc -> mc.player.getZ() > 0.55);
		refusesToDrop(ctx, mcp, UNDER.south(), "you would fall 4 blocks or more");
		place(ctx, server, UNDER, "stone");
		teleport(ctx, server, 0, FEET, 0);

		BlockPos aboveHead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, aboveHead, "dirt");
		for (String falling : List.of("gravel", "anvil")) {
			place(ctx, server, aboveHead.above(), falling);
			refusesToBury(ctx, mcp, aboveHead, falling + " at " + text(aboveHead.above()) + " would fall on you");
		}
		breaksFromBeside(ctx, mcp, "dirt", aboveHead, "");
		clear(ctx, server);
		teleport(ctx, server, 0, FEET, 0);
		place(ctx, server, aboveHead.above(), "dirt");
		place(ctx, server, aboveHead, "pointed_dripstone[vertical_direction=down]");
		refusesToBury(ctx, mcp, aboveHead.above(), "pointed_dripstone at " + text(aboveHead) + " would fall on you");
		clear(ctx, server);
		// A cave ceiling of gravel, from the block to above the head. It floats until a block beside it changes.
		BlockPos ceiling = aboveHead.above();
		placeAsGenerated(ctx, server, ceiling, "gravel");
		placeAsGenerated(ctx, server, ceiling.south(), "gravel");
		placeAsGenerated(ctx, server, ceiling.south(2), "dirt");
		refusesToBury(ctx, mcp, ceiling.south(2), "gravel at " + text(ceiling) + " would fall on you");
		// The fence stays, but gets another shape, which is a change as well.
		placeAsGenerated(ctx, server, ceiling.south(), "oak_fence[south=true]");
		refusesToBury(ctx, mcp, ceiling.south(2), "gravel at " + text(ceiling) + " would fall on you");
		clear(ctx, server);
		// This breaks instead of falling as a whole.
		place(ctx, server, aboveHead, "dirt");
		place(ctx, server, aboveHead.above(), "pointed_dripstone[vertical_direction=up]");
		checkGone("dirt", aboveHead, breakBlock(ctx, mcp, aboveHead), "below dripstone that points up");
		clear(ctx, server);
		// On a torch, which comes off with the block it is on.
		place(ctx, server, aboveHead.south(), "stone");
		place(ctx, server, aboveHead, "wall_torch[facing=north]");
		place(ctx, server, ceiling, "gravel");
		refusesToBury(ctx, mcp, aboveHead.south(), "gravel at " + text(ceiling) + " would fall on you");
		clear(ctx, server);

		// Lava in the middle of a block of stone, one block behind the front.
		server.runCommand("fill -1 " + FEET + " 2 1 " + (FEET + 2) + " 4 stone");
		place(ctx, server, FRONT.south(), "lava");
		refuses(ctx, mcp, FRONT, "there is lava in or beside it, which would flow out");
		// The same behind gravel, which would come down and let it out.
		place(ctx, server, FRONT.south(), "stone");
		place(ctx, server, FRONT.above(), "gravel");
		place(ctx, server, FRONT.above().south(), "lava");
		refuses(ctx, mcp, FRONT, "there is lava in or beside gravel at " + text(FRONT.above()) + ", which would flow out");
		clear(ctx, server);
		place(ctx, server, FRONT, "oak_leaves[persistent=true,waterlogged=true]");
		refuses(ctx, mcp, FRONT, "there is water in or beside it, which would flow out");
		clear(ctx, server);
	}

	/** Neither of them flows up. */
	private static void breaksWhatIsAboveWaterOrLava(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// So wide that whatever drops falls in, and one block below the floor, so that the player gets at nothing that floats there.
		BlockPos lid = FLOOR.below();
		List<BlockPos> hole = BlockPos.betweenClosedStream(lid.offset(-1, 0, -1), lid.offset(1, 0, 1)).map(BlockPos::immutable).toList();
		server.runCommand("fill -2 " + (Y - 2) + " 0 2 " + (Y - 1) + " 4 stone");
		GotoDriver.teleport(ctx, server, 0, FEET, -1);
		for (BlockPos pos : hole) place(ctx, server, pos, "air");
		for (String fluid : List.of("water", "lava")) {
			for (BlockPos pos : hole) placeAsGenerated(ctx, server, pos.below(), fluid);
			place(ctx, server, lid, "dirt");
			String why = fluid.equals("lava") ? "it has burnt in lava or fire" : "there is no safe way there and back";
			checkLeft("dirt", lid, breakBlock(ctx, mcp, lid).replaceFirst(" pos=\\S+ why", " why"), "above " + fluid, "dirt why=\"" + why + "\"");
			ctx.waitTicks(SETTLE_TICKS);
			expectOnServer(server, lid, "air", "above " + fluid);
		}
		server.runCommand("fill -2 " + (Y - 2) + " 0 2 " + (Y - 1) + " 4 air");
		for (BlockPos pos : hole) place(ctx, server, pos, "stone");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** Beside the floor, over nothing: blocks that lose their hold or their shape with the one that breaks, and other ways to stand. */
	private static void knowsWhatElseHoldsThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String tooDeep = "you would fall 4 blocks or more";
		// The scaffolding counts how far it is from the one that stands on the floor.
		BlockPos stand = new BlockPos(3, FEET, 0);
		for (int i = 0; i <= 2; i++) {
			placeAsGenerated(ctx, server, stand.east(i), "scaffolding[distance=" + i + ",bottom=" + (i > 0) + "]");
		}
		standAt(ctx, server, 5.5, FEET + 1, 0.5);
		refusesToDrop(ctx, mcp, stand, tooDeep);
		for (int i = 2; i >= 0; i--) placeAsGenerated(ctx, server, stand.east(i), "air");

		// Without the stone, only the post in the middle of the glass pane is left.
		BlockPos stone = new BlockPos(4, Y, 0);
		placeAsGenerated(ctx, server, stone, "stone");
		placeAsGenerated(ctx, server, stone.east(), "glass_pane[west=true]");
		standAt(ctx, server, 5.05, FEET, 0.5);
		refusesToDrop(ctx, mcp, stone, "you would fall onto glass_pane at " + text(stone.east()));
		standAt(ctx, server, 0.5, FEET, 0.5);
		for (BlockPos pos : List.of(stone, stone.east())) placeAsGenerated(ctx, server, pos, "air");

		// The gate touches the body, but does not hold it.
		BlockPos corner = new BlockPos(3, Y, -3);
		standAt(ctx, server, 3.5, FEET, -2.8);
		placeAsGenerated(ctx, server, corner.above(), "oak_fence_gate[facing=north]");
		refusesToDrop(ctx, mcp, corner, tooDeep);
		placeAsGenerated(ctx, server, corner.above(), "air");
		standAt(ctx, server, 0.5, FEET, 0.5);

		server.runCommand("summon pig 0.5 " + FEET + " 0.5 {NoAI:1b}");
		server.runCommand("ride @p mount @e[type=pig,limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		refusesToDrop(ctx, mcp, UNDER, tooDeep);
		// It does not walk, but falls.
		server.runCommand("data merge entity @e[type=pig,limit=1] {NoAI:0b,attributes:[{id:\"minecraft:movement_speed\",base:0.0}]}");
		placeAsGenerated(ctx, server, UNDER, "glass");
		placeAsGenerated(ctx, server, UNDER.below(3), "stone");
		String reply = breakBlock(ctx, mcp, UNDER);
		// Long enough to fall the rest of the way, if the reply came too early.
		ctx.waitTicks(20);
		check("OK broke=glass pos=" + text(UNDER) + " you=" + text(ctx.computeOnClient(mc -> mc.player.blockPosition())),
			reply.lines().findFirst().orElseThrow(), "below a pig that the player rides");
		placeAsGenerated(ctx, server, UNDER.below(3), "air");
		place(ctx, server, UNDER, "stone");
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=pig]");
		ctx.waitFor(mc -> !mc.player.isPassenger());
		teleport(ctx, server, 0, FEET, 0);

		// Water does not flow up to where the vine was.
		placeAsGenerated(ctx, server, FRONT, "oak_leaves[persistent=true]");
		placeAsGenerated(ctx, server, FRONT.east(), "vine[west=true]");
		placeAsGenerated(ctx, server, FRONT.east().below(), "water");
		checkGone("oak_leaves", FRONT, breakBlock(ctx, mcp, FRONT), "with a vine that hangs down to water");
		clear(ctx, server);
	}

	/** In place of the floor, so that the player sinks into it and falls once it is gone. Without a sword it takes too long. */
	private static void knowsThatACobwebHoldsThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a hotbar.0 with iron_sword");
		placeAsGenerated(ctx, server, UNDER, "cobweb");
		ctx.waitFor(mc -> !mc.player.onGround() && mc.player.getY() < FEET);
		refusesToDrop(ctx, mcp, UNDER, "you would fall 4 blocks or more");
		placeAsGenerated(ctx, server, UNDER.below(3), "magma_block");
		refusesToDrop(ctx, mcp, UNDER, "you would fall onto magma_block at " + text(UNDER.below(3)));
		placeAsGenerated(ctx, server, UNDER.below(3), "stone");
		placeAsGenerated(ctx, server, UNDER.below(), "cobweb");
		check("OK broke=cobweb pos=" + text(UNDER), breakBlock(ctx, mcp, UNDER).lines().findFirst().orElseThrow().replaceFirst(" you=.*", ""),
			"above another one that catches the player");
		check("OK broke=cobweb pos=" + text(UNDER.below()) + " you=" + text(UNDER.below(2)), breakBlock(ctx, mcp, UNDER.below()).lines().findFirst().orElseThrow(),
			"in which the player hangs above a floor");
		placeAsGenerated(ctx, server, UNDER, "stone");
		teleport(ctx, server, 0, FEET, 0);
		placeAsGenerated(ctx, server, UNDER.below(3), "air");
	}

	/** Down through the floor, on blocks that hang in the air below it. */
	private static void digsDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a hotbar.0 with diamond_pickaxe");
		// Over two blocks, of which one goes and the other holds the player.
		server.runCommand("tp @a 0.9 " + FEET + " 0.5");
		ctx.waitFor(mc -> mc.player.getX() > 0.8);
		checkGone("stone", UNDER.east(), breakBlock(ctx, mcp, UNDER.east()), "beside the block that holds the player");
		place(ctx, server, UNDER.east(), "stone");
		teleport(ctx, server, 0, FEET, 0);

		BlockPos deep = UNDER.below(3);
		placeAsGenerated(ctx, server, deep, "stone");
		placeAsGenerated(ctx, server, deep.below(), "stone_slab[type=top]");
		// Not right below the slab, where vanilla turns it into dirt.
		placeAsGenerated(ctx, server, deep.below(3), "farmland");
		// Nothing drops from glass, so the reply waits only for the player to land.
		placeAsGenerated(ctx, server, UNDER, "glass");
		check("OK broke=glass pos=" + text(UNDER) + " you=" + text(deep.above()), breakBlock(ctx, mcp, UNDER).lines().findFirst().orElseThrow(),
			"3 blocks down");
		check("OK broke=stone pos=" + text(deep) + " you=" + text(deep), breakBlock(ctx, mcp, deep).lines().findFirst().orElseThrow(),
			"one block down");
		refusesToDrop(ctx, mcp, deep.below(), "you would fall onto farmland at " + text(deep.below(3)));
		// Unlike other ice, it does not become water.
		placeAsGenerated(ctx, server, deep.below(), "brittle_ice");
		placeAsGenerated(ctx, server, deep.below(2), "stone");
		check("OK broke=brittle_ice pos=" + text(deep.below()) + " you=" + text(deep.below()),
			breakBlock(ctx, mcp, deep.below()).lines().findFirst().orElseThrow(), "through brittle ice");
		placeAsGenerated(ctx, server, deep.below(2), "air");
		float health = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth());
		if (health < 20) throw new AssertionError("digging down should not hurt, but the player has " + health + " health left");

		teleport(ctx, server, 0, FEET, 3);
		placeAsGenerated(ctx, server, deep, "stone");
		placeAsGenerated(ctx, server, UNDER, "glass");
		teleport(ctx, server, 0, FEET, 0);
		server.runCommand("attribute @p gravity base set 0");
		ctx.waitFor(mc -> mc.player.getGravity() == 0);
		check("OK broke=glass pos=" + text(UNDER), breakBlock(ctx, mcp, UNDER).lines().findFirst().orElseThrow(), "under a player who floats");
		server.runCommand("attribute @p gravity base reset");

		teleport(ctx, server, 0, FEET, 3);
		for (int i : List.of(0, 1, 3)) placeAsGenerated(ctx, server, deep.below(i), "air");
		place(ctx, server, UNDER, "stone");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** Nobody holds on to what is below the block that they break: they land on the floor under it. */
	private static void fallsThroughVines(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos floor = UNDER.below(3);
		placeAsGenerated(ctx, server, floor, "stone");
		placeAsGenerated(ctx, server, floor.above(), "twisting_vines_plant");
		placeAsGenerated(ctx, server, floor.above(2), "twisting_vines[age=25]");
		check("OK broke=stone pos=" + text(UNDER) + " you=" + text(floor.above()), breakBlock(ctx, mcp, UNDER).lines().findFirst().orElseThrow(), "above vines");
		teleport(ctx, server, 0, FEET, 3);
		for (int i = 0; i < 3; i++) placeAsGenerated(ctx, server, floor.above(i), "air");
		place(ctx, server, UNDER, "stone");
		teleport(ctx, server, 0, FEET, 0);
	}

	/** In a narrow shaft, so that vanilla cannot push the player out to the side. */
	private static void digsOutOfGravel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos feet = new BlockPos(0, FEET, 0);
		BlockPos head = feet.above();
		server.runCommand("fill -1 " + FEET + " -1 1 " + (FEET + 2) + " 1 stone");
		for (BlockPos pos : List.of(feet, head, head.above())) place(ctx, server, pos, "gravel");
		ctx.waitFor(mc -> mc.player.isInWall());
		checkGone("gravel", head, breakBlock(ctx, mcp, head), "at the head");
		// The gravel above comes down.
		ctx.waitFor(mc -> mc.level.getBlockState(head.above()).isAir() && !mc.level.getBlockState(head).isAir());
		checkGone("gravel", head, breakBlock(ctx, mcp, head), "at the head again");
		checkGone("gravel", feet, breakBlock(ctx, mcp, feet), "at the feet");
		if (ctx.computeOnClient(mc -> mc.player.isInWall())) throw new AssertionError("the player should be free");
		clear(ctx, server);
	}

	private static void refusesWithoutAGoodTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "stone");
		carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE, "iron_spear"));
		check("ERR NOT_ALLOWED | nothing you carry can break stone | hint=call drop with one kind of item that you can spare, so that an inventory slot"
			+ " is empty, then call it again",
			breakBlock(ctx, mcp, FRONT), "with nothing but spears");
		// Nothing drops then, but the block is out of the way.
		carry(ctx, server, 0, List.of());
		check("OK broke=stone pos=" + FRONT_TEXT + lost("stone") + "\ngot none=true", breakBlock(ctx, mcp, FRONT),
			"stone by hand");
		place(ctx, server, FRONT, "furnace");
		server.runCommand("item replace block " + FRONT_TEXT.replace(',', ' ') + " container.0 with coal 5");
		check("OK broke=furnace pos=" + FRONT_TEXT + lost("furnace") + "\ngot\n- coal n=5", breakBlock(ctx, mcp, FRONT),
			"a furnace with something in it by hand");
		// Vanilla: a wooden pickaxe lasts for 59 blocks. It breaks with this one, which drops all the same.
		place(ctx, server, FRONT, "stone");
		carry(ctx, server, 0, List.of("wooden_pickaxe[damage=58]"));
		checkBroke("stone", FRONT, breakBlock(ctx, mcp, FRONT), "with the last use of a pickaxe", "cobblestone");
		carry(ctx, server, 0, List.of());

		place(ctx, server, FRONT, "oak_log");
		server.runCommand("effect give @a mining_fatigue infinite 3");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.MINING_FATIGUE));
		check("ERR NOT_ALLOWED | it would take longer than 30 seconds with the best tool you carry | hint=when you are in water or in"
			+ " the air, stand on a floor with your head above water and call it again; otherwise get a better tool first", breakBlock(ctx, mcp, FRONT), "a log with mining fatigue");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.MINING_FATIGUE));
	}

	private static void givesUpBehindAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		server.runCommand("summon villager 0.5 " + FEET + " 1.3 {NoAI:1b}");
		ctx.waitFor(mc -> villagers(mc.level).size() == 1);
		check("ERR NOT_BROKEN | something is in front of oak_log at " + FRONT_TEXT + ", such as a mob"
			+ " | hint=call break_block again; when that fails too, pick another block", breakBlock(ctx, mcp, FRONT), "behind a villager");
		expectOnServer(server, FRONT, "oak_log", "behind a villager");
		boolean unhurt = server.computeOnServer(s -> {
			Villager villager = villagers(s.overworld()).getFirst();
			return villager.getHealth() == villager.getMaxHealth();
		});
		if (!unhurt) throw new AssertionError("break_block should not hit the villager in front of the block");
		server.runCommand("kill @e[type=villager]");
		ctx.waitFor(mc -> villagers(mc.level).isEmpty());
	}

	private static List<Villager> villagers(Level level) {
		return level.getEntitiesOfClass(Villager.class, new AABB(FRONT).inflate(3));
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while breaking oak_log at " + FRONT_TEXT
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "break_block", breaking), "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.waitTicks(SETTLE_TICKS);
		expectOnServer(server, FRONT, "oak_log", "a paused AI should leave the block");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** Every rule is checked again in every tick, and lava stands for all of them. */
	private static void stopsWhenLavaComesBesideTheBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		// It does not flow.
		placeAsGenerated(ctx, server, FRONT.south(), "lava");
		check("ERR NOT_ALLOWED | there is lava in or beside it, which would flow out | hint=pick another block",
			mcp.await(ctx, "break_block", breaking), "when lava comes beside the block");
		checkKeyboard(ctx, "after lava came");
		expectOnServer(server, FRONT, "oak_log", "beside lava");
		clear(ctx, server);
	}

	private static void stopsWhenTheBlockChanges(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		place(ctx, server, FRONT, "stone");
		check("ERR NOT_BROKEN | the block turned into stone | hint=call break_block again; when that fails too, pick another block",
			mcp.await(ctx, "break_block", breaking), "when the block turns into another one");
		expectOnServer(server, FRONT, "stone", "in place of the log");
		clear(ctx, server);
	}

	private static void givesUpWhenItTakesTooLong(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		// The way an elder guardian slows the player down.
		server.runCommand("effect give @a mining_fatigue infinite 3");
		check("ERR NOT_BROKEN | oak_log at " + FRONT_TEXT + " was not broken after 30 seconds"
			+ " | hint=call break_block again; when that fails too, pick another block", mcp.await(ctx, "break_block", breaking), "when mining fatigue sets in");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.MINING_FATIGUE));
		clear(ctx, server);
	}

	/** Starts to break a log in front of the player, and waits until the first hit. */
	private static CompletableFuture<HttpResponse<String>> startOnALog(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		return breaking;
	}

	/** Vanilla handles no keys while a screen is open, and makes a player who closes it press the attack key again. */
	private static void goesOnBehindAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var breaking = startOnALog(ctx, server, mcp);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		checkBroke("oak_log", FRONT, mcp.await(ctx, "break_block", breaking), "when a screen opens meanwhile", "oak_log");
		place(ctx, server, FRONT, "oak_log");
		checkBroke("oak_log", FRONT, breakBlock(ctx, mcp, FRONT), "behind a screen", "oak_log");
		if (!ctx.computeOnClient(mc -> mc.gui.screen() instanceof InventoryScreen)) throw new AssertionError("the screen of the player should stay open");
		breaking = startOnALog(ctx, server, mcp);
		mcp.cancelLast();
		ctx.waitFor(mc -> !mc.gameMode.isDestroying());
		breaking.cancel(true);
		ctx.setScreen(() -> null);
		clear(ctx, server);
	}

	/** Vanilla ignores the attack key meanwhile. */
	private static void waitsWhileThePlayerUsesAnItem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// With something in the main hand, such as a torch from before, the key would place it.
		carry(ctx, server, 0, List.of());
		place(ctx, server, FRONT, "oak_log");
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		ctx.runOnClient(mc -> mc.mouseHandler.grabMouse());
		ctx.getInput().holdKey(options -> options.keyUse);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		check("ERR NOT_BROKEN | you are using an item, such as a shield | hint=call break_block again; when that fails too, pick another block",
			breakBlock(ctx, mcp, FRONT), "behind the player's shield");
		ctx.getInput().releaseKey(options -> options.keyUse);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		carry(ctx, server, 0, List.of());
	}

	private static void breaksWithTheBestTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a hotbar.0 with wooden_pickaxe");
		server.runCommand("item replace entity @a hotbar." + AXE_SLOT + " with iron_axe");
		ctx.waitFor(mc -> mc.player.getInventory().getItem(AXE_SLOT).is(Items.IRON_AXE));
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = grabbed ? "with the mouse in the game" : "with the mouse free";
			ctx.runOnClient(mc -> {
				if (grabbed) mc.mouseHandler.grabMouse();
				else mc.mouseHandler.releaseMouse();
				mc.player.getInventory().setSelectedSlot(0);
			});
			place(ctx, server, FRONT, "oak_log");
			var breaking = mcp.send("break_block", target(FRONT));
			while (!breaking.isDone()) {
				// As a player who moves the mouse would.
				ctx.runOnClient(mc -> mc.player.turn(200, 100));
				ctx.waitTick();
			}
			checkBroke("oak_log", FRONT, mcp.await(ctx, "break_block", breaking), when, "oak_log");
			checkKeyboard(ctx, when);
			expectOnServer(server, FRONT, "air", when);
			int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
			if (slot != AXE_SLOT) throw new AssertionError(when + ": the axe should be in hand, not slot " + slot);
		}
	}

	private static void choosesTheTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Efficiency makes iron faster than gold, whichever of the two is in hand.
		choosesTool(ctx, server, mcp, "deepslate", 0, 0, "iron_pickaxe[enchantments={efficiency:5}]", "golden_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 1, 0, "iron_pickaxe[enchantments={efficiency:5}]", "golden_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 0, 2, "diamond_pickaxe", "golden_pickaxe[enchantments={silk_touch:1}]", "stone_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "netherite_pickaxe", "iron_pickaxe[enchantments={fortune:3}]");
		// A stone pickaxe is not good enough for diamond ore.
		choosesTool(ctx, server, mcp, "diamond_ore", 0, 1, "stone_pickaxe", "diamond_pickaxe");
		choosesTool(ctx, server, mcp, "dirt", 0, 1, "iron_shovel[enchantments={silk_touch:1}]", "oak_planks");
		choosesTool(ctx, server, mcp, "oak_leaves[persistent=true]", 0, 1, "shears", "oak_planks");
		// A sword would be faster, but loses two uses with every block. A cobweb drops its string only with a sword.
		choosesTool(ctx, server, mcp, "oak_leaves[persistent=true]", 0, 1, "stone_sword", "oak_planks");
		choosesTool(ctx, server, mcp, "cobweb", 0, 2, "oak_planks", "shears", "stone_sword");
		// Five uses left of the 250 of iron.
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "iron_pickaxe[enchantments={efficiency:5},damage=245]", "diamond_pickaxe");
		// None of these is faster than a bare hand. The spear cannot break blocks, and planks are not worth fetching.
		List<String> full = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "oak_planks"));
		Collections.fill(full.subList(0, Inventory.SELECTION_SIZE), "wooden_pickaxe");
		full.set(0, "iron_spear");
		choosesTool(ctx, server, mcp, "dirt", 0, 1, full.toArray(String[]::new));
	}

	private static void choosesTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String block, int inHand,
			int expected, String... items) {
		carry(ctx, server, inHand, List.of(items));
		boolean efficient = items[inHand].contains("efficiency");
		ctx.waitFor(mc -> mc.player.getAttributeValue(Attributes.MINING_EFFICIENCY) > 0 == efficient);
		String when = "with " + items[inHand] + " in hand";
		place(ctx, server, FRONT, block);
		checkGone(withoutDetails(block), FRONT, breakBlock(ctx, mcp, FRONT), when);
		String taken = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot() + " " + mc.player.getMainHandItem().getItem());
		String wanted = expected + " " + id(items[expected]);
		if (!taken.equals(wanted)) throw new AssertionError(when + ": expected " + wanted + " but it took " + taken);
	}

	/** With a full hotbar, the tool changes places with what is in hand, but not while the player looks into the inventory. */
	private static void fetchesAToolFromTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int inHand = 4;
		int stored = 20;
		List<String> items = new ArrayList<>(Collections.nCopies(stored, "oak_planks"));
		items.add("stone_pickaxe");
		carry(ctx, server, inHand, items);
		place(ctx, server, FRONT, "stone");
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_BROKEN | the user has a screen open | hint=call break_block again; when that fails too, pick another block",
			breakBlock(ctx, mcp, FRONT), "with the pickaxe in the inventory, which stays open");
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitTicks(SCREEN_TICKS);
		boolean moved = ctx.computeOnClient(mc -> !mc.player.getMainHandItem().is(Items.OAK_PLANKS));
		if (moved) throw new AssertionError("no item should move while the inventory is open");
		ctx.setScreen(() -> null);
		checkBroke("stone", FRONT, mcp.await(ctx, "break_block", breaking), "with the pickaxe in the inventory", "cobblestone");
		expectSwapped(server, inHand, stored, "minecraft:stone_pickaxe minecraft:oak_planks");
	}

	/** Without an empty slot in the hotbar, one from the inventory changes places with what is in hand. */
	private static void emptiesTheHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int inHand = 4;
		carry(ctx, server, inHand, Collections.nCopies(Inventory.SELECTION_SIZE, "iron_spear"));
		// It drops nothing that could get into the empty hand.
		place(ctx, server, FRONT, "glass");
		checkBroke("glass", FRONT, breakBlock(ctx, mcp, FRONT), "with a hotbar full of spears");
		expectSwapped(server, inHand, Inventory.SELECTION_SIZE, "minecraft:air minecraft:iron_spear");
	}

	private static void saysWhenTheServerKeepsTheBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		serverAllows = false;
		try {
			check("ERR NOT_BROKEN | the server put oak_log at " + FRONT_TEXT + " back; it may not allow breaking blocks here"
				+ " | hint=call break_block again; when that fails too, pick another block", breakBlock(ctx, mcp, FRONT), "in a protected area");
			check("ERR NOT_BROKEN | the server put oak_log at " + FRONT_TEXT + " back; it may not allow breaking blocks here"
				+ " | hint=call break_block again; when that fails too, pick another block",
				awaitWhileUndone(ctx, mcp, "break_block", mcp.send("break_block", target(FRONT)), FRONT), "in a protected area nearby");

			placeAsGenerated(ctx, server, UNDER.below(3), "stone");
			check("ERR NOT_BROKEN | the server put stone at " + text(UNDER) + " back; it may not allow breaking blocks here"
				+ " | hint=call break_block again; when that fails too, pick another block", breakBlock(ctx, mcp, UNDER), "under the feet");
			double feet = ctx.computeOnClient(mc -> mc.player.getY());
			if (feet != FEET) throw new AssertionError("the player should stand on the block again, but the feet are at " + feet);
			placeAsGenerated(ctx, server, UNDER.below(3), "air");
		} finally {
			serverAllows = true;
		}
	}

	private static void goesByTheGameMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// A sword breaks nothing in creative mode, so it takes an empty slot.
		carry(ctx, server, 0, List.of("diamond_sword"));
		place(ctx, server, FRONT, "stone");
		gameMode(ctx, server, GameType.ADVENTURE);
		check("ERR NOT_ALLOWED | you cannot break blocks in adventure mode | hint=ask the user to change that, then call it again",
			breakBlock(ctx, mcp, FRONT), "in adventure mode");
		gameMode(ctx, server, GameType.CREATIVE);
		checkBroke("stone", FRONT, breakBlock(ctx, mcp, FRONT), "in creative mode");
		expectOnServer(server, FRONT, "air", "in creative mode");
	}

	private static void endsWhenThePlayerDies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// In survival mode and by hand it takes long enough to die meanwhile.
		gameMode(ctx, server, GameType.SURVIVAL);
		server.runCommand("clear @a");
		ctx.waitFor(mc -> mc.player.getInventory().isEmpty());
		var breaking = startOnALog(ctx, server, mcp);
		server.runCommand("kill @a");
		check("ERR DEAD | you died while breaking oak_log at " + FRONT_TEXT + " | hint=call respawn",
			mcp.await(ctx, "break_block", breaking), "when the player dies");
	}

	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String reason) {
		refuses(ctx, mcp, pos, reason, "pick another block");
	}

	private static void refusesToDrop(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String reason) {
		refuses(ctx, mcp, pos, reason, "to get down, call goto to the place where your feet are to be, or make_path when goto finds no way; to take this block, call goto to a place beside it,"
			+ " then call it again");
	}

	private static void refusesToBury(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String reason) {
		refuses(ctx, mcp, pos, reason, "call goto to a place that is not below what would fall, then call it again");
	}

	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String reason, String hint) {
		check("ERR NOT_ALLOWED | " + reason + " | hint=" + hint, breakBlock(ctx, mcp, pos), "at " + text(pos));
	}

	/**
	 * Goes to the place beside the player that a hint asks for, and takes from there the block that was refused.
	 *
	 * @param lost what the reply says of the missing tool, see {@link #lost}, or nothing
	 */
	private static void breaksFromBeside(ClientGameTestContext ctx, McpTestClient mcp, String block, BlockPos pos, String lost) {
		BlockPos beside = new BlockPos(0, FEET, 1);
		check("OK pos=" + text(beside), mcp.call(ctx, "goto", target(beside)), "to the place that the hint names");
		check("OK broke=" + block + " pos=" + text(pos) + lost, breakBlock(ctx, mcp, pos).lines().findFirst().orElseThrow(), "from beside it");
	}

	/** What the reply says when a block that takes a pickaxe was broken by hand. */
	private static String lost(String block) {
		return " lost=\"without wooden_pickaxe or better, " + block + " drops nothing of its own\"";
	}

	/**
	 * That the player has got all of it, and stands where they stood.
	 *
	 * @param got what it dropped, in any order, such as {@code coal n=64} or {@code dirt} for a single one
	 */
	private static void checkBroke(String block, BlockPos pos, String actual, String when, String... got) {
		String start = "OK broke=" + block + " pos=" + text(pos) + "\ngot" + (got.length == 0 ? " none=true" : "");
		String expected = start + Stream.of(got).map(item -> "\n- " + item + (item.contains(" n=") ? "" : " n=1")).sorted().collect(Collectors.joining());
		check(expected, actual.lines().limit(2).collect(Collectors.joining("\n")) + actual.lines().skip(2).map(line -> "\n" + line).sorted().collect(Collectors.joining()), when);
	}

	/** That the player has got nothing of it. */
	private static void checkLeft(String block, BlockPos pos, String actual, String when, String left) {
		check("OK broke=" + block + " pos=" + text(pos) + "\ngot none=true\ndrops\n- " + left, actual, when);
	}

	/** For a block that does not always drop the same. */
	private static void checkGone(String block, BlockPos pos, String actual, String when) {
		check("OK broke=" + block + " pos=" + text(pos), actual.lines().findFirst().orElseThrow(), when);
	}

	private static String breakBlock(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mcp.call(ctx, "break_block", target(pos));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) {
			throw new AssertionError("break_block " + when + ": expected <" + expected + "> but was <" + actual + ">");
		}
	}
}
