package wayfarer.core.building;

import wayfarer.core.mining.Lode;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.NaturalBlocks;

import java.util.Optional;
import java.util.Set;

/** What comes of digging a natural block, so that the player stops before the inventory has no room for it. */
public final class DugItems {
	/** Vanilla (loot tables of the blocks): those of the ground and the rock that drop something else than themselves, or sometimes. */
	private static final Set<String> VARY = Set.of("gravel", "clay", "snow", "snow_block", "powder_snow", "sculk_vein", "glowstone", "amethyst_cluster");

	/**
	 * Derived: an item that lies there vanishes after 6,000 ticks (vanilla {@code ItemEntity.LIFETIME}). Picked up when it has lain there for as long as one
	 * call takes, it still has 3,200 left, which is 160 seconds for the time between two calls and for the way to it. So work that one call finishes is not
	 * held up. Cost: in longer work the player goes around the whole place about once in each further call.
	 */
	static final int SAVED_AFTER = WorkProgress.MAX_TICKS;

	private DugItems() {
	}

	/**
	 * The id of the item that the block with this id drops without silk touch, or none for one that drops now this and now that, or several, such as leaves,
	 * grass and gravel.
	 */
	public static Optional<String> of(String id) {
		Lode lode = Lode.of(id);
		if (lode != null) return Optional.of(lode.drop());
		boolean always = (NaturalBlocks.GROUND.contains(id) || NaturalBlocks.STONE.contains(id)) && !VARY.contains(id);
		return always ? Optional.of(FloorBlocks.like(id)) : Optional.empty();
	}

	/** Whether to pick up an item before anything else is done, because it has lain there for so many ticks. */
	public static boolean vanishesSoon(int age) {
		return age >= SAVED_AFTER;
	}
}
