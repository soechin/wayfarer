package wayfarer.client.escaping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.function.IntPredicate;

/** The ways out of lava and out of the fire, from where the player is now. Client thread only. */
final class Shore {
	/**
	 * How the search for a way went.
	 *
	 * @param walk the way, or null if there is none
	 * @param none whether there is none, rather than that nobody can tell yet, because the player is in the air beside the lava, or that it is too long
	 */
	record Way(Action walk, boolean none) {
	}

	private Shore() {
	}

	/** To the nearest place to stand. */
	static Way ashore(LocalPlayer player) {
		Grid grid = Walking.around(player, LevelGrid.inLava(Minecraft.getInstance().level));
		Pos place = Walking.place(player, grid);
		if (!grid.swims(place) && !grid.standable(place)) return new Way(null, false);
		return along(player, grid, place, PathFinder.ashore(grid, place));
	}

	/** To a place where nothing beside it hurts. */
	static Way away(LocalPlayer player) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		return along(player, grid, place, PathFinder.away(grid, place));
	}

	/**
	 * Into water nearby.
	 *
	 * @param near whether that is worth it when it is so many steps away
	 */
	static Way toWater(LocalPlayer player, IntPredicate near) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		PathFinder.Result way = PathFinder.toWater(grid, place);
		return way.found() && !near.test(way.steps().size()) ? new Way(null, false) : along(player, grid.intoWater(), place, way);
	}

	private static Way along(LocalPlayer player, Grid grid, Pos place, PathFinder.Result way) {
		if (!way.found()) return new Way(null, true);
		Goal end = Goal.at(way.steps().isEmpty() ? place : way.steps().getLast());
		return new Way(Walking.along(player, grid, end, place, way.steps(), false), false);
	}
}
