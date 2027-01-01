package wayfarer.core.observe;

import wayfarer.core.observe.ItemList.Item;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** What the player has in their hands and wears. */
public final class Equipment {
	public enum Place {
		MAIN_HAND, OFF_HAND, HEAD, CHEST, LEGS, FEET;

		/** As the AI is told it, such as {@code off_hand}. */
		public String word() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private Equipment() {
	}

	/**
	 * One line for each place, also for an empty one, so that nobody has to work out what is missing. What is in the main hand is a part of the
	 * inventory and has its line in the {@link ItemList} of that, so here stands only which item it is.
	 *
	 * @param there what is in the places that are not empty
	 */
	public static List<String> lines(Map<Place, Item> there) {
		return Stream.of(Place.values()).map(place -> place.word() + "=" + text(place, there.get(place))).toList();
	}

	private static String text(Place place, Item item) {
		if (item == null) return "none";
		return place == Place.MAIN_HAND ? item.id() : ItemList.line(item);
	}
}
