package wayfarer.client.breaking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.core.breaking.Drops;

import java.util.List;

/** The items that lie or fly where those of a block can be. Client thread only. */
final class ItemsAround {
	/**
	 * Derived: an item starts at most 0.25 blocks from the middle, with at most 0.1 blocks a tick to a side (vanilla
	 * {@code Block.popResource} and the constructor of {@code ItemEntity}) and keeps 0.98 of its speed, so in
	 * {@link Drops#MAX_TICKS} it comes 2.8 blocks far. Up it comes less.
	 */
	private static final double SIDE = 3;
	/** Derived: how far it falls in that time, with 0.04 more speed a tick (vanilla {@code ItemEntity.getDefaultGravity}). */
	private static final double DOWN = 26;

	private ItemsAround() {
	}

	static List<Drops.Item> of(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(SIDE).expandTowards(0, SIDE - DOWN, 0)).stream()
			.map(e -> new Drops.Item(e.getId(), BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).toShortString(), e.getItem().getCount(),
				e.getX(), e.getY(), e.getZ(), e.onGround())).toList();
	}
}
