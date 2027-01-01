package wayfarer.core.attacking;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * What a fight can cost, for a player who steps out of the way of blows and arrows and hits each time it counts, see {@link Footwork}. The rules
 * come from how vanilla moves mobs, the numbers from fights in the game (26.4.1, normal difficulty, no armor, 8 of each kind, with a bare hand or
 * a stone sword).
 */
public final class FightOdds {
	/** How a mob hurts the player. */
	public enum Attack {
		HITS, EXPLODES, SHOOTS
	}

	/** How a mob throws the player with a blow. */
	public enum Hurl {
		/** Straight away from it, and not when a shield stops the blow. */
		AS_USUAL,
		/** In any direction, also when a shield stops the blow. */
		ANYWHERE,
		/** Straight away from it and farther than the others, and much farther every other time when a shield stops the blow. */
		FAR
	}

	/**
	 * How a mob hurts the player.
	 *
	 * @param reach   how far from its body it hits
	 * @param damage  what one hit, arrow or explosion of it costs them when the two of them get closer to each other by so many blocks in that tick, which matters for a spear
	 * @param every   how many game ticks after one hit the next one can come
	 * @param blocked whether they have a shield that stops it, and is for it
	 * @param hurl    how it throws them
	 */
	public record Strikes(Attack attack, double reach, DoubleUnaryOperator damage, int every, boolean blocked, Hurl hurl) {
	}

	/**
	 * A mob that hits back.
	 *
	 * @param hits       how many hits kill it
	 * @param speed      its movement speed, as the attribute
	 * @param resistance the part of a push that it does not feel, from 0 to 1
	 * @param room       whether there is room to push it away
	 * @param above      how much room is above it, because a push also lifts it, and in the air it hardly walks
	 * @param strikes    how it hurts the player
	 */
	public record Foe(int hits, double speed, double resistance, boolean room, double above, Strikes strikes) {
		/** How far it walks in a game tick. */
		public double step() {
			return Pursuit.step(speed);
		}

		/** The same one while something keeps it from coming. */
		public Foe standing() {
			return new Foe(hits, 0, resistance, room, above, strikes);
		}

		/** The same one after one more hit. */
		private Foe hit() {
			return new Foe(hits - 1, speed, resistance, room, above, strikes);
		}

		Attack attack() {
			return strikes.attack();
		}

		/** How far from its body it hits. */
		public double reach() {
			return strikes.reach();
		}

		/** What a hit of it costs a player who stands still. */
		public double damage() {
			return damage(step());
		}

		/** What it costs when the two of them get closer to each other by so many blocks in that tick. */
		double damage(double closer) {
			return strikes.damage().applyAsDouble(closer);
		}

		int every() {
			return strikes.every();
		}

		boolean blocked() {
			return strikes.blocked();
		}

		/** Whether it may strike again before its time, see {@link Melee#EARLY}. */
		boolean isHasty() {
			return every() == Patience.ROUND;
		}

		/** The part of a push that it feels. */
		double felt() {
			return room ? 1 - resistance : 0;
		}

		/**
		 * Whether a player who walks back from it after each hit gets in the next one before it can hurt them. Derived with the rules by which they
		 * step: it comes into their reach while they walk back, and the hit lands as late as it can. Design choice: that there is ground to walk
		 * back on is taken for granted. Cost: in a small room a mob that feels little of a push hits now and then.
		 */
		private boolean isKeptOff() {
			if (!room) return false;
			double closer = (Melee.UNSEEN + Melee.UNTIL_HIT) * Math.max(0, step() - WALK);
			Path back = new Path(new At(0, 0), IntStream.rangeClosed(1, Weapon.RECOVERY + Melee.UNTIL_HIT).mapToObj(t -> new At(0, -t * WALK)).toList());
			Melee hit = new Melee(new At(0, PLAYER_REACH + HALF_WIDTH - closer), HALF_WIDTH, reach() + 2 * HALF_WIDTH, _ -> PLAYER_REACH, _ -> true, Weapon.RECOVERY, 0,
				Melee.NOT_SENT, false, 0, this, Melee.Sight.CLEAR);
			return hit.room(hit.walk(back), back, back.ticks()) > 0;
		}
	}

