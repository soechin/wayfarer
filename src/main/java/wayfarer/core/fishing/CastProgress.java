package wayfarer.core.fishing;

import wayfarer.core.control.WaitLimits;

/** Follows one cast, one game tick at a time: from taking the rod in hand until the line is in again. */
public final class CastProgress {
	/** What the player sees of the line. */
	public enum Line {
		/** There is no bobber. */
		NONE,
		FLYING,
		/** The bobber lies on a block. */
		ASHORE,
		/** The bobber is stuck in a mob or an item. */
		HOOKED,
		FLOATING,
		/** The bobber floats, and something bites. */
		BITING
	}

	public enum State {
		/** Press the use key to cast. */
		CASTING,
		WAITING,
		/** Press the use key to reel the line in. */
		REELING,
		/** The line is in, with whatever was on it. */
		IN,
		/** The bobber is gone, but nobody has reeled it in. */
		GONE,
		/** The player could not press the key for a while. */
		BLOCKED,
		/** The server did not do what the key is for. */
		UNCONFIRMED
	}

	/**
	 * Derived: the longest cast is in the air for 33 ticks on a level shore, and for 62 when the water is 12 blocks below. Design choice: as long
	 * as any answer of the server is waited for. Cost: the AI hears that much later of a bobber that hangs somewhere.
	 */
	private static final int FLIGHT = WaitLimits.UNCONFIRMED;
	/**
	 * Vanilla: the server tells every 5 ticks where a bobber is ({@code EntityTypes.FISHING_BOBBER}), and until then the client works it out by
	 * itself. Design choice: it counts as lying on a block after twice as many. Measured: on the server a bobber that lies there is on the ground
	 * only in every other tick, and now and then the client sees it the same way, so they need not follow each other. Cost: none that anybody
	 * notices.
	 */
	private static final int LYING = 10;
	/** Derived: the most game ticks from the one that asks to reel in to the one with a final state, as in the next one. */
	static final int REEL_TICKS = WaitLimits.BLOCKED + WaitLimits.UNCONFIRMED + 1;
	/** Derived: the most game ticks from the first one until the bobber is there. */
	static final int CAST_TICKS = WaitLimits.BLOCKED + WaitLimits.UNCONFIRMED + 1;

	private boolean out;
	private boolean landed;
	private boolean strayed;
	private boolean reeling;
	/** Whether the key was pressed, first to cast, then to reel in. It is never pressed twice for one: that would do the opposite. */
	private boolean pressed;
	private int blocked;
	private int unanswered;
	/** How long the bobber was out before it got into the water. */
	private int coming;
	/** How long it lay on a block since it was in the water last. */
	private int lying;

	/**
	 * What to do in this tick, from what the last one brought. A line that is out at the start, such as one of the player's own, is taken for one
	 * that was cast.
	 *
	 * @param made   whether the key was pressed that the last state asked for, and the server was told
	 * @param enough whether the line is to come in now, whatever is on it
	 */
	public State tick(Line line, boolean made, boolean enough) {
		pressed |= made;
		if (reeling) return line == Line.NONE ? State.IN : press(State.REELING);
		if (line == Line.NONE) return out ? State.GONE : press(State.CASTING);
		out = true;
		strayed = strays(line);
		if (line != Line.BITING && !strayed && !enough) return State.WAITING;
		reeling = true;
		pressed = false;
		blocked = 0;
		unanswered = 0;
		return press(State.REELING);
	}

	/** Whether the line came in, or has to, because the bobber was not in the water. */
	public boolean strayed() {
		return strayed;
	}

	private boolean strays(Line line) {
		if (line == Line.FLOATING || line == Line.BITING) {
			landed = true;
			lying = 0;
		}
		if (!landed) coming++;
		if (line == Line.ASHORE) lying++;
		return line == Line.HOOKED || lying > LYING || coming > FLIGHT;
	}

	private State press(State what) {
		if (pressed) return ++unanswered > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
		return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : what;
	}
}
