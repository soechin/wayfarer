package wayfarer.core.repairing;

import wayfarer.core.control.WaitLimits;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * When the player holds a worn thing from the inventory in the off hand, so that the experience that they pick up repairs it, and which one. Vanilla: the
 * enchantment does that only for what they hold or wear ({@code ExperienceOrb.repairPlayerItems}). Client thread only.
 *
 * @param <E> what flies to the player
 */
public final class Mending<E> {
	/**
	 * Design choice: from how far away experience counts. Vanilla: it flies to the player from 8 blocks away ({@code ExperienceOrb.MAX_FOLLOW_DIST}), but slowly
	 * at first. Measured on flat ground: 30 ticks from 4 blocks away, 102 from 6, 248 from 7. So from here it is soon there, and still leaves the time for the
	 * one tick that it takes to change what is in the off hand. Cost: none for what comes from farther away, as it comes past here.
	 */
	public static final double REACH = 4;
	/**
	 * Design choice: how long the thing stays in the off hand after the last experience, as more comes while the player digs out a vein or kills one mob
	 * after the other. Cost: a shield is back that much later, unless something is after the player.
	 */
	static final int LINGERS = WaitLimits.SECOND;
	/**
	 * Design choice: for how long experience counts that is near and does not get to the player, such as behind a wall. That is more
	 * than three times what it takes from {@link #REACH} with nothing in its way. Cost: what takes longer does not repair the thing.
	 */
	static final int PATIENCE = 5 * WaitLimits.SECOND;

	/**
	 * Something in the inventory that experience can repair.
	 *
	 * @param slot   where it is
	 * @param damage how many of its uses are gone
	 * @param most   how many it has as new
	 */
	public record Worn(int slot, int damage, int most) {
		private double share() {
			return (double) damage / most;
		}
	}

	/** For how many ticks each has been near. */
	private final Map<E, Integer> near = new HashMap<>();
	private int left;

	/**
	 * Whether experience comes to the player now. To be called in every tick.
	 *
	 * @param flying what is near enough to fly to them
	 * @param brings whether they get some from what they are doing, which nobody sees fly
	 */
	public boolean comes(Collection<E> flying, boolean brings) {
		near.keySet().retainAll(flying);
		for (E one : flying) near.merge(one, 1, Integer::sum);
		if (brings || near.values().stream().anyMatch(ticks -> ticks <= PATIENCE)) left = LINGERS;
		else if (left > 0) left--;
		return left > 0;
	}

	/** The one that has lost the largest part of its uses, and of equal ones the first. */
	public static Optional<Worn> mostWorn(List<Worn> carried) {
		return carried.stream().min(Comparator.comparingDouble(Worn::share).reversed());
	}

	/**
	 * Whether an empty off hand can take it, and it still finds its way back into the inventory. The slot from which it comes looks free meanwhile, and what the
	 * player picks up can take it, so another one has to be free as well. Before, there have to be two, because whatever counts the free ones then counts one too
	 * many. Vanilla: a furnace gives two things at once, what is done and the fuel. Cost: with fewer, nothing is repaired in an empty off hand.
	 *
	 * @param free how many slots are empty, now
	 */
	public static boolean hasWayBack(int free) {
		return free >= 2;
	}
}
