package wayfarer.gametest;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.PauseControls;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.Stream;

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
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** anvil tells what comes out and what it costs, does it only when told to, and gives everything back whatever happens. */
public class AnvilGameTest implements FabricClientGameTest {
	private static final String ANVIL = "anvil at " + text(FLOOR);
	private static final String AGAIN = " | hint=call it again without apply to see what would come out";
	private static final String PAUSED = "ERR PAUSED | the user paused you while using the " + ANVIL;
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	/** What tells the AI whether it is done, when the player had 5 iron ingots. */
	private static final String MAYBE = "; you took what came out, so it may be done already; it is not if anvil without apply still says carried=5";
	private static final String WORN_SWORD = "iron_sword[damage=200]";
	private static final Map<String, Object> REPAIR = Map.of("item", "iron_sword", "with", "iron_ingot");
	/** Estimate: an anvil that has not broken after so many uses, of which each makes it worse by a chance of 12%, never will. */
	private static final int USES = 200;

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
			repairs(ctx, server, mcp);
			joinsTwo(ctx, server, mcp);
			usesBooks(ctx, server, mcp);
			givesNames(ctx, server, mcp);
			costsNothingInCreativeMode(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			saysWhatIsNoUse(ctx, server, mcp);
			needsAnAnvilInSight(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			saysWhenTheRoomIsGone(ctx, server, mcp);
			waitsForASlowServer(ctx, server, mcp);
			saysWhenTheServerIsSilentOrRefuses(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeDoneRightAfterTaking(ctx, server, mcp);
			keepsLettersOutOfTheName(ctx, server, mcp);
			keepsTheNameWhenTheWindowChanges(ctx, server, mcp);
			leavesTheNameToThePlayer(ctx, server, mcp);
			saysHowTheAnvilIs(ctx, server, mcp);
		}
	}

	/** The AI has to find an anvil, or another block that makes something out of what it carries, before it can use one. */
	private static void areListedAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		Map<String, BlockPos> blocks = Map.of("anvil", FLOOR, "chipped_anvil", FLOOR.east(2), "damaged_anvil", FLOOR.west(2), "grindstone", FLOOR.south(2),
			"smithing_table", FLOOR.east(1), "stonecutter", FLOOR.west(1));
		blocks.forEach((block, pos) -> place(ctx, server, pos, block));
		String around = mcp.call(ctx, "get_surroundings");
		blocks.forEach((block, pos) -> {
			String line = "\n- " + block + " pos=" + text(pos) + " ";
			if (!around.contains(line)) throw new AssertionError("get_surroundings: expected <" + line + "> in <" + around + ">");
		});
		clear(ctx, server);
	}

