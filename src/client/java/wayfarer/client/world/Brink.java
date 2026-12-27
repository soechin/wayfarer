package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The edge of a block over which a sneaking player leans out to see what they do not see from the middle of it.
 *
 * @param floor the block on which they stand
 * @param out   the way out
 */
public record Brink(BlockPos floor, Direction out) {
	/** The place beside that block, over which they lean. */
	public BlockPos beyond() {
		return floor.relative(out);
	}
}
