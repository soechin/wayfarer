package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import wayfarer.client.PauseControls;
import wayfarer.client.smelting.Supplies;
import wayfarer.core.smelting.Furnace;
import wayfarer.core.smelting.FurnaceKind;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.isItem;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * smelt puts items and just enough fuel into a furnace, a blast furnace or a smoker, takes out what is done, and tells when it is done or
 * has stopped. It moves nothing when it cannot move everything.
 */
public class SmeltGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call smelt again without an item to see what is in the furnace";
	private static final String AT = " pos=" + text(FLOOR) + " ";
	/** Longer than the two items take that the scenarios with an event smelt. */
	private static final int TWO_ITEMS = 2 * Furnace.ITEM_TICKS + 100;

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
		ClientTickEvents.END_CLIENT_TICK.register(_ -> LateNumbers.arrive());
		UseBlockCallback.EVENT.register((_, level, _, _) -> level.isClientSide() || serverAllows ? InteractionResult.PASS : InteractionResult.FAIL);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			knowsHowLongEverythingTakes(ctx, server);
			smeltsAndTakesOut(ctx, server, mcp);
			knowsFuelThatHasJustBegunToBurn(ctx, server, mcp);
			usesTheFasterFurnaces(ctx, server, mcp);
			saysWhenABlastFurnaceStops(ctx, server, mcp);
			standsStillWhileThePlayerIsAway(ctx, server, mcp);
			saysWhenTheFurnaceStops(ctx, server, mcp);
			takesFromSeveralStacks(ctx, server, mcp);
			changesTheFuel(ctx, server, mcp);
			leavesSpecialItemsAlone(ctx, server, mcp);
			movesNothingWithoutEverything(ctx, server, mcp);
			needsAFurnaceInSight(ctx, server, mcp);
			saysWhatItCannotSmelt(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			boolean moved = false;
			for (int ticks = 0; ticks <= 3; ticks++) moved |= losesNothingWhenPaused(ctx, server, mcp, "furnace", "raw_iron", FurnaceScreen.class, ticks);
			if (!moved) throw new AssertionError("smelt: one of the pauses should come after the items were moved");
			losesNothingWhenPaused(ctx, server, mcp, "blast_furnace", "raw_iron", BlastFurnaceScreen.class, 1);
			losesNothingWhenPaused(ctx, server, mcp, "smoker", "beef", SmokerScreen.class, 1);
		}
	}

	/** The server does not send how long a fuel burns, nor how much faster it makes some furnaces, so the client has the times of vanilla in tables. */
	private static void knowsHowLongEverythingTakes(ClientGameTestContext ctx, TestServerContext server) {
		knowsHowLongEverythingTakes(ctx, server, FurnaceKind.FURNACE, BlockEntityTypes.FURNACE, Blocks.FURNACE, RecipeType.SMELTING);
		knowsHowLongEverythingTakes(ctx, server, FurnaceKind.BLAST_FURNACE, BlockEntityTypes.BLAST_FURNACE, Blocks.BLAST_FURNACE, RecipeType.BLASTING);
		knowsHowLongEverythingTakes(ctx, server, FurnaceKind.SMOKER, BlockEntityTypes.SMOKER, Blocks.SMOKER, RecipeType.SMOKING);
	}

	private static void knowsHowLongEverythingTakes(ClientGameTestContext ctx, TestServerContext server, FurnaceKind kind, BlockEntityType<?> type,
			Block block, RecipeType<? extends AbstractCookingRecipe> recipes) {
		Map<String, Integer> onServer = server.computeOnServer(s -> {
			VanillaFurnace furnace = new VanillaFurnace(type, block, recipes);
			furnace.setLevel(s.overworld());
			return burnTimes(stack -> furnace.burns(s.overworld(), stack));
		});
		Map<String, Integer> onClient = ctx.computeOnClient(_ -> burnTimes(stack -> Supplies.burns(stack, kind)));
		if (onServer.isEmpty() || !onServer.equals(onClient)) {
			throw new AssertionError("the fuels should burn as long as on the server in a " + kind.id() + ": <" + onServer + "> but was <" + onClient + ">");
		}
		Set<Integer> times = server.computeOnServer(s -> {
			VanillaFurnace furnace = new VanillaFurnace(type, block, recipes);
			furnace.setLevel(s.overworld());
			Set<Float> speeds = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(stack -> furnace.burns(s.overworld(), stack) > 0)
				.map(stack -> furnace.speed(s.overworld(), stack)).collect(Collectors.toSet());
			// By the rule of vanilla (AbstractFurnaceBlockEntity.getTotalCookTime).
			return s.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.value().getType() == recipes)
				.map(recipe -> ((AbstractCookingRecipe) recipe.value()).cookingTime())
				.flatMap(time -> speeds.stream().map(speed -> Mth.ceil(time / speed))).collect(Collectors.toSet());
		});
		if (!times.equals(Set.of(kind.itemTicks()))) {
			throw new AssertionError("everything should take " + kind.itemTicks() + " ticks in a " + kind.id() + " but takes " + times);
		}
	}

	private static Map<String, Integer> burnTimes(ToIntFunction<ItemStack> ticks) {
		Map<String, Integer> times = new TreeMap<>();
		BuiltInRegistries.ITEM.forEach(item -> {
			int time = ticks.applyAsInt(new ItemStack(item));
			if (time > 0) times.put(item.toString(), time);
		});
		return times;
	}

	/** Asks vanilla how long something burns in a furnace, and how fast it makes it. */
	private static final class VanillaFurnace extends AbstractFurnaceBlockEntity {
		VanillaFurnace(BlockEntityType<?> type, Block block, RecipeType<? extends AbstractCookingRecipe> recipes) {
			super(type, BlockPos.ZERO, block.defaultBlockState(), recipes);
		}

		int burns(ServerLevel level, ItemStack stack) {
			return getBurnDuration(level, stack);
		}

		float speed(ServerLevel level, ItemStack stack) {
			return getSpeedMultiplier(level, stack);
		}

		@Override
		protected Component getDefaultName() {
			throw new UnsupportedOperationException();
		}

		@Override
		protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
			throw new UnsupportedOperationException();
		}
	}

	private static void smeltsAndTakesOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("coal 4", "raw_iron 13"));
		holdMouse(ctx, false);
		check("OK fuel_added=2 smelting=raw_iron left=13", smelt(ctx, mcp, "minecraft:raw_iron", 13, "coal"), "with an empty furnace");
		expectCarried(ctx, server, "coal 2", "after filling the furnace");
		checkKeyboard(ctx, "after using a furnace");
		checkNoScreen(ctx, false, "using a furnace");

		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "furnace");
		mcp.call(ctx, "get_status");
		carry(ctx, server, 0, List.of("coal 4", "raw_iron 2", "iron_ingot 3"));
		check("OK fuel_added=1 smelting=raw_iron left=1", smelt(ctx, mcp, "raw_iron", null, "coal"), "without a count");
		check("OK smelting=raw_iron left=2", smelt(ctx, mcp, "raw_iron", 1, null), "with enough fuel in it");
		String done = awaitEvent(ctx, mcp);
		check("smelt_done" + AT + "smelted=raw_iron n=2", done, "at the end");
		check("OK took=iron_ingot n=2 carry=5 smelting=none", smelt(ctx, mcp, null, null, null), "when it is done");
		expectCarried(ctx, server, "coal 3, iron_ingot 5", "after taking out what is done");
		clear(ctx, server);
	}

	/** The server tells first that the fuel is gone, and then that it burns; the reply comes in the tick in which the furnace is lit. */
	private static void knowsFuelThatHasJustBegunToBurn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		ctx.runOnClient(_ -> LateNumbers.set(true));
		try {
			for (String fuel : List.of("coal", "lava_bucket")) {
				place(ctx, server, FLOOR, "furnace");
				carry(ctx, server, 0, List.of("beef 1", fuel));
				check("OK fuel_added=1 smelting=beef left=1", smelt(ctx, mcp, "beef", 1, fuel), "when " + fuel + " has just begun to burn");
				check("smelt_done" + AT + "smelted=beef n=1", awaitEvent(ctx, mcp), "at the end of " + fuel);
				clear(ctx, server);
			}
		} finally {
			ctx.runOnClient(_ -> LateNumbers.set(false));
		}
	}

	/** A blast furnace and a smoker take half the time, and only some of the items. */
	private static void usesTheFasterFurnaces(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=name the position of one that does, or place one with place_block";
		place(ctx, server, FLOOR, "blast_furnace");
		isListedAround(ctx, mcp, "blast_furnace");
		carry(ctx, server, 0, List.of("coal 4", "raw_iron 11", "beef 1", "oak_log 1"));
		check("ERR NO_RECIPE | a blast_furnace does not smelt beef, but a furnace or a smoker does" + hint, smelt(ctx, mcp, "beef", 1, "coal"),
			"with food in a blast furnace");
		check("ERR NO_RECIPE | a blast_furnace does not smelt oak_log, but a furnace does" + hint, smelt(ctx, mcp, "oak_log", 1, "coal"),
			"with wood in a blast furnace");
		expectInFurnace(ctx, server, "-, -, -", "with what a blast furnace does not take");
		check("OK fuel_added=2 smelting=raw_iron left=9", smelt(ctx, mcp, "raw_iron", 9, "coal"), "with a blast furnace");
		expectCarried(ctx, server, "beef 1, coal 2, oak_log 1, raw_iron 2", "after filling a blast furnace");

		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "blast_furnace");
		mcp.call(ctx, "get_status");
		smeltsTwoInHalfTheTime(ctx, mcp, "raw_iron", "coal", 1, "iron_ingot");
		clear(ctx, server);

		place(ctx, server, FLOOR, "smoker");
		isListedAround(ctx, mcp, "smoker");
		carry(ctx, server, 0, List.of("white_carpet 9", "beef 2", "raw_iron 1"));
		check("ERR NO_RECIPE | a smoker does not smelt raw_iron, but a furnace or a blast_furnace does" + hint, smelt(ctx, mcp, "raw_iron", 1, null),
			"with metal in a smoker");
		// A carpet burns for 67 ticks, but there only for 33 and not for half a tick more: four for each item, and not three.
		smeltsTwoInHalfTheTime(ctx, mcp, "beef", "white_carpet", 7, "cooked_beef");
		expectCarried(ctx, server, "cooked_beef 2, raw_iron 1, white_carpet 2", "after using a smoker");
		clear(ctx, server);
	}

	/** The AI has to find it before it can use it. */
	private static void isListedAround(ClientGameTestContext ctx, McpTestClient mcp, String kind) {
		String line = "\n- " + kind + " pos=" + text(FLOOR) + " ";
		String around = mcp.call(ctx, "get_surroundings");
		if (!around.contains(line)) throw new AssertionError("get_surroundings with a " + kind + ": expected <" + line + "> in <" + around + ">");
	}

	private static void smeltsTwoInHalfTheTime(ClientGameTestContext ctx, McpTestClient mcp, String item, String fuel, int fuels, String made) {
		long start = ctx.computeOnClient(mc -> mc.level.getGameTime());
		check("OK fuel_added=" + fuels + " smelting=" + item + " left=2", smelt(ctx, mcp, item, 2, fuel), "with a faster furnace");
		check("smelt_done" + AT + "smelted=" + item + " n=2", awaitEvent(ctx, mcp), "at the end in a faster furnace");
		long took = ctx.computeOnClient(mc -> mc.level.getGameTime()) - start;
		// Less than the two take in a plain furnace.
		if (took >= 2 * Furnace.ITEM_TICKS) throw new AssertionError("two " + item + " should be done sooner than after " + took + " ticks");
		check("OK took=" + made + " n=2 carry=2 smelting=none", smelt(ctx, mcp, null, null, null), "when a faster furnace is done");
	}

	private static void saysWhenABlastFurnaceStops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "blast_furnace");
		carry(ctx, server, 0, List.of("raw_iron 3", "coal 1"));
		check("OK fuel_added=1 smelting=raw_iron left=3", smelt(ctx, mcp, "raw_iron", 3, "coal"), "with three items in a blast furnace");
		// Two items take as long there as one in a plain furnace.
		ctx.waitTicks(Furnace.ITEM_TICKS + 20);
		server.runCommand("data merge block " + text(FLOOR).replace(',', ' ') + " {lit_time_remaining:1s}");
		check("smelt_stopped" + AT + "smelting=raw_iron made=2 left=1 reason=went_out hint=\"call smelt at pos= with fuel to go on\"", awaitEvent(ctx, mcp), "in a blast furnace");
		check("OK took=iron_ingot n=2 carry=2 smelting=raw_iron left=1 fuel_for=0 hint=\"call smelt here with fuel for the rest\"", smelt(ctx, mcp, null, null, null), "in a blast furnace without fuel");
		clear(ctx, server);
	}

	private static void standsStillWhileThePlayerIsAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		startTwo(ctx, server, mcp);
		gameMode(ctx, server, GameType.SPECTATOR);
		server.runCommand("tp @a 1000 " + FEET + " 0");
		ctx.waitFor(mc -> mc.player.getBlockX() == 1000);
		ctx.waitTicks(TWO_ITEMS);
		expectNoEvent(ctx, mcp, "while the player is far away");
		gameMode(ctx, server, GameType.SURVIVAL);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		check("smelt_done" + AT + "smelted=raw_iron n=2", awaitEvent(ctx, mcp), "after coming back");
		check("OK took=iron_ingot n=2 carry=2 smelting=none", smelt(ctx, mcp, null, null, null), "after coming back");
		clear(ctx, server);
	}

	private static void saysWhenTheFurnaceStops(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		startTwo(ctx, server, mcp);
		ctx.waitTicks(Furnace.ITEM_TICKS + 20);
		server.runCommand("data merge block " + text(FLOOR).replace(',', ' ') + " {lit_time_remaining:1s}");
		ctx.waitTicks(40);
		carry(ctx, server, 0, List.of("raw_copper 1", "coal 2"));
		check("ERR NOT_ALLOWED | the furnace still has 1 raw_iron to smelt, and fuel for none of them"
			+ " | hint=call smelt with only fuel to finish that first, or use another furnace", smelt(ctx, mcp, "raw_copper", 1, "coal"), "without fuel");
		check("smelt_stopped" + AT + "smelting=raw_iron made=1 left=1 reason=went_out hint=\"call smelt at pos= with fuel to go on\"", awaitEvent(ctx, mcp), "after an error");
		check("OK took=iron_ingot n=1 carry=1 smelting=raw_iron left=1 fuel_for=0 hint=\"call smelt here with fuel for the rest\"", smelt(ctx, mcp, null, null, null), "without fuel");
		check("OK fuel_added=1 smelting=raw_iron left=1", smelt(ctx, mcp, null, null, "coal"), "with only fuel");
		place(ctx, server, FLOOR, "air");
		check("smelt_stopped" + AT + "smelting=raw_iron made=0 left=1 reason=gone hint=\"go to pos= with goto, then call get_surroundings to see whether what was in it lies there\"", awaitEvent(ctx, mcp), "when it is gone");
		clear(ctx, server);
	}

	/** Two raw iron with fuel for more. */
	private static void startTwo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("raw_iron 2", "coal 3"));
		check("OK fuel_added=1 smelting=raw_iron left=2", smelt(ctx, mcp, "raw_iron", 2, "coal"), "with two items");
	}

	private static void takesFromSeveralStacks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("raw_copper 5", "oak_log 3", "raw_copper 20", "oak_log 9"));
		check("OK fuel_added=8 smelting=raw_copper left=12", smelt(ctx, mcp, "raw_copper", 12, "oak_log"), "with several stacks");
		expectCarried(ctx, server, "oak_log 4, raw_copper 13", "after taking from several stacks");
		clear(ctx, server);
	}

	private static void changesTheFuel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		putIntoFurnace(server, 1, "oak_planks 2");
		carry(ctx, server, 0, List.of("beef 8", "coal 1"));
		check("OK fuel_back=oak_planks fuel_added=1 smelting=beef left=8", smelt(ctx, mcp, "beef", 8, "coal"), "with another fuel in it");
		expectCarried(ctx, server, "oak_planks 2", "after changing the fuel");
		clear(ctx, server);

		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("beef 1", "lava_bucket"));
		check("OK fuel_added=1 smelting=beef left=1", smelt(ctx, mcp, "beef", 1, "lava_bucket"), "with lava");
		check("OK fuel_back=bucket smelting=beef left=1", smelt(ctx, mcp, null, null, null), "with an empty bucket in it");
		expectCarried(ctx, server, "bucket 1", "after burning lava");
		clear(ctx, server);
	}

	private static void leavesSpecialItemsAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("wooden_pickaxe[damage=3]", "raw_iron[custom_name=\"lucky\"] 5", "raw_iron 1", "stick 1"));
		check("ERR NO_ITEM | you carry 1 raw_iron to smelt, not 2 | hint=smelt fewer, or get more first", smelt(ctx, mcp, "raw_iron", 2, null),
			"with renamed items");
		check("ERR NO_ITEM | the furnace has no fuel for 1 raw_iron; you carry the fuels stick n=1 (for 0) | hint=call smelt again with fuel",
			smelt(ctx, mcp, "raw_iron", 1, null), "with a damaged tool to burn");
		expectCarried(ctx, server, "raw_iron 6, stick 1, wooden_pickaxe 1", "with only special items");

		carry(ctx, server, 0, List.of("raw_iron[custom_name=\"lucky\"] 5", "raw_iron 1", "coal 1"));
		check("OK fuel_added=1 smelting=raw_iron left=1", smelt(ctx, mcp, "raw_iron", 1, "coal"), "with renamed items first");
		expectCarried(ctx, server, "raw_iron 5", "with renamed items first");
		int renamed = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(0).getCount());
		if (renamed != 5) throw new AssertionError("smelt should not take renamed items, but left " + renamed + " of 5");
		clear(ctx, server);
	}

	private static void movesNothingWithoutEverything(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		putIntoFurnace(server, 2, "iron_ingot 3");
		carry(ctx, server, 0, List.of("raw_iron 9", "coal 1", "oak_planks 6"));
		check("ERR NO_ITEM | 9 raw_iron take 2 coal more, and you carry 1; you carry the fuels coal n=1 (for 8), oak_planks n=6 (for 9)"
			+ " | hint=use another fuel, or get more fuel first, or smelt fewer", smelt(ctx, mcp, "raw_iron", 9, "coal"), "with too little fuel");
		expectCarried(ctx, server, "coal 1, oak_planks 6, raw_iron 9", "with too little fuel");
		expectInFurnace(ctx, server, "-, -, iron_ingot 3", "with too little fuel");

		putIntoFurnace(server, 0, "beef 2");
		check("ERR NOT_ALLOWED | the furnace still has 2 beef to smelt, and fuel for none of them"
			+ " | hint=call smelt with only fuel to finish that first, or use another furnace", smelt(ctx, mcp, "raw_iron", 1, "coal"), "with something else in it");
		expectInFurnace(ctx, server, "beef 2, -, iron_ingot 3", "with something else in it");

		carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE, "stone_pickaxe"));
		check("ERR NOT_SMELTED | there is no room for iron_ingot in the inventory | hint=make room with drop, then call it again",
			smelt(ctx, mcp, null, null, null), "without room");
		expectInFurnace(ctx, server, "beef 2, -, iron_ingot 3", "without room");
		clear(ctx, server);
	}

	private static void needsAFurnaceInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=name the position of a furnace, or place one with place_block";
		check("ERR CANNOT_REACH | there is no furnace at " + text(FLOOR) + ", but air" + hint, smelt(ctx, mcp, null, null, null), "without a furnace");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "furnace");
		expectWalked(ctx, server, "OK ", mcp.call(ctx, "smelt", target(far)), "too far from a furnace");
		place(ctx, server, FLOOR, "campfire");
		check("ERR CANNOT_REACH | there is no furnace at " + text(FLOOR) + ", but campfire" + hint, smelt(ctx, mcp, null, null, null),
			"with a campfire");
		place(ctx, server, FLOOR, "furnace");
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 1)).is(Blocks.GLASS));
		expectWalked(ctx, server, "OK ", smelt(ctx, mcp, null, null, null), "behind a wall");
		clear(ctx, server);
	}

	private static void saysWhatItCannotSmelt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		carry(ctx, server, 0, List.of("dirt 2", "raw_iron 1"));
		check("ERR NO_RECIPE | a furnace does not smelt dirt | hint=name what goes in, such as raw_iron to get iron_ingot;"
			+ " to make something without a furnace, call craft", smelt(ctx, mcp, "dirt", 1, null), "with dirt");
		check("ERR INVALID_ARGUMENT | dirt is no fuel; you carry no fuel | hint=name another fuel; when you carry none, get some first,"
			+ " such as coal, charcoal or oak_planks", smelt(ctx, mcp, "raw_iron", 1, "dirt"), "burning dirt");
		check("ERR INVALID_ARGUMENT | there is no item iron_ore_dust" + BlockScene.NO_SUCH_ITEM, smelt(ctx, mcp, "iron_ore_dust", 1, null), "with a wrong item");
		check("ERR INVALID_ARGUMENT | there is no item char coal" + BlockScene.NO_SUCH_ITEM, smelt(ctx, mcp, null, null, "char coal"), "with a wrong fuel");
		check("ERR INVALID_ARGUMENT | count needs item, which says what to put in", smelt(ctx, mcp, null, 3, null), "with only a count");
		for (int count : List.of(0, 65)) {
			check("ERR INVALID_ARGUMENT | count must be from 1 to 64", smelt(ctx, mcp, "raw_iron", count, null), "with count " + count);
		}
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a furnace in spectator mode | hint=ask the user to change that, then call it again", smelt(ctx, mcp, null, null, null),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "furnace");
		serverAllows = false;
		try {
			check("ERR NOT_SMELTED | the furnace did not open" + AGAIN, smelt(ctx, mcp, null, null, null), "in a protected area");
		} finally {
			serverAllows = true;
		}

		putIntoFurnace(server, 2, "iron_ingot 3");
		carry(ctx, server, 0, List.of());
		// Only a server knows how it puts something back. This does to the client what its packets do (ClientPacketListener.handleContainerSetSlot).
		var smelting = mcp.send("smelt", target(FLOOR));
		while (!smelting.isDone()) {
			ctx.runOnClient(mc -> mc.player.containerMenu.slots.stream()
				.filter(slot -> slot.container instanceof Inventory && isItem(slot.getItem(), "iron_ingot"))
				.forEach(slot -> mc.player.containerMenu.setItem(slot.index, mc.player.containerMenu.getStateId() + 1, ItemStack.EMPTY)));
			ctx.waitTick();
		}
		check("ERR NOT_SMELTED | the server put the items back; it may not allow using this furnace" + AGAIN, mcp.await(ctx, "smelt", smelting),
			"when the server puts it back");
		clear(ctx, server);
	}

	/** B works while the furnace is open. Whenever that is, all items are either still there or moved, and the reply says which; answers whether they are moved. */
	private static boolean losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind, String item,
			Class<? extends Screen> screen, int ticks) {
		place(ctx, server, FLOOR, kind);
		carry(ctx, server, 0, List.of(item + " 9", "coal 2"));
		var smelting = mcp.send("smelt", arguments(item, 7, "coal"));
		ctx.waitForScreen(screen);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "smelt", smelting);
		String when = "when paused " + ticks + " ticks after the " + kind + " opened";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		boolean moved = ctx.computeOnClient(mc -> count(mc.player, item)) == 2;
		check("ERR PAUSED | the user paused you while using the " + kind + " at " + text(FLOOR)
			+ (moved ? "; before that you put in 7 " + item + " and 1 coal as fuel, which the server has not confirmed" : "")
			+ " | hint=call get_status until it no longer says paused=true, then go on", reply, when);
		expectCarried(ctx, server, sorted(moved ? List.of("coal 1", item + " 2") : List.of("coal 2", item + " 9")), when);
		expectInFurnace(ctx, server, moved ? item + " 7, -, -" : "-, -, -", when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
		return moved;
	}

	/** As {@link BlockScene#expectCarried} has them. */
	private static String sorted(List<String> items) {
		return items.stream().sorted().collect(Collectors.joining(", "));
	}

	/** The event at the end of the next reply that has one. */
	private static String awaitEvent(ClientGameTestContext ctx, McpTestClient mcp) {
		for (int i = 0; i < TWO_ITEMS; i++) {
			String reply = mcp.call(ctx, "get_status");
			if (reply.contains("\nevents\n- ")) return reply.substring(reply.indexOf("\nevents\n- ") + "\nevents\n- ".length());
		}
		throw new AssertionError("smelt: there should be an event");
	}

	private static void expectNoEvent(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		String reply = mcp.call(ctx, "get_status");
		if (reply.contains("\nevents")) throw new AssertionError("smelt " + when + ": there should be no event but was <" + reply + ">");
	}

	/** @param slot 0 for what is to be smelted, 1 for the fuel, 2 for what is done */
	private static void putIntoFurnace(TestServerContext server, int slot, String item) {
		server.runCommand("item replace block " + text(FLOOR).replace(',', ' ') + " container." + slot + " with " + item);
	}

	private static void expectInFurnace(ClientGameTestContext ctx, TestServerContext server, String expected, String when) {
		// Until the server has closed the furnace, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		String found = server.computeOnServer(s -> {
			AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) s.overworld().getBlockEntity(FLOOR);
			return IntStream.range(0, furnace.getContainerSize()).mapToObj(furnace::getItem)
				.map(stack -> stack.isEmpty() ? "-" : stack.getItem().toString().replace("minecraft:", "") + " " + stack.getCount())
				.collect(Collectors.joining(", "));
		});
		if (!found.equals(expected)) throw new AssertionError("smelt " + when + ": the furnace should have <" + expected + "> but has <" + found + ">");
	}

	private static String smelt(ClientGameTestContext ctx, McpTestClient mcp, String item, Integer count, String fuel) {
		return mcp.call(ctx, "smelt", arguments(item, count, fuel));
	}

	private static JsonObject arguments(String item, Integer count, String fuel) {
		JsonObject o = target(FLOOR);
		if (item != null) o.addProperty("item", item);
		if (count != null) o.addProperty("count", count);
		if (fuel != null) o.addProperty("fuel", fuel);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("smelt " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
