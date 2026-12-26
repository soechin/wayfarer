package wayfarer.core.building;

import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.HelperBlocks;

import java.util.List;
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
	static final String NO_HOLD = "nothing is next to it to place it against";
	private static final String NO_HELPERS = "; you carry too few helper blocks, which are blocks such as dirt that the building does not need";
	/** A line that is left out would give the place back to the box around it. */
	private static final String LATER = ", in a line after the one with the box around it";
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
	 * @param blocks those that can stand in more than one way, take two places, or hold only on certain blocks
	 */
	public static ToolResult notYet(List<String> blocks) {
		return blocks.isEmpty() ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "build places no block yet that can stand in more than one way, takes two places or"
			+ " holds only on certain blocks: " + String.join(", ", blocks), "write open instead of these ids" + LATER + ", and for a door or a bed at both of its places; call place_block for each"
			+ " of them when the rest is built");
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
	 */
	public static String outOfReach(int higher) {
		return noWay(higher) + (higher < HelperBlocks.MAX_PILLAR ? NO_HELPERS : "");
	}

	/** The same without a word about too few helper blocks. */
	static String noWay(int higher) {
		return NO_WAY + (higher == 0 ? "" : ", also not on a pillar of " + higher + (higher == 1 ? " block" : " blocks"));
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
			return "take it away first with break_block, or leave it there with a line that begins with open at=; then call build again";
		}
		if (why.endsWith(FALLS)) return "name a block below it as well, then call build again";
		if (why.equals(NO_HOLD)) return "name blocks that connect it to the ground or to the rest of the building as well, then call build again";
		String get = "get " + HELPERS + " blocks such as dirt or cobblestone besides what the building takes, as helper blocks";
		String again = ", then call build again with the same arguments";
		if (why.startsWith(NO_HOLD)) return get + again;
		if (!why.startsWith(NO_WAY)) return null;
		String road = "call make_path to a place beside it";
		return (why.endsWith(NO_HELPERS) ? "when it is too high to reach from the ground, " + get + ", otherwise " + road : road) + again;
	}
}
