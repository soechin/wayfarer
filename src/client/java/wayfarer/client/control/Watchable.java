package wayfarer.client.control;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.List;

/** What there is to show of an {@link Action} to the player who watches it. Each is null when there is nothing of the kind. */
public interface Watchable {
	/**
	 * Blocks that the player is going to change.
	 *
	 * @param dig   those to dig
	 * @param place the places that get a block
	 * @param block what they get, or null when there are none
	 */
	record Work(List<Pos> dig, List<Pos> place, BlockState block) {
	}

	/** What the player is doing, for the AI, such as {@code walking to 1,2,3}. Never null. */
	String doing();

	/** The same for the player, in their language and shorter. Never null. */
	Phrase title();

	/** Where the player is walking. */
	default Way way() {
		return null;
	}

	/** What the player is going to dig and to place. */
	default Work work() {
		return null;
	}

	/** The mob that the player is fighting. */
	default Entity foe() {
		return null;
	}
}
