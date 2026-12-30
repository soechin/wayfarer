package wayfarer.core.designs;

import wayfarer.core.nav.PathFinder;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/**
 * The reply of {@code build_design}: that of {@code build}, whose next steps are for an AI that has written the design itself, turned into one for an AI that
 * has only named it.
 *
 * @param name  of the file
 * @param part  the one that was to be built
 * @param parts how many the file has
 * @param saved whether the AI has written the file itself, with {@code write_design}
 */
public record DesignReply(String name, DesignPart part, int parts, boolean saved) {
	private static final String BUILD = "call build again";
	private static final String SAME = " with the same arguments";
	private static final String BUILD_DESIGN = "call build_design again" + SAME;
	/** What {@code build} says when something is where a block goes. */
	private static final String LEAVE_OPEN = ", or leave it there with a line that begins with open at=; then " + BUILD;
	/** What it says to remember this design in place of another one. */
	private static final String THESE_BLOCKS = "with these blocks and only_count=true";
	/** How the reason ends when a part of the design would be above or below the world, or beyond its border. */
	static final String OUTSIDE = "reaches outside the world";

	/** The error when the design would be farther away than any place in the world. */
	public ToolResult tooFar() {
		return outside("the design " + OUTSIDE);
	}

	/**
	 * The reply of {@code build} for this part.
	 *
	 * @param finished whether each of its blocks is there now
	 */
	public ToolResult told(ToolResult reply, boolean finished) {
		if (reply.ok()) return ToolResult.ok(forFile(reply.text()) + "\n" + line(finished));
		boolean isAboutFile = reply.code() == ErrorCode.INVALID_ARGUMENT && !reply.reason().endsWith(PathFinder.TOO_FAR);
		if (!isAboutFile) return new ToolResult(false, forFile(reply.text()), reply.code(), forFile(reply.reason()));
		if (reply.reason().endsWith(OUTSIDE)) return outside(reply.reason());
		return ToolResult.error(reply.code(), part.where() + " of \"" + name + "\": " + reply.reason(), saved ? forWriter(reply.hint()) : Unreadable.forUser(reply.hint()));
	}

	/** The next step when something is wrong with a file that the AI can write again. */
	private static String forWriter(String hint) {
		return "call write_design with the corrected design and replace=true" + (hint == null ? "" : ": " + hint);
	}

	private static ToolResult outside(String reason) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, "give other x, y and z: they are where the point 0,0,0 of the file comes");
	}

	private Kv line(boolean finished) {
		int next = part.number() + 1;
		return Kv.of("design").quote("file", name).put("part", part.number()).put("parts", parts)
			.quote("hint", finished && next <= parts ? "this part is finished; for the next one, call build_design with part=" + next + " and the same design, x, y and z" : null);
	}

	/** The AI cannot add a line to a file of the user, but {@code build} takes any that it writes. */
	private static String forFile(String text) {
		return text.replace(LEAVE_OPEN, "; then " + BUILD_DESIGN + ", or leave it there and go on").replace(BUILD + SAME, BUILD_DESIGN)
			.replace(BUILD, "call build with only what you name as blocks, and after that " + BUILD_DESIGN).replace(THESE_BLOCKS, BUILD_DESIGN);
	}
}
