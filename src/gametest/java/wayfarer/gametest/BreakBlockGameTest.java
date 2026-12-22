package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import wayfarer.client.PauseControls;
import wayfarer.core.breaking.NaturalBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * {@code break_block} in a real world: it breaks a block with the best tool the player carries whatever the player does with
 * the mouse, stops when paused, says when the server keeps the block, and leaves alone what it must not break.
 */
public class BreakBlockGameTest implements FabricClientGameTest {
	/** High above any terrain, so only the blocks placed here matter. */
	private static final int Y = 250;
	private static final int FEET = Y + 1;
	/** In front of the player's eyes, two blocks away. */
	private static final BlockPos FRONT = new BlockPos(0, FEET + 1, 2);
	private static final String FRONT_TEXT = text(FRONT);
	private static final int AXE_SLOT = 3;
	/** Shorter than break_block waits for something in the way (60 ticks). */
	private static final int SCREEN_TICKS = 20;
	/** Longer than an oak log takes by hand (60 ticks). */
	private static final int SETTLE_TICKS = 80;

	/** Whether the server lets players break blocks, as a protected area does not. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		PlayerBlockBreakEvents.BEFORE.register((_, _, _, _, _) -> serverAllows);
		naturalBlocksExist();
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty peaceful");
			server.runCommand("fill -3 " + Y + " -3 3 " + Y + " 6 stone");
			teleport(ctx, server, 0, FEET, 0);
			refusesWhatItCannotReach(ctx, server, mcp);
			leavesAloneWhatItMustNotBreak(ctx, server, mcp);
			refusesWithoutAGoodTool(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			goesOnAfterAScreen(ctx, server, mcp);
			breaksWithTheBestTool(ctx, server, mcp);
			choosesTheTool(ctx, server, mcp);
			fetchesAToolFromTheInventory(ctx, server, mcp);
			saysWhenTheServerKeepsTheBlock(ctx, server, mcp);
		}
	}

	/** A typing mistake in the table would make a natural block look like one a player placed. */
	private static void naturalBlocksExist() {
		for (String id : NaturalBlocks.ALL) {
			if (!BuiltInRegistries.BLOCK.containsKey(Identifier.withDefaultNamespace(id))) throw new AssertionError("no such block: " + id);
		}
	}

	private static void refusesWhatItCannotReach(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no block at " + FRONT_TEXT + " | hint=pick another block", breakBlock(ctx, mcp, FRONT), "in the air");
		BlockPos far = FRONT.south(4);
		place(ctx, server, far, "oak_log");
		check("ERR CANNOT_REACH | " + text(far) + " is too far away; you reach 4.5 blocks from your eyes | hint=go closer with goto",
			breakBlock(ctx, mcp, far), "out of reach");
		BlockPos behind = FRONT.south();
		place(ctx, server, behind, "oak_log");
		place(ctx, server, FRONT, "oak_leaves[persistent=true]");
		check("ERR CANNOT_REACH | oak_leaves at " + FRONT_TEXT + " is in front of " + text(behind)
			+ " | hint=break that first, or go where you can see the block", breakBlock(ctx, mcp, behind), "behind leaves");
		clear(ctx, server);
	}

	private static void leavesAloneWhatItMustNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "chest");
		refuses(ctx, mcp, FRONT, "chest is not on the list of natural blocks you may break; a player may have put it there");

		place(ctx, server, FRONT, "stone");
		place(ctx, server, FRONT.above(), "torch");
		refuses(ctx, mcp, FRONT, "it holds up torch at " + text(FRONT.above()) + ", which is not a natural block");
		// The sand would come down, and the torch with it.
		place(ctx, server, FRONT.above(), "sand");
		place(ctx, server, FRONT.above(2), "torch");
		refuses(ctx, mcp, FRONT, "it holds up torch at " + text(FRONT.above(2)) + ", which is not a natural block");
		clear(ctx, server);

		refuses(ctx, mcp, new BlockPos(0, Y, 0), "you are standing on it");

		BlockPos aboveHead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, aboveHead, "dirt");
		place(ctx, server, aboveHead.above(), "gravel");
		refuses(ctx, mcp, aboveHead, "gravel at " + text(aboveHead.above()) + " would fall on you");
		clear(ctx, server);

		// Lava in the middle of a block of stone, one block behind the front.
		server.runCommand("fill -1 " + FEET + " 2 1 " + (FEET + 2) + " 4 stone");
		place(ctx, server, FRONT.south(), "lava");
		refuses(ctx, mcp, FRONT, "there is lava in or beside it, which would flow out");
		// The same behind gravel, which would come down and let it out.
		place(ctx, server, FRONT.south(), "stone");
		place(ctx, server, FRONT.above(), "gravel");
		place(ctx, server, FRONT.above().south(), "lava");
		refuses(ctx, mcp, FRONT, "there is lava in or beside gravel at " + text(FRONT.above()) + ", which would flow out");
		clear(ctx, server);
	}

	private static void refusesWithoutAGoodTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "stone");
		check("ERR NOT_ALLOWED | stone drops nothing when broken with what you carry | hint=get the right tool first",
			breakBlock(ctx, mcp, FRONT), "stone by hand");

		place(ctx, server, FRONT, "oak_log");
		server.runCommand("effect give @a mining_fatigue infinite 3");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.MINING_FATIGUE));
		check("ERR NOT_ALLOWED | it would take longer than 30 seconds with the best tool you carry | hint=get a better tool, and stand on"
			+ " the ground with your head out of water", breakBlock(ctx, mcp, FRONT), "a log with mining fatigue");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.MINING_FATIGUE));
	}

	private static void stopsWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the player paused the AI while breaking oak_log at " + FRONT_TEXT
			+ " | hint=wait, and call status to see when you are resumed", mcp.await(ctx, "break_block", breaking), "when paused");
		checkKeyboard(ctx, "after pausing");
		ctx.waitTicks(SETTLE_TICKS);
		expectOnServer(server, FRONT, "oak_log", "a paused AI should leave the block");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** Vanilla makes a player who closes a screen press the attack key again; the AI cannot, so it has to go on by itself. */
	private static void goesOnAfterAScreen(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		ctx.waitTicks(SCREEN_TICKS);
		if (breaking.isDone()) throw new AssertionError("break_block should wait while a screen is open");
		ctx.setScreen(() -> null);
		check("OK broke=oak_log pos=" + FRONT_TEXT, mcp.await(ctx, "break_block", breaking), "after a screen");
	}

	private static void breaksWithTheBestTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("item replace entity @a hotbar.0 with wooden_pickaxe");
		server.runCommand("item replace entity @a hotbar." + AXE_SLOT + " with iron_axe");
		ctx.waitFor(mc -> mc.player.getInventory().getItem(AXE_SLOT).is(Items.IRON_AXE));
		for (boolean grabbed : new boolean[] {true, false}) {
			String when = grabbed ? "with the mouse in the game" : "with the mouse free";
			ctx.runOnClient(mc -> {
				if (grabbed) mc.mouseHandler.grabMouse();
				else mc.mouseHandler.releaseMouse();
				mc.player.getInventory().setSelectedSlot(0);
			});
			place(ctx, server, FRONT, "oak_log");
			var breaking = mcp.send("break_block", target(FRONT));
			while (!breaking.isDone()) {
				// As a player who moves the mouse would.
				ctx.runOnClient(mc -> mc.player.turn(200, 100));
				ctx.waitTick();
			}
			check("OK broke=oak_log pos=" + FRONT_TEXT, mcp.await(ctx, "break_block", breaking), when);
			checkKeyboard(ctx, when);
			expectOnServer(server, FRONT, "air", when);
			int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
			if (slot != AXE_SLOT) throw new AssertionError(when + ": the axe should be in hand, not slot " + slot);
		}
	}

	private static void choosesTheTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Efficiency makes iron faster than gold, whichever of the two is in hand.
		choosesTool(ctx, server, mcp, "deepslate", 0, 0, "iron_pickaxe[enchantments={efficiency:5}]", "golden_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 1, 0, "iron_pickaxe[enchantments={efficiency:5}]", "golden_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 0, 2, "diamond_pickaxe", "golden_pickaxe[enchantments={silk_touch:1}]", "stone_pickaxe");
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "diamond_pickaxe", "iron_pickaxe[enchantments={fortune:3}]");
		choosesTool(ctx, server, mcp, "dirt", 0, 1, "iron_shovel[enchantments={silk_touch:1}]", "oak_planks");
		// Five uses left of the 250 of iron.
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "iron_pickaxe[enchantments={efficiency:5},damage=245]", "diamond_pickaxe");
	}

	private static void choosesTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String block, int inHand,
			int expected, String... hotbar) {
		carry(ctx, server, inHand, List.of(hotbar));
		boolean efficient = hotbar[inHand].contains("efficiency");
		ctx.waitFor(mc -> mc.player.getAttributeValue(Attributes.MINING_EFFICIENCY) > 0 == efficient);
		String when = "with " + hotbar[inHand] + " in hand";
		place(ctx, server, FRONT, block);
		check("OK broke=" + block + " pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), when);
		int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		if (slot != expected) throw new AssertionError(when + ": expected " + hotbar[expected] + " but it took " + hotbar[slot]);
	}

	/** With a full hotbar, the tool changes places with what is in hand. */
	private static void fetchesAToolFromTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int inHand = 4;
		int stored = 20;
		List<String> items = new ArrayList<>(Collections.nCopies(stored, "oak_planks"));
		items.add("stone_pickaxe");
		carry(ctx, server, inHand, items);
		place(ctx, server, FRONT, "stone");
		check("OK broke=stone pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), "with the pickaxe in the inventory");
		String onServer = server.computeOnServer(s -> {
			Inventory inventory = s.getPlayerList().getPlayers().getFirst().getInventory();
			return inventory.getSelectedSlot() + " " + inventory.getSelectedItem().getItem() + " " + inventory.getItem(stored).getItem();
		});
		String expected = inHand + " minecraft:stone_pickaxe minecraft:oak_planks";
		if (!onServer.equals(expected)) throw new AssertionError("in hand and in the inventory: expected " + expected + " but was " + onServer);
	}

	private static void saysWhenTheServerKeepsTheBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		serverAllows = false;
		try {
			check("ERR NOT_BROKEN | the server put oak_log at " + FRONT_TEXT + " back; it may not allow breaking blocks here"
				+ " | hint=call break_block again, or pick another block", breakBlock(ctx, mcp, FRONT), "in a protected area");
		} finally {
			serverAllows = true;
		}
	}

	private static void refuses(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos, String reason) {
		check("ERR NOT_ALLOWED | " + reason + " | hint=pick another block", breakBlock(ctx, mcp, pos), "at " + text(pos));
	}

	private static String breakBlock(ClientGameTestContext ctx, McpTestClient mcp, BlockPos pos) {
		return mcp.call(ctx, "break_block", target(pos));
	}

	private static JsonObject target(BlockPos pos) {
		return GotoDriver.target(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Gives the player exactly these items, from the first inventory slot on, and waits until the client knows them. */
	private static void carry(ClientGameTestContext ctx, TestServerContext server, int inHand, List<String> items) {
		// Otherwise what lies around from the last block could be picked up in between.
		server.runCommand("kill @e[type=item]");
		server.runCommand("clear @a");
		for (int i = 0; i < items.size(); i++) {
			String slot = Inventory.isHotbarSlot(i) ? "hotbar." + i : "inventory." + (i - Inventory.SELECTION_SIZE);
			server.runCommand("item replace entity @a " + slot + " with " + items.get(i));
		}
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(inHand));
		List<String> ids = items.stream().map(item -> "minecraft:" + item.replaceFirst("\\[.*", "")).toList();
		ctx.waitFor(mc -> mc.player.getInventory().getNonEquipmentItems().stream().filter(item -> !item.isEmpty())
			.map(item -> item.getItem().toString()).toList().equals(ids));
	}

	/** Places a block and waits until the client knows it. */
	private static void place(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block) {
		server.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block);
		String id = block.replaceFirst("\\[.*", "");
		ctx.waitFor(mc -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).getPath().equals(id));
	}

	/** Takes away everything above the floor, and waits until the client knows it. */
	private static void clear(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -3 " + FEET + " -3 3 " + (FEET + 5) + " 6 air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-3, FEET, -3, 3, FEET + 5, 6).allMatch(pos -> mc.level.getBlockState(pos).isAir()));
	}

	private static void expectOnServer(TestServerContext server, BlockPos pos, String id, String when) {
		String found = server.computeOnServer(s -> BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(pos).getBlock()).getPath());
		if (!found.equals(id)) throw new AssertionError(when + ": expected " + id + " on the server but was " + found);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) {
			throw new AssertionError("break_block " + when + ": expected <" + expected + "> but was <" + actual + ">");
		}
	}

	private static String text(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}
}
