package wayfarer.core.building;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * What is left when a call is over that works on many blocks, with the next step.
 *
 * @param left  the blocks that are not as they should be
 * @param stop  why no further block was begun, or null if there was nothing more to do
 * @param code  the error when nothing was done at all
 * @param whole the next step after a stop that concerns everything that is left, or null after any other
 * @param hints tells the next step for a reason why a block stays, or null when there is no special one
 */
public record Rest(List<BlockLines.Block> left, Stop stop, ErrorCode code, String whole, UnaryOperator<String> hints) {
	/** How many there are, or null for none. */
	public Integer count() {
		return left.isEmpty() ? null : left.size();
	}

	/** Why the call has ended too early, or null. */
	public String stopped() {
		return left.isEmpty() || stop == null ? null : stop.word();
	}

	/** The next step: for all of it after a stop that concerns it all, otherwise for the first block that something keeps there. Null when none is left. */
	public String next() {
		if (left.isEmpty()) return null;
		if (whole != null) return whole;
		String hint = why() == null ? null : hints.apply(why());
		return hint == null ? code.hint() : hint;
	}

	/** What keeps the first of them there for which there is something to say, or null. */
	private String why() {
		return left.stream().map(BlockLines.Block::why).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/**
	 * The error when nothing was done, with what kept the first one there, and all others that stay for the same reason.
	 *
	 * @param nothing what was not done, such as {@code nothing was dug}
	 * @param pos     where the player is
	 */
	public ToolResult nothing(String nothing, String pos, List<BlockLines.Block> helpers) {
		String kept = whole == null ? why() : null;
		String why = stop == null ? ": none of them was reached" : ": " + stop.reason();
		if (kept != null) {
			// Without its place, the AI does not know which of the blocks the reason is about.
			List<String> lines = BlockLines.of(left);
			why = (lines.size() == 1 ? ": " : ", such as ") + BlockLines.of(left.stream().filter(block -> kept.equals(block.why())).toList()).getFirst();
		}
		return ToolResult.error(code, nothing + ", and " + left.size() + (left.size() == 1 ? " block is" : " blocks are") + " left" + why + "; you are at " + pos
			+ BlockLines.helpers(helpers), next());
	}
}
