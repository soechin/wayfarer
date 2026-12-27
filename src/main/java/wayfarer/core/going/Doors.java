package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * The world for a player who opens the closed doors on the way, and gets up walls with a {@link Lift}: the leaf of a door that a click
 * or a pressure plate opens is in nobody's way, but to open it takes time. The others are as they are. A closed door is no place to end in. One for each look at the world.
 */
final class Doors implements Grid {
	/**
	 * Measured: how many game ticks longer it takes to go through a closed door than through the same one when it is open, with stopping, opening,
	 * turning round, closing and going on. In 12 walks in the game, straight and aslant through doors with the hinge on either side, that was 7 to
	 * 11, and most on the straight ones. That is a detour of 2 steps, but not of 4. Cost: the server answered at once there. One that is far away
	 * takes a round trip longer for each of the two clicks, so goto goes through a door where a way around it would take a little less time.
	 * Design choice: one that a pressure plate opens counts as much, although it takes only 0 to 2 longer (24 walks). Cost: a detour of 2 steps
	 * where that door would be quicker.
	 */
	static final int TICKS = 11;

	/** Either half of a door that can be opened. */
	private static final Cell OUT_OF_THE_WAY = Cell.doorway(0, 0);

	private final Grid world;
	private final Function<Pos, Door> closed;
	private final Collection<Door> shut;
	private final Lift lift;
	/** The closed doors that were found, by each of their halves, in the order in which they were. */
	private final Map<Pos, Door> known = new LinkedHashMap<>();

	/**
	 * @param closed the closed door that has a half in that place, or null
	 * @param shut   the doors that count as walls, whatever has become of them since
	 * @param lift   how the player gets up walls on the way
	 */
	Doors(Grid world, Function<Pos, Door> closed, Collection<Door> shut, Lift lift) {
		this.world = world;
		this.closed = closed;
		this.shut = shut;
		this.lift = lift;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		Cell cell = world.cell(x, y, z);
		if (cell.kind() != Cell.Kind.DOORWAY) return cell;
		Door door = known.computeIfAbsent(new Pos(x, y, z), this::find);
		if (door == null) return cell;
		return opens(door) ? OUT_OF_THE_WAY : door.closed();
	}

	private Door find(Pos half) {
		return shut.stream().filter(door -> door.has(half)).findFirst().orElseGet(() -> closed.apply(half));
	}

	private boolean opens(Door door) {
		return (door.byHand() || !door.plates().isEmpty()) && !shut.contains(door);
	}

	/** Whether that place is in a doorway, open or not. On soul sand, the feet are below the door. */
	boolean isDoorway(Pos place) {
		return cell(place).kind() == Cell.Kind.DOORWAY || cell(place.up(1)).kind() == Cell.Kind.DOORWAY;
	}

	/** The closed door whose doorway that place is in, or null. The place must have been looked at before, as those that a route can lead to. */
	Door at(Pos place) {
		Door door = known.get(place);
		return door != null ? door : known.get(place.up(1));
	}

	/** The closed door that a route to this goal would end in, or null. Without a height, it is the first one that was found at that x and z. */
	Door at(Goal goal) {
		if (goal.y() != null) return at(new Pos(goal.x(), goal.y(), goal.z()));
		return known.values().stream().filter(door -> door.pos().x() == goal.x() && door.pos().z() == goal.z()).findFirst().orElse(null);
	}

	/** The door that the player has to open on the way through that place, or null; see {@link Door#bars}. */
	Door toOpen(Pos before, Pos place, Pos after) {
		Door door = at(place);
		return door != null && opens(door) && door.bars(place, before, after) ? door : null;
	}

	@Override
	public int mostLift() {
		return Math.min(lift.spare(), Lift.MOST);
	}

	@Override
	public double lift(Pos foot, int blocks) {
		return lift.ticks().of(foot, blocks);
	}

	@Override
	public int mostDrop() {
		return world.mostDrop();
	}

	@Override
	public boolean canEndAt(Pos place) {
		return at(place) == null;
	}

	/**
	 * {@inheritDoc} It counts when the player leaves the doorway: whether they have to open the door, and whether they can, depends on where they
	 * come from and go to.
	 */
	@Override
	public double delay(Pos before, Pos place, Pos next) {
		Door door = toOpen(before, place, next);
		if (door == null) return 0;
		return door.opensFrom(before) && !door.barsWhenOpen(place, before, next) ? TICKS : Double.POSITIVE_INFINITY;
	}
}