	private static void repairs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5", "iron_ingot[custom_name=\"mine\"] 3"));
		holdMouse(ctx, false);
		String offered = "OK done=false item=iron_sword uses=250 uses_now=50 costs_levels=4 level=12 takes=iron_ingot n=4 carried=5";
		for (String when : List.of("for the first time", "for the second time")) {
			check(offered, look(ctx, mcp, Map.of("item", "minecraft:iron_sword", "with", "minecraft:iron_ingot")), when);
			expectCarried(ctx, server, "iron_ingot 8, iron_sword 1", "after looking " + when);
			checkLevel(ctx, server, 12, "after looking " + when);
		}
		checkKeyboard(ctx, "after looking");
		checkNoScreen(ctx, false, "looking");
		// A quarter of 250 uses, rounded down, for each.
		Map<String, Object> two = Map.of("item", "iron_sword", "with", "iron_ingot", "count", 2);
		check("OK done=false item=iron_sword uses=174 uses_now=50 costs_levels=2 level=12 takes=iron_ingot n=2 carried=5", look(ctx, mcp, two), "with two");
		checkDone(ctx, server, mcp, two, "OK done=true item=iron_sword uses=174 level=10 took=iron_ingot n=2", "with two");
		check(174, server.computeOnServer(s -> uses(player(s).getInventory().getItem(0))), "the uses of the sword");
		expectCarried(ctx, server, "iron_ingot 6, iron_sword 1", "after repairing");
		checkLevel(ctx, server, 10, "after repairing");
		checkKeyboard(ctx, "after repairing");
		checkNoScreen(ctx, false, "repairing");
		clear(ctx, server);

		// The most enchanted one goes first, and with too few ingots all that there are.
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_sword[damage=130,enchantments={sharpness:2}]", "iron_ingot"));
		checkDone(ctx, server, mcp, REPAIR, "OK done=true item=iron_sword uses=182 enchantments=sharpness:2 level=11 took=iron_ingot n=1", "with an enchanted one");
		expectCarried(ctx, server, "iron_sword 2", "after repairing the enchanted one");
		clear(ctx, server);
	}

	private static void joinsTwo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The renamed one is kept, and stays where it is when there are others.
		start(ctx, server, "anvil", 12, List.of("iron_sword[damage=200,custom_name=\"mine\"]", "iron_sword[damage=150]", "iron_sword[damage=100,enchantments={sharpness:1}]"));
		Map<String, Object> swords = Map.of("item", "iron_sword", "with", "iron_sword");
		// Vanilla adds 12 of 100 of all uses.
		check("OK done=false item=iron_sword uses=180 uses_now=50 costs_levels=2 level=12 takes=iron_sword n=1 carried=2", look(ctx, mcp, swords), "with two swords");
		checkDone(ctx, server, mcp, swords, "OK done=true item=iron_sword uses=180 level=10 took=iron_sword n=1", "with two swords");
		expectCarried(ctx, server, "iron_sword 2", "after joining two swords");
		check(List.of("mine", "none"), names(server, "iron_sword"), "the names of the swords");
		checkLevel(ctx, server, 10, "after joining two swords");
		clear(ctx, server);
	}

	private static void usesBooks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "chipped_anvil", 12, List.of("iron_sword", "enchanted_book[stored_enchantments={sharpness:3}]", "enchanted_book[stored_enchantments={unbreaking:1}]"));
		check("ERR NOT_ALLOWED | you carry several kinds of enchanted_book: sharpness:3; unbreaking:1"
			+ " | hint=choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, "
			+ "for example enchantment=sharpness:3", look(ctx, mcp, Map.of("item", "iron_sword", "with", "enchanted_book")), "with two books");
		check("OK done=false item=iron_sword uses=250 enchantments=sharpness:3 uses_now=250 costs_levels=3 level=12 takes=enchanted_book n=1 carried=2",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "enchanted_book", "enchantment", "sharpness")), "with one book");
		checkDone(ctx, server, mcp, Map.of("item", "iron_sword", "with", "enchanted_book", "enchantment", "minecraft:sharpness"), "OK done=true item=iron_sword uses=250 enchantments=sharpness:3 level=9 took=enchanted_book n=1", "with one book");
		expectCarried(ctx, server, "enchanted_book 1, iron_sword 1", "after using a book");
		clear(ctx, server);

		// The plain one goes, although the richer one comes first, and of two that are as plain the AI has to say which.
		start(ctx, server, "anvil", 12, List.of("iron_sword", "enchanted_book[stored_enchantments={mending:1,unbreaking:3,sharpness:1}]",
			"enchanted_book[stored_enchantments={sharpness:1}]"));
		check("OK done=false item=iron_sword uses=250 enchantments=sharpness:1 uses_now=250 costs_levels=1 level=12 takes=enchanted_book n=1 carried=2",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "enchanted_book", "enchantment", "sharpness")), "with a richer book before the plain one");
		clear(ctx, server);
		start(ctx, server, "anvil", 12, List.of("iron_sword", "enchanted_book[stored_enchantments={sharpness:3}]", "enchanted_book[stored_enchantments={sharpness:5}]"));
		check("ERR NOT_ALLOWED | you carry several kinds of enchanted_book: sharpness:3; sharpness:5"
			+ " | hint=choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, "
			+ "for example enchantment=sharpness:3",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "enchanted_book", "enchantment", "sharpness")), "with two levels");
		check("OK done=false item=iron_sword uses=250 enchantments=sharpness:5 uses_now=250 costs_levels=5 level=12 takes=enchanted_book n=1 carried=2",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "enchanted_book", "enchantment", "sharpness:5")), "with the level");
		clear(ctx, server);
	}

	private static void givesNames(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, List.of("name_tag 4", WORN_SWORD, "iron_ingot 5"));
		Map<String, Object> tag = Map.of("item", "name_tag", "name", " Bessie the Cow ");
		check("OK done=false item=name_tag named=true costs_levels=1 level=12 has_name=0", look(ctx, mcp, tag), "with a name tag");
		expectCarried(ctx, server, "iron_ingot 5, iron_sword 1, name_tag 4", "after looking at a name tag");
		check(List.of("none"), names(server, "name_tag"), "the names of the tags before");
		checkDone(ctx, server, mcp, tag, "OK done=true item=name_tag named=true level=11", "with a name tag");
		expectCarried(ctx, server, "iron_ingot 5, iron_sword 1, name_tag 4", "after naming one of four");
		check(List.of("Bessie the Cow", "none"), names(server, "name_tag"), "the names of the tags");
		check(true, server.computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().stream()
			.allMatch(stack -> stack.getOrDefault(DataComponents.REPAIR_COST, 0) == 0)), "after only giving a name: whether the next use costs no more");
		check("OK done=false item=name_tag named=true costs_levels=1 level=11 has_name=1", look(ctx, mcp, tag), "with the next name tag");

		// The name comes on top of what else is done.
		checkDone(ctx, server, mcp, Map.of("item", "iron_sword", "with", "iron_ingot", "count", 2, "name", "Edge"), "OK done=true item=iron_sword uses=174 named=true level=8 took=iron_ingot n=2", "with a name for the sword");
		check(List.of("Edge"), names(server, "iron_sword"), "the name of the sword");
		check("ERR NOT_ALLOWED | the iron_sword you carry is called that already | hint=use it as it is, or give another name",
			look(ctx, mcp, Map.of("item", "iron_sword", "name", "Edge")), "with the same name");
		clear(ctx, server);
	}

	private static void costsNothingInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 0, List.of("iron_sword[damage=200,repair_cost=50]", "iron_ingot 5"));
		gameMode(ctx, server, GameType.CREATIVE);
		check("OK done=true item=iron_sword uses=250 level=0 took=iron_ingot n=4 anvil=anvil", apply(ctx, mcp, REPAIR), "in creative mode");
		expectCarried(ctx, server, "iron_ingot 1, iron_sword 1", "after repairing in creative mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 3, List.of(WORN_SWORD, "iron_ingot 5"));
		server.runCommand("item replace entity @a armor.head with iron_helmet[damage=50]");
		server.runCommand("item replace entity @a weapon.offhand with shield[damage=50]");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		String notCarried = " in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first";
		check("ERR NO_ITEM | you carry no iron_helmet" + notCarried, look(ctx, mcp, Map.of("item", "iron_helmet", "with", "iron_ingot")), "with a helmet that is worn");
		check("ERR NO_ITEM | you carry no shield" + notCarried, look(ctx, mcp, Map.of("item", "shield", "with", "oak_planks")), "with a shield in the off hand");
		check("ERR NO_ITEM | you carry no second iron_sword that may be used up | hint=get what is missing first; only things that have no name are used up",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "iron_sword")), "with one sword");
		check("OK done=false item=iron_sword uses=250 uses_now=50 costs_levels=4 level=3 takes=iron_ingot n=4 carried=5", look(ctx, mcp, REPAIR), "with too low a level");
		check("ERR NOT_ALLOWED | its cost in levels is 4, and you have 3 | hint=get experience first, for example with attack on mobs, mine on coal_ore or smelt; or call it with a lower count, which costs less",
			apply(ctx, mcp, REPAIR), "with too low a level");
		expectCarried(ctx, server, "iron_ingot 5, iron_sword 1", "after refusing the level");
		checkLevel(ctx, server, 3, "after refusing the level");
		clear(ctx, server);

		// A named one does not fit back onto the others.
		start(ctx, server, "anvil", 12, Stream.concat(Stream.of("name_tag 2"), Collections.nCopies(Inventory.INVENTORY_SIZE - 1, "stone_pickaxe").stream()).toList());
		Map<String, Object> tag = Map.of("item", "name_tag", "name", "Bessie");
		check("OK done=false item=name_tag named=true costs_levels=1 level=12 has_name=0" + InventoryFullGameTest.FULL, look(ctx, mcp, tag),
			"without room");
		check("ERR NOT_ALLOWED | there is no room in the inventory for the name_tag | hint=make room with drop, then call it again", apply(ctx, mcp, tag), "without room");
		expectCarried(ctx, server, "name_tag 2, stone_pickaxe 35", "after refusing without room");
		check(List.of("none"), names(server, "name_tag"), "the names without room");
		clear(ctx, server);
	}

	private static void saysWhatIsNoUse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "damaged_anvil", 60, List.of("iron_sword[damage=200,repair_cost=40]", "iron_pickaxe", "iron_ingot 5", "enchanted_book[stored_enchantments={sharpness:3}]"));
		String all = "enchanted_book 1, iron_ingot 5, iron_pickaxe 1, iron_sword 1";
		for (boolean apply : new boolean[]{false, true}) {
			check("ERR NOT_ALLOWED | it would cost 44 levels, which is too expensive for an anvil"
				+ " | hint=put this iron_sword into a chest first, then call it again for another one that was never repaired or enchanted at an anvil, for example "
				+ "a newly crafted one; each repair and each enchantment at an anvil makes the next one for the same item cost more",
				call(ctx, mcp, REPAIR, apply), "too often");
			check("ERR NOT_ALLOWED | enchanted_book would change nothing about the iron_pickaxe"
				+ " | hint=use a book with an enchantment that fits the item and goes with its other enchantments, and that the item lacks, has at a lower level, "
				+ "or has at the same level, which gives the next level up to the highest",
				call(ctx, mcp, Map.of("item", "iron_pickaxe", "with", "enchanted_book"), apply), "with a book that does not fit");
			// Without the name, nothing comes out at all; with it, the book would be gone for nothing.
			check("ERR NOT_ALLOWED | enchanted_book would change nothing about the iron_pickaxe"
				+ " | hint=use a book with an enchantment that fits the item and goes with its other enchantments, and that the item lacks, has at a lower level, "
				+ "or has at the same level, which gives the next level up to the highest",
				call(ctx, mcp, Map.of("item", "iron_pickaxe", "with", "enchanted_book", "name", "Digger"), apply), "with a book that does not fit, and a name");
			expectCarried(ctx, server, all, "after refusing what is no use");
			checkLevel(ctx, server, 60, "after refusing what is no use");
		}
		check("ERR NOT_ALLOWED | the iron_pickaxe you carry is as good as new | hint=use it as it is",
			look(ctx, mcp, Map.of("item", "iron_pickaxe", "with", "iron_ingot")), "with a new pickaxe");
		check("ERR NOT_ALLOWED | an anvil does nothing with iron_sword and gold_ingot"
			+ " | hint=give with= the material of the item, such as iron_ingot for iron_pickaxe; or with=enchanted_book; or, for an item that wears out, "
			+ "with= the same id as item",
			look(ctx, mcp, Map.of("item", "iron_sword", "with", "gold_ingot")), "with the wrong material");
		clear(ctx, server);
	}

	private static void needsAnAnvilInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(WORN_SWORD, "iron_ingot 5"));
		check("ERR CANNOT_REACH | there is no anvil at " + text(FLOOR) + ", but air | hint=name the position of an anvil, or place one with place_block",
			look(ctx, mcp, REPAIR), "without an anvil");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "anvil");
		JsonObject away = arguments(REPAIR, false);
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK done=false ", mcp.call(ctx, "anvil", away), "anvil from afar");
		place(ctx, server, FLOOR, "anvil");
		check("ERR INVALID_ARGUMENT | there is no item sword" + BlockScene.NO_SUCH_ITEM, look(ctx, mcp, Map.of("item", "sword", "with", "iron_ingot")), "with a wrong item");
		check("ERR INVALID_ARGUMENT | there is no item iron" + BlockScene.NO_SUCH_ITEM, look(ctx, mcp, Map.of("item", "iron_sword", "with", "iron")), "with a wrong material");
		check("ERR INVALID_ARGUMENT | with and name are both missing | hint=give with= to repair, join or enchant the item, name= to give it a name, or both",
			look(ctx, mcp, Map.of("item", "iron_sword")), "without a wish");
		check("ERR INVALID_ARGUMENT | the name has 51 characters, and the game allows 50 | hint=give a shorter name",
			look(ctx, mcp, Map.of("item", "iron_sword", "name", "x".repeat(51))), "with a long name");
		check("ERR INVALID_ARGUMENT | the name has a character that the game does not allow in one | hint=write the name in one line, and leave out \u00a7",
			look(ctx, mcp, Map.of("item", "iron_sword", "name", "\u00a7cRed")),
			"with a color in the name");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use an anvil in spectator mode"
				+ " | hint=ask the user to change that, then call it again", look(ctx, mcp, REPAIR), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
		serverAllows = false;
		try {
			check("ERR NOT_CHANGED | the anvil did not open" + AGAIN, apply(ctx, mcp, REPAIR), "in a protected area");
		} finally {
			serverAllows = true;
		}
		// The client does not hear of this, so the tool asks for the sword, and the server does not give it.
		server.runOnServer(s -> player(s).experienceLevel = 0);
		check("ERR NOT_CHANGED | the server did not do it, so nothing has changed; it may not allow it" + AGAIN, apply(ctx, mcp, REPAIR), "when the server does nothing");
		expectCarried(ctx, server, "iron_ingot 5, iron_sword 1", "after the server did nothing");
		check(50, server.computeOnServer(s -> uses(player(s).getInventory().getItem(0))), "the uses of the sword that the server did not repair");
		clear(ctx, server);
	}

	/** Something takes the only free slot, that of the sword, while the sword lies in the anvil. */
	private static void saysWhenTheRoomIsGone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, Stream.concat(Stream.of(WORN_SWORD, "iron_ingot 5"), Collections.nCopies(Inventory.INVENTORY_SIZE - 2, "stone_pickaxe").stream()).toList());
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		var looking = mcp.send("anvil", arguments(REPAIR, false));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		server.runOnServer(s -> {
			SlowServer.goOn();
			// Before the client hears that the sword is in the anvil. In a later tick it can be putting the sword back already, which then changes
			// places with the dirt.
			player(s).getInventory().setItem(0, Items.DIRT.getDefaultInstance());
			player(s).containerMenu.broadcastChanges();
		});
		check("ERR NOT_CHANGED | you picked up something, and there is no room any more for what you put in, so it falls on the ground"
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up",
			mcp.await(ctx, "anvil", looking), "when the room is gone");
		ctx.waitTicks(2);
		expectCarried(ctx, server, "dirt 1, iron_ingot 5, stone_pickaxe 34", "after the room was gone");
		if (!server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(5)).stream()
			.anyMatch(item -> BlockScene.isItem(item.getItem(), "iron_sword")))) throw new AssertionError("the sword should lie on the ground");
		clear(ctx, server);
	}

	/** Over a slow connection, the client hears of dirt that the player picks up before the server has done what was asked for. That is no answer. */
	private static void waitsForASlowServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String looking = "when it takes long until the sword is in the anvil";
		String offered = pickUpMeanwhile(ctx, server, mcp, false, _ -> true, looking);
		check("OK done=false item=iron_sword uses=250 uses_now=50 costs_levels=4 level=12 takes=iron_ingot n=4 carried=5", offered, looking);
		expectCarried(ctx, server, "dirt 1, iron_ingot 5, iron_sword 1", looking);
		checkLevel(ctx, server, 12, looking);
		clear(ctx, server);

		String taking = "when it takes long to get the sword";
		String done = pickUpMeanwhile(ctx, server, mcp, true, slot -> slot == AnvilMenu.RESULT_SLOT, taking);
		check("OK done=true item=iron_sword uses=250 level=8 took=iron_ingot n=4" + anvil(server, "anvil"), done, taking);
		expectCarried(ctx, server, "dirt 1, iron_ingot 1, iron_sword 1", taking);
		checkLevel(ctx, server, 8, taking);
		clear(ctx, server);
	}

	/** The reply when the server hears of the clicks from that one on only after the player has picked up something. */
	private static String pickUpMeanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean apply, IntPredicate first, String when) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
		server.runOnServer(_ -> SlowServer.holdFrom(first));
		var using = mcp.send("anvil", arguments(REPAIR, apply));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		server.runOnServer(s -> player(s).getInventory().add(Items.DIRT.getDefaultInstance()));
		// Half a second. The client knows of the dirt after a tick.
		ctx.waitTicks(10);
		boolean early = using.isDone();
		server.runOnServer(_ -> SlowServer.goOn());
		String reply = mcp.await(ctx, "anvil", using);
		if (early) throw new AssertionError("anvil " + when + ": it should not have answered before the server, but did with <" + reply + ">");
		return reply;
	}

	private static void saysWhenTheServerIsSilentOrRefuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String silent = "ERR NOT_CHANGED | the server did not answer; it may not allow using this anvil";
		Map<Runnable, String> servers = Map.of(() -> SlowServer.holdFrom(_ -> true), silent + AGAIN,
			() -> SlowServer.holdFrom(slot -> slot == AnvilMenu.RESULT_SLOT), silent + MAYBE + AGAIN,
			SlowServer::refuseAll, "ERR NOT_CHANGED | the server put the items back; it may not allow using this anvil" + AGAIN);
		servers.forEach((strict, expected) -> {
			start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
			server.runOnServer(_ -> strict.run());
			String reply = apply(ctx, mcp, REPAIR);
			// Vanilla ignores clicks into a menu that is closed by now.
			server.runOnServer(_ -> SlowServer.goOn());
			check(expected, reply, "when the server is silent or refuses");
			expectCarried(ctx, server, "iron_ingot 5, iron_sword 1", "after <" + expected + ">");
			checkLevel(ctx, server, 12, "after <" + expected + ">");
			clear(ctx, server);
		});
	}

	/** B works while the anvil is open, although vanilla puts the cursor into the name. Whenever that is, everything comes back. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
		String reply = pause(ctx, mcp, false, ticks);
		String when = "when paused " + ticks + " ticks after the anvil opened";
		check(PAUSED + RESUME, reply, when);
		expectCarried(ctx, server, "iron_ingot 5, iron_sword 1", when);
		check(List.of("none"), names(server, "iron_sword"), when);
		checkLevel(ctx, server, 12, when);
		resume(ctx);
		clear(ctx, server);
	}

	/** Whenever that is, nothing is lost, and the reply says so if the sword can be repaired already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
		String reply = pause(ctx, mcp, true, ticks);
		String when = "when paused " + ticks + " ticks after the anvil opened to repair";
		boolean repaired = server.computeOnServer(s -> uses(player(s).getInventory().getItem(0))) == 250;
		String maybe = PAUSED + MAYBE + RESUME;
		List<String> possible = repaired ? List.of(maybe, PAUSED + "; before that it was done: iron_sword uses=250" + RESUME,
			"OK done=true item=iron_sword uses=250 level=8 took=iron_ingot n=4" + anvil(server, "anvil")) : List.of(PAUSED + RESUME, maybe);
		if (!possible.contains(reply)) throw new AssertionError("anvil " + when + ": expected one of " + possible + " but was <" + reply + ">");
		expectCarried(ctx, server, "iron_ingot " + (repaired ? 1 : 5) + ", iron_sword 1", when);
		check(List.of("none"), names(server, "iron_sword"), when);
		checkLevel(ctx, server, repaired ? 8 : 12, when);
		resume(ctx);
		clear(ctx, server);
	}

	private static String pause(ClientGameTestContext ctx, McpTestClient mcp, boolean apply, int ticks) {
		// As after a click of the player, who has no keyboard in hand.
		ctx.runOnClient(mc -> mc.setLastInputType(InputType.MOUSE));
		var using = mcp.send("anvil", arguments(REPAIR, apply));
		ctx.waitForScreen(AnvilScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "anvil", using);
		checkKeyboard(ctx, "when paused " + ticks + " ticks after the anvil opened");
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		return reply;
	}

	private static void resume(ClientGameTestContext ctx) {
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	private static void saysThatItMayBeDoneRightAfterTaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, List.of(WORN_SWORD, "iron_ingot 5"));
		var repairing = mcp.send("anvil", arguments(REPAIR, true));
		// The server has the levels first, and the client closes the anvil before it hears of them.
		while (!repairing.isDone() && server.computeOnServer(s -> player(s).experienceLevel) == 12) ctx.waitTick();
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String reply = mcp.await(ctx, "anvil", repairing);
		String when = "when the anvil is closed right after taking the sword";
		String closed = "ERR NOT_CHANGED | the anvil was closed; the user did it, or it is out of reach or gone";
		List<String> possible = List.of(closed + MAYBE + AGAIN, closed + "; before that it was done: iron_sword uses=250" + AGAIN,
			"OK done=true item=iron_sword uses=250 level=8 took=iron_ingot n=4" + anvil(server, "anvil"));
		if (!possible.contains(reply)) throw new AssertionError("anvil " + when + ": expected one of " + possible + " but was <" + reply + ">");
		ctx.waitTicks(2);
		expectCarried(ctx, server, "iron_ingot 1, iron_sword 1", when);
		checkLevel(ctx, server, 8, when);
		check("ERR NOT_ALLOWED | the iron_sword you carry is as good as new | hint=use it as it is", look(ctx, mcp, REPAIR), "after that");
		clear(ctx, server);
	}

	/** Vanilla puts the cursor into the name, by itself after a click and also after a key. What the player types meanwhile, such as W, is not for the AI. */
	private static void keepsLettersOutOfTheName(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (InputType last : List.of(InputType.MOUSE, InputType.KEYBOARD_TAB)) {
			String when = "while the player types, after " + last;
			start(ctx, server, "anvil", 12, List.of("name_tag", WORN_SWORD, "iron_ingot 5"));
			String named = typeWhile(ctx, mcp, last, Map.of("item", "name_tag", "name", "Bessie"), true);
			check("OK done=true item=name_tag named=true level=11" + anvil(server, "anvil"), named, when);
			check(List.of("Bessie"), names(server, "name_tag"), "the name of the tag " + when);
			place(ctx, server, FLOOR, "anvil");
			check("OK done=false item=iron_sword uses=250 uses_now=50 costs_levels=4 level=11 takes=iron_ingot n=4 carried=5", typeWhile(ctx, mcp, last, REPAIR, false), when);
			String repaired = typeWhile(ctx, mcp, last, REPAIR, true);
			check("OK done=true item=iron_sword uses=250 level=7 took=iron_ingot n=4" + anvil(server, "anvil"), repaired, when);
			check(List.of("none"), names(server, "iron_sword"), "the name of the sword " + when);
			clear(ctx, server);
		}
	}

	/** Vanilla then makes the field for the name anew, and tells the server the name that the item has. */
	private static void keepsTheNameWhenTheWindowChanges(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String when = "when the size of the window changes";
		start(ctx, server, "anvil", 12, List.of("name_tag"));
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		var naming = mcp.send("anvil", arguments(Map.of("item", "name_tag", "name", "Bessie"), true));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		ctx.runOnClient(mc -> mc.gui.screen().resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
		server.runOnServer(_ -> SlowServer.goOn());
		String reply = mcp.await(ctx, "anvil", naming);
		check("OK done=true item=name_tag named=true level=11" + anvil(server, "anvil"), reply, when);
		expectCarried(ctx, server, "name_tag 1", when);
		check(List.of("Bessie"), names(server, "name_tag"), "the name of the tag " + when);
		clear(ctx, server);
	}

	private static String typeWhile(ClientGameTestContext ctx, McpTestClient mcp, InputType last, Map<String, Object> wish, boolean apply) {
		ctx.runOnClient(mc -> mc.setLastInputType(last));
		var using = mcp.send("anvil", arguments(wish, apply));
		while (!using.isDone()) {
			// Some of it comes in every tick.
			ctx.getInput().typeChar('w');
			ctx.getInput().pressKey(InputConstants.KEY_BACKSPACE);
			ctx.getInput().typeChar('w');
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "anvil", using);
		ctx.waitTicks(2);
		return reply;
	}

	/** At an anvil that the player has opened, B is a letter of the name, also while the AI waits until it is closed. */
	private static void leavesTheNameToThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 12, List.of("iron_sword", "dirt"));
		ctx.getInput().lookAt(FLOOR);
		ctx.waitTick();
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitForScreen(AnvilScreen.class);
		ctx.runOnClient(mc -> {
			mc.setLastInputType(InputType.MOUSE);
			// Vanilla puts the first slot of the hotbar into the anvil with this.
			int slot = mc.player.containerMenu.slots.size() - Inventory.SELECTION_SIZE;
			mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player);
		});
		ctx.waitFor(mc -> mc.gui.screen().isInputCaptured());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		if (!mcp.call(ctx, "get_status").startsWith("OK in_world=true")) throw new AssertionError("typing a name should not pause the AI");
		JsonObject dirt = new JsonObject();
		dirt.addProperty("item", "dirt");
		var dropping = mcp.send("drop", dirt);
		// It waits up to 3 seconds for the screen to close.
		ctx.waitTicks(10);
		ctx.getInput().holdKey(PauseControls.DEFAULT_KEY);
		ctx.getInput().typeChar('b');
		ctx.waitTick();
		ctx.getInput().releaseKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		check("Iron Swordb", server.computeOnServer(s -> player(s).containerMenu.getSlot(AnvilMenu.RESULT_SLOT).getItem().getHoverName().getString()),
			"the name that the player types while the AI waits");
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String dropped = mcp.await(ctx, "drop", dropping);
		if (!dropped.startsWith("OK ")) throw new AssertionError("typing a name should not pause the AI while it waits, but was <" + dropped + ">");
		ctx.waitTicks(2);
		clear(ctx, server);
	}

	/** Uses one until it is gone, and compares every reply with the block that the server has. */
	private static void saysHowTheAnvilIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		start(ctx, server, "anvil", 0, List.of("name_tag"));
		holdMouse(ctx, false);
		String before = "anvil";
		int uses = 0;
		for (; !before.equals("air") && uses < USES; uses++) {
			level(ctx, server, 1);
			checkDone(ctx, server, mcp, Map.of("item", "name_tag", "name", "Bessie " + uses), "OK done=true item=name_tag named=true level=0", "for use " + uses);
			expectCarried(ctx, server, "name_tag 1", "after use " + uses);
			checkNoScreen(ctx, false, "use " + uses);
			before = block(server);
		}
		check("air", before, "after so many uses the anvil");
		check(List.of("Bessie " + (uses - 1)), names(server, "name_tag"), "the name after the anvil broke");
	}

	/** Places the block and gives the player the levels and the items. */
	private static void start(ClientGameTestContext ctx, TestServerContext server, String block, int level, List<String> items) {
		place(ctx, server, FLOOR, block);
		level(ctx, server, level);
		// With an empty hand, because the replies would tell of a worn sword in it, too.
		carry(ctx, server, Inventory.SELECTION_SIZE - 1, items);
	}

	/** Does it, and checks the reply, also what it says about the anvil. */
	private static void checkDone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, Map<String, Object> wish, String expected, String when) {
		String before = block(server);
		String reply = apply(ctx, mcp, wish);
		check(expected + anvil(server, before), reply, when);
	}

	/** The end of the reply, going by the block that the server has now. */
	private static String anvil(TestServerContext server, String before) {
		String now = block(server);
		return " anvil=" + (now.equals("air") ? "broken" : now) + (now.equals("air") || now.equals(before) ? "" : " damaged=true");
	}

	private static String block(TestServerContext server) {
		BlockState state = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR));
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	private static int uses(ItemStack stack) {
		return stack.getMaxDamage() - stack.getDamageValue();
	}

	/** The names of all stacks of the item, on the server. */
	private static List<String> names(TestServerContext server, String item) {
		return server.computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().stream().filter(stack -> BlockScene.isItem(stack, item))
			.map(stack -> stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "none").sorted().toList());
	}

	private static void checkLevel(ClientGameTestContext ctx, TestServerContext server, int level, String when) {
		check(level, server.computeOnServer(s -> player(s).experienceLevel), when + ", the level on the server");
		check(level, ctx.computeOnClient(mc -> mc.player.experienceLevel), when + ", the level on the client");
	}

	private static void level(ClientGameTestContext ctx, TestServerContext server, int level) {
		server.runCommand("xp set @a " + level + " levels");
		ctx.waitFor(mc -> mc.player.experienceLevel == level);
	}

	private static String look(ClientGameTestContext ctx, McpTestClient mcp, Map<String, Object> wish) {
		return call(ctx, mcp, wish, false);
	}

	private static String apply(ClientGameTestContext ctx, McpTestClient mcp, Map<String, Object> wish) {
		return call(ctx, mcp, wish, true);
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, Map<String, Object> wish, boolean apply) {
		String reply = mcp.call(ctx, "anvil", arguments(wish, apply));
		// Until the server has closed the anvil, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static JsonObject arguments(Map<String, Object> wish, boolean apply) {
		JsonObject o = target(FLOOR);
		wish.forEach((key, value) -> {
			if (value instanceof Integer number) o.addProperty(key, number);
			else o.addProperty(key, value.toString());
		});
		if (apply) o.addProperty("apply", true);
		return o;
	}

	private static void check(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("anvil " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
