package wayfarer.client.control;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.List;

/** What there is to show of an {@link Action} to the player who watches it. Each is null when there is nothing of the kind. */
public interface Watchable {
	/**
	 * Blocks that the player is going to do something with.
	 *
	 * @param dig   those to dig
	 * @param place the places that get a block
	 * @param block what they get, or null when there are none
	 * @param use   those to use, such as a chest
	 */
	record Work(List<Pos> dig, List<Pos> place, BlockState block, List<Pos> use) {
		public static Work digging(BlockPos pos) {
			return new Work(List.of(BlockSurroundings.pos(pos)), List.of(), null, List.of());
		}

		public static Work placing(BlockPos pos, BlockState block) {
			return new Work(List.of(), List.of(BlockSurroundings.pos(pos)), block, List.of());
		}

		public static Work using(BlockPos pos) {
			return new Work(List.of(), List.of(), null, List.of(BlockSurroundings.pos(pos)));
		}
	}

	/** What the player is doing, for the AI, such as {@code walking to 1,2,3}. Never null. */
	String doing();

	/** The same for the player, in their language and shorter. Never null. */
	Phrase title();

	/** Where the player is walking. */
	default Way way() {
		return null;
	}

	/** How far they have come with it, such as {@code 4/9}. */
	default String howFar() {
		return way() == null ? null : way().progress();
	}

	/** What the player is going to dig, to place and to use. */
	default Work work() {
		return null;
	}

	/**
	 * What the player has begun to do in this tick that takes only a moment, such as to step aside. It is shown in place of the {@link #title}, and for a moment after
	 * it. To hit is no such move: it would take the place of each of the others at once, because the player does it between all of them.
	 */
	default Phrase quickMove() {
		return null;
	}

	/** The mob that the player is fighting. */
	default Entity foe() {
		return null;
	}
}
