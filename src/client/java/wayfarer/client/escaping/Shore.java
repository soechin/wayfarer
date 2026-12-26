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
	 * @param walk  the way, or null if there is none
	 * @param steps how many steps it has
	 * @param none  whether there is none, rather than that nobody can tell yet, because the player is in the air beside the lava, or that it is too long
	 */
	record Way(Action walk, int steps, boolean none) {
		private static final Way UNKNOWN = new Way(null, 0, false);
	}

	private Shore() {
	}

	/** Whether the player is where a way ashore can begin, rather than in the air beside the lava. */
	static boolean isKnown(LocalPlayer player) {
		Grid grid = inLava(player);
		Pos place = Walking.place(player, grid);
		return grid.swims(place) || grid.standable(place);
	}

	/** The blocks around the player, who swims in lava as in water. */
	static Grid inLava(LocalPlayer player) {
		return Walking.around(player, LevelGrid.inLava(Minecraft.getInstance().level));
	}

	/** To the nearest place to stand. */
	static Way ashore(LocalPlayer player) {
		if (!isKnown(player)) return Way.UNKNOWN;
		Grid grid = inLava(player);
		Pos place = Walking.place(player, grid);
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
		return way.found() && !near.test(way.steps().size()) ? Way.UNKNOWN : along(player, grid.intoWater(), place, way);
	}

	private static Way along(LocalPlayer player, Grid grid, Pos place, PathFinder.Result way) {
		if (!way.found()) return new Way(null, 0, true);
		Goal end = Goal.at(way.steps().isEmpty() ? place : way.steps().getLast());
		return new Way(Walking.along(player, grid, end, place, way.steps(), false), way.steps().size(), false);
	}
}
