package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Approach;

/** Follows a player who goes after an animal or a calm mob, one game tick at a time, and tells when to find a new way to it and when to let it go. */
public final class HuntProgress {
	public enum State {
		/** Go on as before. */
		GO_ON,
		/** Find a way to where the animal is now. */
		LOOK_AGAIN,
		/** It has taken too long. */
		GOT_AWAY
	}

	/** Design choice: how many blocks away it is at most for the player to set out, the same as for any other thing that a tool walks to. Cost: see there. */
	public static final int FARTHEST = Approach.MOST_BLOCKS;
	/**
	 * Design choice: only the time says when to give up. If it were how far away the animal is, one that is just near enough would be let go at its next step,
	 * although the player walks up to it meanwhile. It is enough to walk four times as far as {@link #FARTHEST} (derived: 32 blocks in 7.4 seconds), so for
	 * detours and for an animal that runs away, too. Cost: the AI waits this long for one that keeps running, and the player ends up away from where they were.
	 */
	static final int MAX_TICKS = 30 * WaitLimits.SECOND;
	/** Design choice: to look for a way takes a part of a tick, and the reach makes up for what an animal walks meanwhile. Cost: detours. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND;
	/** Design choice: less than the reach, so that the player still gets it at the end of the way. Cost: a last step may be missing there. */
	private static final double MOVED = 2;
	/** Design choice: an animal can be in a place that nobody can walk to for a moment, as when it jumps. Cost: the answer comes 2 seconds later. */
	private static final int MOST_WITHOUT_A_WAY = 3;

	private int ticks;
	private int sinceLook = BETWEEN_LOOKS;
	private int withoutAWay;

	/**
	 * What to do in this tick, in which the animal is out of reach.
	 *
	 * @param walking whether the player is on the way to it
	 * @param moved   how far it is from where it was when they looked for that way
	 */
	public State tick(boolean walking, double moved) {
		sinceLook++;
		if (++ticks > MAX_TICKS) return State.GOT_AWAY;
		if (sinceLook <= BETWEEN_LOOKS || walking && moved <= MOVED) return State.GO_ON;
		sinceLook = 0;
		return State.LOOK_AGAIN;
	}

	/** Has the player look for a new way in the next tick, because they have got past something and the old one has ended there. */
	public void lookAtOnce() {
		sinceLook = BETWEEN_LOOKS;
	}

	/** Takes note of whether there was a way; answers whether to leave this animal for another, because there was none several times in a row. */
	public boolean isCutOff(boolean found) {
		withoutAWay = found ? 0 : withoutAWay + 1;
		if (withoutAWay < MOST_WITHOUT_A_WAY) return false;
		withoutAWay = 0;
		return true;
	}
}
