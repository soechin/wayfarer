package wayfarer.client.tools;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

/** Lets one call at a time work at buildings and their ground, from its beginning to its end and not only while the player does something for it. */
final class BuildingSite {
	/** What the call is doing that works now, or null. */
	private static final AtomicReference<String> WORKING = new AtomicReference<>();

	private BuildingSite() {
	}

	/**
	 * Answers what the call answers, or that another one is at work.
	 *
	 * @param doing what this one is doing, such as {@code building}, for the others
	 */
	static ToolResult alone(String doing, Callable<ToolResult> call) throws Exception {
		String other = WORKING.compareAndExchange(null, doing);
		if (other != null) return ToolResult.error(ErrorCode.BUSY, "already " + other);
		try {
			return call.call();
		} finally {
			WORKING.set(null);
		}
	}
}
