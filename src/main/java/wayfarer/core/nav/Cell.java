package wayfarer.core.nav;

import java.util.Set;

/** What one block space means for walking. */
public enum Cell {
	/** A full block: something to stand on, never to walk through. */
	SOLID,
	/** Nothing to collide with and nothing harmful: room for the player's body. */
	OPEN,
	/** Neither stood on nor walked through: liquids, partial blocks, and {@link #HAZARDS}. */
	AVOID,
	/** Not loaded on the client, so unknown. */
	UNLOADED;

	/**
	 * Block ids (without {@code minecraft:}) avoided whatever their shape. Vanilla: fire and soul fire burn, magma
	 * blocks hurt whoever stands on them, cobwebs trap, sweet berry bushes and wither roses hurt, powder snow sinks and
	 * freezes, and portals move the player to another dimension.
	 */
	public static final Set<String> HAZARDS = Set.of("fire", "soul_fire", "magma_block", "cobweb", "sweet_berry_bush",
		"wither_rose", "powder_snow", "nether_portal", "end_portal", "end_gateway");

	/**
	 * The one place that decides what a loaded block is.
	 *
	 * @param id            block id without {@code minecraft:}
	 * @param fluid         whether the block holds water or lava, including waterlogged blocks
	 * @param noCollision   whether its collision shape is empty
	 * @param fullCollision whether its collision shape is the whole block
	 */
	public static Cell of(String id, boolean fluid, boolean noCollision, boolean fullCollision) {
		if (fluid || HAZARDS.contains(id)) return AVOID;
		if (noCollision) return OPEN;
		return fullCollision ? SOLID : AVOID;
	}
}
