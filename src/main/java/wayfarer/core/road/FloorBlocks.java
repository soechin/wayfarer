package wayfarer.core.road;

import java.util.List;

/** Block ids (without {@code minecraft:}) that a road places. */
public final class FloorBlocks {
	/**
	 * The first one that the player carries is used. Design choice: the first two are not natural, so that a later road does not dig
	 * them away, and they withstand the fireball of a ghast. Derived from {@code ServerExplosion}: it can take away 1.3 at most, and
	 * these blocks take (6 + 0.3) * 0.3 = 1.89. Cost: this uses up cobblestone that the player may need for something else.
	 */
	public static final List<String> ALL = List.of("cobblestone", "cobbled_deepslate", "dirt", "netherrack");

	private FloorBlocks() {
	}
}
