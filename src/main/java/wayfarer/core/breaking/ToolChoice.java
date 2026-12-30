package wayfarer.core.breaking;

import wayfarer.core.observe.Durability;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Which of the items the player carries to break a block with. */
public final class ToolChoice {
	/** What breaking a block with an item takes from the player, in the order in which items are used. */
	public enum Wear {
		ORDINARY,
		/** Made of diamond or netherite. */
		PRECIOUS,
		/** It does not wear out, like a bare hand. */
		NONE,
		/** It loses more than one use with every block, as a sword does. Little is broken faster with one, and it is needed for a fight. */
		WEAPON,
		/** Such a one made of diamond or netherite. */
		PRECIOUS_WEAPON,
		/** With it many blocks drop something else, such as the ore instead of the diamond in it. Shears count, too. */
		SILK_TOUCH,
		/** A precious or enchanted tool that is about to break. */
		NEARLY_BROKEN;

		/** The wear of a tool that loses {@code perBlock} uses with every block, and has {@code usesLeft} before it breaks. */
		public static Wear of(boolean precious, boolean enchanted, boolean silkTouch, int perBlock, int usesLeft) {
			if (Durability.toRepair(precious, enchanted, usesLeft)) return NEARLY_BROKEN;
			if (silkTouch) return SILK_TOUCH;
			if (perBlock > 1) return precious ? PRECIOUS_WEAPON : WEAPON;
			return precious ? PRECIOUS : ORDINARY;
		}
	}

	/**
	 * One inventory slot, for one block.
	 *
	 * @param progress  the part of the block it breaks in one tick; 0 if it cannot break the block
	 * @param rightTool whether it is good enough for the block, as an iron pickaxe is for diamond ore; anything is for a block that
	 *                  needs no tool
	 * @param enchantments how many it has when the AI has {@link ToolWish chosen} the tool, otherwise 0
	 */
	public record Slot(float progress, boolean rightTool, Wear wear, int enchantments) {
		/** One that the player chooses by themselves. */
		public Slot(float progress, boolean rightTool, Wear wear) {
			this(progress, rightTool, wear, 0);
		}

		private boolean tooSlow() {
			return BreakProgress.tooSlow(BreakProgress.ticks(progress));
		}
	}

	/** What comes of breaking a block with the best item. */
	public enum Outcome {
		/** It drops what it can drop. */
		DROPS,
		/** The same, but a tool may break that is worth a repair. */
		WEARS_OUT,
		/** Nothing breaks it, or not so that it drops anything. */
		NO_DROP
	}

	private ToolChoice() {
	}

	/**
	 * Only the right tools count, if there are any; otherwise everything that breaks the block. The first kind of {@link Wear}
	 * there is gets used, and of that kind the fastest; ordinary and precious tools only when they are faster than everything
	 * that does not wear out. Cost: with a stone and a diamond pickaxe, the slower stone one is used; with only a silk touch
	 * axe, logs are broken by hand, and so are leaves and bamboo with only a sword. What would take longer than the time limit comes after everything else. Of equal slots, the
	 * one already in hand is taken, then the first.
	 *
	 * <p>When the AI has chosen the tool, only such ones count, and of the first kind of wear the one with the fewest enchantments is taken before a faster
	 * one. So it can name every one that it carries, also the plain one of two.
	 *
	 * @return the index in {@code slots}, or -1 if nothing breaks the block
	 */
	public static int best(List<Slot> slots, int inHand) {
		boolean right = slots.stream().anyMatch(slot -> slot.progress() > 0 && slot.rightTool());
		float without = (float) slots.stream().filter(slot -> slot.rightTool() == right && slot.wear() == Wear.NONE)
			.mapToDouble(Slot::progress).max().orElse(0);
		Comparator<Integer> order = Comparator.comparing((Integer i) -> slots.get(i).tooSlow())
			.thenComparing(i -> slots.get(i).wear())
			.thenComparing(i -> slots.get(i).enchantments())
			.thenComparing(i -> -slots.get(i).progress())
			.thenComparing(i -> i != inHand);
		return IntStream.range(0, slots.size())
			.filter(i -> slots.get(i).progress() > 0 && slots.get(i).rightTool() == right)
			.filter(i -> slots.get(i).wear().compareTo(Wear.NONE) >= 0 || slots.get(i).progress() > without)
			.boxed().min(order).orElse(-1);
	}

	/** What comes of it with the {@link #best} of these. */
	public static Outcome outcome(List<Slot> slots, int inHand) {
		int best = best(slots, inHand);
		if (best < 0 || !slots.get(best).rightTool()) return Outcome.NO_DROP;
		return slots.get(best).wear() == Wear.NEARLY_BROKEN ? Outcome.WEARS_OUT : Outcome.DROPS;
	}
}
