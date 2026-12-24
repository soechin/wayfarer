package wayfarer.client.marks;

import net.minecraft.world.entity.Entity;

/** Which mob the player is fighting, to draw it with the vanilla outline of glowing entities, in a color of its own. Client thread only. */
public final class FoeMark {
	/** Design choice: a light red, which stands out from the white outline that vanilla gives to other glowing entities. ARGB. */
	private static final int COLOR = 0xFFFF5A46;

	private static Entity foe;

	private FoeMark() {
	}

	/** @param now the mob to mark until the next call, or null */
	static void set(Entity now) {
		foe = now;
	}

	/**
	 * The color of the outline of an entity.
	 *
	 * @param vanilla what vanilla gives it
	 */
	public static int outline(Entity entity, int vanilla) {
		return entity == foe ? COLOR : vanilla;
	}
}
