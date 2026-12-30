package wayfarer.core.sailing;

import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;

import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A boat on still water with a player at the oars, from one game tick to the next. Vanilla: {@code AbstractBoat.floatBoat}, {@code controlBoat} and {@code
 * Entity.move}. Measured in the game, straight on, in turns and along a wall: it was where this says.
 *
 * @param x    where its middle is
 * @param yaw  which way it looks, in degrees
 * @param vx   how far it has come in the last tick
 * @param turn by how much it has turned in the last tick
 */
public record Boat(double x, double z, double yaw, double vx, double vz, double turn) {
	/** Vanilla: half of the side of a boat or a raft, whose box does not turn with it ({@code EntityTypes.OAK_BOAT}, 1.375). */
	public static final double HALF = 1.375 / 2;
	/** Vanilla: the part of the speed and of the turn that is left after a tick in water ({@code AbstractBoat.floatBoat}, 0.9f). */
	private static final double KEPT = 0.9;
	/** Vanilla: the speed that a tick of the forward key adds ({@code AbstractBoat.controlBoat}). */
	private static final double FORWARD = 0.04;
	/** Vanilla: the same for the back key. */
	private static final double BACK = 0.005;
	/** Vanilla: the same for one of the keys to a side, without either of the others. */
	private static final double ASIDE = 0.005;
	/** Vanilla: how much more it turns, in degrees, after a tick of a key to a side. */
	private static final double TURN = 1;

	/** Derived: how far it still goes without a key, in ticks at its speed (9): 0.9 + 0.9² + ... */
	private static final double COASTS = KEPT / (1 - KEPT);
	/** Derived: how fast it is at most, in blocks per tick (0.4, which is 8 blocks a second). */
	static final double FASTEST = FORWARD / (1 - KEPT);
	/** Derived: how many ticks it takes for a block at that speed (2.5). */
	public static final double TICKS = 1 / FASTEST;
	/** Derived: by how much one tick of a key turns it until it has come to rest again (10 degrees), which is also the most that it turns in a tick. */
	static final double TAP = TURN / (1 - KEPT);
	/** Rounding must not make it run into a wall that it only touches. */
	private static final double TOUCHES = 1e-7;

	/** Where it is after one more tick with these keys, when nothing is in its way. */
	private Boat pushed(Keys keys) {
		double turns = turn * KEPT - keys.left() * TURN;
		double looks = yaw + turns;
		double push = keys.ahead() > 0 ? FORWARD : keys.ahead() < 0 ? -BACK : keys.left() != 0 ? ASIDE : 0;
		double goesX = vx * KEPT - Math.sin(Math.toRadians(looks)) * push;
		double goesZ = vz * KEPT + Math.cos(Math.toRadians(looks)) * push;
		return new Boat(x + goesX, z + goesZ, looks, goesX, goesZ, turns);
	}

	/**
	 * Where it is after one more tick with these keys. Vanilla: what stops it on the way to one side takes the speed to that side away and lets it go on along the
	 * wall. It goes to the side first to which it is faster ({@code Entity.collide}).
	 *
	 * @param y the height of the water block that it floats in
	 */
	public Boat next(Keys keys, Waters waters, int y) {
		Boat free = pushed(keys);
		boolean zFirst = Math.abs(free.vx) < Math.abs(free.vz);
		double toZ = zFirst ? free.stopZ(this, x, waters, y) : z;
		double toX = stop(x, free.x, wallX(toZ, waters, y));
		if (!zFirst) toZ = free.stopZ(this, toX, waters, y);
		return new Boat(toX, toZ, free.yaw, toX == free.x ? free.vx : 0, toZ == free.z ? free.vz : 0, free.turn);
	}

	private double stopZ(Boat from, double atX, Waters waters, int y) {
		return stop(from.z, z, at -> blocks(atX).anyMatch(across -> waters.at(across, y, at) == Water.WALL));
	}

	private static IntPredicate wallX(double atZ, Waters waters, int y) {
		return at -> blocks(atZ).anyMatch(across -> waters.at(at, y, across) == Water.WALL);
	}

	/**
	 * Where a move along one axis ends. It is never so fast that it would get past a block.
	 *
	 * @param wall whether there is a wall beside the block with that number along this axis
	 */
	private static double stop(double from, double to, IntPredicate wall) {
		if (to == from) return to;
		int way = to > from ? 1 : -1;
		int next = block(to + way * HALF);
		if (next == block(from + way * (HALF - TOUCHES)) || !wall.test(next)) return to;
		// At the side of that block which is nearer.
		return (way > 0 ? next : next + 1) - way * HALF;
	}

	private static int block(double at) {
		return (int) Math.floor(at);
	}

	/** The blocks that a boat with its middle there reaches into along one axis. */
	private static IntStream blocks(double middle) {
		return IntStream.rangeClosed(block(middle - HALF + TOUCHES), block(middle + HALF - TOUCHES));
	}

	/** The blocks that it is in. */
	public Stream<Pos> in(int y) {
		return blocks(x).boxed().flatMap(atX -> blocks(z).mapToObj(atZ -> new Pos(atX, y, atZ)));
	}

	/** Where it comes to rest without a key when nothing is in its way. */
	Boat atRest() {
		return new Boat(x + vx * COASTS, z + vz * COASTS, yaw + turn * COASTS, 0, 0, 0);
	}

	/** How fast it is, in blocks per tick. */
	public double speed() {
		return Math.hypot(vx, vz);
	}
}
