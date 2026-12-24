package wayfarer.core.smelting;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.Coords;
import wayfarer.core.observe.News;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Tells when the furnaces that the AI has used are done or have stopped. The server only sends what is in a furnace while it is open,
 * so this reckons from what was in it when the AI closed it, and looks from afar whether it still burns. Cost: what another player puts
 * in or takes out is not noticed. The client thread does the reckoning, and the MCP threads take the news when they answer.
 */
public final class FurnaceNews implements News {
	/** Where a furnace is. */
	public record Place(String dimension, int x, int y, int z) {
	}

	/** What the player sees of a furnace that is closed. */
	public enum Look {
		BURNING,
		OUT,
		/** There is no furnace any more. */
		GONE,
		/** It is too far away to be seen, and to go on. */
		FAR
	}

	/**
	 * Design choice: how long a furnace is out or gone before that counts, in game ticks. It lights a moment after the AI has used it, and
	 * goes out at the end a moment before this reckons that it does. When the server does not let the player break it, it is gone only until
	 * the server puts it back. Cost: the AI hears a second later that it has stopped.
	 */
	private static final int OUT = WaitLimits.SECOND;

	/** A furnace that burns. */
	private static final class Burning {
		private final Furnace start;
		/** Game ticks until the last item is done for which there is fuel. */
		private long ticks;
		/** Game ticks since it went out or was gone. */
		private long out;
		/** Whether the player was near all the time. */
		private boolean near = true;

		Burning(Furnace start) {
			this.start = start;
			this.ticks = start.ticks();
		}
	}

	private final Map<Place, Burning> burning = new LinkedHashMap<>();
	private final Map<Place, String> news = new LinkedHashMap<>();
	private long time;

	/**
	 * The AI has just closed the furnace, with this in it.
	 *
	 * @param used whether it has taken out what was done. If not, the error does not tell of that, so what there was to tell stays.
	 */
	public synchronized void closed(Place place, Furnace furnace, boolean used) {
		if (!used && furnace.ticks() == 0) return;
		news.remove(place);
		burning.remove(place);
		if (furnace.ticks() > 0) burning.put(place, new Burning(furnace));
	}

	/** The player has left the world. */
	public synchronized void forget() {
		burning.clear();
		news.clear();
	}

	/**
	 * To be called every tick.
	 *
	 * @param now  the game time of the client, which the server corrects every second. Cost: when the server is slow or hangs, it runs ahead
	 *             until then, so that an event can come too early, or a furnace that is not lit yet can count as out.
	 * @param look what the player sees of a furnace
	 */
	public synchronized void see(long now, Function<Place, Look> look) {
		long passed = now - time;
		time = now;
		for (Iterator<Map.Entry<Place, Burning>> all = burning.entrySet().iterator(); all.hasNext();) {
			Map.Entry<Place, Burning> one = all.next();
			String line = see(one.getKey(), one.getValue(), passed, look.apply(one.getKey()));
			if (line == null) continue;
			news.put(one.getKey(), line);
			all.remove();
		}
	}

	/** What there is to tell about the furnace now, or null. */
	private static String see(Place place, Burning furnace, long passed, Look look) {
		if (look == Look.FAR) {
			furnace.near = false;
			return null;
		}
		furnace.ticks -= passed;
		furnace.out = look == Look.BURNING ? 0 : furnace.out + passed;
		if (look == Look.GONE || furnace.ticks > 0) {
			if (furnace.out <= OUT) return null;
			// While the player was away, it can have gone on for another player who was near.
			if (look == Look.GONE || furnace.near) {
				furnace.ticks += furnace.out;
				return stopped(place, furnace, look == Look.GONE ? "gone" : "went_out");
			}
			furnace.ticks = 0;
		}
		return furnace.start.fueled() < furnace.start.left() ? stopped(place, furnace, "went_out")
			: line("smelt_done", place).put("smelted", furnace.start.input().id()).put("n", ready(furnace) + furnace.start.left()).toString();
	}

	private static String stopped(Place place, Burning furnace, String reason) {
		int made = furnace.start.fueled() - Math.toIntExact(Math.ceilDiv(Math.max(0, furnace.ticks), furnace.start.kind().itemTicks()));
		return line("smelt_stopped", place).put("smelting", furnace.start.input().id()).put("made", ready(furnace) + made)
			.put("left", furnace.start.left() - made).put("reason", reason).toString();
	}

	private static Kv line(String event, Place place) {
		return Kv.of(event).put("pos", Coords.block(place.x(), place.y(), place.z()));
	}

	/** How many were done already when the AI closed the furnace. */
	private static int ready(Burning furnace) {
		return furnace.start.result() == null ? 0 : furnace.start.result().count();
	}

	@Override
	public synchronized List<String> take() {
		List<String> lines = new ArrayList<>(news.values());
		news.clear();
		return lines;
	}
}
