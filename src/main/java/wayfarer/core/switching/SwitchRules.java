package wayfarer.core.switching;

import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** Which state a click brings a block such as a door or a lever into, when
 * the player must not click on it, and what the replies say. */
public final class SwitchRules {
	/** The kinds of blocks that a click switches, with the words for their states in the order in which clicks go through them. */
	public enum Kind {
		/** A door, trapdoor or fence gate. */
		DOOR(CLOSED, OPEN),
		LEVER("off", ON),
		/** Vanilla: it goes off by itself, and a click on one that is on does nothing ({@code ButtonBlock.useWithoutItem}). */
		BUTTON("off", ON),
		/** How long it holds up a signal. Vanilla: in steps of 2 game ticks ({@code RepeaterBlock.getDelay}). */
		REPEATER("1", "2", "3", "4"),
		/** What it does with the signals from its sides. */
		COMPARATOR("compare", "subtract"),
		/** When it gives a signal. */
		DAYLIGHT_DETECTOR("day", "night");

		private final List<String> states;

		Kind(String... states) {
			this.states = List.of(states);
		}

		/** Those that the AI can ask for. */
		private List<String> wanted() {
			return this == BUTTON ? List.of(ON) : states;
		}

		/**
		 * Whether a click does nothing in adventure mode, unlike on a door. Vanilla: {@code mayBuild} in {@code useWithoutItem} of
		 * {@code RepeaterBlock}, {@code ComparatorBlock} and {@code DaylightDetectorBlock}.
		 */
		public boolean needsBuilding() {
			return this == REPEATER || this == COMPARATOR || this == DAYLIGHT_DETECTOR;
		}

		/** Whether the AI need not say the state. For the others, a call that is made twice would change them once more. */
		private boolean mayLeaveOut() {
			return this == LEVER || this == BUTTON;
		}

		/** The most clicks from one state to another. */
		int maxClicks() {
			return states.size() - 1;
		}

		/** Derived: the most game ticks that it takes to switch such a block: for each click, and for what comes off with it in the end. */
		public int maxTicks() {
			return ClickProgress.MAX_TICKS * maxClicks() + Drops.MAX_TICKS;
		}

		/** What a click makes of a block in this state. */
		public String next(String state) {
			return this == BUTTON ? ON : states.get((states.indexOf(state) + 1) % states.size());
		}
	}

	/** The states of a door. */
	public static final String OPEN = "open";
	public static final String CLOSED = "closed";
	private static final String ON = "on";
	/** How a reply ends when nothing was clicked. */
	private static final String UNCHANGED = " changed=false";

	/** What the blocks are called altogether, for the error when there is none. */
	public static final String KINDS = "door, trapdoor, fence gate, lever, button, repeater, comparator or daylight detector";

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

	/**
	 * The word for the state of such a block.
	 *
	 * @param value what vanilla calls it, as in commands: {@code true} or {@code false}, such as whether a door is open, or the word itself
	 */
	public static String state(Kind kind, String value) {
		return switch (value) {
			case "false" -> kind.states.getFirst();
			case "true" -> kind.states.getLast();
			default -> value;
		};
	}

	/**
	 * Why the block does not take what the AI has said, or null.
	 *
	 * @param wanted the state, or null when it was left out
	 */
	public static ToolResult invalid(Block block, String wanted) {
		boolean mayLeaveOut = block.kind.mayLeaveOut();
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
	 * What an error has to add when the server has confirmed clicks before, but not yet all that it takes.
	 *
	 * @param before  the block before the first click
	 * @param reached the state that it has got to
	 */
	public static String soFar(Block before, String reached) {
		return "; " + before.id + " went from " + before.state + " to " + reached + " before that";
	}

	/**
	 * The answer when the player does not click, because there is no need to, or they cannot or must not; otherwise null.
	 *
	 * @param goes what happens to the player with the click, by the same rules as when the block breaks
	 */
	public static ToolResult answer(Block block, String target, BreakRules.Block goes) {
		if (block.state.equals(target)) return ToolResult.ok(state(block, target) + UNCHANGED);
		if (!block.byHand) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, block.name() + " does not open or close by hand",
				"call goto to walk through a door that has a pressure plate of wood or stone right in front of it; otherwise switch the lever beside it with "
					+ "switch_block, or place one there with place_block first");
		}
		String danger = BreakRules.refusal(goes);
		if (danger == null) return null;
		boolean floor = goes.givesWay() == null && goes.fall() != null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, danger, (floor ? "step off " + block.name() : "go somewhere else")
			+ " with goto first, then call switch_block again");
	}

	/**
	 * The answer when the player has clicked, and the server has the block in the state that the AI wanted.
	 *
	 * @param block as it was before
	 * @param you   where the player is now if they are not where they were, as when it opened under them, or null
	 * @param drops what came off with it, as in {@link wayfarer.core.breaking.Drops#lines}
	 */
	public static ToolResult reply(Block block, String target, String you, List<String> drops) {
		return ToolResult.ok(state(block, target).put("you", you) + (drops.isEmpty() ? "" : "\n" + Section.of(Kv.of("drops"), drops)));
	}

	/** Whether an answer or a reply tells that a click has changed the block, rather than that it was in the state already, or that it is not in it. */
	public static boolean tellsOfChange(ToolResult reply) {
		return reply.ok() && !reply.text().endsWith(UNCHANGED);
	}

	private static Kv state(Block block, String state) {
		return Kv.of("OK").put("block", block.id).put("pos", block.pos).put("state", state);
	}
}
