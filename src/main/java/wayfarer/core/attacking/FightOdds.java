package wayfarer.core.attacking;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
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

	/**
	 * A mob that hits back.
	 *
	 * @param hits       how many hits kill it
	 * @param damage     what one hit, arrow or explosion of it costs the player
	 * @param speed      its movement speed, as the attribute
	 * @param resistance the part of a push that it does not feel, from 0 to 1
	 * @param room       whether there is room to push it away
	 * @param above      how much room is above it, because a push also lifts it, and in the air it hardly walks
	 * @param blocked    whether the player has a shield that stops its hits
	 */
	public record Foe(int hits, double damage, double speed, double resistance, boolean room, double above, Attack attack, boolean blocked) {
		/** How far it walks in a game tick. */
		public double step() {
			return Pursuit.step(speed);
		}

		/** The same one while something keeps it from coming. */
		public Foe standing() {
			return new Foe(hits, damage, 0, resistance, room, above, attack, blocked);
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
			Melee hit = new Melee(new At(0, PLAYER_REACH + HALF_WIDTH - closer), HALF_WIDTH, MOB_REACH + 2 * HALF_WIDTH, PLAYER_REACH, Weapon.RECOVERY, 0, this);
			return hit.room(hit.walk(back), back, back.ticks(), Melee.UNSEEN) > 0;
		}
	}

	/** Vanilla: how far the player reaches from their eyes, and a mob from its body ({@code Attributes.ENTITY_INTERACTION_RANGE}, {@code Mob.DEFAULT_ATTACK_REACH}). */
	private static final double PLAYER_REACH = 3;
	private static final double MOB_REACH = 0.83;
	/** Vanilla: half the width of the player and of most mobs ({@code Avatar.STANDING_DIMENSIONS}). Derived: a wider one reaches and is reached as much farther. */
	private static final double HALF_WIDTH = 0.3;
	/** Derived: how far the player walks in a tick, also back. */
	private static final double WALK = Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION) / (1 - Body.keep(true, Body.FRICTION));
	/** Measured: how often a mob that stays at the player gets a hit past their shield, at most. */
	private static final double TICKS_PER_BLOW_BEHIND_SHIELD = 60;
	/**
	 * Measured: 4 zombies did not get to the player in 24 fights, and 8 zombies got in one hit in 4 of 24. Design choice: each one above this number
	 * counts as one hit. Cost: that is more than it was.
	 */
	static final int HELD_AT_ONCE = 4;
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
	/** Design choice: one that is hardly slower than the player stays at them all the way, because they do not run straight. */
	private static final double GAINS = 0.85;

	private FightOdds() {
	}

	/**
	 * What an explosion does to a player whom nothing shields, before difficulty and armor, when a creeper is hit that comes closer.
	 *
	 * <p>Vanilla: {@code ExplosionDamageCalculator.getEntityDamageAmount}.
	 */
	public static double blast(double radius, boolean room) {
		double force = Math.max(0, 1 - (room ? BLAST_DISTANCE : BLAST_DISTANCE_AT_A_WALL) / (2 * radius));
		return (force * force + force) / 2 * 7 * 2 * radius + 1;
	}

	/**
	 * The health that a fight against all of them costs. Measured: it cost no more than this, or one hit more, and often much less.
	 *
	 * @param foes in the order in which the player kills them
	 */
	static double loss(List<Foe> foes) {
		double loss = 0;
		double ticks = 0;
		int held = 0;
		for (Foe foe : foes) {
			double own = (double) foe.hits() * Weapon.RECOVERY;
			ticks += own;
			if (foe.attack() == Attack.SHOOTS) {
				loss += foe.damage();
			} else if (foe.attack() == Attack.EXPLODES) {
				// Measured: with room the player gets away from it in time, in 31 of 32 fights. On a stairway one of 16 cost 16 health, and behind a
				// shield none of 8 in a tunnel or on flat ground cost anything.
				loss += foe.hits() > 1 && !foe.room() && !foe.blocked() ? foe.damage() : 0;
			} else if (!foe.isKeptOff()) {
				// Where there is no room, as on a stairway, they come one after the other.
				loss += foe.damage() * (foe.room() ? ticks : own) / (foe.blocked() ? TICKS_PER_BLOW_BEHIND_SHIELD : Melee.BETWEEN_BLOWS);
			} else if (++held > HELD_AT_ONCE) {
				loss += foe.damage();
			}
		}
		return loss + ARROWS_MORE * worst(foes.stream().filter(foe -> foe.attack() == Attack.SHOOTS).toList());
	}

	/** The most that a single hit of any of them costs. */
	private static double worst(List<Foe> foes) {
		return foes.stream().mapToDouble(Foe::damage).max().orElse(0);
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
	 * Whether a player who goes away from them is faster than each. Nobody is faster than arrows. Measured: to go away from four skeletons on open
	 * ground cost 5 to 20 health, and to fight them 0 to 9.
	 *
	 * @param speed   the movement speed of the player as the attribute, without sprinting
	 * @param sprints whether they are not too hungry to sprint
	 */
	public static boolean canGetAway(List<Foe> foes, double speed, boolean sprints) {
		double step = WALK * speed / Body.MOVEMENT_SPEED * (sprints ? Stride.SPRINT : 1);
		return foes.stream().allMatch(foe -> foe.attack() != Attack.SHOOTS && foe.step() < step * GAINS);
	}

	/**
	 * Why the player had better not fight, or null.
	 *
	 * @param weapon the id of what they would hit with, or none
	 */
	public static ToolResult refusal(String kind, String weapon, List<Foe> foes, double health) {
		if (survives(foes, health)) return null;
		String others = foes.size() > 1 ? " and the " + (foes.size() - 1) + " other mobs that are after you" : "";
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "fighting the " + kind + others + " with " + (weapon.equals("none") ? "your bare hand" : weapon)
			+ " could cost you " + Math.round(risk(foes)) + " health, and you have " + (int) Math.ceil(health), "get away, or call again with anyway=true");
	}
}
