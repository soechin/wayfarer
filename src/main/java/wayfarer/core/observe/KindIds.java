package wayfarer.core.observe;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.Arrays;
import java.util.List;

/** The kinds that the AI looks for, of blocks or of mobs, as a list of ids. */
public final class KindIds {
	/** Design choice: enough for four ores, each in stone and in deepslate. Cost: for more kinds the AI has to call again. */
	public static final int MAX = 8;

	private KindIds() {
	}

	/** Reads a text such as {@code iron_ore, minecraft:deepslate_iron_ore}: the ids without {@code minecraft:}, each of them once. */
	public static List<String> parse(String text) {
		return Arrays.stream(text.split(",")).map(id -> id.strip().replaceFirst("^minecraft:", "")).filter(id -> !id.isEmpty()).distinct().toList();
	}

	/**
	 * The reply to a search.
	 *
	 * @param first   its first line
	 * @param lines   one for each kind that there is
	 * @param what    what they are kinds of, such as {@code blocks}
	 * @param missing the kinds of which there is none
	 */
	public static ToolResult found(Kv first, List<String> lines, String what, List<String> missing) {
		String found = Section.of(first, lines);
		return ToolResult.ok(missing.isEmpty() ? found : found + "\n" + Kv.of("not_found").put(what, String.join(",", missing)));
	}

	/**
	 * Why the AI cannot look for that many, or null if it can.
	 *
	 * @param what    what one of them is, such as {@code block}
	 * @param example ids as they are to be given
	 */
	static ToolResult refusal(int kinds, String what, String example) {
		if (kinds == 0) return refused("no " + what + " is named", "give ids such as " + example);
		return kinds <= MAX ? null : refused("these are " + kinds + " kinds of " + what + "s", "name at most " + MAX + " in one call, and the others in the next");
	}

	static ToolResult refused(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
