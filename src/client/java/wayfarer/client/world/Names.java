package wayfarer.client.world;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.hud.Phrase;

/** Texts in the language of the game, and the names that vanilla has for things, which can be a part of them. */
public final class Names {
	private Names() {
	}

	public static Phrase of(BlockState state) {
		return of(state.getBlock());
	}

	public static Phrase of(Block block) {
		return new Phrase(block.getDescriptionId());
	}

	public static Phrase of(Item item) {
		return new Phrase(item.getDescriptionId());
	}

	public static Phrase of(EntityType<?> kind) {
		return new Phrase(kind.getDescriptionId());
	}

	/** What the player sees of it. */
	public static Component translated(Phrase phrase) {
		return Component.translatable(phrase.key(), phrase.args().stream().map(arg -> arg instanceof Phrase part ? translated(part) : arg).toArray());
	}
}
