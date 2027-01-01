package wayfarer.client.respawning;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.CauseOfDeath;
import wayfarer.core.observe.Coords;
import wayfarer.core.respawning.DeathCause;
import wayfarer.core.respawning.DeathNews;

/** Sees when the player has died. Client thread only. */
public final class DeathWatch {
	private final DeathNews news;
	/** The player as of the last tick. */
	private LocalPlayer watched;
	/** What the server has said about their death by then, or null. */
	private DeathCause known;

	private DeathWatch(DeathNews news) {
		this.news = news;
	}

	/** Keeps {@code news} up to date every tick. */
	public static void register(DeathNews news) {
		DeathWatch watch = new DeathWatch(news);
		ClientTickEvents.START_CLIENT_TICK.register(mc -> watch.look(mc.player));
	}

	/** Looks at the player of the last tick, because one who died can be replaced by now, when the world respawns them at once. */
	private void look(LocalPlayer player) {
		if (watched != null) {
			DeathCause cause = ((CauseOfDeath) watched).wayfarer$causeOfDeath();
			if (cause != null && known == null) {
				news.died(cause, watched.level().dimension().identifier().toString(), Coords.block(watched.getX(), watched.getY(), watched.getZ()));
			}
			known = cause;
		}
		if (player == null) news.forget();
		watched = player;
	}
}
