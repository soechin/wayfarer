package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import wayfarer.client.ClientThread;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSearch;
import wayfarer.client.world.MobSight;
import wayfarer.core.observe.KindIds;
import wayfarer.core.observe.MobIds;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** {@code find_mobs}: where the nearest mobs of the kinds are that the AI names. */
public final class FindMobsTool {
	private FindMobsTool() {
	}

	public static void register(ToolRegistry registry) {
		JsonObject props = new JsonObject();
		props.add("mobs", Args.textSchema("ids of 1 to " + KindIds.MAX + " kinds of mobs, separated by commas, such as slime,enderman. Without brackets: "
			+ "villager stands for those of every profession, and wolf for wild and tame ones"));
		registry.register("find_mobs",
			"Finds the nearest mobs of any kinds that you name, for example monsters, animals or villagers, up to " + MobSearch.RADIUS + " blocks away in every "
				+ "direction, also those behind rock. Call it whenever you look for a mob that get_surroundings does not list, and to see from far away "
				+ "whether one is at a place. To get to one, go beside it with goto. Mobs move, so call it again on the way. "
				+ "The reply has one line per kind, nearest first: n= is how many there are, pos=, dir= and dist= are the position, compass direction and "
				+ "distance of the nearest one, and others= the positions of the next nearest. Villagers have one line for each profession, such as "
				+ "villager[farmer]. " + PetText.LINES + "r= is how far it has looked. It is less than " + MobSearch.RADIUS + " when your game is told less of the world, or of one of "
				+ "these kinds: up to 64 blocks for fish and 80 for bats and dolphins, so name those in a call of their own. not_found mobs= names the kinds of "
				+ "which there is none up to there: to look elsewhere, go there with goto, and call it again. partly_loaded=true means that a "
				+ "part of the area is still unknown, for example because you have just come here: when nothing here fits, call it again.",
			ToolRegistry.Hints.READ, Args.schema(props), args -> {
				List<String> ids = KindIds.parse(Args.text(args, "mobs"));
				return ClientThread.call(() -> find(ids));
			});
	}

	private static ToolResult find(List<String> ids) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		Map<String, EntityType<?>> kinds = new LinkedHashMap<>();
		for (String id : ids) kinds.put(id, MobSight.kind(id));
		ToolResult refused = MobIds.refusal(ids.stream().map(id -> new MobIds.Asked(id, MobSearch.isMob(kinds.get(id)))).toList());
		if (refused != null) return refused;
		MobSearch search = MobSearch.of(mc, player, kinds.values());
		Set<EntityType<?>> there = search.mobs().stream().map(Mob::getType).collect(Collectors.toSet());
		return KindIds.found(Kv.of("OK").put("pos", BlockSurroundings.text(player.blockPosition())).put("r", search.radius())
				.put("partly_loaded", search.partlyLoaded() ? true : null),
			NearbyList.lines(player.getX(), player.getY(), player.getZ(), search.mobs().stream()
				.map(mob -> new NearbyList.Thing(MobSight.kind(player, mob), mob.getX(), mob.getY(), mob.getZ())).toList()),
			"mobs", ids.stream().filter(id -> !there.contains(kinds.get(id))).toList());
	}
}
