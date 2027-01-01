package wayfarer.client.road;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.hud.HudText;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.KeptBlock;
import wayfarer.core.road.Obstacle;
import wayfarer.core.road.RoadProgress;

import java.util.Set;
import java.util.concurrent.Future;

/** Makes roads for the player to walk on, one {@link RoadWork} at a time. Client thread only. */
public final class RoadMaking {
	private final PlayerControl control;

	public RoadMaking(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can walk, dig and place blocks, and starts making a road to {@code target} until {@code cancelled} is done. For a
	 * player in the air it starts a {@link Landing} instead, because the road begins where they come down.
	 */
	public Started start(BlockPos target, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("place");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		if (!player.level().isInWorldBounds(target)) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, BlockSurroundings.text(target) + " is outside the world"));
		}
		ToolResult beyond = Walking.beyondBorder(player, Goal.at(BlockSurroundings.pos(target)));
		if (beyond != null) return Started.answered(beyond);
		if (Landing.isNeeded(player)) return control.start(player, landing(player, target), cancelled);
		RoadAim aim = new RoadAim("make_path", true, NaturalDigging::isNatural, _ -> false, new Torches(player), () -> false);
		Ready road = toward(player, BlockSurroundings.pos(target), aim);
		ToolResult kept = road.action() == null ? null : kept(player, target, aim);
		return kept == null ? control.start(player, road, cancelled) : Started.answered(kept);
	}

	/** The answer when a block at the target itself keeps every road from it, so that nobody searches for one; null when none does. */
	private static ToolResult kept(LocalPlayer player, BlockPos target, RoadAim aim) {
		RoadGround ground = new RoadGround(player, aim, aim.kept(), Set.of());
		KeptBlock kept = KeptBlock.at(ground, ground.nearestPlace(BlockSurroundings.pos(target)));
		if (kept == null) return null;
		BlockPos at = BlockSurroundings.at(kept.pos());
		boolean unbreakable = kept.why() == Obstacle.UNBREAKABLE;
		return ToolResult.error(ErrorCode.NO_PATH, "no way ends at " + BlockSurroundings.text(target) + ", because " + BlockSurroundings.name(player.level(), at)
			+ (unbreakable ? " is in that place, and you cannot break it" : " is in that place, and make_path digs only natural blocks"),
			"call make_path with a place beside it as the target" + (unbreakable ? "" : "; when you want to stand in its place, call break_block for it from there"));
	}

	/** Making a road to {@code target}, or why none can begin where the player is. */
	public static Ready toward(LocalPlayer player, Pos target, RoadAim aim) {
		RoadGround ground = new RoadGround(player, aim, aim.kept(), Set.of());
		Pos start = Walking.place(player, ground);
		if (!ground.standable(start) && !ground.swims(start)) return Ready.answered(Walking.noStart(player, aim.tool(), ""));
		return Ready.to(new RoadWork(player, new RoadProgress(start, ground.nearestPlace(target), aim.near()), aim));
	}

	private static Ready landing(LocalPlayer player, BlockPos target) {
		String at = BlockSurroundings.text(target);
		return Landing.ready(player, "making a path to " + at, HudText.MAKING_PATH.of(at));
	}
}
