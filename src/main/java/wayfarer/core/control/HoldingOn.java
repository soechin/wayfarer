package wayfarer.core.control;

/** How a player who presses no other key stays where they hang, such as on a ladder, while the AI thinks or does something else. */
public final class HoldingOn {
	private HoldingOn() {
	}

	/**
	 * Whether to press sneak. Vanilla: without it, whoever hangs there slides down, also off the lowest rung ({@code LivingEntity.handleOnClimbable}). In scaffolding
	 * it is the other way round: there it takes them down, and without it they stand on the next floor of it. In liquid they swim, and for one who rides or flies it
	 * does something else.
	 *
	 * @param climbs whether the feet are in something that is climbed
	 */
	public static boolean pressesSneak(boolean climbs, boolean onGround, boolean inScaffolding, boolean inLiquid, boolean rides, boolean flies) {
		return climbs && !onGround && !inScaffolding && !inLiquid && !rides && !flies;
	}
}