	/**
	 * One of them, with what takes long to work out and stays as it is in the whole fight.
	 *
	 * @param held whether it would get to the player between two hits and strike them there if they did not keep it off
	 */
	private record Known(Foe foe, boolean held) {
		Known(Foe foe) {
			this(foe, foe.attack() == Attack.HITS && foe.isKeptOff());
		}

		/** Whether it does so. */
		boolean stays() {
			return foe.attack() == Attack.HITS && !held;
		}

		/** The same one after one more hit. */
		Known hit() {
			return new Known(foe.hit(), held);
		}
	}

	/**
	 * Those that get to the player while they hit others, and strike them.
	 *
	 * @param worst   the most that a blow costs that no shield stops
	 * @param open    what all of these blows cost from one hit of the player to the next
	 * @param early   what those cost on average that come before their time while the shield is down
	 * @param stopped the most that a blow costs that a shield stops
	 * @param count   how many strike like that
	 * @param every   how many game ticks after one of these blows the next one of the same mob comes at the soonest
	 */
	private record Crowd(double worst, double open, double early, double stopped, int count, int every) {
		static final Crowd NOBODY = new Crowd(0, 0, 0, 0, 0, Integer.MAX_VALUE);

		/** The same ones and that one. */
		Crowd with(Foe foe) {
			return foe.blocked() ? new Crowd(worst, open, early + early(foe), Math.max(stopped, foe.damage()), count + 1, Math.min(every, foe.every()))
				: new Crowd(Math.max(worst, foe.damage()), open + foe.damage() * Weapon.RECOVERY / foe.every(), early, stopped, count, every);
		}

		/** The health that one hit on that one costs the player, who gets it in as soon as it counts, or behind a shield in the best moment of a round. */
		double price(Known target) {
			Foe foe = target.foe();
			// Behind a shield the player hits the target right after it has struck.
			Crowd all = target.stays() && !foe.blocked() ? with(foe) : this;
			// Vanilla: however many strike, only one hit in 10 ticks counts, or the worst one (LivingEntity.hurtServer).
			double unguarded = Math.min(all.worst, all.open);
			// Behind a shield the player lets the target come, also when they could keep it off.
			return unguarded + early + early(foe) + all.stopped * withoutGap(all.count, all.every);
		}

		private static double early(Foe foe) {
			return foe.attack() == Attack.HITS && foe.blocked() && foe.isHasty() ? foe.damage() * EARLY : 0;
		}
	}

	/** Vanilla: how far the player reaches from their eyes ({@code Attributes.ENTITY_INTERACTION_RANGE}). */
	static final double PLAYER_REACH = 3;
	/** Vanilla: most mobs are as wide as the player, such as a zombie ({@code EntityTypes.ZOMBIE}). Derived: a wider one reaches and is reached as much farther. */
	private static final double HALF_WIDTH = Body.HALF_WIDTH;
	/** Derived: how far the player walks in a tick, also back. */
	private static final double WALK = 1 / Body.walkTicks();
	/**
	 * Measured: 4 zombies did not get to the player in 24 fights, and 8 zombies got in one hit in 4 of 24. Design choice: each one above this number
	 * counts as one hit. Cost: that is more than it was.
	 */
	static final int HELD_AT_ONCE = 4;
	/**
	 * How likely a mob strikes before its time while the shield is down for a hit right after its last blow. Derived: the player sees that a tick late and
	 * the server hears of the hit in the next one, so the shield is down from the 2nd tick after the blow on for {@link Footwork#OPEN}.
	 */
	private static final double EARLY = Melee.EARLY * (1 + Footwork.OPEN - (Melee.SOONEST - 1));
	/**
	 * Measured: archers hit once each until the player is at them, and once more altogether at worst: a skeleton or a pillager hardly ever on flat
	 * ground, two skeletons 0 to 2 times on hills, and three pillagers 0 to 4 times.
	 */
	private static final int ARROWS_MORE = 1;
	/**
	 * Measured: how far away a creeper explodes when the player hits it and does not get away. It does so although it is pushed, because it goes on
	 * until it is 7 blocks away ({@code SwellGoal.tick}). With a wall behind it, it stays closer.
	 */
	private static final double BLAST_DISTANCE = 4.5;
	private static final double BLAST_DISTANCE_AT_A_WALL = 3.3;
	/**
	 * Design choice: one that is hardly slower than the player stays at them all the way, because they do not run straight. Cost: they fight on
	 * against one from which they could just get away. Measured: of a warden, which walks 0.280 blocks a tick to the 0.281 of a player who sprints, those
	 * who ran died as well as those who fought, and at most 2 seconds later, because its sonic boom reaches 15 blocks.
	 */
	private static final double GAINS = 0.85;

