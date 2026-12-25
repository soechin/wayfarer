package wayfarer.client.road;

import net.minecraft.world.level.block.state.BlockState;
import wayfarer.core.nav.Pos;

import java.util.Set;
import java.util.function.BooleanSupplier;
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
 */
public record RoadAim(String tool, boolean places, Predicate<BlockState> natural, Set<Pos> kept, Torches torches, BooleanSupplier enough) {
}
