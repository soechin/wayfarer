package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;

/**
 * Follows a fight with the ender dragon, one game tick at a time, and tells what the player does next. Vanilla: it flies in circles, where hardly anything gets to it,
 * and lands now and then in the middle of the end. There it sits for a while and breathes fire, and can be hit by hand. Without a bow, that is all there is.
 */
public final class DragonProgress {
	/** What the dragon does. */
	public enum Dragon {
		FLIES,
		/** It is about to sit. */
		LANDS, SITS,
		/** It flies to the middle with the last of its health, and still hurts whom it touches. */
		DIES,
		/** It has no health left. Vanilla: it stays where it is, and is gone 10 seconds later ({@code EnderDragon.tickDeath}). */
		DEAD,
		/** The player does not know where it is. */
		GONE
	}

	/** What the player does next. */
	public enum Next {
		/** Goes to it and hits it. */
		HIT,
		/** Waits near the place where it lands. */
		WAIT,
		/** Goes away from it to where they can rest, because the fight is over for now. */
		LEAVE,
		/** Waits beside that place for the way back to open. */
		WATCH,
		/** Nothing: it is dead. */
		WON,
		/** Nothing: they are away from it, and its next pass could kill them. */
		WEAK,
		/** Nothing: they are away from it, and have fought for long enough. */
		ENOUGH,
		/** Nothing: it did not come back for a while. */
		LOST
	}

	/** Derived: the most ticks that it sits. Vanilla: four times 25 to look around, 40 to roar and 200 to breathe fire, and one more each to go on. */
	static final int LONGEST_SIT = 4 * (25 + 40 + 200 + 3);
	/**
	 * Derived: from here on the fight ends as soon as the dragon flies, so that a call that has seen it land can go on until it is up again. Cost: a call can end
	 * right before it lands.
	 */
	static final int ENOUGH = WaitLimits.LONGEST_CALL - LONGEST_SIT;
	/** Design choice: how long to wait for one that is not there. Cost: the AI waits this long when somebody has removed it. */
	static final int COMING = 10 * WaitLimits.SECOND;

	/** Design choice: how long after it is gone the player waits for the way back, which vanilla opens in the same tick. Cost: a second. */
	static final int OPENING = WaitLimits.SECOND;

	private int ticks;
	private int gone;
	private boolean died;

	/** The fight has waited for a tick, such as while the player got out of its way. That counts, too, so that the call ends in time. */
	public void waited() {
		ticks++;
	}

	/**
	 * What to do in this tick.
	 *
	 * @param isWeak whether its next pass could kill the player, and they mind that
	 * @param isAway whether they are where they can rest, after they were to {@link Next#LEAVE}, or do not get there, and it does not fly beside them
	 */
	public Next tick(Dragon dragon, boolean isWeak, boolean isAway) {
		ticks++;
		gone = dragon == Dragon.GONE ? gone + 1 : 0;
		died |= dragon == Dragon.DIES || dragon == Dragon.DEAD;
		if (died && (gone > OPENING || ticks >= WaitLimits.LONGEST_CALL)) return Next.WON;
		if (died) return dragon == Dragon.DIES ? Next.WAIT : Next.WATCH;
		if (ticks >= WaitLimits.LONGEST_CALL) return isWeak ? Next.WEAK : Next.ENOUGH;
		if (isWeak) return isAway ? Next.WEAK : Next.LEAVE;
		return switch (dragon) {
			case GONE -> gone > COMING ? Next.LOST : Next.WAIT;
			case FLIES -> ticks <= ENOUGH ? Next.WAIT : isAway ? Next.ENOUGH : Next.LEAVE;
			case SITS -> Next.HIT;
			// It lands.
			default -> Next.WAIT;
		};
	}
}
