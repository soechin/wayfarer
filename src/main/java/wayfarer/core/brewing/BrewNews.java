package wayfarer.core.brewing;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.observe.News;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Tells when the brewing stands that the AI has used are done or have stopped. The server only sends what is in one while it is open, but
 * players near it hear when it is done. A brewing stand that is not heard in time has stopped: someone took out the ingredient or the
 * bottles. Where the player would not hear it, this reckons when it is done. The client thread does all that, and the MCP threads take the
 * news when they answer.
 */
public final class BrewNews implements News {
	/** What the player knows of a brewing stand that is closed. */
	public enum Look {
		/** It is there, and they hear when it is done. */
		NEAR,
		/** It is there, but too far away to be heard. */
		UNHEARD,
		/** There is no brewing stand any more. */
		GONE,
		/** It is too far away to be seen, and to go on. */
		FAR
	}

	/**
	 * Design choice: how long a brewing stand is gone before that counts, in game ticks. When the server does not let the player break it, it is
	 * gone only until the server puts it back. Cost: the AI hears a second later that it is gone.
	 */
	private static final int GONE = WaitLimits.SECOND;
	/**
	 * Design choice: how much later than reckoned a brewing stand may be done, in game ticks. When the server is slow, the game time of the client
	 * runs ahead until the server corrects it, which it does every second. Cost: the AI hears 5 seconds later that something was taken out.
	 */
	private static final int LATE = 5 * WaitLimits.SECOND;

	/** A brewing stand that brews. */
	private static final class Brewing {
		private final Stand start;
		/** Game ticks until it is done. */
		private long ticks;
		/** Game ticks since it was gone. */
		private long gone;
		/** Whether the player would have heard it all the time. */
		private boolean near = true;

		Brewing(Stand start) {
			this.start = start;
			this.ticks = start.ticks();
		}
	}

	private final Map<BlockPlace, Brewing> brewing = new LinkedHashMap<>();
	private final Map<BlockPlace, String> news = new LinkedHashMap<>();
	private long time;

	/**
	 * The AI has just closed the brewing stand, with this in it.
	 *
	 * @param used whether the AI has been told what was in it. If not, what there was to tell stays.
	 */
	public synchronized void closed(BlockPlace place, Stand stand, boolean used) {
		if (!used && !stand.brews()) return;
		news.remove(place);
		brewing.remove(place);
		if (stand.brews()) brewing.put(place, new Brewing(stand));
	}

	/** The player has left the world. */
	public synchronized void forget() {
		brewing.clear();
		news.clear();
	}

	/** The player has heard that the brewing stand there is done. */
	public synchronized void heard(BlockPlace place) {
		Brewing stand = brewing.remove(place);
		if (stand != null) news.put(place, done(place, stand));
	}

	/**
	 * To be called every tick.
	 *
	 * @param now  the game time of the client
	 * @param look what the player knows of a brewing stand
	 */
	public synchronized void see(long now, Function<BlockPlace, Look> look) {
		long passed = now - time;
		time = now;
		for (Iterator<Map.Entry<BlockPlace, Brewing>> all = brewing.entrySet().iterator(); all.hasNext();) {
			Map.Entry<BlockPlace, Brewing> one = all.next();
			String line = see(one.getKey(), one.getValue(), passed, look.apply(one.getKey()));
			if (line == null) continue;
			news.put(one.getKey(), line);
			all.remove();
		}
	}

	/** What there is to tell about the brewing stand now, or null. */
	private static String see(BlockPlace place, Brewing stand, long passed, Look look) {
		if (look == Look.FAR || look == Look.UNHEARD) stand.near = false;
		if (look == Look.FAR) return null;
		stand.ticks -= passed;
		stand.gone = look == Look.GONE ? stand.gone + passed : 0;
		if (look == Look.GONE) return stand.gone > GONE ? stopped(place, stand, true) : null;
		if (!stand.near) return stand.ticks > 0 ? null : done(place, stand);
		return stand.ticks > -LATE ? null : stopped(place, stand, false);
	}

	private static String done(BlockPlace place, Brewing stand) {
		return place.event("brew_done").put("made", stand.start.made()).toString();
	}

	private static String stopped(BlockPlace place, Brewing stand, boolean gone) {
		Kv line = place.event("brew_stopped").put("brewing", Stand.counted(stand.start.bottles()));
		return line.put("ingredient", stand.start.ingredient()).put("reason", gone ? "gone" : "taken")
			.quote("hint", gone ? BlockPlace.GONE : "call brew at pos= with only the position to get the rest").toString();
	}

	@Override
	public synchronized List<String> take() {
		List<String> lines = new ArrayList<>(news.values());
		news.clear();
		return lines;
	}
}
