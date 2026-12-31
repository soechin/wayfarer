package wayfarer.core.road;

/** Why a road does not dig or place a block somewhere. */
public enum Obstacle {
	/** There is water or lava in or beside the block to dig, which would flow out, or it flows where a floor has to go. */
	FLUID,
	/** What is there is not known yet. */
	NOT_LOADED,
	/** A player may have put the block there, see {@link NaturalBlocks}. */
	NOT_NATURAL,
	/** Nothing the player carries breaks the block in a reasonable time. */
	UNBREAKABLE,
	/** Something loose, such as gravel, would come down on the player or go away under them. */
	LOOSE,
	/** Dragon's breath is there. */
	BREATH,
	/** There is no floor, and the player carries too few blocks to place one. */
	NO_BLOCKS
}
