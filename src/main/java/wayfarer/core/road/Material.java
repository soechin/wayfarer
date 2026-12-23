package wayfarer.core.road;

/**
 * What one block means for making a road.
 *
 * @param natural    whether a road may dig it without being asked, see {@link NaturalBlocks}
 * @param falls      whether it comes down when nothing holds it, like gravel
 * @param fluid      whether there is water or lava in it
 * @param free       whether a block can be placed there: there is only what vanilla replaces, such as air, grass or still water
 * @param breakTicks the game ticks it takes to break with the best tool the player carries, or {@link #UNBREAKABLE}
 */
public record Material(boolean natural, boolean falls, boolean fluid, boolean free, int breakTicks) {
	/** For a block that nothing the player carries breaks, or not in a reasonable time. */
	public static final int UNBREAKABLE = -1;
}
