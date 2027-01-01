package wayfarer.gametest;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec2;
import wayfarer.client.PauseControls;
import wayfarer.client.world.Carried;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/**
 * craft makes items in the inventory and at a crafting table, and leaves the inventory, the screen, the mouse and the keyboard
 * as they should be, also when it stops. It says what is missing, and what it cannot craft.
 */
public class CraftGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call craft again for the rest";
	/** In a pattern: one craft of slabs that the server was asked for, and has not told that it has done it. */
	private static final String MAYBE_MORE = "(; the server may have made 6 more, which get_status shows)?";
	private static final String TABLE_TEXT = text(FLOOR);
	/** Between the player and the crafting table. */
	private static final BlockPos BETWEEN = FLOOR.north();
	/** Shorter than craft waits for something in the way (60 ticks), and longer than it takes to craft once. */
	private static final int WAIT_TICKS = 20;
	/** Makes 6 slabs of 3 planks at a crafting table, so this many take 11 crafts, which is long enough to do something meanwhile. */
	private static final int MANY_SLABS = 64;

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
			craftsInTheInventory(ctx, server, mcp);
			craftsAtACraftingTable(ctx, server, mcp);
			opensTheCraftingTableWithABlockInHand(ctx, server, mcp);
			givesBackWhatACraftLeaves(ctx, server, mcp);
			copiesAMap(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			makesNothingOfTheSameItem(ctx, server, mcp);
			dyesOneBundleAtATime(ctx, server, mcp);
			copiesASmithingTemplate(ctx, server, mcp);
			saysWhatItCannotCraft(ctx, server, mcp);
			walksToTheNearestCraftingTable(ctx, server, mcp);
			stopsWhenTheInventoryIsFull(ctx, server, mcp);
			fitsWhereTheMaterialsWere(ctx, server, mcp);
			saysWhatHasNoRoomAfterAPickup(ctx, server, mcp);
			fitsWithWhatTheCraftsLeave(ctx, server, mcp);
			needsRoomForWhatACraftLeaves(ctx, server, mcp);
			waitsUntilAllIsLaidOut(ctx, server, mcp);
			saysWhatFallsOnTheGround(ctx, server, mcp);
			waitsForAMob(ctx, server, mcp);
			waitsForAScreen(ctx, server, mcp);
			leavesNothingInTheGridBehindAScreen(ctx, server, mcp);
			stopsWhenThePlayerOpensAChest(ctx, server, mcp);
			goesOnWithWhatIsLeftInTheGrid(ctx, server, mcp);
			saysThatThePlayerUsesAShield(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			pausesAtACraftingTableOfThePlayer(ctx, server, mcp);
			stopsWhenThePlayerClosesTheCraftingTable(ctx, server, mcp);
			saysWhenTheCraftingTableStaysClosed(ctx, server, mcp);
			saysWhenTheServerDoesNotCraft(ctx, server, mcp);
			goesByTheGameMode(ctx, server, mcp);
		}
	}

	private static void craftsInTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log 3", "oak_planks 2"));
		// By itself, as in a real game: the log unlocks it.
		awaitRecipe(ctx, "oak_planks");
		holdMouse(ctx, false);
		check("OK crafted=oak_planks n=8 carry=10", craft(ctx, mcp, "minecraft:oak_planks", 5), "more than one craft makes");
		expectCarried(ctx, server, "oak_log 1, oak_planks 10", "after making planks");
		awaitRecipe(ctx, "stick");
		check("OK crafted=stick n=4 carry=4", craft(ctx, mcp, "stick"), "without a count");
		expectCarried(ctx, server, "oak_log 1, oak_planks 8, stick 4", "after making sticks");
		checkKeyboard(ctx, "after crafting in the inventory");
		checkNoScreen(ctx, false, "crafting in the inventory");
	}

	private static void craftsAtACraftingTable(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "wooden_pickaxe");
		place(ctx, server, FLOOR, "crafting_table");
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = "at a crafting table with the mouse " + (grabbed ? "in the game" : "free");
			carry(ctx, server, 0, List.of("oak_planks 4", "stick 2"));
			holdMouse(ctx, grabbed);
			check("OK crafted=wooden_pickaxe n=1 carry=1", craft(ctx, mcp, "wooden_pickaxe"), when);
			checkKeyboard(ctx, when);
			checkNoScreen(ctx, grabbed, when);
			expectCarried(ctx, server, "oak_planks 1, wooden_pickaxe 1", when);
		}
		holdMouse(ctx, true);
		clear(ctx, server);
	}

	/** Vanilla places the block instead when the player sneaks. */
	private static void opensTheCraftingTableWithABlockInHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt", "oak_planks 3", "stick 2"));
		place(ctx, server, FLOOR, "crafting_table");
		ctx.getInput().holdKey(options -> options.keyShift);
		ctx.waitFor(mc -> mc.player.isShiftKeyDown());
		check("OK crafted=wooden_pickaxe n=1 carry=1", craft(ctx, mcp, "wooden_pickaxe"), "while the player sneaks");
		ctx.getInput().releaseKey(options -> options.keyShift);
		expectCarried(ctx, server, "dirt 1, wooden_pickaxe 1", "while the player sneaks");
		clear(ctx, server);
	}

	/** The buckets of the first cake are still in the grid when the second one is laid out. */
	private static void givesBackWhatACraftLeaves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "cake");
		List<String> items = new ArrayList<>(Collections.nCopies(6, "milk_bucket"));
		items.addAll(List.of("sugar 4", "egg 2", "wheat 6"));
		carry(ctx, server, 0, items);
		place(ctx, server, FLOOR, "crafting_table");
		check("OK crafted=cake n=2 carry=2", craft(ctx, mcp, "cake", 2), "with buckets left in the grid");
		expectCarried(ctx, server, "bucket 6, cake 2", "after making cakes");
		clear(ctx, server);
	}

	/** The recipe book shows this once for every number of copies. The server always lays out the most. */
	private static void copiesAMap(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("filled_map", "map 8"));
		awaitRecipe(ctx, "filled_map");
		place(ctx, server, FLOOR, "crafting_table");
		check("OK crafted=filled_map n=9 carry=9", craft(ctx, mcp, "filled_map"), "with eight empty maps");
		expectCarried(ctx, server, "filled_map 9", "after copying a map");
		clear(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String hint = " | hint=get or craft what is missing first; find_places with items= tells which chest had it";
		// Vanilla does not craft with renamed items.
		carry(ctx, server, 0, List.of("oak_planks 5", "stick 2", "stick[custom_name=mine] 4"));
		check("ERR NO_ITEM | wooden_pickaxe needs #wooden_tool_materials (such as oak_planks) n=6 (you carry 5), stick n=4 (you carry 2)" + hint,
			craft(ctx, mcp, "wooden_pickaxe", 2), "with too little for both");
		ctx.waitTicks(WAIT_TICKS);
		expectCarried(ctx, server, "oak_planks 5, stick 6", "with too little");
	}

	/** Vanilla has recipes that dye boots and bundles, which would only use up the dye or make nothing at all. */
	private static void makesNothingOfTheSameItem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String recipe : List.of("leather_boots_dyed", "leather_boots", "red_bundle")) server.runCommand("recipe give @a " + recipe);
		carry(ctx, server, 0, List.of("leather_boots", "red_bundle", "red_dye 2"));
		ctx.waitTicks(WAIT_TICKS);
		String boots = craft(ctx, mcp, "leather_boots");
		check("ERR NO_ITEM | leather_boots needs leather n=4 (you carry 0) | hint=get or craft what is missing first; find_places with items= tells which chest had it", boots, "with boots to dye");
		String bundle = craft(ctx, mcp, "red_bundle");
		if (!bundle.startsWith("ERR NO_ITEM | red_bundle needs #bundles")) throw new AssertionError("with a bundle that is red already: " + bundle);
		expectCarried(ctx, server, "leather_boots 1, red_bundle 1, red_dye 2", "with nothing to make");
	}

	/** The server lays out any bundle, and nothing comes out when it takes the one that is red already. */
	private static void dyesOneBundleAtATime(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String refused = "ERR NOT_ALLOWED | to make red_bundle, the server can take one that is a red_bundle already, and then makes nothing"
			+ " | hint=put each red_bundle that you carry into a chest, then call craft with count=1";
		carry(ctx, server, 0, List.of("red_bundle", "blue_bundle", "red_dye"));
		check(refused, craft(ctx, mcp, "red_bundle"), "with a red and a blue bundle");
		carry(ctx, server, 0, List.of("blue_bundle", "blue_bundle", "red_dye 2"));
		check(refused, craft(ctx, mcp, "red_bundle", 2), "with two blue bundles for two red ones");
		check("OK crafted=red_bundle n=1 carry=1", craft(ctx, mcp, "red_bundle"), "with two blue bundles for one red one");
		expectCarried(ctx, server, "blue_bundle 1, red_bundle 1, red_dye 1", "after dyeing a bundle");
	}

	/** Each copy takes a template and makes two, so the second one takes what the first one has made. */
	private static void copiesASmithingTemplate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String template = "netherite_upgrade_smithing_template";
		unlock(ctx, server, template);
		carry(ctx, server, 0, List.of(template, "diamond 14", "netherrack 2"));
		place(ctx, server, FLOOR, "crafting_table");
		check("OK crafted=" + template + " n=4 carry=3", craft(ctx, mcp, template, 4), "with one smithing template");
		expectCarried(ctx, server, template + " 3", "after copying a smithing template");
		clear(ctx, server);
	}

	private static void saysWhatItCannotCraft(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("coal", "stick"));
		server.runCommand("recipe take @a torch");
		ctx.waitTicks(WAIT_TICKS);
		check("ERR NO_RECIPE | your recipe book has no recipe for torch | hint=get what it is made of, which unlocks most recipes; some unlock with something else, for example torch"
				+ " with a stone_pickaxe, boats when you are in water, cauldron with a water_bucket, rail with a minecart, and chest with something in 10 of your slots",
			craft(ctx, mcp, "torch"), "without the recipe");
		// Unlocked by the logs before.
		awaitRecipe(ctx, "charcoal");
		check("ERR NO_RECIPE | charcoal is made in a furnace, not crafted | hint=call smelt", craft(ctx, mcp, "charcoal"), "with a recipe for a furnace");
		for (String wrong : List.of("wooden_pickax", "Wooden Pickaxe")) {
			check("ERR INVALID_ARGUMENT | there is no item " + wrong + BlockScene.NO_SUCH_ITEM, craft(ctx, mcp, wrong), "with a wrong id");
		}
		for (int count : List.of(0, 65)) {
			check("ERR INVALID_ARGUMENT | count must be from 1 to 64", craft(ctx, mcp, "stick", count), "with count " + count);
		}
	}

	private static void walksToTheNearestCraftingTable(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String needs = "ERR CANNOT_REACH | wooden_pickaxe needs a crafting table, and you ";
		List<String> materials = List.of("oak_planks 3", "stick 2");
		String made = "OK crafted=wooden_pickaxe n=1 carry=1 ";
		carry(ctx, server, 0, materials);
		check(needs + "know of none within 32 blocks of you | hint=place one with place_block, or call find_blocks with crafting_table to look for one farther away, and go"
			+ " beside it with goto", craft(ctx, mcp, "wooden_pickaxe"), "without a crafting table");
		place(ctx, server, FLOOR.south(3), "crafting_table");
		expectWalked(ctx, server, made, craft(ctx, mcp, "wooden_pickaxe"), "too far from a crafting table");
		carry(ctx, server, 0, materials);
		place(ctx, server, FLOOR, "crafting_table");
		for (BlockPos pos : List.of(BETWEEN, BETWEEN.above())) place(ctx, server, pos, "stone");
		expectWalked(ctx, server, made, craft(ctx, mcp, "wooden_pickaxe"), "behind a wall");
		carry(ctx, server, 0, materials);
		server.runCommand("fill -3 " + BETWEEN.getY() + " 1 3 " + (BETWEEN.getY() + 2) + " 1 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(3, BETWEEN.getY() + 2, 1)));
		check(needs + "do not reach the one at " + TABLE_TEXT + BlockScene.NOWHERE + " | hint=place one with place_block beside you, then call it again",
			craft(ctx, mcp, "wooden_pickaxe"), "behind a wall without a way around");
		expectCarried(ctx, server, "oak_planks 3, stick 2", "without a way to a crafting table");
		clear(ctx, server);
	}

	/** The planks of the first craft fill the last stack. The log of the second one has to come back. */
	private static void stopsWhenTheInventoryIsFull(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(34, "stone_pickaxe"));
		items.addAll(List.of("oak_log 3", "oak_planks 60"));
		carry(ctx, server, 0, items);
		check("ERR NOT_CRAFTED | there is no room for oak_planks in the inventory; 4 of 8 made | hint=make room with drop, then call craft again for the rest",
			craft(ctx, mcp, "oak_planks", 8), "without room");
		expectCarried(ctx, server, "oak_log 2, oak_planks 64, stone_pickaxe 34", "without room");
	}

	/**
	 * Crafting uses up whole stacks, and what it makes fits where they were. One craft at a time empties no slot here: 4 snowballs leave 12 in their stack. Of
	 * three logs, there is room for the planks of all three, but not for those of one and two logs.
	 */
	private static void fitsWhereTheMaterialsWere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "snow_block");
		List<String> snowballs = new ArrayList<>(Collections.nCopies(28, "stone_pickaxe"));
		snowballs.addAll(Collections.nCopies(7, "snowball 16"));
		snowballs.add("snowball 12");
		carry(ctx, server, 0, snowballs);
		check("OK crafted=snow_block n=31 carry=31", craft(ctx, mcp, "snow_block", 31), "with every slot taken by snowballs and others");
		expectCarried(ctx, server, "snow_block 31, stone_pickaxe 28", "with every slot taken by snowballs and others");
		List<String> logs = new ArrayList<>(Collections.nCopies(35, "stone_pickaxe"));
		logs.add("oak_log 3");
		carry(ctx, server, 0, logs);
		check("ERR NOT_CRAFTED | there is no room for oak_planks in the inventory | hint=make room with drop, then call craft again for the rest",
			craft(ctx, mcp, "oak_planks", 8), "with a log that would be left");
		expectCarried(ctx, server, "oak_log 3, stone_pickaxe 35", "with a log that would be left");
		check("OK crafted=oak_planks n=12 carry=12" + InventoryFullGameTest.FULL, craft(ctx, mcp, "oak_planks", 12), "with all logs used up");
		expectCarried(ctx, server, "oak_planks 12, stone_pickaxe 35", "with all logs used up");
	}

	/** What lies around the player takes the slots that the materials leave empty. Six swords are more than that. */
	private static void saysWhatHasNoRoomAfterAPickup(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "snow_block");
		List<String> items = new ArrayList<>(Collections.nCopies(28, "stone_pickaxe"));
		items.addAll(Collections.nCopies(7, "snowball 16"));
		items.add("snowball 12");
		carry(ctx, server, 0, items);
		for (int i = 0; i < 6; i++) server.runCommand("execute at @p run summon item ~ ~ ~ {Item:{id:iron_sword},PickupDelay:0s}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox()).size() == 6);
		check("ERR NOT_CRAFTED | you picked up something, and there is no room any more for 60 snowball, so it falls on the ground | hint=make room with drop, then call"
			+ " get_surroundings to see where it lies, and go there with goto to pick it up", craft(ctx, mcp, "snow_block", 31), "with swords around");
		expectCarried(ctx, server, "iron_sword 4, snowball 64, stone_pickaxe 28", "with swords around");
		server.runCommand("kill @e[type=item]");
	}

	/** Each craft leaves four empty bottles. Eight of them go where the honey was, with the blocks. */
	private static void fitsWithWhatTheCraftsLeave(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(34, "stone_pickaxe"));
		items.addAll(List.of("honey_bottle 4", "honey_bottle 4"));
		carry(ctx, server, 0, items);
		check("OK crafted=honey_block n=2 carry=2" + InventoryFullGameTest.FULL, craft(ctx, mcp, "honey_block", 2), "with room for the empty bottles of both crafts");
		expectCarried(ctx, server, "glass_bottle 8, honey_block 2, stone_pickaxe 34", "with room for the empty bottles of both crafts");
	}

	/** The block fits where the bottles were, but then the empty ones do not. */
	private static void needsRoomForWhatACraftLeaves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "honey_block");
		List<String> items = new ArrayList<>(Collections.nCopies(35, "stone_pickaxe"));
		items.add("honey_bottle 4");
		carry(ctx, server, 0, items);
		check("ERR NOT_CRAFTED | there is no room for glass_bottle in the inventory | hint=make room with drop, then call craft again for the rest",
			craft(ctx, mcp, "honey_block"), "without room for the empty bottles");
		expectCarried(ctx, server, "honey_bottle 4, stone_pickaxe 35", "without room for the empty bottles");
	}

	private static void waitsUntilAllIsLaidOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		craftsWhenToldInParts(ctx, server, mcp, "honey_block", List.of("honey_bottle 4"), false,
			"OK crafted=honey_block n=1 carry=1", "glass_bottle 4, honey_block 1", "with one of four bottles laid out at first");
		craftsWhenToldInParts(ctx, server, mcp, "honey_block", List.of("honey_bottle 4"), true,
			"OK crafted=honey_block n=1 carry=1", "glass_bottle 4, honey_block 1", "with one of four bottles laid out until it is made");
		List<String> full = new ArrayList<>(Collections.nCopies(35, "stone_pickaxe"));
		full.add("oak_log");
		craftsWhenToldInParts(ctx, server, mcp, "oak_planks", full, false,
			"OK crafted=oak_planks n=4 carry=4" + InventoryFullGameTest.FULL, "oak_planks 4, stone_pickaxe 35", "while the log also seems to be where it was");
	}

	/**
	 * Crafts the item once while the client sees only the first slot of what is laid out. In the real game that happens when it ticks
	 * between two packets of the server; here all of a tick comes together.
	 *
	 * @param late whether the server hears only some time later of all the clicks that come after the recipe
	 */
	private static void craftsWhenToldInParts(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String item, List<String> items,
			boolean late, String reply, String after, String when) {
		carry(ctx, server, 0, items);
		server.runOnServer(s -> {
			player(s).inventoryMenu.suppressRemoteUpdates();
			if (late) SlowServer.holdFrom(_ -> true);
		});
		var crafting = mcp.send("craft", arguments(item));
		while (!crafting.isDone() && !server.computeOnServer(s -> player(s).inventoryMenu.getSlot(InventoryMenu.CRAFT_SLOT_START).hasItem())) ctx.waitTick();
		server.runOnServer(s -> {
			InventoryMenu menu = player(s).inventoryMenu;
			ItemStack first = menu.getSlot(InventoryMenu.CRAFT_SLOT_START).getItem().copy();
			player(s).connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), InventoryMenu.CRAFT_SLOT_START, first));
		});
		ctx.waitTicks(10);
		server.runOnServer(s -> {
			player(s).inventoryMenu.resumeRemoteUpdates();
			SlowServer.goOn();
		});
		check(reply, mcp.await(ctx, "craft", crafting), when);
		expectCarried(ctx, server, after, when);
	}

	/** There is room for everything until the player picks up something, just before the server hears that they take what the recipe makes. */
	private static void saysWhatFallsOnTheGround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		ItemStack dirt = new ItemStack(Items.DIRT, 64);
		for (boolean told : new boolean[] {true, false}) {
			String when = told ? " some time before" : " in the same moment";
			fallsWhenFound(ctx, server, mcp, "oak_planks", 34, List.of("oak_log 2", "oak_planks 60"), new ItemStack(Items.OAK_PLANKS, 2), told,
				"2 oak_planks", "oak_log 1, oak_planks 64", "with more planks" + when);
			fallsWhenFound(ctx, server, mcp, "oak_planks", 33, List.of("oak_log 2", "oak_planks 62"), dirt, told,
				"2 oak_planks", "dirt 64, oak_log 1, oak_planks 64", "with dirt" + when);
		}
		fallsWhenFound(ctx, server, mcp, "honey_block", 33, List.of("honey_block", "honey_bottle 5"), dirt, true,
			"4 glass_bottle", "dirt 64, honey_block 2, honey_bottle 1", "with dirt in the place of the bottles");
		place(ctx, server, FLOOR, "crafting_table");
		fallsWhenFound(ctx, server, mcp, "wooden_pickaxe", 33, List.of("oak_planks 4", "stick 3"), dirt, true,
			"1 wooden_pickaxe", "dirt 64, oak_planks 1, stick 1", "with dirt at a crafting table");
		clear(ctx, server);
	}

	/**
	 * Crafts the item once while the player finds something.
	 *
	 * @param full  how many slots have something else in them
	 * @param told  whether the client hears of what was found before the server crafts
	 * @param falls what lies on the ground then
	 */
	private static void fallsWhenFound(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String item, int full, List<String> items,
			ItemStack found, boolean told, String falls, String after, String when) {
		carry(ctx, server, 0, Stream.concat(items.stream(), Collections.nCopies(full, "stone_pickaxe").stream()).toList());
		server.runOnServer(_ -> SlowServer.holdFrom(slot -> slot == InventoryMenu.RESULT_SLOT));
		var crafting = mcp.send("craft", arguments(item));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		server.runOnServer(s -> {
			player(s).getInventory().add(found.copy());
			if (!told) SlowServer.goOn();
		});
		if (told) {
			ctx.waitTicks(10);
			server.runOnServer(_ -> SlowServer.goOn());
		}
		check("ERR NOT_CRAFTED | you picked up something, and there is no room any more for " + falls + ", so it falls on the ground; "
			+ (item.equals("oak_planks") ? "4 of 4" : "1 of 1") + " made | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", mcp.await(ctx, "craft", crafting), when);
		expectCarried(ctx, server, after + ", stone_pickaxe " + full, when);
		check(falls, server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(5)).stream()
			.map(ItemEntity::getItem).collect(Collectors.groupingBy(stack -> Carried.id(stack.getItem()), Collectors.summingInt(ItemStack::getCount))))
			.entrySet().stream().map(one -> one.getValue() + " " + one.getKey()).collect(Collectors.joining(", ")), "what lies on the ground " + when);
	}

	private static void waitsForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_planks 3", "stick 2"));
		place(ctx, server, FLOOR, "crafting_table");
		// In reach as well, but farther away. A search through the blocks around the player finds it first.
		place(ctx, server, new BlockPos(-3, FLOOR.getY(), 0), "crafting_table");
		summonVillager(ctx, server, BETWEEN);
		check("ERR NOT_CRAFTED | something is in the way of the crafting table at " + TABLE_TEXT + ", such as a mob" + BlockScene.PAST_THEM,
			craft(ctx, mcp, "wooden_pickaxe"), "behind a villager");
		String gone = mcp.call(ctx, "goto", BlockScene.target(BETWEEN.east()));
		if (!gone.startsWith("OK ")) throw new AssertionError("goto beside the villager: " + gone);
		check("OK crafted=wooden_pickaxe n=1 carry=1", craft(ctx, mcp, "wooden_pickaxe"), "from beside the villager, as the hint says");

		carry(ctx, server, 0, List.of("oak_planks 3", "stick 2"));
		GotoDriver.teleport(ctx, server, 0, BlockScene.FEET, 0);
		var crafting = mcp.send("craft", arguments("wooden_pickaxe"));
		ctx.waitTicks(WAIT_TICKS);
		if (crafting.isDone()) throw new AssertionError("craft should wait for the villager to go away");
		removeVillager(ctx, server, BETWEEN);
		check("OK crafted=wooden_pickaxe n=1 carry=1", mcp.await(ctx, "craft", crafting), "once the villager is gone");
		clear(ctx, server);
	}

	private static void waitsForAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_CRAFTED | the user has a screen open" + AGAIN, craft(ctx, mcp, "oak_planks"), "behind a screen that stays open");
		var crafting = mcp.send("craft", arguments("oak_planks"));
		ctx.waitTicks(WAIT_TICKS);
		if (crafting.isDone()) throw new AssertionError("craft should wait while a screen is open");
		ctx.setScreen(() -> null);
		check("OK crafted=oak_planks n=4 carry=4", mcp.await(ctx, "craft", crafting), "after a screen");
	}

	/** The empty bottles are in the grid of the inventory when it gives up. */
	private static void leavesNothingInTheGridBehindAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("honey_bottle 16"));
		var crafting = mcp.send("craft", arguments("honey_block", 4));
		ctx.waitFor(mc -> count(mc.player, "honey_block") > 0);
		ctx.setScreen(() -> new ChatScreen("", false));
		checkPattern("ERR NOT_CRAFTED \\| the user has a screen open; [1-3] of 4 made" + AGAIN.replace("|", "\\|"),
			mcp.await(ctx, "craft", crafting), "while the player writes in the chat");
		ctx.setScreen(() -> null);
		int blocks = ctx.computeOnClient(mc -> count(mc.player, "honey_block"));
		expectCarried(ctx, server, "glass_bottle " + 4 * blocks + ", honey_block " + blocks + ", honey_bottle " + (16 - 4 * blocks),
			"after the player wrote in the chat");
	}

	/** The server ignores the grid of the inventory from then on. The log in it comes back with the next call. */
	private static void stopsWhenThePlayerOpensAChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log 16"));
		var crafting = mcp.send("craft", arguments("oak_planks", 64));
		while (!server.computeOnServer(s -> openChestWhileCrafting(s.getPlayerList().getPlayers().getFirst()))) {
			if (crafting.isDone()) throw new AssertionError("craft should not be done before the chest is open");
			ctx.waitTick();
		}
		checkPattern("ERR NOT_CRAFTED \\| the user opened something else, such as a chest(; \\d+ of 64 made)?" + theRest(4),
			mcp.await(ctx, "craft", crafting), "when the player opens a chest");
		if (ctx.computeOnClient(mc -> !(mc.gui.screen() instanceof ContainerScreen))) throw new AssertionError("the chest should stay open");
		ctx.runOnClient(mc -> mc.gui.screen().onClose());
		ctx.waitTicks(2);
		int before = ctx.computeOnClient(mc -> count(mc.player, "oak_planks"));
		String again = craft(ctx, mcp, "oak_planks");
		int planks = ctx.computeOnClient(mc -> count(mc.player, "oak_planks"));
		if (planks != before + 4) throw new AssertionError("the log that was left in the grid should not be crafted, too: " + planks + " after " + before);
		check("OK crafted=oak_planks n=4 carry=" + planks, again, "after the chest");
		expectCarried(ctx, server, "oak_log " + (16 - planks / 4) + ", oak_planks " + planks, "after the chest");
	}

	/** The same with the only log, so that the player seems to carry none. */
	private static void goesOnWithWhatIsLeftInTheGrid(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log"));
		var crafting = mcp.send("craft", arguments("oak_planks"));
		while (!server.computeOnServer(s -> openChestWhileCrafting(player(s)))) ctx.waitTick();
		mcp.await(ctx, "craft", crafting);
		ctx.runOnClient(mc -> mc.gui.screen().onClose());
		ctx.waitTicks(2);
		if (ctx.computeOnClient(mc -> count(mc.player, "oak_log")) != 0) throw new AssertionError("the log should still be in the grid");
		check("OK crafted=oak_planks n=4 carry=4", craft(ctx, mcp, "oak_planks"), "with the only log left in the grid");
		expectCarried(ctx, server, "oak_planks 4", "with the only log left in the grid");
	}

	/** Opens a chest if there is a log in the grid of the inventory; answers whether it did. */
	private static boolean openChestWhileCrafting(ServerPlayer player) {
		if (player.inventoryMenu.getInputGridSlots().stream().noneMatch(Slot::hasItem)) return false;
		player.openMenu(new SimpleMenuProvider((id, inventory, _) -> ChestMenu.threeRows(id, inventory), Component.literal("chest")));
		return true;
	}

	private static void saysThatThePlayerUsesAShield(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_planks 3", "stick 2"));
		// The shield is raised before the crafting table is there, which the use key would open.
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		ctx.getInput().holdKey(options -> options.keyUse);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		place(ctx, server, FLOOR, "crafting_table");
		check("ERR NOT_CRAFTED | you are using an item, such as a shield" + AGAIN, craft(ctx, mcp, "wooden_pickaxe"), "behind the player's shield");
		ctx.getInput().releaseKey(options -> options.keyUse);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		clear(ctx, server);
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var crafting = startSlabs(ctx, server, mcp);
		ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "craft", crafting);
		checkPattern("ERR PAUSED \\| the user paused you while crafting oak_slab \\(\\d+ of 66 made\\)" + MAYBE_MORE
			+ " \\| hint=call get_status until it no longer says paused=true, then go on", reply, "when paused");
		// The crafting table is closed by now, and the player still holds the key.
		PauseGameTest.repeatKey(ctx);
		expectPaused(ctx, mcp, "while the key is held");
		ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
		stopped(ctx, server, reply, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	/** B is a letter while the player searches the recipe book. Otherwise it pauses, also when it is a mouse button instead. */
	private static void pausesAtACraftingTableOfThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "crafting_table");
		ctx.runOnClient(mc -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, true));
		ctx.getInput().lookAt(FLOOR);
		ctx.waitTick();
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitForScreen(CraftingScreen.class);
		Vec2 search = ctx.computeOnClient(mc -> {
			EditBox field = searchField((CraftingScreen) mc.gui.screen());
			return new Vec2(field.getX() + 1, field.getY() + 1).scale(mc.getWindow().getGuiScale());
		});
		ctx.getInput().setCursorPos(search.x, search.y);
		ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitFor(mc -> mc.gui.screen().isInputCaptured());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		if (!mcp.call(ctx, "get_status").startsWith("OK in_world=true")) throw new AssertionError("typing should not pause the AI");
		ctx.runOnClient(mc -> mc.gui.screen().clearFocus());
		for (int i = 1; i <= 2; i++) {
			ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
			ctx.waitTick();
			expectPaused(ctx, mcp, "after press " + i);
		}
		ctx.runOnClient(mc -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false));
		resume(ctx);

		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitForScreen(CraftingScreen.class);
		bindPauseKey(ctx, InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_4));
		ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_4);
		ctx.waitTick();
		bindPauseKey(ctx, InputConstants.Type.KEYBOARD.getOrCreate(PauseControls.DEFAULT_KEY));
		expectPaused(ctx, mcp, "after pressing a mouse button");
		resume(ctx);
		clear(ctx, server);
	}

	/** Closes the crafting table and resumes the AI. */
	private static void resume(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	private static void bindPauseKey(ClientGameTestContext ctx, InputConstants.Key key) {
		ctx.runOnClient(mc -> {
			Arrays.stream(mc.options.keyMappings).filter(mapping -> mapping.getName().equals("key.wayfarer.pause")).findFirst().orElseThrow().setKey(key);
			KeyMapping.resetMapping();
		});
	}

	private static void expectPaused(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		if (!mcp.statusInPause(ctx).startsWith("OK paused=true")) throw new AssertionError("the AI should be paused " + when);
	}

	private static EditBox searchField(CraftingScreen screen) {
		return screen.children().stream().filter(ContainerEventHandler.class::isInstance).map(ContainerEventHandler.class::cast)
			.flatMap(part -> part.children().stream()).filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
	}

	private static void stopsWhenThePlayerClosesTheCraftingTable(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var crafting = startSlabs(ctx, server, mcp);
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		String reply = mcp.await(ctx, "craft", crafting);
		checkPattern("ERR NOT_CRAFTED \\| the crafting table was closed; the user did it, or it is out of reach or gone; \\d+ of 66 made"
			+ theRest(6), reply, "when the player closes the crafting table");
		stopped(ctx, server, reply, "after the player closed the crafting table");
		clear(ctx, server);
	}

	/** Starts to craft slabs at a crafting table, and waits until some are made. */
	private static CompletableFuture<HttpResponse<String>> startSlabs(ClientGameTestContext ctx,
			TestServerContext server, McpTestClient mcp) {
		unlock(ctx, server, "oak_slab");
		carry(ctx, server, 0, List.of("oak_planks 33"));
		place(ctx, server, FLOOR, "crafting_table");
		var crafting = mcp.send("craft", arguments("oak_slab", MANY_SLABS));
		ctx.waitFor(mc -> count(mc.player, "oak_slab") >= 12);
		return crafting;
	}

	/** That nothing goes on, that the planks that are not slabs are back, and that the reply says how many slabs there are. */
	private static void stopped(ClientGameTestContext ctx, TestServerContext server, String reply, String when) {
		checkKeyboard(ctx, when);
		checkNoScreen(ctx, true, when);
		ctx.waitTicks(WAIT_TICKS);
		int slabs = ctx.computeOnClient(mc -> count(mc.player, "oak_slab"));
		if (slabs >= 66) throw new AssertionError(when + ": there should be slabs left to make");
		// The server hears of the closing only after what it was asked for, so that it has made these, too.
		int told = Pattern.compile("(\\d+) (?:of 66 made|more)").matcher(reply).results().mapToInt(number -> Integer.parseInt(number.group(1))).sum();
		if (told != slabs) throw new AssertionError(when + ": the reply tells of " + told + " slabs, but there are " + slabs + ": " + reply);
		expectCarried(ctx, server, "oak_planks " + (33 - slabs / 2) + ", oak_slab " + slabs, when);
	}

	private static void saysWhenTheCraftingTableStaysClosed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_planks 3", "stick 2"));
		place(ctx, server, FLOOR, "crafting_table");
		serverAllows = false;
		try {
			check("ERR NOT_CRAFTED | the crafting table did not open" + AGAIN, craft(ctx, mcp, "wooden_pickaxe"), "in a protected area");
		} finally {
			serverAllows = true;
		}
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotCraft(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log"));
		// Only a server knows how it takes something back. This does to the client what its packets do (ClientPacketListener.handleContainerSetSlot).
		var crafting = mcp.send("craft", arguments("oak_planks"));
		while (!crafting.isDone()) {
			ctx.runOnClient(mc -> {
				InventoryMenu menu = mc.player.inventoryMenu;
				menu.slots.stream().filter(slot -> slot.index != InventoryMenu.RESULT_SLOT && isItem(slot.getItem(), "oak_planks"))
					.forEach(slot -> menu.setItem(slot.index, menu.getStateId() + 1, ItemStack.EMPTY));
			});
			ctx.waitTick();
		}
		check("ERR NOT_CRAFTED | the server took oak_planks back; it may not allow crafting it" + AGAIN, mcp.await(ctx, "craft", crafting),
			"when the server takes it back");

		carry(ctx, server, 0, List.of("oak_log"));
		ResourceKey<Recipe<?>> recipe = ResourceKey.create(Registries.RECIPE, Identifier.parse("oak_planks"));
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getRecipeBook().remove(recipe));
		check("ERR NOT_CRAFTED | the server did not answer; it may not allow crafting oak_planks" + AGAIN, craft(ctx, mcp, "oak_planks"),
			"when the server has not unlocked the recipe");
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getRecipeBook().add(recipe));
	}

	private static void goesByTheGameMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("oak_log"));
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot craft in spectator mode | hint=ask the user to change that, then call it again", craft(ctx, mcp, "oak_planks"),
			"in spectator mode");
		gameMode(ctx, server, GameType.CREATIVE);
		check("OK crafted=oak_planks n=4 carry=4", craft(ctx, mcp, "oak_planks"), "in creative mode");
	}

	static void unlock(ClientGameTestContext ctx, TestServerContext server, String recipe) {
		server.runCommand("recipe give @a " + recipe);
		awaitRecipe(ctx, recipe);
	}

	/** Waits until the client's recipe book has a recipe for the item. */
	private static void awaitRecipe(ClientGameTestContext ctx, String item) {
		ctx.waitFor(mc -> mc.player.getRecipeBook().getCollections().stream().flatMap(collection -> collection.getRecipes().stream())
			.anyMatch(entry -> isItem(entry.display().result().resolveForFirstStack(SlotDisplayContext.fromLevel(mc.level)), item)));
	}

	/** In a pattern: how the error ends, also when the server was asked for one craft more, which makes so many, and has not told that it has done it. */
	private static String theRest(int more) {
		return "(" + AGAIN.replace("|", "\\|") + "|; the server may have made " + more + " more, which get_status shows \\| hint=call get_status to see how many you carry, then call craft for the rest)";
	}

	private static String craft(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		return mcp.call(ctx, "craft", arguments(item));
	}

	private static String craft(ClientGameTestContext ctx, McpTestClient mcp, String item, int count) {
		return mcp.call(ctx, "craft", arguments(item, count));
	}

	private static JsonObject arguments(String item) {
		JsonObject o = new JsonObject();
		o.addProperty("item", item);
		return o;
	}

	private static JsonObject arguments(String item, int count) {
		JsonObject o = arguments(item);
		o.addProperty("count", count);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("craft " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}

	private static void checkPattern(String expected, String actual, String when) {
		if (!actual.matches(expected)) throw new AssertionError("craft " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
