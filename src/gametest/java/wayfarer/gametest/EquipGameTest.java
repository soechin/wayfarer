package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import wayfarer.client.PauseControls;
import wayfarer.core.control.WaitLimits;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.isItem;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** equip puts on and takes off what the player wears, and changes what is in the off hand; it loses nothing, and says so when the server does not do it. */
public class EquipGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call get_status to see what you wear; when it is not there, call equip again";
	private static final String CURSED = "iron_helmet[enchantments={binding_curse:1}]";
	/** Five uses left of the 165 of an iron helmet. */
	private static final String NEARLY_BROKEN = "iron_helmet[enchantments={protection:4,unbreaking:3},damage=160]";
	private static final String STUCK = "ERR NOT_ALLOWED | the iron_helmet you wear has the curse of binding, so you cannot take it off"
		+ " | hint=leave it on until it breaks";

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
			putsOnAFullSet(ctx, server, mcp);
			changesPlacesWithAFullInventory(ctx, server, mcp);
			putsOnTheOneThatLastsLongest(ctx, server, mcp);
			putsOnTheBestEnchantedOne(ctx, server, mcp);
			takesOff(ctx, server, mcp);
			leavesCursedThingsAlone(ctx, server, mcp);
			putsOnOneOfAStack(ctx, server, mcp);
			takesAShieldInTheOffHand(ctx, server, mcp);
			holdsATotemInPlaceOfAShield(ctx, server, mcp);
			holdsAStackInTheOffHand(ctx, server, mcp);
			takesArmorOutOfTheOffHandWithoutPuttingItOn(ctx, server, mcp);
			saysWhatCannotBeWorn(ctx, server, mcp);
			waitsForAScreen(ctx, server, mcp);
			saysWhenTheServerDoesNotDoIt(ctx, server, mcp);
		}
	}

	private static void putsOnAFullSet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The boots lie outside the hotbar.
		carry(ctx, server, 0, List.of("iron_helmet", "iron_chestplate", "iron_leggings[damage=25]", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt",
			"iron_boots"));
		holdMouse(ctx, false);
		check("OK head=iron_helmet uses=165", equip(ctx, mcp, "minecraft:iron_helmet"), "with a helmet in hand");
		check("OK chest=iron_chestplate uses=240", equip(ctx, mcp, "iron_chestplate"), "with a chestplate");
		check("OK legs=iron_leggings uses=200", equip(ctx, mcp, "iron_leggings"), "with used leggings");
		check("OK feet=iron_boots uses=195", equip(ctx, mcp, "iron_boots"), "with boots outside the hotbar");
		expectWorn(ctx, server, "iron_boots, iron_leggings, iron_chestplate, iron_helmet", "after putting on a full set");
		expectCarried(ctx, server, "dirt 6", "after putting on a full set");
		checkKeyboard(ctx, "after putting on armor");
		checkNoScreen(ctx, false, "putting on armor");
	}

	private static void changesPlacesWithAFullInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "stone_pickaxe"));
		items.set(Inventory.INVENTORY_SIZE - 1, "iron_helmet");
		carry(ctx, server, 0, items);
		wear(ctx, server, "leather_helmet");
		// The first success since the inventory became full also tells of that.
		check("OK head=iron_helmet uses=165 took_off=leather_helmet" + InventoryFullGameTest.FULL, equip(ctx, mcp, "iron_helmet"),
			"with another helmet on");
		expectWorn(ctx, server, "iron_helmet", "with another helmet on");
		expectCarried(ctx, server, "leather_helmet 1, stone_pickaxe 35", "with another helmet on");

		check("ERR NOT_EQUIPPED | there is no room for iron_helmet in the inventory | hint=make room with drop, then call it again",
			takeOff(ctx, mcp, "iron_helmet"), "without room");
		expectWorn(ctx, server, "iron_helmet", "without room");
	}

	private static void putsOnTheOneThatLastsLongest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet[damage=100]", "iron_helmet[damage=5]"));
		wear(ctx, server, "iron_helmet[damage=90]");
		check("OK head=iron_helmet uses=160 took_off=iron_helmet", equip(ctx, mcp, "iron_helmet"), "with a worse one on");
		check("OK head=iron_helmet uses=160", equip(ctx, mcp, "iron_helmet"), "with the best one on");
		expectCarried(ctx, server, "iron_helmet 2", "with the best one on");
		int damage = server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.HEAD).getDamageValue());
		if (damage != 5) throw new AssertionError("equip should put on the helmet that lasts longest, but its damage is " + damage);
	}

	private static void putsOnTheBestEnchantedOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet", "iron_helmet[enchantments={protection:1},damage=100]", NEARLY_BROKEN));
		check("OK head=iron_helmet uses=65", equip(ctx, mcp, "iron_helmet"), "with enchanted and plain ones");

		carry(ctx, server, 0, List.of("iron_helmet[enchantments={vanishing_curse:1},damage=5]", "iron_helmet"));
		wear(ctx, server, NEARLY_BROKEN);
		check("OK head=iron_helmet uses=165 took_off=iron_helmet", equip(ctx, mcp, "iron_helmet"), "with a nearly broken one on");
	}

	private static void takesOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt"));
		wear(ctx, server, "iron_helmet[damage=5]");
		check("ERR NO_ITEM | you do not wear iron_boots; you wear iron_helmet | hint=go on without taking it off, or name something you wear",
			takeOff(ctx, mcp, "iron_boots"), "when it is not worn");
		check("OK took_off=iron_helmet uses=160", takeOff(ctx, mcp, "iron_helmet"), "when it is worn");
		expectWorn(ctx, server, "", "after taking it off");
		expectCarried(ctx, server, "dirt 1, iron_helmet 1", "after taking it off");
	}

	private static void leavesCursedThingsAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(CURSED));
		check("ERR NOT_ALLOWED | iron_helmet has the curse of binding: once you wear it, you cannot take it off again | hint=name another piece to wear",
			equip(ctx, mcp, "iron_helmet"), "with a cursed helmet");
		expectWorn(ctx, server, "", "with a cursed helmet");

		carry(ctx, server, 0, List.of("leather_helmet"));
		wear(ctx, server, CURSED);
		check(STUCK, equip(ctx, mcp, "leather_helmet"), "with a cursed helmet on");
		check(STUCK, takeOff(ctx, mcp, "iron_helmet"), "with a cursed helmet on");
		expectWorn(ctx, server, "iron_helmet", "with a cursed helmet on");

		gameMode(ctx, server, GameType.CREATIVE);
		check("OK took_off=iron_helmet uses=165", takeOff(ctx, mcp, "iron_helmet"), "with a cursed helmet on in creative mode");
		check("OK head=iron_helmet uses=165", equip(ctx, mcp, "iron_helmet"), "with a cursed helmet in creative mode");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void putsOnOneOfAStack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("carved_pumpkin 5"));
		check("OK head=carved_pumpkin", equip(ctx, mcp, "carved_pumpkin"), "with a stack");
		expectWorn(ctx, server, "carved_pumpkin", "with a stack");
		expectCarried(ctx, server, "carved_pumpkin 4", "with a stack");

		wear(ctx, server, "iron_helmet");
		check("ERR NOT_ALLOWED | your 4 carved_pumpkin are in one stack, which cannot change places with the iron_helmet you wear"
			+ " | hint=call equip with iron_helmet and take_off=true first, then call it again", equip(ctx, mcp, "carved_pumpkin"), "with a stack and a helmet on");
		expectWorn(ctx, server, "iron_helmet", "with a stack and a helmet on");
	}

	/** The other tools go on with what is in the other hand, and leave the shield down. */
	private static void takesAShieldInTheOffHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("shield[damage=36]", "dirt", "golden_apple"));
		server.runCommand("item replace entity @a weapon.offhand with torch 5");
		awaitOffHand(ctx, "torch");
		check("OK off_hand=shield uses=300 took_off=torch", equip(ctx, mcp, "shield"), "with a shield and torches in the off hand");
		awaitOffHand(ctx, "shield");
		expectCarried(ctx, server, "dirt 1, golden_apple 1, torch 5", "with a shield in the off hand");

		BlockPos beside = new BlockPos(1, BlockScene.FEET, 1);
		JsonObject dirt = BlockScene.target(beside);
		dirt.addProperty("block", "dirt");
		String placed = mcp.call(ctx, "place_block", dirt);
		if (!placed.startsWith("OK placed=dirt")) throw new AssertionError("place_block with a shield in the off hand: " + placed);
		// The player is not hungry.
		String ate = mcp.call(ctx, "eat", arguments("golden_apple"));
		if (!ate.startsWith("OK ate=golden_apple")) throw new AssertionError("eat with a shield in the off hand: " + ate);
		clear(ctx, server);

		check("OK took_off=shield uses=300", takeOff(ctx, mcp, "shield"), "with a shield in the off hand");
		expectCarried(ctx, server, "shield 1, torch 5", "after taking off the shield");
	}

	/** With a full inventory, so that there is room for nothing but what comes in its place. */
	private static void holdsATotemInPlaceOfAShield(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> items = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "stone_pickaxe"));
		items.set(Inventory.INVENTORY_SIZE - 1, "totem_of_undying");
		carry(ctx, server, 0, items);
		holdInOffHand(ctx, server, "shield[damage=36]");
		// The first success since the inventory became full also tells of that.
		check("OK off_hand=totem_of_undying took_off=shield" + InventoryFullGameTest.FULL, inOffHand(ctx, mcp, "totem_of_undying", false), "with a shield in the off hand");
		expectCarried(ctx, server, "shield 1, stone_pickaxe 35", "with a totem in the off hand");
		check("OK off_hand=totem_of_undying", inOffHand(ctx, mcp, "totem_of_undying", false), "with a totem in the off hand already");

		check("ERR NOT_EQUIPPED | there is no room for totem_of_undying in the inventory | hint=make room with drop, then call it again",
			inOffHand(ctx, mcp, "totem_of_undying", true), "without room for the totem");
		check("OK off_hand=shield uses=300 took_off=totem_of_undying", equip(ctx, mcp, "shield"), "with a totem in the off hand");
		expectCarried(ctx, server, "stone_pickaxe 35, totem_of_undying 1", "with the shield in the off hand again");

		check("ERR NO_ITEM | you have no totem_of_undying in your off hand, but shield | hint=go on without taking it back, or name what is there",
			inOffHand(ctx, mcp, "totem_of_undying", true), "with the totem in the inventory");
		check("ERR NO_ITEM | you carry no torch | hint=name something that you carry; get_status lists it", inOffHand(ctx, mcp, "torch", false), "without torches");
		awaitOffHand(ctx, "shield");
		expectCarried(ctx, server, "stone_pickaxe 35, totem_of_undying 1", "after what cannot be done");
	}

	/** Back in the inventory, it goes to the others of its kind. */
	private static void holdsAStackInTheOffHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("torch 10", "torch 40"));
		holdInOffHand(ctx, server, "air");
		check("OK off_hand=torch n=40", inOffHand(ctx, mcp, "torch", false), "with torches");
		expectCarried(ctx, server, "torch 10", "with torches in the off hand");
		String status = mcp.call(ctx, "get_status");
		if (!status.contains("\n- off_hand=torch n=40\n")) throw new AssertionError("get_status should say what is in the off hand: " + status);
		check("OK took_off=torch n=40", takeOff(ctx, mcp, "torch"), "with torches in the off hand");
		expectCarried(ctx, server, "torch 50", "after taking back the torches");
		boolean one = server.computeOnServer(s -> player(s).getOffhandItem().isEmpty() && player(s).getInventory().getItem(0).getCount() == 50);
		if (!one) throw new AssertionError("equip should put the torches from the off hand to the other ones");
	}

	/** With this curse, it would never come off again. */
	private static void takesArmorOutOfTheOffHandWithoutPuttingItOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet[damage=5]"));
		holdInOffHand(ctx, server, CURSED);
		check("OK took_off=iron_helmet uses=165", takeOff(ctx, mcp, "iron_helmet"), "with a cursed helmet in the off hand");
		expectWorn(ctx, server, "", "with a cursed helmet in the off hand");
		expectCarried(ctx, server, "iron_helmet 2", "with a cursed helmet in the off hand");

		carry(ctx, server, 0, List.of());
		wear(ctx, server, "iron_helmet[damage=5]");
		holdInOffHand(ctx, server, CURSED);
		check("OK took_off=iron_helmet uses=165", inOffHand(ctx, mcp, "iron_helmet", true), "with one on the head and one in the off hand");
		expectWorn(ctx, server, "iron_helmet", "with one on the head and one in the off hand");
	}

	private static void holdInOffHand(ClientGameTestContext ctx, TestServerContext server, String item) {
		server.runCommand("item replace entity @a weapon.offhand with " + item);
		awaitOffHand(ctx, item);
	}

	private static String inOffHand(ClientGameTestContext ctx, McpTestClient mcp, String item, boolean takeOff) {
		JsonObject o = arguments(item);
		o.addProperty("off_hand", true);
		if (takeOff) o.addProperty("take_off", true);
		return mcp.call(ctx, "equip", o);
	}

	private static void awaitOffHand(ClientGameTestContext ctx, String item) {
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), item));
	}

	private static void saysWhatCannotBeWorn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("shield", "iron_boots", "iron_horse_armor"));
		for (String item : List.of("iron_horse_armor", "stick")) {
			check("ERR INVALID_ARGUMENT | " + item + " cannot be worn"
				+ " | hint=name something to wear, such as armor or a shield; to put it into your off hand, call equip with off_hand=true; for tools, weapons and blocks no call is needed: break_block, attack and place_block take them in hand by themselves", equip(ctx, mcp, item),
				"with " + item);
		}
		check("ERR NO_ITEM | you carry no iron_helmet; you carry to wear: shield, iron_boots | hint=name one of these, or get it first, for example with craft",
			equip(ctx, mcp, "iron_helmet"), "without the item");
		check("ERR INVALID_ARGUMENT | there is no item iron_hat" + BlockScene.NO_SUCH_ITEM, equip(ctx, mcp, "iron_hat"), "with a wrong item");
		JsonObject wrong = arguments("iron_boots");
		wrong.addProperty("take_off", "yes");
		check("ERR INVALID_ARGUMENT | take_off must be true or false", mcp.call(ctx, "equip", wrong), "with a wrong take_off");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot change what you wear in spectator mode | hint=ask the user to change that, then call it again", equip(ctx, mcp, "iron_boots"),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	private static void waitsForAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		var equipping = mcp.send("equip", arguments("iron_helmet"));
		ctx.waitTicks(WaitLimits.BLOCKED / 2);
		expectWorn(ctx, server, "", "while a screen is open");
		ctx.setScreen(() -> null);
		check("OK head=iron_helmet uses=165", mcp.await(ctx, "equip", equipping), "after the screen was closed");

		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_EQUIPPED | the user has a screen open" + AGAIN, takeOff(ctx, mcp, "iron_helmet"), "while a screen stays open");
		ctx.setScreen(() -> null);
		expectWorn(ctx, server, "iron_helmet", "after a screen stayed open");

		carry(ctx, server, 0, List.of("iron_helmet"));
		wear(ctx, server, "leather_helmet");
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		equipping = mcp.send("equip", arguments("iron_helmet"));
		ctx.waitTicks(WaitLimits.BLOCKED / 2);
		server.runCommand("clear @a iron_helmet");
		ctx.waitFor(mc -> mc.player.getInventory().getItem(0).isEmpty());
		ctx.setScreen(() -> null);
		check("ERR NO_ITEM | you carry no iron_helmet, nor anything else to wear | hint=get it first, for example with craft",
			mcp.await(ctx, "equip", equipping), "when it is gone after waiting");
		expectWorn(ctx, server, "leather_helmet", "when it is gone after waiting");
	}

	/** Vanilla: the server ignores clicks into the inventory while it has another menu open for the player. */
	private static void saysWhenTheServerDoesNotDoIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_helmet"));
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.containerMenu = ChestMenu.threeRows(1, player.getInventory());
		});
		check("ERR NOT_EQUIPPED | the server did not confirm putting on iron_helmet; it may not allow it" + AGAIN, equip(ctx, mcp, "iron_helmet"),
			"when the server ignores it");
		expectWorn(ctx, server, "", "when the server ignores it");
		expectCarried(ctx, server, "iron_helmet 1", "when the server ignores it");

		var equipping = mcp.send("equip", arguments("iron_helmet"));
		ctx.waitTicks(WaitLimits.SECOND);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while putting on iron_helmet, which may be done by now"
				+ " | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "equip", equipping), "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.containerMenu = player.inventoryMenu;
		});
	}

	/** Puts a helmet on the player's head, or something else that belongs there, and waits until the client knows it. */
	private static void wear(ClientGameTestContext ctx, TestServerContext server, String item) {
		server.runCommand("item replace entity @a armor.head with " + item);
		ctx.waitFor(mc -> isItem(mc.player.getItemBySlot(EquipmentSlot.HEAD), item));
	}

	/** That the player wears exactly this on the server and on the client, from the feet to the head. */
	private static void expectWorn(ClientGameTestContext ctx, TestServerContext server, String expected, String when) {
		ctx.waitTicks(2);
		String onServer = server.computeOnServer(s -> worn(player(s)));
		String onClient = ctx.computeOnClient(mc -> worn(mc.player));
		if (!onServer.equals(expected) || !onClient.equals(expected)) {
			throw new AssertionError("equip " + when + ": the player should wear <" + expected + "> but wears <" + onServer + "> on the server and <"
				+ onClient + "> on the client");
		}
	}

	private static String worn(Player player) {
		return EquipmentSlot.VALUES.stream().filter(slot -> slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR).map(player::getItemBySlot)
			.filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).map(item -> item.toString().replace("minecraft:", "")).collect(Collectors.joining(", "));
	}

	private static String equip(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		return mcp.call(ctx, "equip", arguments(item));
	}

	private static String takeOff(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		JsonObject o = arguments(item);
		o.addProperty("take_off", true);
		return mcp.call(ctx, "equip", o);
	}

	private static JsonObject arguments(String item) {
		JsonObject o = new JsonObject();
		o.addProperty("item", item);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("equip " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
