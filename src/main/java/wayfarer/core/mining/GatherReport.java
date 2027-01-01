package wayfarer.core.mining;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

/**
 * What the AI is told when a call is over that has dug for one kind of block, see {@link GatherRules}.
 *
 * @param kind  id of the block
 * @param count how many the AI wanted
 * @param mined how many the player has taken
 */
public record GatherReport(String kind, int count, int mined) {
	private static final String AGAIN = "call mine again with the same block";
	/**
	 * @param stop why no further block was begun, which the AI is told when there are too few; null only if there are enough
	 * @param next the nearest place farther away than {@link GatherRules#NEAR} where the player can begin to dig more, or null if none was found or looked for
	 */
	public ToolResult told(Stop stop, MineReport.Scene scene, Pos next) {
		if (mined == 0) return nothing(stop, scene.pos(), next);
		StringBuilder text = new StringBuilder(Kv.of("OK").put("mined", kind).put("n", mined).put("stopped", mined < count ? stop.word() : null)
			.put("pos", text(scene.pos())).put("torches", scene.torches()).quote("slow", scene.slow())
			.put("nearest", next == null ? null : text(next)).put("dist", next == null ? null : distance(scene.pos(), next))
			.quote("hint", mined >= count ? null : stop == Stop.NONE_NEAR && next == null ? elsewhere() : stop.next(AGAIN)).toString());
		text.append('\n').append(Section.of(Kv.of("got").put("none", scene.got().isEmpty() ? true : null), scene.got()));
		if (!scene.lying().isEmpty()) text.append('\n').append(Section.of(Kv.of("drops"), scene.lying()));
		return ToolResult.ok(text.toString());
	}

	private ToolResult nothing(Stop stop, Pos pos, Pos next) {
		String none = "could not mine any " + kind + ": " + stop.reason();
		if (stop != Stop.NONE_NEAR) return ToolResult.error(ErrorCode.NOT_MINED, none, stop.next(AGAIN));
		if (next == null) {
			return ToolResult.error(ErrorCode.NOT_MINED, none + ", and none farther away", elsewhere());
		}
		return ToolResult.error(ErrorCode.NOT_MINED, none + "; the nearest place to dig some is " + text(next) + ", " + distance(pos, next) + " blocks away",
			"call goto with x=" + next.x() + " y=" + next.y() + " z=" + next.z() + ", then call mine again");
	}

	private String elsewhere() {
		return "call find_blocks with blocks=" + kind + " to see where there is some, then goto to a place beside it, and make_path when goto finds no way; then call"
			+ " mine again";
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; mined " + mined + " " + kind + " so far");
	}

	private static long distance(Pos pos, Pos next) {
		return Math.round(pos.straight(next));
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
