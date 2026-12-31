package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ToolResult;

/**
 * Gets a player off a ladder, vines or scaffolding, to the nearest place where somebody stands who does not climb, because what they are to do begins only there. The
 * reply is that of a {@link Landing}.
 */
record GettingOff(LocalPlayer player, Action walk, String doing, Phrase title) implements Action {
	/**
	 * Whether the player hangs or stands on such a thing, also on the upper edge of a ladder, and no way that does not climb begins there. Vanilla: whoever flies
	 * does not hang ({@code Player.onClimbable}). Whoever {@link Landing#hasSunk} gets on top first.
	 */
	static boolean isNeeded(LocalPlayer player) {
		if (Landing.hasSunk(player)) return false;
		Grid walked = Walking.around(player);
		Pos place = Walking.place(player, walked);
		if (walked.standable(place) || walked.swims(place)) return false;
		Grid climbed = Walking.climbing(player);
		Pos start = Walking.place(player, climbed);
		return climbed.hangs(start) ? player.onClimbable() || player.onGround() : player.onGround() && climbed.standable(start);
	}

	/** For one who has to; the answer when no way leads off it. */
	static Ready ready(LocalPlayer player, String doing, Phrase title) {
		Grid walked = Walking.around(player);
		Grid climbed = Walking.climbing(player);
		Pos start = Walking.place(player, climbed);
		PathFinder.Result way = PathFinder.nearest(climbed, start, walked::standable);
		if (!way.found()) return Ready.answered(Walking.notStanding(player, ""));
		return Ready.to(new GettingOff(player, Walking.along(player, climbed, Goal.at(way.steps().getLast()), start, way.steps(), false), doing, title));
	}

	@Override
	public ClientInput input() {
		return walk.input();
	}

	@Override
	public Way way() {
		return walk.way();
	}

	@Override
	public int maxTicks() {
		return walk.maxTicks();
	}

	@Override
	public ToolResult tick() {
		ToolResult reply = walk.tick();
		return reply == null || !reply.ok() ? reply : Landing.DOWN;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return walk.interrupted(why);
	}
}
