package wayfarer.core.building;

import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** What {@code build} refuses before the first block, and why it leaves some where they are. */
public final class BuildRules {
	/**
	 * Design choice: how many blocks may still be to be placed in one design. More than twice the 1,408 of a house of 20 by 20 with walls 8 high. Cost: a
	 * castle takes several designs.
	 */
	public static final int MAX_LEFT = 4_000;
	private static final String TAKEN = " is there, and build does not dig that";
	private static final String FALLS = " would fall from there, because nothing is below it";
	static final String NO_WAY = "no open way leads to a place from which you see and reach it";
	private static final String OTHERWISE = "you reach it, but only from where it would get to stand in another way";
	static final String NO_HOLD = "nothing is next to it to place it against";
	private static final String WAITS = "what it is to be placed against is still missing";
	private static final String NOT_HELD = " there: it needs a certain block below, above or beside it";
	private static final String NOT_LIKE_THAT = " with the blocks that are there now";
	private static final String NOT_AT_ONCE = " by being placed";
	/** Vanilla: the properties that go by the side on which one clicks and the blocks around it. The others are a matter of time, or of what is done to a block that is there. */
	private static final Set<String> BY_PLACE = Set.of("facing", "axis", "half", "type", "rotation", "orientation", "shape", "face", "hinge", "attachment", "hanging",
		"vertical_direction", "north", "east", "south", "west", "up", "down", "waterlogged");
	private static final String WAKES = " there, these blocks would become a golem, which is a mob";
	private static final String GONE = " was placed there and was gone again soon after";
	private static final String WASHED_AWAY = GONE + ", because what flows there washes it away";
	private static final String BEHIND_DOOR = "a door on the way to it did not open, or something would come off or down with it; it can be placed from ";
	private static final String CLOSES = "it would close the way to other blocks that are still to be placed, so it comes last";
	private static final String OUT_OF_SIGHT = "it is too far away for the game to know what is there";
	private static final String NO_HELPERS = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
	private static final String BESIDE_HOPPER = "; beside a hopper, a pillar ends no higher than the hopper, because its blocks would fall into it when you take them away";
	/** A line that is left out would give the place back to the box around it. */
	private static final String LATER = ", in a line after the one with the box around it";
	/** The next step when the player carries too few blocks. */
	static final String MISSING = "get what is missing, then call build again with the same arguments";
	/**
	 * Design choice: how many helper blocks lead at most to a place that has nothing beside it to place its block against. A beam that begins on top of a post
	 * takes two, one against the post and one on top of that, and a third one gets around a corner. Cost: what is farther away is left.
	 */
	public static final int MAX_ROW = 3;
	/** Derived: a pillar from the ground up to the top, and the row of {@link #MAX_ROW} that leads from there to a place. */
	public static final String HELPERS = "as many blocks such as dirt or cobblestone as the building is high, and " + MAX_ROW + " more,";

	/**
	 * What the game knows of an id in a design.
	 *
	 * @param known  whether there is a block with it, or an item that is placed as one
	 * @param placed whether an item places it
	 * @param before the block that its item places instead, which something has to be done to, or null
	 */
	public record Asked(String id, boolean known, boolean placed, String before) {
	}

	private BuildRules() {
	}

	/**
	 * Why the AI cannot mean these arguments together, or null.
	 *
	 * @param blocks whether it has named any
	 */
	public static ToolResult arguments(boolean blocks, boolean onlyCount, boolean forget) {
		return forget && (blocks || onlyCount) ? ToolResult.error(ErrorCode.INVALID_ARGUMENT, "forget=true stands alone",
			"call build with only forget=true to no longer remember the unfinished building, or leave forget out") : null;
	}

