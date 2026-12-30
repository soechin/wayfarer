package wayfarer.client.tools;

import net.minecraft.world.entity.player.Player;
import wayfarer.core.going.Approach;

/** What the AI reads in the same words in every tool for something that has to be within reach of the player. */
final class ReachText {
	/** Derived: vanilla's reach from the eyes, 4.5 blocks, rounded down, because the AI counts whole blocks. Cost: some places in reach are farther away. */
	static final int TO_BLOCKS = (int) Player.DEFAULT_BLOCK_INTERACTION_RANGE;
	/** The same for mobs, which vanilla lets a player reach from 3 blocks away. */
	static final int TO_MOBS = (int) Player.DEFAULT_ENTITY_INTERACTION_RANGE;

	/** What holds for every such walk. */
	static final String WALK = "Nothing is dug or placed for that, and you= is where you are then. ";

	private ReachText() {
	}

	/** For a kind of block, such as {@code chest}. */
	static String of(String block) {
		return of(block, TO_BLOCKS);
	}

	/** @param reach from how many blocks away the player reaches it */
	static String of(String thing, int reach) {
		return when("the " + thing + " is more than " + reach + " blocks away");
	}

	/** @param far says when it is out of reach */
	static String when(String far) {
		return "When " + far + ", or something is in front of it, you first walk up to " + Approach.MOST_BLOCKS + " blocks to a place from which you reach it. " + WALK;
	}
}
