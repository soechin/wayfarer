package wayfarer.core.sailing;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

/**
 * Says which keys to press so that a boat follows a {@link Voyage}. In each tick it looks which keys bring the boat the farthest toward the last corner that it could
 * go to straight on from here, when nothing more is pressed after them. A boat glides on for blocks, so it takes only those with which it comes to rest
 * without getting anywhere where it must not be, see {@link Water}. The shore only stops it.
 */
public final class Helmsman {
	/**
	 * Design choice: how near to a point it is there. Derived: a canal of two blocks leaves a boat 0.31 blocks to each side. Cost: where it has to be this exact it takes
	 * a few ticks to get there.
	 */
	private static final double NEAR = 0.2;
	/**
	 * Design choice: how far ahead it looks, in blocks. Derived: that is four times as far as it glides from its top speed (3.6). Cost: it turns into a way that
	 * leads around something far ahead a little later than it could.
	 */
	private static final int AHEAD = 16;
	/** Derived: after so many ticks without a key it has 1% of its speed left (0.9 to the power of 44), which takes it no farther than 0.04 blocks. */
	private static final int RESTS = 44;
	/**
	 * Design choice: how many ticks it is rowed ahead after a turn where the turn alone is of no use. Derived: a tick of the forward key takes a boat 0.4 blocks far until
	 * it rests again, so that is 2 blocks. Cost: where there is less room than that, it does not find out.
	 */
	private static final int STROKES = 5;

	/** Derived: half of the diagonal of a boat and half of the width of a player (1.27). Vanilla: {@code Entity.getCollisionHorizontalEscapeVector}. */
	private static final double OUT = Boat.HALF * Math.sqrt(2) + Body.HALF_WIDTH;
	/** Vanilla: {@code AbstractBoat.clampRotation}, in degrees. */
	private static final double TURNS = 105;
	/**
	 * Design choice: how far inside the block on the shore the player comes to stand at least. The server hears of it that they get out some 2 ticks after they have
	 * begun to, and the boat still goes on by so much then. Cost: it has to be a little nearer.
	 */
	private static final double EDGE = 0.1;
	private static final double SLOW = EDGE / 2;
	/**
	 * Derived: how far the middle of the block on the shore is at most from that of a boat from whose top they jump onto it. That is where the two touch, and {@link
	 * #NEAR} more. Measured: one who jumps from standing still comes 0.78 blocks forward while their feet are above the bank, so they get onto it from up to 1.58
	 * blocks away. Who falls back onto the boat jumps again only by luck: the server has it some 0.00007 blocks higher than the client, takes the player to be inside it
	 * and puts them back again and again.
	 */
	private static final double JUMPS = Boat.HALF + 0.5 + NEAR;

	/** A point that the boat goes to. */
	private record At(double x, double z) {
		double from(Boat boat) {
			return Math.hypot(x - boat.x(), z - boat.z());
		}
	}

	/**
	 * What comes of some keys.
	 *
	 * @param safe  for how many ticks the boat is where it may be, or the greatest number when it is for good
	 * @param ticks how long it still takes to get to the point from where it comes to rest
	 */
	private record Outlook(int safe, double ticks) {
		boolean isBetterThan(Outlook other) {
			return safe > other.safe || safe == other.safe && ticks < other.ticks;
		}
	}

	private final Voyage voyage;
	private final int y;
	private final List<At> way = new ArrayList<>();
	/** The number of the point that the boat goes to now. */
	private int toward;

	public Helmsman(Voyage voyage) {
		this.voyage = voyage;
		y = voyage.last().y();
		for (Pos corner : voyage.corners()) way.add(new At(corner.x(), corner.z()));
		// It pushes against the shore until the player gets out.
		if (voyage.shore() != null) way.add(new At(voyage.shore().x() + 0.5, voyage.shore().z() + 0.5));
	}

