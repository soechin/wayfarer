package wayfarer.core.control;

import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the player has picked up lately, for the line below the HUD line: whether a mob that they have killed gave them something, and what comes of digging.
 * Client thread only.
 */
public final class Loot {
	/** Design choice: whoever has watched a fight needs a moment to look up there. Cost: after digging it still tells of what came that long ago. */
	static final int SHOWN = 3 * WaitLimits.SECOND;
	/** Design choice: with more kinds the line would reach across the screen. Cost: of the others it tells only that they are there. */
	static final int MOST_KINDS = 3;

	/** How many of each item, in the order in which the first of each came, so that the line does not jump about. */
	private final Map<Phrase, Integer> items = new LinkedHashMap<>();
	private int left;

	/** The player has picked up so many of this item. */
	public void add(Phrase item, int count) {
		items.merge(item, count, Integer::sum);
		left = SHOWN;
	}

	/** @param fighting whether the player is fighting: what they get meanwhile stays until after that, because they look at the mobs until then */
	void tick(boolean fighting) {
		if (left == 0 || fighting) return;
		left--;
		if (left == 0) items.clear();
	}

	void forget() {
		items.clear();
		left = 0;
	}

	/** What to show now, or null. */
	Phrase text() {
		if (items.isEmpty()) return null;
		List<Phrase> counted = items.entrySet().stream().map(item -> HudText.COUNTED.of(item.getKey(), String.valueOf(item.getValue()))).toList();
		// What came first is the least news, such as the stone around the ore.
		Phrase last = HudText.all(counted.subList(Math.max(0, counted.size() - MOST_KINDS), counted.size()));
		return counted.size() <= MOST_KINDS ? HudText.PICKED_UP.of(last) : HudText.PICKED_UP_KINDS.of(last, String.valueOf(counted.size()));
	}
}
