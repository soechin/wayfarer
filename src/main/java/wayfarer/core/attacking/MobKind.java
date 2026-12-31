package wayfarer.core.attacking;

import java.util.Map;
import java.util.Set;

/**
 * What vanilla makes of a mob beyond the attributes with which all of its kind begin, and of which the server does not tell the client.
 *
 * @param id    its kind, without {@code minecraft:}
 * @param young whether it is not grown up
 * @param size  how big a slime, a magma cube or a phantom is; for all others it does not matter
 */
public record MobKind(String id, boolean young, int size) {
	/**
	 * How much faster than its movement speed says a mob comes at the player.
	 *
	 * @param goal  what the goal or the behavior with which it attacks makes of it
	 * @param anger what becomes of the movement speed itself once a grown one gets angry
	 */
	private record Pace(double goal, double anger) {
	}

	private static final Pace USUAL = new Pace(1, 1);
	private static final Pace SKELETON = new Pace(1.2, 1);
	/**
	 * Vanilla: {@code AbstractSkeleton.meleeGoal}, {@code PolarBear.PolarBearMeleeAttackGoal}, what {@code Bee}, {@code Dolphin}, {@code Fox} and {@code Panda}
	 * add in {@code registerGoals}, {@code WardenAi.initFightActivity}, and {@code SPEED_MODIFIER_ATTACKING} in {@code Enderman} and {@code
	 * ZombifiedPiglin}. All others that walk at the player have a modifier of 1.
	 *
	 * <p>Slimes and magma cubes do not walk: they press forward only in the tick in which they jump, hardly in the air, and stand still between two jumps, for 3
	 * to 9 ticks and 13 to 38 ({@code AbstractCubeMob.CubeMobMoveControl.tick} and {@code getJumpDelay}). Measured: with each jump a big slime got on by 2.5
	 * blocks, and it jumped every 18 to 24 ticks. Derived from that: big ones get on by 0.12 and 0.08 blocks a tick, middle ones by 0.06 and 0.04. Design choice:
	 * one number for all sizes, by which the big ones are a little faster than that. Cost: small ones, which do less harm, are taken to be slower than they are.
	 */
	private static final Map<String, Pace> PACES = Map.ofEntries(Map.entry("skeleton", SKELETON), Map.entry("stray", SKELETON), Map.entry("bogged", SKELETON),
		Map.entry("parched", SKELETON), Map.entry("wither_skeleton", SKELETON), Map.entry("polar_bear", new Pace(1.25, 1)), Map.entry("bee", new Pace(1.4, 1)),
		Map.entry("dolphin", new Pace(1.2, 1)), Map.entry("fox", new Pace(1.2, 1)), Map.entry("panda", new Pace(1.2, 1)), Map.entry("warden", new Pace(1.2, 1)),
		Map.entry("slime", new Pace(0.42, 1)), Map.entry("magma_cube", new Pace(0.33, 1)),
		Map.entry("enderman", new Pace(1, (0.3 + 0.15) / 0.3)), Map.entry("zombified_piglin", new Pace(1, (0.23 + 0.05) / 0.23)));

	/**
	 * Vanilla: the animals that attack a player although they are no neutral mobs: the goals of {@code Dolphin} and {@code Panda}, {@code GoatAi} and {@code
	 * NautilusAi}. All others with an attack damage, such as a frog, a cat and a fox, use it only on their prey or for a player whom they trust, and a
	 * llama spits only once and for 1 health.
	 */
	private static final Set<String> ANIMALS_THAT_ATTACK = Set.of("dolphin", "goat", "nautilus", "panda", "zombie_nautilus");

	/**
	 * Vanilla: the hostile mobs of which the client is not told whether they are after somebody: their goals set no flag that it gets ({@code
	 * AbstractCubeMob.CubeMobAttackGoal}, {@code Phantom.PhantomSweepAttackGoal}, and {@code RangedAttackGoal} for a {@code Witch}).
	 */
	private static final Set<String> SHOW_NOTHING = Set.of("magma_cube", "phantom", "slime", "witch");

