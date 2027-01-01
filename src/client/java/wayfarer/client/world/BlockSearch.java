package wayfarer.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.observe.KindNearby;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Looks for some kinds of blocks around a place, seen or not. Of water and lava only sources count, because only those fill a bucket or
 * become obsidian. Passes over the sections of the world that have none of these blocks, as vanilla knows without looking at each block,
 * and takes several frames when there are many.
 */
public final class BlockSearch {
	/**
	 * Design choice: whatever is found is near enough for one goto. Derived from vanilla {@code ChunkTrackingView.isWithinDistance}, which
	 * takes 2 chunks off the distance along each axis; the server sends what is then less than the view distance away. 64 blocks reach at
	 * most 4 chunks far along each axis, and (4 - 2)² + (4 - 2)² = 8 is less than 3², so a view distance of 3 chunks is enough for all of
	 * the area. Cost: with 2, the least there can be, only a part of it is searched.
	 */
	public static final int RADIUS = PathFinder.MAX_DISTANCE;

	private final Level level;
	private final BlockPos from;
	private final Map<Block, KindNearby> kinds = new LinkedHashMap<>();
	/** Those that it has not looked into yet. */
	private final Deque<ChunkPos> chunks;
	private boolean partlyLoaded;

	/** Begins to look for blocks at most {@link #RADIUS} blocks from {@code from}, by the distance from block to block. */
	public BlockSearch(Level level, BlockPos from, List<Block> wanted) {
		this.level = level;
		this.from = from;
		for (Block block : wanted) {
			kinds.put(block, new KindNearby(BlockSurroundings.id(block.defaultBlockState()), from.getX(), from.getY(), from.getZ()));
		}
		chunks = chunks(from, RADIUS).collect(Collectors.toCollection(ArrayDeque::new));
	}

	/** All blocks of this kind that are loaded and at most {@code radius} blocks from {@code from}, at once. For kinds of which there are few. */
	public static List<BlockPos> all(Level level, BlockPos from, int radius, Predicate<BlockState> kind) {
		List<BlockPos> found = new ArrayList<>();
		chunks(from, radius).map(chunk -> level.getChunkSource().getChunkNow(chunk.x(), chunk.z())).filter(Objects::nonNull)
			.forEach(chunk -> chunk.findBlocks(kind, (pos, _) -> found.add(pos.immutable())));
		found.removeIf(pos -> !pos.closerThan(from, radius));
		return found;
	}

	/** The chunks with any block that is at most {@code radius} blocks from {@code from}, seen from above. */
	static Stream<ChunkPos> chunks(BlockPos from, int radius) {
		return ChunkPos.rangeClosed(ChunkPos.containing(from.offset(-radius, 0, -radius)), ChunkPos.containing(from.offset(radius, 0, radius)))
			.filter(chunk -> near(beside(from.getX(), chunk.x()), 0, beside(from.getZ(), chunk.z()), radius));
	}

	/**
	 * Looks into the next chunk, and into more of them until {@code nanos} have passed, on the client thread. Answers whether the search is
	 * over; before that there is always a next one.
	 */
	public boolean goOn(long nanos) {
		long start = System.nanoTime();
		do {
			ChunkPos next = chunks.remove();
			search(level.getChunkSource().getChunkNow(next.x(), next.z()));
		} while (!chunks.isEmpty() && System.nanoTime() - start < nanos);
		return chunks.isEmpty();
	}

	/** Where it looks around. */
	public BlockPos from() {
		return from;
	}

	/** What there is of each kind, in the order in which they were asked for. */
	public Collection<KindNearby> kinds() {
		return kinds.values();
	}

	/** Whether there can be more, because the client does not know every block in reach. */
	public boolean partlyLoaded() {
		return partlyLoaded;
	}

	/** @param chunk null if it is not loaded */
	private void search(LevelChunk chunk) {
		if (chunk == null) {
			partlyLoaded = true;
			return;
		}
		for (int i = 0; i < chunk.getSectionsCount(); i++) {
			SectionPos pos = SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i));
			LevelChunkSection section = chunk.getSection(i);
			if (near(beside(from.getX(), pos.x()), beside(from.getY(), pos.y()), beside(from.getZ(), pos.z()), RADIUS) && !section.hasOnlyAir()
				&& section.maybeHas(state -> kind(state) != null)) search(section, pos);
		}
	}

	private void search(LevelChunkSection section, SectionPos pos) {
		for (int y = pos.minBlockY(); y <= pos.maxBlockY(); y++) {
			for (int z = pos.minBlockZ(); z <= pos.maxBlockZ(); z++) {
				for (int x = pos.minBlockX(); x <= pos.maxBlockX(); x++) {
					if (!near(x - from.getX(), y - from.getY(), z - from.getZ(), RADIUS)) continue;
					KindNearby kind = kind(section.getBlockState(SectionPos.sectionRelative(x), SectionPos.sectionRelative(y), SectionPos.sectionRelative(z)));
					if (kind != null) kind.add(1, x, y, z);
				}
			}
		}
	}

	/** The kind that the block counts for, or null. */
	private KindNearby kind(BlockState state) {
		KindNearby kind = kinds.get(state.getBlock());
		return kind == null || state.getBlock() instanceof LiquidBlock && !BlockSurroundings.isSource(state) ? null : kind;
	}

	private static boolean near(int dx, int dy, int dz, int radius) {
		return dx * dx + dy * dy + dz * dz <= radius * radius;
	}

	/** How far the coordinate {@code at} is from the nearest block of a section, or of a chunk, along one axis: 0 inside. */
	private static int beside(int at, int section) {
		int first = SectionPos.sectionToBlockCoord(section);
		return Math.max(0, Math.max(first - at, at - (first + SectionPos.SECTION_MAX_INDEX)));
	}
}
