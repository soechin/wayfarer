package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import wayfarer.client.ClientThread;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.PlaceWatch;
import wayfarer.core.places.Here;
import wayfarer.core.places.UsedPlace;
import wayfarer.core.places.UsedPlaces;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;
import wayfarer.notes.PlaceMemory;

import java.util.List;
import java.util.function.BiFunction;

/** {@code find_places}: where the chests, beds, portals and the like are that the player has used, and what was in the chests. */
public final class FindPlacesTool {
	/**
	 * What the client thread says to a call.
	 *
	 * @param refusal why there is nothing to tell, or null
	 * @param reply   makes the reply out of what is remembered
	 */
	private record Asked(ToolResult refusal, PlaceMemory memory, Here here, BiFunction<UsedPlaces, Here, ToolResult> reply) {
		static Asked refused(ToolResult refusal) {
			return new Asked(refusal, null, null, null);
		}
	}

	private FindPlacesTool() {
	}

	public static void register(ToolRegistry registry, PlaceWatch watch) {
		JsonObject props = new JsonObject();
		props.add("items", Args.textSchema("ids of items, separated by commas, such as quartz,cobblestone: tells only the chests that had one of them, and only how many "
			+ "of these"));
		props.add("kinds", Args.textSchema("ids of blocks, separated by commas, such as bed,nether_portal,furnace: tells only these places. bed stands for a bed of "
			+ "any color, and so does every other end of an id: furnace also for blast_furnace. chest stands for everything that the tool chest opens, barrel and "
			+ "shulker_box included"));
		registry.register("find_places",
			"Tells where the places are that you or the user have used in this world, at any distance, in every dimension and also before a restart: chests with what "
				+ "was in them, beds, portals, and every other block that opens a screen, for example crafting_table, furnace and anvil. The game remembers each of "
				+ "them by itself when it is used, and forgets it when it sees that the block is gone. Give items or kinds to be told only of some; without both it "
				+ "tells all. For blocks that nobody has used yet, call find_blocks. The reply has n= how many places there are, and a line for each: those in your "
				+ "dimension first, nearest first, with dir= the compass direction and dist= the distance in blocks, then those in other dimensions, with dim=. pos= "
				+ "is the position, other_half= that of the other half of a large chest, and ago= how long ago it was used, in seconds of game time. spawn=true marks "
				+ "the place where you come back to life. leads_to= and came_out= are the dimension and the position where you came out the last time that you went "
				+ "into a portal; you have not gone into one without them, but come out of it. For a chest, chest_free= is how many of its slots were empty and "
				+ "items= what was in it when it was closed, each id with how many; with the argument items, it names only those. Others, hoppers and copper golems can "
				+ "have changed that since; chest tells what is in it now. Every ender_chest has the same in it, so only the one that you used last is told, without "
				+ "pos= when it is gone. not_found names the items or kinds of which nothing is remembered. left_out= is how many places did not fit into the reply.",
			ToolRegistry.Hints.READ, Args.schema(props, "items", "kinds"), args -> {
				List<String> items = Args.optionalTexts(args, "items");
				List<String> kinds = Args.optionalTexts(args, "kinds");
				if (!items.isEmpty() && !kinds.isEmpty()) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "items and kinds do not go together", "call find_places once for each");
				}
				Asked asked = ClientThread.call(() -> ask(watch, items, kinds));
				return asked.refusal() != null ? asked.refusal() : asked.memory().tell(places -> asked.reply().apply(places, asked.here()));
			});
	}

	private static Asked ask(PlaceWatch watch, List<String> items, List<String> kinds) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return Asked.refused(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"));
		PlaceMemory memory = watch.here(mc);
		if (memory == null) {
			return Asked.refused(ToolResult.error(ErrorCode.NOT_ALLOWED, "the game does not say which server this is, so the places here are not remembered",
				"call find_blocks to find blocks near you"));
		}
		for (String item : items) {
			if (Carried.item(item) == null) return Asked.refused(Carried.noItem(item));
		}
		List<String> kindIds = kinds.stream().map(kind -> kind.replaceFirst("^minecraft:", "")).distinct().toList();
		for (String kind : kindIds) {
			if (BuiltInRegistries.BLOCK.stream().map(Block::defaultBlockState).noneMatch(state -> UsedPlace.isKind(BlockSurroundings.id(state), kind))) {
				return Asked.refused(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no block " + kind, "write its id, such as crafting_table, or bed for every color"));
			}
		}
		Here here = new Here(mc.level.dimension().identifier().toString(), BlockSurroundings.pos(mc.player.blockPosition()), mc.level.getGameTime());
		if (!items.isEmpty()) {
			List<String> itemIds = items.stream().map(item -> Carried.id(Carried.item(item))).distinct().toList();
			return new Asked(null, memory, here, (places, now) -> places.withItems(now, itemIds));
		}
		return new Asked(null, memory, here, kindIds.isEmpty() ? UsedPlaces::all : (places, now) -> places.ofKinds(now, kindIds));
	}
}
