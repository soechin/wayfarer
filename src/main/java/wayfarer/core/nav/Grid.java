package wayfarer.core.nav;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** The world as the path finder sees it. The game reads real blocks; tests draw their own. */
@FunctionalInterface
public interface Grid {
	/** Which block is where, for {@link #with}. */
	@FunctionalInterface
	interface Cells {
		Cell cell(int x, int y, int z);
	}

	Cell cell(int x, int y, int z);

	default Cell cell(Pos p) {
		return cell(p.x(), p.y(), p.z());
	}

	/** Whether something that is no block hurts a player with the feet there, such as the head of a dragon. As a rule nothing does. */
	default boolean hurts(int x, int y, int z) {
		return false;
	}

	default boolean hurts(Pos p) {
		return hurts(p.x(), p.y(), p.z());
	}

	/** Where dragon's breath is. As a rule there is none. */
	default Fumes breath() {
		return Fumes.NONE;
	}

	/** The same world for whoever also goes through dragon's breath. */
	default Grid throughBreath() {
		return new Changed(this, this::cell) {
			@Override
			public Fumes breath() {
				return Fumes.NONE;
			}
		};
	}

	/**
	 * Whether only dragon's breath keeps the player from what no way was found to.
	 *
	 * @param isFound whether there is a way in that world
	 */
	default boolean isBarredByBreath(Predicate<Grid> isFound) {
		return breath() != Fumes.NONE && isFound.test(throughBreath());
	}

	/** The same world with these blocks. */
	default Grid with(Cells cells) {
		return new Changed(this, cells);
	}

	/** The same world after something has come to these places. */
	default Grid with(Map<Pos, Cell> cells) {
		return cells.isEmpty() ? this : new Patched(this, cells);
	}

	/** The same world without what is farther to a side than these two corners, whatever their height, so that a search ends there. */
	default Grid within(Pos low, Pos high) {
		return new Bounded(this, low, high);
	}

	/**
	 * The same world for a player with the feet in {@code feet}. When they are in a cobweb there or in something that hurts, such as a fire, they
	 * are in it already, so it is room for their body, and they can walk out of it. The rest of it stays avoided. So does what hurts or holds them
	 * below the feet, because at the edge of a pit of lava the middle of the body can be above the lava, and above the head, where a jump would
	 * get into it. When they are in a nether portal, all of it is room, because one block of it does no more to them than another, and the way out
	 * can lead through the others. Other portals stay avoided.
	 */
	default Grid leaving(Pos feet) {
		Set<Pos> portal = Portal.around(this, feet);
		return with((x, y, z) -> {
			Cell cell = cell(x, y, z);
			if (cell.kind() == Cell.Kind.PORTAL) return portal.contains(new Pos(x, y, z)) ? Cell.OPEN : cell;
			boolean inBody = x == feet.x() && z == feet.z() && y >= feet.y() && y < feet.y() + Body.HEIGHT;
			return inBody && (cell.isHarmful() || cell.kind() == Cell.Kind.COBWEB) ? Cell.OPEN : cell;
		});
	}

	/**
	 * The same world for a player with the feet at the height {@code y} who is held up by the block {@code ground}, or by none if that is
	 * null. A part of the body is above that block, so they are {@link #leaving} what is there, too, even when only its edge holds them up.
	 * When it is a full block that hurts, such as a magma block, they are on it already, so it is a floor for them, and they can walk off
	 * it. In a lower one, such as a campfire, the feet are in the block itself. The others stay avoided.
	 */
	default Grid standingOn(Pos ground, double y) {
		if (ground == null) return this;
		Grid leaving = leaving(new Pos(ground.x(), (int) Math.floor(y), ground.z()));
		return with((atX, atY, atZ) -> {
			Cell cell = leaving.cell(atX, atY, atZ);
			boolean isGround = atX == ground.x() && atY == ground.y() && atZ == ground.z();
			return isGround && cell.isHarmful() ? Cell.SOLID : cell;
		});
	}

	/** The same world for a player who is to get into water: at its surface there is room for them, and what is below holds them up. */
	default Grid intoWater() {
		return with((x, y, z) -> {
			Cell cell = cell(x, y, z);
			if (!cell.isWater()) return cell;
			return cell(x, y + 1, z).isWater() ? Cell.SOLID : Cell.OPEN;
		});
	}

	/** The same world for whoever leads around doors: a doorway is avoided, whether the door is open or not. */
	default Grid withoutDoorways() {
		return with((x, y, z) -> {
			Cell cell = cell(x, y, z);
			return cell.kind() == Cell.Kind.DOORWAY ? Cell.AVOID : cell;
		});
	}

