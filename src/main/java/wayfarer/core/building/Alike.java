package wayfarer.core.building;

import wayfarer.core.placing.WantedBlock;

import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

/** Which blocks do for one that is wanted, all by their ids without {@code minecraft:}. The one place that decides it. */
public final class Alike {
	/** Design choice: grass grows over dirt, and dies under a block, so to tell them apart would never come to an end. Cost: who wants grass at once gets dirt. */
	private static final List<String> SOIL = List.of("dirt", "grass_block");

	/**
	 * Vanilla ({@code GrowingPlantBlock}): what a plant becomes as soon as more of it is placed at its end, and what that was before. Nothing places the former, and
	 * to a player they are the same plant.
	 */
	private static final Map<String, String> GROWN = Map.of("weeping_vines_plant", "weeping_vines", "twisting_vines_plant", "twisting_vines", "cave_vines_plant", "cave_vines",
		"kelp_plant", "kelp");

	private Alike() {
	}

	/** The id of the block as which one of that id was placed. */
	public static String placedAs(String id) {
		return GROWN.getOrDefault(id, id);
	}

	/** The items that can be placed for {@code item}: first itself. */
	public static List<String> of(String item) {
		return SOIL.contains(item) ? Stream.concat(Stream.of(item), SOIL.stream()).distinct().toList() : List.of(item);
	}

	/** Under which name all of these are counted together. */
	public static String counted(String item) {
		return SOIL.contains(item) ? SOIL.getFirst() : item;
	}

	/** How many items one of these takes. Vanilla: two slabs in one place are a double one ({@code SlabType}), and no other block has that. */
	public static int each(WantedBlock wanted) {
		return "double".equals(wanted.state().get("type")) ? 2 : 1;
	}

	/** How many the player has of all that can be placed for {@code item}. */
	static int carried(String item, ToIntFunction<String> carried) {
		return of(item).stream().mapToInt(carried).sum();
	}

	/**
	 * Whether the block that is in a place is the wanted one, so that nothing is left to do there.
	 *
	 * @param id    of the block that is there, see {@link #placedAs}
	 * @param item  id of the item that places it, which can differ, such as {@code torch} for {@code wall_torch}
	 * @param state the properties of that block, with their values
	 */
	public static boolean isThere(WantedBlock wanted, String id, String item, Map<String, String> state) {
		if (SOIL.contains(wanted.id())) return SOIL.contains(id);
		return (placedAs(wanted.id()).equals(id) || wanted.id().equals(item)) && wanted.matches(state) && !Halves.isSecond(id, state);
	}
}
