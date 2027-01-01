package wayfarer.core.notes;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ForeignText;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** What the AI has written down in one world to read it again after a restart: texts, each with a name. In the order of the names. */
public final class Notes {
	public static final Notes NONE = new Notes(Collections.emptySortedMap());
	/** Design choice: room for a name such as {@code furnace_with_iron_at_home}. Cost: a longer one has to be shortened. */
	public static final int MAX_NAME = 32;
	/** Design choice, as in BlockAgent: enough for a place and what is there. Cost: for more, the AI needs a second note. */
	public static final int MAX_TEXT = 500;
	/**
	 * Design choice: the longest reply that lists them all, which the AI reads after every start. It is room for 15 notes of the full length,
	 * or for 60 of a hundred characters. Cost: with more to tell, the AI has to shorten or remove some; and reading all of it takes about
	 * 2000 tokens in English, an estimate with four letters for each that was not measured.
	 */
	public static final int MAX_TOTAL = 8000;
	/** Design choice: how many of the longest notes an error names when all together are too long. Cost: to choose among the others, the AI has to read them all. */
	private static final int MOST_NAMED = 5;
	/** Nothing in a name can look like another part of the reply, or lead to another place in the file or on the disk. */
	private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

	private final SortedMap<String, String> texts;

	private Notes(SortedMap<String, String> texts) {
		this.texts = texts;
	}

	/**
	 * Why there are no notes where the player is, or null if there are.
	 *
	 * @param known whether the world can be told from others
	 */
	public static ToolResult placeRefusal(boolean inWorld, boolean known) {
		if (!inWorld) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		return known ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"the game does not say which server this is, so its notes could not be found again", "go on without notes");
	}

	/**
	 * Why the AI cannot write this, or null if it can.
	 *
	 * @param text null to remove the note
	 */
	public ToolResult refusal(String name, String text) {
		if (!NAME.matcher(name).matches()) {
			return invalid("a name has only small letters from a to z, digits and _", "write one such as bed or iron_mine");
		}
		if (length(name) > MAX_NAME) return invalid("the name has " + length(name) + " characters, and at most " + MAX_NAME + " are allowed", "shorten it");
		if (text == null) {
			return texts.containsKey(name) ? null : invalid("there is no note " + name + " to remove", "call read_notes to see which there are, or add text to write one");
		}
		int length = length(ForeignText.quotable(text));
		if (length == 0) return invalid("the text has nothing that can be seen", "leave it out to remove the note");
		if (length > MAX_TEXT) {
			return invalid("the text has " + length + " characters, and at most " + MAX_TEXT + " are allowed", "shorten it, or make two notes of it");
		}
		int total = length(with(name, text).describe());
		return total <= MAX_TOTAL ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"all notes together would have " + total + " characters, and at most " + MAX_TOTAL + " are allowed; the longest others are " + longestBesides(name),
			"shorten or remove some of these or of the others with write_note, then call it again; read_notes gives their texts");
	}

	/** The names of the longest notes, each with how many characters its text has. */
	private String longestBesides(String name) {
		return texts.entrySet().stream().filter(note -> !note.getKey().equals(name)).sorted(Comparator.comparingInt(note -> -length(note.getValue()))).limit(MOST_NAMED)
			.map(note -> note.getKey() + "=" + length(note.getValue())).collect(Collectors.joining(", "));
	}

	/**
	 * These notes with another one, or with a new text for one of them. What the text loses is told at {@link ForeignText#quotable}.
	 *
	 * @param text null to remove the note
	 */
	public Notes with(String name, String text) {
		SortedMap<String, String> changed = new TreeMap<>(texts);
		if (text == null) changed.remove(name);
		else changed.put(name, ForeignText.quotable(text));
		return new Notes(changed);
	}

	/** Each name with its text. */
	public SortedMap<String, String> texts() {
		return Collections.unmodifiableSortedMap(texts);
	}

	public int count() {
		return texts.size();
	}

	/** How many there are, then a line for each. */
	public String describe() {
		List<String> lines = texts.entrySet().stream().map(note -> Kv.of("note").put("name", note.getKey()).quote("text", note.getValue()).toString()).toList();
		return Section.of(Kv.of("OK").put("n", count()), lines);
	}

	/** Letters that take two characters in Java count once. */
	private static int length(String text) {
		return text.codePointCount(0, text.length());
	}

	private static ToolResult invalid(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
