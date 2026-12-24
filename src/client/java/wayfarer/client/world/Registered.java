package wayfarer.client.world;

import net.minecraft.core.Holder;

/** Things that are known by a key in a registry, such as enchantments and biomes, which data packs can add. */
final class Registered {
	private Registered() {
	}

	/** The id as the AI is told it, without {@code minecraft:}. */
	static String id(Holder<?> thing) {
		return thing.unwrapKey().orElseThrow().identifier().toShortString();
	}
}
