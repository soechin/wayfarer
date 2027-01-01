package wayfarer.core.observe;

/** When something that wears out has to be looked after. */
public final class Durability {
	/**
	 * Design choice: enough to get to an anvil and repair it there with the tool {@code anvil}. Cost: {@link #toRepair good things} keep these
	 * uses until nothing else will do.
	 */
	public static final int LAST_USES = 10;
	/** What {@link #step} answers as long as the AI is not told. */
	static final int PLENTY = 100;
	/**
	 * Design choice: the percentages of its uses that are left when the AI is told for the first and the second time. After that it is told of each
	 * percent less. Early, because one call of {@code mine} can take more than 10 uses at once: 20 % of a diamond pickaxe are 312 uses, and of an iron one 50.
	 * Cost: up to 11 lines for each item, and a tool of wood or stone, with 11 or 26 uses then, can still break within one call.
	 */
	private static final int FIRST = 20;
	private static final int SECOND = 10;

	private Durability() {
	}

	/**
	 * How far it is worn out, as the percentage of its uses that the AI was told of last if it was told of each in time: {@link #PLENTY}, 20, or 10 and less.
	 *
	 * @param uses how often it can still be used, at least once
	 * @param max  how often a new one can be used
	 */
	static int step(int uses, int max) {
		int percent = Math.ceilDiv(100 * uses, max);
		if (percent > FIRST) return PLENTY;
		return percent > SECOND ? FIRST : percent;
	}

	/** Whether it is about to break and too good for that, so that anything else that will do is used first. */
	public static boolean toRepair(boolean precious, boolean enchanted, int uses) {
		return (precious || enchanted) && uses <= LAST_USES;
	}
}