	/** The same world for a route on which the player puts out the fires that are in the way before they get there. */
	default Grid puttingOut() {
		return with((x, y, z) -> {
			Cell cell = cell(x, y, z);
			return cell.kind() == Cell.Kind.FIRE ? Cell.TO_PUT_OUT : cell;
		});
	}

	/**
	 * The same world for whoever goes only where they can walk back from, so never further down at once than a jump gets them up again. Whoever is in
	 * water gets out of it wherever they can.
	 */
	default Grid andBack() {
		return new Back(this);
	}

	/**
	 * The same world for an animal that looks for its way by itself. Vanilla: it never jumps onto what is over a fence, a wall or a closed gate, such as a carpet
	 * on a post ({@code WalkNodeEvaluator.findAcceptedNode} calls {@code tryJumpOn} for no {@code PathType.FENCE}), although a player can. It only walks there from
	 * something beside it that is as high. In this world these are among the blocks that are avoided. Cost: it does not jump onto what is over the others either.
	 */
	default Grid notOntoFences() {
		return new Fenced(this);
	}

	/** Where the player gets to from there with one move, whatever {@link #delay} says to it. */
	default Steps steps(Pos from) {
		return Steps.of(this, from);
	}

	/**
	 * The same world for whoever looks for many ways in it: each block is looked at only once, and so are the steps from each place, also of what is
	 * {@link #with(Map)} other blocks or {@link #andBack} from here. What changes afterwards, they do not see.
	 */
	default Remembered remembered() {
		return new Remembered(this);
	}

	/** Whether a route can end in that place, rather than only lead through it. */
	default boolean canEndAt(Pos place) {
		return true;
	}

	/**
	 * Whether the player takes a move from {@code place} to its neighbor {@code next}, wherever they have come from. It depends on the blocks at these two places alone,
	 * and what it says is in the {@link #steps}.
	 */
	default boolean allows(Pos place, Pos next) {
		return true;
	}

	/**
	 * What a move from {@code place} to its neighbor {@code next} takes besides the walking, in ticks, such as for a door; without end if the player
	 * cannot go on there.
	 *
	 * @param before the place that they have come from, or null at the start. Whether they can go on may only depend on it when {@code place} is a
	 *               {@link #isDoorway doorway}, because a search keeps no more than the best way to each of the others.
	 */
	default double delay(Pos before, Pos place, Pos next) {
		return 0;
	}

	/** How many blocks the player places under their own feet at most to get up a wall. As a rule it is none. */
	default int mostLift() {
		return 0;
	}

	/** How many ticks it takes to place so many blocks in {@code foot} and to take them away again from above, without end if that is not possible. */
	default double lift(Pos foot, int blocks) {
		return Double.POSITIVE_INFINITY;
	}

	/** How many whole blocks the player can fall without being hurt. */
	default int mostDrop() {
		return Body.MAX_DROP;
	}

	/** Whether the player has health to spare for a step that burns them, see {@link Moves#spares}. */
	default boolean sparesHealth() {
		return true;
	}

	/** The place to stand with feet in {@code p}, or null if there is no floor for them; there may be no room above it. */
	default Place place(Pos p) {
		return Place.of(p, cell(p), cell(p.down(1)));
	}

	/** Whether a player who stands at {@code place} can lean out over an edge that way: there is room for the body beside it, and nothing to stand on. */
	default boolean isEdge(Pos place, Pos way) {
		Pos beyond = place.offset(way.x(), 0, way.z());
		return cell(beyond).kind() == Cell.Kind.OPEN && cell(beyond.up(1)).kind() == Cell.Kind.OPEN && !standable(beyond);
	}

	/** Whether that place is in a doorway, whether the door is open or not. On soul sand, the feet are below the door. */
	default boolean isDoorway(Pos place) {
		return cell(place).kind() == Cell.Kind.DOORWAY || cell(place.up(1)).kind() == Cell.Kind.DOORWAY;
	}

	/** Whether the floor of that place burns whoever does not sneak there, so that it is a place to go over, and none to stay, see {@link HotFloor}. */
	default boolean burns(Pos p) {
		Place place = place(p);
		return place != null && place.ground().isHot();
	}

	/** The height of the feet in {@link #place}, or NaN without a floor. */
	default double floor(Pos p) {
		Place place = place(p);
		return place == null ? Double.NaN : place.floor();
	}

