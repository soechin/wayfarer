package wayfarer.core.mining;

import wayfarer.core.nav.Pos;

/** The blocks around the player for one who digs a {@link Tunnel} to get one kind of ground or rock. */
public interface Rock {
	/** What a tunnel meets in the place of one block. */
	enum Spot {
		/** Nothing to dig: air, or what the player walks through. */
		FREE,
		/** A block of the kind that may be dug. */
		WANTED,
		/** Another block that may be dug. */
		OTHER,
		/** What has to stay, such as a block with lava beside it. */
		KEPT
	}

	Spot spot(Pos pos);

	/** Whether the block there is of the kind, whether it may be dug or not. That is much faster to tell than the {@link #spot}. */
	boolean isKind(Pos pos);

	/** Whether the player can stand on what is there. */
	boolean isFloor(Pos pos);

	/** Whether that is the floor of a cave or a tunnel, which has a roof above it, and not the open ground. */
	boolean isCaveFloor(Pos pos);
}
