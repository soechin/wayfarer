package wayfarer.core.road;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.function.Predicate;

/** How far one call to make a road has come, and when it has to end although the target is not reached. */
public final class RoadProgress {
	/**
	 * Design choice: after 2 minutes nothing new is begun, so that the AI gets to look around in between. Cost: a far target takes
	 * several calls.
	 */
	public static final int WORK_TICKS = 120 * WaitLimits.SECOND;
	/**
	 * Design choice: as long as a call may take, so what is still going on 20 seconds after {@link #WORK_TICKS} is stopped. That is enough
	 * for all but a block that takes nearly as long as {@code BreakProgress.MAX_SECONDS} allows. Cost: the next call has to begin with such
	 * a block anew.
	 */
	public static final int MAX_TICKS = WaitLimits.LONGEST_CALL;
	/** Derived: a straight line this long and the longest walk after it are still short enough for one {@code goto} back. */
	public static final int MAX_DISTANCE = PathFinder.MAX_DISTANCE - RoadPlan.STEPS;
	/**
	 * Design choice: a walk, a dig or a placement that goes wrong is followed by another look at the world, but not for ever. The same for
	 * mining. Cost: where the server allows no digging or placing at all, it takes this many blocks to find out.
	 */
	public static final int MAX_FAILURES = 3;

	private final CallTime time = new CallTime(WORK_TICKS, MAX_TICKS);
	private Trip trip;
	private int failures;

	/** @param near see {@link Trip} */
	public RoadProgress(Pos origin, Pos target, Predicate<Pos> near) {
		trip = Trip.begin(origin, target, near);
	}

	public Trip trip() {
		return trip;
	}

	/** Counts one more game tick; whether it is the last one there is. */
	public boolean tick() {
		return time.tick();
	}

	/** See {@link CallTime#windUp}. */
	public void windUp() {
		time.windUp();
	}

	/** See {@link CallTime#windsUp}. */
	public boolean windsUp() {
		return time.windsUp();
	}

	/** Takes note of where the player is. Only what brings them nearer to the target than ever makes up for what went wrong. */
	public void at(Pos place) {
		Trip now = trip.at(place);
		if (now.closest() < trip.closest()) failures = 0;
		trip = now;
	}

	/** Takes note that the road ends at this place, because none leads to the target itself. The player has got to {@code place}. */
	public void endAt(Pos there, Pos place) {
		trip = trip.only(there, place);
	}

	/** Takes note of a walk, a dig or a placement that went wrong. */
	public void failed() {
		failures++;
	}

	/** Whether so much went wrong that there is no point in going on. */
	public boolean isStuck() {
		return failures >= MAX_FAILURES;
	}

	/**
	 * Whether the player has got to the target, which is {@code place}, by walking alone. A player who set out there has not walked at all.
	 *
	 * @param built whether anything was dug or placed on the way, a torch as well
	 */
	public boolean wasOpen(Pos place, boolean built) {
		return !built && trip.left(place) == 0 && !place.equals(trip.origin());
	}

	/** Whether to begin nothing new for a player who has got to {@code place}: the time is up, or the way back gets too long. */
	public boolean isOver(Pos place) {
		Pos origin = trip.origin();
		return !time.hasTimeFor(0) || Math.hypot(place.x() - origin.x(), place.z() - origin.z()) > MAX_DISTANCE;
	}
}
