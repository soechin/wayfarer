package wayfarer.client.building;

/** Which blocks may be placed. Only when none of one stage can be placed from anywhere, it is the turn of the next one. */
enum Stage {
	/** All of them, but of a kind of which there are too few blocks only those of the lowest layer in which it is missing. */
	LOWEST,
	/** Those of all layers in that case, too, because some hang from what is above them. */
	ANY,
	/** Those that close a way as well, but only from where the player can still get away from the building, and to all of the others. */
	LEAVING_A_WAY_OUT,
	/** The same above others that are still to come. */
	EARLY,
	/** Those that close the player in, too, but only from where they still get at all of the others: whoever has to be closed in finishes the building first. */
	CLOSED_IN,
	/** Those that hide others that can still be placed, or part them from these, but close nobody in. */
	CUTTING_OFF,
	/** Those that do both. */
	CUTTING_OFF_CLOSED_IN;

	/** Whether a block may be placed that does this to others. */
	boolean allows(Others.Cut cut) {
		return switch (cut) {
			case NOTHING -> true;
			case EARLY -> compareTo(EARLY) >= 0;
			case SOME -> compareTo(CUTTING_OFF) >= 0;
			case LACKING -> false;
		};
	}

	/** Whether a block may close the last way out. */
	boolean closesIn() {
		return this == CLOSED_IN || this == CUTTING_OFF_CLOSED_IN;
	}
}
