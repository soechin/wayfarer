package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.List;

/**
 * What has changed in the sky since the AI last had an answer, so that it learns of the evening or a thunderstorm without asking.
 * The client thread says what the sky is like, and the MCP threads take the news when they answer.
 */
public final class SkyNews {
	/** Null where the player sees no such sky. */
	private Sky now;
	/** What the sky was like at the last answer that the player got under it, or null before the first one. */
	private Sky told;

	/** @param now null in a dimension without day and weather, where there is no news until the player is back */
	public synchronized void see(Sky now) {
		this.now = now;
	}

	/** The player has left the world; the next one has a sky of its own. */
	public synchronized void forget() {
		now = null;
		told = null;
	}

	/** A line for each thing that has changed since the last call, with what it is like now. */
	public synchronized List<String> take() {
		if (now == null) return List.of();
		List<String> lines = new ArrayList<>();
		if (told != null) {
			if (now.time() != told.time()) lines.add(Kv.of("time_changed").put("time", now.time()).toString());
			if (now.weather() != told.weather()) lines.add(Kv.of("weather_changed").put("weather", now.weather()).toString());
		}
		told = now;
		return lines;
	}
}
