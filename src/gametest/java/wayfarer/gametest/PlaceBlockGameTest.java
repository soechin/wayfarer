package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.placing.WantedBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.FRONT_TEXT;
import static wayfarer.gametest.BlockScene.NOWHERE;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.awaitWhileUndone;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectSwapped;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * {@code place_block} in a real world: it places a block from anywhere in the inventory whatever the player does with the mouse,
 * opens nothing it places against, waits for what is in the way, stops when paused or when it cannot go on, and says why a block
 * does not go somewhere.
 */
public class PlaceBlockGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	/** At the edge of the floor to the east, with nothing beside it. */
	private static final String ASIDE = " | hint=place a block beside it first, then call it again";
	private static final BlockPos EDGE = new BlockPos(3, Y, 0);
	private static final String AGAIN = " | hint=call place_block again; when that fails too, pick another place";
	/** Shorter than place_block waits for something in the way (60 ticks), and longer than it takes to place a block. */
	private static final int WAIT_TICKS = 20;

	/** Whether the server lets players use blocks, as a protected area does not. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseBlockCallback.EVENT.register((_, level, _, _) -> level.isClientSide() || serverAllows ? InteractionResult.PASS : InteractionResult.FAIL);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			placesABlock(ctx, server, mcp);
			fetchesTheBlockFromTheInventory(ctx, server, mcp);
			opensNothing(ctx, server, mcp);
			closesTheScreenOfASign(ctx, server, mcp);
			closesTheScreenOfASignThatOpensTooLate(ctx, server, mcp);
			pausesWhileASignOpens(ctx, server, mcp);
			replacesWhatVanillaReplaces(ctx, server, mcp);
			placesIntoANarrowGap(ctx, server, mcp);
			placesWhatDependsOnTheView(ctx, server, mcp);
			saysWhatIsInTheWayOfTheOtherHalf(ctx, server, mcp);
			placesWhatIsNamedAsItStandsInTheWorld(ctx, server, mcp);
			placesAsTheAiWants(ctx, server, mcp);
			joinsChests(ctx, server, mcp);
			saysWhenAChestCannotJoin(ctx, server, mcp);
			saysThatSandFalls(ctx, server, mcp);
			listsWhatThePlayerCarries(ctx, server, mcp);
			refusesWhatItCannotReach(ctx, server, mcp);
			buildsABridge(ctx, server, mcp);
			choosesTheWayABridgeStands(ctx, server, mcp);
			buildsABridgeOverLowerBlocks(ctx, server, mcp);
			placesOverTheEdgeWhatIsNotRightBesideIt(ctx, server, mcp);
			leansOutToWhereItSeesThePlace(ctx, server, mcp);
			refusesToLeanIntoSomething(ctx, server, mcp);
			staysOnTheBlockWithoutABridge(ctx, server, mcp);
			refusesWhereTheBlockCannotGo(ctx, server, mcp);
			buildsUp(ctx, server, mcp);
			refusesWhatWouldHurtThePlayer(ctx, server, mcp);
			refusesWhatWouldFallOnThePlayer(ctx, server, mcp);
			refusesWhatWouldTakeTheFloorAway(ctx, server, mcp);
			refusesOutsideTheWorld(ctx, server, mcp);
			placesAgainstNothingBeyondTheBorder(ctx, server, mcp);
			waitsForAMob(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			stopsInAJumpWhenPaused(ctx, server, mcp);
			stopsWhenItCannotGoOn(ctx, server, mcp);
			saysWhatThePlayerIsDoing(ctx, server, mcp);
			goesOnAfterAScreen(ctx, server, mcp);
			saysWhenTheServerTakesTheBlockBack(ctx, server, mcp);
			staysOnTheMount(ctx, server, mcp);
			goesByTheGameMode(ctx, server, mcp);
			takesBlocksInCreativeMode(ctx, server, mcp);
			losesNothingButBlocksInCreativeMode(ctx, server, mcp);
		}
	}

	private static void placesABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_pickaxe", "dirt 3"));
		int left = 3;
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = grabbed ? "with the mouse in the game" : "with the mouse free";
			holdMouse(ctx, grabbed);
			ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			var placing = mcp.send("place_block", target(FLOOR, "minecraft:dirt"));
			while (!placing.isDone()) {
				// As a player who moves the mouse would.
				ctx.runOnClient(mc -> mc.player.turn(200, 100));
				ctx.waitTick();
			}
			left--;
			check("OK placed=dirt pos=" + FLOOR_TEXT + " left=" + left, mcp.await(ctx, "place_block", placing), when);
			checkKeyboard(ctx, when);
			expectOnServer(server, FLOOR, "dirt", when);
			clear(ctx, server);
		}
		place(ctx, server, FRONT.south(), "stone");
		check("OK placed=dirt pos=" + FRONT_TEXT + " left=0", placeBlock(ctx, mcp, FRONT, "dirt"), "against a wall");
		expectOnServer(server, FRONT, "dirt", "against a wall");
		clear(ctx, server);
	}

	private static void fetchesTheBlockFromTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int inHand = 4;
		int stored = 20;
		List<String> items = new ArrayList<>(Collections.nCopies(stored, "stone_pickaxe"));
		items.add("dirt 2");
		carry(ctx, server, inHand, items);
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=1", placeBlock(ctx, mcp, FLOOR, "dirt"), "from the inventory");
		expectSwapped(server, inHand, stored, "minecraft:dirt minecraft:stone_pickaxe");
		clear(ctx, server);
	}

	private static void opensNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		place(ctx, server, FRONT.south(), "chest");
		check("OK placed=dirt pos=" + FRONT_TEXT + " left=0", placeBlock(ctx, mcp, FRONT, "dirt"), "against a chest");
		ctx.waitTicks(WAIT_TICKS);
		if (ctx.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("the chest should stay closed");
		clear(ctx, server);
	}

	/** Vanilla opens a screen to write on a sign, which would hold up the second one, and takes the mouse when that closes. */
	private static void closesTheScreenOfASign(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_sign 2"));
		int left = 2;
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = "a sign with the mouse " + (grabbed ? "in the game" : "free");
			holdMouse(ctx, grabbed);
			BlockPos pos = grabbed ? FLOOR : FLOOR.east();
			check("OK placed=oak_sign pos=" + text(pos) + " left=" + --left, placeBlock(ctx, mcp, pos, "oak_sign"), when);
			ctx.waitTicks(WAIT_TICKS);
			checkNoScreen(ctx, grabbed, when);
		}
		holdMouse(ctx, true);
		clear(ctx, server);
	}

	/** The call is over when the server has got the click but has not confirmed the sign. */
	private static void closesTheScreenOfASignThatOpensTooLate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_sign"));
		holdMouse(ctx, false);
		var placing = mcp.send("place_block", target(FLOOR, "oak_sign"));
		// So far this is only what the client expects.
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).is(Blocks.OAK_SIGN));
		mcp.cancelLast();
		ctx.waitTicks(WAIT_TICKS);
		String cancelled = mcp.await(ctx, "place_block", placing);
		if (!cancelled.startsWith("OK placed=oak_sign") && !cancelled.equals("ERR NOT_PLACED | the call was cancelled while placing oak_sign at " + FLOOR_TEXT
			+ ", after a click that the server had not confirmed yet" + AGAIN)) {
			throw new AssertionError("a call that is cancelled after the click should not hide it, but the reply was " + cancelled);
		}
		expectOnServer(server, FLOOR, "oak_sign", "after the call was cancelled");
		checkNoScreen(ctx, false, "a sign after the call was cancelled");
		holdMouse(ctx, true);
		clear(ctx, server);
	}

	/** The player presses the key in the very tick in which the screen opens: while the call goes on, and after it was cancelled. */
	private static void pausesWhileASignOpens(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (boolean cancelled : new boolean[] {false, true}) {
			String when = "B while a sign opens" + (cancelled ? " after the call was cancelled" : "");
			carry(ctx, server, 0, List.of("oak_sign"));
			var placing = mcp.send("place_block", target(FLOOR, "oak_sign"));
			while (!server.computeOnServer(s -> s.overworld().getBlockEntity(FLOOR) instanceof SignBlockEntity sign && sign.getPlayerWhoMayEdit() != null)) {
				ctx.waitTick();
			}
			if (cancelled) mcp.cancelLast();
			ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
			ctx.waitTicks(WAIT_TICKS);
			String status = mcp.call(ctx, "get_status");
			if (!status.contains("paused=true")) throw new AssertionError(when + " should pause the AI: " + status);
			if (!placing.isDone()) throw new AssertionError(when + ": place_block should be over");
			checkNoScreen(ctx, true, when);
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			clear(ctx, server);
		}
	}

	private static void replacesWhatVanillaReplaces(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 2", "stone_slab 2"));
		// Without the soil it needs, grass stands only as world generation leaves it.
		for (String there : List.of("short_grass", "water")) {
			placeAsGenerated(ctx, server, FLOOR, there);
			String reply = placeBlock(ctx, mcp, FLOOR, "dirt");
			if (!reply.startsWith("OK placed=dirt pos=" + FLOOR_TEXT)) throw new AssertionError("in " + there + ": " + reply);
			expectOnServer(server, FLOOR, "dirt", "in " + there);
			clear(ctx, server);
		}
		check("OK placed=stone_slab pos=" + FLOOR_TEXT + " left=1", placeBlock(ctx, mcp, FLOOR, "stone_slab"), "a slab");
		check("OK placed=stone_slab pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "stone_slab"), "a slab on a slab");
		clear(ctx, server);
		carry(ctx, server, 0, List.of("sponge"));
		placeAsGenerated(ctx, server, FLOOR.south(), "water");
		check("OK placed=wet_sponge pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "sponge"), "a sponge beside water");
		clear(ctx, server);
	}

	/** Over the block in front the player sees no more than the top of the one behind the place. */
	private static void placesIntoANarrowGap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		place(ctx, server, FLOOR.south(), "stone");
		place(ctx, server, FLOOR.north(), "stone");
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "dirt"), "into a narrow gap");
		expectOnServer(server, FLOOR, "dirt", "into a narrow gap");
		clear(ctx, server);
	}

	/** A bed lies the way the player looks, here to the south, and a door or a tall flower takes the place above as well. */
	private static void saysWhatIsInTheWayOfTheOtherHalf(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("red_bed", "oak_door", "sunflower"));
		BlockPos head = FLOOR.south();
		place(ctx, server, head, "stone");
		String bed = "ERR NOT_ALLOWED | the other half of red_bed would come to " + text(head) + ", and stone is there | hint=a bed lies the way you look: for one"
			+ " that lies to the north of the place, stand to the south of it; call goto to another side of the place, then call it again";
		check(bed, placeBlock(ctx, mcp, FLOOR, "red_bed"), "a bed without room to the south");
		check(bed, placeBlock(ctx, mcp, FLOOR, "red_bed[facing=east]"), "a bed that is to lie to the east");
		clear(ctx, server);
		place(ctx, server, FLOOR.below(), "grass_block");
		place(ctx, server, FLOOR.above(), "stone");
		for (String block : List.of("oak_door", "sunflower")) {
			check("ERR NOT_ALLOWED | the other half of " + block + " would come to " + text(FLOOR.above()) + ", and stone is there | hint=pick a place with room for"
				+ " two blocks above each other", placeBlock(ctx, mcp, FLOOR, block), block + " below stone");
		}
		place(ctx, server, FLOOR.below(), "stone");
		clear(ctx, server);
	}

	private static void placesWhatDependsOnTheView(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("red_bed", "torch"));
		// The player looks to the west, where a bed at that place would not fit.
		place(ctx, server, FLOOR.west(), "stone");
		ctx.runOnClient(mc -> mc.player.setYRot(90));
		check("OK placed=red_bed pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "red_bed"), "a bed");
		expectOnServer(server, FLOOR.south(), "red_bed", "the head of the bed");
		clear(ctx, server);
		place(ctx, server, FRONT.south(), "stone");
		check("OK placed=wall_torch pos=" + FRONT_TEXT + " left=0", placeBlock(ctx, mcp, FRONT, "torch"), "a torch on a wall");
		clear(ctx, server);
	}

	/** As inspect_area and get_surroundings tell it. The item is that of a sign on the floor. */
	private static void placesWhatIsNamedAsItStandsInTheWorld(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_sign"));
		check("ERR CANNOT_REACH | from where you stand, oak_wall_sign would become oak_sign" + NOWHERE
			+ " | hint=place a block beside, below or above the place to put this one against, then call it again", placeBlock(ctx, mcp, FLOOR, "oak_wall_sign"), "with only a floor");
		place(ctx, server, FLOOR.south(), "stone");
		check("OK placed=oak_wall_sign[facing=north] pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "oak_wall_sign[facing=north]"), "with a wall");
		expectOnServer(server, FLOOR, "oak_wall_sign", "with a wall");
		clear(ctx, server);
		carry(ctx, server, 0, List.of("cauldron"));
		check("ERR NO_ITEM | you carry no water_cauldron; the blocks you carry: cauldron n=1 | hint=use one of the blocks you carry; when none of them fits, get some first",
			placeBlock(ctx, mcp, FLOOR, "water_cauldron"), "what no item places");
	}

	/** The player looks to the south at a place with a floor below, a wall behind and a wall to the east. */
	private static void placesAsTheAiWants(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_stairs 4", "oak_log 4", "dirt"));
		String elsewhere = NOWHERE + " | hint=place a block beside, below or above the place to put this one against, then call it again";
		check("ERR CANNOT_REACH | from where you stand, oak_stairs can only get facing=south,half=bottom" + elsewhere,
			placeBlock(ctx, mcp, FLOOR, "oak_stairs[facing=south,half=top]"), "upside down with only a floor");
		carry(ctx, server, 0, List.of("torch", "chest", "oak_door 2"));
		check("ERR CANNOT_REACH | from where you stand, torch gets no facing" + elsewhere, placeBlock(ctx, mcp, FLOOR, "torch[facing=north]"),
			"on a wall with only a floor");
		int doors = 2;
		for (String wanted : List.of("oak_door[hinge=left]", "oak_door[hinge=right]")) {
			check("OK placed=" + wanted + " pos=" + FLOOR_TEXT + " left=" + --doors, placeBlock(ctx, mcp, FLOOR, wanted), "as " + wanted);
			expectAsWanted(server, FLOOR, wanted);
			clear(ctx, server);
		}
		// Without sneaking, vanilla makes one large chest of the two.
		place(ctx, server, FLOOR.east(), "chest[facing=north]");
		check("OK placed=chest[type=single] pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "chest[type=single]"), "beside a chest");
		expectAsWanted(server, FLOOR, "chest[type=single]");
		clear(ctx, server);
		carry(ctx, server, 0, List.of("oak_stairs 4", "oak_log 4", "dirt"));
		place(ctx, server, FLOOR.south(), "stone");
		place(ctx, server, FLOOR.east(), "stone");
		for (String wanted : List.of("oak_stairs[facing=south,half=top]", "oak_stairs[facing=south,half=bottom]", "oak_log[axis=x]", "oak_log[axis=y]",
			"oak_log[axis=z]")) {
			check("OK placed=" + wanted + " pos=" + FLOOR_TEXT + " left=3", placeBlock(ctx, mcp, FLOOR, wanted), "as " + wanted);
			expectAsWanted(server, FLOOR, wanted);
			place(ctx, server, FLOOR, "air");
			carry(ctx, server, 0, List.of("oak_stairs 4", "oak_log 4", "dirt"));
		}
		expectWalked(ctx, server, "OK placed=oak_stairs[facing=east] pos=" + FLOOR_TEXT + " ", placeBlock(ctx, mcp, FLOOR, "oak_stairs[facing=east]"), "facing to the side");
		expectAsWanted(server, FLOOR, "oak_stairs[facing=east]");
		place(ctx, server, FLOOR, "air");
		check("ERR INVALID_ARGUMENT | oak_log has no facing; it has axis", placeBlock(ctx, mcp, FLOOR, "oak_log[facing=east]"), "a log with a facing");
		check("ERR INVALID_ARGUMENT | block must be an id such as dirt, or with properties such as oak_stairs[facing=east]",
			placeBlock(ctx, mcp, FLOOR, "oak_stairs[east]"), "with something else in brackets");
		clear(ctx, server);
	}

	/** The floor is what a click meets first, and a player who sneaks gets a chest of its own with that. */
	private static void joinsChests(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos beside = FLOOR.east();
		carry(ctx, server, 0, List.of("chest 9", "trapped_chest"));
		place(ctx, server, beside, "chest[facing=north]");
		check("OK placed=chest pos=" + FLOOR_TEXT + " other_half=" + text(beside) + " left=8", placeBlock(ctx, mcp, FLOOR, "chest"), "beside a single chest");
		expectAsWanted(server, FLOOR, "chest[facing=north,type=left]");
		expectAsWanted(server, beside, "chest[facing=north,type=right]");
		clear(ctx, server);
		// From in front of the one that is there, nothing shows of the side that the other one goes against.
		place(ctx, server, FLOOR, "chest[facing=north]");
		expectWalked(ctx, server, "OK placed=chest[facing=north] pos=" + text(beside) + " other_half=" + FLOOR_TEXT + " ", placeBlock(ctx, mcp, beside, "chest[facing=north]"),
			"from in front of a single chest");
		expectAsWanted(server, beside, "chest[facing=north,type=right]");
		check("OK placed=chest pos=" + text(FLOOR.west()) + " left=6", placeBlock(ctx, mcp, FLOOR.west(), "chest"), "beside a large chest");
		expectAsWanted(server, FLOOR, "chest[facing=north,type=left]");
		clear(ctx, server);
		// Those that stand one behind the other, or face another way than was asked for, and another kind.
		place(ctx, server, beside, "chest[facing=west]");
		check("OK placed=chest pos=" + FLOOR_TEXT + " left=5", placeBlock(ctx, mcp, FLOOR, "chest"), "in front of a chest");
		clear(ctx, server);
		// Without a facing, it takes that of the other one.
		place(ctx, server, beside, "chest[facing=south]");
		check("OK placed=chest pos=" + FLOOR_TEXT + " other_half=" + text(beside) + " left=4", placeBlock(ctx, mcp, FLOOR, "chest"), "behind a single chest");
		expectAsWanted(server, FLOOR, "chest[facing=south,type=right]");
		clear(ctx, server);
		place(ctx, server, beside, "chest[facing=south]");
		check("OK placed=chest[facing=north] pos=" + FLOOR_TEXT + " left=3", placeBlock(ctx, mcp, FLOOR, "chest[facing=north]"), "back to back with a chest");
		clear(ctx, server);
		place(ctx, server, beside, "chest[facing=north]");
		check("OK placed=trapped_chest pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "trapped_chest"), "beside a chest of another kind");
		clear(ctx, server);
	}

	/** The place is in a niche behind the corner of the chest: the back wall shows over the chest, and the side of the chest from nowhere. */
	private static void saysWhenAChestCannotJoin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos niche = FLOOR.east();
		carry(ctx, server, 0, List.of("chest 2"));
		for (BlockPos wall : List.of(niche.north(), niche.south(), niche.east(), niche.above())) place(ctx, server, wall, "stone");
		place(ctx, server, FLOOR, "chest[facing=north]");
		check("ERR CANNOT_REACH | from where you stand, you do not see the side of the chest at " + FLOOR_TEXT + " against which this one becomes the other half of a large chest"
			+ NOWHERE + " | hint=to place it as a single chest, call place_block with chest[type=single]", placeBlock(ctx, mcp, niche, "chest"), "without a sight of the side of a chest");
		check("OK placed=chest[type=single] pos=" + text(niche) + " left=1", placeBlock(ctx, mcp, niche, "chest[type=single]"), "as the hint says");
		clear(ctx, server);
	}

	/** That the block on the server has the properties that {@code wanted} names. */
	private static void expectAsWanted(TestServerContext server, BlockPos pos, String wanted) {
		String onServer = server.computeOnServer(s -> {
			BlockState state = s.overworld().getBlockState(pos);
			return WantedBlock.parse(wanted).describe(BlockSurroundings.id(state), BlockSurroundings.properties(state));
		});
		if (!onServer.equals(wanted)) throw new AssertionError("expected " + wanted + " on the server but was " + onServer);
	}

	private static void saysThatSandFalls(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("sand 2"));
		place(ctx, server, FRONT.south(), "stone");
		check("OK placed=sand pos=" + FRONT_TEXT + " falls=true left=1", placeBlock(ctx, mcp, FRONT, "sand"), "sand above nothing");
		// It comes down on the floor.
		ctx.waitFor(mc -> !mc.level.getBlockState(FLOOR).isAir());
		check("OK placed=sand pos=" + FRONT_TEXT + " left=0", placeBlock(ctx, mcp, FRONT, "sand"), "sand on sand");
		clear(ctx, server);
	}

	private static void listsWhatThePlayerCarries(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=use one of the blocks you carry; when none of them fits, get some first";
		carry(ctx, server, 0, List.of("stick", "dirt 17", "oak_log", "dirt 3", "lily_pad"));
		check("ERR NO_ITEM | you carry no stone; the blocks you carry: dirt n=20, oak_log n=1" + hint,
			placeBlock(ctx, mcp, FLOOR, "stone"), "without stone");
		check("ERR NOT_ALLOWED | lily_pad goes on water, which place_block cannot click on | hint=use one of the other blocks you carry",
			placeBlock(ctx, mcp, FLOOR, "lily_pad"), "a lily pad");
		check("ERR NO_ITEM | you carry no water; the blocks you carry: dirt n=20, oak_log n=1 | hint=call use with water_bucket",
			placeBlock(ctx, mcp, FLOOR, "water"), "water");
		carry(ctx, server, 0, List.of("stick"));
		check("ERR NO_ITEM | you carry no stick, nor any other block" + hint, placeBlock(ctx, mcp, FLOOR, "stick"), "a stick");
	}

	private static void refusesWhatItCannotReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		check("ERR CANNOT_REACH | you see no side of a block beside " + FRONT_TEXT + " to place it against" + NOWHERE + ASIDE,
			placeBlock(ctx, mcp, FRONT, "dirt"), "in the air");
		BlockPos far = FRONT.south(4);
		check("ERR CANNOT_REACH | " + text(far) + " is too far away; you reach 4.5 blocks from your eyes; from the nearest place that you can walk to, you see no side of a block"
			+ " beside " + text(far) + " to place it against" + ASIDE,
			placeBlock(ctx, mcp, far, "dirt"), "out of reach and in the air");
		expectWalked(ctx, server, "OK placed=dirt ", placeBlock(ctx, mcp, far.below(), "dirt"), "place_block out of reach");
		carry(ctx, server, 0, List.of("dirt"));
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + 3) + " 2 stone");
		ctx.waitFor(mc -> !mc.level.getBlockState(FRONT).isAir());
		String reply = placeBlock(ctx, mcp, FRONT.south(), "dirt");
		if (!reply.startsWith("ERR CANNOT_REACH | stone at ")) throw new AssertionError("behind a wall: " + reply);
		clear(ctx, server);
	}

	/** From the middle of a block the player does not see its sides. So they lean out over the edge, and end up on the new block. */
	private static void buildsABridge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 3"));
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		int left = 3;
		for (BlockPos next : List.of(EDGE.east(), EDGE.east(2), EDGE.east(2).north())) {
			left--;
			check("OK placed=dirt pos=" + text(next) + " you=" + text(next.above()) + " left=" + left, placeBlock(ctx, mcp, next, "dirt"),
				"to go on with a bridge");
			expectOnServer(server, next, "dirt", "to go on with a bridge");
		}
		checkKeyboard(ctx, "after building a bridge");
		standsAt(ctx, FEET);
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		server.runCommand("fill 4 " + Y + " -1 5 " + Y + " 0 air");
		ctx.waitFor(mc -> mc.level.getBlockState(EDGE.east()).isAir());
	}

	/** The player looks back at the block until they see its side, and then to the south, which the server has to know before the click. */
	private static void choosesTheWayABridgeStands(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_stairs"));
		standAt(ctx, server, 3.5, FEET, 0.2);
		String wanted = "oak_stairs[facing=south]";
		check("OK placed=" + wanted + " pos=" + text(EDGE.east()) + " you=" + text(EDGE.east().above()) + " left=0",
			placeBlock(ctx, mcp, EDGE.east(), wanted), "from the edge");
		expectAsWanted(server, EDGE.east(), wanted);
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		place(ctx, server, EDGE.east(), "air");
	}

	private static void buildsABridgeOverLowerBlocks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_slab 2", "dirt 3"));
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		check("OK placed=stone_slab pos=" + text(EDGE.east()) + " you=" + text(EDGE.east().above()) + " left=1",
			placeBlock(ctx, mcp, EDGE.east(), "stone_slab"), "to begin a bridge of slabs");
		check("OK placed=stone_slab pos=" + text(EDGE.east(2)) + " you=" + text(EDGE.east(2)) + " left=0",
			placeBlock(ctx, mcp, EDGE.east(2), "stone_slab"), "after a step down onto a slab");
		refuses(ctx, mcp, EDGE.east(3), "dirt", "you would have to lean out over the edge to see where to place it, and be in the way yourself");
		standsAt(ctx, Y + 0.5);
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		for (int i = 1; i <= 2; i++) place(ctx, server, EDGE.east(i), "air");

		place(ctx, server, EDGE.above(), "white_carpet");
		standAt(ctx, server, 3.5, FEET + 0.0625, 0.5);
		check("OK placed=dirt pos=" + text(EDGE.east()) + " you=" + text(EDGE.east().above()) + " left=2",
			placeBlock(ctx, mcp, EDGE.east(), "dirt"), "from a carpet");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		for (BlockPos pos : List.of(EDGE.above(), EDGE.east())) place(ctx, server, pos, "air");

		// The player looks away from the torch that they click on while they walk to the edge, until they see it.
		BlockPos torch = EDGE.east().below();
		place(ctx, server, torch.below(), "stone");
		place(ctx, server, torch, "torch");
		standAt(ctx, server, 3.4, FEET, 0.5);
		check("OK placed=dirt pos=" + text(EDGE.east()) + " left=1", placeBlock(ctx, mcp, EDGE.east(), "dirt"), "over a torch");
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		for (BlockPos pos : List.of(EDGE.east(), torch, torch.below())) place(ctx, server, pos, "air");
	}

	/** From over the edge they also see the sides of the block below the one that they stand on, and of the one beside it. */
	private static void placesOverTheEdgeWhatIsNotRightBesideIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 2"));
		place(ctx, server, EDGE.below(), "stone");
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		int left = 2;
		List<BlockPos> places = List.of(EDGE.east().below(), EDGE.east().south());
		for (BlockPos pos : places) {
			left--;
			check("OK placed=dirt pos=" + text(pos) + " left=" + left, placeBlock(ctx, mcp, pos, "dirt"), "from over the edge");
			staysOnTheEdge(ctx, "after a block that is not beside theirs");
		}
		for (BlockPos pos : places) place(ctx, server, pos, "air");
		place(ctx, server, EDGE.below(), "air");
	}

	/**
	 * At a corner, from a little beside the middle of the block: over the edge to the east they see some of the block below the place, but not into the place
	 * itself, and over the one to the south all of it.
	 */
	private static void leansOutToWhereItSeesThePlace(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		BlockPos place = new BlockPos(3, Y - 2, 7);
		place(ctx, server, place.below(), "stone");
		GotoDriver.teleport(ctx, server, 3, FEET, 6);
		server.runCommand("tp @a 3.44 " + FEET + " 6.53");
		ctx.waitFor(mc -> mc.player.getX() < 3.45 && mc.player.onGround());
		check("OK placed=dirt pos=" + text(place) + " left=0", placeBlock(ctx, mcp, place, "dirt"), "at a corner");
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		place(ctx, server, place, "air");
		place(ctx, server, place.below(), "air");
	}

	private static void refusesToLeanIntoSomething(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt", "stone_slab"));
		String edge = "you would have to lean out over the edge to see where to place it, and ";
		BlockPos gap = EDGE.east();
		placeAsGenerated(ctx, server, gap.above(2), "lava");
		refuses(ctx, mcp, gap, "dirt", edge + "into lava at " + text(gap.above(2)));
		// The eyes would be in it.
		place(ctx, server, gap.above(2), "stone");
		expectWalked(ctx, server, "OK placed=dirt pos=" + text(gap) + " ", placeBlock(ctx, mcp, gap, "dirt"), "over the edge below a block");
		place(ctx, server, gap.above(2), "air");
		place(ctx, server, gap, "air");

		carry(ctx, server, 0, List.of("dirt", "stone_slab"));
		place(ctx, server, EDGE.above(), "stone_slab");
		server.runCommand("tp @a 3.5 " + (FEET + 0.5) + " 0.5");
		ctx.waitFor(mc -> mc.player.getY() == FEET + 0.5 && mc.player.onGround());
		refuses(ctx, mcp, gap.above(), "dirt", edge + "be in the way yourself");
		check("OK placed=stone_slab pos=" + text(gap.above()) + " you=" + text(gap.above()) + " left=0",
			placeBlock(ctx, mcp, gap.above(), "stone_slab"), "beside a slab");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		place(ctx, server, gap.above(), "air");
		place(ctx, server, EDGE.above(), "air");
	}

	/**
	 * On blue ice, where the player slides the farthest: neither a block that is no floor, nor one that the server refuses, nor a pause
	 * leaves them where they slide off the edge.
	 */
	private static void staysOnTheBlockWithoutABridge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 2", "torch", "sand"));
		place(ctx, server, EDGE, "blue_ice");
		GotoDriver.teleport(ctx, server, 3, FEET, 0);
		BlockPos gap = EDGE.east();
		check("OK placed=wall_torch pos=" + text(gap) + " left=0", placeBlock(ctx, mcp, gap, "torch"), "over the edge");
		staysOnTheEdge(ctx, "after a torch");
		place(ctx, server, gap, "air");
		check("OK placed=sand pos=" + text(gap) + " falls=true left=0", placeBlock(ctx, mcp, gap, "sand"), "over the edge");
		staysOnTheEdge(ctx, "after sand");

		serverAllows = false;
		try {
			check("ERR NOT_PLACED | the server took dirt at " + text(gap) + " back; it may not allow placing blocks here" + AGAIN,
				placeBlock(ctx, mcp, gap, "dirt"), "over the edge in a protected area");
		} finally {
			serverAllows = true;
		}
		staysOnTheEdge(ctx, "after a refused block");

		var placing = mcp.send("place_block", target(gap, "dirt"));
		ctx.waitFor(mc -> mc.player.getX() > gap.getX() - 0.1);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while placing dirt at " + text(gap)
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "place_block", placing), "when paused at the edge");
		checkKeyboard(ctx, "after pausing at the edge");
		// Long enough to come to rest on blue ice, or to fall.
		ctx.waitTicks(3 * WAIT_TICKS);
		standsAt(ctx, FEET);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		place(ctx, server, EDGE, "stone");
	}

	private static void staysOnTheEdge(ClientGameTestContext ctx, String when) {
		ctx.waitTicks(WAIT_TICKS);
		double side = ctx.computeOnClient(mc -> mc.player.getBoundingBox().maxX);
		if (side > EDGE.getX() + 1) throw new AssertionError("the whole body should be back on the block " + when + ", but reaches to x=" + side);
		standsAt(ctx, FEET);
	}

	private static void refusesWhereTheBlockCannotGo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt", "torch"));
		refuses(ctx, mcp, new BlockPos(0, Y, 2), "dirt", "stone is already there");
		// Vanilla has no torches that hang from a ceiling.
		place(ctx, server, FRONT.above(), "stone");
		refuses(ctx, mcp, FRONT, "torch", "torch does not hold there; it may need a certain block below or beside it");
		clear(ctx, server);
	}

	/** The player jumps and gets the block below them. */
	private static void buildsUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 3", "stone_slab 3", "magma_block"));
		BlockPos feet = new BlockPos(0, FEET, 0);
		refuses(ctx, mcp, feet, "magma_block", "you are in that place, and would come down on magma_block");
		for (String ceiling : List.of("stone", "lava")) {
			placeAsGenerated(ctx, server, feet.above(2), ceiling);
			refuses(ctx, mcp, feet, "dirt", "you are in that place, and would jump into " + ceiling + " at " + text(feet.above(2)));
		}
		clear(ctx, server);
		placeAsGenerated(ctx, server, feet.above(3), "lava");
		server.runCommand("effect give @a jump_boost infinite");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.JUMP_BOOST));
		refuses(ctx, mcp, feet, "dirt", "you are in that place, and would jump into lava at " + text(feet.above(3)));
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.JUMP_BOOST));
		clear(ctx, server);
		standAt(ctx, server, 1.1, FEET, 0.5);
		check("ERR NOT_ALLOWED | you are partly in that place | hint=call goto with the pos= of get_status, which takes you out of it, then call it again",
			placeBlock(ctx, mcp, feet, "dirt"), "partly in the place");
		check("OK pos=" + text(feet.east()), mcp.call(ctx, "goto", BlockScene.target(feet.east())), "out of the place");
		if (ctx.computeOnClient(mc -> mc.player.getBoundingBox().minX < feet.getX() + 1)) throw new AssertionError("goto should take the player out of the place");
		standAt(ctx, server, 0.5, FEET, 0.5);

		check("OK placed=dirt pos=" + text(feet) + " you=" + text(feet.above()) + " left=2", placeBlock(ctx, mcp, feet, "dirt"), "under the feet");
		// With just enough room above.
		place(ctx, server, feet.above(4), "stone");
		check("OK placed=dirt pos=" + text(feet.above()) + " you=" + text(feet.above(2)) + " left=1", placeBlock(ctx, mcp, feet.above(), "dirt"),
			"under the feet again");
		standsAt(ctx, FEET + 2);
		checkKeyboard(ctx, "after building up");
		expectOnServer(server, feet.above(), "dirt", "under the feet");
		clear(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);

		check("OK placed=stone_slab pos=" + text(feet) + " left=2", placeBlock(ctx, mcp, feet, "stone_slab"), "a slab under the feet");
		refuses(ctx, mcp, feet.above(), "dirt", "you are in that place, and a jump does not get you out of it");
		check("OK placed=stone_slab pos=" + text(feet) + " you=" + text(feet.above()) + " left=1", placeBlock(ctx, mcp, feet, "stone_slab"),
			"a slab on the slab under the feet");
		standsAt(ctx, FEET + 1);
		clear(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static void standsAt(ClientGameTestContext ctx, double height) {
		double feet = ctx.computeOnClient(mc -> mc.player.getY());
		if (feet != height || !ctx.computeOnClient(mc -> mc.player.onGround())) {
			throw new AssertionError("the player should stand at " + height + ", but the feet are at " + feet);
		}
	}

	/** What fits around the body needs no jump, but some of it hurts whoever is in it. */
	private static void refusesWhatWouldHurtThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("wither_rose", "sweet_berries", "powder_snow_bucket"));
		BlockPos feet = new BlockPos(0, FEET, 0);
		for (BlockPos pos : List.of(feet, FLOOR)) place(ctx, server, pos.below(), "dirt");
		refuses(ctx, mcp, feet, "wither_rose", "you are in that place, and wither_rose would hurt you");
		refuses(ctx, mcp, feet, "sweet_berries", "you are in that place, and sweet_berry_bush would hurt you");
		refuses(ctx, mcp, feet, "powder_snow_bucket", "you are in that place, and powder_snow would hurt you");
		check("OK placed=wither_rose pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "wither_rose"), "in front of the player");
		clear(ctx, server);
		for (BlockPos pos : List.of(feet, FLOOR)) place(ctx, server, pos.below(), "stone");
	}

	private static void refusesWhatWouldFallOnThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt", "sand"));
		BlockPos aboveHead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, aboveHead.above(), "stone");
		refuses(ctx, mcp, aboveHead, "sand", "sand would fall on you");
		clear(ctx, server);
		// A cave ceiling of gravel from above the head to beside the place. It floats until a block beside it changes.
		BlockPos ceiling = aboveHead.above();
		placeAsGenerated(ctx, server, ceiling, "gravel");
		placeAsGenerated(ctx, server, ceiling.south(), "gravel");
		placeAsGenerated(ctx, server, ceiling.south(3), "stone");
		refuses(ctx, mcp, ceiling.south(2), "dirt", "gravel at " + text(ceiling) + " would fall on you");
		clear(ctx, server);
	}

	/** Gravel that floats until a block beside it changes. */
	private static void refusesWhatWouldTakeTheFloorAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("torch", "dirt"));
		BlockPos feet = new BlockPos(0, FEET, 0);
		placeAsGenerated(ctx, server, feet.below(), "gravel");
		refuses(ctx, mcp, feet, "torch", "gravel at " + text(feet.below()) + " would give way under you");
		// It comes down as well, but the dirt holds the player.
		check("OK placed=dirt pos=" + text(feet) + " you=" + text(feet.above()) + " left=0", placeBlock(ctx, mcp, feet, "dirt"), "on gravel that floats");
		standsAt(ctx, FEET + 1);
		clear(ctx, server);
		place(ctx, server, feet.below(), "stone");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** The player stands on the highest blocks there can be. */
	private static void refusesOutsideTheWorld(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		int highest = server.computeOnServer(s -> s.overworld().getMaxY());
		server.runCommand("fill 0 " + highest + " 0 0 " + highest + " 2 stone");
		GotoDriver.teleport(ctx, server, 0, highest + 1, 0);
		refuses(ctx, mcp, new BlockPos(0, highest + 1, 2), "dirt", "that is outside the world");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** Vanilla sends no click there and does not say so. */
	private static void placesAgainstNothingBeyondTheBorder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		place(ctx, server, FRONT, "stone");
		GotoDriver.border(ctx, server, 2 * FRONT.getZ());
		check("ERR CANNOT_REACH | you see no side of a block beside " + text(FRONT.north()) + " to place it against" + NOWHERE + ASIDE, placeBlock(ctx, mcp, FRONT.north(), "dirt"),
			"against a block beyond the border");
		refuses(ctx, mcp, FLOOR, "dirt", "that is outside the world");
		GotoDriver.noBorder(ctx, server);
		clear(ctx, server);
	}

	private static void waitsForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		summonVillager(ctx, server, FLOOR);
		check("ERR NOT_PLACED | something is in the way of dirt at " + FLOOR_TEXT + ", such as a mob" + AGAIN,
			placeBlock(ctx, mcp, FLOOR, "dirt"), "where a villager stands");
		expectOnServer(server, FLOOR, "air", "where a villager stands");
		var placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitTicks(WAIT_TICKS);
		if (placing.isDone()) throw new AssertionError("place_block should wait for the villager to go away");
		server.runCommand("tp @e[type=villager] 2.5 " + FEET + " 5.5");
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=0", mcp.await(ctx, "place_block", placing), "once the villager is gone");
		removeVillager(ctx, server, FLOOR);
		clear(ctx, server);
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		summonVillager(ctx, server, FLOOR);
		var placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while placing dirt at " + FLOOR_TEXT
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "place_block", placing), "when paused");
		checkKeyboard(ctx, "after pausing");
		removeVillager(ctx, server, FLOOR);
		ctx.waitTicks(WAIT_TICKS);
		expectOnServer(server, FLOOR, "air", "a paused AI should place nothing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	private static void stopsInAJumpWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		BlockPos feet = new BlockPos(0, FEET, 0);
		var placing = mcp.send("place_block", target(feet, "dirt"));
		ctx.waitFor(mc -> !mc.player.onGround());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while placing dirt at " + text(feet)
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "place_block", placing), "when paused in a jump");
		checkKeyboard(ctx, "after pausing in a jump");
		ctx.waitTicks(WAIT_TICKS);
		expectOnServer(server, feet, "air", "a paused AI should place nothing under the feet");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** All that is needed at the start is checked again in every tick until the click, for which a villager keeps the place. */
	private static void stopsWhenItCannotGoOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		summonVillager(ctx, server, FLOOR);
		var placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		server.runCommand("clear @a");
		check("ERR NO_ITEM | you carry no dirt, nor any other block | hint=use one of the blocks you carry; when none of them fits, get some first",
			mcp.await(ctx, "place_block", placing), "when the dirt is gone");
		checkKeyboard(ctx, "after the dirt was gone");

		carry(ctx, server, 0, List.of("dirt"));
		placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		place(ctx, server, FLOOR, "stone");
		check("ERR NOT_ALLOWED | stone is already there | hint=pick another place", mcp.await(ctx, "place_block", placing),
			"when another block comes there");
		removeVillager(ctx, server, FLOOR);
		clear(ctx, server);
	}

	private static void saysWhatThePlayerIsDoing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The pickaxe in hand does nothing when the use key is held; the dirt would be placed.
		carry(ctx, server, 0, List.of("stone_pickaxe", "dirt"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=0", placeBlock(ctx, mcp, FLOOR, "dirt"), "behind a screen");
		ctx.setScreen(() -> null);
		clear(ctx, server);

		carry(ctx, server, 0, List.of("stone_pickaxe", "dirt"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		holdMouse(ctx, true);
		ctx.getInput().holdKey(options -> options.keyUse);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		check("ERR NOT_PLACED | you are using an item, such as a shield" + AGAIN, placeBlock(ctx, mcp, FLOOR, "dirt"),
			"behind the player's shield");
		ctx.getInput().releaseKey(options -> options.keyUse);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		expectOnServer(server, FLOOR, "air", "behind the player's shield");
	}

	private static void goesOnAfterAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(20, "stone_pickaxe"));
		items.add("dirt");
		carry(ctx, server, 0, items);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_PLACED | the user has a screen open" + AGAIN, placeBlock(ctx, mcp, FLOOR, "dirt"), "with the dirt in the inventory, which stays open");
		var placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitTicks(WAIT_TICKS);
		if (placing.isDone()) throw new AssertionError("place_block should wait while the inventory is open");
		if (ctx.computeOnClient(mc -> !mc.player.getMainHandItem().is(Items.STONE_PICKAXE))) {
			throw new AssertionError("no item should move while the inventory is open");
		}
		ctx.setScreen(() -> null);
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=0", mcp.await(ctx, "place_block", placing), "after a screen");
		clear(ctx, server);
	}

	private static void saysWhenTheServerTakesTheBlockBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// One for each time: the server does not tell the client that it still has the block.
		carry(ctx, server, 0, List.of("dirt 3"));
		serverAllows = false;
		try {
			check("ERR NOT_PLACED | the server took dirt at " + FLOOR_TEXT + " back; it may not allow placing blocks here" + AGAIN,
				placeBlock(ctx, mcp, FLOOR, "dirt"), "in a protected area");
			check("ERR NOT_PLACED | the server took dirt at " + FLOOR_TEXT + " back; it may not allow placing blocks here" + AGAIN,
				awaitWhileUndone(ctx, mcp, "place_block", mcp.send("place_block", target(FLOOR, "dirt")), FLOOR), "in a protected area nearby");
			BlockPos feet = new BlockPos(0, FEET, 0);
			check("ERR NOT_PLACED | the server took dirt at " + text(feet) + " back; it may not allow placing blocks here" + AGAIN,
				placeBlock(ctx, mcp, feet, "dirt"), "under the feet in a protected area");
			standsAt(ctx, FEET);
		} finally {
			serverAllows = true;
		}
	}

	private static void staysOnTheMount(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		server.runCommand("summon pig 0.5 " + FEET + " 0.5 {NoAI:1b}");
		server.runCommand("ride @p mount @e[type=pig,limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		check("ERR NOT_ALLOWED | you are riding something, and would get off to place a block | hint=ask the user to change that, then call it again",
			placeBlock(ctx, mcp, FLOOR, "dirt"), "on a pig");
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=pig]");
		ctx.waitFor(mc -> !mc.player.isPassenger());
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static void goesByTheGameMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		gameMode(ctx, server, GameType.ADVENTURE);
		check("ERR NOT_ALLOWED | you cannot place blocks in adventure mode | hint=ask the user to change that, then call it again",
			placeBlock(ctx, mcp, FLOOR, "dirt"), "in adventure mode");
		gameMode(ctx, server, GameType.CREATIVE);
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=unlimited", placeBlock(ctx, mcp, FLOOR, "dirt"), "in creative mode");
		clear(ctx, server);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void takesBlocksInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		check("OK placed=stone pos=" + FLOOR_TEXT + " left=unlimited", placeBlock(ctx, mcp, FLOOR, "stone"), "with nothing in creative mode");
		expectOnServer(server, FLOOR, "stone", "with nothing in creative mode");
		expectCarried(ctx, server, "stone 1", "with nothing in creative mode");
		check("OK placed=oak_planks pos=" + FRONT_TEXT + " left=unlimited", placeBlock(ctx, mcp, FRONT, "oak_planks"), "a second kind in creative mode");
		expectOnServer(server, FRONT, "oak_planks", "a second kind in creative mode");
		expectCarried(ctx, server, "oak_planks 1, stone 1", "a second kind in creative mode");
		clear(ctx, server);
		check("ERR INVALID_ARGUMENT | no item oak_plank places a block | hint=write the id of the item that places it, such as oak_planks, torch or wheat_seeds",
			placeBlock(ctx, mcp, FLOOR, "oak_plank"), "no such block in creative mode");
		check("ERR INVALID_ARGUMENT | no item water places a block | hint=call use with water_bucket", placeBlock(ctx, mcp, FLOOR, "water"), "water in creative mode");
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		var placing = mcp.send("place_block", target(FLOOR, "dirt"));
		ctx.waitTicks(WAIT_TICKS);
		if (placing.isDone()) throw new AssertionError("place_block should wait while the inventory is open in creative mode");
		expectCarried(ctx, server, "oak_planks 1, stone 1", "while the inventory is open in creative mode");
		// As the key does. The screen of creative mode has a menu of its own, which would otherwise stay the open one.
		ctx.runOnClient(mc -> mc.player.closeContainer());
		check("OK placed=dirt pos=" + FLOOR_TEXT + " left=unlimited", mcp.await(ctx, "place_block", placing), "after a screen in creative mode");
		clear(ctx, server);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** In a full inventory, a new block takes the place of a plain one, here outside the hotbar, and of nothing else. */
	private static void losesNothingButBlocksInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.CREATIVE);
		List<String> items = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "stick"));
		items.set(20, "dirt 64");
		items.set(30, "granite[custom_name=Mine]");
		carry(ctx, server, 1, items);
		check("OK placed=stone pos=" + FLOOR_TEXT + " left=unlimited" + InventoryFullGameTest.FULL, placeBlock(ctx, mcp, FLOOR, "stone"),
			"with a full inventory in creative mode");
		expectOnServer(server, FLOOR, "stone", "with a full inventory in creative mode");
		expectCarried(ctx, server, "granite 1, stick 34, stone 1", "with a full inventory in creative mode");
		clear(ctx, server);
		items.set(20, "stick");
		carry(ctx, server, 1, items);
		check("ERR NO_ITEM | there is no room in your inventory for stone | hint=call drop with something that you no longer need, then call it again",
			placeBlock(ctx, mcp, FLOOR, "stone"), "without room in creative mode");
		expectCarried(ctx, server, "granite 1, stick 35", "without room in creative mode");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String block, String reason) {
		check("ERR NOT_ALLOWED | " + reason + " | hint=pick another place", placeBlock(ctx, mcp, pos, block), block + " at " + text(pos));
	}

	private static String placeBlock(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String block) {
		return mcp.call(ctx, "place_block", target(pos, block));
	}

	private static JsonObject target(BlockPos pos, String block) {
		JsonObject o = BlockScene.target(pos);
		o.addProperty("block", block);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) {
			throw new AssertionError("place_block " + when + ": expected <" + expected + "> but was <" + actual + ">");
		}
	}
}
