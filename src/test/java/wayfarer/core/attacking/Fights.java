package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.attacking.FightOdds.Strikes;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

/** What the tests of a fight have in common: the usual mob, which strikes every 20 ticks, and a player with 20 health and a charged sword. */
final class Fights {
	static final Pos FEET = new Pos(0, 1, 0);
	static final Ground FLAT = new Ground((_, y, _) -> y == 0 ? Cell.SOLID : Cell.OPEN);
	static final Charge CHARGED = new Charge(1.6, 20);
	static final Foe ZOMBIE = foe(6, 3, 0.23, 0, true, 2, Attack.HITS, false);
	static final Foe BLOCKED_ZOMBIE = foe(6, 3, 0.23, 0, true, 2, Attack.HITS, true);

	/** One that nothing pushes away, as on a stairway, behind the shield of the player. */
	static final Foe ZOMBIE_ON_STAIRS = foe(6, 3, 0.23, 0, false, 2, Attack.HITS, true);

	/** Vanilla: with an iron spear, which reaches 2.25 blocks and adds 0.95 for each block a second from 0.92 on. */
	static final Foe ZOMBIE_WITH_SPEAR = new Foe(6, 0.23, 0, true, 2,
		new Strikes(Attack.HITS, 2.25, closer -> FightOdds.charge(3, closer, 0.95, 0.92), 20, false, Hurl.AS_USUAL));

	private Fights() {
	}

	static Foe foe(int hits, double damage, double speed, double resistance, boolean room, double above, Attack attack, boolean blocked) {
		return new Foe(hits, speed, resistance, room, above, new Strikes(attack, Melee.MOB_REACH, _ -> damage, 20, blocked, Hurl.AS_USUAL));
	}

	/** One that the player can hit now, but that saves them nothing in the rest of the fight. */
	static Melee melee(At at, double half, double reach, double mine, int recovering, int quiet, Foe foe) {
		return new Melee(at, half, reach, _ -> mine, _ -> true, recovering, quiet, Melee.NOT_SENT, true, 0, foe, Melee.Sight.CLEAR);
	}

	/** The same one, but each hit on it saves that much. */
	static Melee worth(double worth, Melee mob) {
		return new Melee(mob.at(), mob.half(), mob.reach(), mob.mine(), mob.level(), mob.recovering(), mob.quiet(), mob.sent(), mob.open(), worth, mob.foe(), mob.sight());
	}

	static Melee zombie(double x, double z, int recovering, int quiet, Foe foe) {
		return melee(new At(x, z), 0.3, 1.43, 3, recovering, quiet, foe);
	}

	static Me me(int guard) {
		return new Me(guard, 0, CHARGED, 20, Hurt.NOT);
	}

	static Around around(List<Melee> mobs, List<Blast> blasts, List<Shot> shots, Goal goal, boolean leaves, int guard) {
		return new Around(mobs, blasts, shots, goal, leaves, me(guard), Patience.ANY_TIME);
	}

	/** On flat ground, where no throw matters. */
	static Falls noFalls(Path path) {
		return new Falls(FLAT, FEET, path, 20);
	}

	/** From 0 0 to the south by that much in each tick. */
	static Path path(double vz, int ticks) {
		return new Path(new At(0, 0), IntStream.rangeClosed(1, ticks).mapToObj(t -> new At(0, vz * t)).toList());
	}
}
