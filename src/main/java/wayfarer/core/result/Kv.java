package wayfarer.core.result;

import java.util.Locale;

/**
 * Builds one line of space-separated {@code key=value} pairs.
 * Values containing whitespace, quotes, {@code |}, {@code =} or {@code \}, and empty values, are written as JSON strings.
 * Null values are skipped so callers do not have to check optional fields.
 */
public final class Kv {
	/**
	 * Design choice: whole numbers below this print without a fraction. It is far above any block coordinate (the
	 * world border is at most 29,999,984) and far below where a double stops holding every integer. Cost: whole
	 * numbers this large print as {@code 1000000000.0}.
	 */
	static final double WHOLE_LIMIT = 1e9;
	private final StringBuilder sb = new StringBuilder();

	private Kv() {
	}

	/** Starts with a bare word such as {@code OK}. */
	public static Kv of(String head) {
		Kv kv = new Kv();
		kv.sb.append(head);
		return kv;
	}

	public Kv put(String key, Object value) {
		if (value == null) return this;
		sb.append(' ').append(key).append('=').append(value(value));
		return this;
	}

	@Override
	public String toString() {
		return sb.toString();
	}

	static String value(Object v) {
		String s = switch (v) {
			case Double d -> number(d);
			case Float f -> number(f);
			default -> String.valueOf(v);
		};
		return needsQuote(s) ? quote(s) : s;
	}

	private static String number(double d) {
		if (d == Math.rint(d) && Math.abs(d) < WHOLE_LIMIT) return Long.toString((long) d);
		return String.format(Locale.ROOT, "%.1f", d);
	}

	static boolean needsQuote(String s) {
		if (s.isEmpty()) return true;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (Character.isWhitespace(c) || c == '"' || c == '|' || c == '=' || c == '\\') return true;
		}
		return false;
	}

	/** A JSON string: double quotes, with quotes, backslashes and control characters escaped. */
	static String quote(String s) {
		StringBuilder q = new StringBuilder(s.length() + 2).append('"');
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"' -> q.append("\\\"");
				case '\\' -> q.append("\\\\");
				case '\n' -> q.append("\\n");
				case '\r' -> q.append("\\r");
				case '\t' -> q.append("\\t");
				default -> {
					if (c < 0x20) q.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
					else q.append(c);
				}
			}
		}
		return q.append('"').toString();
	}
}
