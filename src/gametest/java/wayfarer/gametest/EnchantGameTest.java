package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.PauseControls;
import wayfarer.client.enchanting.Enchanting;
import wayfarer.client.world.Carried;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** enchant lists what an enchanting table offers for an item, takes one of the offers, and gives the item back whatever happens. */
public class EnchantGameTest implements FabricClientGameTest {
	private static final String TABLE = "enchanting_table at " + text(FLOOR);
	private static final String AGAIN = " | hint=call enchant without option to see what the table offers";
	private static final String PAUSED = "ERR PAUSED | the user paused you while using the " + TABLE;
	/** What tells the AI whether the server has enchanted the item, when the player had 5 lapis lazuli. */
	private static final String UNLESS = "; it is not if enchant without option still says lapis=5";
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	/** One column on each side of the table, five long and two high. */
	private static final int SHELVES = 20;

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
			areListedAround(ctx, server, mcp);
			listsTheOffers(ctx, server, mcp);
			choosesTheItem(ctx, server, mcp);
			saysWhatItCannotEnchant(ctx, server, mcp);
			needsATableInSight(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
			enchants(ctx, server, mcp);
			enchantsBooks(ctx, server, mcp);
			saysWhichOfferItCannotTake(ctx, server, mcp);
			saysWhenTheServerDoesNotEnchant(ctx, server, mcp);
			saysWhenTheRoomIsGone(ctx, server, mcp);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeEnchantedRightAfterTheButton(ctx, server, mcp);
		}
	}

	/** The AI has to find the table, and what makes it better, before it can use them. */
	private static void areListedAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		place(ctx, server, FLOOR.east(2), "bookshelf");
		// It does not grow on stone, but stands there until something beside it changes.
		placeAsGenerated(ctx, server, FLOOR.west(2), "sugar_cane");
		String around = mcp.call(ctx, "get_surroundings");
		for (String line : List.of("enchanting_table pos=" + text(FLOOR), "bookshelf pos=" + text(FLOOR.east(2)), "sugar_cane pos=" + text(FLOOR.west(2)))) {
			if (!around.contains("\n- " + line + " ")) throw new AssertionError("get_surroundings: expected <" + line + "> in <" + around + ">");
		}
		clear(ctx, server);
	}

	private static void listsTheOffers(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli 5", "lapis_lazuli[custom_name=\"mine\"] 7"));
		holdMouse(ctx, false);
		String first = look(ctx, mcp, "minecraft:iron_sword");
		check(offers(server, "iron_sword", 12, 5, 0), first, "without bookshelves");
		checkKeyboard(ctx, "after looking at the offers");
		checkNoScreen(ctx, false, "looking at the offers");
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli 12", "after looking at the offers");
		if (!ctx.computeOnClient(mc -> mc.player.getMainHandItem().is(Items.IRON_SWORD))) {
			throw new AssertionError("the sword should be back in hand");
		}
		check(first, look(ctx, mcp, "iron_sword"), "for the second time");

		placeShelves(ctx, server);
		check(offers(server, "iron_sword", 12, 5, SHELVES), look(ctx, mcp, "iron_sword"), "with bookshelves");
		place(ctx, server, FLOOR.offset(1, 0, 1), "stone");
		check(offers(server, "iron_sword", 12, 5, SHELVES - 1), look(ctx, mcp, "iron_sword"), "with stone in front of a bookshelf");
		clear(ctx, server);

		// Vanilla has no enchantment for a fishing rod below level 5, and the first offer needs 2 at most without bookshelves.
		place(ctx, server, FLOOR, "enchanting_table");
		carry(ctx, server, 0, List.of("fishing_rod"));
		String rod = look(ctx, mcp, "fishing_rod");
		check(offers(server, "fishing_rod", 12, 0, 0), rod, "for a fishing rod");
		if (rod.contains("option=1")) throw new AssertionError("the first offer for a fishing rod does nothing, and should not be listed: " + rod);
		clear(ctx, server);
	}

	private static void choosesTheItem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		// With a full inventory, too: a book fits back onto its stack.
		carry(ctx, server, 0, Stream.concat(Stream.of("book 10"), Collections.nCopies(Inventory.INVENTORY_SIZE - 1, "stone_pickaxe").stream()).toList());
		check(offers(server, "book", 12, 0, 0) + "\nevents\n- inventory_full", look(ctx, mcp, "book"), "for a book");
		expectCarried(ctx, server, "book 10, stone_pickaxe 35", "after looking at the offers for a book");
		// The slot is empty while the pickaxe lies in the table. That the inventory is full afterwards, as it was before, is no news.
		check(offers(server, "stone_pickaxe", 12, 0, 0), look(ctx, mcp, "stone_pickaxe"), "with a full inventory");
		expectCarried(ctx, server, "book 10, stone_pickaxe 35", "after looking at the offers with a full inventory");
		clear(ctx, server);
	}

	private static void saysWhatItCannotEnchant(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		carry(ctx, server, 0, List.of("dirt 3", "iron_axe[enchantments={unbreaking:1,efficiency:2}]", "enchanted_book[stored_enchantments={mending:1}]"));
		server.runCommand("item replace entity @a armor.head with iron_helmet");
		server.runCommand("item replace entity @a weapon.offhand with book");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		String notCarried = " in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first";
		check("ERR NO_ITEM | you carry no iron_helmet" + notCarried, look(ctx, mcp, "iron_helmet"), "with a helmet that is worn");
		check("ERR NO_ITEM | you carry no book" + notCarried, look(ctx, mcp, "book"), "with a book in the off hand");
		check("ERR NOT_ALLOWED | an enchanting table does not enchant dirt"
			+ " | hint=name a tool, a weapon, armor or a book; for something else that wears out, for example shears, flint_and_steel, "
			+ "a shield or an elytra, call anvil and give with=enchanted_book", look(ctx, mcp, "dirt"), "with dirt");
		check("ERR NOT_ALLOWED | the iron_axe you carry is enchanted already: efficiency:2,unbreaking:1 | hint=use it as it is; to add an enchantment, call anvil and give with=enchanted_book",
			look(ctx, mcp, "iron_axe"), "with an enchanted axe");
		check("ERR NOT_ALLOWED | the enchanted_book you carry is enchanted already: mending:1 | hint=use it as it is; to add an enchantment, call anvil and give with=enchanted_book",
			look(ctx, mcp, "enchanted_book"), "with an enchanted book");
		check("ERR INVALID_ARGUMENT | there is no item sword" + BlockScene.NO_SUCH_ITEM, look(ctx, mcp, "sword"), "with a wrong item");
		check("ERR INVALID_ARGUMENT | missing item", call(ctx, mcp, target(FLOOR)), "without an item");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use an enchanting_table in spectator mode | hint=ask the user to change that, then call it again", look(ctx, mcp, "dirt"),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void needsATableInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_sword"));
		check("ERR CANNOT_REACH | there is no enchanting_table at " + text(FLOOR) + ", but air"
			+ " | hint=name the position of an enchanting_table, or place one with place_block", look(ctx, mcp, "iron_sword"), "without a table");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "enchanting_table");
		JsonObject away = arguments("iron_sword");
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK ", mcp.call(ctx, "enchant", away), "enchant from afar");
		place(ctx, server, FLOOR, "enchanting_table");
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 1)).is(Blocks.GLASS));
		check("ERR CANNOT_REACH | glass at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR)
			+ " | hint=break that first with break_block, or go with goto to where you can see the block", look(ctx, mcp, "iron_sword"), "behind a wall");
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		carry(ctx, server, 0, List.of("iron_sword"));
		serverAllows = false;
		try {
			check("ERR NOT_ENCHANTED | the enchanting_table did not open" + AGAIN, look(ctx, mcp, "iron_sword"), "in a protected area");
		} finally {
			serverAllows = true;
		}
		check("ERR NOT_ENCHANTED | the server put the iron_sword back; it may not allow using this enchanting_table" + AGAIN,
			lookWhile(ctx, mcp, menu -> {
				// What the packets of a server do that gives it back (ClientPacketListener.handleContainerSetSlot).
				ItemStack sword = menu.getSlot(0).getItem().copy();
				menu.setItem(0, menu.getStateId() + 1, ItemStack.EMPTY);
				menu.setItem(menu.slots.size() - Inventory.SELECTION_SIZE, menu.getStateId() + 1, sword);
			}), "when the server puts it back");
		expectCarried(ctx, server, "iron_sword 1", "after the server put it back");
		check("ERR NOT_ENCHANTED | the server did not tell what the enchanting_table offers; it may not allow using it" + AGAIN,
			lookWhile(ctx, mcp, menu -> Arrays.fill(menu.costs, 0)), "when the server tells no offers");
		expectCarried(ctx, server, "iron_sword 1", "after the server told no offers");
		clear(ctx, server);
	}

	/** Looks at the offers for a sword, while this is done to the table on the client in every tick in which the sword lies there. */
	private static String lookWhile(ClientGameTestContext ctx, McpTestClient mcp, Consumer<EnchantmentMenu> change) {
		return lookWhile(ctx, mcp, change, () -> {
		});
	}

	/** The same, while this is done in every tick on the server, too. */
	private static String lookWhile(ClientGameTestContext ctx, McpTestClient mcp, Consumer<EnchantmentMenu> change, Runnable onServer) {
		var looking = mcp.send("enchant", arguments("iron_sword"));
		while (!looking.isDone()) {
			ctx.runOnClient(mc -> {
				if (mc.player.containerMenu instanceof EnchantmentMenu menu && menu.getSlot(0).hasItem()) change.accept(menu);
			});
			onServer.run();
			ctx.waitTick();
		}
		return mcp.await(ctx, "enchant", looking);
	}

	/** B works while the table is open. Whenever that is, the sword comes back. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		place(ctx, server, FLOOR, "enchanting_table");
		carry(ctx, server, 0, List.of("iron_sword", "dirt 3"));
		var looking = mcp.send("enchant", arguments("iron_sword"));
		ctx.waitForScreen(EnchantmentScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "enchant", looking);
		String when = "when paused " + ticks + " ticks after the table opened";
		checkKeyboard(ctx, when);
		check(PAUSED + RESUME, reply, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		expectCarried(ctx, server, "dirt 3, iron_sword 1", when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	private static void enchants(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		placeShelves(ctx, server);
		level(ctx, server, 30);
		// The lapis lazuli comes out of two stacks, and not out of the renamed one.
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli[custom_name=\"mine\"] 7", "lapis_lazuli 2", "lapis_lazuli 4"));
		String shows = shows(look(ctx, mcp, "iron_sword"), 3);
		String reply = take(ctx, mcp, "iron_sword", 3);
		checkEnchanted(server, "iron_sword", 27, 3, shows, reply);
		checkKeyboard(ctx, "after enchanting");
		checkNoScreen(ctx, false, "enchanting");
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli 10", "after enchanting");
		if (!ctx.computeOnClient(mc -> mc.player.getMainHandItem().is(Items.IRON_SWORD))) throw new AssertionError("the enchanted sword should be back in hand");
		check("ERR NOT_ALLOWED | the iron_sword you carry is enchanted already: " + enchantments(server, "iron_sword") + " | hint=use it as it is; to add an enchantment, call anvil and give with=enchanted_book",
			take(ctx, mcp, "iron_sword", 1), "for the second time");

		// In creative mode vanilla asks for neither.
		level(ctx, server, 0);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		gameMode(ctx, server, GameType.CREATIVE);
		shows = shows(look(ctx, mcp, "iron_pickaxe"), 2);
		checkEnchanted(server, "iron_pickaxe", 0, 0, shows, take(ctx, mcp, "iron_pickaxe", 2));
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void enchantsBooks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("book 3", "lapis_lazuli 5"));
		String shows = shows(look(ctx, mcp, "book"), 1);
		checkEnchanted(server, "enchanted_book", 11, 4, shows, take(ctx, mcp, "book", 1));
		expectCarried(ctx, server, "book 2, enchanted_book 1, lapis_lazuli 4", "after enchanting one of three books");

		carry(ctx, server, 0, Stream.concat(Stream.of("book 3", "lapis_lazuli 5"), Collections.nCopies(Inventory.INVENTORY_SIZE - 2, "stone_pickaxe").stream())
			.toList());
		check("ERR NOT_ALLOWED | there is no room in the inventory for the enchanted book | hint=make room with drop, then call it again",
			take(ctx, mcp, "book", 1), "without room");
		expectCarried(ctx, server, "book 3, lapis_lazuli 5, stone_pickaxe 34", "after refusing without room");
		clear(ctx, server);
	}

	private static void saysWhichOfferItCannotTake(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 29);
		carry(ctx, server, 0, List.of("iron_sword", "fishing_rod", "lapis_lazuli[custom_name=\"mine\"] 7", "lapis_lazuli 2"));
		String carried = "fishing_rod 1, iron_sword 1, lapis_lazuli 9";
		check("ERR NO_ITEM | option 3 costs 3 lapis_lazuli, and you carry 2 | hint=take an option that costs less, or get lapis_lazuli first",
			take(ctx, mcp, "iron_sword", 3), "with too little lapis lazuli");
		check("ERR INVALID_ARGUMENT | option must be from 1 to 3", take(ctx, mcp, "iron_sword", 0), "with option 0");
		check("ERR INVALID_ARGUMENT | option must be from 1 to 3", take(ctx, mcp, "iron_sword", 4), "with option 4");
		String rod = take(ctx, mcp, "fishing_rod", 1);
		if (!rod.startsWith("ERR NOT_ALLOWED | the table ") || !rod.contains(" for fishing_rod")) {
			throw new AssertionError("enchant should not take an offer that does nothing: " + rod);
		}
		expectCarried(ctx, server, carried, "after refusing");

		placeShelves(ctx, server);
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli 3"));
		check("ERR NOT_ALLOWED | option 3 needs level 30, and you have 29"
			+ " | hint=take an option that needs a lower level, or get experience first, for example with attack on mobs, mine on coal_ore or smelt",
			take(ctx, mcp, "iron_sword", 3), "with too low a level");
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli 3", "after refusing the level");
		check("", enchantments(server, "iron_sword"), "with too low a level, on the server");
		checkLevel(ctx, server, 29, "after refusing");
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotEnchant(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli 5"));
		// The client does not hear of this, so the tool presses the button, and the server does nothing.
		server.runOnServer(s -> player(s).experienceLevel = 0);
		check("ERR NOT_ENCHANTED | the server did not answer, and may not allow enchanting; you took option 1, so the iron_sword may be enchanted already"
			+ UNLESS + AGAIN, take(ctx, mcp, "iron_sword", 1), "when the server does nothing");
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli 5", "after the server did nothing");
		check("", enchantments(server, "iron_sword"), "when the server does nothing, on the server");
		String after = look(ctx, mcp, "iron_sword");
		if (!after.contains(" lapis=5 ")) throw new AssertionError("enchant should still say lapis=5 after the server did nothing: " + after);
		clear(ctx, server);
	}

	/** Something takes the only free slot, that of the sword, while the sword lies in the table. */
	private static void saysWhenTheRoomIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		carry(ctx, server, 0, Stream.concat(Stream.of("iron_sword"), Collections.nCopies(Inventory.INVENTORY_SIZE - 1, "stone_pickaxe").stream()).toList());
		int[] costs = new int[Enchanting.OPTIONS];
		String reply = lookWhile(ctx, mcp, menu -> {
			// Holds the offers back until the client knows of it.
			if (menu.costs[0] > 0) System.arraycopy(menu.costs, 0, costs, 0, costs.length);
			boolean taken = menu.getSlot(menu.slots.size() - Inventory.SELECTION_SIZE).hasItem();
			System.arraycopy(taken ? costs : new int[costs.length], 0, menu.costs, 0, costs.length);
		}, () -> server.runOnServer(s -> {
			Inventory inventory = player(s).getInventory();
			if (inventory.getItem(0).isEmpty() && player(s).containerMenu instanceof EnchantmentMenu) inventory.setItem(0, Items.DIRT.getDefaultInstance());
		}));
		check("ERR NOT_ENCHANTED | you picked up something, and there is no room any more for what you put in, so it falls on the ground"
			+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", reply, "when the room is gone");
		expectCarried(ctx, server, "dirt 1, stone_pickaxe 35", "after the room was gone");
		if (!server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(5)).stream()
			.anyMatch(item -> item.getItem().is(Items.IRON_SWORD)))) throw new AssertionError("the sword should lie on the ground");
		clear(ctx, server);
	}

	/** B works while the table is open. Whenever that is, nothing is lost, and the reply says so if the sword can be enchanted already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli 5"));
		var enchanting = mcp.send("enchant", arguments("iron_sword", 1));
		ctx.waitForScreen(EnchantmentScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "enchant", enchanting);
		String when = "when paused " + ticks + " ticks after the table opened to enchant";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		String got = enchantments(server, "iron_sword");
		boolean enchanted = !got.isEmpty();
		String maybe = PAUSED + "; you took option 1, so the iron_sword may be enchanted already" + UNLESS + RESUME;
		List<String> possible = enchanted ? List.of(maybe, PAUSED + "; before that the iron_sword was enchanted: " + got + RESUME,
			"OK item=iron_sword level=11 lapis=4 enchantments=" + got) : List.of(PAUSED + RESUME, maybe);
		if (!possible.contains(reply)) throw new AssertionError("enchant " + when + ": expected one of " + possible + " but was <" + reply + ">");
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli " + (enchanted ? 4 : 5), when);
		checkLevel(ctx, server, enchanted ? 11 : 12, when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	private static void saysThatItMayBeEnchantedRightAfterTheButton(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "enchanting_table");
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("iron_sword", "lapis_lazuli 5"));
		String when = "when the table is closed right after the button";
		check(closedAfterTheButton("iron_sword"), closeAfterTheButton(ctx, mcp, "iron_sword"), when);
		expectCarried(ctx, server, "iron_sword 1, lapis_lazuli 4", when);
		check("ERR NOT_ALLOWED | the iron_sword you carry is enchanted already: " + enchantments(server, "iron_sword") + " | hint=use it as it is; to add an enchantment, call anvil and give with=enchanted_book",
			look(ctx, mcp, "iron_sword"), "after that");
		checkLevel(ctx, server, 11, when);

		// The table makes offers for the next book then, as if nothing had happened. Only the lapis lazuli tells.
		level(ctx, server, 12);
		carry(ctx, server, 0, List.of("book 3", "lapis_lazuli 5"));
		check(closedAfterTheButton("book"), closeAfterTheButton(ctx, mcp, "book"), when + " with more books");
		expectCarried(ctx, server, "book 2, enchanted_book 1, lapis_lazuli 4", when + " with more books");
		check(offers(server, "book", 11, 4, 0), look(ctx, mcp, "book"), "for the next book");
		clear(ctx, server);
	}

	private static String closeAfterTheButton(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		var enchanting = mcp.send("enchant", arguments(item, 1));
		// The lapis lazuli goes into the table in the tick of the button.
		ctx.waitFor(mc -> mc.player.containerMenu instanceof EnchantmentMenu menu && menu.getSlot(1).hasItem());
		ctx.runOnClient(mc -> mc.player.closeContainer());
		return mcp.await(ctx, "enchant", enchanting);
	}

	private static String closedAfterTheButton(String item) {
		return "ERR NOT_ENCHANTED | the enchanting_table was closed; the user did it, or it is out of reach or gone; you took option 1, so the "
			+ item + " may be enchanted already" + UNLESS + AGAIN;
	}

	/** That the reply names exactly what the item on the server has, among it what the table showed. */
	private static void checkEnchanted(TestServerContext server, String item, int level, int lapis, String shows, String reply) {
		String got = enchantments(server, item);
		if (!List.of(got.split(",")).contains(shows)) throw new AssertionError("the " + item + " should have " + shows + " but has <" + got + ">");
		check("OK item=" + item + " level=" + level + " lapis=" + lapis + " enchantments=" + got, reply, "with an offer for " + item);
	}

	/** The enchantment that the reply shows for an offer. */
	private static String shows(String reply, int option) {
		return reply.lines().filter(line -> line.startsWith("- option=" + option + " ")).map(line -> line.substring(line.indexOf("shows=") + "shows=".length()))
			.findFirst().orElseThrow(() -> new AssertionError("the table should offer option " + option + ": " + reply));
	}

	/** What the item has on the server, in alphabetical order. */
	private static String enchantments(TestServerContext server, String item) {
		return server.computeOnServer(s -> {
			ItemStack stack = player(s).getInventory().getNonEquipmentItems().stream().filter(carried -> BlockScene.isItem(carried, item)).findFirst().orElseThrow();
			return String.join(",", EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
				.map(entry -> entry.getKey().getRegisteredName().replace("minecraft:", "") + ":" + entry.getIntValue()).sorted().toList());
		});
	}

	private static void checkLevel(ClientGameTestContext ctx, TestServerContext server, int level, String when) {
		int onServer = server.computeOnServer(s -> player(s).experienceLevel);
		int onClient = ctx.computeOnClient(mc -> mc.player.experienceLevel);
		if (onServer != level || onClient != level) {
			throw new AssertionError(when + ": the level should be " + level + " but is " + onServer + " on the server and " + onClient + " on the client");
		}
	}

	/** The reply for the item, with what an enchanting table of the server itself offers: like that of the tool, it goes by the seed of the player. */
	private static String offers(TestServerContext server, String item, int level, int lapis, int shelves) {
		return server.computeOnServer(s -> {
			EnchantmentMenu menu = new EnchantmentMenu(1, player(s).getInventory(), ContainerLevelAccess.create(s.overworld(), FLOOR));
			menu.getSlot(0).set(Carried.item(item).getDefaultInstance());
			var enchantments = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			StringBuilder lines = new StringBuilder();
			for (int i = 0; i < menu.costs.length; i++) {
				if (menu.costs[i] == 0 || menu.levelClue[i] < 0) continue;
				lines.append("\n- option=").append(i + 1).append(" needs_level=").append(menu.costs[i]).append(" costs_levels=").append(i + 1)
					.append(" costs_lapis=").append(i + 1).append(" shows=")
					.append(enchantments.get(menu.enchantClue[i]).orElseThrow().getRegisteredName().replace("minecraft:", "")).append(':')
					.append(menu.levelClue[i]);
			}
			return "OK item=" + item + " level=" + level + " lapis=" + lapis + " bookshelves=" + shelves + "\noffers" + (lines.isEmpty() ? " none=true" : lines);
		});
	}

	private static void level(ClientGameTestContext ctx, TestServerContext server, int level) {
		server.runCommand("xp set @a " + level + " levels");
		ctx.waitFor(mc -> mc.player.experienceLevel == level);
	}

	private static void placeShelves(ClientGameTestContext ctx, TestServerContext server) {
		for (int side : new int[]{-2, 2}) server.runCommand("fill " + side + " " + FEET + " 0 " + side + " " + (FEET + 1) + " 4 bookshelf");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR.offset(2, 1, 2)).is(Blocks.BOOKSHELF));
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, JsonObject arguments) {
		String reply = mcp.call(ctx, "enchant", arguments);
		// Until the server has closed the table, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static String look(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		return call(ctx, mcp, arguments(item));
	}

	private static String take(ClientGameTestContext ctx, McpTestClient mcp, String item, int option) {
		return call(ctx, mcp, arguments(item, option));
	}

	private static JsonObject arguments(String item, int option) {
		JsonObject o = arguments(item);
		o.addProperty("option", option);
		return o;
	}

	private static JsonObject arguments(String item) {
		JsonObject o = target(FLOOR);
		o.addProperty("item", item);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("enchant " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
