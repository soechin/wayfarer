package wayfarer.core.using;

import wayfarer.core.control.WaitLimits;

/**
 * Follows one gold ingot, one game tick at a time: from the click on a piglin until that has looked at it. There is one click only, whatever
 * comes of it, so a piglin never gets more ingots than it was meant to.
 */
public final class GiftProgress {
	public enum State {
		/** Aim at a piglin and click. */
		CLICKING,
		/** Wait for the server, or for the piglin. */
		WAITING,
		/** The server says that the piglin has taken it, which is told once. */
		TAKEN,
		/** The piglin does not look at it any more: what it has thrown for it is there now, or there is nothing. */
		ANSWERED,
		/** No click was possible for a while: something is in the way. */
		BLOCKED,
		/** The piglin did not take it. Vanilla does not say so. */
		REFUSED,
		/** The piglin looks at it far too long. */
		UNANSWERED
	}

	/** What nobody knows yet about it when the call has to end. */
	public enum Open {
		NOTHING,
		/** Whether the piglin takes it. */
		TAKING,
		/** What the piglin throws for it. */
		ANSWER
	}

	/**
	 * Vanilla: the server tells that a mob holds something in that mob's next tick ({@code LivingEntity.detectEquipmentUpdates}), and that the
	 * inventory has one less at about the same time. Design choice: half a second, before one that does not hold it counts as done with it.
	 * Cost: when something hurts the piglin at once, so that it throws nothing, that is noticed as much later.
	 */
	static final int SHOWN = WaitLimits.SECOND / 2;
	/**
	 * Vanilla: a piglin looks at gold for 119 ticks ({@code PiglinAi.ADMIRE_DURATION}). Design choice: twice that, for a server that is slow.
	 * Cost: none on one that is not.
	 */
	static final int LONGEST_LOOK = 2 * 119;
	/** Derived: the most game ticks from the first {@link #tick} to a final state. */
	public static final int MAX_TICKS = WaitLimits.BLOCKED + WaitLimits.UNCONFIRMED + 1 + LONGEST_LOOK + 1;

	private int blocked;
	private boolean sent;
	private int unconfirmed;
	private boolean taken;
	private int looking;

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked whether the click was made, and the server was told
	 * @param paid    whether the server says that the piglin has the ingot, or has had it
	 * @param holds   whether the piglin has it in its hand now
	 */
	public State tick(boolean clicked, boolean paid, boolean holds) {
		if (taken) return look(holds);
		sent |= clicked;
		if (!sent) return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.CLICKING;
		taken = paid;
		return taken ? State.TAKEN : ++unconfirmed > WaitLimits.UNCONFIRMED ? State.REFUSED : State.WAITING;
	}

	private State look(boolean holds) {
		if (++looking > SHOWN && !holds) return State.ANSWERED;
		return looking > LONGEST_LOOK ? State.UNANSWERED : State.WAITING;
	}

	public Open open() {
		return taken ? Open.ANSWER : sent ? Open.TAKING : Open.NOTHING;
	}
}
