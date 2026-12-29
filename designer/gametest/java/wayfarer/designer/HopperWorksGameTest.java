package wayfarer.designer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The machines of the hopper works, in the save that {@code designer.py world} writes: bamboo that cuts itself, crafters that hand on to each other,
 * and one that needs two ingredients. A crafter makes whatever its slots hold, so what counts is that nothing else than hoppers comes out.
 */
public class HopperWorksGameTest implements FabricClientGameTest {
	private static final String PROJECT = "hopper-works";
	/** Where the README puts the northwest corner, so that the entrance is at X=0, Z=0. */
	private static final BlockPos CORNER = new BlockPos(-44, 64, -13);
	private static final Works WORKS = new Works(CORNER, CORNER.offset(44, 14, 26));
	private static final BlockPos INPUT = CORNER.offset(26, 10, 2);
	private static final BlockPos REST = CORNER.offset(26, 1, 8);
	private static final BlockPos CHESTS = CORNER.offset(32, 2, 17);
	/** The crafters that make blocks of bamboo and planks. */
	private static final BlockPos BLOCKS = CORNER.offset(21, 5, 13);
	private static final BlockPos SAW = CORNER.offset(22, 5, 13);
	/** The hoppers behind the saw, those that bring the iron to the crafter for hoppers, and those behind that one. */
	private static final List<BlockPos> PLANKS = IntStream.rangeClosed(23, 32).mapToObj(x -> CORNER.offset(x, 5, 13)).toList();
	private static final List<BlockPos> IRON = IntStream.rangeClosed(29, 32).mapToObj(x -> CORNER.offset(x, 3, 12)).toList();
	private static final List<BlockPos> MADE = IntStream.rangeClosed(34, 40).mapToObj(x -> CORNER.offset(x, 2, 17)).toList();
	private static final BlockPos LAST = CORNER.offset(40, 1, 17);
	private static final BlockPos HOPPERS = CORNER.offset(41, 1, 17);
	/** The slot in the middle of the ring of planks, which a click has closed. */
	private static final int MIDDLE = 4;
	private static final int BARREL = 27 * Works.STACK;
	private static final int ROW = 5 * Works.STACK;
	/** Vanilla: the recipes of the game. */
	private static final int PLANKS_EACH = 8;
	private static final int IRON_EACH = 5;
	/** Design choice: redstone settles within a second, and nothing may move before a player comes. Cost: none that one notices. */
	private static final int IDLE = 200;
	/** Design choice: some of the hoppers are made then, and one is under way, when the world is closed. Cost: none. */
	private static final int UNDER_WAY = 333;
	private static final int SOME = 20;
	/** Measured: the works makes a hopper in 70 ticks out of what lies ready. Design choice: three times as long. Cost: it fails that late. */
	private static final int READY = 210 * SOME;
	/** Design choice: 20 times as fast as vanilla, which makes a hopper in 1800 ticks. Cost: the furnace and not the bamboo sets the pace. */
	private static final int GROWTH = 60;
	private static final int GROWN = 10;
	/** Derived: the furnace gets an iron in 112 ticks, which are 5600 for 10 hoppers. Design choice: three times as long. Cost: it fails that late. */
	private static final int DONE = 17_000;
	private static final int STONES = 10;
	/** Derived: a crafter fires once in 20 ticks, so it uses up a stack in 1280 when nothing holds it. */
	private static final int HELD = 1500;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		TestWorldSave save = SavedDesign.write(ctx, PROJECT);
		SortedMap<Item, Integer> wanted;
		try (TestSingleplayerContext world = save.open()) {
			var server = world.getServer();
			server.runCommand("gamerule random_tick_speed 0");
			WORKS.load(server);
			SortedMap<Item, Integer> before = WORKS.stock(server);
			ctx.waitTicks(IDLE);
			Works.same(before, WORKS.stock(server), "what is there while nothing grows");
			tooLittleIron(ctx, server);
			wanted = stocked(server);
			ctx.waitTicks(UNDER_WAY);
			int made = made(server);
			Works.same(true, made > 0 && made < SOME, made + " hoppers are made when the world is closed");
		}
		// The game has written the world itself now, with the machines in another order and at work.
		try (TestSingleplayerContext world = save.open()) {
			var server = world.getServer();
			WORKS.load(server);
			await(server, SOME, READY);
			ctx.waitTicks(IDLE);
			Works.same(wanted, WORKS.stock(server), "what is there after all planks and iron were used");
			server.runCommand("gamerule random_tick_speed " + GROWTH);
			grown(server);
			noRoom(ctx, server);
		}
	}

	/** Without the fifth iron no chest may come, either, because it would lie in one of the slots for iron. */
	private static void tooLittleIron(ClientGameTestContext ctx, TestServerContext server) {
		planks(server, 1);
		Works.put(server, IRON.getFirst(), Items.IRON_INGOT, IRON_EACH - 1);
		SortedMap<Item, Integer> before = WORKS.stock(server);
		ctx.waitTicks(IDLE);
		Works.same(before, WORKS.stock(server), "what is there while an iron is missing");
	}

	/** Lays out as much as some hoppers need together with what is there already, and tells what must be left. */
	private static SortedMap<Item, Integer> stocked(TestServerContext server) {
		SortedMap<Item, Integer> wanted = WORKS.stock(server);
		planks(server, SOME);
		wanted.merge(Items.BAMBOO_PLANKS, -PLANKS_EACH, Integer::sum);
		Works.put(server, IRON.getFirst(), Items.IRON_INGOT, IRON_EACH * SOME - wanted.remove(Items.IRON_INGOT));
		wanted.put(Items.HOPPER, SOME);
		return wanted;
	}

	/** From raw iron and growing bamboo to hoppers. Whatever is not iron must go elsewhere. */
	private static void grown(TestServerContext server) {
		int iron = iron(WORKS.stock(server)) + IRON_EACH * GROWN + STONES;
		server.runOnServer(s -> {
			var chest = (Container) s.overworld().getBlockEntity(INPUT);
			chest.setItem(0, new ItemStack(Items.COBBLESTONE, STONES));
			chest.setItem(1, new ItemStack(Items.RAW_IRON, IRON_EACH * GROWN + STONES));
		});
		await(server, SOME + GROWN, DONE);
		SortedMap<Item, Integer> found = WORKS.stock(server);
		Works.same(iron, iron(found), "iron in all its forms");
		Works.same(STONES, server.computeOnServer(s -> Works.count(s.overworld(), REST)), "stones in the barrel for the rest");
		onlyKnown(found);
	}

	/**
	 * What lies around for five minutes disappears. That may happen to bamboo, which grows again, and to nothing else. Each crafter has work for all the
	 * time and no room for what it would make.
	 */
	private static void noRoom(ClientGameTestContext ctx, TestServerContext server) {
		Works.put(server, HOPPERS, Items.HOPPER, BARREL);
		Works.put(server, LAST, Items.HOPPER, ROW);
		rest(MADE).forEach(place -> Works.put(server, place, Items.HOPPER, ROW));
		rest(PLANKS).forEach(place -> Works.put(server, place, Items.BAMBOO_PLANKS, ROW));
		Works.put(server, BLOCKS, Items.BAMBOO, 9 * Works.STACK);
		server.runOnServer(s -> ((Container) s.overworld().getBlockEntity(SAW)).setItem(0, new ItemStack(Items.BAMBOO_BLOCK, Works.STACK)));
		planks(server, Works.STACK);
		Works.put(server, IRON.getFirst(), Items.IRON_INGOT, ROW);
		// As in play, the first hopper behind a crafter fills up last, when the ones after it have stopped the crafter.
		ctx.waitTicks(IDLE);
		Works.put(server, MADE.getFirst(), Items.HOPPER, ROW);
		Works.put(server, PLANKS.getFirst(), Items.BAMBOO_PLANKS, ROW);
		int before = made(server);
		ctx.waitTicks(HELD);
		Works.same(before, made(server), "hoppers while there is no room for more");
		Set<Item> lying = server.computeOnServer(s -> WORKS.ground(s.overworld())).stream().map(ItemStack::getItem)
			.filter(item -> item != Items.BAMBOO).collect(Collectors.toSet());
		Works.same(Set.of(), lying, "what lies around besides bamboo");
		onlyKnown(WORKS.stock(server));
		Works.put(server, HOPPERS, Items.AIR, 0);
		await(server, before - BARREL + GROWN, DONE);
		onlyKnown(WORKS.stock(server));
	}

	private static List<BlockPos> rest(List<BlockPos> row) {
		return row.subList(1, row.size());
	}

	private static void planks(TestServerContext server, int each) {
		server.runOnServer(s -> {
			var crafter = (Container) s.overworld().getBlockEntity(CHESTS);
			for (int slot = 0; slot < crafter.getContainerSize(); slot++) {
				if (slot != MIDDLE) crafter.setItem(slot, new ItemStack(Items.BAMBOO_PLANKS, each));
			}
		});
	}

	private static void await(TestServerContext server, int hoppers, int limit) {
		try {
			server.waitFor(s -> WORKS.stock(s.overworld()).getOrDefault(Items.HOPPER, 0) >= hoppers, limit);
		} catch (AssertionError e) {
			throw new AssertionError("still not " + hoppers + " hoppers: " + WORKS.stock(server), e);
		}
	}

	private static int made(TestServerContext server) {
		return WORKS.stock(server).getOrDefault(Items.HOPPER, 0);
	}

	private static int iron(Map<Item, Integer> stock) {
		return stock.getOrDefault(Items.RAW_IRON, 0) + stock.getOrDefault(Items.IRON_INGOT, 0) + IRON_EACH * stock.getOrDefault(Items.HOPPER, 0);
	}

	/** A single plank would become a button, for example, and a chest that comes too early a chest with something in it. */
	private static void onlyKnown(SortedMap<Item, Integer> stock) {
		SortedMap<Item, Integer> other = new TreeMap<>(stock);
		other.keySet().removeAll(Set.of(Items.BAMBOO, Items.BAMBOO_BLOCK, Items.BAMBOO_PLANKS, Items.CHEST, Items.RAW_IRON, Items.IRON_INGOT,
			Items.HOPPER, Items.PAPER, Items.COBBLESTONE));
		Works.same(Map.of(), other, "what the works made besides hoppers");
	}
}
