package wayfarer.core.sailing;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.road.PickUp;

/** How long somebody rows on before they look for another way or give up. */
public final class RowProgress {
	/** What to do after a tick. */
	public enum Next {
		ROW,
		/** Look for the way again from here: something has got into it that was not there when it was found, or has taken the boat off it. */
		LOOK_AGAIN,
		/** Give up, because looking again has not helped either. */
		STUCK,
		/** End it here, because the time for one call is over. */
		TOO_LATE
	}

	/** Derived: also a boat that has stood still gets this far within 9 ticks, and after it has turned around on the spot within 27. */
	private static final double GAIN = 0.5;
	/** Design choice: who gets no farther for so long does not get away from anybody either. Derived: a little longer than it takes to turn around and begin. */
	private static final int HELD_UP = 3 * WaitLimits.SECOND / 2;
	/**
	 * Design choice: for how long a call goes on at most before it ends on the water. Derived: what is left of the longest call is enough to get out, to break the
	 * boat, to swim to it, to pick it up and to get ashore again, each with the longest that it may take. Cost: a boat that something holds up again and again ends on the way.
	 */
	private static final int LONGEST = WaitLimits.LONGEST_CALL - 3 * WaitLimits.UNCONFIRMED - WaitLimits.LANDING - SwimOut.MAX_TICKS - PickUp.MAX_TICKS;

	private int ticks;
	private double least = Double.POSITIVE_INFINITY;
	private int inVain;
	private boolean looked;

	/** @param before for how many ticks the call has gone on already */
	public RowProgress(int before) {
		ticks = before;
	}

	/** @param left how many blocks of the way are left */
	public Next tick(double left) {
		if (++ticks > LONGEST) return Next.TOO_LATE;
		if (left < least - GAIN) {
			least = left;
			inVain = 0;
			looked = false;
			return Next.ROW;
		}
		if (++inVain < WaitLimits.BLOCKED) return Next.ROW;
		if (looked) return Next.STUCK;
		looked = true;
		return Next.LOOK_AGAIN;
	}

	/** Takes note that the boat does not get back onto its way straight on. Answers whether to look for another way at once: a second time that helps only when it has got on in between. */
	public boolean isOffTheWay() {
		boolean first = !looked;
		looked = true;
		return first;
	}

	/** Takes note that they take another way from now on. @param left how many blocks it is long */
	public void changesTo(double left) {
		least = left;
		inVain = 0;
	}

	/** Whether they have not got any farther for a while. */
	public boolean isHeldUp() {
		return inVain >= HELD_UP;
	}
}
