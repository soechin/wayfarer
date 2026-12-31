package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * What is remembered of buildings in the world that the player is in.
 *
 * @param building the unfinished one, or null
 * @param refusal  why there is none to go on with; null when there is one
 */
public record Remembered(Unfinished building, ToolResult refusal) {
	/** How the line about it in {@code get_status} begins. */
	static final String LINE = "unfinished_build";
	public static final Remembered NOTHING = new Remembered(null,
		ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no unfinished building is remembered in this world", "to begin one, call build with blocks"));

	public static Remembered of(Unfinished building) {
		return building == null ? NOTHING : new Remembered(building, null);
	}

	/** There may be one, but it cannot be read. */
	public static Remembered unreadable(String reason, String hint) {
		return new Remembered(null, ToolResult.error(ErrorCode.NOT_READ, reason, hint));
	}

	/**
	 * The line for {@code get_status}, or null when there is nothing to tell.
	 *
	 * @param carried how many the player has of an item
	 */
	public String line(ToIntFunction<String> carried) {
		if (building != null) return building.line(carried);
		return refusal.code() == ErrorCode.NOT_READ ? Kv.of(LINE).put("unreadable", true).quote("hint", "call build without blocks: the error says what to do").toString() : null;
	}

	/** The helper blocks that are still there of the building, each with its id, for a player in the dimension with the id {@code here}. */
	public Map<Pos, String> helpers(String here) {
		return building == null || !building.dimension().equals(here) ? Map.of() : building.helpers();
	}

	/**
	 * The reply when blocks were taken down, with a line about the building when some of them were a part of it: it stays remembered. An error stays as it is,
	 * because the AI calls again.
	 *
	 * @param dimension id of the one in which they were
	 */
	public ToolResult addTo(ToolResult reply, String dimension, Set<Pos> gone) {
		return reply.ok() && building != null && building.isIn(dimension, gone) ? ToolResult.ok(reply.text() + "\n" + building.stillThere()) : reply;
	}
}
