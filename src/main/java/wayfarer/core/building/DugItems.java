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
}
