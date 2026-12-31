package wayfarer.core.respawning;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What killed the player, in words for a reply.
 *
 * @param of     what it was, such as {@code lava}, or null when the server does not say
 * @param killer who did it, or whom the player was fighting when something else did, such as {@code zombie}; null if nobody
 */
public record DeathCause(String of, String killer) {
	/**
	 * Vanilla: how the key of the message begins when the player fell from high up, whatever from and whoever helped
	 * ({@code CombatTracker.getFallMessage}, {@code FellFromLocation.languageKey}). After a lower fall it is {@code death.attack.fall}.
	 */
	private static final String FELL = "death.fell.";
	/**
	 * Vanilla: the {@code message_id} of the damage, then whether somebody was involved, and whether with an item that has a name
	 * ({@code DamageSource.getLocalizedDeathMessage}). An exploding bed ends with {@code message} ({@code CombatTracker.getDeathMessage}).
	 */
	private static final Pattern ATTACK = Pattern.compile("death\\.attack\\.(\\S+?)(?:\\.player)?(?:\\.item|\\.message)?");
	private static final Pattern NEXT_WORD = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])");

	/** @param key the translation key of the message that tells of the death, or null if it has none */
	public static DeathCause told(String key, String killer) {
		return new DeathCause(key == null ? null : shorten(key), killer);
	}

	/**
	 * What the AI does about the things that the player carried. Vanilla: what falls into lava burns, except for things of netherite, and what lies there
	 * disappears after 6000 ticks, 5 minutes ({@code ItemEntity.LIFETIME}). They only count while a player is near enough for it to move
	 * ({@code ServerLevel.tick}).
	 *
	 * @param pos the key of the reply that says where the player died
	 * @param dim the key that says in which dimension
	 */
	public String next(String pos, String dim) {
		String kept = "call get_status to see what you still have; ";
		if ("lava".equals(of) || "out_of_world".equals(of)) return kept + "the rest of what you carried is gone";
		return kept + "the rest of what you carried lies at " + pos + "= in the dimension " + dim + "=, and disappears after 5 minutes, which pass only while a player is near:"
			+ " go there with goto, first through a portal with enter_portal when you are in another dimension";
	}

	private static String shorten(String key) {
		if (key.startsWith(FELL)) return "fall";
		Matcher attack = ATTACK.matcher(key);
		return attack.matches() ? NEXT_WORD.matcher(attack.group(1)).replaceAll("_").toLowerCase(Locale.ROOT) : null;
	}
}
