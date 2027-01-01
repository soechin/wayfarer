package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Nearby;
import wayfarer.core.building.Stop;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.road.Attempts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Why some blocks are left when a call ends. What takes long to find out is found out once for all of them. Client thread only. */
final class Reasons {
	/**
	 * What the player sees and reaches as things are now.
	 *
	 * @param grid   the blocks, for one who opens the doors on their way
	 * @param here   from where they get to
	 * @param behind from where they get to only through one that stays closed
	 */
	private record Reach(Grid grid, Set<Pos> places, Views here, Views behind) {
	}

	/** The places of one room, between which one can walk without going through a door, and the one of them that the AI is told. */
	private record Room(Region places, Pos told) {
	}

	private final LocalPlayer player;
	private final Site site;
	private final Grid around;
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
	private final List<Room> rooms = new ArrayList<>();
	/** Null as long as nobody has asked. */
	private Reach reach;

	/**
	 * @param around  the world for the player as they walk in it
	 * @param stop    why no further block was begun, or null
	 * @param over    whether nothing more could be done, and not only not yet
	 * @param closing those that were left because they would part the player from others for which they lack the blocks
	 */
	Reasons(LocalPlayer player, Site site, Grid around, Attempts attempts, Helpers helpers, Stop stop, boolean over, Set<Pos> closing, List<Pos> left) {
		this.player = player;
		this.site = site;
		this.around = around;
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
		if (helpers.has(place)) return null;
		if (!site.isLoaded(place)) return stop == null ? BuildRules.outOfSight() : null;
		if (site.space(place) == Site.Space.TAKEN) return BuildRules.taken(site.there(place));
		// What went wrong with it is why the call has stopped, too.
		if (!attempts.isOpen(place) || stop == Stop.STUCK) return attempts.why(place);
		if (carried.apply(place) == null) return null;
		if (stop != null) return never(place);
		if (site.falls(place)) return BuildRules.falls(site.wanted(place));
		if (site.wakes(place)) return BuildRules.wakes(site.wanted(place));
		if (attempts.why(place) != null) return attempts.why(place);
		if (!over) return null;
		return closing.contains(place) ? BuildRules.closes() : unreached(place);
	}

	/** What keeps the block out for good: that is so in the finished building, too. The rest can come right when the work goes on. */
	private String never(Pos place) {
		if (site.neverHolds(place)) return BuildRules.notHeld(site.wanted(place));
		if (site.alwaysFalls(place)) return BuildRules.falls(site.wanted(place));
		return begins.containsKey(place) ? null : BuildRules.touchesNothing(helpers.most() > 0);
	}

	/** The same when it could not be placed from anywhere. */
	private String unreached(Pos place) {
		Kind kind = site.kind(place);
		Pos first = begins.get(place);
		if (first == null && !kind.held) return BuildRules.touchesNothing(helpers.most() > 0);
		if (first != null && !first.equals(place)) return Objects.requireNonNullElse(of(first), BuildRules.waits());
		if (reach == null) reach = reach();
		int above = BuildRules.above(place, reach.places(), player.blockInteractionRange());
		if (kind.isTurned() && !site.isUnset(place)) {
			List<WantedBlock> ways = site.ways(place);
			if (ways.isEmpty()) return Hold.touches(place, left::contains) ? BuildRules.waits() : BuildRules.notHeld(site.wanted(place));
			if (!site.canCome(place)) {
				WantedBlock wanted = kind.as(kind.placed);
				// What something else holds would come down with a helper block.
				return kind.held ? BuildRules.notLikeThat(wanted, ways) : BuildRules.notLikeThat(wanted, ways, above, helpers.own());
			}
		}
		Views.View behind = reach.behind().of(place);
		if (behind != null) return BuildRules.behindDoor(BlockSurroundings.text(BlockSurroundings.at(told(behind.feet()))));
		return reach.here().isReached(place) ? BuildRules.onlyOtherwise(helpers.most(), above, helpers.own()) : BuildRules.outOfReach(helpers.most(), above, helpers.own(), helpers.isBesideHopper(place));
	}

	private Reach reach() {
		Grid grid = Look.throughDoors(player);
		Pos place = Walking.place(player, grid);
		Set<Pos> here = Region.around(around, place, Look.AROUND).ticks().keySet();
		Set<Pos> behind = Region.around(grid, place, Look.AROUND).ticks().keySet().stream().filter(feet -> !here.contains(feet))
			.collect(Collectors.toCollection(LinkedHashSet::new));
		return new Reach(grid, here, views(grid, here), views(grid, behind));
	}

	private Views views(Grid grid, Set<Pos> from) {
		return new Views(player, site, helpers, grid, grid, new Nearby(from), new Nearby(Set.of()), null, helpers.most(), new Views.Found());
	}

	/** One place for all of the same room, so that the reply does not tell another one for each block. */
	private Pos told(Pos feet) {
		return rooms.stream().filter(room -> room.places().has(feet)).findFirst().orElseGet(() -> {
			Room room = new Room(Region.around(reach.grid().withoutDoorways(), feet, Look.AROUND), feet);
			rooms.add(room);
			return room;
		}).told();
	}
}
