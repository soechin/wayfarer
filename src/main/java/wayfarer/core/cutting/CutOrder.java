package wayfarer.core.cutting;

/**
 * What the AI wants of a stonecutter.
 *
 * @param block what to cut
 * @param count how many of it
 */
public record CutOrder(String block, int count, Cut cut) {
	/** What can be made of a block, and how many come out of one. */
	public record Cut(String result, int each) {
	}

	/** How many come out of so many blocks, such as {@code 10 stone_slab}. */
	String makes(int blocks) {
		return blocks * cut.each + " " + cut.result;
	}
}
