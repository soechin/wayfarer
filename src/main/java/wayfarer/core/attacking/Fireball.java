package wayfarer.core.attacking;

/**
 * How a fireball or the skull of a wither flies: straight on, and faster in every tick. Vanilla: {@code AbstractHurtingProjectile.applyInertia}, before it
 * moves.
 *
 * @param speed how far it flew in the last tick, in blocks
 * @param push  by how much it is pushed in every tick, {@code AbstractHurtingProjectile.accelerationPower}
 */
public record Fireball(double speed, double push) {
	/**
	 * How many ticks before it hits the player raises the shield. Derived: it blocks {@link Footwork#OPEN} ticks later. Design choice: 3 more, for a
	 * connection that takes up to 0.2 seconds there and back. Cost: they stand still for half a second.
	 */
	public static final int NOTICE = Footwork.OPEN + 3;
	/** Vanilla: what is left of its speed after each tick ({@code AbstractHurtingProjectile.getInertia}). */
	private static final double INERTIA = 0.95;
	/** Design choice: how far ahead to reckon, because one that is not pushed never gets far. Derived: that of a blaze flies 81 blocks in this time. */
	private static final int MOST = 60;

	/** How it flies in the next tick. */
	public Fireball next() {
		return new Fireball((speed + push) * INERTIA, push);
	}

	/** How fast something that always flies alike would have to be to get so far in the same number of ticks. */
	public double steady(double far) {
		Fireball now = this;
		double flown = 0;
		int ticks = 0;
		do {
			now = now.next();
			flown += now.speed;
			ticks++;
		} while (flown < far && ticks < MOST);
		return flown / ticks;
	}
}
