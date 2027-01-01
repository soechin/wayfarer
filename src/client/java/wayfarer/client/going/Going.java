package wayfarer.client.going;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.DoorWalk;
import wayfarer.client.road.WayAhead;
import wayfarer.core.going.Journey;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.hud.HudText;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Walks the player somewhere, also through doors that they open and close, one {@link DoorWalk} at a time. */
public final class Going {
	private final PlayerControl control;

	public Going(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Finds a route to {@code goal}, or a part of one when that is far away, and starts to walk it until {@code cancelled} is done. For a player in the air it
	 * starts a {@link Landing} instead, because how long the walk takes is only known from there. Client thread only.
	 *
	 * @param anyway whether to stop also where whoever slips dies
	 */
	public Started start(Goal goal, boolean anyway, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unable = Walking.unable(player);
		if (unable == null) unable = Walking.beyondBorder(player, goal);
		if (unable != null) return Started.answered(unable);
		if (Landing.isNeededToClimb(player)) return control.start(player, landing(player, goal), cancelled);
		RouteSearch search = new RouteSearch();
		WayAhead way = WayAhead.find(player, goal, anyway, search);
		return way.route() == null ? Started.answered(way.none())
			: control.start(player, new DoorWalk(player, goal, new Journey(search, way.route()), () -> Walking.climbing(player),
				(grid, start, steps) -> Walking.sprinting(player, grid, goal, start, steps), () -> WayAhead.find(player, goal, anyway, search), true), cancelled);
	}

	/** Brings the player down before they walk there. */
	static Landing landing(LocalPlayer player, Goal goal) {
		return Landing.toClimb(player, goal, "walking to " + Walking.text(goal), HudText.WALKING.of(Walking.text(goal)));
	}
}
