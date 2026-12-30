package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import wayfarer.client.PauseControls;

import java.util.List;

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
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** smith tells what comes out, upgrades or trims only when told to, and gives everything back whatever happens. */
public class SmithGameTest implements FabricClientGameTest {
	private static final String UPGRADE = "netherite_upgrade_smithing_template";
	private static final String COAST = "coast_armor_trim_smithing_template";
	private static final String AGAIN = " | hint=call it again without apply to see what would come out";
	private static final String PAUSED = "ERR PAUSED | the user paused you while using the smithing_table at " + text(FLOOR);
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	private static final String MAYBE = "; you took what came out, so it may be done already; it is not if smith without apply still says templates=2";
	private static final String HOW = " | hint=for netherite, give a diamond tool, weapon or piece of armor as item, "
		+ "netherite_upgrade_smithing_template as template and netherite_ingot as material; for a trim, give a piece of armor, a template such as "
		+ "coast_armor_trim_smithing_template and a material such as gold_ingot";
	/** What an upgrade needs, with one template and one ingot to spare. */
	private static final List<String> SWORD = List.of("diamond_sword[damage=100]", UPGRADE + " 2", "netherite_ingot 2");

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
			upgradesToNetherite(ctx, server, mcp);
			putsATrimOnArmor(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			saysWhatIsNoUse(ctx, server, mcp);
			needsASmithingTable(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeDoneRightAfterTaking(ctx, server, mcp);
		}
	}

