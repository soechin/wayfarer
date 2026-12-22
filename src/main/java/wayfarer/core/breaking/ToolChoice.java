package wayfarer.core.breaking;

import java.util.List;

/** Which hotbar slot to break a block with. */
public final class ToolChoice {
	/**
	 * One hotbar slot, for one block.
	 *
	 * @param progress the part of the block it breaks in one tick; 0 if it cannot break the block
	 * @param drops    whether the block drops anything when broken with it
	 * @param wears    whether using it costs durability
	 */
	public record Slot(float progress, boolean drops, boolean wears) {
	}

	private ToolChoice() {
	}

	/**
	 * The fastest slot that makes the block drop. Of equally fast ones, one that does not wear out, then the one already in
	 * hand, then the first.
	 *
	 * @return the index in {@code hotbar}, or -1 if no slot will do
	 */
	public static int best(List<Slot> hotbar, int inHand) {
		int best = -1;
		for (int i = 0; i < hotbar.size(); i++) {
			Slot slot = hotbar.get(i);
			if (slot.progress() <= 0 || !slot.drops()) continue;
			if (best < 0 || better(slot, i == inHand, hotbar.get(best))) best = i;
		}
		return best;
	}

	private static boolean better(Slot slot, boolean inHand, Slot best) {
		if (slot.progress() != best.progress()) return slot.progress() > best.progress();
		if (slot.wears() != best.wears()) return best.wears();
		return inHand;
	}
}
