package wayfarer.core.road;

/**
 * What one block means for digging.
 *
 * @param natural    whether a road may dig it without being asked, see {@link NaturalBlocks}
 * @param falls      whether it comes down when nothing holds it, like gravel
 * @param fluid      whether there is water or lava in it
 * @param breakTicks the game ticks it takes to break with the best tool the player carries, or {@link #UNBREAKABLE}
 */
public record Material(boolean natural, boolean falls, boolean fluid, int breakTicks) {
	/** For a block that nothing the player carries breaks, or not in a reasonable time. */
	public static final int UNBREAKABLE = -1;
}
