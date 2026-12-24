package wayfarer.core.result;

import java.util.regex.Pattern;

/**
 * Text that somebody else wrote, such as the name of an item, or that the AI wrote at another time, for a {@link Kv}. In it nothing is left
 * that could look like another part of the reply.
 */
public final class ForeignText {
	/**
	 * Vanilla: the longest name that an anvil gives ({@code AnvilMenu.MAX_NAME_LENGTH}). Cost: of a longer one, which only commands give, the
	 * AI is told no more than that.
	 */
	static final int MAX_LENGTH = 50;
	/**
	 * What counts as a letter or an accent but shows nothing, so that a name could look empty or carry a text that only the AI reads. From
	 * Unicode: those that are to be ignored where they cannot be drawn (Default_Ignorable_Code_Point), and by their names two blank
	 * hieroglyphs and the filler of the Khitan script (U+13441, U+13442, U+16FE4). Cost: a letter for which such a character picks a rare form
	 * is followed by {@code _}.
	 */
	private static final String UNSEEN = "\\x{34F}\\x{115F}\\x{1160}\\x{17B4}\\x{17B5}\\x{180B}-\\x{180F}\\x{3164}\\x{FE00}-\\x{FE0F}\\x{FFA0}"
		+ "\\x{13441}\\x{13442}\\x{16FE4}\\x{E0100}-\\x{E01EF}";
	/**
	 * Design choice: letters of every script with their accents, digits, and the marks that names often have stay as they are. Spaces, line
	 * breaks, signs such as {@code =}, and what cannot be seen do not. Cost: names that differ only in these read the same.
	 */
	private static final Pattern OTHER = Pattern.compile("[[^\\p{L}\\p{M}\\p{N}'.!?-]" + UNSEEN + "]+");
	private static final String GAP = "_";
	/** Characters that are there but not seen, other than spaces: also those that change the direction of writing, and halves of characters. */
	private static final Pattern HIDDEN = Pattern.compile("[\\p{Cf}\\p{Cs}\\p{Co}\\p{Cn}" + UNSEEN + "]+");
	/** Also line breaks and other control characters. */
	private static final Pattern SPACES = Pattern.compile("[\\p{Z}\\p{Cc}]+");

	/**
	 * Quotation marks, and what an AI could take for one. From Unicode: what it calls easy to confuse with {@code "} (confusables.txt) but for a
	 * letter of Yiddish (U+5F2), and by their names the low one, three of Chinese and Japanese, and two ornaments. Cost: a text that somebody
	 * has set with care loses them.
	 */
	private static final Pattern QUOTES = Pattern.compile("[\"\\x{2BA}\\x{2DD}\\x{2EE}\\x{2F6}\\x{5F4}\\x{1CD3}\\x{201C}-\\x{201F}\\x{2033}\\x{2036}"
		+ "\\x{275D}\\x{275E}\\x{3003}\\x{301D}-\\x{301F}\\x{FF02}]");

	/**
	 * Backslashes at the end, with those that Unicode calls the same (NFKC). In many languages {@code \"} is a quotation mark within a text, so an
	 * AI could take the text to go on up to the next one. Cost: the last sign of such a text is another one. All others stay, because no quotation
	 * mark comes after them.
	 */
	private static final Pattern LAST_BACKSLASHES = Pattern.compile("[\\\\\\x{FE68}\\x{FF3C}]+\\z");

	private ForeignText() {
	}

	/** Such as {@code Bob's_sword}; {@code _} when nothing of it can be written. */
	public static String word(String text) {
		String start = text.substring(0, text.offsetByCodePoints(0, Math.min(MAX_LENGTH, text.codePointCount(0, text.length()))));
		String word = OTHER.matcher(start.strip()).replaceAll(GAP);
		return word.isEmpty() ? GAP : word;
	}

	/**
	 * The same text in one line, fit to stand between quotes: line breaks become spaces, {@code "} and what looks like it become {@code '},
	 * backslashes at the end become {@code /}, and what cannot be seen is left out. Can be empty.
	 */
	public static String quotable(String text) {
		String line = SPACES.matcher(HIDDEN.matcher(text).replaceAll("")).replaceAll(" ").strip();
		return LAST_BACKSLASHES.matcher(QUOTES.matcher(line).replaceAll("'")).replaceAll("/");
	}
}