	/**
	 * What to press next.
	 *
	 * @param boat    where it is now
	 * @param pressed what the player has pressed last. Vanilla: the boat hears of it one tick later ({@code LocalPlayer.rideTick})
	 * @return null when something has taken the boat to where it cannot get back onto the way straight on
	 */
	public Keys next(Boat boat, Keys pressed, Waters world) {
		Waters waters = world.remembered();
		Boat now = boat.next(pressed, waters, y);
		if (!looksAhead(now, waters)) return null;
		Keys best = best(now, waters, 0);
		// Beside a place where it must not be, the turn that it needs first can be of no use by itself.
		return best == Keys.NONE && way.get(toward).from(now.atRest()) > NEAR ? best(now, waters, STROKES) : best;
	}

	/** @param strokes for how many ticks it is rowed ahead after the first one, unless that is one without a key */
	private Keys best(Boat now, Waters waters, int strokes) {
		Keys best = Keys.NONE;
		Outlook most = outlook(now.next(best, waters, y), waters, 0);
		for (Keys keys : Keys.values()) {
			Outlook outlook = outlook(now.next(keys, waters, y), waters, strokes);
			if (keys == Keys.NONE || !outlook.isBetterThan(most)) continue;
			best = keys;
			most = outlook;
		}
		return best;
	}

	/**
	 * Goes on to the farthest point that the boat can go to straight on, or back to one; answers whether there is any. A boat that is already where none may be, such as at the
	 * edge of a current, goes to where the way begins, whatever is in between: anywhere else it would only stay in there.
	 */
	private boolean looksAhead(Boat now, Waters waters) {
		while (!sees(now, toward, waters)) {
			if (--toward < 0) {
				toward = 0;
				return !now.in(y).allMatch(block -> waters.at(block).carries());
			}
		}
		while (toward < voyage.corners().size() - 1 && way.get(toward + 1).from(now) <= AHEAD && sees(now, toward + 1, waters)) toward++;
		if (voyage.shore() != null && toward == voyage.corners().size() - 1 && way.get(toward).from(now) <= NEAR) toward++;
		return true;
	}

	/** Whether a boat gets to that point straight on. The last one can be on the shore, where it only has to push. */
	private boolean sees(Boat now, int point, Waters waters) {
		At at = way.get(point);
		if (point == voyage.corners().size()) return at.from(now) <= Boat.HALF + 1 + NEAR;
		// So far the middle of a block is from the boat's when the two touch.
		double touches = Boat.HALF + 0.5 - 1e-6;
		for (int x = floor(Math.min(now.x(), at.x()) - Boat.HALF); x <= floor(Math.max(now.x(), at.x()) + Boat.HALF); x++) {
			for (int z = floor(Math.min(now.z(), at.z()) - Boat.HALF); z <= floor(Math.max(now.z(), at.z()) + Boat.HALF); z++) {
				if (!waters.at(x, y, z).carries() && passes(now, at, x + 0.5, z + 0.5, touches)) return false;
			}
		}
		return true;
	}

	/** Whether the way straight on leads nearer than that to a point, to each side. */
	private static boolean passes(Boat from, At to, double x, double z, double near) {
		double dx = to.x - from.x();
		double dz = to.z - from.z();
		// Along an axis on which it does not move, it is that near to all blocks that are looked at.
		double begins = Math.max(enters(from.x(), dx, x, near), enters(from.z(), dz, z, near));
		double ends = Math.min(leaves(from.x(), dx, x, near), leaves(from.z(), dz, z, near));
		return Math.max(begins, 0) < Math.min(ends, 1);
	}

	/** At which part of the way it gets that near along one axis. */
	private static double enters(double from, double by, double to, double near) {
		return by == 0 ? Double.NEGATIVE_INFINITY : (to - from - Math.signum(by) * near) / by;
	}

	private static double leaves(double from, double by, double to, double near) {
		return by == 0 ? Double.POSITIVE_INFINITY : (to - from + Math.signum(by) * near) / by;
	}

