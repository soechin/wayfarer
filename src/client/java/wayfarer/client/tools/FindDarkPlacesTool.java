package wayfarer.client.tools;

import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.road.Torches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.DarkSearch;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.observe.Box;
import wayfarer.core.observe.DarkPlaces;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.ToolRegistry;

/** {@code find_dark_places}: where in a box it is so dark that monsters appear. */
public final class FindDarkPlacesTool {
	/**
	 * Design choice: as many as a design has at most, which is a large house with what is around it. Measured with a temporary game test on an Apple M6:
	 * looking at as many took 1 ms where nearly all is air or rock and 12 ms with a floor in every third layer, but 10 and 46 ms at the first call after
	 * a start of the game. Cost: that one can be seen as a short stutter, and a larger area takes several calls.
	 */
	private static final int MAX_PLACES = AreaReader.MAX_PLACES;

	private FindDarkPlacesTool() {
	}

	public static void register(ToolRegistry registry) {
		registry.register("find_dark_places",
			"Finds the places in a box between two corners where it is so dark that monsters appear, in rooms, caves and the open alike: each has a floor that "
				+ "holds a monster, room for one above it, and too little light. Both corners belong to the box, and it has at most " + MAX_PLACES + " blocks, such as "
				+ "40 by 20 by 40; for a larger area, call it once for each part. The reply has a line for each of two kinds. dark_always are places where "
				+ "monsters appear by day as well, such as in a cave or a closed room. dark_at_night are places that the sky lights by day, so that monsters "
				+ "appear there only at night and in a thunderstorm. n= is how many there are, pos=, dir= and dist= are the position, compass direction and "
				+ "distance of the nearest one, and others= the positions of up to " + (NearbyList.MAX_EACH - 1) + " more. Each position is the free place above the floor, "
				+ "where a torch can go with place_block. The positions of one line are at least " + Torches.LIGHT + " blocks apart, because the light of a torch ends "
				+ "there. The places in between are only counted: once there is light at the positions, call it again to see what is left. none=true means that there is no such place "
				+ "in the box. partly_loaded=true means that your game does not know the light in a part of the box: go closer with goto, and call it again. "
				+ "Some monsters do not go by light and appear in bright places as well, such as slimes, phantoms and most of those in the nether.",
			ToolRegistry.Hints.READ, AreaArgs.schema(), args -> {
				Box area = AreaArgs.read(args);
				return ClientThread.call(() -> find(area));
			});
	}

	private static ToolResult find(Box area) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		ToolResult refused = area.refusal(MAX_PLACES);
		if (refused != null) return refused;
		DarkPlaces found = new DarkPlaces(BlockSurroundings.pos(mc.player.blockPosition()), Torches.LIGHT);
		DarkSearch.search(mc.level, area, found);
		return ToolResult.ok(found.describe(area));
	}
}
