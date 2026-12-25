package wayfarer.core.road;

/** Where a road is so dark that it gets a torch. */
public final class Darkness {
	private Darkness() {
	}

	/**
	 * Whether monsters can appear in a place at any time of day, and no more once there is a torch. Vanilla: where blocks give more light than the
	 * limit of the dimension, none appears that goes by light ({@code Monster.isDarkEnoughToSpawn}). In the overworld that is 0. Derived: so the next
	 * torch is needed 14 blocks after the last one, where its light ends, and nothing in between is without light.
	 *
	 * <p>Design choice: only where no daylight gets to. Cost: monsters still appear by night at the mouth of a cave. And only where that limit is lower
	 * than the light of a torch, so not in the Nether, where it is 15. Vanilla: piglins, hoglins, ghasts and magma cubes do not go by light there, and
	 * skeletons and endermen appear up to a light of 7. Cost: more of these two than with a torch every few blocks.
	 *
	 * @param blocks the light that blocks such as torches give there, from 0 to 15
	 * @param sky    the light that comes from the sky by day
	 * @param limit  up to which light from blocks monsters appear in this dimension
	 * @param torch  the light of a torch in its own place
	 */
	public static boolean needsTorch(int blocks, int sky, int limit, int torch) {
		return sky == 0 && blocks <= limit && torch > limit;
	}
}
