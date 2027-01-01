package wayfarer.core.going;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Steps;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The world for a player who opens the closed doors on the way, puts out the fires, and gets up walls with a {@link Lift}: the leaf of a door that a click
 * or a pressure plate opens is in nobody's way, but to open it takes time. The others are as they are. A closed door is no place to end in. A fire is in nobody's way
 * either, and takes time as well. One for each look at the world.
 *
 * <p>A closed trapdoor stays the floor that it is. Where a click opens one above a ladder, there is one move more, all the way through it, from one place outside to
 * another: {@link Through}. So whatever the player does before and after that, they do with the trapdoor closed.
 */
public final class Doors implements Grid {
	/**
	 * Measured: how many game ticks longer it takes to go through a closed door than through the same one when it is open, with stopping, opening,
	 * turning round, closing and going on. In 12 walks in the game, straight and aslant through doors with the hinge on either side, that was 7 to
	 * 11, and most on the straight ones. That is a detour of 2 steps, but not of 4. Cost: the server answered at once there. One that is far away
	 * takes a round trip longer for each of the two clicks, so goto goes through a door where a way around it would take a little less time.
	 * Design choice: one that a pressure plate opens counts as much, although it takes only 0 to 2 longer (24 walks). Cost: a detour of 2 steps
	 * where that door would be quicker.
	 * Design choice: a trapdoor counts as much. Cost: with a stop on the ladder it takes longer, which was not measured, so goto climbs where a way around would
	 * take a little less time.
	 */
	static final int TICKS = 11;

	/**
	 * Vanilla: how many game ticks at most a door stays open after the player has left its pressure plate, {@code BasePressurePlateBlock.getPressedTime}. So long
	 * they would have to wait behind it before they go back into the doorway, to a side where the open leaf is in the way. Design choice: that counts, but nobody
	 * waits. Cost: when every other way takes longer than that, the walk ends in the doorway, and goto goes on from there once the door is closed. And of the ways
	 * to the place behind the door only the quickest is known, so the route can take up to so much longer than one that gets there from elsewhere.
	 */
	static final int PLATE_TICKS = 20;

	/**
	 * Measured: how many game ticks longer it takes to go through a fire than over the same ground without one, with stopping, turning to it, putting it out and going
	 * on. In 12 walks in the game, straight on and with a turn right behind it, at a sprint and at a walk, that was 4 each time. Cost: the server answered at once there.
	 */
	static final int PUTTING_OUT = 4;

	/**
	 * Measured: how many blocks lower than the feet a fire can be for the player to put it out from the middle of the block beside it. One 3 lower is hidden by the
	 * edge of the block that they stand on. Design choice: they do not go to the edge for it. Cost: such a fire is in the way.
	 */
	private static final int DEEPEST_FIRE = 2;

	/** Either half of a door that can be opened. */
	private static final Cell OUT_OF_THE_WAY = Cell.doorway(0, 0);

