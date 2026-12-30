package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** What work on many blocks in one place checks before it begins. Client thread only. */
public final class Worksite {
	private Worksite() {
	}

	/**
	 * The answer to work that reaches outside the world, or null.
	 *
	 * @param what what the AI calls it, such as {@code the area}
	 * @param box  what it takes up
	 */
	public static ToolResult outsideWorld(LocalPlayer player, String what, Box box) {
		if (Stream.of(new BlockPos(box.x1(), box.y1(), box.z1()), new BlockPos(box.x2(), box.y2(), box.z2())).allMatch(player.level()::isInWorldBounds)) return null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, what + " reaches outside the world");
	}

	/**
	 * The work, when it can begin where the player is; for one in the air a {@link Landing}, or else why not.
	 *
	 * @param grid the world as this work walks in it
	 * @param left where there is something to do; with nothing to do it does not matter where the player is
	 * @param tool the name of the tool
	 */
	public static Ready ready(LocalPlayer player, Grid grid, List<Pos> left, String tool, Action work) {
		Pos place = Walking.place(player, grid);
		Pos nearest = left.stream().min(Comparator.comparingDouble(place::distance)).orElse(null);
		if (nearest == null) return Ready.to(work);
		ToolResult unable = Walking.unable(player, place, Goal.at(nearest));
		if (unable != null) return Ready.answered(unable);
		if (Landing.isNeeded(player)) return Landing.ready(player, work.doing(), work.title());
		return grid.standable(place) || grid.swims(place) ? Ready.to(work) : Ready.answered(Walking.noStart(player, tool, ""));
	}
}
