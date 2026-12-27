package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Doors and beds, which take two places. Only the first half is placed, the lower one or the foot, and the second one comes with it. */
final class Halves {
	/** Vanilla: every {@code DoorBlock} has an id with this ending, and no other block, in {@code assets/minecraft/blockstates}. */
	private static final String DOOR = "_door";
	/** The same for every {@code AbstractBedBlock}. */
	private static final String BED = "_bed";
	/** Vanilla: the steps of {@code Direction}. */
	private static final Map<String, Pos> WAYS = Map.of("north", new Pos(0, 0, -1), "east", new Pos(1, 0, 0), "south", new Pos(0, 0, 1), "west", new Pos(-1, 0, 0));

	private Halves() {
	}

	/** Whether the block is the half that comes with the other one. */
	static boolean isSecond(String id, Map<String, String> state) {
		return isDoor(id) && "upper".equals(state.get("half")) || id.endsWith(BED) && "head".equals(state.get("part"));
	}

	/** Where the second half comes when the block is placed at {@code first}, or null when it has none, or does not say where. */
	static Pos second(Pos first, WantedBlock block) {
		Pos way = way(block);
		return way == null ? null : first.offset(way.x(), way.y(), way.z());
	}

	/** Where its first half is if its second one is at {@code second}, or null as above. */
	static Pos first(Pos second, WantedBlock block) {
		Pos way = way(block);
		return way == null ? null : back(second, way);
	}

	/** An order in which the first half of a block comes before its second one. */
	static Comparator<Pos> firstOnesFirst(WantedBlock block) {
		Pos way = way(block);
		return Comparator.comparingInt(place -> way == null ? 0 : place.x() * way.x() + place.y() * way.y() + place.z() * way.z());
	}

	/** Whether {@code blocks} have the first half to a second one. {@code inspect_area} does not tell which way a bed faces when that is north. */
	static boolean isFirstNamed(Pos second, WantedBlock block, Map<Pos, WantedBlock> blocks) {
		Pos told = way(block);
		Collection<Pos> ways = told == null ? WAYS.values() : List.of(told);
		return ways.stream().map(way -> blocks.get(back(second, way))).anyMatch(first -> first != null && first.id().equals(block.id()));
	}

	/** The answer when the second half at {@code place} is named, and the first one is not. */
	static ToolResult alone(Pos place, WantedBlock second) {
		String named = named(place, second);
		return isDoor(second.id())
			? ToolResult.error(ErrorCode.INVALID_ARGUMENT, named + " is the upper half of a door, and its lower half is not named",
				"name only the lower half: the upper one comes with it")
			: ToolResult.error(ErrorCode.INVALID_ARGUMENT, named + " is the head of a bed, and its foot is not named",
				"name only the foot: the head comes with it, on the side to which facing= points");
	}

	/**
	 * The answer when another block goes to where the second half comes, or comes there as well.
	 *
	 * @param first the place of the first half
	 * @param at    where the other block is named
	 */
	static ToolResult crossed(Pos first, WantedBlock block, Pos second, Pos at, WantedBlock other) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, named(first, block) + " also takes " + text(second) + ", and " + named(at, other) + " takes that place, too",
			"name each place for one block only: a door also takes the place above the one that you name, and a bed the next one on the side to which facing= points");
	}

	/** The answer when a later line leaves the place open to which the second half comes, but not that of the first one. */
	static ToolResult halfOpen(Pos first, WantedBlock block, Pos second) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, named(first, block) + " also takes " + text(second) + ", and a later line leaves that place open",
			"to place it, write the line with open before its own; to leave it out, write open at=" + text(first) + ";" + text(second));
	}

	private static String named(Pos place, WantedBlock block) {
		return block.describe(block.id(), block.state()) + " at=" + text(place);
	}

	private static String text(Pos place) {
		return Coords.block(place.x(), place.y(), place.z());
	}

	private static Pos back(Pos second, Pos way) {
		return second.offset(-way.x(), -way.y(), -way.z());
	}

	private static boolean isDoor(String id) {
		return id.endsWith(DOOR);
	}

	/** From the first half to the second one, or null. */
	private static Pos way(WantedBlock block) {
		if (isDoor(block.id())) return new Pos(0, 1, 0);
		return block.id().endsWith(BED) ? WAYS.get(block.state().getOrDefault("facing", "")) : null;
	}
}
