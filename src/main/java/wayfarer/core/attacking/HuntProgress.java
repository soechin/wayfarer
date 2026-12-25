package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.NearbyList;

/** Follows a player who goes after an animal, one game tick at a time, and tells when to find a new way to it and when to let it go. */
public final class HuntProgress {
	public enum State {
		/** Go on as before. */
		GO_ON,
		/** Find a way to where the animal is now. */
		LOOK_AGAIN,
		/** It has taken too long, or the animal is too far away from where it began. */
		GOT_AWAY
	}

	/**
	 * Design choice: as far as the AI is told of other mobs, so that the player stays where it knows its way around. Cost: an animal that runs
	 * farther needs another call. Measured: of 48 cows, sheep, pigs and chickens on open ground, 8 blocks away at first, 9 did.
	 */
	public static final int FARTHEST = NearbyList.RADIUS;
	/** Design choice: enough to walk four times across all of where it may be (derived: 32 blocks in 7.4 seconds). Cost: the AI waits this long for one that keeps running. */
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
	 * @param walking   whether the player is on the way to it
	 * @param moved     how far it is from where that way leads
	 * @param fromStart how far it is from where the player was at the start
	 */
	public State tick(boolean walking, double moved, double fromStart) {
		sinceLook++;
		if (++ticks > MAX_TICKS || fromStart > FARTHEST) return State.GOT_AWAY;
		if (sinceLook <= BETWEEN_LOOKS || walking && moved <= MOVED) return State.GO_ON;
		sinceLook = 0;
		return State.LOOK_AGAIN;
	}

	/** Takes note of whether there was a way; answers whether to leave this animal for another, because there was none several times in a row. */
	public boolean isCutOff(boolean found) {
		withoutAWay = found ? 0 : withoutAWay + 1;
		if (withoutAWay < MOST_WITHOUT_A_WAY) return false;
		withoutAWay = 0;
		return true;
	}
}
