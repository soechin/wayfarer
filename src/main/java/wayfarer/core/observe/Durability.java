package wayfarer.core.observe;

/** When something that wears out has only a few uses left. */
public final class Durability {
	/**
	 * Design choice: enough to get to an anvil and repair it there with the tool {@code anvil}. Cost: {@link #toRepair good things} keep these
	 * uses until nothing else will do.
	 */
	public static final int LAST_USES = 10;

	private Durability() {
	}

	/** Whether it is about to break and too good for that, so that anything else that will do is used first. */
	public static boolean toRepair(boolean precious, boolean enchanted, int uses) {
		return (precious || enchanted) && uses <= LAST_USES;
	}
}
