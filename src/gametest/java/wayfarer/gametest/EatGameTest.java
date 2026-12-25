package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import wayfarer.client.PauseControls;
import wayfarer.core.control.WaitLimits;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.checkNoScreen;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.holdMouse;
import static wayfarer.gametest.BlockScene.inTheInventory;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** eat uses up exactly one thing and clicks on nothing, refuses what is harmful, and when it is stopped nothing is eaten. */
public class EatGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call eat again";
	private static final String SOMETHING_ELSE = " | hint=eat or drink something else";
	/** Longer than eating one thing takes, which is 32 ticks for most and 40 for honey ({@code Consumables}). */
	private static final int ANOTHER_MEAL = 50;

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
			// On peaceful the player gets food points by themselves. The world is only for this test, so nothing is put back.
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty easy");
			eatsInFrontOfAChest(ctx, server, mcp);
			eatsOnlyWhenHungry(ctx, server, mcp);
			tellsWhatCameWithIt(ctx, server, mcp);
			drinks(ctx, server, mcp);
			refusesWhatIsHarmful(ctx, server, mcp);
			saysWhatCannotBeEaten(ctx, server, mcp);
			goesOnWithAMealOfThePlayer(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			aScreenDoesNotEndIt(ctx, server, mcp);
			saysWhenItIsNotEaten(ctx, server, mcp);
		}
	}

	private static void eatsInFrontOfAChest(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "chest");
		ctx.waitFor(mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(FRONT));
		// The bread lies outside the hotbar.
		carry(ctx, server, 0, List.of("dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "dirt", "bread 4"));
		holdMouse(ctx, false);
		food(ctx, server, 7);
		check("OK ate=bread food=12 left=3", awaitWithoutScreen(ctx, mcp, send(mcp, "bread")), "with a chest in front");
		check("OK ate=bread food=17 left=2", awaitWithoutScreen(ctx, mcp, send(mcp, "minecraft:bread")), "again at once");
		for (int i = 0; i < ANOTHER_MEAL; i++) {
			ctx.waitTick();
			checkNoScreen(ctx, false, "after eating");
		}
		expectCarried(ctx, server, "bread 2, dirt 9", "after eating twice");
		expectFood(ctx, server, 17, "after eating twice");
		checkKeyboard(ctx, "after eating");
		clear(ctx, server);
	}

	private static void eatsOnlyWhenHungry(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread", "golden_apple 2"));
		food(ctx, server, FoodConstants.MAX_FOOD);
		check("ERR NOT_ALLOWED | you are not hungry, and can eat bread only when you are | hint=go on, and eat when food in get_status is lower",
			eat(ctx, mcp, "bread"), "without being hungry");
		check("OK ate=golden_apple food=20 effects=absorption:120s,regeneration:5s left=1", eat(ctx, mcp, "golden_apple"), "a golden apple");
		expectCarried(ctx, server, "bread 1, golden_apple 1", "after a golden apple");
		clearEffects(ctx, server);
	}

	/** Whether it gives hunger is left to chance. */
	private static void tellsWhatCameWithIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("rotten_flesh"));
		food(ctx, server, 10);
		String reply = eat(ctx, mcp, "rotten_flesh");
		boolean hunger = ctx.computeOnClient(mc -> !mc.player.getActiveEffects().isEmpty());
		check("OK ate=rotten_flesh food=14" + (hunger ? " effects=hunger:30s" : "") + " left=0", reply, "rotten flesh");
		clearEffects(ctx, server);
	}

	private static void drinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("milk_bucket", "honey_bottle 2", "potion[potion_contents=fire_resistance]", "potion[potion_contents=swiftness]"));
		food(ctx, server, FoodConstants.MAX_FOOD);
		server.runCommand("effect give @a glowing 60");
		ctx.waitFor(mc -> !mc.player.getActiveEffects().isEmpty());
		check("OK ate=milk_bucket food=20 left=0 carry=bucket", eat(ctx, mcp, "milk_bucket"), "milk");
		if (ctx.computeOnClient(mc -> !mc.player.getActiveEffects().isEmpty())) throw new AssertionError("milk should end the effects");
		check("OK ate=honey_bottle food=20 left=1 carry=glass_bottle", eat(ctx, mcp, "honey_bottle"), "one of two bottles of honey");
		check("ERR INVALID_ARGUMENT | you carry several kinds of potion: potion[fire_resistance], potion[swiftness] | hint=give one of these as item",
			eat(ctx, mcp, "potion"), "with two kinds of potion");
		check("OK ate=potion[fire_resistance] food=20 effects=fire_resistance:180s left=0 carry=glass_bottle",
			eat(ctx, mcp, "potion[fire_resistance]"), "one of two kinds of potion");
		expectCarried(ctx, server, "bucket 1, glass_bottle 2, honey_bottle 1, potion 1", "after drinking");
		clearEffects(ctx, server);
	}

	private static void refusesWhatIsHarmful(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		Map<String, String> harmful = Map.of(
			"spider_eye", " can give you poison",
			"poisonous_potato", " can give you poison",
			"pufferfish", " can give you poison, nausea",
			"ominous_bottle", " can give you bad_omen",
			"suspicious_stew", " does not show which effect it has, and that can be poison",
			"chorus_fruit", " teleports you to a random place nearby, which can be a dangerous one");
		carry(ctx, server, 0, harmful.keySet().stream().toList());
		food(ctx, server, 10);
		harmful.forEach((item, why) -> check("ERR NOT_ALLOWED | " + item + why + SOMETHING_ELSE, eat(ctx, mcp, item), item));
		carry(ctx, server, 0, List.of("potion[potion_contents=harming]"));
		check("ERR NOT_ALLOWED | potion[harming] can give you instant_damage" + SOMETHING_ELSE, eat(ctx, mcp, "potion"), "a harmful potion");
		expectFood(ctx, server, 10, "after refusing");
	}

	private static void saysWhatCannotBeEaten(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("apple", "spider_eye", "stick"));
		food(ctx, server, 10);
		check("ERR NO_ITEM | you carry no bread; you carry to eat or drink: apple | hint=eat something you carry, or get it first",
			eat(ctx, mcp, "bread"), "without the item");
		check("ERR INVALID_ARGUMENT | stick is nothing to eat or drink from the hand; you carry to eat or drink: apple"
			+ " | hint=name something to eat or drink", eat(ctx, mcp, "stick"), "a stick");
		check("ERR INVALID_ARGUMENT | there is no item bred" + BlockScene.NO_SUCH_ITEM, eat(ctx, mcp, "bred"), "with a wrong item");
		// Armadillos eat spider eyes.
		UseDriver.check("ERR INVALID_ARGUMENT | use does not work with apple; of what you carry it works with: spider_eye | hint=call eat for it",
			UseDriver.use(ctx, mcp, "apple", FRONT), "with something to eat");

		gameMode(ctx, server, GameType.CREATIVE);
		check("ERR NOT_ALLOWED | in creative mode you do not get hungry, and nothing you eat is used up | hint=go on without eating",
			eat(ctx, mcp, "apple"), "in creative mode");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot eat in spectator mode | hint=ask the user to change that, then call it again", eat(ctx, mcp, "apple"), "in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** What the player ate before must not count for this meal. They let go of the key as soon as the tool holds it. */
	private static void goesOnWithAMealOfThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread 3"));
		food(ctx, server, 10);
		check("OK ate=bread food=15 left=2", eat(ctx, mcp, "bread"), "before the player eats");
		holdMouse(ctx, true);
		ctx.getInput().holdKey(options -> options.keyUse);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		var eating = send(mcp, "bread");
		ctx.waitTicks(2);
		ctx.getInput().releaseKey(options -> options.keyUse);
		check("OK ate=bread food=20 left=1", mcp.await(ctx, "eat", eating), "while the player is eating already");
		expectCarried(ctx, server, "bread 1", "after the meal that the player began");
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread 2"));
		food(ctx, server, 10);
		var eating = sendAndEat(ctx, server, mcp);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the player paused the AI while eating bread | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "eat", eating), "when paused");
		expectNothingEaten(ctx, server, "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();

		cancelBehindAScreen(ctx, server, mcp, sendAndEat(ctx, server, mcp), "when cancelled while a screen is open");
		eating = send(mcp, "bread");
		ctx.waitFor(mc -> mc.player.isUsingItem());
		cancelBehindAScreen(ctx, server, mcp, eating, "when cancelled at the first bite while a screen is open");
	}

	/** Vanilla does not look at the keys while a screen is open. */
	private static void cancelBehindAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp,
			CompletableFuture<HttpResponse<String>> eating, String when) {
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		mcp.cancelLast();
		ctx.waitTicks(2);
		eating.cancel(true);
		expectNothingEaten(ctx, server, when);
		ctx.setScreen(() -> null);
	}

	private static void aScreenDoesNotEndIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread 2"));
		food(ctx, server, 10);
		var eating = sendAndEat(ctx, server, mcp);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("OK ate=bread food=15 left=1", mcp.await(ctx, "eat", eating), "while the player opens a screen");
		check("OK ate=bread food=20 left=0", eat(ctx, mcp, "bread"), "behind a screen");
		ctx.setScreen(() -> null);
		carry(ctx, server, 0, inTheInventory("bread"));
		food(ctx, server, 10);
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_EATEN | the player has a screen open" + AGAIN, eat(ctx, mcp, "bread"), "with the bread in the inventory, which stays open");
		ctx.setScreen(() -> null);
	}

	private static void saysWhenItIsNotEaten(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread 2", "dirt"));
		food(ctx, server, 10);
		var eating = sendAndEat(ctx, server, mcp);
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
		check("ERR NOT_EATEN | the player stopped eating bread, such as by taking something else in hand" + AGAIN, mcp.await(ctx, "eat", eating),
			"when the player takes something else in hand");
		expectCarried(ctx, server, "bread 2, dirt 1", "when the player takes something else in hand");
		// The last one leaves the inventory, but nobody has eaten it.
		carry(ctx, server, 0, List.of("bread"));
		eating = sendAndEat(ctx, server, mcp);
		ctx.getInput().pressKey(options -> options.keySwapOffhand);
		check("ERR NOT_EATEN | the player stopped eating bread, such as by taking something else in hand" + AGAIN, mcp.await(ctx, "eat", eating),
			"when the player takes the last one in the off hand");
		server.runCommand("item replace entity @a weapon.offhand with air");
		carry(ctx, server, 0, List.of("bread 2", "dirt"));

		// Only the client believes that the player is hungry, so the server does not let them eat.
		food(ctx, server, FoodConstants.MAX_FOOD);
		ctx.runOnClient(mc -> mc.player.getFoodData().setFoodLevel(10));
		check("ERR NOT_EATEN | the server did not confirm eating bread; it may not allow it" + AGAIN, eat(ctx, mcp, "bread"), "when the server refuses");
		if (ctx.computeOnClient(mc -> mc.player.isUsingItem())) throw new AssertionError("eat should let go of the key when the server refuses");
		expectCarried(ctx, server, "bread 2, dirt 1", "when the server refuses");

		food(ctx, server, 10);
		server.runOnServer(_ -> SlowServer.refuseMeals(true));
		check("ERR NOT_EATEN | the server gave bread back; it may not allow eating bread" + AGAIN, eat(ctx, mcp, "bread"), "when the server refuses it at the end");
		server.runOnServer(_ -> SlowServer.refuseMeals(false));
		expectCarried(ctx, server, "bread 2, dirt 1", "when the server refuses it at the end");
		expectFood(ctx, server, 10, "when the server refuses it at the end");
	}

	/** Has the player eat bread, and waits until they are in the middle of it on the client and on the server. */
	private static CompletableFuture<HttpResponse<String>> sendAndEat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		var eating = send(mcp, "bread");
		ctx.waitFor(mc -> mc.player.isUsingItem());
		ctx.waitTicks(WaitLimits.SECOND / 2);
		if (!server.computeOnServer(s -> player(s).isUsingItem())) throw new AssertionError("the player should be eating on the server");
		return eating;
	}

	/**
	 * That the player has stopped eating the bread that {@link #sendAndEat} began, with 10 food points, and does not go on.
	 *
	 * <p>Vanilla ({@code LocalPlayer.onSyncedDataUpdated}): when the server tells only after the key was let go that the player had begun,
	 * they seem to eat again until it tells that they have stopped. If the key was still held behind a screen, the bread would get eaten.
	 */
	private static void expectNothingEaten(ClientGameTestContext ctx, TestServerContext server, String when) {
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		ctx.waitTicks(ANOTHER_MEAL);
		if (server.computeOnServer(s -> player(s).isUsingItem())) throw new AssertionError("eat " + when + ": the player should not eat on the server");
		expectCarried(ctx, server, "bread 2", when);
		expectFood(ctx, server, 10, when);
	}

	/** Gives the player exactly so many food points, and waits until the client knows it. */
	private static void food(ClientGameTestContext ctx, TestServerContext server, int points) {
		server.runOnServer(s -> {
			player(s).getFoodData().setFoodLevel(points);
			player(s).getFoodData().setSaturation(0);
		});
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == points);
	}

	private static void expectFood(ClientGameTestContext ctx, TestServerContext server, int points, String when) {
		int onServer = server.computeOnServer(s -> player(s).getFoodData().getFoodLevel());
		int onClient = ctx.computeOnClient(mc -> mc.player.getFoodData().getFoodLevel());
		if (onServer != points || onClient != points) {
			throw new AssertionError("eat " + when + ": expected " + points + " food points but was " + onServer + " on the server and " + onClient
				+ " on the client");
		}
	}

	private static void clearEffects(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getActiveEffects().isEmpty());
	}

	/** Waits for the answer, and checks in every tick that nothing has been opened. */
	private static String awaitWithoutScreen(ClientGameTestContext ctx, McpTestClient mcp, CompletableFuture<HttpResponse<String>> eating) {
		while (!eating.isDone()) {
			ctx.waitTick();
			checkNoScreen(ctx, false, "while eating");
		}
		return mcp.await(ctx, "eat", eating);
	}

	private static String eat(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		return mcp.await(ctx, "eat", send(mcp, item));
	}

	private static CompletableFuture<HttpResponse<String>> send(McpTestClient mcp, String item) {
		JsonObject o = new JsonObject();
		o.addProperty("item", item);
		return mcp.send("eat", o);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("eat " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
