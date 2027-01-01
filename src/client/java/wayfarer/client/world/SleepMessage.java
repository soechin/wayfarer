package wayfarer.client.world;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import wayfarer.core.sleeping.SleepRules.Sleepers;

/** Reads what the server says to all in a dimension when somebody there has gone to bed or got up. */
public final class SleepMessage {
	/** Vanilla: the translation keys, one for too few and one for enough ({@code ServerLevel.announceSleepStatus}). */
	private static final String SLEEPING = "sleep.players_sleeping";
	private static final String SKIPPING = "sleep.skipping_night";
	private static final Sleepers ENOUGH = new Sleepers(0, 0);

	private SleepMessage() {
	}

	/** How many sleep, or null when the message tells of something else. When there are enough, it does not say how many. */
	public static Sleepers sleepers(Component message) {
		if (!(message.getContents() instanceof TranslatableContents text)) return null;
		if (text.getKey().equals(SKIPPING)) return ENOUGH;
		Object[] args = text.getArgs();
		return text.getKey().equals(SLEEPING) && args.length == 2 && args[0] instanceof Number sleeping && args[1] instanceof Number needed
			? new Sleepers(sleeping.intValue(), needed.intValue()) : null;
	}
}
