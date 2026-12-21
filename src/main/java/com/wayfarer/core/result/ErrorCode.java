package com.wayfarer.core.result;

/**
 * Error codes returned to the AI. {@link #hint()} is the usual next step; a tool may give a more specific one.
 */
public enum ErrorCode {
	INVALID_ARGUMENT(null),
	/** The game did not answer in time. */
	TIMEOUT("try again"),
	/** A bug in the mod, not a mistake by the AI. */
	INTERNAL("try another approach");

	private final String hint;

	ErrorCode(String hint) {
		this.hint = hint;
	}

	/** The default next step, or null if there is none. */
	public String hint() {
		return hint;
	}
}
