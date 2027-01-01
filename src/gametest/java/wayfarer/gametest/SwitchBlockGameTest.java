package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import net.minecraft.world.level.block.state.properties.Property;
import wayfarer.client.PauseControls;
import wayfarer.client.world.BlockChanges;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.BREAK_IT;
import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.FRONT_TEXT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** switch_block brings doors, levers and buttons into the state that the AI wants, uses nothing that is in hand, and says why it cannot. */
public class SwitchBlockGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final BlockPos UNDERFOOT = new BlockPos(0, Y, 0);
	private static final List<String> CARRIED = List.of("cobblestone 2", "iron_axe");
	private static final String THROUGH_IRON = " does not open or close by hand | hint=call goto to walk through a door that has a pressure plate of wood or"
		+ " stone right in front of it; otherwise switch the lever beside it with switch_block, or place one there with place_block first";
	private static final String AGAIN = " | hint=call switch_block again and give state, so that it stays when it has changed already";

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
			carry(ctx, server, 0, CARRIED);
			opensAndCloses(ctx, server, mcp);
			opensTheWayForGoto(ctx, server, mcp);
			switchesLeversAndButtons(ctx, server, mcp);
			setsRepeatersAndTheLike(ctx, server, mcp);
			tellsHowFarARepeaterHasGot(ctx, server, mcp);
			anIronDoorNeedsASignal(ctx, server, mcp);
			saysWhyItCannotBeSwitched(ctx, server, mcp);
			doesNotDropThePlayer(ctx, server, mcp);
			picksUpWhatComesOff(ctx, server, mcp);
			letsNothingFallOnThePlayer(ctx, server, mcp);
			waitsWhileSomethingIsInTheWay(ctx, server, mcp);
			clicksPastWhoIsInTheGate(ctx, server, mcp);
			saysWhenTheServerUndoesIt(ctx, server, mcp);
			aPauseEndsIt(ctx, server, mcp);
		}
	}

	private static void opensAndCloses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeDoor(ctx, server, FLOOR, "oak_door", "");
		check("OK block=oak_door pos=" + FLOOR_TEXT + " state=open", call(ctx, mcp, FLOOR, "open"), "on the lower half of a door");
		expect(server, FLOOR, BlockStateProperties.OPEN, true, "the lower half");
		expect(server, FRONT, BlockStateProperties.OPEN, true, "the upper half");
		check("OK block=oak_door pos=" + FRONT_TEXT + " state=open changed=false", call(ctx, mcp, FRONT, "open"), "on an open door");
		expect(server, FRONT, BlockStateProperties.OPEN, true, "a door that was open already");
		check("OK block=oak_door pos=" + FRONT_TEXT + " state=closed", call(ctx, mcp, FRONT, "closed"), "on the upper half of an open door");
		expect(server, FLOOR, BlockStateProperties.OPEN, false, "a door that was closed");
		clear(ctx, server);
		for (String block : List.of("oak_trapdoor", "oak_fence_gate")) {
			place(ctx, server, FRONT, block);
			check("OK block=" + block + " pos=" + FRONT_TEXT + " state=open", call(ctx, mcp, FRONT, "open"), "on " + block);
			expect(server, FRONT, BlockStateProperties.OPEN, true, block);
			check("OK block=" + block + " pos=" + FRONT_TEXT + " state=closed", call(ctx, mcp, FRONT, "closed"), "on an open " + block);
			expect(server, FRONT, BlockStateProperties.OPEN, false, block);
		}
		expectCarried(ctx, server, "cobblestone 2, iron_axe 1", "after opening with a block in hand");
		clear(ctx, server);
		// An axe takes the rust off a copper block, but not when a click opens it.
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
		placeDoor(ctx, server, FLOOR, "exposed_copper_door", "");
		check("OK block=exposed_copper_door pos=" + FLOOR_TEXT + " state=open", call(ctx, mcp, FLOOR, "open"), "with an axe in hand");
		expectOnServer(server, FLOOR, "exposed_copper_door", "after opening it with an axe in hand");
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
		clear(ctx, server);
	}

	/** A wall across the whole floor, with a gate and then a door in it. */
	private static void opensTheWayForGoto(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + 2) + " 2 stone");
		place(ctx, server, FRONT, "air");
		place(ctx, server, FLOOR, "oak_fence_gate");
		check("OK block=oak_fence_gate pos=" + FLOOR_TEXT + " state=open", call(ctx, mcp, FLOOR, "open"), "on a gate in a wall");
		BlockPos beyond = FLOOR.south(2);
		GotoDriver.checkStart("OK pos=" + text(beyond), mcp.call(ctx, "goto", BlockScene.target(beyond)), "through a gate that was opened");
		placeDoor(ctx, server, FLOOR, "oak_door", "");
		check("OK block=oak_door pos=" + FLOOR_TEXT + " state=open", call(ctx, mcp, FLOOR, "open"), "on a door in a wall");
		GotoDriver.check("OK pos=" + text(UNDERFOOT.above()), mcp.call(ctx, "goto", BlockScene.target(UNDERFOOT.above())), "back through a door that was opened");
		clear(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static void switchesLeversAndButtons(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String lever = "OK block=lever pos=" + FLOOR_TEXT + " state=";
		place(ctx, server, FLOOR, "lever[face=floor]");
		check(lever + "on", call(ctx, mcp, FLOOR, null), "on a lever");
		expect(server, FLOOR, BlockStateProperties.POWERED, true, "the lever");
		check(lever + "on changed=false", call(ctx, mcp, FLOOR, "on"), "on a lever that is on");
		check(lever + "off", call(ctx, mcp, FLOOR, null), "on a lever once more");
		expect(server, FLOOR, BlockStateProperties.POWERED, false, "the lever");

		String button = "OK block=stone_button pos=" + FLOOR_TEXT + " state=on";
		BlockPos bulb = FLOOR.east();
		// It changes each time a signal comes, and stays so when the button goes off.
		place(ctx, server, bulb, "copper_bulb");
		place(ctx, server, FLOOR, "stone_button[face=floor]");
		check(button, call(ctx, mcp, FLOOR, null), "on a button");
		expect(server, bulb, BlockStateProperties.LIT, true, "the lamp beside the button");
		ctx.waitFor(mc -> !mc.level.getBlockState(FLOOR).getValue(BlockStateProperties.POWERED));
		// Set by a command, it does not go off.
		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "stone_button[face=floor,powered=true]");
		check(button + " changed=false", call(ctx, mcp, FLOOR, "on"), "on a button that is on");
		clear(ctx, server);
	}

	private static void setsRepeatersAndTheLike(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String repeater = "OK block=repeater pos=" + FLOOR_TEXT + " state=";
		place(ctx, server, FLOOR, "repeater");
		check(repeater + "4", call(ctx, mcp, FLOOR, "4"), "on a repeater, three clicks away");
		expect(server, FLOOR, BlockStateProperties.DELAY, 4, "the repeater");
		check(repeater + "1", call(ctx, mcp, FLOOR, "1"), "on a repeater that starts over");
		expect(server, FLOOR, BlockStateProperties.DELAY, 1, "the repeater");
		check(repeater + "1 changed=false", call(ctx, mcp, FLOOR, "1"), "on a repeater that is right");
		gameMode(ctx, server, GameType.ADVENTURE);
		check("ERR NOT_ALLOWED | you cannot change blocks in adventure mode | hint=ask the user to change that, then call it again", call(ctx, mcp, FLOOR, "2"),
			"on a repeater in adventure mode");
		gameMode(ctx, server, GameType.SURVIVAL);
		clear(ctx, server);
		place(ctx, server, FLOOR, "comparator");
		check("OK block=comparator pos=" + FLOOR_TEXT + " state=subtract", call(ctx, mcp, FLOOR, "subtract"), "on a comparator");
		expect(server, FLOOR, BlockStateProperties.MODE_COMPARATOR, ComparatorMode.SUBTRACT, "the comparator");
		clear(ctx, server);
		place(ctx, server, FLOOR, "daylight_detector");
		check("OK block=daylight_detector pos=" + FLOOR_TEXT + " state=night", call(ctx, mcp, FLOOR, "night"), "on a daylight detector");
		expect(server, FLOOR, BlockStateProperties.INVERTED, true, "the daylight detector");
		expectCarried(ctx, server, "cobblestone 2, iron_axe 1", "after setting blocks with a block in hand");
		clear(ctx, server);
	}

	/** What comes between the first and the second of three clicks. A raised shield puts off the second one. */
	private static void tellsHowFarARepeaterHasGot(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		var setting = clickOnce(ctx, server, mcp);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while switching repeater at " + FLOOR_TEXT + " to 4; repeater went from 1 to 2 before that"
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "switch_block", setting), "when paused after the first click");
		lowerShield(ctx);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		expect(server, FLOOR, BlockStateProperties.DELAY, 2, "the repeater after a pause");

		BlockPos between = FRONT.north();
		setting = clickOnce(ctx, server, mcp);
		place(ctx, server, between, "stone");
		check("ERR CANNOT_REACH | stone at " + text(between) + " is in front of " + FLOOR_TEXT + "; repeater went from 1 to 2 before that"
			+ BREAK_IT, mcp.await(ctx, "switch_block", setting), "behind a stone after the first click");
		lowerShield(ctx);
		clear(ctx, server);

		setting = clickOnce(ctx, server, mcp);
		place(ctx, server, FLOOR, "repeater[delay=4]");
		check("OK block=repeater pos=" + FLOOR_TEXT + " state=4", mcp.await(ctx, "switch_block", setting), "when somebody else makes the other clicks");
		lowerShield(ctx);
		clear(ctx, server);
		server.runCommand("item replace entity @a weapon.offhand with air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty());
	}

	/** Has the AI set a repeater from 1 to 4, and answers the call once the server has confirmed the first click and the shield is up. */
	private static CompletableFuture<HttpResponse<String>> clickOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "air");
		place(ctx, server, FLOOR, "repeater");
		var setting = mcp.send("switch_block", target(FLOOR, "4"));
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).getValueOrElse(BlockStateProperties.DELAY, 1) == 2);
		ctx.setScreen(() -> {
			Inventory inventory = Minecraft.getInstance().player.getInventory();
			return new CraftingScreen(new CraftingMenu(0, inventory), inventory, Component.empty());
		});
		// Vanilla does not lower it as long as a screen is open.
		ctx.runOnClient(mc -> mc.player.startUsingItem(InteractionHand.OFF_HAND));
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$acknowledged() == ((BlockChanges) mc.level).wayfarer$lastSent());
		return setting;
	}

	private static void lowerShield(ClientGameTestContext ctx) {
		ctx.setScreen(() -> null);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
	}

	private static void anIronDoorNeedsASignal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos lever = FLOOR.east();
		placeDoor(ctx, server, FLOOR, "iron_door", "");
		place(ctx, server, lever, "lever[face=floor]");
		check("ERR NOT_ALLOWED | iron_door at " + FLOOR_TEXT + THROUGH_IRON, call(ctx, mcp, FLOOR, "open"), "on an iron door");
		check("OK block=lever pos=" + text(lever) + " state=on", call(ctx, mcp, lever, "on"), "on a lever beside an iron door");
		ctx.waitFor(mc -> mc.level.getBlockState(FLOOR).getValue(BlockStateProperties.OPEN));
		check("OK block=iron_door pos=" + FLOOR_TEXT + " state=open changed=false", call(ctx, mcp, FLOOR, "open"), "on an open iron door");
		clear(ctx, server);
		place(ctx, server, FRONT, "iron_trapdoor");
		check("ERR NOT_ALLOWED | iron_trapdoor at " + FRONT_TEXT + THROUGH_IRON, call(ctx, mcp, FRONT, "open"), "on an iron trapdoor");
		// A click on iron would place the cobblestone.
		expectCarried(ctx, server, "cobblestone 2, iron_axe 1", "after iron");
		clear(ctx, server);
	}

	private static void saysWhyItCannotBeSwitched(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeDoor(ctx, server, FLOOR, "oak_door", "");
		check("ERR INVALID_ARGUMENT | state is missing for oak_door at " + FLOOR_TEXT + ", which is closed now | hint=give the state closed or open",
			call(ctx, mcp, FLOOR, null), "without a state");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot switch blocks in spectator mode | hint=ask the user to change that, then call it again", call(ctx, mcp, FLOOR, "open"),
			"as a spectator");
		gameMode(ctx, server, GameType.SURVIVAL);
		expect(server, FLOOR, BlockStateProperties.OPEN, false, "a door that was not switched");
		clear(ctx, server);
		BlockPos ground = FLOOR.below();
		String kinds = "door, trapdoor, fence gate, lever, button, repeater, comparator or daylight detector";
		check("ERR CANNOT_REACH | there is no " + kinds + " at " + text(ground) + ", but stone | hint=name the position of a " + kinds
			+ ", or place one with place_block", call(ctx, mcp, ground, null), "on stone");
		BlockPos behind = FRONT.south();
		place(ctx, server, FRONT, "stone");
		place(ctx, server, behind, "oak_trapdoor");
		expectWalked(ctx, server, "OK block=oak_trapdoor pos=" + text(behind) + " state=open ", call(ctx, mcp, behind, "open"), "switch_block behind a stone");
		clear(ctx, server);
		BlockPos far = FLOOR.south(4);
		place(ctx, server, far, "lever[face=floor]");
		expectWalked(ctx, server, "OK block=lever pos=" + text(far) + " state=on ", call(ctx, mcp, far, null), "switch_block far away");
		clear(ctx, server);
	}

	private static void doesNotDropThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String trapdoor = "oak_trapdoor at " + text(UNDERFOOT);
		place(ctx, server, UNDERFOOT, "oak_trapdoor");
		// Where the body touches the open trapdoor, which does not hold it all the same. A closed one is 3/16 high.
		standAt(ctx, server, 0.5, Y + 0.1875, 0.65);
		check("ERR NOT_ALLOWED | you would fall 4 blocks or more | hint=step off " + trapdoor + " with goto first, then call switch_block again",
			call(ctx, mcp, UNDERFOOT, "open"), "over the void");
		expect(server, UNDERFOOT, BlockStateProperties.OPEN, false, "the trapdoor under the player");
		BlockPos ground = UNDERFOOT.below(3);
		place(ctx, server, ground, "stone");
		opensAndLands(ctx, mcp, ground.above());
		// The body is beside the open trapdoor for longer, which does not hold it.
		place(ctx, server, UNDERFOOT, "oak_trapdoor[open=false]");
		standAt(ctx, server, 0.5, Y + 0.1875, 0.65);
		server.runCommand("effect give @a slow_falling infinite");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.SLOW_FALLING));
		opensAndLands(ctx, mcp, ground.above());
		server.runCommand("effect clear @a");
		place(ctx, server, UNDERFOOT, "stone");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static void picksUpWhatComesOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_trapdoor");
		place(ctx, server, FLOOR, "lantern[hanging=true]");
		check("OK block=oak_trapdoor pos=" + FRONT_TEXT + " state=open\ngot\n- lantern n=1", call(ctx, mcp, FRONT, "open"), "with a lantern below");
		expectOnServer(server, FLOOR, "air", "a lantern below an open trapdoor");
		clear(ctx, server);
		place(ctx, server, FLOOR, "oak_trapdoor[half=top]");
		place(ctx, server, FRONT, "torch");
		check("OK block=oak_trapdoor pos=" + FLOOR_TEXT + " state=open\ngot\n- torch n=1", call(ctx, mcp, FLOOR, "open"), "with a torch on it");
		clear(ctx, server);
		// Without the lantern and the torch.
		carry(ctx, server, 0, CARRIED);
	}

	/** Gravel that floats comes down as soon as a block beside it changes, also when that one closes. */
	private static void letsNothingFallOnThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos above = new BlockPos(0, FEET + 2, 0);
		String refused = "ERR NOT_ALLOWED | gravel at " + text(above) + " would fall on you | hint=go somewhere else with goto first, then call switch_block again";
		place(ctx, server, above.south(), "oak_trapdoor");
		BlockScene.placeAsGenerated(ctx, server, above, "gravel");
		check(refused, call(ctx, mcp, above.south(), "open"), "beside gravel above the head");
		BlockScene.placeAsGenerated(ctx, server, above.south(), "oak_trapdoor[open=true]");
		check(refused, call(ctx, mcp, above.south(), "closed"), "on an open trapdoor beside gravel above the head");
		expectOnServer(server, above, "gravel", "beside a trapdoor that was left alone");
		clear(ctx, server);
	}

	private static void opensAndLands(ClientGameTestContext ctx, McpTestClient mcp, BlockPos feet) {
		check("OK block=oak_trapdoor pos=" + text(UNDERFOOT) + " state=open you=" + text(feet), call(ctx, mcp, UNDERFOOT, "open"), "above a floor");
		if (!ctx.computeOnClient(mc -> mc.player.onGround())) throw new AssertionError("switch_block should answer when the player has landed");
	}

	private static void waitsWhileSomethingIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeDoor(ctx, server, FLOOR, "oak_door", "");
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("OK block=oak_door pos=" + FLOOR_TEXT + " state=open", call(ctx, mcp, FLOOR, "open"), "with the inventory open");
		ctx.setScreen(() -> null);
		check("OK block=oak_door pos=" + FLOOR_TEXT + " state=closed", call(ctx, mcp, FLOOR, "closed"), "after that");
		BlockPos between = FLOOR.north();
		BlockScene.summonVillager(ctx, server, between);
		check("ERR NOT_SWITCHED | something is in the way of oak_door at " + FLOOR_TEXT + ", such as a mob" + BlockScene.PAST_THEM, call(ctx, mcp, FLOOR, "open"),
			"behind a villager");
		expect(server, FLOOR, BlockStateProperties.OPEN, false, "the door behind the villager");
		var opening = mcp.send("switch_block", target(FLOOR, "open"));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		// Somebody else opens it, and a click would close it.
		place(ctx, server, FRONT, "oak_door[half=upper,open=true]");
		check("OK block=oak_door pos=" + FLOOR_TEXT + " state=open changed=false", mcp.await(ctx, "switch_block", opening), "when somebody else opens it");
		expect(server, FLOOR, BlockStateProperties.OPEN, true, "the door that somebody else has opened");
		BlockScene.removeVillager(ctx, server, between);
		clear(ctx, server);
	}

	/** From x 0.98 the player sees only the last 0.05 blocks of the open gate past the cow, and not its side, which begins at 1. */
	private static void clicksPastWhoIsInTheGate(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "oak_fence_gate[open=true]");
		MobScene.summon(ctx, server, "cow", FLOOR, "Age:0,NoAI:1b");
		BlockScene.standAt(ctx, server, 0.98, FLOOR.getY(), 0.5);
		check("OK block=oak_fence_gate pos=" + FLOOR_TEXT + " state=closed", call(ctx, mcp, FLOOR, "closed"), "past a cow in it");
		expect(server, FLOOR, BlockStateProperties.OPEN, false, "the gate with a cow in it");
		MobScene.removeMobs(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FLOOR.getY(), 0);
		clear(ctx, server);
	}

	private static void saysWhenTheServerUndoesIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_fence_gate");
		var opening = mcp.send("switch_block", target(FRONT, "open"));
		check("ERR NOT_SWITCHED | the server has oak_fence_gate[facing=north,in_wall=false,open=false,powered=false] there after switching oak_fence_gate at "
			+ FRONT_TEXT + " to open; it may not allow it" + AGAIN, BlockScene.awaitWhileUndone(ctx, mcp, "switch_block", opening, FRONT),
			"when the server undoes it");
		// Only the client was told that it is undone. A click that reaches the server after the gate is gone would place the cobblestone in hand there.
		while (!server.computeOnServer(s -> s.overworld().getBlockState(FRONT).getValue(BlockStateProperties.OPEN))) ctx.waitTick();
		clear(ctx, server);
	}

	/** The reply has to fit what the server has done. */
	private static void aPauseEndsIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_fence_gate");
		var opening = mcp.send("switch_block", target(FRONT, "open"));
		ctx.waitFor(mc -> mc.level.getBlockState(FRONT).getValue(BlockStateProperties.OPEN));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "switch_block", opening);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		if (!paused.equals("OK block=oak_fence_gate pos=" + FRONT_TEXT + " state=open") && !paused.startsWith("ERR PAUSED | the user paused you while"
			+ " switching oak_fence_gate at " + FRONT_TEXT + " to open, after a click that the server had not confirmed yet | ")) {
			throw new AssertionError("a pause after the click should not hide it, but the reply was " + paused);
		}
		checkKeyboard(ctx, "switch_block after a pause");
		ctx.waitFor(mc -> ((BlockChanges) mc.level).wayfarer$acknowledged() == ((BlockChanges) mc.level).wayfarer$lastSent());
		expect(server, FRONT, BlockStateProperties.OPEN, true, "the gate after a pause");

		BlockPos between = FLOOR.north();
		BlockScene.summonVillager(ctx, server, between);
		place(ctx, server, FLOOR, "oak_fence_gate");
		opening = mcp.send("switch_block", target(FLOOR, "open"));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while switching oak_fence_gate at " + FLOOR_TEXT + " to open | hint="
			+ "call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "switch_block", opening), "when the player pauses it before the click");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		expect(server, FLOOR, BlockStateProperties.OPEN, false, "the gate behind the villager");
		BlockScene.removeVillager(ctx, server, between);
		clear(ctx, server);
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String state) {
		return mcp.call(ctx, "switch_block", target(pos, state));
	}

	private static JsonObject target(BlockPos pos, String state) {
		JsonObject o = BlockScene.target(pos);
		if (state != null) o.addProperty("state", state);
		return o;
	}

	private static <T extends Comparable<T>> void expect(TestServerContext server, BlockPos pos, Property<T> property, T expected, String what) {
		T found = server.computeOnServer(s -> s.overworld().getBlockState(pos).getValue(property));
		if (!found.equals(expected)) throw new AssertionError(what + ": " + property.getName() + " should be " + expected + " on the server");
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("switch_block " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
