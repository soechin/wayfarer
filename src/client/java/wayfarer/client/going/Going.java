package wayfarer.client.going;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.nav.Walking;
import wayfarer.core.going.Journey;
import wayfarer.core.going.RouteSearch;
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
	 * Finds a route to {@code goal} and starts to walk it until {@code cancelled} is done. A player in the air comes down first, and then the reply says
	 * no more than that: how long the walk takes is only known from there, so it needs another start, see {@link #startsAgain}. Client thread only.
	 */
	public Started start(Goal goal, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unable = Walking.unable(player, Walking.place(player, Walking.around(player)), goal);
		if (unable != null) return Started.answered(unable);
		if (Landing.isNeeded(player)) return control.start(player, new Landing(player, goal), cancelled);
		RouteSearch search = new RouteSearch();
		WayAhead way = WayAhead.find(player, goal, search);
		return way.route() == null ? Started.answered(way.none())
			: control.start(player, new DoorWalk(player, goal, search, new Journey(search, way.route())), cancelled);
	}

	/** Whether that is the reply to a {@link #start} after which the player has only come down. On any thread. */
	public static boolean startsAgain(ToolResult reply) {
		return reply.equals(Landing.DOWN);
	}
}
