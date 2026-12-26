package wayfarer.core.eating;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.eating.EatRules.Food;
import wayfarer.core.observe.Effect;

import java.util.Comparator;
import java.util.List;

/** What a player who goes on losing health, as one who burns, eats or drinks to live. What is enough and not needed for more goes first. */
public final class HealRules {
	/** Vanilla: with so many food points the player is not hungry ({@code FoodData.needsFood}), and heals fastest ({@code FoodData.tick}). */
	static final int FULL = 20;
	private static final String AGAINST_FIRE = "fire_resistance";
	/**
	 * Derived: how much saturation 1 health costs. Vanilla: each adds 6 exhaustion, and 4 of that take 1 saturation ({@code FoodData.tick}). With 6
	 * saturation or more it comes every 10 ticks, which is twice as fast as fire hurts, and with less, only a part of it. Cost: the last health comes more
	 * slowly than fire hurts, and where the game rule for it is off, the player counts on health that does not come.
	 */
	private static final double SATURATION = 6 / 4.0;
	/** Design choice: how much health is to be left. Derived: that is what fire takes in the 1.6 seconds of a meal. Cost: now and then a golden apple more. */
	private static final double MARGIN = 2;

	/**
	 * One of the things that the player carries.
	 *
	 * @param nutrition  food points that it gives
	 * @param saturation the saturation that it gives
	 * @param effects    what it does besides
	 */
	public record Remedy(Food food, int nutrition, double saturation, List<Effect> effects) {
	}

	/**
	 * How the player is.
	 *
	 * @param health  with absorption
	 * @param effects those they have
	 */
	public record Body(double health, int food, double saturation, List<Effect> effects) {
		/** The health that comes back by itself. */
		private double heals() {
			return food < FULL ? 0 : saturation / SATURATION;
		}

		/** How much more health they get with it. An effect that they have already does not count twice. */
		private double gains(Remedy remedy) {
			int fed = Math.min(FULL, food + remedy.nutrition());
			Body after = new Body(health, fed, Math.min(fed, saturation + remedy.saturation()), effects);
			return after.heals() - heals() + remedy.effects().stream()
				.filter(effect -> effects.stream().noneMatch(had -> had.id().equals(effect.id()) && had.level() >= effect.level()))
				.mapToDouble(HealRules::health).sum();
		}
	}

	private HealRules() {
	}

	/**
	 * What to have now, or null if nothing helps. If the player would not live, that is what is just enough, something ordinary if possible, or else
	 * what gives the most. Otherwise they eat until they are full, but nothing that is good for more than that, such as a golden apple. Cost: whoever is
	 * full gets nothing ordinary more. Measured: when they are hungry again, it is too late for another meal to save them.
	 *
	 * @param loses how much health the player is going to lose
	 */
	public static Food choose(List<Remedy> carried, Body body, double loses) {
		boolean hungry = body.food() < FULL;
		List<Remedy> can = carried.stream().filter(remedy -> remedy.food().danger() == null && (hungry || remedy.food().anyTime())).toList();
		double needs = loses + MARGIN - body.health() - body.heals();
		if (needs > 0) {
			Comparator<Remedy> gains = Comparator.comparingDouble(body::gains);
			Remedy found = can.stream().filter(remedy -> body.gains(remedy) >= needs)
				.min(Comparator.<Remedy, Boolean>comparing(remedy -> remedy.food().anyTime()).thenComparing(gains))
				.or(() -> can.stream().filter(remedy -> body.gains(remedy) > 0).max(gains)).orElse(null);
			if (found != null) return found.food();
		}
		return can.stream().filter(remedy -> !remedy.food().anyTime()).max(Comparator.comparingDouble(Remedy::saturation)).map(Remedy::food).orElse(null);
	}

	/** What keeps fire and lava from hurting the player, or null if they have nothing of the kind or need it no more. What does nothing else goes first. */
	public static Food againstFire(List<Remedy> carried, List<Effect> on) {
		if (on.stream().anyMatch(HealRules::isAgainstFire)) return null;
		return carried.stream().filter(remedy -> remedy.food().danger() == null && remedy.food().anyTime())
			.filter(remedy -> remedy.effects().stream().anyMatch(HealRules::isAgainstFire))
			.min(Comparator.comparingInt(remedy -> remedy.effects().size())).map(Remedy::food).orElse(null);
	}

	private static boolean isAgainstFire(Effect effect) {
		return effect.id().equals(AGAINST_FIRE);
	}

	/** How much health an effect gives or saves one who burns. */
	private static double health(Effect effect) {
		return switch (effect.id()) {
			// Vanilla: 1 health every 50 ticks, and twice as often with each level more (RegenerationMobEffect.shouldApplyEffectTickThisTick).
			case "regeneration" -> effect.ticks() / (double) Math.max(1, 50 >> effect.level());
			// Vanilla: AbsorptionMobEffect.onEffectStarted.
			case "absorption" -> 4 * (effect.level() + 1);
			// Vanilla: HealOrHarmMobEffect.applyEffectTick.
			case "instant_health" -> 4 << effect.level();
			// Vanilla: fire takes 1 every 20 ticks (Entity.baseTick), and lava more.
			case AGAINST_FIRE -> effect.ticks() / (double) WaitLimits.SECOND;
			default -> 0;
		};
	}
}
