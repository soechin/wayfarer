package wayfarer.core.mining;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * What the AI is told of the blocks of a vein or a tree when a call is over.
 *
 * @param all  how many blocks there were at first
 * @param left those that are still there
 */
public record MineReport(Lode lode, int all, List<Left> left) {
	/** The way that is dug by then stays, and the next call begins at its end. */
	private static final String GO_ON = "call mine again with the same x, y, z and count; it goes on from where you are now";
	private static final String PICK_ANOTHER = "pick another block; from here, another call for this one ends in the same way";

	private static final String SAME_BLOCK = "call mine again with the same x, y, z and count";
	/** {@code goto} opens doors and finds longer ways, and a way to ore can take blocks to place as well. */
	private static final String GO_BESIDE = "call goto to a place beside it, ";
	private static final String MAKE_PATH = "and make_path when goto finds no way, ";
	private static final String THEN_AGAIN = "then " + SAME_BLOCK + "; when that fails too, pick another block";
	private static final String GET_BLOCKS = "get " + MineRules.PILLAR + ", then " + SAME_BLOCK;
	/** The block that the AI has named can be gone by then. */
	private static final String THE_REST = "call mine again with the x, y and z of one of the blocks under left";
	private static final String HIGHER_UP = "get " + MineRules.PILLAR + ", then " + THE_REST;

	/** @param why what keeps it there, or null if it was not its turn yet */
	public record Left(Pos pos, String why, Outlook outlook) {
	}

	/** What becomes of a block that is left when the AI calls again from where the player is now. */
	public enum Outlook {
		/** It would be tried next. */
		OPEN,
		/** It was given up after some tries, and another one may do it. */
		UNSURE,
		/** The same would keep it there, such as lava beside it. */
		SAME,
		/** The call has found no way to it, which another tool may find. */
		NO_WAY,
		/** It is a log for which the player carries too few blocks to stand on. */
		HIGHER
	}

	/**
	 * What else there is to say.
	 *
	 * @param pos     where the player is
	 * @param torches how many the player has put up, or null for none
	 * @param slow    what comes of digging without the right tool, as {@link Amount#slow} tells it, or null
	 * @param got     a line for each kind of item that has come into the inventory
	 * @param lying   a line for each kind of item that still lies there
	 */
	public record Scene(Pos pos, Integer torches, String slow, List<String> got, List<String> lying) {
	}

	private int mined() {
		return all - left.size();
	}

	/**
	 * @param count how many the AI wanted
	 * @param stop  why no further block was begun, or null if there was nothing more to do
	 */
	public ToolResult told(int count, Stop stop, Scene scene) {
		if (mined() == 0) return nothing(stop, scene.pos());
		Stop tooFew = mined() < count ? Stop.NO_MORE : null;
		Stop why = left.isEmpty() || stop == null ? tooFew : stop;
		StringBuilder text = new StringBuilder(Kv.of("OK").put("mined", lode.name()).put("n", mined()).put("left", left.isEmpty() ? null : left.size())
			.put("stopped", why == null ? null : why.word()).put("pos", text(scene.pos())).put("torches", scene.torches())
			.quote("slow", scene.slow()).quote("hint", why == null ? null : next(why)).toString());
		text.append('\n').append(Section.of(Kv.of("got").put("none", scene.got().isEmpty() ? true : null), scene.got()));
		if (!left.isEmpty()) text.append('\n').append(Section.of(Kv.of("left"), leftLines()));
		if (!scene.lying().isEmpty()) text.append('\n').append(Section.of(Kv.of("drops"), scene.lying()));
		return ToolResult.ok(text.toString());
	}

	/** What the AI does when it wants more than it has got, or when the call was over before the vein or the tree was. */
	private String next(Stop why) {
		return why == Stop.NO_MORE && left.stream().anyMatch(block -> block.outlook() == Outlook.HIGHER) ? HIGHER_UP : why.next(THE_REST);
	}

	/** The error when not a single one was mined, with what kept the first one there. When only the time was over, that is what the AI has to know. */
	private ToolResult nothing(Stop stop, Pos pos) {
		String none = "could not mine any " + lode.name() + ": ";
		String here = "; you are at " + text(pos);
		Left next = left.stream().filter(block -> block.outlook() == Outlook.OPEN).min(Comparator.comparingDouble(block -> pos.straight(block.pos()))).orElse(null);
		if (stop != null && stop.isBreak() && next != null) {
			long distance = Math.round(pos.straight(next.pos()));
			return ToolResult.error(ErrorCode.NOT_MINED, none + stop.reason() + here + ", and the nearest " + lode.name() + " is " + distance
				+ (distance == 1 ? " block" : " blocks") + " away at " + text(next.pos()), stop.next(GO_ON));
		}
		Left kept = left.stream().filter(block -> block.why() != null).findFirst().orElse(null);
		String why = kept != null ? kept.why() : stop == null ? "it was not reached" : stop.reason();
		return ToolResult.error(ErrorCode.NOT_MINED, none + why + here, kept == null ? stop == null ? null : stop.next(SAME_BLOCK) : switch (kept.outlook()) {
			case SAME -> PICK_ANOTHER;
			case NO_WAY -> GO_BESIDE + (lode.tree() ? "" : MAKE_PATH) + THEN_AGAIN;
			case HIGHER -> GET_BLOCKS;
			case OPEN, UNSURE -> null;
		});
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; mined " + mined() + " of " + all + " " + lode.name() + " so far");
	}

	/** One line for all that are left for the same reason. */
	private List<String> leftLines() {
		Map<String, List<Left>> reasons = new LinkedHashMap<>();
		for (Left block : left) reasons.computeIfAbsent(block.why(), _ -> new ArrayList<>()).add(block);
		List<String> lines = new ArrayList<>();
		reasons.forEach((why, blocks) -> {
			List<String> places = blocks.stream().limit(NearbyList.MAX_EACH).map(block -> text(block.pos())).toList();
			lines.add(Kv.of(lode.name()).put("n", blocks.size() > 1 ? blocks.size() : null).put("pos", places.getFirst())
				.put("others", places.size() > 1 ? places.stream().skip(1).collect(Collectors.joining(";")) : null).quote("why", why).toString());
		});
		return lines;
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
