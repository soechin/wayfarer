package wayfarer.core.observe;

import wayfarer.core.result.Kv;

/** Where a block is that goes on working when the player has left it, such as a furnace. */
public record BlockPlace(String dimension, int x, int y, int z) {
	/** The next step when the block is gone. */
	public static final String GONE = "go to pos= with goto, then call get_surroundings to see whether what was in it lies there";

	/** The beginning of a line that tells the AI about it. */
	public Kv event(String name) {
		return Kv.of(name).put("pos", Coords.block(x, y, z));
	}
}
