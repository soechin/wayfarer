package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where a player gets who holds the same keys for some ticks, or some and then others, and lets go of them where they would slide into danger. It moves
 * them as vanilla does ({@code LivingEntity.travelInAir}), with a jump where there is a step.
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
	 * @param path   where the player is after each tick
	 * @param higher how much higher than now their feet are then, below 0 when they have come down
	 * @param danger how much more of the body is over danger than now when it has slid on after the first tick, from 0 to 1
	 * @param goes   whether the keys do anything in the first tick; without keys they do not
	 * @param climbs whether the player has to jump in the first tick
	 */
	public record Result(List<At> path, List<Double> higher, double danger, boolean goes, boolean climbs) {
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
	private boolean sprints;
	private Pos feet;
	private double x;
	private double y;
	private double z;
	private double vx;
	private double vy;
	private double vz;
	private boolean onGround;

	private Stride(Ground ground, Pos feet, Motion m) {
		this.ground = ground;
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

	/**
	 * @param place where the player belongs in the grid, which may be in the air
	 * @param yaw   where the player looks all the way
	 * @param legs  at least one, in the order in which they come
	 */
	public static Result of(Ground ground, Pos place, Motion m, double yaw, List<Leg> legs) {
		List<At> path = new ArrayList<>();
		List<Double> higher = new ArrayList<>();
		Pos feet = ground.below(place);
		if (feet == null) {
			// Above a deep drop no key helps.
			for (int t = 0; t < legs.getLast().until(); t++) path.add(new At(m.x(), m.z()));
			return new Result(path, Collections.nCopies(path.size(), 0.0), 0, false, false);
		}
		Stride stride = new Stride(ground, feet, m);
		boolean climbs = stride.climbs(legs.getFirst().keys().x(yaw), legs.getFirst().keys().z(yaw));
		double before = stride.danger();
		double danger = 0;
		boolean first = false;
		for (Leg leg : legs) {
			double toX = leg.keys().x(yaw);
			double toZ = leg.keys().z(yaw);
			stride.sprints = leg.sprints();
			while (path.size() < leg.until()) {
				boolean goes = leg.keys() != Keys.NONE && stride.isSafe(toX, toZ, before);
				stride.move(goes ? toX : 0, goes ? toZ : 0);
				if (path.isEmpty()) {
					first = goes;
					danger = Math.max(0, stride.dangerAtRest() - before);
				}
				path.add(new At(stride.x, stride.z));
				higher.add(stride.y - m.y());
			}
		}
		return new Result(path, higher, danger, first, first && climbs);
	}

	/** Whether the player does not slide into more danger when they press the keys for one more tick than they are in, or slide into without. */
	private boolean isSafe(double toX, double toZ, double before) {
		Stride next = new Stride(this);
		next.move(toX, toZ);
		return next.dangerAtRest() <= Math.max(before, Math.max(danger(), dangerAtRest())) + EPSILON;
	}

	private double danger() {
		return ground.danger(feet, x, z);
	}

	/** The danger where the player comes to rest without keys, see {@link Motion#coast}. */
	private double dangerAtRest() {
		return ground.danger(feet, x + vx / (1 - kept()), z + vz / (1 - kept()));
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
		Pos next = ground.column(feet, (int) Math.floor(x), (int) Math.floor(z)).feet();
		if (next != null) feet = next;
		double floor = ground.floor(feet, x, z, over);
		onGround = floor >= y && vy <= 0;
		y = Math.max(y, floor);
		vy = onGround ? 0 : (vy - Body.GRAVITY) * Body.VERTICAL_DRAG;
	}
}
