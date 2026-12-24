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
			"What is around you: your block position (x,y,z), the block you stand on, the biome, in the overworld the time (day; dusk: it gets dark, and you can sleep; "
				+ "night: monsters appear in the open; dawn: no more of them appear, but those that are there do not burn yet) and the "
				+ "weather, the animals, such as cows and sheep, within " + Nearby.ANIMAL_RADIUS + " blocks, and within " + Nearby.RADIUS
				+ " blocks the other mobs (players are not listed; villagers have their profession in brackets, such as villager[farmer]), the drops (items that lie around, such as what you lost when you died; n= "
				+ "counts the items, not the piles) and the logs, ores, water and lava (sources and what flows from them alike), fire, obsidian, "
				+ "crafting tables, furnaces, blast furnaces, smokers, enchanting tables, bookshelves, sugar cane, anvils, grindstones, smithing "
				+ "tables, stonecutters, brewing stands, nether wart, chests, beds, signs and lecterns (read them with read_text), portals, end portal frames, melons, pumpkins and other crops "
				+ "that are fully grown (harvest them with break_block), even those hidden behind other blocks. One line per kind, nearest first, "
				+ "with the nearest one's position, compass direction and distance, and the positions of the next nearest of that kind in others=. "
				+ "To look for any other kind of block, or farther away, call find_blocks; to see every block of a place, call inspect_area. When "
				+ "the time or the weather changes later, the next successful reply of any tool ends with events, and a line time_changed or "
				+ "weather_changed with what it is now.",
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
