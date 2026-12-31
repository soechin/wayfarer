package wayfarer.core.fishing;

import wayfarer.core.items.Arrivals;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

/** What one call has caught so far. */
public final class Catches {
	private final Arrivals items = new Arrivals();
	private boolean treasure = true;

	/** Whether there can be treasure where the next ones come from. */
	public void treasure(boolean possible) {
		treasure = possible;
	}

	/** Each catch, once it is known what became of it. */
	public Arrivals items() {
		return items;
	}

	/**
	 * The reply when the player has fished as long as they could.
	 *
	 * @param uses    how often the rod can still be used, or null if it does not wear out or there is none any more
	 * @param stopped why that was not until there were enough, or null
	 * @param next    what the AI does then, or null
	 */
	ToolResult told(Integer uses, String stopped, String next) {
		return ToolResult.ok(Section.of(Kv.of("OK").put("caught", items.count()).put("uses", uses).put("treasure", treasure ? null : false)
			.put("stopped", stopped).quote("hint", next), items.lines()));
	}

	/** The error with what was caught before it, if there is anything. */
	public ToolResult addTo(ToolResult error) {
		return items.count() == 0 ? error : error.adding("; caught so far: " + String.join(", ", items.lines()));
	}
}