	private FightOdds() {
	}

	/**
	 * The same when a creeper is hit that comes closer.
	 */
	public static double blast(double radius, boolean room) {
		return blast(radius, room ? BLAST_DISTANCE : BLAST_DISTANCE_AT_A_WALL);
	}

	/**
	 * What an explosion does to a player so many blocks away whom nothing shields, before difficulty and armor. Vanilla: {@code
	 * ExplosionDamageCalculator.getEntityDamageAmount}, and nothing beyond twice the radius ({@code ServerExplosion.hurtEntities}).
	 */
	public static double blast(double radius, double far) {
		double force = 1 - far / (2 * radius);
		return force < 0 ? 0 : (force * force + force) / 2 * 7 * 2 * radius + 1;
	}

	/**
	 * What a mob does that charges with a spear, before difficulty and armor. Vanilla: what it does with its bare hand, and more by how fast it and the player get
	 * closer to each other, in blocks a second ({@code KineticWeapon.damageEntities}).
	 *
	 * @param blow   what it does with its bare hand
	 * @param closer by how many blocks they do in a tick
	 * @param force  how much each block a second adds
	 * @param least  how many a second it takes to do anything
	 */
	public static double charge(double blow, double closer, double force, double least) {
		double speed = closer * WaitLimits.SECOND;
		return speed < least ? 0 : blow + Math.floor(speed * force);
	}

	/**
	 * The health that a fight against all of them costs.
	 *
	 * @param foes in the order in which the player kills them
	 */
	static double loss(List<Foe> foes) {
		List<Foe> archers = foes.stream().filter(foe -> foe.attack() == Attack.SHOOTS).toList();
		return melee(foes.stream().map(Known::new).toList()) + archers.stream().mapToDouble(Foe::damage).sum() + ARROWS_MORE * worst(archers);
	}

	/** What it costs without the arrows. */
	private static double melee(List<Known> foes) {
		double loss = 0;
		long held = foes.stream().filter(Known::held).count();
		// From the last one to the first, because those that come after one strike the player while they hit that one.
		Crowd others = Crowd.NOBODY;
		for (Known one : foes.reversed()) {
			Foe foe = one.foe();
			if (foe.attack() == Attack.EXPLODES) {
				// Measured: with room the player gets away from it in time, in 31 of 32 fights. On a stairway one of 16 cost 16 health, and behind a
				// shield none of 8 in a tunnel or on flat ground cost anything.
				loss += foe.hits() > 1 && !foe.room() && !foe.blocked() ? foe.damage() : 0;
			} else if (one.held() && held-- > HELD_AT_ONCE) {
				loss += foe.damage();
			}
			loss += foe.hits() * others.price(one);
			// Where there is no room, as on a stairway, they come one after the other.
			if (one.stays() && foe.room()) others = others.with(foe);
		}
		return loss;
	}

	/**
	 * How likely there is no moment in which the player can lower the shield for a hit without being struck. Derived: so many mobs that strike once in a
	 * round, each at any time of it, leave no gap as long as {@link Footwork#OPEN} with the likelihood that points on a circle leave none ({@code 1 -
	 * sum (-1)^k (n over k) (1 - k * gap / round)^(n-1)}). The player sees when each has struck, so they find a gap when there is one.
	 */
	static double withoutGap(int mobs, int round) {
		double gap = 0;
		double ways = 1;
		for (int k = 1; k <= mobs && k * Footwork.OPEN < round; k++) {
			ways *= (double) (mobs - k + 1) / k;
			gap += (k % 2 == 1 ? 1 : -1) * ways * Math.pow(1 - (double) k * Footwork.OPEN / round, mobs - 1);
		}
		return mobs == 0 ? 0 : 1 - gap;
	}

