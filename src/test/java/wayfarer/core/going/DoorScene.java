package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Flat ground with walls from west to east, and closed doors in them. The player comes from the north. */
final class DoorScene {
	static final Pos START = new Pos(0, 1, -2);
	static final Pos END = new Pos(0, 1, 3);
	/** To the west of the doorway at 0, 0, where the leaf of the door is once it is open. */
	static final Pos BESIDE = new Pos(-1, 1, 0);
	/** How long one block takes, which is as long as 5 to 6 steps. */
	static final double LIFT_TICKS = 25;

	final TestGrid world = TestGrid.flat(-6, 6, 0);
	private final List<Door> doors = new ArrayList<>();
	Lift lift = Lift.NONE;

	/** With one wall for each door, across the whole ground. */
	static DoorScene of(Door... doors) {
		DoorScene scene = new DoorScene();
		for (Door door : doors) scene.wall(door.pos().z()).add(door);
		return scene;
	}

	/** With the one place in the wall, to which the player gets only through the doorway of that door. */
	static DoorScene besideTheLeaf(Door door) {
		DoorScene scene = of(door).gap(BESIDE.x(), BESIDE.z());
		scene.world.column(BESIDE.x(), 1, BESIDE.z() - 1, 3).column(BESIDE.x(), 1, BESIDE.z() + 1, 3);
		return scene;
	}

	/** One made of oak, which is closed with the leaf to the north. When it is open, the leaf is to the west. */
	static Door door(int x, int z) {
		return new Door(new Pos(x, 1, z), "oak_door", Cell.doorway(0, -1), Cell.doorway(-1, 0), true, Set.of(), null);
	}

	/** The same made of iron, with a pressure plate on each of these places. */
	static Door iron(int x, int z, Pos... plates) {
		Door door = door(x, z);
		return new Door(door.pos(), "iron_door", door.closed(), door.open(), false, Set.of(plates), null);
	}

	DoorScene wall(int z) {
		for (int x = -6; x <= 6; x++) world.column(x, 1, z, 3);
		return this;
	}

	/** A plateau of that height, which begins at that z and goes on to the south. */
	DoorScene plateau(int z, int height) {
		for (int x = -6; x <= 6; x++) {
			for (int south = z; south <= 6; south++) world.column(x, 1, south, height);
		}
		return this;
	}

	/** Two blocks high. */
	DoorScene gap(int x, int z) {
		world.set(x, 1, z, Cell.OPEN).set(x, 2, z, Cell.OPEN);
		return this;
	}

	DoorScene add(Door door) {
		doors.add(door);
		return set(door, door.closed());
	}

	/** Somebody else has opened it. */
	DoorScene open(Door door) {
		doors.remove(door);
		return set(door, door.open());
	}

	private DoorScene set(Door door, Cell leaf) {
		Pos pos = door.pos();
		world.door(pos.x(), pos.y(), pos.z(), leaf.sideX(), leaf.sideZ());
		return this;
	}

	Door closed(Pos half) {
		return doors.stream().filter(door -> door.has(half)).findFirst().orElse(null);
	}

	/** For a player with so many blocks to place under their feet. */
	DoorScene carrying(int blocks) {
		lift = new Lift(blocks, (_, needed) -> needed * LIFT_TICKS);
		return this;
	}

	Doors look(List<Door> shut) {
		return new Doors(world, this::closed, shut, lift);
	}

	RouteSearch.Found find(RouteSearch search, Pos start, Pos end) {
		return search.find(world, this::closed, lift, start, Goal.at(end));
	}
}
