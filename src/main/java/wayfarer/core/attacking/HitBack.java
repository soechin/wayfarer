package wayfarer.core.attacking;

/** What the player does about something that flies at them and that they can hit back, such as the fireball of a ghast. */
public enum HitBack {
	/** Nothing yet, or no more. */
	NONE,
	/**
	 * They look where it is to fly. Vanilla: that is where the player looks as far as the server knows ({@code ProjectileDeflection.AIM_DEFLECT}), and it
	 * hears of a click before it hears of a turn in the same tick, so they have to turn a tick before they hit.
	 */
	AIM,
	HIT;

	/**
	 * @param now   how far the eyes are from the nearest point where a click meets it, 0 when they are inside
	 * @param next  the same a tick later
	 * @param reach how far the player can click
	 * @param aimed whether they have looked there since the last tick
	 */
	public static HitBack move(double now, double next, double reach, boolean aimed) {
		if (next > now) return NONE;
		// What is there in the next tick is hit at once, wherever it flies then.
		if (now < reach) return aimed || next == 0 ? HIT : AIM;
		return next < reach ? AIM : NONE;
	}
}
