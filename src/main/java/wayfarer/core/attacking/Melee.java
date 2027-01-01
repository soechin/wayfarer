package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Ground.Landing;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

/**
 * A mob that comes to the player, whatever its kind.
 *
 * @param at         where the client shows it
 * @param half       half its width
 * @param reach      how near its middle is to that of the player when it can hurt them, along x and along z: the area is a square
 * @param mine       how far the player reaches from their middle to its body, level with the ground, when their feet are so much higher than now
 * @param level      whether it is high enough up, and not too high, to hurt the player and to be in their way when their feet are so much higher than now
 * @param recovering in how many game ticks the next hit on it counts
 * @param quiet      for how many game ticks it cannot hit, because it has just done so, or {@link #CALM}
 * @param sent       in how many game ticks the hit lands that the player has sent already, or {@link #NOT_SENT}
 * @param open       whether the player could hit it right now, as far as nothing is in between
 * @param worth      the health that the player saves when a hit at full strength lands on it, see {@link FightOdds#worth}
 * @param sight      whether the player would see it from elsewhere, as far as blocks are in between
 */
public record Melee(At at, double half, double reach, DoubleUnaryOperator mine, DoublePredicate level, int recovering, int quiet, int sent, boolean open, double worth, Foe foe,
		Sight sight) {
	/** Tells whether no block is between the mob, where it is now, and a player who is there with their feet so much higher than now. */
	@FunctionalInterface
	public interface Sight {
		/** No block is in between, wherever the player is. */
		Sight CLEAR = (_, _) -> true;

		boolean isOpen(At at, double higher);
	}

	/** No hit is on its way. */
	public static final int NOT_SENT = -1;
	/** It does nothing as long as the player does not hit it. What it does then is foreseen from the next tick on. */
	public static final int CALM = 1000;
	/**
	 * Vanilla: the server tells the client where a mob is every 3 ticks ({@code EntityType.updateInterval}), so it can be up to that much ahead of
	 * what is shown. Design choice: one more, for news that come late. Cost: the player keeps a little farther away.
	 */
	static final int UNSEEN = 3 + 1;
	/** Vanilla: how far from its body a mob hits as a rule ({@code Mob.DEFAULT_ATTACK_REACH}). */
	public static final double MOB_REACH = Math.sqrt(2.04) - 0.6;
	/** Derived: a mob is seen in reach, the click is sent in that tick, and the server handles it in the next one. */
	public static final int UNTIL_HIT = 2;

	/** The same for a player who does not hit it, whatever it does. */
	public Melee notToHit() {
		return new Melee(at, half, reach, _ -> 0, level, recovering, quiet, sent, false, 0, foe, sight);
	}

	/**
	 * What it costs the player when it gets to them. A creeper only begins to swell then, and an archer still shoots.
	 *
	 * @param closer by how many blocks they get closer to each other in that tick
	 */
	double damage(double closer) {
		return foe.attack() == Attack.HITS ? foe.damage(closer) : 0;
	}

	private static double far(List<Pursuit> course, Path player, int tick) {
		return player.at(tick).distance(course.get(tick).x(), course.get(tick).z());
	}

	/** Half of how much farther the player reaches from here than the mob: when it is there, there is as much time to hit it as to get away. */
	double halfWindow() {
		return (mine.applyAsDouble(0) + half - reach) / 2;
	}

	/**
	 * How it goes on when nothing hits it, as the client will show it: now, after each tick of the path, and for the {@link #UNSEEN} ticks after
	 * that, which the server is ahead.
	 */
	List<Pursuit> walk(Path player) {
		List<Pursuit> walk = new ArrayList<>();
		walk.add(recovering == 0 ? Pursuit.walking(foe, at, player.at(0)) : Pursuit.flying(foe, at, player.at(0), Weapon.RECOVERY - recovering));
		for (int t = 1; t <= player.ticks() + UNSEEN; t++) walk.add(walk.getLast().next(player.at(t - UNSEEN)));
		return walk;
	}

	/**
	 * In which tick the player runs into the mob, which one far below or above them is not in the way for. Vanilla: bodies that touch push each other away ({@code LivingEntity.pushEntities}). Design choice: so
	 * nobody gets through. Cost: a player who could squeeze past a mob does not think of it.
	 */
	int meets(Path player) {
		List<Pursuit> walk = walk(player);
		return IntStream.rangeClosed(1, player.ticks()).filter(t -> {
			Pursuit mob = walk.get(t);
			double far = player.at(t).distance(mob.x(), mob.z());
			return level.test(player.higher(t)) && far < half + Body.HALF_WIDTH && far < player.at(t - 1).distance(mob.x(), mob.z());
		}).findFirst().orElse(Hits.NEVER);
	}

	/** Whether the player can hit one that is shown there from where they are in that tick, which also takes how high up they are then. */
	boolean isInReach(Pursuit mob, Path player, int tick) {
		At at = player.at(tick);
		return Math.hypot(Math.max(0, Math.abs(mob.x() - at.x()) - half), Math.max(0, Math.abs(mob.z() - at.z()) - half)) < mine.applyAsDouble(player.higher(tick));
	}

	/**
	 * Measured: of the mobs that struck a player who stood still, zombies, vindicators and wither skeletons struck again before their time after 33 of 195
	 * blows, and any tick from the 6th on was about as likely. Vanilla: their goal ends when they are where they wanted to go, and begins anew without
	 * a wait ({@code MeleeAttackGoal.start}). Those that strike in another rhythm do it in another way. Spiders and piglin brutes did not do so either.
	 * Design choice: to reckon with it for all that strike once in a round. Cost: the player is a little more careful with those than they need to be.
	 */
	static final int SOONEST = 6;
	/** How likely it does so in each tick from then on. Derived: the 33 of 195 in even parts for all of them until the next blow is due. */
	static final double EARLY = 33.0 / 195 / (Patience.ROUND - SOONEST);

	/** From when on it may strike when its next blow is due at that time. */
	private int soonest(int next) {
		return foe.isHasty() ? next - Patience.ROUND + SOONEST : next;
	}

	/**
	 * Where it is now and after each tick of the path.
	 *
	 * @param age     how many ticks the server is ahead of what the client shows, up to {@link #UNSEEN}, each as likely
	 * @param landing when the next hit on it lands, or later than the path goes
	 */
	List<Pursuit> course(List<Pursuit> walk, Path player, int age, int landing) {
		List<Pursuit> course = new ArrayList<>(walk.subList(age, age + 1 + Math.min(player.ticks(), landing)));
		for (int t = course.size() - 1; t < player.ticks(); t++) course.add((t == landing ? course.get(t).hit(player.at(t)) : course.get(t)).next(player.at(t + 1)));
		return course;
	}

	/**
	 * What it does to the player on that course until the hit after the next one lands, or as far as the path goes when the player does not hit it.
	 *
	 * @param falls   where they are thrown
	 * @param landing when the next hit on it lands, or later than the path goes
	 * @param kills   whether that kills it
	 */
	List<Blow> blows(List<Pursuit> course, Path player, Falls falls, int landing, boolean kills) {
		List<Blow> blows = new ArrayList<>();
		int until = Math.min(player.ticks(), kills ? landing : landing + Weapon.RECOVERY + UNTIL_HIT);
		int next = quiet + 1;
		double toward = Blow.toward(at.x() - player.now().x(), at.z() - player.now().z());
		for (int t = 1; t <= until; t++) {
			Pursuit mob = course.get(t);
			// Vanilla: bodies that touch push each other away (LivingEntity.pushEntities), so none gets through the player to the other side.
			if (player.at(t).distance(mob.x(), mob.z()) > half + Body.HALF_WIDTH) toward = Blow.toward(mob.x() - player.at(t).x(), mob.z() - player.at(t).z());
			if (t < soonest(next) || room(mob, player, t) >= 0) continue;
			double damage = damage(far(course, player, t - 1) - far(course, player, t));
			if (damage == 0) continue;
			double likely = t >= next ? 1 : EARLY;
			Hurl hurl = foe.strikes().hurl();
			blows.add(new Blow(t, toward, 0, damage, falls.thrown(hurl, t, toward), likely, foe.blocked()));
			List<Landing> hurled = foe.blocked() ? falls.behindShield(hurl, t, toward) : List.of();
			if (!hurled.isEmpty()) blows.add(new Blow(t, toward, 0, 0, hurled, likely * Falls.often(hurl), false));
			if (t >= next) next = t + foe.every();
		}
		return blows;
	}

	/**
	 * How much farther it stays from the player than it reaches at least until then, as long as it can hit, when the server is furthest ahead. It does
	 * not matter how near an archer is.
	 */
	double room(List<Pursuit> walk, Path player, int until) {
		if (foe.attack() == Attack.SHOOTS) return halfWindow();
		return IntStream.rangeClosed(quiet + 1, until).mapToDouble(t -> room(walk.get(t + UNSEEN), player, t)).min().orElse(halfWindow());
	}

	/** Without end while it is too far above or below the player. */
	private double room(Pursuit mob, Path player, int tick) {
		At at = player.at(tick);
		return level.test(player.higher(tick)) ? Math.max(Math.abs(mob.x() - at.x()), Math.abs(mob.z() - at.z())) - reach : Double.POSITIVE_INFINITY;
	}
}
