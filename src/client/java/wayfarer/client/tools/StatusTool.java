package wayfarer.client.tools;

import wayfarer.client.ClientThread;
import wayfarer.core.control.Control;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.ToolRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/** {@code status}: whether the player is in a world, and where and how they are. */
public final class StatusTool {
	private StatusTool() {
	}

	public static void register(ToolRegistry registry, Control control) {
		registry.register("status",
			"Whether the player paused you (paused=true; only status works then), whether you are in a world, and if so "
				+ "your dimension, block position (x,y,z), health, food and game mode.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), _ -> ClientThread.call(() -> read(control)));
	}

	private static ToolResult read(Control control) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		Kv kv = Kv.of("OK").put("paused", control.paused() ? true : null);
		if (player == null || mc.level == null) return ToolResult.ok(kv.put("in_world", false));
		BlockPos pos = player.blockPosition();
		return ToolResult.ok(kv.put("in_world", true)
			.put("dim", mc.level.dimension().identifier())
			.put("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ())
			.put("health", player.getHealth())
			.put("food", player.getFoodData().getFoodLevel())
			.put("mode", mc.gameMode == null ? null : mc.gameMode.getPlayerMode().getName()));
	}
}
