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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.breaking.NaturalBlocks;
import wayfarer.core.breaking.SpecialDrops;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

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

	/**
	 * More than any block has states (fire: 512), and enough for rare drops: leaves without shears drop something about 7 times in
	 * 100, so all rolls fail once in 10^60 runs.
	 */
	private static final int LOOT_ROLLS = 2000;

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
			specialDropsAreThoseOfTheLootTables(server);
			refusesWhatItCannotReach(ctx, server, mcp);
			leavesAloneWhatItMustNotBreak(ctx, server, mcp);
			digsOutOfGravel(ctx, server, mcp);
			refusesWithoutAGoodTool(ctx, server, mcp);
			breaksWhatNeedsAnUnusualTool(ctx, server, mcp);
			givesUpBehindAMob(ctx, server, mcp);
			stopsWhenPaused(ctx, server, mcp);
			goesOnAfterAScreen(ctx, server, mcp);
			waitsWhileThePlayerUsesAnItem(ctx, server, mcp);
			breaksWithTheBestTool(ctx, server, mcp);
			choosesTheTool(ctx, server, mcp);
			fetchesAToolFromTheInventory(ctx, server, mcp);
			saysWhenTheServerKeepsTheBlock(ctx, server, mcp);
			goesByTheGameMode(ctx, server, mcp);
			endsWhenThePlayerDies(ctx, server, mcp);
		}
	}

	/** A typing mistake in the table would make a natural block look like one a player placed. */
	private static void naturalBlocksExist() {
		for (String id : NaturalBlocks.ALL) {
			if (!BuiltInRegistries.BLOCK.containsKey(Identifier.withDefaultNamespace(id))) throw new AssertionError("no such block: " + id);
		}
	}

	/**
	 * A mistake in {@link SpecialDrops} would make the AI destroy a block for nothing, or leave it although it has the tool. What
	 * drops nothing with any tool does not belong in the table.
	 */
	private static void specialDropsAreThoseOfTheLootTables(TestServerContext server) {
		List<String> wrong = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			ItemStack shears = new ItemStack(Items.SHEARS);
			ItemStack silkTouch = new ItemStack(Items.DIAMOND_PICKAXE);
			silkTouch.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
			List<String> found = new ArrayList<>();
			for (String id : NaturalBlocks.ALL) {
				Block block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
				boolean withHand = drops(level, block, ItemStack.EMPTY);
				boolean withShears = drops(level, block, shears);
				boolean withSilkTouch = drops(level, block, silkTouch);
				boolean asInTheTable = withHand == SpecialDrops.allow(id, false, false) && withShears == SpecialDrops.allow(id, true, false)
					&& withSilkTouch == SpecialDrops.allow(id, false, true);
				if ((withHand || withShears || withSilkTouch) && !asInTheTable) {
					found.add(id + " (hand " + withHand + ", shears " + withShears + ", silk touch " + withSilkTouch + ")");
				}
			}
			return found;
		});
		if (!wrong.isEmpty()) throw new AssertionError("SpecialDrops differs from the loot tables: " + wrong);
	}

	/** Whether the block drops anything in one of its states, such as ripe or attached to a side. */
	private static boolean drops(ServerLevel level, Block block, ItemStack tool) {
		// The loot of a plant two blocks high looks for its other half in the world.
		if (block instanceof DoublePlantBlock) DoublePlantBlock.placeAt(level, block.defaultBlockState(), FRONT, Block.UPDATE_CLIENTS);
		List<BlockState> states = block.getStateDefinition().getPossibleStates();
		boolean drops = IntStream.range(0, LOOT_ROLLS).anyMatch(i ->
			!Block.getDrops(states.get(i % states.size()), level, FRONT, null, level.players().getFirst(), tool).isEmpty());
		for (BlockPos pos : List.of(FRONT.above(), FRONT)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		return drops;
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
		// It does not flow.
		placeAsGenerated(ctx, server, FRONT, "water");
		check("ERR CANNOT_REACH | there is no block at " + FRONT_TEXT + ", only water | hint=pick another block", breakBlock(ctx, mcp, FRONT),
			"in water");
		clear(ctx, server);
		// In an inner corner: the middle of the block is empty, and what there is of it is at the far sides.
		place(ctx, server, FRONT.south(), "stone");
		place(ctx, server, FRONT.east(), "stone");
		place(ctx, server, FRONT, "vine[south=true,east=true]");
		carry(ctx, server, 0, List.of("shears"));
		check("OK broke=vine pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), "a vine on two walls");
		carry(ctx, server, 0, List.of());
		clear(ctx, server);
	}

	private static void leavesAloneWhatItMustNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String placed : List.of("chest", OtherModsStone.ID)) {
			place(ctx, server, FRONT, placed);
			refuses(ctx, mcp, FRONT, placed + " is not on the list of natural blocks you may break; a player may have put it there");
		}

		place(ctx, server, FRONT, "stone");
		place(ctx, server, FRONT.above(), "torch");
		refuses(ctx, mcp, FRONT, "it holds up torch at " + text(FRONT.above()) + ", which is not a natural block");
		place(ctx, server, FRONT.above(), "anvil");
		refuses(ctx, mcp, FRONT, "it holds up anvil at " + text(FRONT.above()) + ", which is not a natural block");
		// The sand would come down, and the torch with it.
		place(ctx, server, FRONT.above(), "sand");
		place(ctx, server, FRONT.above(2), "torch");
		refuses(ctx, mcp, FRONT, "it holds up torch at " + text(FRONT.above(2)) + ", which is not a natural block");
		clear(ctx, server);

		refuses(ctx, mcp, new BlockPos(0, Y, 0), "it is below you, so you could fall");
		server.runCommand("tp @a 0.9 " + FEET + " 0.5");
		ctx.waitFor(mc -> mc.player.getX() > 0.8);
		refuses(ctx, mcp, new BlockPos(1, Y, 0), "it is below you, so you could fall");
		teleport(ctx, server, 0, FEET, 0);

		BlockPos aboveHead = new BlockPos(0, FEET + 2, 0);
		place(ctx, server, aboveHead, "dirt");
		place(ctx, server, aboveHead.above(), "gravel");
		refuses(ctx, mcp, aboveHead, "gravel at " + text(aboveHead.above()) + " would fall on you");
		clear(ctx, server);
		place(ctx, server, aboveHead.above(), "dirt");
		place(ctx, server, aboveHead, "pointed_dripstone[vertical_direction=down]");
		refuses(ctx, mcp, aboveHead.above(), "pointed_dripstone at " + text(aboveHead) + " would fall on you");
		clear(ctx, server);
		// A cave ceiling of gravel, from the block to above the head. It floats until a block beside it changes.
		BlockPos ceiling = aboveHead.above();
		placeAsGenerated(ctx, server, ceiling, "gravel");
		placeAsGenerated(ctx, server, ceiling.south(), "gravel");
		placeAsGenerated(ctx, server, ceiling.south(2), "dirt");
		refuses(ctx, mcp, ceiling.south(2), "gravel at " + text(ceiling) + " would fall on you");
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
		place(ctx, server, FRONT, "oak_leaves[persistent=true,waterlogged=true]");
		refuses(ctx, mcp, FRONT, "there is water in or beside it, which would flow out");
		clear(ctx, server);
	}

	/** In a narrow shaft, so that vanilla cannot push the player out to the side. */
	private static void digsOutOfGravel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos feet = new BlockPos(0, FEET, 0);
		BlockPos head = feet.above();
		server.runCommand("fill -1 " + FEET + " -1 1 " + (FEET + 2) + " 1 stone");
		for (BlockPos pos : List.of(feet, head, head.above())) place(ctx, server, pos, "gravel");
		ctx.waitFor(mc -> mc.player.isInWall());
		check("OK broke=gravel pos=" + text(head), breakBlock(ctx, mcp, head), "at the head");
		// The gravel above comes down.
		ctx.waitFor(mc -> mc.level.getBlockState(head.above()).isAir() && !mc.level.getBlockState(head).isAir());
		check("OK broke=gravel pos=" + text(head), breakBlock(ctx, mcp, head), "at the head again");
		check("OK broke=gravel pos=" + text(feet), breakBlock(ctx, mcp, feet), "at the feet");
		if (ctx.computeOnClient(mc -> mc.player.isInWall())) throw new AssertionError("the player should be free");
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

	/** Vanilla lets any tool break these, but only one of them gets anything for it. */
	private static void breaksWhatNeedsAnUnusualTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String silkTouch = "iron_pickaxe[enchantments={silk_touch:1}]";
		dropsOnlyWith(ctx, server, mcp, "vine[south=true]", silkTouch, "shears");
		dropsOnlyWith(ctx, server, mcp, "packed_ice", "diamond_pickaxe", silkTouch);
		// Nothing drops from fire, whatever puts it out.
		place(ctx, server, FRONT.below(), "netherrack");
		place(ctx, server, FRONT, "fire");
		check("OK broke=fire pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), "fire");
		clear(ctx, server);
		carry(ctx, server, 0, List.of());
	}

	private static void dropsOnlyWith(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String block, String wrong,
			String right) {
		String id = withoutDetails(block);
		place(ctx, server, FRONT.south(), "stone");
		place(ctx, server, FRONT, block);
		carry(ctx, server, 0, List.of(wrong));
		check("ERR NOT_ALLOWED | " + id + " drops nothing when broken with what you carry | hint=get the right tool first",
			breakBlock(ctx, mcp, FRONT), block + " with " + wrong);
		carry(ctx, server, 0, List.of(wrong, right));
		check("OK broke=" + id + " pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), block + " with " + right);
		List<String> dropped = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(FRONT).inflate(3))
			.stream().map(item -> item.getItem().getItem().toString()).toList());
		if (!dropped.equals(List.of(id(block)))) throw new AssertionError(block + " with " + right + " dropped " + dropped);
		clear(ctx, server);
	}

	private static void givesUpBehindAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT, "oak_log");
		server.runCommand("summon villager 0.5 " + FEET + " 1.3 {NoAI:1b}");
		ctx.waitFor(mc -> villagers(mc.level).size() == 1);
		check("ERR NOT_BROKEN | something is in front of oak_log at " + FRONT_TEXT + ", such as a mob"
			+ " | hint=call break_block again, or pick another block", breakBlock(ctx, mcp, FRONT), "behind a villager");
		expectOnServer(server, FRONT, "oak_log", "behind a villager");
		boolean unhurt = server.computeOnServer(s -> {
			Villager villager = villagers(s.overworld()).getFirst();
			return villager.getHealth() == villager.getMaxHealth();
		});
		if (!unhurt) throw new AssertionError("break_block should not hit the villager in front of the block");
		server.runCommand("kill @e[type=villager]");
		ctx.waitFor(mc -> villagers(mc.level).isEmpty());
	}

	private static List<Villager> villagers(Level level) {
		return level.getEntitiesOfClass(Villager.class, new AABB(FRONT).inflate(3));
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

	/** Vanilla ignores the attack key meanwhile. */
	private static void waitsWhileThePlayerUsesAnItem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// With something in the main hand, such as a torch from before, the key would place it.
		carry(ctx, server, 0, List.of());
		place(ctx, server, FRONT, "oak_log");
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD));
		ctx.runOnClient(mc -> mc.mouseHandler.grabMouse());
		ctx.getInput().holdKey(options -> options.keyUse);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		check("ERR NOT_BROKEN | the player is using an item, such as a shield | hint=call break_block again, or pick another block",
			breakBlock(ctx, mcp, FRONT), "behind the player's shield");
		ctx.getInput().releaseKey(options -> options.keyUse);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		carry(ctx, server, 0, List.of());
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
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "netherite_pickaxe", "iron_pickaxe[enchantments={fortune:3}]");
		choosesTool(ctx, server, mcp, "dirt", 0, 1, "iron_shovel[enchantments={silk_touch:1}]", "oak_planks");
		choosesTool(ctx, server, mcp, "oak_leaves[persistent=true]", 0, 1, "shears", "oak_planks");
		// Five uses left of the 250 of iron.
		choosesTool(ctx, server, mcp, "deepslate", 0, 1, "iron_pickaxe[enchantments={efficiency:5},damage=245]", "diamond_pickaxe");
		// None of these is faster than a bare hand. The spear cannot break blocks, and planks are not worth fetching.
		choosesTool(ctx, server, mcp, "dirt", 0, 1, "iron_spear", "wooden_pickaxe", "wooden_pickaxe", "wooden_pickaxe", "wooden_pickaxe",
			"wooden_pickaxe", "wooden_pickaxe", "wooden_pickaxe", "wooden_pickaxe", "oak_planks");
	}

	private static void choosesTool(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String block, int inHand,
			int expected, String... items) {
		carry(ctx, server, inHand, List.of(items));
		boolean efficient = items[inHand].contains("efficiency");
		ctx.waitFor(mc -> mc.player.getAttributeValue(Attributes.MINING_EFFICIENCY) > 0 == efficient);
		String when = "with " + items[inHand] + " in hand";
		place(ctx, server, FRONT, block);
		check("OK broke=" + withoutDetails(block) + " pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), when);
		String taken = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot() + " " + mc.player.getMainHandItem().getItem());
		String wanted = expected + " " + id(items[expected]);
		if (!taken.equals(wanted)) throw new AssertionError(when + ": expected " + wanted + " but it took " + taken);
	}

	/** With a full hotbar, the tool changes places with what is in hand, but not while the player looks into the inventory. */
	private static void fetchesAToolFromTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int inHand = 4;
		int stored = 20;
		List<String> items = new ArrayList<>(Collections.nCopies(stored, "oak_planks"));
		items.add("stone_pickaxe");
		carry(ctx, server, inHand, items);
		place(ctx, server, FRONT, "stone");
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitTicks(SCREEN_TICKS);
		boolean moved = ctx.computeOnClient(mc -> !mc.player.getMainHandItem().is(Items.OAK_PLANKS));
		if (moved) throw new AssertionError("no item should move while the inventory is open");
		ctx.setScreen(() -> null);
		check("OK broke=stone pos=" + FRONT_TEXT, mcp.await(ctx, "break_block", breaking), "with the pickaxe in the inventory");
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

	private static void goesByTheGameMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// A sword breaks nothing in creative mode, and stone drops nothing without a pickaxe, which does not matter there.
		carry(ctx, server, 0, List.of("diamond_sword"));
		place(ctx, server, FRONT, "stone");
		gameMode(ctx, server, GameType.ADVENTURE);
		check("ERR NOT_ALLOWED | you cannot break blocks in adventure mode | hint=ask the player, then try again",
			breakBlock(ctx, mcp, FRONT), "in adventure mode");
		gameMode(ctx, server, GameType.CREATIVE);
		check("OK broke=stone pos=" + FRONT_TEXT, breakBlock(ctx, mcp, FRONT), "in creative mode");
		expectOnServer(server, FRONT, "air", "in creative mode");
	}

	private static void gameMode(ClientGameTestContext ctx, TestServerContext server, GameType mode) {
		server.runCommand("gamemode " + mode.getName() + " @a");
		ctx.waitFor(mc -> mc.gameMode.getPlayerMode() == mode);
	}

	private static void endsWhenThePlayerDies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// In survival mode and by hand it takes long enough to die meanwhile.
		gameMode(ctx, server, GameType.SURVIVAL);
		server.runCommand("clear @a");
		ctx.waitFor(mc -> mc.player.getInventory().isEmpty());
		place(ctx, server, FRONT, "oak_log");
		var breaking = mcp.send("break_block", target(FRONT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		server.runCommand("kill @a");
		check("ERR DEAD | you died while breaking oak_log at " + FRONT_TEXT + " | hint=ask the player to respawn, then call status to see where"
			+ " you are", mcp.await(ctx, "break_block", breaking), "when the player dies");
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
		List<String> ids = items.stream().map(BreakBlockGameTest::id).toList();
		ctx.waitFor(mc -> mc.player.getInventory().getNonEquipmentItems().stream().filter(item -> !item.isEmpty())
			.map(item -> item.getItem().toString()).toList().equals(ids));
	}

	/** The id of an item as in a command, without its components. */
	private static String id(String item) {
		return "minecraft:" + withoutDetails(item);
	}

	/** An item or block as in a command, without its components or properties. */
	private static String withoutDetails(String thing) {
		return thing.replaceFirst("\\[.*", "");
	}

	/** Places a block and waits until the client knows it. */
	private static void place(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block) {
		place(ctx, server, pos, block, "replace");
	}

	/** The same, but as world generation leaves it: gravel floats and water stands until a block beside them changes. */
	private static void placeAsGenerated(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block) {
		place(ctx, server, pos, block, "strict");
	}

	private static void place(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String block, String mode) {
		server.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block + " " + mode);
		Identifier id = Identifier.parse(withoutDetails(block));
		ctx.waitFor(mc -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).equals(id));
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
