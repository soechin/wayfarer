package wayfarer.gametest;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.isItem;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** chest lists what is in a chest, puts items in and takes them out. It moves nothing when it cannot move everything, and opens none that it should not. */
public class ChestGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call chest with only the position to see what is in it";
	private static final String CHEST = "chest at " + text(FLOOR);
	/** What an error says after 7 cobblestone were moved. */
	private static final String PUT_IN = "; before that you put in 7 cobblestone, which the server has not confirmed: look into it with chest before you do that again";
	private static final String AFTER_THE_FIGHT = " | hint=call get_status until it no longer says fighting=true, then call get_surroundings and go on";
	/** The other half of the large chest that {@link #placeLargeChest} places. */
	private static final BlockPos OTHER_HALF = FLOOR.east();
	private static final int CHEST_SLOTS = 27;
	/** Long enough for the call to end before the chest opens, and for the player to close it before the server has confirmed what was moved. */
	private static final int LATE = 4;

	/** Whether the server lets players use blocks, as a protected area does not. */
	private static volatile boolean serverAllows = true;
	/** Whether it opens a chest only {@link #LATE} ticks after the click. */
	private static volatile boolean opensLate;
	/** In how many ticks it opens the one that was clicked on; negative without one. */
	private static volatile int opensIn = -1;
	/** Whether it has got a click on a block since the last call of {@link #sendUntilClicked}. */
	private static volatile boolean clicked;
	/** How many chests have opened on the client since then. */
	private static int opened;

	static {
		// Once, also when the test runs again in the same game: they cannot be taken back, and would count a chest twice.
		UseBlockCallback.EVENT.register((_, level, _, _) -> level.isClientSide() ? InteractionResult.PASS : answer());
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (opensIn >= 0 && opensIn-- == 0) player(s).openMenu(s.overworld().getBlockState(FLOOR).getMenuProvider(s.overworld(), FLOOR));
		});
		ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
			if (screen instanceof ContainerScreen) opened++;
		});
	}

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
			// At the start, because the next reply would tell of the night.
			MobScene.allowMonsters(server);
			listsWhatIsInIt(ctx, server, mcp);
			usesALargeChestAsOne(ctx, server, mcp);
			putsItemsIn(ctx, server, mcp);
			takesItemsOut(ctx, server, mcp);
			choosesBetweenTools(ctx, server, mcp);
			movesNothingWithoutEverything(ctx, server, mcp);
			opensNoneThatIsKeptShut(ctx, server, mcp);
			opensNoOtherKindThatIsKeptShut(ctx, server, mcp);
			doesNotAngerPiglins(ctx, server, mcp);
			opensEveryKind(ctx, server, mcp);
			needsAChestInSight(ctx, server, mcp);
			opensNoneBeyondTheBorder(ctx, server, mcp);
			saysWhatItCannotDo(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			saysWhatTheServerLeftInTheChest(ctx, server, mcp);
			saysHowManyCameOut(ctx, server, mcp);
			for (int ticks = 0; ticks <= 3; ticks++) losesNothingWhenPaused(ctx, server, mcp, "chest", ContainerScreen.class, ticks);
			losesNothingWhenPaused(ctx, server, mcp, "shulker_box", ShulkerBoxScreen.class, 1);
			saysWhatWasMovedWhenItIsStopped(ctx, server, mcp);
			closesAChestThatOpensTooLate(ctx, server, mcp);
			knowsWhatWasFoundMeanwhile(ctx, server, mcp);
			fightsAlthoughAChestOpensTooLate(ctx, server, mcp);
		}
	}

	/** What the server does with a click on a block. */
	private static InteractionResult answer() {
		clicked = true;
		if (!serverAllows) return InteractionResult.FAIL;
		if (!opensLate) return InteractionResult.PASS;
		opensIn = LATE;
		return InteractionResult.SUCCESS;
	}

	private static void listsWhatIsInIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("dirt 3"));
		holdMouse(ctx, false);
		check("OK chest_free=27 free=35\nitems none=true", look(ctx, mcp), "with nothing in it");
		checkKeyboard(ctx, "after looking into a chest");
		checkNoScreen(ctx, false, "looking into a chest");

		fill(server, FLOOR, List.of("cobblestone 64", "bow[damage=300]", "cobblestone 10"));
		check("OK chest_free=24 free=35\nitems\n- cobblestone n=74\n- bow uses=84", look(ctx, mcp), "with something in it");
		expectCarried(ctx, server, "dirt 3", "after looking into a chest");
		expectInChest(server, "bow 1, cobblestone 74", "after looking into it");
		clear(ctx, server);
	}

	private static void usesALargeChestAsOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeLargeChest(ctx, server);
		fill(server, FLOOR, List.of("bread 5"));
		fill(server, OTHER_HALF, Collections.nCopies(CHEST_SLOTS, "stone_pickaxe"));
		carry(ctx, server, 0, List.of("dirt 3"));
		check("OK chest_free=26 free=35 other_half=" + text(OTHER_HALF) + "\nitems\n- stone_pickaxe n=27 uses=131\n- bread n=5", look(ctx, mcp),
			"with a large one");
		check("OK chest_free=26 free=35 other_half=" + text(FLOOR) + "\nitems\n- stone_pickaxe n=27 uses=131\n- bread n=5",
			call(ctx, mcp, target(OTHER_HALF)), "with the other half");
		JsonObject put = target(OTHER_HALF);
		put.addProperty("put", "dirt");
		check("OK chest_free=25 free=36\nput\n- dirt n=3 carry=0", call(ctx, mcp, put), "with only room in the other half");
		expectInChest(server, "bread 5, dirt 3", "with only room in the other half");
		clear(ctx, server);
	}

	private static void putsItemsIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("cobblestone 64", "dirt 3", "cobblestone 10", "bread 5"));
		check("OK chest_free=24 free=35\nput\n- cobblestone n=74 carry=0\n- bread n=5 carry=0", put(ctx, mcp, "minecraft:cobblestone, bread,cobblestone", null),
			"with several items");
		expectCarried(ctx, server, "dirt 3", "after putting several items in");
		expectInChest(server, "bread 5, cobblestone 74", "after putting several items in");
		checkKeyboard(ctx, "after putting items in");

		carry(ctx, server, 0, List.of("cobblestone 64", "cobblestone 10"));
		check("OK chest_free=24 free=35\nput\n- cobblestone n=20 carry=54", put(ctx, mcp, "cobblestone", 20), "with a count");
		expectCarried(ctx, server, "cobblestone 54", "after putting some in");
		expectInChest(server, "bread 5, cobblestone 94", "after putting some in");
		clear(ctx, server);
	}

	private static void takesItemsOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		fill(server, FLOOR, List.of("cobblestone 64", "bread 5", "cobblestone 40", "coal 7"));
		carry(ctx, server, 0, List.of("dirt 3", "cobblestone 60"));
		// Four go to the 60, and the other two into an empty slot.
		check("OK chest_free=23 free=33\ntook\n- cobblestone n=6 carry=66", take(ctx, mcp, "cobblestone", 6), "with a count");
		expectCarried(ctx, server, "cobblestone 66, dirt 3", "after taking some out");
		expectInChest(server, "bread 5, coal 7, cobblestone 98", "after taking some out");

		check("OK chest_free=26 free=31\ntook\n- bread n=5 carry=5\n- cobblestone n=98 carry=164", take(ctx, mcp, "bread,cobblestone", null),
			"with several items");
		expectCarried(ctx, server, "bread 5, cobblestone 164, dirt 3", "after taking several items out");
		expectInChest(server, "coal 7", "after taking several items out");
		clear(ctx, server);
	}

	private static void choosesBetweenTools(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> pickaxes = List.of("stone_pickaxe[damage=9]", "stone_pickaxe[damage=50]", "stone_pickaxe[enchantments={unbreaking:1},damage=90]");
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, pickaxes);
		check("OK chest_free=26 free=34\nput\n- stone_pickaxe n=1 carry=2", put(ctx, mcp, "stone_pickaxe", 1), "with several tools");
		check("OK chest_free=26 free=34\nitems\n- stone_pickaxe uses=81", look(ctx, mcp), "after putting in the most worn plain tool");

		fill(server, FLOOR, pickaxes);
		carry(ctx, server, 0, List.of());
		check("OK chest_free=25 free=35\ntook\n- stone_pickaxe n=1 carry=1", take(ctx, mcp, "stone_pickaxe", 1), "with several tools in it");
		check("OK chest_free=25 free=35\nitems\n- stone_pickaxe uses=122\n- stone_pickaxe uses=81", look(ctx, mcp), "after taking out the enchanted tool");
		clear(ctx, server);
	}

	private static void movesNothingWithoutEverything(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		fill(server, FLOOR, Stream.concat(Collections.nCopies(CHEST_SLOTS - 1, "stone_pickaxe").stream(), Stream.of("cobblestone 60")).toList());
		carry(ctx, server, 0, List.of("cobblestone 10", "dirt 3"));
		server.runCommand("item replace entity @a armor.head with iron_helmet");
		server.runCommand("item replace entity @a weapon.offhand with bread 9");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		check("ERR NO_ITEM | you carry no iron_helmet or bread in the inventory | hint=call get_status to see what you carry",
			put(ctx, mcp, "iron_helmet,dirt,bread", null), "with what is worn and in the off hand");
		check("ERR NO_ITEM | you carry only 10 cobblestone | hint=leave out count to put in all of it", put(ctx, mcp, "cobblestone", 11), "with too few");
		check("ERR NOT_ALLOWED | the " + CHEST + " has room for only 4 of 10 cobblestone, 0 of 3 dirt"
			+ " | hint=put in fewer, take something out first, or use another chest", put(ctx, mcp, "cobblestone,dirt", null), "without room in it");
		check("ERR NO_ITEM | there is no bread in the " + CHEST + AGAIN, take(ctx, mcp, "cobblestone,bread", null), "without the item in it");
		check("ERR NO_ITEM | the " + CHEST + " has only 60 cobblestone | hint=leave out count to take all of it", take(ctx, mcp, "cobblestone", 61),
			"with too few in it");
		expectCarried(ctx, server, "cobblestone 10, dirt 3", "after nothing could be moved");

		carry(ctx, server, 0, Stream.concat(Collections.nCopies(Inventory.INVENTORY_SIZE - 1, "stone_pickaxe").stream(), Stream.of("cobblestone 60")).toList());
		check("ERR NOT_ALLOWED | you have room for only 4 of 5 cobblestone | hint=take fewer, or put in, place or drop something you carry first",
			take(ctx, mcp, "cobblestone", 5), "without room in the inventory");
		expectCarried(ctx, server, "cobblestone 60, stone_pickaxe 35", "without room in the inventory");
		expectInChest(server, "cobblestone 60, stone_pickaxe 26", "after nothing could be moved");
		clear(ctx, server);
	}

	private static void opensNoneThatIsKeptShut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=get that out of the way first, or use another chest";
		carry(ctx, server, 0, List.of());
		place(ctx, server, FLOOR, "chest");
		place(ctx, server, FRONT, "glass");
		check("OK chest_free=27 free=36\nitems none=true", look(ctx, mcp), "below glass");
		place(ctx, server, FRONT, "stone");
		check("ERR NOT_ALLOWED | stone at " + text(FRONT) + " keeps the " + CHEST + " shut" + hint, look(ctx, mcp), "below stone");
		clear(ctx, server);

		placeLargeChest(ctx, server);
		place(ctx, server, OTHER_HALF.above(), "stone");
		check("ERR NOT_ALLOWED | stone at " + text(OTHER_HALF.above()) + " keeps the " + CHEST + " shut" + hint, look(ctx, mcp), "with stone on the other half");
		clear(ctx, server);

		place(ctx, server, FLOOR, "chest");
		MobScene.summon(ctx, server, "cat", FRONT, "NoAI:1b,Sitting:1b");
		check("ERR NOT_ALLOWED | a sitting cat at " + text(FRONT) + " keeps the " + CHEST + " shut" + hint, look(ctx, mcp), "below a cat");
		MobScene.removeMobs(ctx, server);
		check("OK chest_free=27 free=36\nitems none=true", look(ctx, mcp), "without the cat");
		clear(ctx, server);
	}

	private static void doesNotAngerPiglins(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		BlockPos aside = new BlockPos(2, FEET, -2);
		MobScene.summon(ctx, server, "piglin", aside, "NoAI:1b,IsImmuneToZombification:1b");
		check("ERR NOT_ALLOWED | opening the " + CHEST + " angers the piglins that see you: piglin pos=" + text(aside) + " dir=ne dist=3"
			+ " | hint=place blocks with place_block so that they no longer see you,"
			+ " or call chest again when get_surroundings no longer lists them", look(ctx, mcp), "with a piglin");
		server.runCommand("fill 1 " + FEET + " -1 2 " + (FEET + 2) + " -1 stone");
		server.runCommand("fill 1 " + FEET + " -2 1 " + (FEET + 2) + " -2 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, -2)).is(Blocks.STONE));
		check("OK chest_free=27 free=36\nitems none=true", look(ctx, mcp), "with a piglin behind a wall");
		clear(ctx, server);
		MobScene.removeMobs(ctx, server);

		place(ctx, server, FLOOR, "chest");
		MobScene.summon(ctx, server, "piglin", aside, "NoAI:1b,IsImmuneToZombification:1b,IsBaby:1b");
		check("OK chest_free=27 free=36\nitems none=true", look(ctx, mcp), "with a young piglin");
		MobScene.removeMobs(ctx, server);
		clear(ctx, server);
	}

	/** All but the plain chest: get_surroundings names them, and they are used in the same way. */
	private static void opensEveryKind(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String kind : List.of("trapped_chest", "copper_chest", "waxed_oxidized_copper_chest", "barrel", "shulker_box", "red_shulker_box", "ender_chest")) {
			place(ctx, server, FLOOR, kind);
			carry(ctx, server, 0, List.of("dirt 3"));
			String line = "\n- " + kind + " pos=" + text(FLOOR) + " dir=s dist=2";
			String around = mcp.call(ctx, "get_surroundings");
			if (!around.contains(line)) throw new AssertionError("get_surroundings with " + kind + ": expected <" + line + "> in <" + around + ">");
			check("OK chest_free=26 free=36\nput\n- dirt n=3 carry=0", put(ctx, mcp, "dirt", null), "with " + kind);
			check("OK chest_free=26 free=36\nitems\n- dirt n=3", look(ctx, mcp), "with " + kind);
			check("OK chest_free=27 free=35\ntook\n- dirt n=3 carry=3", take(ctx, mcp, "dirt", null), "with " + kind);
			expectCarried(ctx, server, "dirt 3", "after using " + kind);
			clear(ctx, server);
		}

		place(ctx, server, FLOOR, "shulker_box");
		carry(ctx, server, 0, List.of("red_shulker_box", "dirt 3"));
		check("ERR NOT_ALLOWED | the shulker_box at " + text(FLOOR) + " does not take red_shulker_box | hint=put it into another kind of chest",
			put(ctx, mcp, "dirt,red_shulker_box", null), "with a shulker box for another one");
		expectCarried(ctx, server, "dirt 3, red_shulker_box 1", "with a shulker box for another one");
		clear(ctx, server);
	}

	/** Each kind by its own rule. */
	private static void opensNoOtherKindThatIsKeptShut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " shut | hint=get that out of the way first, or use another chest";
		String empty = "\nitems none=true";
		carry(ctx, server, 0, List.of());
		place(ctx, server, FRONT, "stone");
		place(ctx, server, FLOOR, "barrel");
		check("OK chest_free=27 free=36" + empty, look(ctx, mcp), "with a barrel below stone");
		place(ctx, server, FLOOR, "ender_chest");
		check("ERR NOT_ALLOWED | stone at " + text(FRONT) + " keeps the ender_chest at " + text(FLOOR) + hint, look(ctx, mcp), "with an ender chest below stone");
		place(ctx, server, FLOOR, "trapped_chest");
		check("ERR NOT_ALLOWED | stone at " + text(FRONT) + " keeps the trapped_chest at " + text(FLOOR) + hint, look(ctx, mcp),
			"with a trapped chest below stone");

		String shut = " keeps the shulker_box at " + text(FLOOR) + hint;
		place(ctx, server, FLOOR, "shulker_box[facing=east]");
		check("OK chest_free=27 free=36" + empty, look(ctx, mcp), "with a shulker box to the side below stone");
		// While its lid still goes down, it opens again whatever is beside it.
		ctx.waitFor(mc -> ((ShulkerBoxBlockEntity) mc.level.getBlockEntity(FLOOR)).getAnimationStatus() == ShulkerBoxBlockEntity.AnimationStatus.CLOSED);
		place(ctx, server, FLOOR.east(), "glass");
		check("ERR NOT_ALLOWED | glass at " + text(FLOOR.east()) + shut, look(ctx, mcp), "with a shulker box beside glass");
		clear(ctx, server);
		place(ctx, server, FLOOR, "shulker_box");
		server.runCommand("summon oak_boat 0.5 " + FRONT.getY() + " 2.5 {NoGravity:1b}");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, new AABB(FRONT)).isEmpty());
		check("ERR NOT_ALLOWED | something at " + text(FRONT) + shut, look(ctx, mcp), "with a shulker box below a boat");
		MobScene.removeMobs(ctx, server);
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, new AABB(FRONT)).isEmpty());
		check("OK chest_free=27 free=36" + empty, look(ctx, mcp), "without the boat");
		clear(ctx, server);
	}

	private static void needsAChestInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=name the position of a chest, or place one with place_block";
		check("ERR CANNOT_REACH | there is no chest at " + text(FLOOR) + ", but air" + hint, look(ctx, mcp), "without a chest");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "chest");
		check("ERR CANNOT_REACH | " + text(far) + " is too far away; you reach 4.5 blocks from your eyes | hint=go closer with goto, then call it again",
			call(ctx, mcp, target(far)), "too far from a chest");
		place(ctx, server, FLOOR, "furnace");
		check("ERR CANNOT_REACH | there is no chest at " + text(FLOOR) + ", but furnace" + hint, look(ctx, mcp), "with a furnace");
		place(ctx, server, FLOOR, "chest");
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 1)).is(Blocks.GLASS));
		check("ERR CANNOT_REACH | glass at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR)
			+ " | hint=break that first with break_block, or go with goto to where you can see the block", look(ctx, mcp), "behind a wall");
		clear(ctx, server);
	}

	/** Vanilla sends no click there and does not say so. */
	private static void opensNoneBeyondTheBorder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		GotoDriver.border(ctx, server, 2 * FLOOR.getZ());
		check("ERR NOT_ALLOWED | that is outside the world | hint=pick another block", look(ctx, mcp), "beyond the border");
		GotoDriver.noBorder(ctx, server);
		clear(ctx, server);
	}

	private static void saysWhatItCannotDo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("dirt 3"));
		JsonObject both = arguments("put", "dirt", null);
		both.addProperty("take", "bread");
		check("ERR INVALID_ARGUMENT | put and take do not go together; call chest once for each", call(ctx, mcp, both), "with put and take");
		JsonObject onlyCount = target(FLOOR);
		onlyCount.addProperty("count", 3);
		String single = "ERR INVALID_ARGUMENT | count needs put or take with a single item; call chest once for each item";
		check(single, call(ctx, mcp, onlyCount), "with only a count");
		check(single, put(ctx, mcp, "dirt,bread", 3), "with a count for two items");
		check("ERR INVALID_ARGUMENT | count must be at least 1", put(ctx, mcp, "dirt", 0), "with none");
		check("ERR INVALID_ARGUMENT | put must have something before and after each comma", put(ctx, mcp, "dirt,", null), "with a comma at the end");
		check("ERR INVALID_ARGUMENT | there is no item dirty" + BlockScene.NO_SUCH_ITEM, put(ctx, mcp, "dirt,dirty", null), "with a wrong item");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a chest in spectator mode | hint=ask the user to change that, then call it again", look(ctx, mcp), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		expectCarried(ctx, server, "dirt 3", "after wrong arguments");
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		serverAllows = false;
		try {
			check("ERR NOT_MOVED | the chest did not open" + AGAIN, look(ctx, mcp), "in a protected area");
		} finally {
			serverAllows = true;
		}
		leavesTheChestOfThePlayerOpen(ctx);
		check("ERR NOT_MOVED | the server put the items back; it may not allow using this chest" + AGAIN, putWhileTheServerSends(ctx, server, mcp, true),
			"when the server puts it back");
		clear(ctx, server);
		place(ctx, server, FLOOR, "chest");
		check("OK chest_free=26 free=35\nput\n- dirt n=3 carry=3", putWhileTheServerSends(ctx, server, mcp, false), "when the player picks up the same item");
		clear(ctx, server);
	}

	/** What it leaves where it was moved to is not to be moved again. */
	private static void saysWhatTheServerLeftInTheChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("cobblestone 20", "dirt 10"));
		// Vanilla (ChestMenu): the slots of the chest, the rest of the inventory, then the hotbar, where the dirt is second.
		int dirt = CHEST_SLOTS + Inventory.INVENTORY_SIZE - Inventory.SELECTION_SIZE + 1;
		server.runOnServer(_ -> SlowServer.refuse(slot -> slot == dirt));
		check("ERR NOT_MOVED | the server put back 10 dirt, but not 20 cobblestone, which the chest has now; it may not allow using this chest" + AGAIN,
			put(ctx, mcp, "cobblestone,dirt", null), "when the server puts back only the dirt");
		server.runOnServer(_ -> SlowServer.goOn());
		expectCarried(ctx, server, "dirt 10", "when the server puts back only the dirt");
		expectInChest(server, "cobblestone 20", "when the server puts back only the dirt");
		clear(ctx, server);
	}

	/** As a hopper below the chest or another player does. */
	private static void saysHowManyCameOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		fill(server, FLOOR, List.of("cobblestone 20"));
		carry(ctx, server, 0, List.of());
		server.runOnServer(s -> SlowServer.beforeAClick(() -> player(s).containerMenu.getSlot(0).remove(1)));
		check("OK chest_free=27 free=35\ntook\n- cobblestone n=19 carry=19", take(ctx, mcp, "cobblestone", null), "when one of them goes away before");
		expectCarried(ctx, server, "cobblestone 19", "when one of them goes away before");
		clear(ctx, server);
	}

	/**
	 * Puts in dirt, and then does to the client what the packets of a server do that gives as much back (ClientPacketListener.handleContainerSetSlot).
	 * Only a server knows how it does that.
	 *
	 * @param emptied whether it also takes it out of the chest again
	 */
	private static String putWhileTheServerSends(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean emptied) {
		carry(ctx, server, 0, List.of("dirt 3"));
		var putting = mcp.send("chest", arguments("put", "dirt", null));
		while (!putting.isDone()) {
			ctx.runOnClient(mc -> {
				var menu = mc.player.containerMenu;
				var inChest = menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && isItem(slot.getItem(), "dirt")).findFirst();
				if (inChest.isEmpty() || count(mc.player, "dirt") > 0) return;
				ItemStack dirt = inChest.get().getItem().copy();
				int first = menu.slots.stream().filter(slot -> slot.container instanceof Inventory).findFirst().orElseThrow().index;
				menu.setItem(first, menu.getStateId() + 1, dirt);
				if (emptied) menu.setItem(inChest.get().index, menu.getStateId() + 1, ItemStack.EMPTY);
			});
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "chest", putting);
		ctx.waitTicks(2);
		// The server does not know of this dirt, so it would stay.
		ctx.runOnClient(mc -> mc.player.getInventory().clearContent());
		return reply;
	}

	/** B works while the chest is open. Whenever that is, all items are either still there or moved. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind,
			Class<? extends Screen> screen, int ticks) {
		place(ctx, server, FLOOR, kind);
		carry(ctx, server, 0, List.of("cobblestone 64", "dirt 3"));
		var putting = mcp.send("chest", arguments("put", "cobblestone", 7));
		ctx.waitForScreen(screen);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "chest", putting);
		String when = "when paused " + ticks + " ticks after the " + kind + " opened";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		boolean moved = ctx.computeOnClient(mc -> count(mc.player, "cobblestone")) == 57;
		check("ERR PAUSED | the user paused you while using the " + kind + " at " + text(FLOOR) + (moved ? PUT_IN : "")
			+ " | hint=call get_status until it no longer says paused=true, then go on", reply, when);
		expectCarried(ctx, server, moved ? "cobblestone 57, dirt 3" : "cobblestone 64, dirt 3", when);
		expectInChest(server, moved ? "cobblestone 7" : "", when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	/** Without that the AI would put them in once more. */
	private static void saysWhatWasMovedWhenItIsStopped(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("cobblestone 64"));
		var putting = sendUntilClicked(ctx, mcp, arguments("put", "cobblestone", 7));
		ctx.waitFor(mc -> count(mc.player, "cobblestone") == 57);
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		check("ERR NOT_MOVED | the chest was closed; the user did it, or it is out of reach or gone" + PUT_IN + AGAIN, mcp.await(ctx, "chest", putting),
			"when the player closes it");
		expectCarried(ctx, server, "cobblestone 57", "after the player closed the chest");
		expectInChest(server, "cobblestone 7", "after the player closed it");
		clear(ctx, server);
	}

	/** The AI cancels the call when the server has got the click but has not opened the chest. */
	private static void closesAChestThatOpensTooLate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("dirt 3"));
		holdMouse(ctx, false);
		sendUntilClicked(ctx, mcp, target(FLOOR));
		mcp.cancelLast();
		ctx.waitTicks(LATE + 5);
		if (opened != 1) throw new AssertionError("the chest should have opened after the call was cancelled");
		checkNoScreen(ctx, false, "a chest that opened after the call was cancelled");
		check("OK chest_free=27 free=35\nitems none=true", look(ctx, mcp), "after one that opened too late");
		clear(ctx, server);
	}

	/** The client hears of what the player picks up in the moment in which a chest closes, also when that has opened only after the call. */
	private static void knowsWhatWasFoundMeanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("dirt 3"));
		server.runOnServer(_ -> SlowServer.findWhenClosing(Items.APPLE.getDefaultInstance()));
		sendUntilClicked(ctx, mcp, target(FLOOR));
		mcp.cancelLast();
		ctx.waitTicks(LATE + 5);
		expectCarried(ctx, server, "apple 1, dirt 3", "after picking up an apple while a chest closed that opened too late");
		clear(ctx, server);
	}

	/** With a screen open the player cannot hit. */
	private static void fightsAlthoughAChestOpensTooLate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "chest");
		carry(ctx, server, 0, List.of("iron_sword"));
		// The mob has no AI, so it does not follow a player who is pushed away from it.
		server.runCommand("attribute @p knockback_resistance base set 1");
		MobScene.summon(ctx, server, "zombified_piglin", new BlockPos(1, FEET, -1), "NoAI:1b");
		var looking = sendUntilClicked(ctx, mcp, target(FLOOR));
		server.runCommand("damage @p 1 mob_attack by @e[type=zombified_piglin,limit=1]");
		check("ERR ATTACKED | a mob attacked you while using the " + CHEST + "; you are fighting it off" + AFTER_THE_FIGHT, mcp.await(ctx, "chest", looking),
			"when a mob attacks");
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput);
		if (opened != 1) throw new AssertionError("the chest should have opened during the fight");
		checkNoScreen(ctx, false, "a chest that opened during a fight");
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("\n- attacked by=zombified_piglin killed=zombified_piglin ")) throw new AssertionError("the player should win the fight: " + told);
		MobScene.removeMobs(ctx, server);
		clear(ctx, server);
	}

	/** Calls the tool and waits until the server has got the click, which opens the chest {@link #LATE} ticks after that. */
	private static CompletableFuture<HttpResponse<String>> sendUntilClicked(ClientGameTestContext ctx, McpTestClient mcp, JsonObject arguments) {
		clicked = false;
		opened = 0;
		opensLate = true;
		var using = mcp.send("chest", arguments);
		while (!clicked) ctx.waitTick();
		opensLate = false;
		return using;
	}

	/** After a call whose chest did not open, the player opens it themselves. */
	private static void leavesTheChestOfThePlayerOpen(ClientGameTestContext ctx) {
		ctx.getInput().lookAt(FLOOR);
		ctx.waitTick();
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitForScreen(ContainerScreen.class);
		ctx.waitTicks(5);
		if (ctx.computeOnClient(mc -> mc.gui.screen() == null)) throw new AssertionError("the chest that the player opened should stay open");
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
	}

	private static void placeLargeChest(ClientGameTestContext ctx, TestServerContext server) {
		placeAsGenerated(ctx, server, FLOOR, "chest[facing=north,type=left]");
		placeAsGenerated(ctx, server, OTHER_HALF, "chest[facing=north,type=right]");
	}

	/** Puts these into its slots, from the first one on. */
	private static void fill(TestServerContext server, BlockPos chest, List<String> items) {
		String at = text(chest).replace(',', ' ');
		for (int slot = 0; slot < items.size(); slot++) server.runCommand("item replace block " + at + " container." + slot + " with " + items.get(slot));
	}

	/** That the block in front of the player has exactly this in it, by id. */
	private static void expectInChest(TestServerContext server, String expected, String when) {
		String found = server.computeOnServer(s -> {
			Container chest = (Container) s.overworld().getBlockEntity(FLOOR);
			Map<String, Integer> all = new TreeMap<>();
			IntStream.range(0, chest.getContainerSize()).mapToObj(chest::getItem).filter(stack -> !stack.isEmpty())
				.forEach(stack -> all.merge(stack.getItem().toString().replace("minecraft:", ""), stack.getCount(), Integer::sum));
			return String.join(", ", all.entrySet().stream().map(item -> item.getKey() + " " + item.getValue()).toList());
		});
		if (!found.equals(expected)) throw new AssertionError("chest " + when + ": it should have <" + expected + "> but has <" + found + ">");
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, JsonObject arguments) {
		String reply = mcp.call(ctx, "chest", arguments);
		// Until the server has closed the chest, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static String look(ClientGameTestContext ctx, McpTestClient mcp) {
		return call(ctx, mcp, target(FLOOR));
	}

	private static String put(ClientGameTestContext ctx, McpTestClient mcp, String items, Integer count) {
		return call(ctx, mcp, arguments("put", items, count));
	}

	private static String take(ClientGameTestContext ctx, McpTestClient mcp, String items, Integer count) {
		return call(ctx, mcp, arguments("take", items, count));
	}

	private static JsonObject arguments(String way, String items, Integer count) {
		JsonObject o = target(FLOOR);
		o.addProperty(way, items);
		if (count != null) o.addProperty("count", count);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("chest " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
