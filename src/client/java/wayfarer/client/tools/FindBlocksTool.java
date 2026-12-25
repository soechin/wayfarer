package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import wayfarer.client.ClientThread;
import wayfarer.client.world.BlockSearch;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.observe.BlockIds;
import wayfarer.core.observe.KindNearby;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.List;
import java.util.stream.Collectors;

/** {@code find_blocks}: where the nearest blocks of the kinds are that the AI names. */
public final class FindBlocksTool {
	/**
	 * Design choice: 5 ms, a third of a frame at 60 frames per second, so that nobody sees the game stutter. Measured with a temporary
	 * game test on an Apple M6, for 8 kinds of rock at y=0, where about a million blocks count: a search took 12 to 14 ms, but the first
	 * one after a start of the game 43 ms in one run and 26 in another. No part of one took more than 5.7 ms. One for diamond ore took at
	 * most 4 ms in all. Cost: the answer comes up to about 10 frames later, and what changes meanwhile can be told as it was before.
	 */
	private static final long FRAME_NANOS = 5_000_000;

	/** @param answer the reply when nothing is searched, otherwise null */
	private record Started(ToolResult answer, BlockSearch search) {
	}

	private FindBlocksTool() {
	}

	public static void register(ToolRegistry registry) {
		JsonObject props = new JsonObject();
		props.add("blocks", Args.textSchema("ids of 1 to " + BlockIds.MAX + " kinds of blocks, separated by commas, such as obsidian,lava. "
			+ "Ore in deepslate has an id of its own, so name both: diamond_ore,deepslate_diamond_ore. For a crop, give the id of the block: wheat for wheat_seeds"));
		registry.register("find_blocks",
			"Finds the nearest blocks of any kinds that you name, up to " + BlockSearch.RADIUS + " blocks away in every direction, also those hidden in rock or behind "
				+ "other blocks. Call it first whenever you look for a block, for example ore, logs, sugar_cane, a chest or a nether_portal. Then, for ore and "
				+ "trees, call mine with the pos= of the reply. For any other block, go beside it with goto, or with make_path when it is in rock. "
				+ "The reply has one line per kind, nearest first: n= is how many there are, pos=, dir= and dist= are the position, compass direction and distance "
				+ "of the nearest one, and others= the positions of the next nearest. Water and lava count only as sources, which a bucket can take. "
				+ "not_found blocks= names the kinds of which there is none here: go to another place or another height with goto or make_path, and "
				+ "call it again. partly_loaded=true means that a part of the area is still unknown, for example because you have just come here: when nothing here "
				+ "fits, call it again. When it still says so, go 30 blocks on with goto in the direction in which you want to look, and call it again.",
			ToolRegistry.Hints.READ, Args.schema(props), args -> find(Args.text(args, "blocks"), FRAME_NANOS));
	}

	/**
	 * Answers a call, from another thread than that of the client.
	 *
	 * @param blocks     the ids as the AI writes them
	 * @param frameNanos how much of each frame the search takes; with 0 it is one chunk
	 */
	public static ToolResult find(String blocks, long frameNanos) throws Exception {
		List<String> ids = BlockIds.parse(blocks);
		Started started = ClientThread.call(() -> start(ids));
		if (started.answer() != null) return started.answer();
		boolean over = false;
		// The game draws a frame between two calls, unless it still has other work to do before that. Measured: of 248 parts with one chunk
		// each, one came in the same frame as the one before.
		while (!over) over = ClientThread.call(() -> started.search().goOn(frameNanos));
		return ToolResult.ok(describe(started.search()));
	}

	private static Started start(List<String> ids) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return new Started(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"), null);
		ToolResult refused = BlockIds.refusal(ids.stream().map(FindBlocksTool::asked).toList());
		if (refused != null) return new Started(refused, null);
		return new Started(null, new BlockSearch(mc.level, mc.player.blockPosition(), ids.stream().map(BlockSurroundings::block).toList()));
	}

	private static BlockIds.Asked asked(String id) {
		Block block = BlockSurroundings.block(id);
		return new BlockIds.Asked(id, block != null, block != null && block.defaultBlockState().isAir());
	}

	private static String describe(BlockSearch search) {
		String found = Section.of(Kv.of("OK").put("pos", BlockSurroundings.text(search.from())).put("r", BlockSearch.RADIUS)
			.put("partly_loaded", search.partlyLoaded() ? true : null), NearbyList.lines(search.kinds()));
		String missing = search.kinds().stream().filter(KindNearby::none).map(KindNearby::kind).collect(Collectors.joining(","));
		return missing.isEmpty() ? found : found + "\n" + Kv.of("not_found").put("blocks", missing);
	}
}
