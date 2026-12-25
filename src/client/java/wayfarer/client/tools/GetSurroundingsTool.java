package wayfarer.client.tools;

import wayfarer.client.ClientThread;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.client.world.Professions;
import wayfarer.client.world.NotableBlocks;
import wayfarer.client.world.SkyWatch;
import wayfarer.core.observe.Coords;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.observe.Sky;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.ToolRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** {@code get_surroundings}: what is around the player, as a few short lines. */
public final class GetSurroundingsTool {
	private GetSurroundingsTool() {
	}

	public static void register(ToolRegistry registry) {
		registry.register("get_surroundings",
			"Tells what is around you now. Call it when you come to a new place, before you cross a gap or fight, and to know the time or the weather. "
				+ "Its first line has pos=, your block position (x,y,z), under=, the block you stand on, and biome=. In the overworld it also has weather= and "
				+ "time=: day; dusk, when it gets dark and you can sleep; night, when monsters appear in the open; dawn, when no more of them appear, but those "
				+ "that are there do not burn yet. "
				+ "Four lists follow, each with the distance r= up to which it looks, and none=true when it is empty. animals has those that are friendly, such as "
				+ "cows and sheep, up to " + Nearby.ANIMAL_RADIUS + " blocks away; the others look " + Nearby.RADIUS + " blocks far. mobs has all other mobs, with the "
				+ "profession of a villager in brackets, such as villager[farmer]; other players are in no list. drops has the items that lie around, such as "
				+ "what you lost when you died, and n= counts items, not piles: go to them with goto to pick them up. "
				+ "blocks has only these kinds, also those hidden behind other blocks: logs, crimson and warped stems, ores, ancient debris, water and lava (sources "
				+ "and what flows from them), fire, obsidian, crafting tables, furnaces, blast furnaces, smokers, enchanting tables, bookshelves, sugar cane, anvils, "
				+ "grindstones, smithing tables, stonecutters, brewing stands, nether wart, chests, barrels, shulker boxes, beds, signs, lecterns, portals, end portal "
				+ "frames, melons, pumpkins, and wheat, carrots, potatoes, beetroots, sweet berries and cocoa that are fully grown. For any other kind, or farther "
				+ "away, call find_blocks; to see every block of a place, call inspect_area. Read signs and lecterns with read_text, harvest the grown crops with "
				+ "break_block, and go through a portal with enter_portal. Each list has one line per kind, nearest first: pos=, dir= (compass direction) and dist= "
				+ "are for the nearest one, and others= has the positions of the next nearest. "
				+ "When the time or the weather changes later, the next successful reply of any tool ends with the line time_changed or weather_changed, which says "
				+ "what it is now.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ClientThread.call(GetSurroundingsTool::read));
	}

	private static ToolResult read() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		return ToolResult.ok(describe(mc.player, mc.level));
	}

	/** Its id, and for a villager with a profession that as well, because it decides what they trade. */
	private static String kind(Mob mob) {
		String profession = mob instanceof Villager villager ? Professions.of(villager) : null;
		return MobSight.id(mob.getType()) + (profession == null ? "" : "[" + profession + "]");
	}

	private static String describe(LocalPlayer player, ClientLevel level) {
		Sky sky = SkyWatch.sky(level);
		StringBuilder sb = new StringBuilder();
		sb.append(Kv.of("OK")
			.put("pos", Coords.block(player.getX(), player.getY(), player.getZ()))
			.put("under", BlockSurroundings.under(player))
			.put("biome", BlockSurroundings.biome(player))
			.put("time", sky == null ? null : sky.time())
			.put("weather", sky == null ? null : sky.weather()));

		Vec3 at = player.position();
		List<NearbyList.Thing> mobs = new ArrayList<>();
		List<NearbyList.Thing> animals = new ArrayList<>();
		for (Mob e : Nearby.of(Mob.class, player)) {
			(Nearby.isAnimal(e) ? animals : mobs).add(new NearbyList.Thing(kind(e), e.getX(), e.getY(), e.getZ()));
		}
		list(sb, "mobs", Nearby.RADIUS, NearbyList.lines(at.x, at.y, at.z, mobs));
		list(sb, "animals", Nearby.ANIMAL_RADIUS, NearbyList.lines(at.x, at.y, at.z, animals));
		List<NearbyList.Thing> drops = new ArrayList<>();
		for (ItemEntity e : Nearby.of(ItemEntity.class, player)) {
			ItemStack pile = e.getItem();
			drops.add(new NearbyList.Thing(Carried.id(pile.getItem()), pile.getCount(), e.getX(), e.getY(), e.getZ()));
		}
		list(sb, "drops", Nearby.RADIUS, NearbyList.lines(at.x, at.y, at.z, drops));
		BlockPos feet = player.blockPosition();
		list(sb, "blocks", Nearby.RADIUS, NearbyList.lines(feet.getX(), feet.getY(), feet.getZ(), NotableBlocks.near(level, feet, Nearby.RADIUS)));
		return sb.toString();
	}

	private static void list(StringBuilder sb, String what, int radius, List<String> lines) {
		sb.append('\n').append(Section.of(Kv.of(what).put("r", radius).put("none", lines.isEmpty() ? true : null), lines));
	}
}
