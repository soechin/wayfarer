package wayfarer.client.road;

import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.nav.Pos;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * What a road is for.
 *
 * @param tool    the name of the tool that makes it, for what the AI is told
 * @param places  whether the player places blocks for it
 * @param natural what counts as natural, so that the road may be dug through it
 * @param kept    where nothing may be dug or placed, whatever is there
 * @param torches what to light it with. More than one road can be made in one call
 * @param enough  whether the player has got far enough already, so that the road ends there and not at its target. Asked between two of the
 *                small things that make a road
 * @param near    whether a place will do as well when no road leads to the target itself
 * @param dug     is told each block that is gone
 * @param with    with what the AI wants such a block to be broken
 */
public record RoadAim(String tool, boolean places, Predicate<BlockState> natural, Predicate<Pos> kept, Torches torches, BooleanSupplier enough,
		Predicate<Pos> near, Consumer<BlockState> dug, Function<BlockState, ToolWish> with) {
	/** One that only the target itself will do for, and for which it does not matter what is dug, and with what. */
	public RoadAim(String tool, boolean places, Predicate<BlockState> natural, Predicate<Pos> kept, Torches torches, BooleanSupplier enough) {
		this(tool, places, natural, kept, torches, enough, _ -> false, _ -> {
		}, _ -> ToolWish.ANY);
	}
}
