package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Stride.At;

/**
 * A mob that is after the player, and how vanilla moves it on flat ground from one tick to the next ({@code LivingEntity.travelInAir}): straight at
 * them, and for a while away from them after a hit. Measured: the first game tick after a hit moved a zombie by 0.32, an enderman by 0.08 and a
 * hoglin by 0.02 blocks, which is what this says.
 *
 * @param y  how high it is above the ground
 * @param vx what is left of its speed for the next tick, like {@code vz} and {@code vy}
 */
record Pursuit(Foe foe, double x, double z, double y, double vx, double vz, double vy) {
	/** Vanilla: how fast a hit throws a mob that feels all of it, away from the player and up ({@code LivingEntity.dealDefaultKnockback}). */
	private static final double PUSH = 0.4;
	/** Vanilla: what the extra push of a player who sprints adds to half of that ({@code Player.getKnockback}). */
	private static final double SPRINT_PUSH = 0.5;
	/** Vanilla: gravity also pulls at a mob that stands on the ground. */
	private static final double AT_REST = -Body.GRAVITY * Body.VERTICAL_DRAG;

	/** One that walks at the player already. */
	static Pursuit walking(Foe foe, At at, At player) {
		double far = player.distance(at.x(), at.z());
		double part = far == 0 ? 0 : step(foe.speed()) * Body.keep(true, Body.FRICTION) / far;
		return new Pursuit(foe, at.x(), at.z(), 0, (player.x() - at.x()) * part, (player.z() - at.z()) * part, AT_REST);
	}

	/** One that was hit so many ticks ago, and has got to where it is by that. */
	static Pursuit flying(Foe foe, At at, At player, int ticks) {
		Pursuit mob = walking(foe, at, player).hit(player);
		for (int t = 0; t < ticks; t++) mob = mob.next(player);
		return new Pursuit(foe, at.x(), at.z(), mob.y, mob.vx, mob.vz, mob.vy);
	}

	/** How far it walks in a game tick, once it is as fast as it gets. */
	static double step(double speed) {
		return push(true, speed) / (1 - Body.keep(true, Body.FRICTION));
	}

	/**
	 * Whether the hit of a player who sprints pushes the mob at least as far away as another one. Vanilla: the server adds the push of a sprint where
	 * the player looked in the tick before ({@code Player.causeExtraKnockback}), so a player who has just run away draws the mob toward them.
	 *
	 * @param off the angle between where the player has looked and the mob, in degrees
	 */
	static boolean isPushedAway(double off) {
		return PUSH / 2 + SPRINT_PUSH * Math.cos(Math.toRadians(off)) >= PUSH;
	}

	/** The same mob when the player hits it. Vanilla: one that feels nothing of a push keeps its speed as well ({@code LivingEntity.knockback}). */
	Pursuit hit(At player) {
		if (foe.resistance() >= 1) return this;
		double far = player.distance(x, z);
		double part = far == 0 ? 0 : PUSH * foe.felt() / far;
		return new Pursuit(foe, x, z, y, vx / 2 - (player.x() - x) * part, vz / 2 - (player.z() - z) * part,
			y > 0 ? vy : Math.min(PUSH, vy / 2 + PUSH * foe.felt()));
	}

	/** The same mob a tick later. */
	Pursuit next(At player) {
		boolean onGround = y == 0;
		double far = player.distance(x, z);
		double push = push(onGround, foe.speed());
		// It stops when it is there.
		double part = far > push ? push / far : 0;
		double byX = vx + (player.x() - x) * part;
		double byZ = vz + (player.z() - z) * part;
		double up = Math.clamp(y + vy, 0, foe.above());
		double keep = Body.keep(onGround, Body.FRICTION);
		return new Pursuit(foe, x + byX, z + byZ, up, byX * keep, byZ * keep, up > 0 ? ((y + vy > up ? 0 : vy) - Body.GRAVITY) * Body.VERTICAL_DRAG : AT_REST);
	}

	/** Vanilla: a mob does not press its key altogether, but only as much as its speed says ({@code Mob.setSpeed}). */
	private static double push(boolean onGround, double speed) {
		return Body.push(onGround, speed, Body.FRICTION) * speed;
	}
}
