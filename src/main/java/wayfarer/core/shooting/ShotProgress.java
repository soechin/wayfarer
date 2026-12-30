package wayfarer.core.shooting;

import wayfarer.core.control.WaitLimits;

/** Follows arrows that are shot one after the other at the same thing, one game tick at a time, until one has hit it. */
public final class ShotProgress {
	/** What shows that an arrow has hit. */
	public enum Sign {
		NONE,
		/** One sticks in it, and it looks as before. The server may still have to tell what the arrow did to it. */
		ARROW,
		/** It is something else now, or gone. */
		CHANGE
	}

	/** What to do now. */
	public enum State {
		/** Draw the bow and shoot. */
		SHOOTING,
		/** Wait for the arrow, or for what it did to what it has hit. */
		FLYING,
		HIT,
		/** None of all the arrows has hit. */
		MISSED,
		/** No shot was possible for a while. */
		BLOCKED
	}

	/** Derived: an arrow needs up to 39 ticks for {@link Aim#FARTHEST}, when it goes steeply up, and after that the server has to tell what came of it. */
	static final int FLIGHT = 39 + WaitLimits.REACTION;

	/** How long the player waits for a shot in all: they draw the bow, and then something can be in the way for a while. */
	private final int patience;
	private final int count;
	private int shots;
	private int waited;
	private boolean flying;
	/** Since how many ticks an arrow is known to stick in it. */
	private int stuck;

	/**
	 * @param draw  how many ticks it takes to draw the bow
	 * @param count how many arrows to shoot at most
	 */
	public ShotProgress(int draw, int count) {
		patience = draw + WaitLimits.BLOCKED;
		this.count = count;
	}

	/** The most game ticks that it takes. */
	public int maxTicks() {
		return count * (patience + FLIGHT) + WaitLimits.REACTION + 1;
	}

	/** Derived: how many arrows a call can shoot at most and still end in time, also when something is in the way for a while before each of them. */
	public static int most(int draw) {
		return (WaitLimits.LONGEST_CALL - WaitLimits.REACTION - 1) / (draw + WaitLimits.BLOCKED + FLIGHT);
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

	/**
	 * An arrow that sticks has hit, also when it is gone after that, as when somebody picks it up. Cost: the answer about what no arrow changes, such as a
	 * stone, comes {@link WaitLimits#REACTION} later.
	 */
	public State tick(Sign sign) {
		if (shots > 0) {
			if (sign == Sign.CHANGE || stuck == WaitLimits.REACTION) return State.HIT;
			if (sign == Sign.ARROW || stuck > 0) {
				stuck++;
				return State.FLYING;
			}
		}
		waited++;
		if (flying && waited <= FLIGHT) return State.FLYING;
		if (flying) waited = 1;
		flying = false;
		if (shots == count) return State.MISSED;
		return waited > patience ? State.BLOCKED : State.SHOOTING;
	}
}
