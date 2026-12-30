package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Moves a player through a drawn world as vanilla does, also on what is climbed: {@code LivingEntity.aiStep}, {@code travelInAir}, {@code handleOnClimbable} and
 * {@code Entity.collide}, with the numbers from {@link Body}.
 */
final class ClimbingBody {
	private static final double TOUCH = 1e-7;
	/** Vanilla: how fast somebody moves at most on a ladder ({@code LivingEntity.handleOnClimbable}). */
	private static final double MOST = 0.15;
	/** Vanilla: {@code LivingEntity.handleRelativeFrictionAndCalculateMovement}. */
	private static final double PULL = 0.2;
	/** Vanilla: {@code Attributes.SNEAKING_SPEED}. */
	private static final double SNEAKING = 0.3;
	/** Vanilla: {@code LivingEntity.noJumpDelay}. */
	private static final int JUMPS_AGAIN = 10;

	private record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		Box moved(double x, double y, double z) {
			return new Box(minX + x, minY + y, minZ + z, maxX + x, maxY + y, maxZ + z);
		}
	}

	private final Grid grid;
	private double x;
	private double y;
	private double z;
	private double vx;
	private double vy;
	private double vz;
	private boolean onGround = true;
	private boolean blocked;
	private double yaw;
	private int jumpsIn;
	private double fallen;
	private double deepest;
	private int ticks;

	ClimbingBody(Grid grid, double x, double y, double z) {
		this.grid = grid;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/** Ticks until the follower ends, and why. */
	Walker.State follow(Follower follower) {
		return follow(follower, Integer.MAX_VALUE);
	}

	/** The same, but no longer than for so many ticks. */
	Walker.State follow(Follower follower, int most) {
		int end = most == Integer.MAX_VALUE ? most : ticks + most;
		while (true) {
			Walker.Move move = follower.tick(motion());
			if (move.state() != Walker.State.WALKING || ticks == end) return move.state();
			tick(move);
		}
	}

	int ticks() {
		return ticks;
	}

	/** The farthest that they have fallen, not counting what they were held on the way. */
	double deepest() {
		return deepest;
	}

	Motion motion() {
		return new Motion(x, y, z, vx, vy, vz, onGround, blocked, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(onGround, Body.FRICTION));
	}

	void tick(Walker.Move move) {
		ticks++;
		if (!Float.isNaN(move.yaw())) yaw = move.yaw();
		if (Math.hypot(vx, vz) < Body.MIN_SPEED) vx = vz = 0;
		if (Math.abs(vy) < Body.MIN_SPEED) vy = 0;
		jumpsIn = move.jump() ? Math.max(0, jumpsIn - 1) : 0;
		if (move.jump() && onGround && jumpsIn == 0) {
			vy = Body.JUMP_STRENGTH;
			jumpsIn = JUMPS_AGAIN;
		}
		double push = Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION) * (move.sneak() ? SNEAKING : 1);
		double keep = Body.keep(onGround, Body.FRICTION);
		vx += push * move.keys().x(yaw);
		vz += push * move.keys().z(yaw);
		if (climbs()) {
			fallen = 0;
			vx = Math.clamp(vx, -MOST, MOST);
			vz = Math.clamp(vz, -MOST, MOST);
			vy = Math.max(vy, -MOST);
			if (vy < 0 && move.sneak() && !grid.cell(feet()).equals(Cell.SCAFFOLDING)) vy = 0;
		}
		move(move.sneak());
		if ((blocked || move.jump()) && climbs()) vy = PULL;
		vy = (vy - Body.GRAVITY) * Body.VERTICAL_DRAG;
		vx *= keep;
		vz *= keep;
	}

	private boolean climbs() {
		return grid.cell(feet()).isClimbable();
	}

	private Pos feet() {
		return motion().feet();
	}

	/** Vanilla: the height first and then the sides, and up a step where something is in the way there. */
	private void move(boolean sneaks) {
		Box body = new Box(x - Body.HALF_WIDTH, y, z - Body.HALF_WIDTH, x + Body.HALF_WIDTH, y + Body.HEIGHT, z + Body.HALF_WIDTH);
		double dy = up(body, vy, sneaks);
		boolean lands = vy < 0 && dy != vy;
		double[] sides = sides(body.moved(0, dy, 0), sneaks);
		blocked = sides[0] != vx || sides[1] != vz;
		if (blocked && (onGround || lands)) {
			double rise = up(body.moved(0, dy, 0), Body.STEP_HEIGHT, sneaks);
			double[] higher = sides(body.moved(0, dy + rise, 0), sneaks);
			if (Math.hypot(higher[0], higher[1]) > Math.hypot(sides[0], sides[1]) + TOUCH) {
				sides = higher;
				dy += rise + up(body.moved(sides[0], dy + rise, sides[1]), -rise, sneaks);
				lands = true;
				blocked = sides[0] != vx || sides[1] != vz;
			}
		}
		if (sides[0] != vx) vx = 0;
		if (sides[1] != vz) vz = 0;
		if (vy != dy) vy = 0;
		x += sides[0];
		y += dy;
		z += sides[1];
		onGround = lands;
		fallen = onGround || dy > 0 ? 0 : fallen - dy;
		deepest = Math.max(deepest, fallen);
	}

	private double[] sides(Box body, boolean sneaks) {
		double dx = vx;
		double dz = vz;
		boolean first = Math.abs(vx) >= Math.abs(vz);
		if (first) dx = alongX(body, dx, sneaks);
		dz = alongZ(body.moved(first ? dx : 0, 0, 0), dz, sneaks);
		if (!first) dx = alongX(body.moved(0, 0, dz), dx, sneaks);
		return new double[] {dx, dz};
	}

	private double up(Box b, double by, boolean sneaks) {
		double left = by;
		for (Box o : boxes(b, sneaks)) {
			if (over(b.minX, b.maxX, o.minX, o.maxX) && over(b.minZ, b.maxZ, o.minZ, o.maxZ)) left = until(b.minY, b.maxY, o.minY, o.maxY, left);
		}
		return left;
	}

	private double alongX(Box b, double by, boolean sneaks) {
		double left = by;
		for (Box o : boxes(b, sneaks)) {
			if (over(b.minY, b.maxY, o.minY, o.maxY) && over(b.minZ, b.maxZ, o.minZ, o.maxZ)) left = until(b.minX, b.maxX, o.minX, o.maxX, left);
		}
		return left;
	}

	private double alongZ(Box b, double by, boolean sneaks) {
		double left = by;
		for (Box o : boxes(b, sneaks)) {
			if (over(b.minY, b.maxY, o.minY, o.maxY) && over(b.minX, b.maxX, o.minX, o.maxX)) left = until(b.minZ, b.maxZ, o.minZ, o.maxZ, left);
		}
		return left;
	}

	private static boolean over(double min, double max, double otherMin, double otherMax) {
		return max - TOUCH > otherMin && min + TOUCH < otherMax;
	}

	/** How far of that way the body gets before it meets the other. */
	private static double until(double min, double max, double otherMin, double otherMax, double by) {
		if (by > 0 && max - TOUCH <= otherMin) return Math.min(by, Math.max(0, otherMin - max));
		if (by < 0 && min + TOUCH >= otherMax) return Math.max(by, Math.min(0, otherMax - min));
		return by;
	}

	private List<Box> boxes(Box near, boolean sneaks) {
		List<Box> boxes = new ArrayList<>();
		for (int bx = (int) Math.floor(near.minX) - 1; bx <= near.maxX + 1; bx++) {
			for (int by = (int) Math.floor(near.minY) - 1; by <= near.maxY + 1; by++) {
				for (int bz = (int) Math.floor(near.minZ) - 1; bz <= near.maxZ + 1; bz++) {
					Box box = box(new Pos(bx, by, bz), near.minY, sneaks);
					if (box != null) boxes.add(box);
				}
			}
		}
		return boxes;
	}

	private Box box(Pos p, double feet, boolean sneaks) {
		Cell cell = grid.cell(p);
		Gap gap = Gap.of(cell);
		if (cell.givesWay() && cell.top() == 1) {
			boolean holds = feet > p.y() + 1 - 1e-5 && !sneaks;
			if (holds) return new Box(p.x(), p.y() + 0.875, p.z(), p.x() + 1, p.y() + 1, p.z() + 1);
			return cell.equals(Cell.PLATFORM) ? new Box(p.x(), p.y(), p.z(), p.x() + 1, p.y() + 0.125, p.z() + 1) : null;
		}
		if (cell.hasRoom()) {
			if (gap.equals(Gap.WHOLE)) return null;
			// The leaf is what is not free.
			return new Box(p.x() + (gap.maxX() < 1 ? gap.maxX() : 0), p.y(), p.z() + (gap.maxZ() < 1 ? gap.maxZ() : 0), p.x() + (gap.minX() > 0 ? gap.minX() : 1),
				p.y() + 1, p.z() + (gap.minZ() > 0 ? gap.minZ() : 1));
		}
		return new Box(p.x(), p.y(), p.z(), p.x() + 1, p.y() + (cell.top() > 0 ? cell.top() : 1), p.z() + 1);
	}
}
