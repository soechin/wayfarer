package wayfarer.core.building;

import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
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
	private static final String TAKEN = " is there, and build digs nothing but plants";
	private static final String FALLS = " would fall from there, because nothing is below it";
	private static final String NO_WAY = "no open way leads to a place from which you see and reach it";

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
		String unknown = asked.stream().filter(block -> !block.known()).map(Asked::id).collect(Collectors.joining(", "));
		if (!unknown.isEmpty()) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no block " + unknown, "write the id of the block, as inspect_area and get_status tell it");
		}
		return asked.stream().filter(block -> !block.placed()).findFirst().map(block -> {
			String instead = CarriedBlocks.instead(block.id());
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no item places " + block.id(), "leave it out" + (instead == null ? "" : ", and " + instead + " when the rest is built"));
		}).orElse(null);
	}

	/**
	 * Why these are not placed, or null when there are none.
	 *
	 * @param blocks those that have to stand in a certain way, take two places, or hold only on certain blocks
	 */
	public static ToolResult notYet(List<String> blocks) {
		return blocks.isEmpty() ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "build places no block yet that has to stand in a certain way, takes two places or"
			+ " holds only on certain blocks: " + String.join(", ", blocks), "leave these out, and call place_block for each of them when the rest is built");
	}

	/** Why so many blocks cannot be left to place, or null. */
	public static ToolResult tooMany(int left) {
		return left <= MAX_LEFT ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there are " + left + " blocks still to be placed, and at most " + MAX_LEFT
			+ " are allowed in one design", "design a part of it first, such as one storey, and the next part when that is built");
	}

	/**
	 * Why nothing is placed where another block is.
	 *
	 * @param there the block, and in brackets what is not as wanted of how it stands
	 */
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
	 * @param helpers whether they carry any for a pillar
	 */
	public static String outOfReach(boolean helpers) {
		return NO_WAY + (helpers ? ", also not on a pillar of " + HelperBlocks.MAX_PILLAR + " blocks"
			: ", and you carry no block to stand on, such as " + FloorBlocks.ALL.getFirst());
	}

	/** The next step after one of these reasons, or null for the usual one. */
	static String hint(String why) {
		if (why.endsWith(TAKEN)) {
			return "take it away first, a single block with break_block, ground with level_ground and what is built with tear_down, or leave it there"
				+ " with a line that begins with open at=; then call build again";
		}
		if (why.endsWith(FALLS)) return "name a block below it as well, then call build again";
		return why.startsWith(NO_WAY) ? "call make_path to a place beside it, then call build again with the same arguments" : null;
	}
}
