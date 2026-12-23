package wayfarer.client.tools;

import wayfarer.client.ClientThread;
import wayfarer.client.world.BlockSurroundings;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** {@code get_surroundings}: what is around the player, as a few short lines. */
public final class GetSurroundingsTool {
	/**
	 * Design choice: close enough to matter for the next few moves, far enough to see a mob before it reaches you.
	 * Cost: mobs and blocks farther away are not listed.
	 */
	public static final int RADIUS = 16;

	private GetSurroundingsTool() {
	}

	public static void register(ToolRegistry registry) {
		registry.register("get_surroundings",
			"What is around you: your block position (x,y,z), the block you stand on, in the overworld the time (day; dusk: it gets dark; "
				+ "night: monsters appear in the open; dawn: no more of them appear, but those that are there do not burn yet) and the "
				+ "weather, and within " + RADIUS
				+ " blocks the mobs (other players are not listed) and the logs, ores, water, lava, fire, crafting tables, furnaces, chests, "
				+ "beds and portals, even those hidden behind other blocks. One line per kind, nearest first, with the nearest one's "
				+ "position, compass direction and distance, and the positions of the next nearest of that kind in others=. When the time or "
				+ "the weather changes later, the next successful reply of any tool ends with events, and a line time_changed or "
				+ "weather_changed with what it is now.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ClientThread.call(GetSurroundingsTool::read));
	}

	private static ToolResult read() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		return ToolResult.ok(describe(mc.player, mc.level));
	}

	private static String describe(LocalPlayer player, ClientLevel level) {
		Sky sky = SkyWatch.sky(level);
		StringBuilder sb = new StringBuilder();
		sb.append(Kv.of("OK")
			.put("pos", Coords.block(player.getX(), player.getY(), player.getZ()))
			.put("under", BlockSurroundings.under(player))
			.put("time", sky == null ? null : sky.time())
			.put("weather", sky == null ? null : sky.weather()));

		Vec3 at = player.position();
		List<NearbyList.Thing> mobs = new ArrayList<>();
		for (Mob e : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
			e -> e.isAlive() && e.position().distanceTo(at) <= RADIUS)) {
			Vec3 p = e.position();
			mobs.add(new NearbyList.Thing(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), p.x, p.y, p.z));
		}
		list(sb, "mobs", NearbyList.lines(at.x, at.y, at.z, mobs));
		BlockPos feet = player.blockPosition();
		list(sb, "blocks", NearbyList.lines(feet.getX(), feet.getY(), feet.getZ(), NotableBlocks.near(level, feet, RADIUS)));
		return sb.toString();
	}

	private static void list(StringBuilder sb, String what, List<String> lines) {
		sb.append('\n').append(Section.of(Kv.of(what).put("r", RADIUS).put("none", lines.isEmpty() ? true : null), lines));
	}
}
