package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import wayfarer.core.observe.Box;
import wayfarer.core.observe.DarkPlaces;
import wayfarer.core.observe.SpawnLight;

import java.util.stream.IntStream;

/** Looks for the places in a box where it is so dark that monsters appear, seen or not. Use on the client thread only. */
public final class DarkSearch {
	/**
	 * Stands for every monster that goes by light. Vanilla asks the same of the floor and of the two blocks above it for all that appear on the ground
	 * ({@code SpawnPlacementTypes.ON_GROUND}), and then whether the monster itself fits in. Cost: a room that is too low for a zombie, such as one
	 * below slabs, is not told, although spiders fit in when it is wide enough.
	 */
	private static final EntityType<?> MONSTER = EntityTypes.ZOMBIE;

	private final Level level;
	private final SpawnLight light;
	private final DarkPlaces found;

	private DarkSearch(Level level, DarkPlaces found) {
		this.level = level;
		light = new SpawnLight(level.dimensionType().monsterSpawnBlockLightLimit(), level.dimensionType().monsterSpawnLightTest().maxInclusive());
		this.found = found;
	}

	/** Takes all of the box into {@code found}. What is above or below the world counts as known, because there is no place in it. */
	public static void search(Level level, Box area, DarkPlaces found) {
		new DarkSearch(level, found).search(area);
	}

	private void search(Box area) {
		int bottom = Math.max(area.y1(), level.getMinY());
		int top = Math.min(area.y2(), level.getMaxY());
		// A range comes to an end at the highest number there is as well.
		IntStream.rangeClosed(area.x1(), area.x2()).forEach(x -> IntStream.rangeClosed(area.z1(), area.z2()).forEach(z -> {
			if (!isKnown(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) found.unknown();
			else for (int y = bottom; y <= top; y++) look(new BlockPos(x, y, z));
		}));
	}

	/** Whether the client has the blocks of the chunk, and has worked out the light in it, which it does some frames later ({@code ClientLevel.pollLightUpdates}). */
	private boolean isKnown(int chunkX, int chunkZ) {
		return level.getChunkSource().getChunkNow(chunkX, chunkZ) != null && level.getLightEngine().lightOnInColumn(SectionPos.getZeroNode(chunkX, chunkZ));
	}

	/** Vanilla: the same questions as in {@code NaturalSpawner.isValidSpawnPostitionForType}, but for the light in the same order. */
	private void look(BlockPos pos) {
		if (!SpawnPlacements.isSpawnPositionOk(MONSTER, level, pos)) return;
		SpawnLight.Dark dark = light.in(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
		if (dark == SpawnLight.Dark.NEVER || !level.noCollision(MONSTER.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return;
		found.add(BlockSurroundings.pos(pos), dark);
	}
}
