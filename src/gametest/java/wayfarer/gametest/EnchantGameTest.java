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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.PauseControls;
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
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** enchant lists what an enchanting table offers for an item, and gives the item back whatever happens. */
public class EnchantGameTest implements FabricClientGameTest {
	private static final String TABLE = "enchanting_table at " + text(FLOOR);
	private static final String AGAIN = " | hint=call enchant again";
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
			listsTheOffers(ctx, server, mcp);
			choosesTheItem(ctx, server, mcp);
			saysWhatItCannotEnchant(ctx, server, mcp);
			needsATableInSight(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
		}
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
		check(offers(server, "book", 12, 0, 0), look(ctx, mcp, "book"), "for a book");
		expectCarried(ctx, server, "book 10, stone_pickaxe 35", "after looking at the offers for a book");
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
		String notCarried = " in the inventory | hint=call get_status to see what you carry; to enchant what you wear, take it off with equip first";
		check("ERR NO_ITEM | you carry no iron_helmet" + notCarried, look(ctx, mcp, "iron_helmet"), "with a helmet that is worn");
		check("ERR NO_ITEM | you carry no book" + notCarried, look(ctx, mcp, "book"), "with a book in the off hand");
		check("ERR NOT_ALLOWED | an enchanting table does not enchant dirt | hint=enchant a tool, a weapon, armor or a book", look(ctx, mcp, "dirt"), "with dirt");
		check("ERR NOT_ALLOWED | the iron_axe you carry is enchanted already: efficiency:2,unbreaking:1 | hint=enchant something else",
			look(ctx, mcp, "iron_axe"), "with an enchanted axe");
		check("ERR NOT_ALLOWED | the enchanted_book you carry is enchanted already: mending:1 | hint=enchant something else",
			look(ctx, mcp, "enchanted_book"), "with an enchanted book");
		check("ERR INVALID_ARGUMENT | there is no item sword" + BlockScene.NO_SUCH_ITEM, look(ctx, mcp, "sword"), "with a wrong item");
		check("ERR INVALID_ARGUMENT | missing item", call(ctx, mcp, target(FLOOR)), "without an item");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use an enchanting_table in spectator mode | hint=ask the player, then try again", look(ctx, mcp, "dirt"),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void needsATableInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_sword"));
		check("ERR CANNOT_REACH | there is no enchanting_table at " + text(FLOOR) + ", but air"
			+ " | hint=name the position of an enchanting_table, or place one with place_block", look(ctx, mcp, "iron_sword"), "without a table");
		place(ctx, server, FLOOR, "enchanting_table");
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 1)).is(Blocks.GLASS));
		check("ERR CANNOT_REACH | glass at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR)
			+ " | hint=break that first, or go where you can see the block", look(ctx, mcp, "iron_sword"), "behind a wall");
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
		var looking = mcp.send("enchant", arguments("iron_sword"));
		while (!looking.isDone()) {
			ctx.runOnClient(mc -> {
				if (mc.player.containerMenu instanceof EnchantmentMenu menu && menu.getSlot(0).hasItem()) change.accept(menu);
			});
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
		check("ERR PAUSED | the player paused the AI while using the " + TABLE + " | hint=wait, and call get_status to see when you are resumed", reply, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		expectCarried(ctx, server, "dirt 3, iron_sword 1", when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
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

	private static JsonObject arguments(String item) {
		JsonObject o = target(FLOOR);
		o.addProperty("item", item);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("enchant " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
