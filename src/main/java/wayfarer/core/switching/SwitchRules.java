package wayfarer.core.switching;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** Which state a click brings a block such as a door or a lever into, when the player must not click on it, and what the replies say. */
public final class SwitchRules {
	/** The kinds of blocks that a click switches, with the words for their states in the order in which clicks go through them. */
	public enum Kind {
		/** A door, trapdoor or fence gate. */
		DOOR("closed", OPEN),
		LEVER("off", ON),
		/** Vanilla: it goes off by itself, and a click on one that is on does nothing ({@code ButtonBlock.useWithoutItem}). */
		BUTTON("off", ON);

		private final List<String> states;

		Kind(String... states) {
			this.states = List.of(states);
		}

		/** Those that the AI can ask for. */
		private List<String> wanted() {
			return this == BUTTON ? List.of(ON) : states;
		}

		/** What a click makes of a block in this state. */
		private String next(String state) {
			return this == BUTTON ? ON : states.get((states.indexOf(state) + 1) % states.size());
		}
	}

	private static final String OPEN = "open";
	private static final String ON = "on";

	/** What the blocks are called altogether, for the error when there is none. */
	public static final String KINDS = "door, trapdoor, fence gate, lever or button";

	/**
	 * A block that a click switches, as it is now.
	 *
	 * @param id     such as {@code oak_door}
	 * @param pos    where it is, as in replies
	 * @param state  one of those of its kind
	 * @param byHand whether a click does anything to it, unlike to an iron door
	 */
	public record Block(String id, String pos, Kind kind, String state, boolean byHand) {
		private String name() {
			return id + " at " + pos;
		}
	}

	private SwitchRules() {
	}

	/** The state with that name of a kind that is either on or not, such as open. */
	public static String state(Kind kind, boolean on) {
		return kind.states.get(on ? 1 : 0);
	}

	/**
	 * Why the block does not take what the AI has said, or null. A door has to be told, because a call that is made twice would close it again.
	 *
	 * @param wanted the state, or null when it was left out
	 */
	public static ToolResult invalid(Block block, String wanted) {
		boolean mayLeaveOut = block.kind != Kind.DOOR;
		if (wanted == null ? mayLeaveOut : block.kind.wanted().contains(wanted)) return null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT,
			wanted == null ? "state is missing for " + block.name() + ", which is " + block.state + " now" : block.name() + " does not take the state " + wanted,
			"give the state " + String.join(" or ", block.kind.wanted()) + (mayLeaveOut ? ", or leave it out" : "")
				+ (block.kind == Kind.BUTTON ? "; a button goes off by itself" : ""));
	}

	/** The state that the AI wants, or the one that a click brings when it has not said. */
	public static String target(Block block, String wanted) {
		return wanted != null ? wanted : block.kind.next(block.state);
	}

	/** What the player does, such as {@code switching oak_door at 1,2,3 to open}. */
	public static String doing(Block block, String target) {
		return "switching " + block.name() + " to " + target;
	}

	/**
	 * The answer when the player does not click, because there is no need to, or they cannot or must not; otherwise null.
	 *
	 * @param fall what is bad about their fall if the block opens under them, such as {@code onto lava at 1,2,3}, or null
	 */
	public static ToolResult answer(Block block, String target, String fall) {
		if (block.state.equals(target)) return reply(block, false);
		if (!block.byHand) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, block.name() + " does not open or close by hand",
				"it takes a redstone signal: switch a button or lever beside it, or step on a pressure plate beside it");
		}
		if (fall == null || !target.equals(OPEN)) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "you would fall " + fall, "step off " + block.name() + " first");
	}

	/**
	 * The answer when the block is in the state that the AI wanted.
	 *
	 * @param changed whether it was in another one before
	 */
	public static ToolResult reply(Block block, boolean changed) {
		return ToolResult.ok(Kv.of("OK").put("block", block.id).put("pos", block.pos).put("state", block.state).put("changed", changed ? null : false));
	}
}
