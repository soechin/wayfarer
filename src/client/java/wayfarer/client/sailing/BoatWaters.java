package wayfarer.client.sailing;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.sailing.Water;
import wayfarer.core.sailing.Waters;

import java.util.HashSet;
import java.util.Set;

/** The water that the client knows, as a boat sees it. Client thread only. */
final class BoatWaters implements Waters {
	private final ClientLevel level;
	private final LevelGrid blocks;
	/** Where something is in the way that is no block, such as another boat. */
	private final Set<Pos> taken = new HashSet<>();

	/** @param boat the one that is to go there, or null when it is not on the water yet */
	BoatWaters(LocalPlayer player, Entity boat) {
		level = (ClientLevel) player.level();
		blocks = new LevelGrid(player);
		for (Entity other : level.entitiesForRendering()) {
			// Vanilla: what stops a boat (Boat.canCollideWith). It pushes mobs away.
			if (other != boat && other.canBeCollidedWith(boat)) BlockPos.betweenClosedStream(other.getBoundingBox()).map(BlockSurroundings::pos).forEach(taken::add);
		}
	}

	@Override
	public Water at(int x, int y, int z) {
		BlockPos at = new BlockPos(x, y, z);
		Cell cell = blocks.cell(x, y, z);
		if (cell.kind() != Cell.Kind.UNLOADED && taken.contains(new Pos(x, y, z))) return Water.WALL;
		boolean still = level.getFluidState(at).isSource() && !BlockSurroundings.flows(level, at);
		return Water.of(cell, still, blocks.cell(x, y + 1, z), level.getBlockState(at.above()).is(Blocks.LILY_PAD), blocks.cell(x, y + 2, z));
	}
}
