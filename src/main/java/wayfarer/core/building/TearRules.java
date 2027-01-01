package wayfarer.core.building;

import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.NaturalBlocks;

import java.util.List;

/** What {@code tear_down} takes away, and why it leaves some blocks where they are although they are named. */
public final class TearRules {
	private static final String TAKES_NO = "tear_down takes away no ";
	private static final String CAN_HOLD = "it can have something in it";
	private static final String NATURAL = "the world itself makes blocks of this kind, and natural=true is not set";
	private static final String IN_IT = " is in it";
	private static final String IS_LEFT = " would be left in its place";
	private static final String PORTAL = "nothing breaks it, but it goes with the frame that it is in";
	private static final String LAST_WAY = "it is a part of the last way down or away from there";
	private static final String HOLDS_YOU = "you stand on it, and there is no floor right below it";
	private static final String AGAIN = "call tear_down again with the same arguments";
	private static final String THEN_AGAIN = ", then " + AGAIN;

	/**
	 * What there is to know of a kind of block that is named.
	 *
	 * @param id      its id without {@code minecraft:}
	 * @param fluid   id of the water or lava in it, or null
	 * @param natural whether the world itself makes it
	 * @param holds   whether it can have something in it, such as a chest
	 * @param tool    what is wrong with the tools for it, or null
	 */
	public record Kind(String id, String fluid, boolean natural, boolean holds, String tool) {
	}

	private TearRules() {
	}

	/** Why there is nothing to look for, or null. The ids are those that the game does not know. */
	public static ToolResult unknown(List<String> ids) {
		return ids.isEmpty() ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no block " + String.join(", ", ids), "write the id of the block, as inspect_area tells it");
	}

	/** Why so many blocks cannot be taken down in one call, or null. */
	public static ToolResult tooMany(int left) {
		return left <= BuildRules.MAX_LEFT ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there are " + left + " blocks to take down, and at most " + BuildRules.MAX_LEFT
			+ " are allowed in one call", "name a part of them first, such as one storey, and the next part when that is gone");
	}

	/** Whether that is the light in the frame of a nether portal. It belongs to the frame, so it goes with any block of that. */
	public static boolean isPortal(String id) {
		return id.equals("nether_portal");
	}

	/**
	 * Why a named block stays wherever the player stands, or null when it may go.
	 *
	 * @param beside  id of the water or lava next to it, or null
	 * @param becomes id of the water that is there once the block is broken, as with ice, or null
	 * @param natural whether the AI wants what the world itself makes to go as well
	 */
	public static String stays(Kind there, String beside, String becomes, boolean natural) {
		if (there.id().equals(LevelRules.UNKNOWN)) return LevelRules.NOT_LOADED;
		if (isPortal(there.id())) return PORTAL;
		if (there.holds()) return CAN_HOLD;
		if (there.natural() && !natural) return NATURAL;
		if (there.id().equals(there.fluid())) return TAKES_NO + there.fluid();
		if (there.fluid() != null) return there.fluid() + IN_IT + LevelRules.FLOWS_OUT;
		if (beside != null) return LevelRules.flowsOut(beside);
		return becomes != null ? becomes + IS_LEFT + LevelRules.FLOWS_OUT : there.tool();
	}

	/** Whether a player may break the block that they stand on: only onto a floor right below, so that they fall one block. */
	public static boolean mayBreakUnderFeet(Grid world, Pos under) {
		return world.cell(under.down(1)).isFloor();
	}

	/** Why the block stays that holds the player up. */
	public static String holdsYou() {
		return HOLDS_YOU;
	}

	/** Why a block stays without which the player would not get away any more. */
	public static String lastWay() {
		return LAST_WAY;
	}

	/**
	 * Which of these reasons is told first, because the next step is that for the first one: what keeps a block there comes before what only follows from it, and
	 * what stays on purpose comes last.
	 */
	static int rank(BlockLines.Block block) {
		return block.why() == null ? 0 : List.of(LevelRules.carriesOthers(), PORTAL, CAN_HOLD, NATURAL).indexOf(block.why()) + 1;
	}

	/** The next step after one of these reasons, or null for the usual one, as after what went wrong with a block. */
	static String hint(String why) {
		if (why.equals(LevelRules.NOT_LOADED)) return "call goto to a place beside them" + THEN_AGAIN;
		if (why.equals(CAN_HOLD)) return "take out what is in it, then break it with break_block; or leave it there";
		if (why.equals(NATURAL)) return "leave what belongs to the ground or to a tree; to take down the others, call tear_down with natural=true and lines for only these";
		if (why.endsWith(NaturalBlocks.GOES_WITH_IT)) return "when nobody needs that, name it in blocks as well and call tear_down again; otherwise leave both there";
		if (why.equals(PORTAL)) return "name the obsidian of its frame in blocks as well and call tear_down again";
		String tool = LevelRules.getTool(why);
		if (tool != null) return tool + THEN_AGAIN + LevelRules.OR_LEAVE_IT;
		String past = LevelRules.getPast(why, "tear_down");
		if (past != null) return past;
		if (why.endsWith(IS_LEFT + LevelRules.FLOWS_OUT)) return "take it up with break_block and enchantment=silk_touch, which leaves no water" + LevelRules.OR_LEAVE_IT;
		if (why.startsWith(TAKES_NO) || why.endsWith(LevelRules.FLOWS_OUT)) return LevelRules.CLOSE_IT + THEN_AGAIN + LevelRules.OR_LEAVE_IT;
		if (why.equals(LevelRules.carriesOthers())) return LevelRules.BESIDE_HIGHEST + THEN_AGAIN;
		if (why.equals(LAST_WAY) || why.equals(HOLDS_YOU)) return "call goto to a place on the ground beside the lowest of them" + THEN_AGAIN + LevelRules.OR_LEAVE_IT;
		return why.startsWith(BuildRules.NO_WAY) ? LevelRules.getThere(why) + THEN_AGAIN : null;
	}

	/** The next step after a stop that concerns everything that is left, or null after any other. */
	static String whole(Stop stop) {
		if (stop != null && stop.isBreak()) return stop.next(AGAIN);
		return stop == Stop.INVENTORY_FULL ? "put things into a chest or drop some" + THEN_AGAIN : null;
	}
}
