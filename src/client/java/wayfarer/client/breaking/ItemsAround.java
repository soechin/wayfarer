package wayfarer.client.breaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.breaking.Drops;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The items that lie or fly where those of a block, and of what comes off with it, can be. Client thread only. */
final class ItemsAround {
	/**
	 * Derived: an item starts at most 0.25 blocks from the middle, with at most 0.1 blocks a tick to a side (vanilla
	 * {@code Block.popResource} and the constructor of {@code ItemEntity}) and keeps 0.98 of its speed, so in
	 * {@link Drops#MAX_TICKS} it comes 2.8 blocks far. Up it comes less.
	 */
	private static final double SIDE = 3;
	/** Derived: how far it falls in that time, with 0.04 more speed a tick (vanilla {@code ItemEntity.getDefaultGravity}). */
	private static final double DOWN = 26;

	private final Level level;
	/** What comes off with the block, and drops only then. */
	private final Map<BlockPos, Block> comesOff = new HashMap<>();
	private final boolean alone;
	private final AABB area;

	/** Around the block at {@code pos}, before it breaks. */
	ItemsAround(Level level, BlockPos pos) {
		this.level = level;
		AABB places = new AABB(pos);
		List<BlockPos> goesWith = BlockSurroundings.goesWith(level, pos);
		alone = goesWith.size() == 1;
		for (BlockPos place : goesWith) {
			places = places.minmax(new AABB(place));
			BlockState state = level.getBlockState(place);
			if (!place.equals(pos) && !BlockSurroundings.falls(state)) comesOff.put(place, state.getBlock());
		}
		area = places.inflate(SIDE).expandTowards(0, SIDE - DOWN, 0);
	}

	/** Whether nothing else comes off or down with the block. */
	boolean alone() {
		return alone;
	}

	List<Drops.Item> items() {
		return level.getEntitiesOfClass(ItemEntity.class, area).stream()
			.map(e -> new Drops.Item(e.getId(), BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).toShortString(), e.getItem().getCount(),
				e.getX(), e.getY(), e.getZ(), e.onGround())).toList();
	}

	/** Whether something still has to come off, as vines do one after the other, or falls and can drop where it lands, like dripstone. */
	boolean moreToCome() {
		return comesOff.entrySet().stream().anyMatch(block -> level.getBlockState(block.getKey()).is(block.getValue()))
			|| !level.getEntitiesOfClass(FallingBlockEntity.class, area).isEmpty();
	}
}
