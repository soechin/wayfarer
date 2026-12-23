package wayfarer.core.road;

/** Why a road does not dig somewhere. */
public enum Obstacle {
	/** There is water or lava in or beside the block, which would flow out. */
	FLUID,
	/** What is there is not known yet. */
	NOT_LOADED,
	/** A player may have put the block there, see {@link NaturalBlocks}. */
	NOT_NATURAL,
	/** Nothing the player carries breaks the block in a reasonable time. */
	UNBREAKABLE,
	/** Something loose, such as gravel, would come down on the player or go away under them. */
	LOOSE
}
