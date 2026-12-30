package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.core.breaking.Drops;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The items that lie or fly where those of a block that breaks or changes, and of what comes off with it, can be. Client thread only. */
public final class ItemsAround {
	/**
	 * Derived: an item starts at most 0.25 blocks from the middle, with at most 0.1 blocks a tick to a side (vanilla
	 * {@code Block.popResource} and the constructor of {@code ItemEntity}) and keeps 0.98 of its speed, so in
	 * {@link Drops#MAX_TICKS} it comes 2.8 blocks far. Up it comes less.
	 */
	private static final double SIDE = 3;
	/**
	 * Derived: the same for one that starts in a full block that stays there. It is pushed out to the nearest free side with at most 0.3 blocks a tick (vanilla
	 * {@code Entity.moveTowardsClosestSpace}), and comes 8.3 blocks far from there. Measured: honeycomb that fell off a platform beside the beehive was 6.6
	 * blocks away after 47 ticks.
	 */
	private static final double PUSHED = 9;
	/** Derived: how far it falls in that time, with 0.04 more speed a tick (vanilla {@code ItemEntity.getDefaultGravity}). */
	private static final double DOWN = 26;

	private final Level level;
	/** What comes off with the block, and drops only then. */
	private final Map<BlockPos, Block> comesOff = new HashMap<>();
	private final boolean alone;
	private final AABB area;

	/**
	 * Around the block at {@code pos}, before it breaks or changes.
	 *
	 * @param goesWith the places that become empty then, with or without its own
	 */
	public ItemsAround(Level level, BlockPos pos, List<BlockPos> goesWith) {
		this.level = level;
		AABB places = new AABB(pos);
		alone = goesWith.stream().allMatch(pos::equals);
		for (BlockPos place : goesWith) {
			places = places.minmax(new AABB(place));
			BlockState state = level.getBlockState(place);
			if (!place.equals(pos) && !BlockSurroundings.falls(state)) comesOff.put(place, state.getBlock());
		}
		area = area(places);
	}

	/** Where the items of blocks can get that break in these places. */
	public static AABB area(AABB places) {
		return area(places, SIDE);
	}

	/** Where the items can get that a full block at {@code pos} drops while it stays there. */
	public static AABB areaOutOf(BlockPos pos) {
		return area(new AABB(pos), PUSHED);
	}

	private static AABB area(AABB places, double side) {
		return places.inflate(side, SIDE, side).expandTowards(0, SIDE - DOWN, 0);
	}

	/** Whether nothing else comes off or down with the block. */
	public boolean alone() {
		return alone;
	}

	/** Where the items can be. */
	public AABB area() {
		return area;
	}

	/** What the rules have to know about these. */
	public static List<Drops.Item> read(List<ItemEntity> items) {
		return items.stream().map(ItemsAround::read).toList();
	}

	public static Drops.Item read(ItemEntity item) {
		return new Drops.Item(item.getId(), BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toShortString(),
			item.getItem().getCount(), item.getX(), item.getY(), item.getZ(), item.onGround(), burns(item));
	}

	private static boolean burns(ItemEntity item) {
		// From above its own block, because right on the surface it is not in the lava yet.
		return !item.fireImmune() && (item.isInLava() || item.isOnFire() || BlockSurroundings.lavaBelow(item.level(), item.blockPosition().above()) != null);
	}

	/** Whether something still has to come off, as vines do one after the other, or falls and can drop where it lands, like dripstone. */
	public boolean moreToCome() {
		return comesOff.entrySet().stream().anyMatch(block -> level.getBlockState(block.getKey()).is(block.getValue()))
			|| !level.getEntitiesOfClass(FallingBlockEntity.class, area).isEmpty();
	}
}
