package wayfarer.core.building;

import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.HelperBlocks;

import java.util.Collection;
import java.util.List;
import java.util.Map;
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
	private static final String NO_WAY = "no open way leads to a place from which you see and reach it";
	private static final String AS_WANTED = " so that it gets to stand like that";
	private static final String NO_HOLD = "nothing is next to it to place it against";
	private static final String WAITS = "what it is to be placed against is still missing";
	private static final String NOT_HELD = " there: it needs a certain block below, above or beside it";
	private static final String NOT_LIKE_THAT = " with the blocks that are there now";
	private static final String BEHIND_DOOR = "a door is on the way to it, and build goes around doors, open or not";
	private static final String CLOSES = "it would close the way to other blocks that are still to be placed, so it comes last";
	private static final String NO_HELPERS = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
	/** A line that is left out would give the place back to the box around it. */
	private static final String LATER = ", in a line after the one with the box around it";
	/** The next step when the player carries too few blocks. */
	static final String MISSING = "get what is missing, then call build again with the same arguments";
	/** Derived: as many as the player stands on at most, and one beside a place that touches nothing. */
	public static final int HELPERS = HelperBlocks.MAX_PILLAR + 1;

	/**
	 * What the game knows of an id in a design.
	 *
	 * @param known  whether there is a block with it, or an item that is placed as one
	 * @param placed whether an item places it
	 */
	public record Asked(String id, boolean known, boolean placed) {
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
			String instead = CarriedBlocks.instead(block.id());
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, block.known() ? "no item places " + block.id() : block.id() + " is an item and no block",
				"write open instead of " + block.id() + LATER + (instead == null ? "" : ", and " + instead + " when the rest is built"));
		}).orElse(null);
	}

	/**
	 * Why these are not placed, or null when there are none.
	 *
	 * @param blocks those that go by where the player looks, and of which the design does not say which way they are to stand, with what it has to say, such as
	 *               {@code oak_stairs[facing=]}
	 */
	public static ToolResult undirected(Collection<String> blocks) {
		return blocks.isEmpty() ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the design does not say which way these are to stand: " + String.join(", ", blocks),
			"write that in brackets behind each id, such as oak_stairs[facing=east]. facing= is north, east, south or west: for stairs the way up, for a door the"
				+ " way one looks who walks in from outside, for a bed the way from its foot to its head, for a chest or a furnace the side on which its front is."
				+ " In a line of inspect_area without facing= it is north. rotation= is for a sign the side from which one reads it: 0 south, 4 west, 8 north, 12 east");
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
	 * @param turned whether it matters from where they place it
	 * @param higher on how many helper blocks they can stand with what they carry
	 */
	public static String outOfReach(boolean turned, int higher) {
		return NO_WAY + (turned ? AS_WANTED : "") + (higher == 0 ? "" : ", also not on a pillar of " + higher + (higher == 1 ? " block" : " blocks"))
			+ (higher < HelperBlocks.MAX_PILLAR ? NO_HELPERS : "");
	}

	/** Why nothing is placed in a room to which only a door leads. */
	public static String behindDoor() {
		return BEHIND_DOOR;
	}

	/** Why a block is not placed that parts the player from others for which they lack the blocks. */
	public static String closes() {
		return CLOSES;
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
	public static String notLikeThat(String wanted, Collection<String> possible) {
		return "it can only become " + String.join(" or ", possible) + " and not " + wanted + NOT_LIKE_THAT;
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
		if (why.equals(CLOSES)) return MISSING;
		if (why.equals(BEHIND_DOOR)) return "call goto to a place behind the door, such as inside the house, then call build again with the same arguments";
		String get = "get " + HELPERS + " blocks such as dirt or cobblestone besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		if (why.startsWith(NO_HOLD)) return get + again;
		if (!why.startsWith(NO_WAY)) return null;
		String road = "call make_path to a place beside it, or name stairs that lead up to it as well";
		return (why.endsWith(NO_HELPERS) ? "when it is too high to reach from the ground, " + get + ", otherwise " + road : road) + again;
	}
}
