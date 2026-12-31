package wayfarer.core.observe;

import wayfarer.core.nav.Pos;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** The places of an area where it is so dark that monsters appear, by day as well or only at night, and the reply about them. */
public final class DarkPlaces {
	private final Pos from;
	private final int torch;
	private final List<Pos> always = new ArrayList<>();
	private final List<Pos> atNight = new ArrayList<>();
	private boolean partlyLoaded;

	/**
	 * None yet.
	 *
	 * @param from  where the player is
	 * @param torch the light of a torch in its own place
	 */
	public DarkPlaces(Pos from, int torch) {
		this.from = from;
		this.torch = torch;
	}

	/** Takes in a place that has a floor and room for a monster. */
	public void add(Pos place, SpawnLight.Dark dark) {
		if (dark == SpawnLight.Dark.ALWAYS) always.add(place);
		if (dark == SpawnLight.Dark.AT_NIGHT) atNight.add(place);
	}

	/** Takes in that the client does not know a part of the area, or how bright it is there. */
	public void unknown() {
		partlyLoaded = true;
	}

	/** The reply about all of them. Those that are always dark come first, because there monsters can be at any time. */
	public String describe(Box area) {
		List<String> lines = Stream.of(near("dark_always", always), near("dark_at_night", atNight)).filter(kind -> !kind.none()).map(KindNearby::line).toList();
		return Section.of(Kv.of("OK").put("from", Coords.block(area.x1(), area.y1(), area.z1())).put("to", Coords.block(area.x2(), area.y2(), area.z2()))
			.put("partly_loaded", partlyLoaded ? true : null).put("none", lines.isEmpty() ? true : null)
			.quote("hint", partlyLoaded ? "the light in a part of the box is still unknown: go closer with goto, then call find_dark_places again" : null), lines);
	}

	private KindNearby near(String kind, List<Pos> places) {
		KindNearby near = new KindNearby(kind, from.x(), from.y(), from.z());
		List<Pos> named = named(places);
		for (Pos place : named) near.add(1, place.x(), place.y(), place.z());
		near.more(places.size() - named.size());
		return near;
	}

	/**
	 * Which of them the reply names: the nearest one, and from there on each that no torch at one before it would light. Vanilla: the light gets 1 weaker
	 * with each block, so a torch reaches no place that is as many blocks away as its light is strong. Cost: of two dark rooms side by side only one is
	 * named, and the other one the next time.
	 */
	private List<Pos> named(List<Pos> places) {
		List<Pos> named = new ArrayList<>();
		for (Pos place : places.stream().sorted(Comparator.comparingDouble(from::straight).thenComparing(Pos.UPWARD)).toList()) {
			if (named.size() == NearbyList.MAX_EACH) break;
			if (named.stream().allMatch(other -> place.stepsToColumn(other) + Math.abs(place.y() - other.y()) >= torch)) named.add(place);
		}
		return named;
	}
}
