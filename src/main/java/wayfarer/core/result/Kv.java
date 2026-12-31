package wayfarer.core.result;

import java.util.Locale;

/**
 * Builds one line of space-separated {@code key=value} pairs.
 * Values are written as they are: numbers, ids, positions and single words. Text with spaces only stands between quotes, see {@link #quote}.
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

	/** Text of several words, such as {@code text="north of the river"}. Nothing in it can end the quotes or the line. */
	public Kv quote(String key, String text) {
		return put(key, text == null ? null : '"' + ForeignText.quotable(text) + '"');
	}

	/** A value that tells how much there is of what there can be, such as {@code 12/40}. */
	public static String share(double part, double all) {
		return number(part) + "/" + number(all);
	}

	@Override
	public String toString() {
		return sb.toString();
	}

	private static String value(Object v) {
		return switch (v) {
			case Double d -> number(d);
			case Float f -> number(f);
			default -> String.valueOf(v);
		};
	}

	private static String number(double d) {
		if (d == Math.rint(d) && Math.abs(d) < WHOLE_LIMIT) return Long.toString((long) d);
		return String.format(Locale.ROOT, "%.1f", d);
	}
}
