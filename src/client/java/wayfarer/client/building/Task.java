package wayfarer.client.building;

import wayfarer.core.nav.Pos;

/**
 * One thing to do at a place.
 *
 * @param item   id of the item to place there, or null when nothing of the design is placed
 * @param target for a helper block, the place that it is for; otherwise null
 * @param sets   whether the block is there already, and is only to be set, such as the delay of a repeater
 */
record Task(Pos pos, String item, Pos target, boolean sets) {
	static Task placing(Pos pos, String item) {
		return new Task(pos, item, null, false);
	}

	/** For a plant. */
	static Task digging(Pos pos) {
		return new Task(pos, null, null, false);
	}

	static Task setting(Pos pos) {
		return new Task(pos, null, null, true);
	}

	/** Whether it brings a block of the design. */
	boolean builds() {
		return item != null;
	}

	/** A helper block, for which {@link Helpers} choose the item. */
	static Task helping(Pos pos, Pos target) {
		return new Task(pos, null, target, false);
	}

	boolean digs() {
		return item == null && target == null && !sets;
	}

	/** Whether the player does something to what is in the place, for which they stand upright, rather than bring something to it. */
	boolean isOnBlock() {
		return digs() || sets;
	}
}
