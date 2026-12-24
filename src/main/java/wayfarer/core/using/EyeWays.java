package wayfarer.core.using;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Remembers the ways that ender eyes have shown in this world, because where two of them cross is the stronghold. */
public final class EyeWays {
	private final List<EyeFlight> earlier = new ArrayList<>();
	private String dimension;

	/**
	 * Adds to the reply where the stronghold is, or the way to it, and remembers the way.
	 *
	 * @param dimension where the eye was thrown
	 * @param height    the {@code y} of a point on the way
	 */
	public void tell(Kv reply, EyeFlight flight, String dimension, int height) {
		if (!dimension.equals(this.dimension)) forget();
		this.dimension = dimension;
		if (flight.near()) {
			// The next one is thrown to find another stronghold.
			forget();
			flight.tellPlace(reply);
			return;
		}
		String crossing = earlier.stream().map(one -> EyeCrossing.of(one, flight)).filter(EyeCrossing::isStronghold)
			.min(Comparator.comparingDouble(EyeCrossing::error)).map(EyeCrossing::corner).orElse(null);
		flight.tellWay(reply, crossing, height);
		earlier.add(flight);
	}

	/** Forgets them all, such as when the player leaves the world. */
	public void forget() {
		earlier.clear();
	}
}
