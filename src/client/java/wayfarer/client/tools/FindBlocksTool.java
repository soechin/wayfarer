package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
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
	private FindBlocksTool() {
	}

	public static void register(ToolRegistry registry) {
		JsonObject props = new JsonObject();
		props.add("blocks", Args.textSchema("ids of 1 to " + BlockIds.MAX + " kinds of blocks, separated by commas, such as obsidian,lava or "
			+ "diamond_ore,deepslate_diamond_ore; an ore has an id of its own in deepslate"));
		registry.register("find_blocks",
			"Find the nearest blocks of the kinds you name, up to " + BlockSearch.RADIUS + " blocks away in every direction, even those hidden in "
				+ "rock or behind other blocks. Call it before you walk or dig around to look for something. One line per kind as in "
				+ "get_surroundings, nearest first: n= is how many there are, pos=, dir= and dist= are for the nearest one, and others= has the "
				+ "positions of the next nearest. A line not_found has the kinds of which there is none: go somewhere else and call "
				+ "this again. Of water and lava only sources count, which is what a bucket takes. partly_loaded=true means that the game "
				+ "has not loaded all of that area, so there can be more. Does not walk or dig: goto and make_path take you there.",
			ToolRegistry.Hints.READ, Args.schema(props), args -> {
				List<String> ids = BlockIds.parse(Args.text(args, "blocks"));
				return ClientThread.call(() -> find(ids));
			});
	}

	private static ToolResult find(List<String> ids) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		ToolResult refused = BlockIds.refusal(ids.stream().map(FindBlocksTool::asked).toList());
		if (refused != null) return refused;
		BlockPos feet = mc.player.blockPosition();
		return ToolResult.ok(describe(feet, new BlockSearch(mc.level, feet, ids.stream().map(BlockSurroundings::block).toList())));
	}

	private static BlockIds.Asked asked(String id) {
		Block block = BlockSurroundings.block(id);
		return new BlockIds.Asked(id, block != null, block != null && block.defaultBlockState().isAir());
	}

	private static String describe(BlockPos feet, BlockSearch search) {
		String found = Section.of(Kv.of("OK").put("pos", BlockSurroundings.text(feet)).put("r", BlockSearch.RADIUS)
			.put("partly_loaded", search.partlyLoaded() ? true : null), NearbyList.lines(search.kinds()));
		String missing = search.kinds().stream().filter(KindNearby::none).map(KindNearby::kind).collect(Collectors.joining(","));
		return missing.isEmpty() ? found : found + "\n" + Kv.of("not_found").put("blocks", missing);
	}
}
