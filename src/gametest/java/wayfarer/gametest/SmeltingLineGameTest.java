package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * The machines of the smelting line, in the save that {@code designer.py world} writes. Python checks where the blocks stand, but only the game
 * knows whether hoppers and redstone do what they are for: everything that goes in comes out where it belongs, and nothing stays behind.
 */
public class SmeltingLineGameTest implements FabricClientGameTest {
	private static final String PROJECT = "smelting-line";
	/** Where the README puts the northwest corner, so that the entrance is at X=0, Z=0. */
	private static final BlockPos CORNER = new BlockPos(-37, 64, -14);
	private static final BlockPos FAR = CORNER.offset(37, 13, 29);
	private static final BlockPos INPUT_WEST = CORNER.offset(3, 12, 3);
	private static final BlockPos BUTTON = CORNER.offset(33, 2, 7);
	private static final BlockPos BRICKS = CORNER.offset(32, 1, 9);
	private static final BlockPos STONE = CORNER.offset(22, 3, 9);
	private static final BlockPos GLASS = CORNER.offset(32, 1, 16);
	private static final BlockPos IRON = CORNER.offset(32, 1, 23);
	private static final BlockPos REST = CORNER.offset(4, 1, 26);
	/** The hopper behind the first furnace of the last bank, and how many a bank has. */
	private static final BlockPos IRON_FUEL = CORNER.offset(7, 2, 24);
	private static final int FURNACES = 8;
	private static final int CHEST = 27;
	/** Design choice: redstone settles within a second, and nothing may move before a player comes. Cost: none that one notices. */
	private static final int IDLE = 200;
	/**
	 * Derived: a hopper hands on 2000 items in 16,000 ticks, and 7 of 8 furnaces, one for each item that comes while the clock goes round, smelt 700
	 * in 20,000. Design choice: twice as long. Cost: a line that is stuck fails that late.
	 */
	private static final int DONE = 40_000;
	/** Derived: 64 bricks pass the hopper below the water in 512 ticks. The rest is for the first ones to be made and to float there. */
	private static final int ORDER = 900;
	/** Vanilla: {@code Blocks.STONE_BUTTON} comes out again after 20 ticks. */
	private static final int PUSHED = 20;
	/** What one push of the button makes, a stack. */
	private static final int BATCH = 64;
	/** Design choice: some of them float then, 100 ticks after the push. Cost: none. */
	private static final int UNDER_WAY = 100;
	/** Derived: an order takes 252 ticks. In a row they make more in 10 of them than there is room for, 320 bricks. */
	private static final int HELD = 2600;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		TestWorldSave save = SavedDesign.write(ctx, PROJECT);
		SortedMap<Item, Integer> left;
		try (TestSingleplayerContext world = save.open()) {
			var server = world.getServer();
			load(server);
			same("survival normal", server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().gameMode.getGameModeForPlayer().getName()
				+ " " + s.overworld().getDifficulty().getSerializedName()), "how the player lives");
			SortedMap<Item, Integer> before = stock(server);
			ctx.waitTicks(IDLE);
			same(before, stock(server), "what is there while nobody uses it");
			tooLittleStone(ctx, server, before);
			mixed(server, stock(server));
			order(ctx, server);
			push(server);
			ctx.waitTicks(UNDER_WAY);
			same(true, lying(server) > 0, "bricks float when the world is closed");
			left = stock(server);
		}
		// The game has written the world itself now, with the machines in another order and at rest.
		try (TestSingleplayerContext world = save.open()) {
			var server = world.getServer();
			load(server);
			ctx.waitTicks(ORDER);
			same(asStone(left), asStone(stock(server)), "what is there after the world was closed in the middle of an order");
			order(ctx, server);
			iron(server);
			noRoom(ctx, server);
		}
	}

	/** One stone alone would become a button, and two a pressure plate. */
	private static void tooLittleStone(ClientGameTestContext ctx, TestServerContext server, SortedMap<Item, Integer> before) {
		put(server, STONE, Items.STONE, 10);
		ctx.waitTicks(IDLE);
		push(server);
		ctx.waitTicks(ORDER);
		SortedMap<Item, Integer> wanted = new TreeMap<>(before);
		wanted.put(Items.STONE, 2);
		wanted.put(Items.STONE_BRICKS, 8);
		same(wanted, stock(server), "what is there after a push of the button with 10 stone");
	}

	/** Bricks that lie around for five minutes disappear, so none may be made that the barrel and the hopper before it cannot take. */
	private static void noRoom(ClientGameTestContext ctx, TestServerContext server) {
		put(server, BRICKS, Items.STONE_BRICKS, CHEST * BATCH);
		put(server, STONE, Items.STONE, CHEST * BATCH);
		SortedMap<Item, Integer> before = stock(server);
		for (int ticks = 0; ticks < HELD; ticks += PUSHED) {
			push(server);
			ctx.waitTicks(PUSHED);
		}
		ctx.waitTicks(IDLE);
		same(0, lying(server), "bricks that lie around when the barrel is full");
		same(asStone(before), asStone(stock(server)), "what is there after orders without room");
	}

	/** About as much as a player can carry, in stacks of any size and in any order. */
	private static void mixed(TestServerContext server, SortedMap<Item, Integer> before) {
		pour(server, 1, Map.of(Items.COBBLESTONE, 500, Items.SAND, 350, Items.RAW_IRON, 250, Items.BAMBOO_PLANKS, 800, Items.DIRT, 90, Items.STICK, 9,
			Items.IRON_PICKAXE, 2));
		finish(server, Map.of(GLASS, 350, IRON, 250, REST, 101), before, Map.of(Items.STONE, 500, Items.GLASS, 350, Items.IRON_INGOT, 250, Items.DIRT, 90,
			Items.STICK, 9, Items.IRON_PICKAXE, 2));
	}

	/**
	 * Only one kind, which gives all the work to the bank that gets its fuel last. Without its reserve each of its furnaces needs more fuel than it
	 * has, so the new one must reach them all. That is as much as they burn and hold, and what the other banks have burnt before.
	 */
	private static void iron(TestServerContext server) {
		server.runOnServer(s -> BlockPos.betweenClosed(IRON_FUEL, IRON_FUEL.east(FURNACES - 1))
			.forEach(hopper -> ((Container) s.overworld().getBlockEntity(hopper)).setItem(0, ItemStack.EMPTY)));
		SortedMap<Item, Integer> before = stock(server);
		pour(server, 2, Map.of(Items.RAW_IRON, 700, Items.BAMBOO_PLANKS, 1200));
		finish(server, Map.of(IRON, 950), before, Map.of(Items.IRON_INGOT, 700));
	}

	private static void order(ClientGameTestContext ctx, TestServerContext server) {
		for (int i = 0; i < 2; i++) {
			int before = server.computeOnServer(s -> count(s.overworld(), BRICKS));
			push(server);
			ctx.waitTicks(ORDER);
			same(before + BATCH, server.computeOnServer(s -> count(s.overworld(), BRICKS)), "bricks after a push of the button");
		}
	}

	private static void push(TestServerContext server) {
		server.runOnServer(s -> {
			var state = s.overworld().getBlockState(BUTTON);
			((ButtonBlock) state.getBlock()).press(state, s.overworld(), BUTTON, null);
		});
	}

	/** Fills a container with so many of an item, in place of what was in it. */
	private static void put(TestServerContext server, BlockPos place, Item item, int count) {
		server.runOnServer(s -> {
			var container = (Container) s.overworld().getBlockEntity(place);
			for (int slot = 0, more = count; slot < container.getContainerSize(); slot++) {
				int size = Math.min(more, BATCH);
				container.setItem(slot, new ItemStack(item, size));
				more -= size;
			}
		});
	}

	/** The same with each brick as the stone that it was made of. */
	private static SortedMap<Item, Integer> asStone(SortedMap<Item, Integer> stock) {
		SortedMap<Item, Integer> result = new TreeMap<>(stock);
		result.merge(Items.STONE, result.getOrDefault(Items.STONE_BRICKS, 0), Integer::sum);
		result.remove(Items.STONE_BRICKS);
		return result;
	}

	/** Waits until as much lies in these containers as should, and compares what there is altogether. */
	private static void finish(TestServerContext server, Map<BlockPos, Integer> places, SortedMap<Item, Integer> before, Map<Item, Integer> made) {
		SortedMap<Item, Integer> wanted = new TreeMap<>(before);
		made.forEach((item, count) -> wanted.merge(item, count, Integer::sum));
		int stone = wanted.getOrDefault(Items.STONE, 0);
		try {
			server.waitFor(s -> places.entrySet().stream().allMatch(place -> count(s.overworld(), place.getKey()) == place.getValue())
				&& stock(s.overworld()).getOrDefault(Items.STONE, 0) == stone, DONE);
		} catch (AssertionError e) {
			throw new AssertionError("still not done: " + stock(server) + " instead of " + wanted, e);
		}
		SortedMap<Item, Integer> found = stock(server);
		// The furnaces have burnt some of it.
		found.remove(Items.BAMBOO_PLANKS);
		wanted.remove(Items.BAMBOO_PLANKS);
		same(wanted, found, "what is there once all is smelted");
	}

	private static void pour(TestServerContext server, long seed, Map<Item, Integer> goods) {
		Random random = new Random(seed);
		List<ItemStack> stacks = new ArrayList<>();
		goods.entrySet().stream().sorted(Map.Entry.comparingByKey((a, b) -> a.toString().compareTo(b.toString()))).forEach(entry -> {
			int limit = new ItemStack(entry.getKey()).getMaxStackSize();
			for (int left = entry.getValue(), size; left > 0; left -= size) {
				size = Math.min(left, Math.min(limit, random.nextInt(40, 65)));
				stacks.add(new ItemStack(entry.getKey(), size));
			}
		});
		Collections.shuffle(stacks, random);
		same(true, stacks.size() <= 2 * CHEST, "the chest holds " + stacks.size() + " stacks");
		server.runOnServer(s -> {
			for (int i = 0; i < stacks.size(); i++) {
				((Container) s.overworld().getBlockEntity(INPUT_WEST.east(i / CHEST))).setItem(i % CHEST, stacks.get(i));
			}
		});
	}

	private static void same(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected " + expected + ", got " + actual);
	}

	/** Loads the whole line. No animal lays an egg into it, and no monster leaves something there. */
	private static void load(TestServerContext server) {
		server.runCommand("gamerule spawn_mobs false");
		server.runOnServer(s -> StreamSupport.stream(s.overworld().getAllEntities().spliterator(), false).filter(Mob.class::isInstance).toList()
			.forEach(Entity::discard));
		server.runOnServer(s -> chunks().forEach(chunk -> s.overworld().setChunkForced(chunk.x(), chunk.z(), true)));
	}

	private static Stream<ChunkPos> chunks() {
		return ChunkPos.rangeClosed(ChunkPos.containing(CORNER), ChunkPos.containing(FAR));
	}

	private static int count(ServerLevel level, BlockPos place) {
		int count = 0;
		for (ItemStack stack : (Container) level.getBlockEntity(place)) count += stack.getCount();
		return count;
	}

	private static SortedMap<Item, Integer> stock(TestServerContext server) {
		return server.computeOnServer(s -> stock(s.overworld()));
	}

	/** All items in the containers of the line and on the ground around it. */
	private static SortedMap<Item, Integer> stock(ServerLevel level) {
		SortedMap<Item, Integer> found = new TreeMap<>((a, b) -> a.toString().compareTo(b.toString()));
		chunks().forEach(chunk -> {
			for (BlockEntity entity : level.getChunk(chunk.x(), chunk.z()).getBlockEntities().values()) {
				if (!(entity instanceof Container container)) continue;
				for (ItemStack stack : container) if (!stack.isEmpty()) found.merge(stack.getItem(), stack.getCount(), Integer::sum);
			}
		});
		for (ItemStack stack : ground(level)) found.merge(stack.getItem(), stack.getCount(), Integer::sum);
		return found;
	}

	private static int lying(TestServerContext server) {
		return server.computeOnServer(s -> ground(s.overworld()).stream().mapToInt(ItemStack::getCount).sum());
	}

	private static List<ItemStack> ground(ServerLevel level) {
		return level.getEntitiesOfClass(ItemEntity.class, AABB.encapsulatingFullBlocks(CORNER, FAR).inflate(8)).stream().map(ItemEntity::getItem).toList();
	}
}
