package wayfarer.core.result;

import java.util.regex.Pattern;

/**
 * Text that somebody else wrote, such as the name of an item, as one word for a {@link Kv}. In it nothing is left that could look like
 * another part of the reply.
 */
public final class ForeignText {
	/**
	 * Vanilla: the longest name that an anvil gives ({@code AnvilMenu.MAX_NAME_LENGTH}). Cost: of a longer one, which only commands give, the
	 * AI is told no more than that.
	 */
	static final int MAX_LENGTH = 50;
	/**
	 * Design choice: letters of every script with their accents, digits, and the marks that names often have stay as they are. Spaces, line
	 * breaks, signs such as {@code =}, and what cannot be seen do not. Cost: names that differ only in these read the same.
	 */
	private static final Pattern OTHER = Pattern.compile("[^\\p{L}\\p{M}\\p{N}'.!?-]+");
	private static final String GAP = "_";

	private ForeignText() {
	}

	/** Such as {@code Bob's_sword}; {@code _} when nothing of it can be written. */
	public static String word(String text) {
		String start = text.substring(0, text.offsetByCodePoints(0, Math.min(MAX_LENGTH, text.codePointCount(0, text.length()))));
		String word = OTHER.matcher(start.strip()).replaceAll(GAP);
		return word.isEmpty() ? GAP : word;
	}
}
