package wayfarer.client.world;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Where blocks have changed in a part of the world, whoever or whatever has changed them, so that somebody who looks at all of it again and again has to look
 * only there. Client thread only.
 */
public final class ChangedBlocks {
	/** Tells them of each change in the blocks that the client knows, for as long as somebody uses them. Mixed into {@code ClientLevel}. */
	public interface Teller {
		void wayfarer$tell(ChangedBlocks changes);
	}

	private final ClientLevel level;
	private final Box box;
	private final Set<Pos> places = new HashSet<>();
	/** Its chunks as they were when somebody asked last, with null for one that the game did not know. */
	private List<LevelChunk> chunks = List.of();
	/** Whether a chunk was sent again as a whole. */
	private boolean everywhere;

	/** @param part those right beside it count as well, because what a block means often depends on them */
	public ChangedBlocks(ClientLevel level, Box part) {
		this.level = level;
		box = new Box(part.x1() - 1, part.y1() - 1, part.z1() - 1, part.x2() + 1, part.y2() + 1, part.z2() + 1);
		((Teller) level).wayfarer$tell(this);
	}

	/** Takes note that there is another block at {@code pos} now. */
	public void changed(BlockPos pos) {
		Pos place = BlockSurroundings.pos(pos);
		if (box.overlaps(new Box(place.x(), place.y(), place.z(), place.x(), place.y(), place.z()))) places.add(place);
	}

	/** Takes note that all blocks of a chunk can be others now. */
	public void changed(ChunkPos chunk) {
		everywhere |= box.overlaps(new Box(chunk.getMinBlockX(), box.y1(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), box.y2(), chunk.getMaxBlockZ()));
	}

	/** Where that was since somebody asked last, or null when it can be anywhere: the first time, and when a chunk has come or gone meanwhile. */
	public Set<Pos> sinceLastTime() {
		// Vanilla tells nobody when the player is too far away from a chunk by now (ClientChunkCache.updateViewCenter).
		List<LevelChunk> now = new ArrayList<>();
		for (int x = SectionPos.blockToSectionCoord(box.x1()); x <= SectionPos.blockToSectionCoord(box.x2()); x++) {
			for (int z = SectionPos.blockToSectionCoord(box.z1()); z <= SectionPos.blockToSectionCoord(box.z2()); z++) now.add(level.getChunkSource().getChunkNow(x, z));
		}
		Set<Pos> since = everywhere || !now.equals(chunks) ? null : new HashSet<>(places);
		chunks = now;
		everywhere = false;
		places.clear();
		return since;
	}
}
