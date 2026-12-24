package wayfarer.core.attacking;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * What a fight will likely cost, for a player who stands still and hits each time it counts. The rules come from how vanilla moves mobs, the
 * numbers from fights in the game (26.4.1, 6 to 10 of each kind, with a bare hand, a stone pickaxe, and a stone or an iron sword).
 *
 * <p>Only close combat counts: neither arrows and fireballs nor poison.
 */
public final class FightOdds {
	/**
	 * A mob that hits back.
	 *
	 * @param hits       how many hits kill it
	 * @param damage     what one hit of it costs the player, or its explosion
	 * @param speed      its movement speed, as the attribute
	 * @param resistance the part of a push that it does not feel, from 0 to 1
	 * @param room       whether there is room to push it away
	 * @param explodes   whether it is a creeper
	 * @param blocked    whether the player has a shield that stops its hits
	 */
	public record Foe(int hits, double damage, double speed, double resistance, boolean room, boolean explodes, boolean blocked) {
		/** How far it walks in a game tick. Derived: input times speed over friction, {@code speed * speed * 0.98 / (1 - 0.6 * 0.91)}. */
		private double step() {
			return speed * speed * 0.98 / (1 - 0.6 * 0.91);
		}

		/**
		 * Whether a hit gets it farther away than it walks until the next one. Derived: it is in the air for {@code 2 * 0.4 / 0.08} = 10 game
		 * ticks after a full push, and both that and its speed there shrink with the resistance.
		 */
		private boolean pushed() {
			double felt = 1 - resistance;
			return room && PUSH * felt * felt >= step() * Weapon.RECOVERY * resistance;
		}

		/** Whether it is on the player before the hit lands that is made as soon as it is in reach. */
		private boolean outruns() {
			return step() * LAG >= HEAD_START;
		}

		private boolean isKeptOff() {
			return pushed() && !outruns();
		}

		/** How often one hits that is not kept off. */
		private double ticksPerHit() {
			if (blocked) return TICKS_PER_HIT_ON_A_SHIELD;
			return pushed() ? TICKS_PER_HIT_WHEN_PUSHED : TICKS_PER_HIT;
		}
	}

	/** Measured: how far a hit pushes a zombie, spider or creeper on flat ground, in blocks. */
	private static final double PUSH = 1.9;
	/**
	 * Derived: the player reaches 3 blocks from the eyes to the body of the mob ({@code Attributes.ENTITY_INTERACTION_RANGE}), a mob 0.83 to
	 * that of the player ({@code Mob.DEFAULT_ATTACK_REACH}), which begins 0.3 from its middle.
	 */
	private static final double HEAD_START = 3 - 0.83 - 0.3;
	/**
	 * The game ticks from when a mob is in reach until the hit lands. Derived: the server tells where it is every 3 ticks
	 * ({@code EntityType.updateInterval}), and the click is made and arrives in the next two. Measured: vindicators and young zombies never got
	 * to the player, angry endermen did.
	 */
	private static final int LAG = 5;
	/** Vanilla: how often a mob hits that stays at the player ({@code MeleeAttackGoal.resetAttackCooldown}). Measured: a hoglin hits less often. */
	private static final double TICKS_PER_HIT = 20;
	/** Measured: endermen, which are pushed away each time but are back at once, hit no more often than this. */
	private static final double TICKS_PER_HIT_WHEN_PUSHED = 40;
	/**
	 * Measured: how often a hit gets past a shield, at most. Endermen got one or two in, a zombie on a stairway 2 or 3 in 300 ticks, and a hoglin
	 * none in 10 of 12 fights.
	 */
	private static final double TICKS_PER_HIT_ON_A_SHIELD = 60;
	/** Measured: 4 zombies did not get to the player in 23 of 24 fights; of 6 and 8 zombies the others got in about one hit each. */
	static final int HELD_AT_ONCE = 4;
	/**
	 * Measured: how far away a creeper explodes. It does so although it is pushed, because it goes on until it is 7 blocks away
	 * ({@code SwellGoal.tick}). With a wall behind it, it stays closer.
	 */
	private static final double BLAST_DISTANCE = 4.5;
	private static final double BLAST_DISTANCE_AT_A_WALL = 3.3;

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
	 * The health that a fight against all of them costs. Measured: it cost less than this, often half of it, or at most two hits more, which
	 * several spiders got in.
	 *
	 * @param foes in the order in which the player kills them
	 */
	public static double loss(List<Foe> foes) {
		double loss = 0;
		double ticks = 0;
		int held = 0;
		for (Foe foe : foes) {
			double own = (double) foe.hits() * Weapon.RECOVERY;
			ticks += own;
			if (foe.explodes()) {
				// Measured: behind a shield it cost nothing in 11 of 12 fights.
				loss += foe.hits() > 1 && !foe.blocked() ? foe.damage() : 0;
			} else if (!foe.isKeptOff()) {
				// Where there is no room, as on a stairway, they come one after the other.
				loss += foe.damage() * (foe.room() ? ticks : own) / foe.ticksPerHit();
			} else if (++held > HELD_AT_ONCE) {
				loss += foe.damage();
			}
		}
		return loss;
	}

	/** Whether the player likely survives a fight against all of them. Design choice: that is enough. Cost: they can be left with hardly any health. */
	public static boolean survives(List<Foe> foes, double health) {
		return loss(foes) < health;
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
			+ " would cost you about " + Math.round(loss(foes)) + " health, and you have " + (int) Math.ceil(health), "get away, or call again with anyway=true");
	}
}