	private Outlook outlook(Boat boat, Waters waters, int strokes) {
		Boat goes = boat;
		for (int tick = 0; tick < strokes + RESTS; tick++) {
			if (!goes.in(y).allMatch(block -> isSafe(waters.at(block)))) return new Outlook(tick, ticks(goes));
			goes = goes.next(tick < strokes ? Keys.FORWARD : Keys.NONE, waters, y);
		}
		return new Outlook(Integer.MAX_VALUE, ticks(goes));
	}

	private static boolean isSafe(Water water) {
		return water != Water.NEVER && water != Water.UNKNOWN;
	}

	/**
	 * How long it takes a boat that rests there to get to the point and to look along the way from there. Derived: at top speed, and turning as fast as it can. Where
	 * it is near to the point it does not matter any more on which side of it that is.
	 */
	private double ticks(Boat rests) {
		At at = way.get(toward);
		At next = toward == way.size() - 1 ? null : way.get(toward + 1);
		double far = at.from(rests);
		if (far <= NEAR) return next == null ? 0 : far * Boat.TICKS + turning(rests.yaw(), yaw(at, next));
		double there = yaw(new At(rests.x(), rests.z()), at);
		return far * Boat.TICKS + turning(rests.yaw(), there) + (next == null ? 0 : turning(there, yaw(at, next)));
	}

	private static double yaw(At from, At to) {
		return Math.toDegrees(Math.atan2(from.x() - to.x(), to.z() - from.z()));
	}

	private static double turning(double from, double to) {
		return angle(from, to) / Boat.TAP;
	}

	private static double angle(double from, double to) {
		return Math.abs(Math.IEEEremainder(to - from, 360));
	}

	/** Which way somebody has to look who gets out onto the shore. */
	public double yawAshore(Boat boat) {
		return yaw(new At(boat.x(), boat.z()), way.getLast());
	}

	/**
	 * Whether somebody who looks there gets onto the shore if they get out now. Vanilla: they come to stand {@link #OUT} blocks from the middle of the boat, to the side
	 * to which they look the most, and turn no farther from where the boat looks than {@link #TURNS} ({@code AbstractBoat.getDismountLocationForPassenger}, {@code
	 * clampRotation}). Onto a bank for which they get out on top of the boat, they jump from its middle.
	 */
	public boolean isAshore(Boat boat) {
		if (voyage.shore() == null || boat.speed() > SLOW || angle(boat.yaw(), yawAshore(boat)) > TURNS) return false;
		double dx = way.getLast().x() - boat.x();
		double dz = way.getLast().z() - boat.z();
		double far = Math.max(Math.abs(dx), Math.abs(dz));
		if (Shore.isOverTheTop(voyage.shore(), y) && far > JUMPS) return false;
		double out = OUT / far;
		return Math.max(Math.abs(dx - dx * out), Math.abs(dz - dz * out)) <= 0.5 - EDGE;
	}

	/** How many blocks of the way are left for a boat that is there. */
	public double left(Boat boat) {
		double left = way.get(toward).from(boat);
		for (int i = toward + 1; i < voyage.corners().size(); i++) left += voyage.corners().get(i - 1).distance(voyage.corners().get(i));
		return left;
	}

	/** Whether the boat has come to the last corner, and all but rests there, so that it does not float past it. */
	public boolean isThere(Boat boat) {
		Pos last = voyage.last();
		return boat.speed() <= SLOW && new At(last.x(), last.z()).from(boat.atRest()) <= 0.5;
	}

	/** Whether the boat is at the shore, and only pushes against it until the player gets out. */
	public boolean pushes() {
		return toward == voyage.corners().size();
	}

	/** The number of the corner that it goes to now, or of the last one while it pushes against the shore. */
	public int toward() {
		return Math.min(toward, voyage.corners().size() - 1);
	}

	private static int floor(double at) {
		return (int) Math.floor(at);
	}
}
