package wayfarer.core.shooting;

import wayfarer.core.control.WaitLimits;

/** Follows arrows that are shot one after the other at the same thing, one game tick at a time, until one has hit it. */
public final class ShotProgress {
	/** What to do now. */
	public enum State {
		/** Draw the bow and shoot. */
		SHOOTING,
		/** Wait for the arrow. */
		FLYING,
		HIT,
		/** None of {@link Misses#MOST} arrows has hit. */
		MISSED,
		/** No shot was possible for a while. */
		BLOCKED
	}

	/** Derived: an arrow needs up to 39 ticks for {@link Aim#FARTHEST}, when it goes steeply up, and after that the server has to tell what came of it. */
	static final int FLIGHT = 39 + WaitLimits.REACTION;

	/** How long the player waits for a shot in all: they draw the bow, and then something can be in the way for a while. */
	private final int patience;
	private int shots;
	private int waited;
	private boolean flying;

	/** @param draw how many ticks it takes to draw the bow */
	public ShotProgress(int draw) {
		patience = draw + WaitLimits.BLOCKED;
	}

	/** The most game ticks that it takes. */
	public static int maxTicks(int draw) {
		return Misses.MOST * (draw + WaitLimits.BLOCKED + FLIGHT) + 1;
	}

	/** To be called when an arrow has been shot. */
	public void shot() {
		shots++;
		waited = 0;
		flying = true;
	}

	/** How many arrows have been shot. */
	public int shots() {
		return shots;
	}

	/** @param hit whether an arrow has hit by now */
	public State tick(boolean hit) {
		if (hit && shots > 0) return State.HIT;
		waited++;
		if (flying && waited <= FLIGHT) return State.FLYING;
		if (flying) waited = 1;
		flying = false;
		if (shots == Misses.MOST) return State.MISSED;
		return waited > patience ? State.BLOCKED : State.SHOOTING;
	}
}
