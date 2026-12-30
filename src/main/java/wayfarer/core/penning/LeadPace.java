package wayfarer.core.penning;

import wayfarer.core.control.WaitLimits;

/** Goes at the pace of an animal on a lead, one game tick at a time. */
public final class LeadPace {
	public enum State {
		/** Go on. */
		WALK,
		/** Stand still until the lead is slack again. */
		WAIT,
		/** It does not come: go back to it, and then on. */
		FETCH,
		/** It does not come, however often the player went back. */
		GIVE_UP
	}

	/** Design choice: an animal that has come less than that closer in {@link WaitLimits#BLOCKED} does not come. Cost: the player goes back to a slow one. */
	private static final double CLOSER = 0.5;
	/** Design choice: how close they go when they fetch it. Derived: at 2 blocks it no longer comes at all ({@link Enclosure#FOLLOWS}), and a block is one step. */
	private static final double FETCHED = Enclosure.FOLLOWS + 1;
	/** Design choice: how often they go back in one walk. Cost: what is stuck for good is given up only after that. */
	static final int MOST_FETCHES = 3;

	private State state = State.WALK;
	private double nearest;
	private int waited;
	private int fetches;

	/**
	 * What to do in this tick.
	 *
	 * @param distance how far the animal is, as the lead measures it
	 * @param taut     from which distance on the lead is taut: then the animal no longer walks by itself but is pulled
	 */
	public State tick(double distance, double taut) {
		state = switch (state) {
			case WALK -> distance > taut ? waiting(distance) : State.WALK;
			case WAIT -> distance <= taut ? State.WALK : stillWaiting(distance);
			case FETCH -> distance <= FETCHED ? State.WALK : State.FETCH;
			case GIVE_UP -> State.GIVE_UP;
		};
		return state;
	}

	private State waiting(double distance) {
		nearest = distance;
		waited = 0;
		return State.WAIT;
	}

	private State stillWaiting(double distance) {
		if (nearest - distance >= CLOSER) return waiting(distance);
		if (++waited <= WaitLimits.BLOCKED) return State.WAIT;
		return ++fetches > MOST_FETCHES ? State.GIVE_UP : State.FETCH;
	}
}
