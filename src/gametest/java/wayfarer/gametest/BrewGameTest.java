package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import wayfarer.client.PauseControls;
import wayfarer.client.world.Carried;
import wayfarer.core.brewing.Brews;
import wayfarer.core.brewing.Brews.Brew;
import wayfarer.core.brewing.Order;
import wayfarer.core.brewing.Stand;
import wayfarer.core.control.WaitLimits;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
import static wayfarer.gametest.BlockScene.placeAsGenerated;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** brew takes out of a brewing stand what is done and puts in what the AI names, all or nothing, and nothing is lost whatever happens. */
public class BrewGameTest implements FabricClientGameTest {
	private static final String AGAIN = " | hint=call brew with only the position to see what is in the brewing_stand";
	private static final String WATER = "potion[potion_contents=water]";
	private static final String AWKWARD = "potion[potion_contents=awkward]";
	private static final String BREWS_WATER = "brewing=potion[water]:3 ingredient=nether_wart:1 makes=potion[awkward]:3 fuel=19";
	/** With a blaze powder that was put in as well. */
	private static final String FUELS_AND_BREWS_WATER = "fuel_added=blaze_powder:1 " + BREWS_WATER;
	private static final String AT = " pos=" + text(FLOOR) + " ";
	private static final String DONE = "brew_done" + AT + "made=potion[awkward]:3";
	private static final String STOPPED = "brew_stopped" + AT + "brewing=potion[water]:3 ingredient=nether_wart reason=";
	/** Vanilla: how many game ticks a brew takes. */
	private static final int BREW = BrewingStandBlockEntity.BREWING_TIME_SECONDS * WaitLimits.SECOND;
	/** Enough for one brew of three bottles, and some more. */
	private static final List<String> THREE = List.of(WATER, WATER, WATER, "nether_wart 2", "blaze_powder 2");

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
			knowsWhatEverythingMakes(server);
			areListedAround(ctx, server, mcp);
			brewsWhatIsJustFilled(ctx, server, mcp);
			brewsTwiceInARow(ctx, server, mcp);
			tellsWhenItIsDone(ctx, server, mcp);
			tellsItFromAfar(ctx, server, mcp);
			takesOutWhateverIsInIt(ctx, server, mcp);
			usesTheRightBottles(ctx, server, mcp);
			movesNothingWithoutEverything(ctx, server, mcp);
			saysWhatItCannotBrew(ctx, server, mcp);
			needsABrewingStandInSight(ctx, server, mcp);
			saysWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			waitsForASlowServer(ctx, server, mcp);
			for (int ticks = 0; ticks <= 5; ticks++) losesNothingWhenPaused(ctx, server, mcp, ticks);
		}
	}

	/** The server does not send what an ingredient makes, nor for how many brews a fuel is enough, so the client has it from vanilla in a table. */
	private static void knowsWhatEverythingMakes(TestServerContext server) {
		Set<Brew> onServer = server.computeOnServer(s -> {
			RecipePropertySet ingredients = s.getRecipeManager().propertySet(RecipePropertySet.BREWING_REAGENTS);
			List<ItemStack> bottles = Stream.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.GLASS_BOTTLE).flatMap(item ->
				BuiltInRegistries.POTION.listElements().map(kind -> PotionContents.createItemStack(item, kind))).toList();
			return BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(ingredients::test).flatMap(ingredient -> bottles.stream().flatMap(bottle -> {
				BrewingInput input = new BrewingInput(bottle, ingredient);
				return s.getRecipeManager().getRecipeFor(RecipeType.BREWING, input, s.overworld()).stream()
					.map(recipe -> new Brew(Carried.id(ingredient.getItem()), Carried.name(bottle), Carried.name(recipe.value().assemble(input))));
			})).collect(Collectors.toSet());
		});
		if (onServer.isEmpty() || !onServer.equals(Set.copyOf(Brews.ALL))) {
			throw new AssertionError("everything should become the same as on the server: <" + onServer + "> but was <" + Brews.ALL + ">");
		}
		List<String> fuels = BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).has(DataComponents.BREWING_FUEL)).map(Carried::id).toList();
		if (!fuels.equals(List.of(Order.FUEL))) throw new AssertionError("only " + Order.FUEL + " should be a fuel but these are: " + fuels);
	}

	/** The AI has to find a brewing stand, and what to begin with, before it can brew. */
	private static void areListedAround(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		placeAsGenerated(ctx, server, FLOOR.east(2), "nether_wart");
		String around = mcp.call(ctx, "get_surroundings");
		for (String line : List.of("brewing_stand pos=" + text(FLOOR), "nether_wart pos=" + text(FLOOR.east(2)))) {
			if (!around.contains("\n- " + line + " ")) throw new AssertionError("get_surroundings: expected <" + line + "> in <" + around + ">");
		}
		clear(ctx, server);
	}

	/** What use makes of a glass bottle is what this tool calls a bottle of water. */
	private static void brewsWhatIsJustFilled(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos hole = FLOOR.below().east();
		place(ctx, server, FLOOR, "brewing_stand");
		place(ctx, server, hole, "water");
		carry(ctx, server, 0, List.of("glass_bottle 3", "nether_wart 1", "blaze_powder 1"));
		JsonObject fill = target(hole);
		fill.addProperty("item", "glass_bottle");
		fill.addProperty("count", 3);
		check("OK used=glass_bottle n=3 pos=" + text(hole) + " now=water carry=potion left=0", mcp.call(ctx, "use", fill), "after filling bottles");
		check("OK " + FUELS_AND_BREWS_WATER, brew(ctx, mcp, "nether_wart", "potion[water]"), "with bottles that are just filled");
		place(ctx, server, hole, "stone");
		clear(ctx, server);
	}

	private static void brewsTwiceInARow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, List.of(WATER, WATER, WATER, WATER, "nether_wart 2", "magma_cream 1", "blaze_powder 2"));
		holdMouse(ctx, false);
		check("OK " + FUELS_AND_BREWS_WATER, brew(ctx, mcp, "minecraft:nether_wart", "minecraft:potion[water]"), "with bottles of water");
		expectCarried(ctx, server, "blaze_powder 1, magma_cream 1, nether_wart 1, potion 1", "after putting in water");
		checkKeyboard(ctx, "after using a brewing stand");
		checkNoScreen(ctx, false, "using a brewing stand");

		check("OK " + BREWS_WATER, brew(ctx, mcp, null, null), "while it brews");
		check("ERR NOT_ALLOWED | the brewing_stand is still brewing potion[awkward]:3 | hint=use another brewing_stand,"
			+ " or call brew again when a reply has ended with brew_done",
			brew(ctx, mcp, "nether_wart", "potion[water]"), "with more while it brews");
		waitUntilDone(ctx, server);
		check("OK took=potion[awkward]:3 brewing=potion[awkward]:3 ingredient=magma_cream:1 makes=potion[fire_resistance]:3 fuel=18",
			brew(ctx, mcp, "magma_cream", "potion[awkward]"), "with what it has just brewed");
		waitUntilDone(ctx, server);
		check("OK took=potion[fire_resistance]:3 brewing=none fuel=18", brew(ctx, mcp, null, null), "when it is done");
		expectCarried(ctx, server, "blaze_powder 1, nether_wart 1, potion 4", "after taking out what is done");
		expectPotions(server, "potion[fire_resistance]:3,potion[water]:1", "after taking out what is done");
		check("OK brewing=none fuel=18", brew(ctx, mcp, null, null), "when it is empty");
		clear(ctx, server);
	}

	private static void tellsWhenItIsDone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		brewWater(ctx, server, mcp);
		check(DONE, awaitEvent(ctx, mcp), "at the end");
		expectInStand(ctx, server, "potion[awkward], potion[awkward], potion[awkward], -, -", "at the end");
		check("OK took=potion[awkward]:3 brewing=none fuel=19", brew(ctx, mcp, null, null), "after the event");
		clear(ctx, server);

		brewWater(ctx, server, mcp);
		putIntoStand(server, 3, "air");
		check(STOPPED + "taken", awaitEvent(ctx, mcp), "when someone takes out the nether wart");
		clear(ctx, server);
		brewWater(ctx, server, mcp);
		place(ctx, server, FLOOR, "air");
		check(STOPPED + "gone", awaitEvent(ctx, mcp), "when it is gone");
	}

	private static void tellsItFromAfar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		brewWater(ctx, server, mcp);
		gameMode(ctx, server, GameType.SPECTATOR);
		server.runCommand("tp @a 1000 " + FEET + " 0");
		ctx.waitFor(mc -> mc.player.getBlockX() == 1000);
		ctx.waitTicks(2 * BREW);
		expectNoEvent(ctx, mcp, "while the player is too far away for it to go on");
		// Above it, where it goes on but the player does not hear it.
		server.runCommand("tp @a 0 " + (FEET + 80) + " 0");
		ctx.waitFor(mc -> mc.player.getBlockX() == 0);
		check(DONE, awaitEvent(ctx, mcp), "where the player does not hear it");
		gameMode(ctx, server, GameType.SURVIVAL);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		check("OK took=potion[awkward]:3 brewing=none fuel=19", brew(ctx, mcp, null, null), "after coming back");
		clear(ctx, server);
	}

	/** Puts down a brewing stand and brews with three bottles of water. */
	private static void brewWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, THREE);
		check("OK " + FUELS_AND_BREWS_WATER, brew(ctx, mcp, "nether_wart", "potion[water]"), "with a new brewing stand");
	}

	private static void takesOutWhateverIsInIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		// Without fuel it does not brew.
		putIntoStand(server, 0, WATER);
		putIntoStand(server, 2, AWKWARD);
		putIntoStand(server, 3, "spider_eye 4");
		carry(ctx, server, 0, List.of());
		check("OK took=potion[awkward]:1,potion[water]:1,spider_eye:4 brewing=none fuel=0", brew(ctx, mcp, null, null), "with a brewing stand without fuel");
		expectCarried(ctx, server, "potion 2, spider_eye 4", "after taking out everything");
		expectInStand(ctx, server, "-, -, -, -, -", "after taking out everything");

		// Vanilla uses up the first one at once.
		putIntoStand(server, 4, "blaze_powder 2");
		ctx.waitTicks(2);
		check("OK brewing=none fuel=" + 2 * Stand.USES, brew(ctx, mcp, null, null), "with two blaze powder in it");
		putIntoStand(server, 3, "sugar 1");
		check("OK took=sugar:1 brewing=potion[awkward]:1 ingredient=spider_eye:1 makes=potion[poison]:1 fuel=39",
			brew(ctx, mcp, "spider_eye", "potion[awkward]"), "with something else to brew with in it");
		expectCarried(ctx, server, "potion 1, spider_eye 3, sugar 1", "after changing what to brew with");
		takeAway(ctx, server, mcp);
	}

	private static void usesTheRightBottles(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, List.of("potion[potion_contents=healing,custom_name=\"mine\"]", "potion[potion_contents=healing]", "potion[potion_contents=mundane]",
			"splash_potion[potion_contents=healing]", "gunpowder 1", "blaze_powder[custom_name=\"mine\"]", "blaze_powder 1"));
		check("ERR INVALID_ARGUMENT | gunpowder changes several kinds of potion: you carry potion[healing]:1,potion[mundane]:1"
			+ " | hint=give one of these as bottles", brew(ctx, mcp, "gunpowder", "potion"), "with two kinds of potions");
		check("OK fuel_added=blaze_powder:1 brewing=potion[healing]:1 ingredient=gunpowder:1 makes=splash_potion[healing]:1 fuel=19",
			brew(ctx, mcp, "gunpowder", "potion[healing]"), "with a renamed potion");
		expectCarried(ctx, server, "blaze_powder 1, potion 2, splash_potion 1", "with a renamed potion");
		boolean kept = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(0).has(DataComponents.CUSTOM_NAME)
			&& mc.player.getInventory().getItem(5).has(DataComponents.CUSTOM_NAME));
		if (!kept) throw new AssertionError("brew should not take what is renamed");
		takeAway(ctx, server, mcp);

		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, List.of(AWKWARD, "blaze_powder 2"));
		check("OK fuel_added=blaze_powder:1 brewing=potion[awkward]:1 ingredient=blaze_powder:1 makes=potion[strength]:1 fuel=19",
			brew(ctx, mcp, "blaze_powder", "potion"), "with blaze powder to brew with");
		expectCarried(ctx, server, "", "with blaze powder to brew with");
		takeAway(ctx, server, mcp);
	}

	private static void movesNothingWithoutEverything(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		putIntoStand(server, 1, AWKWARD);
		String others = " | hint=name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water";
		String fuel = " | hint=craft blaze_powder out of a blaze_rod";
		carry(ctx, server, 0, List.of(WATER, "nether_wart 1", "blaze_powder 1"));
		check("ERR NO_ITEM | you carry no potion[healing]; you carry potion[water]:1; the brewing_stand still holds potion[awkward]:1" + others,
			brew(ctx, mcp, "gunpowder", "potion[healing]"), "without the bottles");
		check("ERR NO_ITEM | you carry no sugar | hint=get some first", brew(ctx, mcp, "sugar", "potion[water]"), "without the ingredient");
		check("ERR NO_ITEM | the brewing_stand has no fuel, and you carry no blaze_powder besides the one to brew with" + fuel,
			brew(ctx, mcp, "blaze_powder", "potion[awkward]"), "with one blaze powder");
		expectCarried(ctx, server, "blaze_powder 1, nether_wart 1, potion 1", "after refusing for want of something");
		carry(ctx, server, 0, List.of(WATER, "nether_wart 1"));
		check("ERR NO_ITEM | the brewing_stand has no fuel, and you carry no blaze_powder" + fuel, brew(ctx, mcp, "nether_wart", "potion[water]"), "without fuel");
		carry(ctx, server, 0, Collections.nCopies(Inventory.INVENTORY_SIZE, "stone_pickaxe"));
		check("ERR NOT_BREWED | there is no room for potion[awkward] in the inventory | hint=make room with drop, then call it again", brew(ctx, mcp, null, null),
			"without room");
		expectInStand(ctx, server, "-, potion[awkward], -, -, -", "after refusing everything");
		clear(ctx, server);
	}

	private static void saysWhatItCannotBrew(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, THREE);
		String choose = " | hint=name bottles that it changes, or another ingredient";
		check("ERR NO_RECIPE | golden_carrot does not change potion[water]; it changes potion[awkward]" + choose, brew(ctx, mcp, "golden_carrot", "potion[water]"),
			"with bottles that do not change");
		check("ERR NO_RECIPE | nether_wart does not change glass_bottle; it changes potion[water]" + choose, brew(ctx, mcp, "nether_wart", "glass_bottle"),
			"with empty bottles");
		check("ERR NO_RECIPE | nothing is brewed with dirt | hint=name another ingredient, such as nether_wart, which makes potion[awkward] of potion[water]",
			brew(ctx, mcp, "dirt", "potion[water]"), "with dirt");
		check("ERR INVALID_ARGUMENT | there is no item warts" + BlockScene.NO_SUCH_ITEM, brew(ctx, mcp, "warts", "potion[water]"), "with a wrong ingredient");
		check("ERR INVALID_ARGUMENT | there is no item bottle[water]" + BlockScene.NO_SUCH_ITEM, brew(ctx, mcp, "nether_wart", "bottle[water]"),
			"with wrong bottles");
		String both = "ERR INVALID_ARGUMENT | ingredient and bottles need each other | hint=give both, or leave out both to take out what is done";
		check(both, brew(ctx, mcp, "nether_wart", null), "without bottles");
		check(both, brew(ctx, mcp, null, "potion[water]"), "without an ingredient");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use a brewing_stand in spectator mode | hint=ask the user to change that, then call it again", brew(ctx, mcp, null, null),
			"in spectator mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		expectAllThere(ctx, server, false, "after refusing what cannot be brewed");
		clear(ctx, server);
	}

	private static void needsABrewingStandInSight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no brewing_stand at " + text(FLOOR) + ", but air | hint=name the position of a brewing_stand, or place one with place_block",
			brew(ctx, mcp, null, null), "without a brewing stand");
		BlockPos far = FLOOR.south(3);
		place(ctx, server, far, "brewing_stand");
		check("ERR CANNOT_REACH | " + text(far) + " is too far away; you reach 4.5 blocks from your eyes | hint=go closer with goto, then call it again",
			mcp.call(ctx, "brew", target(far)), "too far from a brewing stand");
		place(ctx, server, FLOOR, "brewing_stand");
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 2) + " 1 glass");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 1)).is(Blocks.GLASS));
		check("ERR CANNOT_REACH | glass at " + text(FLOOR.north().above()) + " is in front of " + text(FLOOR)
			+ " | hint=break that first with break_block, or go with goto to where you can see the block", brew(ctx, mcp, null, null), "behind a wall");
		clear(ctx, server);
	}

	private static void saysWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, THREE);
		serverAllows = false;
		try {
			check("ERR NOT_BREWED | the brewing_stand did not open" + AGAIN, brew(ctx, mcp, null, null), "in a protected area");
		} finally {
			serverAllows = true;
		}
		String back = "ERR NOT_BREWED | the server put the items back; it may not allow using this brewing_stand" + AGAIN;
		server.runOnServer(_ -> SlowServer.refuseAll());
		String refused = brew(ctx, mcp, "nether_wart", "potion[water]");
		server.runOnServer(_ -> SlowServer.goOn());
		check(back, refused, "when the server puts it back");
		expectAllThere(ctx, server, false, "when the server puts it back");

		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		String silent = brew(ctx, mcp, "nether_wart", "potion[water]");
		// Vanilla ignores clicks into a menu that is closed. Before that they would still count, and unlike an anvil it keeps what is in it.
		while (server.computeOnServer(s -> player(s).hasContainerOpen())) ctx.waitTick();
		server.runOnServer(_ -> SlowServer.goOn());
		check("ERR NOT_BREWED | the brewing_stand did not begin to brew; before that you put in potion[water]:3,nether_wart:1 and blaze_powder:1 as fuel, "
			+ "which the server has not confirmed" + AGAIN, silent, "when the server is silent");
		expectAllThere(ctx, server, false, "when the server is silent");

		putIntoStand(server, 1, AWKWARD);
		server.runOnServer(_ -> SlowServer.refuseAll());
		String kept = brew(ctx, mcp, null, null);
		server.runOnServer(_ -> SlowServer.goOn());
		check(back, kept, "when the server does not give it out");
		expectInStand(ctx, server, "-, potion[awkward], -, -, -", "when the server does not give it out");
		takeAway(ctx, server, mcp);
	}

	private static void waitsForASlowServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, THREE);
		server.runOnServer(_ -> SlowServer.holdFrom(_ -> true));
		var brewing = mcp.send("brew", arguments("nether_wart", "potion[water]"));
		while (!server.computeOnServer(_ -> SlowServer.holds())) ctx.waitTick();
		// Half a second.
		ctx.waitTicks(10);
		boolean early = brewing.isDone();
		server.runOnServer(_ -> SlowServer.goOn());
		String reply = mcp.await(ctx, "brew", brewing);
		if (early) throw new AssertionError("brew should not have answered before the server, but did with <" + reply + ">");
		check("OK " + FUELS_AND_BREWS_WATER, reply, "with a slow server");
		expectAllThere(ctx, server, true, "with a slow server");
		takeAway(ctx, server, mcp);
	}

	/** B works while the brewing stand is open. Whenever that is, everything is either still there or put in, and the reply says so. */
	private static void losesNothingWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int ticks) {
		place(ctx, server, FLOOR, "brewing_stand");
		carry(ctx, server, 0, THREE);
		var brewing = mcp.send("brew", arguments("nether_wart", "potion[water]"));
		ctx.waitForScreen(BrewingStandScreen.class);
		ctx.waitTicks(ticks);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "brew", brewing);
		String when = "when paused " + ticks + " ticks after the brewing stand opened";
		checkKeyboard(ctx, when);
		ctx.waitFor(mc -> mc.gui.screen() == null);
		ctx.waitTicks(2);
		boolean moved = server.computeOnServer(s -> !stand(s.overworld().getBlockEntity(FLOOR)).getItem(0).isEmpty());
		String paused = "ERR PAUSED | the player paused the AI while using the brewing_stand at " + text(FLOOR)
			+ (moved ? "; before that you put in potion[water]:3,nether_wart:1 and blaze_powder:1 as fuel, which the server has not confirmed" : "")
			+ " | hint=call get_status until it no longer says paused=true, then go on";
		if (!(moved && reply.equals("OK " + FUELS_AND_BREWS_WATER))) check(paused, reply, when);
		expectAllThere(ctx, server, moved, when);
		// Otherwise the pause came after the end.
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		if (moved) {
			// Only so that it does not take so long.
			server.runCommand("data merge block " + text(FLOOR).replace(',', ' ') + " {BrewTime:1s}");
			check(DONE, awaitEvent(ctx, mcp), when + ", at the end");
		}
		clear(ctx, server);
	}

	/** That what the player carried is all still there, or as much as it takes is in the brewing stand. */
	private static void expectAllThere(ClientGameTestContext ctx, TestServerContext server, boolean moved, String when) {
		expectCarried(ctx, server, moved ? "blaze_powder 1, nether_wart 1" : "blaze_powder 2, nether_wart 2, potion 3", when);
		expectInStand(ctx, server, moved ? "potion[water], potion[water], potion[water], nether_wart, -" : "-, -, -, -, -", when);
	}

	/** Takes away the brewing stand, and has the AI told that, so that no later reply does. */
	private static void takeAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		clear(ctx, server);
		// It counts as gone after a second.
		ctx.waitTicks(2 * WaitLimits.SECOND);
		mcp.call(ctx, "get_status");
	}

	/** What the next events are, which come with the reply of any tool. */
	private static String awaitEvent(ClientGameTestContext ctx, McpTestClient mcp) {
		for (int i = 0; i < 2 * BREW; i++) {
			String reply = mcp.call(ctx, "get_status");
			if (reply.contains("\nevents\n- ")) return reply.substring(reply.indexOf("\nevents\n- ") + "\nevents\n- ".length());
		}
		throw new AssertionError("brew: there should be an event");
	}

	private static void expectNoEvent(ClientGameTestContext ctx, McpTestClient mcp, String when) {
		String reply = mcp.call(ctx, "get_status");
		if (reply.contains("\nevents")) throw new AssertionError("brew " + when + ": there should be no event but was <" + reply + ">");
	}

	/** Waits as long as a brew takes, from the server's side. */
	private static void waitUntilDone(ClientGameTestContext ctx, TestServerContext server) {
		ctx.waitTicks(BREW);
		while (server.computeOnServer(s -> !stand(s.overworld().getBlockEntity(FLOOR)).getItem(3).isEmpty())) ctx.waitTick();
	}

	/** @param slot 0 to 2 for the bottles, 3 for what to brew with, 4 for the fuel */
	private static void putIntoStand(TestServerContext server, int slot, String item) {
		server.runCommand("item replace block " + text(FLOOR).replace(',', ' ') + " container." + slot + " with " + item);
	}

	private static BrewingStandBlockEntity stand(Object entity) {
		return (BrewingStandBlockEntity) entity;
	}

	private static void expectInStand(ClientGameTestContext ctx, TestServerContext server, String expected, String when) {
		// Until the server has closed the brewing stand, it sends what changes in the inventory to a screen that the client no longer has.
		ctx.waitTicks(2);
		String found = server.computeOnServer(s -> {
			BrewingStandBlockEntity stand = stand(s.overworld().getBlockEntity(FLOOR));
			return IntStream.range(0, stand.getContainerSize()).mapToObj(stand::getItem).map(stack -> stack.isEmpty() ? "-" : Carried.name(stack))
				.collect(Collectors.joining(", "));
		});
		check(expected, found, when + ", what is in the brewing stand");
	}

	/** That these potions are in the inventory on the server, by their names. */
	private static void expectPotions(TestServerContext server, String expected, String when) {
		List<String> names = new ArrayList<>(server.computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().stream()
			.filter(stack -> stack.is(Items.POTION)).map(Carried::name).toList()));
		check(expected, Stand.counted(names), when + ", the potions of the player");
	}

	private static String brew(ClientGameTestContext ctx, McpTestClient mcp, String ingredient, String bottles) {
		return mcp.call(ctx, "brew", arguments(ingredient, bottles));
	}

	private static JsonObject arguments(String ingredient, String bottles) {
		JsonObject o = target(FLOOR);
		if (ingredient != null) o.addProperty("ingredient", ingredient);
		if (bottles != null) o.addProperty("bottles", bottles);
		return o;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("brew " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
