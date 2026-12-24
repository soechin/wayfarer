package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * A mob that comes to the player, whatever its kind.
 *
 * @param at         where the client shows it
 * @param half       half its width
 * @param reach      how near its middle is to that of the player when it can hurt them, along x and along z: the area is a square
 * @param mine       how far the player reaches from their middle to its body, level with the ground
 * @param recovering in how many game ticks the next hit on it counts, {@link Weapon#RECOVERY} when it is hit right now
 * @param quiet      for how many game ticks it cannot hit, because it has just done so
 */
public record Melee(At at, double half, double reach, double mine, int recovering, int quiet, Foe foe) {
	/** Vanilla: how often a mob hits that stays at the player ({@code MeleeAttackGoal.resetAttackCooldown}). */
	public static final int BETWEEN_BLOWS = 20;
	/**
	 * Vanilla: the server tells the client where a mob is every 3 ticks ({@code EntityType.updateInterval}), so it can be up to that much ahead of
	 * what is shown. Design choice: one more, for news that come late. Cost: the player keeps a little farther away.
	 */
	static final int UNSEEN = 3 + 1;
	/** Derived: a mob is seen in reach, the click is sent in that tick, and the server handles it in the next one. */
	static final int UNTIL_HIT = 2;

	/** What it costs the player when it gets to them. A creeper only begins to swell then. */
	double damage() {
		return foe.attack() == Attack.EXPLODES ? 0 : foe.damage();
	}

	/** Half of how much farther the player reaches than the mob: when it is there, there is as much time to hit it as to get away. */
	double halfWindow() {
		return (mine + half - reach) / 2;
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

	/** Whether the player at that tick can hit one that is shown there. */
	boolean isInReach(Pursuit mob, At player) {
		return Math.hypot(Math.max(0, Math.abs(mob.x() - player.x()) - half), Math.max(0, Math.abs(mob.z() - player.z()) - half)) < mine;
	}

	/**
	 * How likely it gets to the player before the next hit on it lands, and before the one after that. What the client shows is up to {@link #UNSEEN}
	 * ticks old, and each age as likely.
	 *
	 * @param landing when the next hit on it lands
	 */
	double chance(List<Pursuit> walk, Path player, int landing) {
		return IntStream.rangeClosed(0, UNSEEN).filter(age -> room(walk, player, landing, age) < 0 || comesBack(walk.get(landing + age), player, landing)).count()
			/ (UNSEEN + 1.0);
	}

	/** Whether it can get to the player in so many ticks when they stand there. */
	public boolean arrives(At player, int ticks) {
		Path stands = new Path(player, Collections.nCopies(ticks, player));
		return room(walk(stands), stands, ticks, UNSEEN) < 0;
	}

	/** How likely it gets to a player who stands there before their shield is up. */
	double chanceBefore(List<Pursuit> walk, Path player, int guard) {
		return IntStream.rangeClosed(0, UNSEEN).filter(age -> guard > 0 && room(walk, player, guard, age) < 0).count() / (UNSEEN + 1.0);
	}

	/** How much farther it stays from the player than it reaches at least until then, as long as it can hit, when what is shown is that old. */
	double room(List<Pursuit> walk, Path player, int until, int age) {
		return IntStream.rangeClosed(quiet + 1, until).mapToDouble(t -> room(walk.get(t + age), player.at(t))).min().orElse(halfWindow());
	}

	private boolean comesBack(Pursuit mob, Path player, int landing) {
		Pursuit pushed = mob.hit(player.at(landing));
		for (int t = landing + 1; t <= Math.min(player.ticks(), landing + Weapon.RECOVERY + UNTIL_HIT); t++) {
			pushed = pushed.next(player.at(t));
			if (t > quiet && room(pushed, player.at(t)) < 0) return true;
		}
		return false;
	}

	private double room(Pursuit mob, At player) {
		return Math.max(Math.abs(mob.x() - player.x()), Math.abs(mob.z() - player.z())) - reach;
	}
}
