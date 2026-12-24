package wayfarer.core.attacking;

/** The difficulty of the world, with the names that vanilla gives to it. */
public enum Difficulty {
	PEACEFUL,
	EASY,
	NORMAL,
	HARD;

	/** What a hit by a mob does to a player, before armor. Vanilla: {@code Player.hurtServer}. */
	public double scale(double damage) {
		return switch (this) {
			case PEACEFUL -> 0;
			case EASY -> Math.min(damage / 2 + 1, damage);
			case NORMAL -> damage;
			case HARD -> damage * 3 / 2;
		};
	}
}
