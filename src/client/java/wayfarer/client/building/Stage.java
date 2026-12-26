package wayfarer.client.building;

/** Which blocks may be placed. Only when none of one stage can be placed from anywhere, it is the turn of the next one. */
enum Stage {
	/** Those of the lowest layers. */
	LOWEST,
	/** Those of all layers, because some hang from what is above them. */
	ANY,
	/** Those that close a way as well, but only from where the player can still get away from the building. */
	LEAVING_A_WAY_OUT,
	/** Those that close the last way out, too, one layer after the other, because a closed way can also be the one to what is still to be placed. */
	CLOSED_IN,
	/** The same with all layers. */
	CLOSED_IN_ANY;

	/** Whether the way out does not matter any more. */
	boolean closesAll() {
		return this == CLOSED_IN || this == CLOSED_IN_ANY;
	}
}