	/**
	 * The health that one more hit saves the player, for each of them if that is the one that they hit. Arrows do not count: most hit before the player is at the
	 * archer, and no hit brings that back. Measured: of the arrows of two skeletons 27 of 645 hit a player without a shield, but 70 of 1010 when to kill an archer
	 * counted as one arrow less, because then they went on into an arrow to kill it a moment sooner.
	 */
	public static double[] worth(List<Foe> foes) {
		List<Known> now = foes.stream().map(Known::new).toList();
		double all = melee(now);
		return IntStream.range(0, foes.size()).mapToDouble(i -> {
			List<Known> after = new ArrayList<>(now);
			if (foes.get(i).hits() > 1) after.set(i, now.get(i).hit());
			else after.remove(i);
			return all - melee(after);
		}).toArray();
	}

	/**
	 * The most that a single hit of any of them costs. What comes by chance is a blow that is too early or an arrow. An explosion is seen long before, so a shield
	 * that stops it leaves nothing to chance.
	 */
	private static double worst(List<Foe> foes) {
		return foes.stream().filter(foe -> foe.attack() != Attack.EXPLODES || !foe.blocked()).mapToDouble(Foe::damage).max().orElse(0);
	}

	/**
	 * The health that the player needs for a fight against all of them. Design choice: one hit more than it costs, because it depends on chance.
	 * Cost: they leave some fights that they would have won.
	 */
	private static double risk(List<Foe> foes) {
		return loss(foes) + worst(foes);
	}

	/** Whether the player has enough health for a fight against all of them. */
	public static boolean survives(List<Foe> foes, double health) {
		return risk(foes) < health;
	}

	/**
	 * Whether the player had better go away from them than fight: they do not have the health for it, what kills them are the blows, and they are faster than each
	 * that strikes them. Arrows come whether they stay or go, so they are no reason for either. Measured: to go away from four skeletons on open ground cost 5
	 * to 20 health, and to fight them 0 to 9.
	 *
	 * @param speed   the movement speed of the player as the attribute, without sprinting
	 * @param sprints whether they are not too hungry to sprint
	 */
	public static boolean isToLeave(List<Foe> foes, double health, double speed, boolean sprints) {
		Map<Boolean, List<Foe>> shoots = foes.stream().collect(Collectors.partitioningBy(foe -> foe.attack() == Attack.SHOOTS));
		List<Foe> others = shoots.get(false);
		boolean blowsKill = !survives(foes, health) && (survives(shoots.get(true), health) || !survives(others, health));
		double step = WALK * speed / Body.MOVEMENT_SPEED * (sprints ? Stride.SPRINT : 1);
		return blowsKill && others.stream().allMatch(foe -> foe.step() < step * GAINS);
	}

	/**
	 * Why the player had better not fight, or null.
	 *
	 * @param weapon the id of what they would hit with, or none
	 */
	public static ToolResult refusal(String kind, String weapon, List<Foe> foes, double health) {
		if (survives(foes, health)) return null;
		String others = foes.size() > 1 ? " and the " + (foes.size() - 1) + " other mobs that are after you" : "";
		return refusal("the " + kind + others, weapon, risk(foes), health);
	}

	/**
	 * The same when it is known already that they had better not.
	 *
	 * @param mobs such as {@code the blaze}
	 * @param cost how much health it could cost them
	 */
	public static ToolResult refusal(String mobs, String weapon, double cost, double health) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "fighting " + mobs + " with " + (weapon.equals("none") ? "your bare hand" : weapon)
			+ " could cost you " + Math.round(cost) + " health, and you have " + (int) Math.ceil(health),
			"go away from it with goto; to fight although it may kill you, call attack again with anyway=true");
	}
}
