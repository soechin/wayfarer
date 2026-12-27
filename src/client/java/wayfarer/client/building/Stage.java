package wayfarer.client.building;

/** Which blocks may be placed. Only when none of one stage can be placed from anywhere, it is the turn of the next one. */
enum Stage {
	/** All of them, but only those of the lowest layer that is not finished when there are too few blocks for the rest. */
	LOWEST,
	/** Those of all layers in that case, too, because some hang from what is above them. */
	ANY,
	/** Those that close a way as well, but only from where the player can still get away from the building, and to all of the others. */
	LEAVING_A_WAY_OUT,
	/** The same above others that are still to come. */
	EARLY,
	/** The same when that hides others that can still be placed, or parts them from these. */
	CUTTING_OFF,
	/** Those that close the last way out, too, one layer after the other, because a closed way can also be the one to what is still to be placed. */
	CLOSED_IN,
	/** The same with all layers. */
	CLOSED_IN_ANY;

	/** Whether a block may be placed that does this to others. */
	boolean allows(Others.Cut cut) {
		return switch (cut) {
			case NOTHING -> true;
			case EARLY -> compareTo(EARLY) >= 0;
			case SOME -> compareTo(CUTTING_OFF) >= 0;
			case LACKING -> false;
		};
	}

	/** Whether the way out does not matter any more. */
	boolean closesAll() {
		return this == CLOSED_IN || this == CLOSED_IN_ANY;
	}
}
