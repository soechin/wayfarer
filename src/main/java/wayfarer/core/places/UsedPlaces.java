package wayfarer.core.places;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.KindIds;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** The places that the player has used in one world. Does not change. */
public record UsedPlaces(List<UsedPlace> places) {
	public static final UsedPlaces NONE = new UsedPlaces(List.of());
	/**
	 * Design choice: so many places are remembered, which keeps the file small. It is a guess at more than anybody uses in a world, not measured. Cost: of more,
	 * the one that was used the longest ago is forgotten.
	 */
	public static final int MAX = 500;
	/**
	 * Design choice: the longest reply, in characters, as long as that with all notes can be ({@code Notes.MAX_TOTAL}), about 2000 tokens. Cost: when there are more
	 * places than fit, the AI has to say what it looks for.
	 */
	static final int MAX_REPLY = 8000;
	private static final String FEWER = "the nearest are told; to be told only of some, name items or kinds";

	public UsedPlaces {
		places = List.copyOf(places);
	}

	/** These with another one, which takes the place of what was there before. */
	public UsedPlaces with(UsedPlace place) {
		List<UsedPlace> now = new ArrayList<>();
		UsedPlace added = place;
		for (UsedPlace other : places) {
			if (place.isInsteadOf(other)) added = added.after(other);
			else now.add(place.spawn() ? other.withoutSpawn() : other);
		}
		now.add(added);
		now.sort(Comparator.comparingLong(UsedPlace::used));
		return new UsedPlaces(now.subList(Math.max(0, now.size() - MAX), now.size()));
	}

	/** These after the block there is gone, which can be half of a place. */
	public UsedPlaces without(String dimension, Pos pos) {
		return new UsedPlaces(places.stream().map(place -> place.isAt(dimension, pos) ? place.gone() : place).filter(Objects::nonNull).toList());
	}

	/** These after the player has lost the place where they come back to life. */
	public UsedPlaces withoutSpawn() {
		return new UsedPlaces(places.stream().map(UsedPlace::withoutSpawn).toList());
	}

	/** The reply with all of them. */
	public ToolResult all(Here here) {
		return found(here, places, "", List.of(), (_, _) -> true);
	}

	/** The reply with the chests that have one of these items in them, and how many of these. */
	public ToolResult withItems(Here here, List<String> items) {
		List<UsedPlace> found = places.stream().filter(place -> place.contents() != null && place.contents().hasAny(items))
			.map(place -> place.only(items)).toList();
		return found(here, found, "items", items, (place, item) -> place.contents().hasAny(List.of(item)));
	}

	/** The reply with the places of these kinds, see {@link UsedPlace#isKind}; {@code chest} is everything that keeps things. */
	public ToolResult ofKinds(Here here, List<String> kinds) {
		return found(here, places.stream().filter(place -> kinds.stream().anyMatch(place::isOf)).toList(), "kinds", kinds, UsedPlace::isOf);
	}

	private static ToolResult found(Here here, List<UsedPlace> found, String what, List<String> wanted, BiPredicate<UsedPlace, String> is) {
		Told told = told(here, found);
		return KindIds.found(told.first(), told.lines(), what, wanted.stream().filter(one -> found.stream().noneMatch(place -> is.test(place, one))).toList());
	}

	/** What the reply says of some places. */
	private record Told(Kv first, List<String> lines) {
	}

	/** Those in this dimension come first, the nearest one before the others. Then comes an ender chest that is gone, and then what was used last elsewhere. */
	private static Told told(Here here, List<UsedPlace> places) {
		Predicate<UsedPlace> near = place -> place.pos() != null && here.isIn(place.dimension());
		List<String> all = places.stream().sorted(Comparator.comparingInt((UsedPlace place) -> near.test(place) ? 0 : place.pos() == null ? 1 : 2)
			.thenComparingDouble(place -> near.test(place) ? here.pos().straight(place.pos()) : -place.used())).map(place -> place.line(here)).toList();
		int length = 0;
		int fit = 0;
		while (fit < all.size() && length + all.get(fit).length() <= MAX_REPLY) length += all.get(fit++).length();
		int out = all.size() - fit;
		return new Told(Kv.of("OK").put("n", all.size()).put("left_out", out == 0 ? null : out).quote("hint", out == 0 ? null : FEWER), all.subList(0, fit));
	}
}
