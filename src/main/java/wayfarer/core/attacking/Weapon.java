package wayfarer.core.attacking;

import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * What the player can hit with.
 *
 * @param damage   what a hit does at full charge, before armor
 * @param speed    how often it is fully charged in a second
 * @param sweeps   whether a hit also hurts what stands beside the mob
 * @param toRepair whether it is about to break and too good for that
 * @param wears    whether it wears out
 */
public record Weapon(double damage, double speed, boolean sweeps, boolean toRepair, boolean wears) {
	/**
	 * Vanilla: a hit counts only for what it does more than the last one while {@code damageCooldownTime}, which starts at 20, is above 10
	 * ({@code LivingEntity.hurtServer}).
	 */
	public static final int RECOVERY = 10;
	/** Vanilla: {@code Player.getAttackStrengthScale} and {@code Player.baseDamageScaleFactor}. */
	private static final double PARTIAL_TICK = 0.5;
	private static final double LEAST = 0.2;
	private static final int TICKS_PER_SECOND = 20;

	/** The damage of a hit so many game ticks after the last one, before armor. */
	double damageAfter(int ticks) {
		double charge = Math.min(1, (ticks + PARTIAL_TICK) * speed / TICKS_PER_SECOND);
		return damage * (LEAST + (1 - LEAST) * charge * charge);
	}

	/** The game ticks from one hit to the next: as soon as it counts against mobs that hit back, otherwise at full charge. */
	int interval(boolean hitsBack) {
		return hitsBack ? RECOVERY : Math.max(RECOVERY, (int) Math.ceil(TICKS_PER_SECOND / speed - PARTIAL_TICK));
	}

	/** How many hits kill a mob with so much health. */
	public int hits(double health, boolean hitsBack, UnaryOperator<Double> armor) {
		return (int) Math.ceil(health / armor.apply(damageAfter(interval(hitsBack))));
	}

	/**
	 * The one that kills the mob the soonest. Of equal ones, the one that does not wear out, then the one already in hand, then the first.
	 * What is to be repaired comes after everything else.
	 *
	 * @param careful whether something stands beside the mob that must not be hurt
	 * @param armor   what the mob's armor leaves of a hit
	 * @return the index in {@code weapons}
	 */
	public static int best(List<Weapon> weapons, int inHand, double health, boolean hitsBack, boolean careful, UnaryOperator<Double> armor) {
		Comparator<Weapon> order = Comparator.comparing((Weapon weapon) -> careful && weapon.sweeps()).thenComparing(Weapon::toRepair)
			.thenComparing(weapon -> (double) weapon.hits(health, hitsBack, armor) * weapon.interval(hitsBack)).thenComparing(Weapon::wears);
		return IntStream.range(0, weapons.size()).boxed()
			.min(Comparator.comparing((Integer i) -> weapons.get(i), order).thenComparing(i -> i != inHand)).orElseThrow();
	}
}