	/** Measured: an arrow of a skeleton or a pillager costs 3 to 5 health on normal difficulty without armor. */
	public static final double ARROW = 4;
	/**
	 * What one shot of those does that attack from afar with something other than arrows. Vanilla: {@code SmallFireball}, {@code AbstractWindCharge}, {@code
	 * ThrownTrident}, {@code Guardian.GuardianAttackGoal} with the damage of an elder and another one, {@code EvokerFangs}, {@code IceBall} at the speed with
	 * which {@code RangedZombie} throws it, {@code LargeFireball}, {@code ShulkerBullet}, {@code HealOrHarmMobEffect} for a potion of harming, and {@code
	 * WitherSkull}. Cost: what burns or poisons the player after that does not count, and armor counts also against magic, which it does not stop.
	 */
	private static final Map<String, Double> SHOTS = Map.ofEntries(Map.entry("blaze", 5.0), Map.entry("breeze", 1.0), Map.entry("drowned", 8.0),
		Map.entry("elder_guardian", 8.0), Map.entry("evoker", 6.0), Map.entry("frostbite", 3.0), Map.entry("ghast", 6.0), Map.entry("guardian", 6.0),
		Map.entry("shulker", 4.0), Map.entry("witch", 6.0), Map.entry("wither", 8.0));
	/** Vanilla: which of them do so only with the right thing in hand ({@code DrownedTridentAttackGoal}, {@code RangedZombie.shouldDoRangedAttack}). */
	private static final Set<String> SHOOT_WITH_A_WEAPON = Set.of("drowned", "frostbite");

	/** Vanilla: an enderman gets away from arrows ({@code Enderman.hurtServer}), and a breeze sends them back ({@code Breeze.deflection}). */
	private static final Set<String> WITHOUT_HARM_FROM_ARROWS = Set.of("breeze", "enderman");

	/**
	 * Whether it can hurt a player who fights it. Vanilla: the smallest slimes hurt nobody ({@code AbstractCubeMob.canDealDamage}), but the smallest magma
	 * cubes do.
	 *
	 * @param fights whether it is a hostile or a neutral mob, as vanilla marks them
	 */
	public boolean hurtsPlayers(boolean fights) {
		return id.equals("slime") ? size > 1 : fights || ANIMALS_THAT_ATTACK.contains(id);
	}

	/** Whether a hostile mob of its kind never shows that it is after somebody. */
	public boolean showsNothing() {
		return SHOW_NOTHING.contains(id);
	}

	/** Whether an arrow hurts it, as long as nothing else keeps it from that. */
	public boolean feelsArrows() {
		return !WITHOUT_HARM_FROM_ARROWS.contains(id);
	}

	/** Whether every one of its kind attacks from afar, whatever it holds. */
	public boolean alwaysShoots() {
		return SHOTS.containsKey(id) && !SHOOT_WITH_A_WEAPON.contains(id);
	}

	/** What an arrow or whatever else it shoots does, before difficulty and armor. */
	public double shot() {
		return SHOTS.getOrDefault(id, ARROW);
	}

	/**
	 * How many game ticks go by from one of its shots to the next. Vanilla: whatever shoots with a bow waits first ({@code AbstractSkeleton.getAttackInterval},
	 * and {@code Bogged} and {@code Parched} for longer) and then draws it for 20 ({@code RangedBowAttackGoal.tick}). A ghast shoots once in 60 ({@code
	 * Ghast.GhastShootFireballGoal}), a blaze three times in 178 ({@code Blaze.BlazeAttackGoal}), and a drowned with a trident once in 40 ({@code
	 * Drowned.DrownedTridentAttackGoal}). Design choice: all without a bow count like that drowned. Cost: most of them shoot less often, so the player hides from
	 * some that they would have beaten.
	 *
	 * @param hard whether the world is on hard difficulty, where those with a bow wait for 20 ticks less
	 */
	public int shotEvery(boolean hard) {
		int waits = switch (id) {
			case "skeleton", "stray", "wither_skeleton" -> 40;
			case "bogged", "parched" -> 70;
			default -> 0;
		};
		return waits == 0 ? 40 : waits - (hard ? 20 : 0) + 20;
	}

	/**
	 * By how much to multiply its movement speed for how fast it comes at the player.
	 *
	 * @param shoots whether it attacks from afar, for which all have a modifier of 1 (vanilla: {@code RangedBowAttackGoal} and the like)
	 * @param angry  whether its movement speed has the anger in it already
	 */
	public double pace(boolean shoots, boolean angry) {
		Pace pace = PACES.getOrDefault(id, USUAL);
		return (shoots ? 1 : pace.goal()) * (angry || young ? 1 : pace.anger());
	}

	/**
	 * What a blow of it does without a weapon, before difficulty and armor. Vanilla: {@code WitherSkeleton.finalizeSpawn}, {@code Phantom.updatePhantomSizeInfo},
	 * {@code Slime.setSize}, {@code MagmaCube.setSize} and {@code getAttackDamage}, {@code Hoglin.ageBoundaryReached}, {@code Zoglin.setBaby} and {@code
	 * Goat.ageBoundaryReached}.
	 *
	 * @param usual the damage with which all of its kind begin
	 */
	public double damage(double usual) {
		return switch (id) {
			case "wither_skeleton" -> 4;
			case "phantom" -> 6 + size;
			case "slime" -> size;
			case "magma_cube" -> size + 2;
			case "hoglin", "zoglin" -> young ? 0.5 : usual;
			case "goat" -> young ? 1 : usual;
			default -> usual;
		};
	}
}
