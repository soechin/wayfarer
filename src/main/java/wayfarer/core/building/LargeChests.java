package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** Which chests of a design become the two halves of a large one. */
public final class LargeChests {
	private static final String TYPE = "type";
	/** Each half with the other one. */
	private static final Map<String, String> HALVES = Map.of("left", "right", "right", "left");
	/** Vanilla: where the right half is beside the left one, for each side to which they can face ({@code ChestBlock.getConnectedDirection}). */
	private static final Map<String, Pos> TO_RIGHT = Map.of("north", new Pos(1, 0, 0), "east", new Pos(0, 0, 1), "south", new Pos(-1, 0, 0), "west", new Pos(0, 0, -1));

	private LargeChests() {
	}

	/**
	 * The {@code type} of the chests for which the design decides it, by their places. What it says itself counts. A chest of which it says nothing becomes the other half of one
	 * beside it that is said to be a half. After that, two of these side by side become one, in the order of {@link Pos#UPWARD}. The halves are of the same kind and face the same
	 * way. Design choice: two side by side are meant to be one. Cost: who wants two has to say {@code type=single}.
	 *
	 * @param chests all chests of the design; for one that is not in the answer, there is no other half in the design
	 */
	public static Map<Pos, String> types(Map<Pos, WantedBlock> chests) {
		Map<Pos, WantedBlock> inOrder = new TreeMap<>(Pos.UPWARD);
		inOrder.putAll(chests);
		Map<Pos, String> said = new HashMap<>();
		inOrder.forEach((place, chest) -> {
			if (chest.state().containsKey(TYPE)) said.put(place, chest.state().get(TYPE));
		});
		Map<Pos, String> types = new HashMap<>(said);
		inOrder.forEach((place, chest) -> HALVES.forEach((half, other) -> {
			if (other.equals(said.get(other(place, half, chests)))) types.putIfAbsent(place, half);
		}));
		for (Pos left : inOrder.keySet()) {
			Pos right = other(left, "left", chests);
			if (right == null || types.containsKey(left) || types.containsKey(right)) continue;
			types.put(left, "left");
			types.put(right, "right");
		}
		return types;
	}

	/** Where the chest is that can be the other half if the one at {@code place} is that {@code half}, or null. */
	private static Pos other(Pos place, String half, Map<Pos, WantedBlock> chests) {
		WantedBlock chest = chests.get(place);
		Pos way = TO_RIGHT.get(facing(chest));
		if (way == null) return null;
		int steps = half.equals("left") ? 1 : -1;
		Pos other = place.offset(steps * way.x(), 0, steps * way.z());
		WantedBlock there = chests.get(other);
		return there != null && there.id().equals(chest.id()) && facing(there).equals(facing(chest)) ? other : null;
	}

	private static String facing(WantedBlock chest) {
		return chest.state().getOrDefault("facing", "");
	}
}
