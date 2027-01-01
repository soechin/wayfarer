package wayfarer.core.control;

import wayfarer.core.hud.Phrase;

/**
 * What the player has done last of all that takes only a moment, such as stepping aside in a fight. None waits for its turn, because there are more of them in a second
 * than anybody reads: each takes the place of the one before. Client thread only.
 */
public final class LastMove {
	/** Design choice: how long it stays without another one, which is enough to read it. Cost: it is over by then. */
	static final int SHOWN = WaitLimits.SECOND;

	private Phrase move;
	private int left;

	void now(Phrase move) {
		this.move = move;
		left = SHOWN;
	}

	void tick() {
		if (left > 0) left--;
	}

	/** What the player does now has nothing to do with it any more. */
	public void forget() {
		left = 0;
	}

	/** What to show now, or null. */
	Phrase text() {
		return left == 0 ? null : move;
	}
}
