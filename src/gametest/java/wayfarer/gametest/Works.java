package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** The machines between two corners of a world, and what lies in them and around them. */
record Works(BlockPos corner, BlockPos far) {
	static final int STACK = 64;

	static void same(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected " + expected + ", got " + actual);
	}

	/** Loads all of it. No animal lays an egg into it, and no monster leaves something there. */
	void load(TestServerContext server) {
		server.runCommand("gamerule spawn_mobs false");
		server.runOnServer(s -> StreamSupport.stream(s.overworld().getAllEntities().spliterator(), false).filter(Mob.class::isInstance).toList()
			.forEach(Entity::discard));
		server.runOnServer(s -> chunks().forEach(chunk -> s.overworld().setChunkForced(chunk.x(), chunk.z(), true)));
	}

	/** Fills a container with so many of an item, in place of what was in it. */
	static void put(TestServerContext server, BlockPos place, Item item, int count) {
		server.runOnServer(s -> {
			var container = (Container) s.overworld().getBlockEntity(place);
			for (int slot = 0, more = count; slot < container.getContainerSize(); slot++) {
				int size = Math.min(more, STACK);
				container.setItem(slot, new ItemStack(item, size));
				more -= size;
			}
		});
	}

	static int count(ServerLevel level, BlockPos place) {
		int count = 0;
		for (ItemStack stack : (Container) level.getBlockEntity(place)) count += stack.getCount();
		return count;
	}

	SortedMap<Item, Integer> stock(TestServerContext server) {
		return server.computeOnServer(s -> stock(s.overworld()));
	}

	/** All items in the containers and on the ground around them. */
	SortedMap<Item, Integer> stock(ServerLevel level) {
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

	/** What lies around in no container. */
	List<ItemStack> ground(ServerLevel level) {
		return level.getEntitiesOfClass(ItemEntity.class, AABB.encapsulatingFullBlocks(corner, far).inflate(8)).stream().map(ItemEntity::getItem).toList();
	}

	private Stream<ChunkPos> chunks() {
		return ChunkPos.rangeClosed(ChunkPos.containing(corner), ChunkPos.containing(far));
	}
}
