package wayfarer.client.tools;

import wayfarer.client.ClientThread;
import wayfarer.core.observe.Compass;
import wayfarer.core.observe.MobList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.ToolRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** {@code look}: what is around the player, as a few short lines. */
public final class LookTool {
	/**
	 * Design choice: close enough to matter for the next few moves, far enough to see a mob before it reaches you.
	 * Cost: mobs farther away are not listed.
	 */
	public static final int RADIUS = 16;

	private LookTool() {
	}

	public static void register(ToolRegistry registry) {
		registry.register("look",
			"What is around you: the block you stand on, light level, whether the sky is open above, the way you face, "
				+ "time and weather in the overworld, and mobs within " + RADIUS + " blocks (other players are not listed), "
				+ "one line per species with the nearest one's position, compass direction and distance.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ClientThread.call(LookTool::read));
	}

	private static ToolResult read() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		return ToolResult.ok(describe(mc.player, mc.level));
	}

	private static String describe(LocalPlayer player, ClientLevel level) {
		BlockPos feet = player.blockPosition();
		Vec3 view = Entity.calculateViewVector(0, player.getYRot());
		StringBuilder sb = new StringBuilder();
		sb.append(Kv.of("OK")
			.put("under", BuiltInRegistries.BLOCK.getKey(level.getBlockState(feet.below()).getBlock()).getPath())
			.put("light", level.getMaxLocalRawBrightness(feet))
			.put("sky", level.canSeeSky(feet))
			.put("face", Compass.toward(view.x, view.z)));
		if (level.dimension().equals(Level.OVERWORLD)) {
			sb.append('\n').append(Kv.of("world")
				.put("time", level.isBrightOutside() ? "day" : "night")
				.put("weather", level.isThundering() ? "thunder" : level.isRaining() ? "rain" : "clear"));
		}

		Vec3 at = player.position();
		List<MobList.Mob> mobs = new ArrayList<>();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
			e -> !(e instanceof Player) && e.isAlive() && e.position().distanceTo(at) <= RADIUS)) {
			MobList.Kind kind = e.getType().getCategory() == MobCategory.MONSTER ? MobList.Kind.HOSTILE : MobList.Kind.PASSIVE;
			Vec3 p = e.position();
			mobs.add(new MobList.Mob(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), kind, p.x, p.y, p.z));
		}
		List<String> lines = MobList.lines(at.x, at.y, at.z, mobs);
		sb.append('\n').append(Kv.of("mobs").put("r", RADIUS).put("none", lines.isEmpty() ? true : null));
		for (String line : lines) sb.append("\n- ").append(line);
		return sb.toString();
	}
}
