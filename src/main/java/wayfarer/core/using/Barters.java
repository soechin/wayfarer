package wayfarer.core.using;

import wayfarer.core.items.Arrivals;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

/** What one call has given to piglins so far, and what they have thrown for it. */
public final class Barters {
	private final Arrivals items = new Arrivals();
	private int given;

	/** Counts an ingot that a piglin has taken. */
	public void give() {
		given++;
	}

	int given() {
		return given;
	}

	/** What a piglin has thrown for each ingot, once it is known what became of it. Vanilla: one stack of an item. */
	public Arrivals items() {
		return items;
	}

	/**
	 * The reply when the player has bartered as long as they could, and nothing is open any more.
	 *
	 * @param left    how many ingots they still carry
	 * @param stopped why they have not given as many as wanted, or null
	 * @param next    what the AI does then, or null
	 */
	ToolResult told(int left, String stopped, String next) {
		int nothing = given - items.count();
		return ToolResult.ok(Section.of(Kv.of("OK").put("given", given).put("left", left).put("for_nothing", nothing == 0 ? null : nothing)
			.put("stopped", stopped).quote("hint", next), items.lines()));
	}

	/**
	 * The error with what was given and thrown before it, if anything was.
	 *
	 * @param open what is not known about the last ingot
	 */
	public ToolResult addTo(ToolResult error, GiftProgress.Open open) {
		String before = given == 0 ? "" : "; given so far: " + given + " " + BarterRules.GOLD + ", for " + (items.count() == 0 ? "nothing"
			: String.join(", ", items.lines()));
		return error.adding(before + switch (open) {
			case NOTHING -> "";
			case TAKING -> "; the piglin may have taken " + (given == 0 ? "one " + BarterRules.GOLD : "one more");
			case ANSWER -> "; the piglin still looks at the last one, and can throw something for it within some seconds";
		});
	}
}