	private static void upgradesToNetherite(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "smithing_table");
		// The plain one and what is renamed stay.
		carry(ctx, server, 0, List.of("diamond_sword", UPGRADE + "[custom_name=\"mine\"]", "netherite_ingot[custom_name=\"mine\"]", "netherite_ingot 3", UPGRADE + " 2",
			"diamond_sword[damage=61,custom_name=\"Edge\",enchantments={sharpness:3}]"));
		holdMouse(ctx, false);
		// Vanilla: 1561 uses with diamond and 2031 with netherite.
		for (String when : List.of("for the first time", "for the second time")) {
			check("OK done=false item=netherite_sword uses=1970 enchantments=sharpness:3 uses_now=1500 takes=" + UPGRADE + ",netherite_ingot templates=2",
				call(ctx, mcp, "minecraft:diamond_sword", "minecraft:" + UPGRADE, "minecraft:netherite_ingot", false), when);
			expectCarried(ctx, server, "diamond_sword 2, netherite_ingot 4, " + UPGRADE + " 3", "after looking " + when);
		}
		checkKeyboard(ctx, "after looking");
		checkNoScreen(ctx, false, "looking");
		check("OK done=true item=netherite_sword uses=1970 enchantments=sharpness:3 took=" + UPGRADE + ",netherite_ingot", upgrade(ctx, mcp, true), "with a sword");
		expectCarried(ctx, server, "diamond_sword 1, netherite_ingot 3, netherite_sword 1, " + UPGRADE + " 2", "after upgrading");
		check("Edge damage=61 sharpness:3", server.computeOnServer(s -> {
			ItemStack sword = player(s).getInventory().getItem(5);
			return sword.getHoverName().getString() + " damage=" + sword.getDamageValue() + " " + enchantments(sword);
		}), "what stays with the sword, where it was before");
		checkKeyboard(ctx, "after upgrading");
		checkNoScreen(ctx, false, "upgrading");
		clear(ctx, server);
	}

	private static void putsATrimOnArmor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "smithing_table");
		carry(ctx, server, 0, List.of("iron_chestplate[damage=40]", "iron_chestplate[damage=20,enchantments={protection:1}]", COAST + " 9", "gold_ingot 9", "redstone 9"));
		String takes = " takes=" + COAST + ",gold_ingot templates=";
		String took = " took=" + COAST + ",gold_ingot";
		check("OK done=false item=iron_chestplate uses=220 enchantments=protection:1 trim=coast:gold uses_now=220" + takes + "9", trim(ctx, mcp, "gold_ingot", false), "looking at a trim");
		check("null | null", trims(server), "the trims after looking");
		check("OK done=true item=iron_chestplate uses=220 enchantments=protection:1 trim=coast:gold" + took, trim(ctx, mcp, "gold_ingot", true), "with the first trim");
		check("null | coast:gold", trims(server), "the trims after the first one");
		// The better one has this trim already.
		check("OK done=true item=iron_chestplate uses=200 trim=coast:gold" + took, trim(ctx, mcp, "gold_ingot", true), "with the same trim for the other one");
		check("coast:gold | coast:gold", trims(server), "the trims after the second one");
		for (boolean apply : new boolean[]{false, true}) {
			check("ERR NOT_ALLOWED | the iron_chestplate you carry has this trim already | hint=use it as it is, or give another template or another material",
				trim(ctx, mcp, "gold_ingot", apply), "when both have the trim");
			expectCarried(ctx, server, COAST + " 7, gold_ingot 7, iron_chestplate 2, redstone 9", "after refusing the same trim");
		}
		check("OK done=false item=iron_chestplate uses=220 enchantments=protection:1 trim=coast:redstone uses_now=220 trim_now=coast:gold takes=" + COAST + ",redstone templates=7",
			trim(ctx, mcp, "redstone", false), "with another color");
		check("OK done=true item=iron_chestplate uses=220 enchantments=protection:1 trim=coast:redstone took=" + COAST + ",redstone", trim(ctx, mcp, "redstone", true), "with another color");
		check("coast:gold | coast:redstone", trims(server), "the trims after another color");
		expectCarried(ctx, server, COAST + " 6, gold_ingot 7, iron_chestplate 2, redstone 8", "after three trims");
		clear(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "smithing_table");
		carry(ctx, server, 0, List.of("diamond_sword", "netherite_ingot[custom_name=\"mine\"]", COAST, "gold_ingot"));
		server.runCommand("item replace entity @a armor.head with iron_helmet");
		server.runCommand("item replace entity @a weapon.offhand with diamond_axe");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		for (boolean apply : new boolean[]{false, true}) {
			for (String item : List.of("iron_helmet", "diamond_axe")) {
				check("ERR NO_ITEM | you carry no " + item + " in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first",
					call(ctx, mcp, item, COAST, "gold_ingot", apply), "with " + item + " outside the inventory");
			}
			check("ERR NO_ITEM | you carry no " + UPGRADE + " and no netherite_ingot that may be used up | hint=get what is missing first; only things that have no name are used up",
				upgrade(ctx, mcp, apply), "without a template and with a renamed ingot");
			expectCarried(ctx, server, COAST + " 1, diamond_sword 1, gold_ingot 1, netherite_ingot 1", "after saying what is missing");
		}
		server.runCommand("item replace entity @a armor.head with air");
		server.runCommand("item replace entity @a weapon.offhand with air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty());
		clear(ctx, server);
	}

	private static void saysWhatIsNoUse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "smithing_table");
		carry(ctx, server, 0, List.of("iron_sword", "iron_chestplate", "diamond_sword", UPGRADE, COAST, "gold_ingot", "dirt"));
		String all = COAST + " 1, diamond_sword 1, dirt 1, gold_ingot 1, iron_chestplate 1, iron_sword 1, " + UPGRADE + " 1";
		for (boolean apply : new boolean[]{false, true}) {
			check("ERR NOT_ALLOWED | a smithing table does not take iron_sword as item or dirt as material" + HOW, call(ctx, mcp, "iron_sword", UPGRADE, "dirt", apply), "with what fits nowhere");
			// Each of them fits its place, but not the others.
			check("ERR NOT_ALLOWED | a smithing table makes nothing new out of diamond_sword with " + COAST + " and gold_ingot" + HOW,
				call(ctx, mcp, "diamond_sword", COAST, "gold_ingot", apply), "with a trim for a sword");
			check("ERR NOT_ALLOWED | a smithing table makes nothing new out of iron_chestplate with " + UPGRADE + " and gold_ingot" + HOW,
				call(ctx, mcp, "iron_chestplate", UPGRADE, "gold_ingot", apply), "with an upgrade for iron");
			expectCarried(ctx, server, all, "after refusing what is no use");
		}
		clear(ctx, server);
	}

	private static void needsASmithingTable(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, SWORD);
		check("ERR CANNOT_REACH | there is no smithing_table at " + text(FLOOR) + ", but air | hint=name the position of a smithing_table, or place one with place_block",
			upgrade(ctx, mcp, false), "without a smithing table");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "smithing_table");
		JsonObject away = arguments("diamond_sword", UPGRADE, "netherite_ingot", false);
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK done=false ", mcp.call(ctx, "smith", away), "smith from afar");
		place(ctx, server, FLOOR, "smithing_table");
		check("ERR INVALID_ARGUMENT | there is no item netherite" + BlockScene.NO_SUCH_ITEM, call(ctx, mcp, "diamond_sword", UPGRADE, "netherite", false), "with a wrong material");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a smithing_table in spectator mode"
				+ " | hint=ask the user to change that, then call it again", upgrade(ctx, mcp, false), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		serverAllows = false;
		try {
			check("ERR NOT_CHANGED | the smithing_table did not open" + AGAIN, upgrade(ctx, mcp, true), "in a protected area");
		} finally {
			serverAllows = true;
		}
		expectSword(ctx, server, false, "after a server that does not open it");
		clear(ctx, server);
	}

	/** B works while the smithing table is open. Whenever that is, everything comes back. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		String reply = pause(ctx, server, mcp, false, ticks);
		String when = "when paused " + ticks + " ticks after the smithing table opened";
		check(PAUSED + RESUME, reply, when);
		expectSword(ctx, server, false, when);
		resume(ctx, server);
	}

	/** Whenever that is, nothing is lost, and the reply says so if the sword can be upgraded already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		String reply = pause(ctx, server, mcp, true, ticks);
		String when = "when paused " + ticks + " ticks after the smithing table opened to upgrade";
		boolean upgraded = server.computeOnServer(s -> count(player(s), "netherite_sword")) == 1;
		String maybe = PAUSED + MAYBE + RESUME;
		List<String> possible = upgraded ? List.of(maybe, PAUSED + "; before that it was done: netherite_sword uses=1931" + RESUME,
			"OK done=true item=netherite_sword uses=1931 took=" + UPGRADE + ",netherite_ingot") : List.of(PAUSED + RESUME, maybe);
		if (!possible.contains(reply)) throw new AssertionError("smith " + when + ": expected one of " + possible + " but was <" + reply + ">");
		expectSword(ctx, server, upgraded, when);
		resume(ctx, server);
	}

	private static String pause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean apply, int ticks) {
		place(ctx, server, FLOOR, "smithing_table");
		carry(ctx, server, 0, SWORD);
		var using = mcp.send("smith", arguments("diamond_sword", UPGRADE, "netherite_ingot", apply));
		ctx.waitForScreen(SmithingScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "smith", using);
		checkKeyboard(ctx, "when paused " + ticks + " ticks after the smithing table opened");
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		return reply;
	}

	private static void resume(ClientGameTestContext ctx, TestServerContext server) {
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server);
	}

	private static void saysThatItMayBeDoneRightAfterTaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "smithing_table");
		carry(ctx, server, 0, SWORD);
		var using = mcp.send("smith", arguments("diamond_sword", UPGRADE, "netherite_ingot", true));
		// The client closes the smithing table before it hears of the sword.
		while (!using.isDone() && server.computeOnServer(s -> count(player(s), "netherite_sword")) == 0) ctx.waitTick();
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String reply = mcp.await(ctx, "smith", using);
		String closed = "ERR NOT_CHANGED | the smithing_table was closed; the user did it, or it is out of reach or gone";
		List<String> possible = List.of(closed + MAYBE + AGAIN, closed + "; before that it was done: netherite_sword uses=1931" + AGAIN,
			"OK done=true item=netherite_sword uses=1931 took=" + UPGRADE + ",netherite_ingot");
		if (!possible.contains(reply)) throw new AssertionError("smith closed right after taking the sword: expected one of " + possible + " but was <" + reply + ">");
		ctx.waitTicks(2);
		expectSword(ctx, server, true, "when closed right after taking the sword");
		check("ERR NO_ITEM | you carry no diamond_sword in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first",
			upgrade(ctx, mcp, false), "after that");
		clear(ctx, server);
	}

	/** That {@link #SWORD} is as before, or was upgraded and has used up one of each. */
	private static void expectSword(ClientGameTestContext ctx, TestServerContext server, boolean upgraded, String when) {
		expectCarried(ctx, server, upgraded ? "netherite_ingot 1, netherite_sword 1, " + UPGRADE + " 1" : "diamond_sword 1, netherite_ingot 2, " + UPGRADE + " 2", when);
	}

	private static String enchantments(ItemStack stack) {
		return String.join(",", EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
			.map(entry -> entry.getKey().getRegisteredName().replace("minecraft:", "") + ":" + entry.getIntValue()).sorted().toList());
	}

	/** Those of the first two things in the inventory on the server. */
	private static String trims(TestServerContext server) {
		return server.computeOnServer(s -> trim(player(s).getInventory().getItem(0)) + " | " + trim(player(s).getInventory().getItem(1)));
	}

	private static String trim(ItemStack stack) {
		var trim = stack.get(DataComponents.TRIM);
		return trim == null ? null : (trim.pattern().getRegisteredName() + ":" + trim.material().getRegisteredName()).replace("minecraft:", "");
	}

	private static String upgrade(ClientGameTestContext ctx, McpTestClient mcp, boolean apply) {
		return call(ctx, mcp, "diamond_sword", UPGRADE, "netherite_ingot", apply);
	}

	private static String trim(ClientGameTestContext ctx, McpTestClient mcp, String material, boolean apply) {
		return call(ctx, mcp, "iron_chestplate", COAST, material, apply);
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, String item, String template, String material, boolean apply) {
		String reply = mcp.call(ctx, "smith", arguments(item, template, material, apply));
		// Until the server has closed the smithing table, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static JsonObject arguments(String item, String template, String material, boolean apply) {
		JsonObject o = target(FLOOR);
		o.addProperty("item", item);
		o.addProperty("template", template);
		o.addProperty("material", material);
		if (apply) o.addProperty("apply", true);
		return o;
	}

	private static void check(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("smith " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
