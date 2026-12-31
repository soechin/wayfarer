package wayfarer.core.using;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Remembers the ways that ender eyes have shown in this world, because where two of them cross is the stronghold. */
public final class EyeWays {
	/**
	 * Design choice: how many blocks to go before the next search for the portal of a stronghold. Less than find_blocks looks far, so nothing in between is left
	 * out. Cost: one deep down can take three searches.
	 */
	private static final int FARTHER = 50;
	private static final String SEARCH = "call find_blocks with blocks=end_portal_frame,stone_bricks; when it finds only stone_bricks, go in there and call it again every " + FARTHER
		+ " blocks on your way through the rooms; when it finds neither and gives no hint, go " + FARTHER + " blocks down with make_path and call it again";
	private static final String GO_THERE = "go to stronghold= (x,z) with goto, then " + SEARCH;
	private static final String GO_ASIDE = "go to side= (x,z) with goto, or when there is no way as far to the other side, and throw the next ender_eye there, " + EyeFlight.ASIDE
		+ " blocks or more from where you threw the others: the stronghold is where two of the ways cross";
	private final List<EyeFlight> earlier = new ArrayList<>();
	private String dimension;

	/**
	 * Adds to the reply where the stronghold is, or the way to it, and remembers the way. Answers the next step.
	 *
	 * @param dimension where the eye was thrown
	 * @param height    the {@code y} of a point on the way
	 */
	public String tell(Kv reply, EyeFlight flight, String dimension, int height) {
		if (!dimension.equals(this.dimension)) forget();
		this.dimension = dimension;
		if (flight.near()) {
			// The next one is thrown to find another stronghold.
			forget();
			flight.tellPlace(reply);
			return SEARCH;
		}
		String crossing = earlier.stream().map(one -> EyeCrossing.of(one, flight)).filter(EyeCrossing::isStronghold)
			.min(Comparator.comparingDouble(EyeCrossing::error)).map(EyeCrossing::corner).orElse(null);
		flight.tellWay(reply, crossing, height);
		earlier.add(flight);
		return crossing == null ? GO_ASIDE : GO_THERE;
	}

	/** Forgets them all, such as when the player leaves the world. */
	public void forget() {
		earlier.clear();
	}
}
