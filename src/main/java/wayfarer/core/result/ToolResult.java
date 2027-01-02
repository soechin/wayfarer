package wayfarer.core.result;

/**
 * What a tool returns to the AI.
 * Success: text written by the tool. Failure: one line {@code ERR <CODE> | <reason> | hint=<next>}.
 *
 * @param reason  of an error, for an action that has to say it in other words because this was only a part of it; otherwise null
 * @param picture what a success shows beside its text, or null
 */
public record ToolResult(boolean ok, String text, ErrorCode code, String reason, Picture picture) {
	private static final String HINT = " | hint=";

	public static ToolResult ok(String text) {
		return ok(text, null);
	}

	public static ToolResult ok(String text, Picture picture) {
		return new ToolResult(true, text, null, null, picture);
	}

	public static ToolResult ok(Kv kv) {
		return ok(kv.toString());
	}

	/** Uses the error code's default hint. */
	public static ToolResult error(ErrorCode code, String reason) {
		return error(code, reason, null);
	}

	/**
	 * @param reason one short English sentence
	 * @param hint   the next step; null uses {@link ErrorCode#hint()}, blank gives none
	 */
	public static ToolResult error(ErrorCode code, String reason, String hint) {
		if (reason == null || reason.isBlank()) throw new IllegalArgumentException("reason must not be blank");
		String h = hint == null ? code.hint() : hint.isBlank() ? null : hint;
		String why = oneLine(reason);
		return new ToolResult(false, beforeHint(code, why) + (h == null ? "" : HINT + oneLine(h)), code, why, null);
	}

	/** The same error with {@code more} at the end of its reason. A success stays as it is. */
	public ToolResult adding(String more) {
		if (ok) return this;
		return new ToolResult(false, beforeHint(code, reason + more) + text.substring(beforeHint(code, reason).length()), code, reason + more, null);
	}

	/** The same success with {@code more} on a line below its text. */
	public ToolResult followedBy(String more) {
		return ok(text + "\n" + more, picture);
	}

	/** The next step that an error names, or null when there is none. */
	public String hint() {
		int before = ok ? text.length() : beforeHint(code, reason).length();
		return before == text.length() ? null : text.substring(before + HINT.length());
	}

	private static String beforeHint(ErrorCode code, String reason) {
		return "ERR " + code.name() + " | " + reason;
	}

	private static String oneLine(String s) {
		return s.strip().replace("\r", " ").replace("\n", " ");
	}
}
