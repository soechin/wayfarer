package wayfarer.core.breaking;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** Which of the items the player carries to break a block with. */
public final class ToolChoice {
	/** What breaking a block with an item takes from the player, the easiest to replace first. */
	public enum Wear {
		/** It does not wear out, like a bare hand. */
		NONE,
		ORDINARY,
		/** Made of diamond or netherite. */
		PRECIOUS,
		/** With silk touch or fortune: kept for the blocks that need it, and other blocks may drop something else with it. */
		CHANGES_DROPS,
		/** A precious or enchanted tool that is about to break. */
		NEARLY_BROKEN;

		/** Design choice: enough to get home and repair it. Cost: these uses are left until no other tool helps. */
		static final int LAST_USES = 10;

		/** The wear of a tool that has {@code usesLeft} before it breaks. */
		public static Wear of(boolean precious, boolean enchanted, boolean changesDrops, int usesLeft) {
			if ((precious || enchanted) && usesLeft <= LAST_USES) return NEARLY_BROKEN;
			if (changesDrops) return CHANGES_DROPS;
			return precious ? PRECIOUS : ORDINARY;
		}
	}

	/**
	 * One inventory slot, for one block.
	 *
	 * @param progress the part of the block it breaks in one tick; 0 if it cannot break the block
	 * @param drops    whether the block drops anything when broken with it
	 */
	public record Slot(float progress, boolean drops, Wear wear) {
		private boolean tooSlow() {
			return BreakProgress.tooSlow(BreakProgress.ticks(progress));
		}
	}

	private ToolChoice() {
	}

	/**
	 * Only slots that make the block drop count. A tool is used when it is faster than everything that does not wear out: the
	 * one that is easiest to replace, and of those the fastest. Cost: with a stone and a diamond pickaxe, the slower stone one
	 * is used; only when that would take too long to start at all, the better one is. Of equal slots, the one already in hand
	 * is taken, then the first.
	 *
	 * @return the index in {@code slots}, or -1 if no slot will do
	 */
	public static int best(List<Slot> slots, int inHand) {
		int free = first(slots, inHand, slot -> slot.wear() == Wear.NONE);
		float without = free < 0 ? 0 : slots.get(free).progress();
		int tool = first(slots, inHand, slot -> slot.wear() != Wear.NONE && slot.progress() > without);
		return tool < 0 ? free : tool;
	}

	private static int first(List<Slot> slots, int inHand, Predicate<Slot> wanted) {
		Comparator<Integer> order = Comparator.comparing((Integer i) -> slots.get(i).tooSlow())
			.thenComparing(i -> slots.get(i).wear())
			.thenComparing(i -> -slots.get(i).progress())
			.thenComparing(i -> i != inHand);
		return IntStream.range(0, slots.size())
			.filter(i -> slots.get(i).progress() > 0 && slots.get(i).drops() && wanted.test(slots.get(i)))
			.boxed().min(order).orElse(-1);
	}
}
