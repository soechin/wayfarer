package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where a player gets who holds the same keys for some ticks, or some and then others, and lets go of them where they would slide into danger. It moves
 * them as vanilla does ({@code LivingEntity.travelInAir}), with a jump where there is a step. On ground {@link Ground#withDrops} they can go down a drop that
 * hurts, when they mean to or cannot help it, and it tells what that costs.
 */
public final class Stride {
	/** Vanilla: how many times as fast a player is who sprints. {@code LivingEntity.SPEED_MODIFIER_SPRINTING} adds 0.3 of the speed. */
	public static final double SPRINT = 1.3;
	/** Vanilla: how much a jump adds to the speed of a player who sprints ({@code LivingEntity.jumpFromGround}). */
	private static final double SPRINT_JUMP = 0.2;
	/** Rounding must not count as more danger than there was before. */
	private static final double EPSILON = 1e-6;
	/**
	 * Design choice: a jump begins when the body is that close to a higher block. Derived: it walks 0.2 blocks in a tick, and after 2 ticks a jump is still
	 * lower than the block (0.42 and 0.75). Cost: whoever sprints, or comes nearer than that before they jump, runs against the block first and loses their speed.
	 */
	private static final double JUMP_BEFORE = 0.4;

	/** The middle of the body after a tick. */
	public record At(double x, double z) {
		public double distance(double toX, double toZ) {
			return Math.hypot(toX - x, toZ - z);
		}
	}

	/**
	 * A fall that hurts.
	 *
	 * @param tick   when it ends, or the last tick when they are still in the air then
	 * @param damage the health that it costs
	 */
	public record Fell(int tick, double damage) {
	}

	/**
	 * @param path   where the player is after each tick
	 * @param higher how much higher than now their feet are then, below 0 when they have come down
	 * @param danger how much more of the body is over danger than now when it has slid on after the first tick, from 0 to 1
	 * @param goes   whether the keys do anything in the first tick; without keys they do not
	 * @param climbs whether the player has to jump in the first tick
	 * @param falls  the falls that hurt
	 * @param halts  whether they let go of the keys before a drop that they could go down as well
	 */
	public record Result(List<At> path, List<Double> higher, double danger, boolean goes, boolean climbs, List<Fell> falls, boolean halts) {
	}

	/**
	 * Some keys that the player holds.
	 *
	 * @param sprints whether they sprint meanwhile, which vanilla allows only with a key that leads forward
	 * @param until   the tick in which they let go of them, counted from the beginning of the way
	 */
	public record Leg(Keys keys, boolean sprints, int until) {
	}

	private final Ground ground;
	/** The speed that one tick of keys adds on the ground, and the part of the speed that is kept there. */
	private final double push;
	private final double keep;
	/** Whether they mean to go down a drop. */
	private final boolean down;
	private final List<Fell> falls = new ArrayList<>();
	/** How high the player has been since they stood last. */
	private double top;
	private boolean sprints;
	private Pos feet;
	private double x;
	private double y;
	private double z;
	private double vx;
	private double vy;
	private double vz;
	private boolean onGround;

	private Stride(Ground ground, Pos feet, Motion m, boolean down) {
		this.ground = ground;
		this.down = down;
		top = m.y();
		this.feet = feet;
		x = m.x();
		y = m.y();
		z = m.z();
		vx = m.vx();
		vy = m.vy();
		vz = m.vz();
		onGround = m.onGround();
		push = onGround ? m.push() : Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION);
		keep = onGround ? m.keep() : Body.keep(true, Body.FRICTION);
	}

	private Stride(Stride other) {
		ground = other.ground;
		push = other.push;
		keep = other.keep;
		down = other.down;
		top = other.top;
		sprints = other.sprints;
		feet = other.feet;
		x = other.x;
		y = other.y;
		z = other.z;
		vx = other.vx;
		vy = other.vy;
		vz = other.vz;
		onGround = other.onGround;
	}

	/** The same keys all the way, see the other one. */
	public static Result of(Ground ground, Pos place, Motion m, Keys keys, double yaw, boolean sprints, int ticks) {
		return of(ground, place, m, yaw, List.of(new Leg(keys, sprints, ticks)));
	}

	/** The same for a player who means to go down where a drop is, instead of letting go of the keys. */
	public static Result down(Ground ground, Pos place, Motion m, Keys keys, double yaw, boolean sprints, int ticks) {
		return of(ground, place, m, yaw, List.of(new Leg(keys, sprints, ticks)), true);
	}

	/**
	 * @param place where the player belongs in the grid, which may be in the air
	 * @param yaw   where the player looks all the way
	 * @param legs  at least one, in the order in which they come
	 */
	public static Result of(Ground ground, Pos place, Motion m, double yaw, List<Leg> legs) {
		return of(ground, place, m, yaw, legs, false);
	}

	private static Result of(Ground ground, Pos place, Motion m, double yaw, List<Leg> legs, boolean down) {
		List<At> path = new ArrayList<>();
		List<Double> higher = new ArrayList<>();
		Pos feet = ground.below(place);
		if (feet == null) {
			// Above a deep drop no key helps.
			for (int t = 0; t < legs.getLast().until(); t++) path.add(new At(m.x(), m.z()));
			return new Result(path, Collections.nCopies(path.size(), 0.0), 0, false, false, List.of(), false);
		}
		Stride stride = new Stride(ground, feet, m, down);
		boolean climbs = stride.climbs(legs.getFirst().keys().x(yaw), legs.getFirst().keys().z(yaw));
		double before = stride.danger(!down);
		double worse = stride.danger(false);
		double danger = 0;
		boolean first = false;
		boolean halts = false;
		for (Leg leg : legs) {
			double toX = leg.keys().x(yaw);
			double toZ = leg.keys().z(yaw);
			stride.sprints = leg.sprints();
			while (path.size() < leg.until()) {
				boolean goes = leg.keys() != Keys.NONE && stride.isSafe(toX, toZ, before);
				halts |= leg.keys() != Keys.NONE && !goes && stride.isBeforeDrop(toX, toZ);
				stride.move(goes ? toX : 0, goes ? toZ : 0);
				if (path.isEmpty()) {
					first = goes;
					danger = Math.max(0, stride.dangerAtRest(false) - worse);
				}
				path.add(new At(stride.x, stride.z));
				higher.add(stride.y - m.y());
				stride.land(path.size());
			}
		}
		if (!stride.onGround) stride.fell(path.size(), ground.floor(stride.feet, stride.x, stride.z, stride.y));
		return new Result(path, higher, danger, first, first && climbs, stride.falls, halts);
	}

	/** Whether the player does not slide into more danger when they press the keys for one more tick than they are in, or slide into without. */
	private boolean isSafe(double toX, double toZ, double before) {
		Stride next = new Stride(this);
		next.move(toX, toZ);
		return next.dangerAtRest(!down) <= Math.max(before, Math.max(danger(!down), dangerAtRest(!down))) + EPSILON;
	}

	/** Whether the player slides over a drop, or farther over it, when they press the keys for one more tick. */
	private boolean isBeforeDrop(double toX, double toZ) {
		Stride next = new Stride(this);
		next.move(toX, toZ);
		return next.dangerAtRest(true) > next.dangerAtRest(false) + EPSILON;
	}

	private double danger(boolean drops) {
		return ground.danger(feet, x, z, drops);
	}

	/** The danger where the player comes to rest without keys, see {@link Motion#coast}. */
	private double dangerAtRest(boolean drops) {
		return ground.danger(feet, x + vx / (1 - kept()), z + vz / (1 - kept()), drops);
	}

	/** Takes note of a fall that has just ended. */
	private void land(int tick) {
		top = Math.max(top, y);
		if (!onGround) return;
		fell(tick, y);
		top = y;
	}

	/** @param floor how high they have come down, or without end below them when that is not known */
	private void fell(int tick, double floor) {
		double damage = floor == Double.NEGATIVE_INFINITY ? 0 : ground.damage(top - floor);
		if (damage > 0) falls.add(new Fell(tick, damage));
	}

	private double kept() {
		return onGround ? keep : Body.keep(false, Body.FRICTION);
	}

	private boolean climbs(double toX, double toZ) {
		return onGround && ground.touches(feet, x + toX * JUMP_BEFORE, z + toZ * JUMP_BEFORE, Ground.Side.CLIMB);
	}

	private void move(double toX, double toZ) {
		double faster = (onGround ? push : Body.push(false, Body.MOVEMENT_SPEED, Body.FRICTION)) * (sprints ? SPRINT : 1);
		double kept = kept();
		if (climbs(toX, toZ)) {
			vy = Body.JUMP_STRENGTH;
			if (sprints) faster += SPRINT_JUMP;
		}
		vx += toX * faster;
		vz += toZ * faster;
		double from = y;
		y = Math.max(y + vy, ground.floor(feet, x, z, y));
		// Vanilla: what stands on the ground walks up a low step, and what is in the air does not.
		double over = onGround && y <= from ? y + Body.STEP_HEIGHT : y;
		boolean inWall = ground.isBlocked(feet, x, z, over);
		if (!inWall && ground.isBlocked(feet, x + vx, z, over)) vx = 0;
		x += vx;
		if (!inWall && ground.isBlocked(feet, x, z + vz, over)) vz = 0;
		z += vz;
		vx *= kept;
		vz *= kept;
		feet = ground.onward(feet, x, z, over);
		double floor = ground.floor(feet, x, z, over);
		onGround = floor >= y && vy <= 0;
		y = Math.max(y, floor);
		vy = onGround ? 0 : (vy - Body.GRAVITY) * Body.VERTICAL_DRAG;
	}
}
