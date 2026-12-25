package wayfarer.core.road;

import wayfarer.core.nav.Pos;

/** Looks for the next part of a road in one {@link Corridor} after the other, a wider one only when there is no way in the last. */
public final class WideningSearch {
	/** How many blocks to each side of the straight line to the target the widest of them goes. */
	public static final int FARTHEST_ASIDE = Corridor.RADII.getLast();

	private final Ground ground;
	private final Trip trip;
	private final Pos before;
	private final Pos start;
	/** Which of {@link Corridor#RADII} is searched now. */
	private int width;
	private RoadSearch search;

	/**
	 * @param before the place that the player came from, or null; to go on in the same direction is no turn
	 * @param start  where the player is
	 */
	public WideningSearch(Ground ground, Trip trip, Pos before, Pos start) {
		this.ground = ground;
		this.trip = trip;
		this.before = before;
		this.start = start;
		search = search();
	}

	private RoadSearch search() {
		return new RoadSearch(ground, trip, before, start, Corridor.RADII.get(width));
	}

	/** Looks at so many places more, and answers the result, or null if it is not done yet. Without a road, it is that of the widest. */
	public RoadSearch.Result advance(int places) {
		RoadSearch.Result result = search.advance(places);
		if (result == null || result.found() || ++width == Corridor.RADII.size()) return result;
		search = search();
		return null;
	}
}