	/** Whether a body can be in all of these blocks, such as its {@link Place#room}. */
	default boolean open(List<Pos> room) {
		for (Pos p : room) {
			if (!cell(p).hasRoom()) return false;
		}
		return true;
	}

	/** Whether the player can stand with feet in {@code p}: a floor, and room for the body above it. */
	default boolean standable(Pos p) {
		Place place = place(p);
		return place != null && open(place.room(place.floor()));
	}

	/** Whether a player with the feet in {@code p} swims, or could, rather than stands there. */
	default boolean swims(Pos p) {
		return cell(p).isWater();
	}

	/** Whether a player with the feet in {@code p} hangs there, such as on a ladder, because there is something to climb and no floor, see {@link Climb}. */
	default boolean hangs(Pos p) {
		return cell(p).isClimbable() && !standable(p) && cell(p.up(1)).hasRoom();
	}

	/** Whether a player who hangs there and presses nothing gets down to a floor without harm. */
	default boolean slidesToFloor(Pos p) {
		return Climb.slidesToFloor(this, p);
	}

	/** Whether a route may end in {@code p}, to which one can lead, because the player stands there and neither swims nor hangs. */
	default boolean restsAt(Pos p) {
		Cell cell = cell(p);
		return !cell.isWater() && (!cell.isClimbable() || standable(p));
	}

	/**
	 * Where a player whose feet are in {@code p} belongs: to the same block, or to a place hardly higher or lower. On the
	 * lower half of stairs that is the block above. Beside a slab or a dirt path, a higher neighbor can hold the body up,
	 * so that the feet are in the block above it.
	 */
	default Pos nearestPlace(Pos p) {
		if (cell(p).kind() == Cell.Kind.STAIRS) return p.up(1);
		boolean justBelow = place(p) == null && p.y() - floor(p.down(1)) <= Body.STEP_HEIGHT;
		return justBelow ? p.down(1) : p;
	}

	/** The same for a goal, which can be half a block off, too. */
	default Goal nearestPlace(Goal goal) {
		return goal.y() == null ? goal : Goal.at(nearestPlace(new Pos(goal.x(), goal.y(), goal.z())));
	}

	/** Whether {@code p} can hold up a player with the feet at this height, rather than the edge of a higher block beside it. */
	default boolean holds(Pos p, double feet) {
		return standable(p) && feet - floor(p) <= Body.STEP_HEIGHT;
	}

	/**
	 * Where a player with the feet in {@code feet} starts to walk: there, or on the block that holds the body up when its edge
	 * does so beside a lower floor. From there the walk comes down slowly, as from any ledge. In water it is where they swim, also when
	 * the feet have just come out of it, and on a ladder where they hang, or its highest rung when they stand on the upper edge of it.
	 *
	 * @param y      the exact height of the feet
	 * @param ground the block that holds the player up, or null if there is none
	 */
	default Pos start(Pos feet, double y, Pos ground) {
		if (swims(feet) || ground == null && hangs(feet)) return feet;
		Pos here = nearestPlace(feet);
		boolean down = standable(here) && Body.isLevel(y - floor(here));
		if (ground == null && !standable(here) && swims(feet.down(1))) return feet.down(1);
		if (down || ground == null) return here;
		Pos held = placeOn(ground);
		if (standable(held)) return held;
		return !standable(here) && hangs(ground) ? ground : here;
	}

	/**
	 * The same for a player who stands so close to a fence that the middle of the body is in its block, which is no place to stand: of the blocks around it that
	 * the body is in as well, the nearest in which one can stand, or on, when it is a little lower, such as a dirt path. In a corner of the fence that is the one
	 * across. {@code start} when there is none, or when that is one, or where they swim or hang.
	 *
	 * @param x where the middle of the body is
	 */
	default Pos startBeside(Pos start, double x, double z) {
		if (standable(start) || swims(start) || hangs(start)) return start;
		Pos nearest = start;
		double least = Double.POSITIVE_INFINITY;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				Pos place = nearestPlace(start.offset(dx, 0, dz));
				double alongX = Math.abs(place.x() + 0.5 - x);
				double alongZ = Math.abs(place.z() + 0.5 - z);
				double far = Math.hypot(alongX, alongZ);
				if (Math.max(alongX, alongZ) >= 0.5 + Body.HALF_WIDTH || far >= least || !standable(place)) continue;
				nearest = place;
				least = far;
			}
		}
		return nearest;
	}

	/** The place of a player held up by the block {@code ground}, wherever the feet are: in a partial block itself, otherwise above. */
	default Pos placeOn(Pos ground) {
		return place(ground) == null ? ground.up(1) : ground;
	}
}