	/** Why these cannot be placed, whatever the player carries, or null. */
	public static ToolResult unknown(List<Asked> asked) {
		String unknown = asked.stream().filter(block -> !block.known() && CarriedBlocks.instead(block.id()) == null).map(Asked::id).collect(Collectors.joining(", "));
		if (!unknown.isEmpty()) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no block " + unknown, "write the id of the block, as inspect_area and get_status tell it");
		}
		return asked.stream().filter(block -> !block.placed()).findFirst().map(block -> {
			if (block.before() != null) {
				return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no item places " + block.id() + ", only " + block.before(), "write " + block.before() + " instead of " + block.id());
			}
			String instead = CarriedBlocks.instead(block.id());
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, block.known() ? "no item places " + block.id() : block.id() + " is an item and no block",
				"write open instead of " + block.id() + LATER + (instead == null ? "" : ", and " + instead + " when the rest is built"));
		}).orElse(null);
	}

	/**
	 * Why a block cannot be as the design says, wherever it is, or null.
	 *
	 * @param known the properties that it has, each with its values
	 */
	public static ToolResult misnamed(WantedBlock block, Map<String, List<String>> known) {
		String unknown = block.unknown(known.keySet().stream().sorted().toList());
		if (unknown != null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, unknown);
		return block.state().entrySet().stream().filter(property -> !known.get(property.getKey()).contains(property.getValue())).findFirst()
			.map(property -> ToolResult.error(ErrorCode.INVALID_ARGUMENT, block.id() + " has no " + property.getKey() + "=" + property.getValue() + "; "
				+ property.getKey() + " can be " + String.join(", ", known.get(property.getKey())))).orElse(null);
	}

	/** Why so many blocks cannot be left to place, or null. */
	public static ToolResult tooMany(int left) {
		return left <= MAX_LEFT ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there are " + left + " blocks still to be placed, and at most " + MAX_LEFT
			+ " are allowed in one design", "design a part of it first, such as one storey, and the next part when that is built");
	}

	/** Why nothing is placed where another block is. */
	public static String taken(String there) {
		return there + TAKEN;
	}

	/** Why nothing is placed where something that may go away has stayed. */
	public static String inTheWay(String id) {
		return "something is in the way of " + id + ", such as a mob";
	}

	/** Why a block such as sand is not placed with nothing below it. */
	public static String falls(String id) {
		return id + FALLS;
	}

	/**
	 * Why nothing is placed where the player gets at from nowhere.
	 *
	 * @param higher on how many helper blocks they can stand with what they carry
	 * @param above  as {@link #above} tells it
	 * @param many   how many blocks they have for helper blocks
	 * @param hopper whether a hopper is there, beside which no pillar stands that is higher than that
	 */
	public static String outOfReach(int higher, int above, int many, boolean hopper) {
		String few = tooFewHelpers(above, many);
		return noWay(higher) + (hopper && few.isEmpty() ? BESIDE_HOPPER : few);
	}

	/** The same without a word about too few helper blocks. */
	static String noWay(int higher) {
		return NO_WAY + onPillar(", also not", higher);
	}

	/** Why a block is not placed that would face elsewhere from all places from which the player sees and reaches its place, with the same parameters. */
	public static String onlyOtherwise(int higher, int above, int many) {
		return OTHERWISE + onPillar(", also", higher) + tooFewHelpers(above, many);
	}

	private static String onPillar(String also, int higher) {
		return higher == 0 ? "" : also + " on a pillar of " + higher + (higher == 1 ? " block" : " blocks");
	}

	/**
	 * How far a place is above the highest one near it to which the player gets, where a pillar for it would begin; 0 when there is none.
	 *
	 * @param reached where they get to
	 * @param range   how far the hand gets, in blocks
	 */
	public static int above(Pos place, Collection<Pos> reached, double range) {
		return reached.stream().filter(feet -> feet.y() <= place.y() && feet.distance(place) <= range).mapToInt(feet -> place.y() - feet.y()).min().orElse(0);
	}

	/** Derived: as in {@link #HELPERS}, a pillar from the ground up to that place, and the row that leads from there to it. */
	private static String tooFewHelpers(int above, int many) {
		return many < above + MAX_ROW ? NO_HELPERS : "";
	}

	/**
	 * Why nothing is placed in a room to which only a door leads that the player does not open on the way.
	 *
	 * @param from a place on the other side of it
	 */
	public static String behindDoor(String from) {
		return BEHIND_DOOR + from;
	}

	/** Why a block is not placed that parts the player from others for which they lack the blocks. */
	public static String closes() {
		return CLOSES;
	}

	/** Why nothing is placed where the game knows no blocks from here. */
	public static String outOfSight() {
		return OUT_OF_SIGHT;
	}

	/** Why nothing is placed beside others that are still to come themselves. */
	public static String waits() {
		return WAITS;
	}

	/** Why a block such as a torch is not placed where nothing holds it. */
	public static String notHeld(String id) {
		return "nothing holds " + id + NOT_HELD;
	}

	/**
	 * Why a block is not placed that cannot stand there as it is to.
	 *
	 * @param possible how it could, each as in the design
	 */
	public static String notLikeThat(WantedBlock wanted, Collection<WantedBlock> possible) {
		boolean never = wanted.state().entrySet().stream().filter(property -> !BY_PLACE.contains(property.getKey()))
			.anyMatch(property -> possible.stream().noneMatch(block -> property.getValue().equals(block.state().get(property.getKey()))));
		return "it can only become " + possible.stream().map(BuildRules::text).collect(Collectors.joining(" or ")) + " and not " + text(wanted) + (never ? NOT_AT_ONCE : NOT_LIKE_THAT);
	}

	/** The same for one that would stand as it is to against a helper block, with the parameters of {@link #outOfReach}. */
	public static String notLikeThat(WantedBlock wanted, Collection<WantedBlock> possible, int above, int many) {
		String why = notLikeThat(wanted, possible);
		return why.endsWith(NOT_LIKE_THAT) ? why + tooFewHelpers(above, many) : why;
	}

	private static String text(WantedBlock block) {
		return block.describe(block.id(), block.state());
	}

	/** Why a block is not placed that would make a mob of those around it. */
	public static String wakes(String id) {
		return "with " + id + WAKES;
	}

	/**
	 * Why a block is not placed again that was gone soon after it had come.
	 *
	 * @param wet whether there is water or lava
	 */
	public static String gone(String id, boolean wet) {
		return id + (wet ? WASHED_AWAY : GONE);
	}

	/** Why a block has not come although a command asked for it. */
	public static String notDone(String id) {
		return "the server did not place " + id + " when a command asked for it";
	}

	/**
	 * Why nothing is placed in the air.
	 *
	 * @param helper whether the player carries a helper block, which can connect the place with others
	 */
	public static String touchesNothing(boolean helper) {
		return NO_HOLD + (helper ? "" : NO_HELPERS);
	}

	/** The next step after one of these reasons, or null for the usual one, as after what went wrong with a block. */
	static String hint(String why) {
		if (why.endsWith(TAKEN)) {
			return "take it away first, a single block with break_block, ground with level_ground, what somebody has built with tear_down, or leave it there with a line"
				+ " that begins with open at=; then call build again";
		}
		if (why.endsWith(FALLS)) return "name a block below it as well, then call build again";
		if (why.equals(NO_HOLD)) return "name blocks that connect it to the ground or to the rest of the building as well, then call build again";
		if (why.endsWith(NOT_HELD)) return "name the block that is to hold it as well, such as a wall behind a ladder or a floor below a door, then call build again";
		if (why.endsWith(NOT_LIKE_THAT)) {
			return "name it as it can stand, or name a block beside, below or above it as well that it can be placed against to stand like that; then call build again";
		}
		if (why.endsWith(NOT_AT_ONCE)) return "name it as it can stand, then call build again";
		if (why.endsWith(WAKES)) {
			return "name another block in one of these places, such as pumpkin instead of carved_pumpkin, then call build again; or, to get the golem, call place_block for this last one";
		}
		if (why.endsWith(WASHED_AWAY)) {
			return "name a block there that fills its place, or take the water away first: call use with bucket, or name blocks that keep it out; then call build again";
		}
		if (why.equals(CLOSES)) return MISSING;
		if (why.equals(OUT_OF_SIGHT)) return "call goto toward it, at most " + PathFinder.MAX_DISTANCE + " blocks with each call, until you are next to it, then call build again with the same arguments";
		if (why.startsWith(BEHIND_DOOR)) return "call goto to " + why.substring(BEHIND_DOOR.length()) + ", then call build again with the same arguments";
		String get = "get as many blocks such as dirt or cobblestone as the highest of these places is above the ground, and " + MAX_ROW
			+ " more, besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		if (why.startsWith(NO_HOLD)) return get + again;
		if (why.endsWith(NOT_LIKE_THAT + NO_HELPERS)) return get + ", or name a block beside, below or above it as well that it can be placed against to stand like that" + again;
		boolean otherwise = why.startsWith(OTHERWISE);
		if (!otherwise && !why.startsWith(NO_WAY)) return null;
		String road = otherwise ? "leave the side open from which it has to be placed, which is the front of a chest or a furnace and the low side of stairs,"
			+ " or write another facing= for it; then call build again" : goTo("a place beside it") + ", or name stairs that lead up to it as well" + again;
		return why.endsWith(NO_HELPERS) ? "when it is too high to reach from the ground, " + get + ", otherwise " + road : road;
	}

	/**
	 * What to do to get to a place to which no open way was found. Measured in 7 games: 104 of 113 targets of make_path had not been tried with goto before, and
	 * each way that it makes digs through the ground. Cost: one more call where goto finds none, either.
	 */
	static String goTo(String place) {
		return "call goto to " + place + " (or make_path when goto finds no way)";
	}
}
