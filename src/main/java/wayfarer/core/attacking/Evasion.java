package wayfarer.core.attacking;

import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.control.WaitLimits;

/**
 * What the player does in the next tick while they shoot at one with the bow and are shot at: to go on with the bow, to put it down and step aside, or to put it
 * down and stand behind their shield. To step aside comes first, because it does not wear out the shield. Measured: it took them a fifth longer to kill a
 * skeleton on a pillar than to stand and be hit.
 */
public final class Evasion {
	/**
	 * Design choice: whoever has not shot for this long shoots their next arrow whatever comes. Measured without that: two skeletons on hard difficulty, which
	 * shoot in turn, left the player the time for 5 arrows in a minute. Cost: such an arrow can cost them a hit, as every one does that they shoot without
	 * stepping aside.
	 */
	static final int LONG = 5 * WaitLimits.SECOND;

	/** For how many ticks they have not shot. */
	private int waited;

	/** To be called when an arrow has left the bow. */
	public void shot() {
		waited = 0;
	}

	/** Whether what is shot at them has kept them from shooting for so long that they had better hide. */
	public boolean isHeldUp() {
		return waited >= LONG;
	}

	/**
	 * To be called in every tick in which there is something to shoot at.
	 *
	 * @param later   what is best against what is shot at them once they have shot the arrow for which they draw the bow now, or null when it hits them before
	 *                that or they do not draw it
	 * @param open    what is best against it now without a shield
	 * @param guarded the same with their shield, or null without one
	 * @return the step to take, which is to stand behind the shield when it {@link Step#stands}, or null to go on with the bow
	 */
	public Step next(Choice later, Choice open, Choice guarded) {
		if (++waited > LONG || later != null && later.outlook().loss() == 0) return null;
		if (isShieldBetter(open, guarded)) return guarded.step();
		return open.step().stands() ? null : open.step();
	}

	/** Whether to stand behind the shield rather than to step aside. The arguments are as above. */
	static boolean isShieldBetter(Choice open, Choice guarded) {
		return open.outlook().loss() > 0 && guarded != null && guarded.step().stands() && guarded.outlook().compareTo(open.outlook()) < 0;
	}
}
