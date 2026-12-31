package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;

/**
 * Follows how the player tells a pet to sit down or to get up, one game tick at a time. Vanilla: a click changes the order that the pet has into the other one,
 * and the client is told only whether it sits ({@code TamableAnimal.orderedToSit}, {@code DATA_FLAGS_ID}). That can differ: a cat sits down on a chest by itself, and
 * a pet that was told to sit in water waits for the shore. Then the first click takes that order back or gives it, and nothing is to be seen. So after a while the player
 * clicks once more.
 */
public final class OrderProgress {
	public enum State {
		/** Aim at the pet and click. */
		CLICKING,
		/** Wait for what the pet does. */
		WAITING,
		DONE,
		/** It did not do it. The clicks have cancelled each other out, so it has the order that it had. */
		GIVEN_UP,
		/** No click was possible for as long as the player waits for one. */
		BLOCKED
	}

	/** Derived: one for each of the two orders that it can have. */
	private static final int CLICKS = 2;
	/** Vanilla: that long after a mob has hurt its owner, a pet less than 12 blocks away does not sit down ({@code SitWhenOrderedToGoal.canUse}, {@code LivingEntity.baseTick}). */
	private static final int OWNER_IS_HURT = 100;

	private final int patience;
	private int blocked;
	private int clicks;
	private boolean waiting;
	private int waited;

	public OrderProgress(PetOrder order) {
		patience = patience(order);
	}

	private static int patience(PetOrder order) {
		return WaitLimits.REACTION + (order == PetOrder.SIT ? OWNER_IS_HURT : 0);
	}

	/** Derived: the most game ticks from the first {@link #tick} to the end. */
	public static int maxTicks(PetOrder order) {
		return WaitLimits.BLOCKED + CLICKS * (patience(order) + 1);
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the last click was made
	 * @param obeys   whether the pet does what it is told
	 */
	public State tick(boolean clicked, boolean obeys) {
		if (!waiting) {
			if (!clicked) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.CLICKING;
			waiting = true;
			waited = 0;
			clicks++;
		}
		if (obeys) return State.DONE;
		if (++waited <= patience) return State.WAITING;
		waiting = false;
		return clicks < CLICKS ? State.CLICKING : State.GIVEN_UP;
	}
}
