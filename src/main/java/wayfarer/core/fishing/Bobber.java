package wayfarer.core.fishing;

import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * A bobber in the air, at the start of a game tick. Vanilla: how it starts is in the constructor of {@code FishingHook} for a player, how it
 * goes on in {@code FishingHook.tick}.
 *
 * @param along      how far it is from the eyes, level, in blocks
 * @param up         how far above the eyes it is
 * @param speedAlong how far it goes in this tick, as {@code speedUp} before it falls
 */
public record Bobber(double along, double up, double speedAlong, double speedUp) {
	/**
	 * Vanilla: up to this much more or less speed than usual, by chance. It is the same for the way up and along here. Cost: in vanilla the two
	 * differ, and so does the way to the side a little. Derived: that is one part in 100 of its speed, so 0.12 blocks after 12.
	 */
	public static final double CHANCE = 0.0103365;
	/**
	 * Derived: a cast from the eyes of a player on a level shore, 1.62 blocks above the water, comes to rest at most 12.4 blocks away, and one
	 * from 12 blocks above it 13.8. Design choice: water farther away than this, to the side or down, is not looked at. Cost: from high up, some
	 * that a cast would get to is not found.
	 */
	public static final int REACH = 12;
	/** Vanilla, as are the next ones: it starts this far ahead of the eyes. */
	private static final double AHEAD = 0.3;
	private static final double SPEED_OF_LOOK = 0.6;
	private static final double SPEED = 0.5;
	private static final double STEEPEST = 5;
	private static final double GRAVITY = 0.03;
	private static final double DRAG = 0.92;
	/**
	 * Derived: in the water it keeps 0.3 of its speed, and 0.9 * 0.92 of that in every tick, of which it goes 0.9 before the drag. So it floats
	 * on by 0.3 * 0.9 / (1 - 0.9 * 0.92) of its speed.
	 */
	private static final double FLOATS_ON = 0.3 * 0.9 / (1 - 0.9 * DRAG);
	/** Derived: from here on, looking further down makes no difference: the tangent of 79 degrees is more than {@link #STEEPEST}. */
	private static final int DOWN = 79;
	/** Derived: looking further up than this, 28 degrees, does not get it any farther on a level shore. */
	private static final int UP = -28;

	/**
	 * One that is cast by a player who looks {@code pitch} degrees down.
	 *
	 * @param chance how much speed it has more or less than usual, at most {@link #CHANCE}
	 */
	public static Bobber cast(double pitch, double chance) {
		double rise = Math.clamp(-Math.tan(Math.toRadians(pitch)), -STEEPEST, STEEPEST);
		double speed = SPEED_OF_LOOK / Math.hypot(1, rise) + SPEED + chance;
		return new Bobber(AHEAD, 0, speed, rise * speed);
	}

	/** The same one a tick later, if nothing is in its way. */
	public Bobber next() {
		double fall = speedUp - GRAVITY;
		return new Bobber(along + speedAlong, up + fall, speedAlong * DRAG, fall * DRAG);
	}

	/** How far from the eyes it comes to rest when it is in the water now. */
	public double rest() {
		return along + speedAlong * FLOATS_ON;
	}

	/**
	 * How many degrees down to look for a cast that comes to rest as near as can be to water that far away.
	 *
	 * @param below how far below the eyes the bobber gets into it
	 */
	public static int pitch(double distance, double below) {
		return IntStream.rangeClosed(UP, DOWN).boxed().min(Comparator.comparingDouble(pitch -> Math.abs(rest(pitch, below) - distance))).orElseThrow();
	}

	private static double rest(int pitch, double below) {
		Bobber bobber = cast(pitch, 0);
		while (bobber.up > -below) bobber = bobber.next();
		return bobber.rest();
	}
}
