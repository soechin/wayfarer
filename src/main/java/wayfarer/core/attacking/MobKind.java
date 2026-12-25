package wayfarer.core.attacking;

import java.util.Map;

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
	 * add in {@code registerGoals}, and {@code SPEED_MODIFIER_ATTACKING} in {@code Enderman} and {@code ZombifiedPiglin}. All others that walk at the
	 * player have a modifier of 1.
	 *
	 * <p>Design choice: except for the warden, which has 1.2 ({@code WardenAi.initFightActivity}) and is left out here. With that it is as fast as a player who
	 * sprints (derived: 0.280 and 0.281 blocks a tick), so by the rule they could not get away from it, and would stand and fight what kills them with one
	 * blow. Cost: it comes nearer than is foreseen, so they step back from it too late, and it stays right behind a player who gets away.
	 */
	private static final Map<String, Pace> PACES = Map.ofEntries(Map.entry("skeleton", SKELETON), Map.entry("stray", SKELETON), Map.entry("bogged", SKELETON),
		Map.entry("parched", SKELETON), Map.entry("wither_skeleton", SKELETON), Map.entry("polar_bear", new Pace(1.25, 1)), Map.entry("bee", new Pace(1.4, 1)),
		Map.entry("dolphin", new Pace(1.2, 1)), Map.entry("fox", new Pace(1.2, 1)), Map.entry("panda", new Pace(1.2, 1)),
		Map.entry("enderman", new Pace(1, (0.3 + 0.15) / 0.3)), Map.entry("zombified_piglin", new Pace(1, (0.23 + 0.05) / 0.23)));

	/**
	 * By how much to multiply its movement speed for how fast it comes at the player.
	 *
	 * @param shoots whether it attacks from afar, for which all have a modifier of 1 (vanilla: {@code RangedBowAttackGoal} and the like)
	 * @param angry  whether it is after somebody already, so that its movement speed says so
	 */
	public double pace(boolean shoots, boolean angry) {
		Pace pace = PACES.getOrDefault(id, USUAL);
		return (shoots ? 1 : pace.goal()) * (angry || young ? 1 : pace.anger());
	}

	/**
	 * What a blow of it does without a weapon, before difficulty and armor. Vanilla: {@code WitherSkeleton.finalizeSpawn}, {@code Phantom.updatePhantomSizeInfo},
	 * {@code Slime.setSize}, {@code MagmaCube.setSize} and {@code getAttackDamage}, {@code Hoglin.ageBoundaryReached}, {@code Zoglin.setBaby} and {@code
	 * Goat.ageBoundaryReached}. The smallest slimes hurt nobody ({@code AbstractCubeMob.canDealDamage}), but the smallest magma cubes do.
	 *
	 * @param usual the damage with which all of its kind begin
	 */
	public double damage(double usual) {
		return switch (id) {
			case "wither_skeleton" -> 4;
			case "phantom" -> 6 + size;
			case "slime" -> size > 1 ? size : 0;
			case "magma_cube" -> size + 2;
			case "hoglin", "zoglin" -> young ? 0.5 : usual;
			case "goat" -> young ? 1 : usual;
			default -> usual;
		};
	}
}
