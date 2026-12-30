package wayfarer.core.designs;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** There is a file, or a text for one, but nobody can build what is in it. The message says what is wrong with it, and in which line. */
public final class Unreadable extends Exception {
	private static final long serialVersionUID = 1L;
	private final String hint;

	/** @param hint what whoever writes the file can do about it, or null */
	public Unreadable(String reason, String hint) {
		super(reason);
		this.hint = hint;
	}

	/** The error for a call that needs the file. */
	public ToolResult error(String name) {
		return ToolResult.error(ErrorCode.NOT_READ, "the design \"" + name + "\" cannot be read: " + getMessage(), forUser(hint));
	}

	/** The error for a call that wants to write the file: whoever has written the text can correct it. */
	public ToolResult refusal() {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, getMessage(), hint);
	}

	/** The next step when something is wrong with a file that the user has made or changed. */
	static String forUser(String hint) {
		return "tell the user, who can change the file" + (hint == null ? "" : ": " + hint);
	}
}
