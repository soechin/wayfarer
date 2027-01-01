package wayfarer.core.sleeping;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.sleeping.SleepRules.Refusal;

/** Follows a night in bed, one game tick at a time: from the click on the bed until the player is awake again. */
public final class SleepProgress {
	public enum State {
		/** Click on the bed. */
		CLICKING,
		/** Wait for what the server says, for the morning, or for the client to know that it is morning. */
		WAITING,
		/** The player has slept and is awake again, for whatever reason. */
		AWAKE,
		/** The server did not let the player sleep, and has said why. */
		REFUSED,
		/** The player lies in bed, but the night does not pass. They have to get up. */
		STILL_NIGHT,
		/** The player could not click for a while. */
		BLOCKED,
		/** The server did not answer the click. */
		UNCONFIRMED
	}

	/**
	 * Design choice: once enough players lie in bed, the night is over after 5 seconds (vanilla: {@code Player.SLEEP_DURATION}, 100 ticks), and this is as long
	 * again for a server that is slow. Cost: where the night never passes, the player lies there for so long in vain.
	 */
	public static final int NIGHT = 10 * WaitLimits.SECOND;
	/**
	 * Derived: the time of day that the replies tell as an event is read once in every tick, after the action. So the reply that comes with
	 * the player's waking up would still tell of the night, and has to wait for one tick.
	 */
	private static final int SETTLING = 1;
	/** Design choice: as long as a call may take. Cost: when others take longer, the player has to go to bed again. */
	public static final int MAX_TICKS = WaitLimits.LONGEST_CALL;
	/** Derived: for how long the player waits in bed for others, so that the night can still pass when they come at last, and the reply comes in time. */
	public static final int OTHERS = MAX_TICKS - WaitLimits.BLOCKED - WaitLimits.UNCONFIRMED - NIGHT - SETTLING - 1;

	private int blocked;
	private int waited;
	private int asleep;
	/** For how long enough players have lain in bed, as far as anybody knows. */
	private int enough;
	private int awake;

	/** Whether the player has lain in bed. */
	public boolean hasLain() {
		return asleep > 0;
	}

	/**
	 * What to do in this tick, from what the last one brought.
	 *
	 * @param clicked  whether the click has been sent
	 * @param refusal  what the server has said since then, or null
	 * @param sleeping whether the player lies in bed
	 * @param tooFew   whether the server has said that more have to sleep
	 */
	public State tick(boolean clicked, Refusal refusal, boolean sleeping, boolean tooFew) {
		if (sleeping) {
			asleep++;
			enough = tooFew ? 0 : enough + 1;
			return enough > NIGHT || tooFew && asleep > OTHERS || refusal == Refusal.NIGHT_STAYS ? State.STILL_NIGHT : State.WAITING;
		}
		if (asleep > 0) return ++awake > SETTLING ? State.AWAKE : State.WAITING;
		// The server says that the night stays just before the player lies down.
		if (refusal != null && refusal != Refusal.NIGHT_STAYS) return State.REFUSED;
		if (clicked) return ++waited > WaitLimits.UNCONFIRMED ? State.UNCONFIRMED : State.WAITING;
		return ++blocked > WaitLimits.BLOCKED ? State.BLOCKED : State.CLICKING;
	}
}
