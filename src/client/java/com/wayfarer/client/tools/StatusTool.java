package com.wayfarer.client.tools;

import com.wayfarer.client.ClientThread;
import com.wayfarer.core.result.Kv;
import com.wayfarer.core.result.ToolResult;
import com.wayfarer.mcp.ToolRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/** {@code status}: whether the player is in a world, and where and how they are. */
public final class StatusTool {
	private StatusTool() {
	}

	public static void register(ToolRegistry registry) {
		registry.register("status",
			"Whether you are in a world; if so your dimension, block position (x,y,z), health, food and game mode.",
			ToolRegistry.Hints.READ, ToolRegistry.noArgs(), args -> ClientThread.call(StatusTool::read));
	}

	private static ToolResult read() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) return ToolResult.ok(Kv.of("OK").put("in_world", false));
		BlockPos pos = player.blockPosition();
		return ToolResult.ok(Kv.of("OK").put("in_world", true)
			.put("dim", mc.level.dimension().identifier())
			.put("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ())
			.put("health", player.getHealth())
			.put("food", player.getFoodData().getFoodLevel())
			.put("mode", mc.gameMode == null ? null : mc.gameMode.getPlayerMode().getName()));
	}
}
