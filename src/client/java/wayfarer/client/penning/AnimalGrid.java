package wayfarer.client.penning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;

/**
 * The blocks as animals get about in them by themselves. As a player walks, but no fence gate is a way, whether it is open or not, they swim, and they get up
 * on whatever is no higher than a block, such as a hopper, which a player's way leads around.
 */
record AnimalGrid(Level level, Grid blocks) implements Grid {
	AnimalGrid(LevelGrid blocks, Level level) {
		this(level, blocks.intoWater());
	}

	@Override
	public Cell cell(int x, int y, int z) {
		Cell cell = blocks.cell(x, y, z);
		if (cell.kind() != Cell.Kind.OPEN && cell.kind() != Cell.Kind.AVOID) return cell;
		BlockPos pos = new BlockPos(x, y, z);
		if (level.getBlockState(pos).getBlock() instanceof FenceGateBlock) return Cell.AVOID;
		if (cell.kind() == Cell.Kind.OPEN) return cell;
		VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return !shape.isEmpty() && shape.max(Direction.Axis.Y) <= 1 ? Cell.SOLID : cell;
	}
}
