package wayfarer.core.building;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.CallTime;
import wayfarer.core.road.RoadProgress;

import java.util.HashMap;
import java.util.Map;

/** How far one call of a building tool has come, and when it has to end although some blocks are left. It takes as long as one to make a road. */
public final class WorkProgress {
	public static final int MAX_TICKS = RoadProgress.MAX_TICKS;
	/**
	 * Design choice: how long it takes at most to go up on a pillar and to take it away on the way down, half of the time for work. A player who digs dirt by
	 * hand gets up 40 blocks like that, and one who has only cobblestone and no pickaxe 7. How high it is does not matter otherwise: they dig it away under
	 * their feet. Cost: what is higher is only built from what one can walk to, and whoever is thrown off is hurt.
	 */
	public static final int PILLAR_TICKS = RoadProgress.WORK_TICKS / 2;
	/**
	 * Design choice: what goes wrong in places farther apart than this is no row, because each can have a reason of its own. A little more than the player
	 * reaches (vanilla {@code Player.DEFAULT_BLOCK_INTERACTION_RANGE}: 4.5), so that places tried from the same spot count as one. Cost: a call can go on
	 * although something goes wrong again and again, each time somewhere else, until the time is up.
	 */
	static final double NEAR = 5;
	/** Design choice: enough for a mob to walk on, and to do something else meanwhile. Cost: when nothing else is left to do, the player waits. */
	static final int LATER = 5 * WaitLimits.SECOND;
	/**
	 * Design choice: what is still in the way then may never go, such as an armor stand. Derived: a try takes no time, because the player only looks, and
	 * {@link #LATER} lies between two of them, so when nothing else is left to do, a call waits 10 seconds for it. Cost: a mob that is only slow leaves a
	 * gap, which the next call fills.
	 */
	static final int MAX_TRIES = 3;

	private final CallTime time = new CallTime(RoadProgress.WORK_TICKS, MAX_TICKS);
	private int failures;
	/** Where something went wrong last. */
	private Pos failed;
	/** How often each place was left for later, and until when. */
	private final Map<Pos, Integer> tries = new HashMap<>();
	private final Map<Pos, Integer> due = new HashMap<>();

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return time.tick();
	}

	/** See {@link CallTime#windUp}. */
	public void windUp() {
		time.windUp();
	}

	/**
	 * Whether there is time for something. If not, nothing is begun any more.
	 *
	 * @param ticks how many it takes, and what has to be done after it as well, such as to take helper blocks away
	 */
	public boolean hasTimeFor(int ticks) {
		return time.hasTimeFor(ticks);
	}

	/** The same for something that is not to be left half done, so that it is still begun when the time is up. */
	public boolean hasTimeToFinish(int ticks) {
		return time.ticks() + ticks <= MAX_TICKS;
	}

	/** Takes note of something that went wrong at {@code place} which should not have. */
	public void failed(Pos place) {
		boolean near = failed != null && Math.hypot(place.distance(failed), place.y() - failed.y()) <= NEAR;
		failures = near ? failures + 1 : 1;
		failed = place;
	}

	/** Takes note of a block that is dug or placed, which makes up for what went wrong before. */
	public void worked() {
		failures = 0;
	}

	/**
	 * Leaves a place for later, because something is in it that may go away, such as a mob. That is nothing that went wrong. Answers whether to try it
	 * again; otherwise that was often enough.
	 */
	public boolean postpone(Pos place) {
		due.put(place, time.ticks() + LATER);
		return tries.merge(place, 1, Integer::sum) < MAX_TRIES;
	}

	/** Whether the place may be tried now, because it was never left for later, or that is long enough ago. */
	public boolean isDue(Pos place) {
		return due.getOrDefault(place, 0) <= time.ticks();
	}

	/**
	 * Why no further block may be begun, or null.
	 *
	 * @param own what stops this kind of work only, such as {@link Stop#NO_BLOCKS}, or null
	 */
	public Stop stop(Stop own) {
		if (own != null) return own;
		if (failures >= RoadProgress.MAX_FAILURES) return Stop.STUCK;
		if (hasTimeFor(0)) return null;
		return time.windsUp() ? Stop.EVENT : Stop.TIME_UP;
	}
}
