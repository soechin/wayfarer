package wayfarer.core.writing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** Whether the player can write on a sign, and what the replies say. */
public final class SignRules {
	private static final String ANOTHER = "place another sign with place_block, and write on that";

	private SignRules() {
	}

	/** The name of the side to write on: the one that the AI asks for, or the one that the player stands before, if it can be seen. */
	public static String side(SignView sign, WriteOrder order) {
		if (order.side() != null) return order.side();
		return sign.side(sign.facing()) == null ? sign.sides().getFirst().name() : sign.facing();
	}

	/**
	 * The reply when there is nothing to do, or null: why the player cannot write there, or that the text is there already.
	 *
	 * @param lines those that are to be there
	 */
	public static ToolResult answer(SignView sign, WriteOrder order, List<String> lines) {
		String name = side(sign, order);
		String its = "the " + name + " of the " + sign.kind() + " at " + sign.pos();
		SignSide side = sign.side(name);
		if (side == null) return notAllowed("nobody can see " + its + ", which is flat on a wall", "leave out side to write on its front");
		if (side.lines().equals(lines)) return ToolResult.ok(reply(sign, name).put("already", true).quote("text", text(lines)));
		if (sign.waxed()) return notAllowed("the " + sign.kind() + " at " + sign.pos() + " is waxed, so nobody can write on it", ANOTHER);
		if (!name.equals(sign.facing())) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, its + " faces " + side.faces() + ", and you do not stand before it",
				NextStep.from("a place to the " + side.faces() + " of it"));
		}
		if (!side.plain()) return notAllowed(its + " has a text that only commands can change", ANOTHER);
		if (side.isEmpty() || order.replace()) return null;
		return notAllowed(its + " has a text already",
			"call read_text to read it; when you have written it yourself, or the user wants it changed, call write_text again with replace=true, otherwise " + ANOTHER);
	}

	/**
	 * The reply when the server has confirmed the text.
	 *
	 * @param now   the sign as the server has it
	 * @param name  of the side that was written on
	 * @param lines those that were to be there. A server can change them, such as bad words
	 */
	public static ToolResult written(SignView now, String name, List<String> lines) {
		List<String> there = now.lines(name);
		return ToolResult.ok(reply(now, name).put("altered", there.equals(lines) ? null : true).quote("text", text(there)));
	}

	private static Kv reply(SignView sign, String side) {
		return Kv.of("OK").put("sign", sign.kind()).put("pos", sign.pos()).put("side", side);
	}

	private static String text(List<String> lines) {
		return Reading.inOneLine(String.join("\n", lines));
	}

	private static ToolResult notAllowed(String reason, String hint) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint);
	}
}
