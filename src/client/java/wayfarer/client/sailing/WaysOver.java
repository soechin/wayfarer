package wayfarer.client.sailing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.going.PartWay;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.sailing.Launch;
import wayfarer.core.sailing.Shore;
import wayfarer.core.sailing.Voyage;
import wayfarer.core.sailing.WaterSearch;
import wayfarer.core.sailing.WaterSearch.Gain;
import wayfarer.core.sailing.Waters;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Looks for the ways over the water for one call. Client thread only.
 *
 * @param before    how far away from the target the player was when it began
 * @param underFire whether something hurts the player where they are that they do not get to
 */
record WaysOver(LocalPlayer player, Goal goal, double before, Predicate<LocalPlayer> underFire) {
	/**
	 * What was found for a player who is not in a boat.
	 *
	 * @param found  what came of the search for a way
	 * @param beside the place that they get to the soonest from which they can get into a boat on the water, or null when there is none. One from which they also pick
	 *               it up when they break it comes first
	 */
	record OnFoot(WaterSearch.Found found, Pos beside) {
	}

	static WaysOver of(LocalPlayer player, Goal goal, Predicate<LocalPlayer> underFire) {
		return new WaysOver(player, goal, goal.distance(BlockSurroundings.pos(player.blockPosition())), underFire);
	}

	/** Whether the player had better not wait here for the next call. */
	boolean isUnderFire() {
		return underFire.test(player);
	}

	/** The water as it is now for that boat. */
	Waters waters(AbstractBoat boat) {
		return new BoatWaters(player, boat);
	}

	/** The way for a player who sits in it, or null when there is none. */
	Voyage afloat(AbstractBoat boat) {
		return WaterSearch.find(waters(boat), new LevelGrid(player), Launch.afloat(Boats.read(boat), Boats.height(boat)), goal, Gain.afloat(before)).voyage();
	}

	/** Whether it floats where it could go anywhere at all, and does not lie on land, for example. */
	boolean floats(AbstractBoat boat) {
		Waters waters = waters(boat);
		return Launch.afloat(Boats.read(boat), Boats.height(boat)).stream().anyMatch(start -> waters.carries(start.corner()));
	}

	/** The way for one who walks to the water first, or does it from where they swim, and gets into that boat there. */
	OnFoot onFoot(Grid grid, Pos place, AbstractBoat floating) {
		List<Pos> its = Launch.afloat(Boats.read(floating), Boats.height(floating)).stream().map(Voyage.Start::corner).toList();
		return onFoot(grid, place, floating, its::contains);
	}

	/** The same for one who puts a boat onto the water there. */
	OnFoot onFoot(Grid grid, Pos place, Item carried) {
		AbstractBoat unlaunched = Boats.unlaunched(player, carried);
		return onFoot(grid, place, unlaunched, corner -> Launching.obstacle(player, unlaunched, corner) == null);
	}

	/** @param begins on which corners that boat can be when they get into it */
	private OnFoot onFoot(Grid grid, Pos place, AbstractBoat boat, Predicate<Pos> begins) {
		Map<Pos, Double> walks = grid.swims(place) ? Map.of(Launch.surface(grid, place), 0.0) : Region.around(grid, place, PathFinder.MAX_VISITED).ticks();
		Map<Pos, Double> places = new HashMap<>(walks);
		places.keySet().removeIf(one -> !one.sameColumn(place) && !PartWay.mayStop(grid, one) || PathFinder.tooFar(place, Goal.at(one)));
		Waters waters = waters(boat);
		List<Voyage.Start> starts = Launch.from(places, waters).stream().filter(start -> begins.test(start.corner()) && Launching.isOpen(player, grid, start)).toList();
		Comparator<Voyage.Start> high = Comparator.comparing(start -> !Shore.picksUp(grid.floor(start.from()), start.corner().y()));
		Pos beside = starts.stream().filter(start -> waters.carries(start.corner())).min(high.thenComparingDouble(Voyage.Start::ticks)).map(Voyage.Start::from).orElse(null);
		return new OnFoot(WaterSearch.find(waters, new LevelGrid(player), starts, goal, Gain.onFoot(before, walks)), beside);
	}
}
