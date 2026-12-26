package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.nav.Walking;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Stop;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.road.Attempts;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Why some blocks are left when a call ends. What takes long to find out is found out once for all of them. Client thread only. */
final class Reasons {
	private final LocalPlayer player;
	private final Site site;
	private final Attempts attempts;
	private final Helpers helpers;
	private final Stop stop;
	private final boolean over;
	private final Set<Pos> closing;
	private final Set<Pos> left;
	private final Map<Pos, Pos> begins;
	private final Function<Pos, String> carried;
	/** What was found out for a place, because others wait for it. */
	private final Map<Pos, String> known = new HashMap<>();
	/** From where they get to only through a door, or null as long as nobody has asked. */
	private Views reach;

	/**
	 * @param stop    why no further block was begun, or null
	 * @param over    whether nothing more could be done, and not only not yet
	 * @param closing those that were left because they would part the player from others for which they lack the blocks
	 */
	Reasons(LocalPlayer player, Site site, Attempts attempts, Helpers helpers, Stop stop, boolean over, Set<Pos> closing, List<Pos> left) {
		this.player = player;
		this.site = site;
		this.attempts = attempts;
		this.helpers = helpers;
		this.stop = stop;
		this.over = over;
		this.closing = closing;
		this.left = Set.copyOf(left);
		begins = Hold.begins(left, site::isSolid);
		carried = site.carried();
	}

	/** What keeps the block out, or null when it was not its turn yet, or there is none of it. */
	String of(Pos place) {
		if (!known.containsKey(place)) known.put(place, find(place));
		return known.get(place);
	}

	private String find(Pos place) {
		if (!site.isLoaded(place) || helpers.has(place)) return null;
		if (site.space(place) == Site.Space.TAKEN) return BuildRules.taken(site.there(place));
		// What went wrong with it is why the call has stopped, too.
		if (!attempts.isOpen(place) || stop == Stop.STUCK) return attempts.why(place);
		if (stop != null || carried.apply(place) == null) return null;
		if (site.falls(place)) return BuildRules.falls(site.wanted(place));
		if (attempts.why(place) != null) return attempts.why(place);
		if (!over) return null;
		return closing.contains(place) ? BuildRules.closes() : unreached(place);
	}

	/** The same when it could not be placed from anywhere. */
	private String unreached(Pos place) {
		Kind kind = site.kind(place);
		Pos first = begins.get(place);
		if (first == null && !kind.held) return BuildRules.touchesNothing(helpers.most() > 0);
		if (first != null && !first.equals(place)) return Objects.requireNonNullElse(of(first), BuildRules.waits());
		if (kind.isTurned()) {
			List<String> ways = site.ways(place);
			if (ways.isEmpty()) return Hold.touches(place, left::contains) ? BuildRules.waits() : BuildRules.notHeld(site.wanted(place));
			if (!ways.contains(kind.describe(kind.placed))) return BuildRules.notLikeThat(kind.describe(kind.placed), ways);
		}
		if (reach == null) reach = reach();
		return reach.of(place, false) != null ? BuildRules.behindDoor() : BuildRules.outOfReach(kind.isTurned(), helpers.most());
	}

	private Views reach() {
		Grid grid = Look.throughDoors(player);
		Pos place = Walking.place(player, grid);
		Collection<Pos> here = Region.around(grid.withoutDoorways(), place, Look.AROUND).ticks().keySet();
		List<Pos> behind = Region.around(grid, place, Look.AROUND).ticks().keySet().stream().filter(feet -> !here.contains(feet)).toList();
		return new Views(player, site, helpers, grid, behind, List.of(), helpers.most(), new Views.Found());
	}
}
