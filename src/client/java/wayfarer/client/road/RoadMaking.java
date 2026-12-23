package wayfarer.client.road;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.RoadProgress;

import java.util.Set;
import java.util.concurrent.Future;

/** Makes roads for the player to walk on, one {@link RoadWork} at a time. Client thread only. */
public final class RoadMaking {
	private final PlayerControl control;

	public RoadMaking(PlayerControl control) {
		this.control = control;
	}

	/** Checks whether the player can walk and dig, and starts making a road to {@code target} until {@code cancelled} is done. */
	public Started start(BlockPos target, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableTo("dig");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unable = Walking.unable(player);
		if (unable != null) return Started.answered(unable);
		if (!player.level().isInWorldBounds(target)) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, BlockSurroundings.text(target) + " is outside the world"));
		}
		RoadGround ground = new RoadGround(player, Set.of());
		Pos start = Walking.place(player, ground);
		if (!ground.standable(start)) return Started.answered(Walking.notStanding(player, ""));
		Pos end = ground.nearestPlace(new Pos(target.getX(), target.getY(), target.getZ()));
		return control.start(player, new RoadWork(player, new RoadProgress(start, end)), cancelled);
	}
}
