package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;

import java.util.Collection;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/**
 * Those that a fight has left alive although they were after the player, and when the player fights them again. Until then the AI can go on, or get away, and
 * the player only steps aside from what they do, see {@link Dodge}.
 *
 * @param <M> what stands for a mob
 */
public final class Unbeaten<M> {
	/**
	 * Design choice: how long after a fight the player begins no other one with a mob that is not in reach, so that the AI can go on, or get away, although a fight
	 * has just come to nothing: a walk is 43 blocks long by then (vanilla: 4.3 blocks a second). Cost: they only dodge what it does meanwhile, although they may
	 * get to it now.
	 */
	static final int NEXT_FIGHT = 10 * WaitLimits.SECOND;
	/** Design choice: to look for a way to a mob takes a part of a tick. Cost: a fight begins up to that much later than it could. */
	static final int BETWEEN_LOOKS = WaitLimits.SECOND;

	/**
	 * @param inVain whether hits did nothing to it
	 * @param look   when to look for a way to it again
	 */
	private record Left(boolean inVain, long look) {
	}

	private final Map<M, Left> left = new WeakHashMap<>();

	/**
	 * Takes note of those that the player has not got to, or that have not come.
	 *
	 * @param now the time in ticks
	 */
	public void outOfReach(Collection<M> mobs, long now) {
		for (M mob : mobs) left.put(mob, new Left(false, now + NEXT_FIGHT));
	}

	/** Takes note of those that hits do nothing to. */
	public void inVain(Collection<M> mobs) {
		for (M mob : mobs) left.put(mob, new Left(true, 0));
	}

	/** Whether hits did nothing to it, and nothing has hurt it since. */
	public boolean isInVain(M mob) {
		return left.containsKey(mob) && left.get(mob).inVain();
	}

	/**
	 * Whether the player begins no fight with it now.
	 *
	 * @param isHurt   whether it shows that something has hurt it
	 * @param inReach  whether the player can hit it from where they stand
	 * @param canFight whether they would get to it in a fight, or could shoot it
	 * @param now      the time in ticks
	 */
	public boolean isLeftAlone(M mob, boolean isHurt, boolean inReach, BooleanSupplier canFight, long now) {
		Left how = left.get(mob);
		if (how == null) return false;
		boolean fights = how.inVain() ? isHurt : inReach || now >= how.look() && canFight.getAsBoolean();
		if (fights) left.remove(mob);
		else if (!how.inVain() && now >= how.look()) left.put(mob, new Left(false, now + BETWEEN_LOOKS));
		return !fights;
	}
}
