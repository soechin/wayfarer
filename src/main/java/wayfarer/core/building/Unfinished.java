package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * A building as it is when a call ends, to go on with it later. It is finished when each of its blocks is there, and no helper block is left to take away.
 *
 * @param dimension its id, such as {@code minecraft:overworld}
 * @param left      how many blocks are still to be placed, by the id of the item
 * @param helpers   the helper blocks that are still there, each with its id
 */
public record Unfinished(String dimension, Blueprint design, Map<String, Integer> left, Map<Pos, String> helpers) {
	/** @param needs what the design takes now */
	public static Unfinished of(String dimension, Blueprint design, List<Need> needs, Map<Pos, String> helpers) {
		Map<String, Integer> left = new LinkedHashMap<>();
		for (Need need : needs) if (need.left() > 0) left.put(need.item(), need.left());
		return new Unfinished(dimension, design, left, helpers);
	}

	public boolean isFinished() {
		return left.isEmpty() && helpers.isEmpty();
	}

	/**
	 * The same when the work has ended by itself, not because of something else: without the helper blocks when another call would not take them away either.
	 *
	 * @param stop why no further block was begun, or null if there was nothing more to do
	 */
	public Unfinished ended(Stop stop) {
		return goesOn(!left.isEmpty(), !helpers.isEmpty(), stop) ? this : new Unfinished(dimension, design, left, Map.of());
	}

	/**
	 * Whether there is something to do for another call: blocks to place, or helper blocks that there was no time to take away.
	 *
	 * @param left    whether blocks are still to be placed
	 * @param helpers whether helper blocks are still there
	 */
	static boolean goesOn(boolean left, boolean helpers, Stop stop) {
		return left || helpers && stop != null && stop.isBreak();
	}

	/**
	 * Whether there is nothing to go on with any more once {@code later} is finished: the AI has changed the design, such as another kind of block or one more
	 * window, and the later one says of all places of this one what they are to be.
	 */
	public boolean isCoveredBy(Unfinished later) {
		return dimension.equals(later.dimension) && later.design.names(design.blocks().keySet());
	}

	/**
	 * Why another building stays remembered instead of this one, or null if this one takes its place.
	 *
	 * @param before the building that is remembered, or null
	 */
	public String notInsteadOf(Unfinished before) {
		if (before == null || isAt(before)) return null;
		return before.place("another one is remembered:") + "; to remember this one instead, call build with only forget=true, and then with these blocks and"
			+ " only_count=true";
	}

	/**
	 * The helper blocks that go with the first call for {@code later}: those of a building that this one goes on with or takes the place of.
	 *
	 * @param where the id of the dimension of that one
	 */
	public Map<Pos, String> helpersFor(String where, Blueprint later) {
		return dimension.equals(where) && design.box().overlaps(later.box()) ? helpers : Map.of();
	}

	/** Design choice: two designs in the same place are taken for one building that the AI has changed. Cost: a small one inside a large one replaces it. */
	private boolean isAt(Unfinished other) {
		return dimension.equals(other.dimension) && design.box().overlaps(other.design.box());
	}

	/** Why a player in the dimension with that id cannot go on with it, or null. */
	public ToolResult refusal(String here) {
		return here.equals(dimension) ? null : ToolResult.error(ErrorCode.CANNOT_REACH, place("the unfinished building is in another dimension:")
			+ ", and you are in " + here, "go to " + dimension + " first, then call build again; to build something else here, call build with blocks");
	}

	/** The reply when it is no longer remembered, with the design, so that one forgotten by mistake can be given again. */
	public ToolResult forgotten() {
		return ToolResult.ok(place("OK forgotten=true") + BlockLines.section("design", design.lines()));
	}

	/**
	 * The line for {@code get_status}.
	 *
	 * @param carried how many the player has of an item
	 */
	String line(ToIntFunction<String> carried) {
		String missing = left.entrySet().stream().map(kind -> new Need(kind.getKey(), kind.getValue(), kind.getValue(), Alike.carried(kind.getKey(), carried)))
			.filter(need -> need.missing() > 0).map(need -> need.item() + ":" + need.missing()).collect(Collectors.joining(","));
		return place(Remembered.LINE).put("missing", missing.isEmpty() ? null : missing).toString();
	}

	/** What the reply says of it when another building has taken its place, whose design does not say what is to become of all of it. */
	public String forgottenLine() {
		String blocks = left.entrySet().stream().map(kind -> kind.getKey() + ":" + kind.getValue()).collect(Collectors.joining(","));
		return place("forgotten_build").put("left", blocks.isEmpty() ? null : blocks).toString();
	}

	/** Whether one of its blocks belongs in one of these places, or one of its helper blocks was there. */
	boolean isIn(String where, Set<Pos> places) {
		return dimension.equals(where) && places.stream().anyMatch(place -> design.blocks().containsKey(place) || helpers.containsKey(place));
	}

	/** What the reply says of it after blocks of it were taken down. */
	String stillThere() {
		return place(Remembered.LINE).put("still_remembered", true).quote("hint", "to no longer remember it, call build with only forget=true; to go on with it, call build without blocks").toString();
	}

	/** Where it is, behind some words. */
	private Kv place(String before) {
		return Kv.of(before).put("at", design.box().text()).put("dim", dimension);
	}
}