	private final Grid world;
	private final Function<Pos, Door> closed;
	private final Collection<Door> shut;
	private final Lift lift;
	/** The closed doors that were found, by each of their halves, in the order in which they were. */
	private final Map<Pos, Door> known = new LinkedHashMap<>();
	/** Where the closed trapdoors are that were seen, whatever is below them. */
	private final Set<Pos> seen = new HashSet<>();
	/** Those of them for which it is still open whether a way leads through. */
	private final List<Pos> unknown = new ArrayList<>();
	/** Those that the player opens to climb on. */
	private final Set<Pos> hatches = new HashSet<>();
	/** The ways through these, by where they begin. */
	private final Map<Pos, List<Through>> ways = new HashMap<>();
	/** Whether one of them is none that the player opens. */
	private boolean barred;
	/** Whether a closed fence gate was seen. */
	private boolean gated;
	/** Whether a fire was seen. */
	private boolean burns;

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
		if (cell.isTrapdoor()) notice(new Pos(x, y, z));
		gated |= cell.isGate();
		if (cell.kind() == Cell.Kind.FIRE) {
			burns = true;
			return Cell.TO_PUT_OUT;
		}
		if (cell.kind() != Cell.Kind.DOORWAY) return cell;
		Door door = known.computeIfAbsent(new Pos(x, y, z), this::find);
		if (door == null) return cell;
		return opens(door) ? OUT_OF_THE_WAY : door.closed();
	}

	private Door find(Pos half) {
		return shut.stream().filter(door -> door.has(half)).findFirst().orElseGet(() -> closed.apply(half));
	}

	private boolean opens(Door door) {
		return (door.byHand() || !door.plates().isEmpty()) && door.leadsOn() && !shut.contains(door);
	}

	/** Whether there is a closed trapdoor around the places that were looked at, below which they climb, and which they do not open. */
	boolean isBarred() {
		return barred;
	}

	/** Whether a closed fence gate is around the places that were looked at. */
	boolean isGated() {
		return gated;
	}

	/**
	 * A way through a trapdoor.
	 *
	 * @param inside the places on it at which the trapdoor has to be open
	 * @param to     the one after these, from which the player closes it
	 */
	record Through(Door hatch, List<Pos> inside, Pos to, double ticks) {
	}

	/** {@inheritDoc} Through a trapdoor as well. */
	@Override
	public Steps steps(Pos from) {
		Steps steps = Grid.super.steps(from);
		for (Through way : through(from)) steps = steps.and(from, way.to(), way.ticks());
		return steps;
	}

	/** The way through a trapdoor that a step of a route stands for, or null when it is one that the player takes with all of them closed. */
	Through through(Pos from, Pos to) {
		return Grid.super.steps(from).leadTo(to) ? null : through(from).stream().filter(way -> way.to().equals(to)).findFirst().orElse(null);
	}

	/** The ways through a trapdoor that begin there. Whoever has looked at the steps from there has seen all of these but the one two blocks below on a ladder. */
	private List<Through> through(Pos from) {
		if (cell(from).kind() == Cell.Kind.CLIMBABLE) cell(from.down(2));
		return hatches().isEmpty() ? List.of() : ways.getOrDefault(from, List.of());
	}

	private void notice(Pos trapdoor) {
		if (seen.add(trapdoor)) unknown.add(trapdoor);
	}

	/** All that were seen up to now. Not when they are seen, because to find the ways through one takes many looks at the blocks around it, and that can be in the middle of one. */
	private Set<Pos> hatches() {
		while (!unknown.isEmpty()) lookThrough(unknown.removeLast());
		return hatches;
	}

	/**
	 * Finds the ways through that trapdoor when it is above something to climb: from two blocks below it, or on a ladder that goes on above it from two blocks above, to
	 * the other one of these or to a floor beside it; and from such a floor. The ladder above one that lies at the bottom of its block is reached only while that is open, too.
	 */
	private void lookThrough(Pos at) {
		if (cell(at.down(1)).kind() != Cell.Kind.CLIMBABLE) return;
		Door hatch = find(at);
		if (hatch == null) return;
		if (!opens(hatch)) {
			barred = true;
			return;
		}
		hatches.add(at);
		Pos below = at.down(2);
		Pos above = at.up(2);
		addBoth(hatch, below, List.of(at.down(1), at, at.up(1)), above);
		for (Pos side : at.beside()) {
			for (Pos floor : List.of(side, side.up(1))) {
				addBoth(hatch, below, List.of(at.down(1), at), floor);
				add(hatch, floor, List.of(at.up(1)), above);
			}
			add(hatch, side.up(1), List.of(at.up(1), at, at.down(1)), below);
		}
	}

	private void addBoth(Door hatch, Pos one, List<Pos> inside, Pos other) {
		add(hatch, one, inside, other);
		add(hatch, other, inside.reversed(), one);
	}

	/** Adds that way when there is one, and the player can wait at both ends of it for the trapdoor to open and close. */
	private void add(Door hatch, Pos from, List<Pos> inside, Pos to) {
		if (!canWait(from) || !canWait(to)) return;
		double ticks = Steps.along(with(Map.of(hatch.pos(), hatch.open())), Stream.of(List.of(from), inside, List.of(to)).flatMap(List::stream).toList());
		if (ticks < Double.POSITIVE_INFINITY) ways.computeIfAbsent(from, _ -> new ArrayList<>()).add(new Through(hatch, inside, to, ticks + TICKS));
	}

	private boolean canWait(Pos place) {
		return standable(place) || Grid.super.hangs(place);
	}

	/** {@inheritDoc} There is room for the head below a closed trapdoor in the upper half of its block, too. From there they climb down before they open it. */
	@Override
	public boolean hangs(Pos p) {
		return Grid.super.hangs(p) || hatches().contains(p.up(1));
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

	/** The fires that the player has to put out before they go from one place to the next one, without those that were in the way to the first one. */
	List<Pos> toPutOut(Pos from, Pos to) {
		if (!burns) return List.of();
		Place start = place(from);
		Place end = place(to);
		List<Pos> room = start == null || end == null ? List.of(to.up(1), to) : Moves.room(start, end);
		return room.stream().filter(at -> cell(at).kind() == Cell.Kind.TO_PUT_OUT && !at.equals(from) && !at.equals(from.up(1))).toList();
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return world.hurts(x, y, z);
	}

	@Override
	public Fumes breath() {
		return world.breath();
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
	public boolean sparesHealth() {
		return world.sparesHealth();
	}

	/** {@inheritDoc} In none where the floor burns either, because nobody knows how long the player stays. */
	@Override
	public boolean canEndAt(Pos place) {
		return at(place) == null && !burns(place);
	}

	/**
	 * {@inheritDoc} It counts when the player leaves the doorway: whether they have to open the door, and whether they can, depends on where they
	 * come from and go to. And it counts when they turn round behind a door that a pressure plate opens. A fire counts when they get into it. From the foot of a wall
	 * that is too high for a jump nobody sees one on top of it: the eyes are 1.62 blocks above the feet (vanilla {@code Avatar.DEFAULT_EYE_HEIGHT}).
	 */
	@Override
	public double delay(Pos before, Pos place, Pos next) {
		Door behind = next.equals(before) ? at(before) : null;
		int ticks = behind == null || behind.plates().isEmpty() ? 0 : PLATE_TICKS;
		int fires = toPutOut(place, next).size();
		if (fires > 0 && (next.y() > place.y() + Body.CLIMB || next.y() < place.y() - DEEPEST_FIRE)) return Double.POSITIVE_INFINITY;
		ticks += fires * PUTTING_OUT;
		Door door = toOpen(before, place, next);
		if (door == null) return ticks;
		return door.opensFrom(before) && !door.barsWhenOpen(place, before, next) ? TICKS + ticks : Double.POSITIVE_INFINITY;
	}
}
