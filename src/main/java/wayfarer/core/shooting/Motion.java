package wayfarer.core.shooting;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * How a mob moves that the player shoots at. Vanilla: the client learns only now and then where it is, and moves it there at once ({@code
 * SteppedInterpolationHandler}). So it stands still for most ticks and jumps in the others, and what counts is the mean of as many ticks as lie between.
 */
public final class Motion {
	/** Vanilla: in how many ticks the server tells once where a mob is ({@code EntityType.Builder.updateInterval}). */
	static final int EVERY = 3;
	/**
	 * Derived: how many ticks old {@link #place} is, when the client knows at once what the server tells. It is the mean of the places in the last three ticks, which
	 * is one tick ago on average, and each of them was 0, 1 or 2 ticks old by then, which is one more.
	 */
	public static final int AGE = EVERY - 1;
	/**
	 * Derived: how many ticks lie between {@link #place} and when it counts what the player does now: {@link #AGE}, one each until the client hears of the server and
	 * the server of the client, and one until mobs move there again. Measured: of 33 arrows at what flew evenly, 32 went through its middle, and one was a tick
	 * early. Cost: over a slow connection it is more, and what the player does comes too late for what moves fast.
	 */
	public static final int LATE = AGE + 3;

	/** A place, or how far something moves. */
	public record Point(double x, double y, double z) {
		private Point plus(Point other) {
			return new Point(x + other.x, y + other.y, z + other.z);
		}

		private Point times(double factor) {
			return new Point(x * factor, y * factor, z * factor);
		}
	}

	/** Where it was in the last ticks, the latest first. */
	private final Deque<Point> places = new ArrayDeque<>();

	/** To be called in each tick with where the client shows it. */
	public void add(double x, double y, double z) {
		places.addFirst(new Point(x, y, z));
		if (places.size() > EVERY + 1) places.removeLast();
	}

	/** Where it was {@link #AGE} ticks ago. Only to be called after {@link #add}. */
	public Point place() {
		int count = Math.min(EVERY, places.size());
		return places.stream().limit(count).reduce(new Point(0, 0, 0), Point::plus).times(1.0 / count);
	}

	/** How far it moves in a tick. As long as that is not known, it counts as standing still. */
	public Point drift() {
		if (places.size() <= EVERY) return new Point(0, 0, 0);
		return places.getFirst().plus(places.getLast().times(-1)).times(1.0 / EVERY);
	}
}
