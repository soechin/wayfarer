package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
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
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** grindstone tells what comes out, takes enchantments off or joins two only when told to, and gives everything back whatever happens. */
public class GrindstoneGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call it again without apply to see what would come out";
	private static final String PAUSED = "ERR PAUSED | the user paused you while using the grindstone at " + text(FLOOR);
	private static final String RESUME = " | hint=call get_status until it no longer says paused=true, then go on";
	private static final String MAYBE = "; you took what came out, so it may be done already; it is not if grindstone without apply still says enchanted=1";
	private static final String SHARP_SWORD = "iron_sword[damage=50,enchantments={sharpness:2}]";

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
			takesEnchantmentsOff(ctx, server, mcp);
			makesABookOfAnEnchantedOne(ctx, server, mcp);
			joinsTwo(ctx, server, mcp);
			saysWhatItCannotDo(ctx, server, mcp);
			needsAGrindstone(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
			for (int ticks = 0; ticks <= 8; ticks++) saysWhatIsKnownWhenPaused(ctx, server, mcp, ticks);
			saysThatItMayBeDoneRightAfterTaking(ctx, server, mcp);
		}
	}

	private static void takesEnchantmentsOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "grindstone");
		// The renamed one stays, and so does the plain one, which has nothing to take off.
		carry(ctx, server, 0, List.of("iron_sword[damage=50,repair_cost=7,enchantments={sharpness:2,vanishing_curse:1}]", "iron_sword[damage=100]",
			"iron_sword[damage=200,custom_name=\"mine\",enchantments={sharpness:1}]"));
		server.runCommand("xp set @a 0 levels");
		server.runCommand("xp set @a 0 points");
		holdMouse(ctx, false);
		int before = server.computeOnServer(s -> player(s).totalExperience);
		// Vanilla: sharpness 2 costs at least 12 levels at an enchanting table (Enchantment.getMinCost).
		for (String when : List.of("for the first time", "for the second time")) {
			check("OK done=false item=iron_sword uses=200 enchantments=vanishing_curse:1 takes_off=sharpness:2 xp=6-11 enchanted=2",
				call(ctx, mcp, "minecraft:iron_sword", false, false), when);
			check("sharpness:2,vanishing_curse:1", enchantments(server), "looking " + when);
		}
		checkKeyboard(ctx, "after looking");
		checkNoScreen(ctx, false, "looking");
		check("OK done=true item=iron_sword uses=200 enchantments=vanishing_curse:1 took_off=sharpness:2 xp=6-11", call(ctx, mcp, "iron_sword", false, true), "with a sword");
		check("vanishing_curse:1", enchantments(server), "after taking them off");
		check(1, server.computeOnServer(s -> player(s).getMainHandItem().getOrDefault(DataComponents.REPAIR_COST, 0)), "the price for the next use of an anvil, with a curse");
		expectCarried(ctx, server, "iron_sword 3", "after taking enchantments off");
		checkKeyboard(ctx, "after taking enchantments off");
		checkNoScreen(ctx, false, "taking enchantments off");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ExperienceOrb.class, mc.player.getBoundingBox().inflate(5)).isEmpty());
		int got = server.computeOnServer(s -> player(s).totalExperience) - before;
		if (got < 6 || got > 11) throw new AssertionError("the player should get 6 to 11 experience, but got " + got);
		clear(ctx, server);
	}

	private static void makesABookOfAnEnchantedOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of("enchanted_book[stored_enchantments={sharpness:1,unbreaking:1}]", "book 3"));
		check("OK done=true item=book took_off=sharpness:1,unbreaking:1 xp=3-5", call(ctx, mcp, "enchanted_book", false, true), "with a book");
		expectCarried(ctx, server, "book 4", "after a book");
		clear(ctx, server);

		// The player would miss the first one more.
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of("enchanted_book[stored_enchantments={mending:1,unbreaking:3,sharpness:5}]", "enchanted_book[stored_enchantments={sharpness:3}]",
			"enchanted_book[stored_enchantments={sharpness:1}]"));
		check("OK done=true item=book took_off=sharpness:1 xp=1", call(ctx, mcp, "enchanted_book", false, true), "with several books");
		expectCarried(ctx, server, "book 1, enchanted_book 2", "after one of several books");
		clear(ctx, server);
	}

	private static void joinsTwo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of("iron_sword[damage=180]", "iron_sword[damage=190,repair_cost=50]", "iron_sword[damage=100]", SHARP_SWORD,
			"iron_sword[damage=200,custom_name=\"mine\"]"));
		// Vanilla adds 5 of 100 of all uses.
		check("OK done=false item=iron_sword uses=142 uses_now=70 takes=iron_sword n=1 carried=3", call(ctx, mcp, "iron_sword", true, false), "with two swords");
		expectCarried(ctx, server, "iron_sword 5", "after looking at two swords");
		check("OK done=true item=iron_sword uses=142 took=iron_sword n=1", call(ctx, mcp, "iron_sword", true, true), "with two swords");
		expectCarried(ctx, server, "iron_sword 4", "after joining two swords");
		check(142, server.computeOnServer(s -> {
			ItemStack sword = player(s).getMainHandItem();
			return sword.getMaxDamage() - sword.getDamageValue();
		}), "the uses of the sword in hand");
		check(0, server.computeOnServer(s -> player(s).getMainHandItem().getOrDefault(DataComponents.REPAIR_COST, 0)), "the price for the next use of an anvil");
		clear(ctx, server);
	}

	private static void saysWhatItCannotDo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of("iron_sword[enchantments={vanishing_curse:1}]", "iron_axe", "iron_axe", "dirt 3", "stone_pickaxe[damage=5]"));
		server.runCommand("item replace entity @a armor.head with iron_helmet[enchantments={protection:1}]");
		server.runCommand("item replace entity @a weapon.offhand with shield[enchantments={unbreaking:1}]");
		ctx.waitFor(mc -> !mc.player.getOffhandItem().isEmpty());
		String all = "dirt 3, iron_axe 2, iron_sword 1, stone_pickaxe 1";
		for (boolean apply : new boolean[]{false, true}) {
			for (String item : List.of("iron_helmet", "shield")) {
				check("ERR NO_ITEM | you carry no " + item + " in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first",
					call(ctx, mcp, item, false, apply), "with " + item + " outside the inventory");
			}
			String join = " | hint=use it as it is; to make one item out of two worn ones, call it with join=true";
			check("ERR NOT_ALLOWED | the iron_sword you carry has only curses, which a grindstone leaves" + join, call(ctx, mcp, "iron_sword", false, apply), "with a curse");
			check("ERR NOT_ALLOWED | the iron_axe you carry has no enchantments" + join, call(ctx, mcp, "iron_axe", false, apply), "with a plain axe");
			check("ERR NOT_ALLOWED | a grindstone would not make the iron_axe any better | hint=keep both, and join them when they are worn",
				call(ctx, mcp, "iron_axe", true, apply), "with two new axes");
			check("ERR NO_ITEM | you carry fewer than two stone_pickaxe without enchantments and without a name"
				+ " | hint=get another one that has neither; or, when you carry two, call anvil with item=stone_pickaxe and with=stone_pickaxe, "
				+ "which costs levels and keeps the enchantments", call(ctx, mcp, "stone_pickaxe", true, apply), "with one pickaxe");
			check("ERR NOT_ALLOWED | dirt does not wear out | hint=name a tool, a weapon or a piece of armor that you carry twice", call(ctx, mcp, "dirt", true, apply), "with dirt");
			expectCarried(ctx, server, all, "after refusing");
		}
		clear(ctx, server);
	}

	private static void needsAGrindstone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of(SHARP_SWORD));
		check("ERR CANNOT_REACH | there is no grindstone at " + text(FLOOR) + ", but air | hint=name the position of a grindstone, or place one with place_block",
			call(ctx, mcp, "iron_sword", false, false), "without a grindstone");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "grindstone");
		JsonObject away = arguments("iron_sword", false, false);
		away.addProperty("z", far.getZ());
		expectWalked(ctx, server, "OK done=false ", mcp.call(ctx, "grindstone", away), "grindstone from afar");
		place(ctx, server, FLOOR, "grindstone");
		check("ERR INVALID_ARGUMENT | there is no item sword" + BlockScene.NO_SUCH_ITEM, call(ctx, mcp, "sword", false, false), "with a wrong item");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a grindstone in spectator mode"
				+ " | hint=ask the user to change that, then call it again", call(ctx, mcp, "iron_sword", false, false),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		serverAllows = false;
		try {
			check("ERR NOT_CHANGED | the grindstone did not open" + AGAIN, call(ctx, mcp, "iron_sword", false, true), "in a protected area");
		} finally {
			serverAllows = true;
		}
		check("sharpness:2", enchantments(server), "after a server that does not open it");
		clear(ctx, server);
	}

	/** B works while the grindstone is open. Whenever that is, the sword comes back as it was. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		String reply = pause(ctx, server, mcp, false, ticks);
		String when = "when paused " + ticks + " ticks after the grindstone opened";
		check(PAUSED + RESUME, reply, when);
		expectCarried(ctx, server, "iron_sword 1", when);
		check("sharpness:2", enchantments(server), when);
		resume(ctx, server);
	}

	/** Whenever that is, the sword is not lost, and the reply says so if its enchantments can be gone already. */
	private static void saysWhatIsKnownWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		String reply = pause(ctx, server, mcp, true, ticks);
		String when = "when paused " + ticks + " ticks after the grindstone opened to take them off";
		expectCarried(ctx, server, "iron_sword 1", when);
		String maybe = PAUSED + MAYBE + RESUME;
		List<String> possible = enchantments(server).isEmpty() ? List.of(maybe, PAUSED + "; before that it was done: iron_sword uses=200" + RESUME,
			"OK done=true item=iron_sword uses=200 took_off=sharpness:2 xp=6-11") : List.of(PAUSED + RESUME, maybe);
		if (!possible.contains(reply)) throw new AssertionError("grindstone " + when + ": expected one of " + possible + " but was <" + reply + ">");
		resume(ctx, server);
	}

	private static String pause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean apply, int ticks) {
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of(SHARP_SWORD));
		var using = mcp.send("grindstone", arguments("iron_sword", false, apply));
		ctx.waitForScreen(GrindstoneScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "grindstone", using);
		checkKeyboard(ctx, "when paused " + ticks + " ticks after the grindstone opened");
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
		place(ctx, server, FLOOR, "grindstone");
		carry(ctx, server, 0, List.of(SHARP_SWORD));
		var using = mcp.send("grindstone", arguments("iron_sword", false, true));
		// The orbs are there first, and the client closes the grindstone before it hears of the sword.
		while (!using.isDone() && server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ExperienceOrb.class, player(s).getBoundingBox().inflate(5)).isEmpty())) {
			ctx.waitTick();
		}
		ctx.runOnClient(mc -> mc.player.closeContainer());
		String reply = mcp.await(ctx, "grindstone", using);
		String closed = "ERR NOT_CHANGED | the grindstone was closed; the user did it, or it is out of reach or gone";
		List<String> possible = List.of(closed + MAYBE + AGAIN, closed + "; before that it was done: iron_sword uses=200" + AGAIN,
			"OK done=true item=iron_sword uses=200 took_off=sharpness:2 xp=6-11");
		if (!possible.contains(reply)) throw new AssertionError("grindstone closed right after taking the sword: expected one of " + possible + " but was <" + reply + ">");
		ctx.waitTicks(2);
		expectCarried(ctx, server, "iron_sword 1", "when closed right after taking the sword");
		check("ERR NOT_ALLOWED | the iron_sword you carry has no enchantments | hint=use it as it is; to make one item out of two worn ones, call it with join=true",
			call(ctx, mcp, "iron_sword", false, false), "after that");
		clear(ctx, server);
	}

	/** What the sword in hand has on the server, in alphabetical order. */
	private static String enchantments(TestServerContext server) {
		return server.computeOnServer(s -> String.join(",", EnchantmentHelper.getEnchantmentsForCrafting(player(s).getMainHandItem()).entrySet().stream()
			.map(entry -> entry.getKey().getRegisteredName().replace("minecraft:", "") + ":" + entry.getIntValue()).sorted().toList()));
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, String item, boolean join, boolean apply) {
		String reply = mcp.call(ctx, "grindstone", arguments(item, join, apply));
		// Until the server has closed the grindstone, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		return reply;
	}

	private static JsonObject arguments(String item, boolean join, boolean apply) {
		JsonObject o = target(FLOOR);
		o.addProperty("item", item);
		if (join) o.addProperty("join", true);
		if (apply) o.addProperty("apply", true);
		return o;
	}

	private static void check(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("grindstone " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
