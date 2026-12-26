package wayfarer.client.building;

import wayfarer.core.nav.Pos;

/**
 * One thing to do at a place.
 *
 * @param item   id of the item to place there, or null for a plant to dig
 * @param target for a helper block, the place that it is for; otherwise null
 */
record Task(Pos pos, String item, Pos target) {
	static Task placing(Pos pos, String item) {
		return new Task(pos, item, null);
	}

	static Task digging(Pos pos) {
		return new Task(pos, null, null);
	}

	/** Whether it is about a block of the design itself. */
	boolean builds() {
		return item != null;
	}

	/** A helper block, for which {@link Helpers} choose the item. */
	static Task helping(Pos pos, Pos target) {
		return new Task(pos, null, target);
	}

	boolean digs() {
		return item == null && target == null;
	}
}
