package wayfarer.core.attacking;

import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.control.WaitLimits;

/**
 * What a player who does something else than fight does against what is about to hurt them: to step aside or to stand behind their shield for a moment, to
 * go back to where they were, and then to go on. To step aside comes first, as in {@link Evasion}.
 */
public final class Dodge {
	/**
	 * Design choice: whoever is not back after this long goes on from where they are. Derived: a step aside takes them about 2 blocks away, which is half of that
	 * time at a walk. Cost: what they were doing can end, because they are not where it left them.
	 */
	static final int BACK = WaitLimits.SECOND;

	/** Whether they have stepped aside and are not back yet. */
	private boolean away;
	/** For how many ticks nothing has threatened them meanwhile. */
	private int goingBack;

	public boolean isAway() {
		return away;
	}

	/**
	 * Whether they have to leave alone what they are doing in this tick. To be asked in every tick.
	 *
	 * @param goesOn what comes of it when they go on with that
	 * @param back   whether they are where they can go on with it
	 */
	public boolean isNeeded(Outlook goesOn, boolean back) {
		boolean threatened = goesOn.loss() > 0;
		goingBack = threatened ? 0 : goingBack + 1;
		if (threatened) return true;
		away = away && !back && goingBack <= BACK;
		return away;
	}

	/**
	 * What to do then.
	 *
	 * @param goesOn  as above
	 * @param open    what is best without a shield, for a player who wants to be back
	 * @param guarded what is best with their shield, or null without one
	 * @return one of these two, or null to go on because nothing is any better
	 */
	public Choice next(Outlook goesOn, Choice open, Choice guarded) {
		if (Evasion.isShieldBetter(open, guarded) && guarded.outlook().loss() < goesOn.loss()) return guarded;
		if (!away && open.outlook().loss() >= goesOn.loss()) return null;
		away |= !open.step().stands();
		return open;
	}
}
