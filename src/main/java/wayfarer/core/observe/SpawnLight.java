package wayfarer.core.observe;

/**
 * In which light monsters appear in a dimension, of those that go by light. Vanilla: {@code Monster.isDarkEnoughToSpawn}, which only the server can call.
 * It lets chance decide in how much of that light one does appear; this tells where that chance is not nothing.
 *
 * @param blocks up to which light from blocks such as torches ({@code DimensionType.monsterSpawnBlockLightLimit}); 15 is no limit, because no light is stronger
 * @param any    up to which light from anything ({@code DimensionType.monsterSpawnLightTest})
 */
public record SpawnLight(int blocks, int any) {
	/**
	 * Vanilla data: how much weaker the light from the sky is by night, when 4 of 15 are left ({@code gameplay/sky_light_level} of
	 * {@code timeline/day.json}). A thunderstorm takes away 10, which leaves 5.
	 */
	static final int NIGHT = 11;

	/** When a place is dark enough. */
	public enum Dark {
		/** By day as well. */
		ALWAYS,
		/** Only at night, or in a thunderstorm. */
		AT_NIGHT,
		NEVER
	}

	/**
	 * When a place is dark enough for a monster to appear.
	 *
	 * @param fromBlocks the light that blocks give there, from 0 to 15
	 * @param fromSky    the light that comes from the sky by day
	 */
	public Dark in(int fromBlocks, int fromSky) {
		if (fromBlocks > Math.min(blocks, any)) return Dark.NEVER;
		if (fromSky <= any) return Dark.ALWAYS;
		return fromSky - NIGHT <= any ? Dark.AT_NIGHT : Dark.NEVER;
	}
}
