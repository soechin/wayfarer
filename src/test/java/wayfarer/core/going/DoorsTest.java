package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoorsTest {
	private static final Door DOOR = DoorScene.door(0, 0);
	private static final Door IRON = DoorScene.iron(0, 0);
	private static final Pos IN = DOOR.pos();
	private static final Pos NORTH = IN.offset(0, 0, -1);
	private static final Pos SOUTH = IN.offset(0, 0, 1);
	private static final Pos WEST = IN.offset(-1, 0, 0);
	private static final Pos EAST = IN.offset(1, 0, 0);
	private static final Door AUTOMATIC = DoorScene.iron(0, 0, NORTH);

	/** The doors as a search leaves them, which has looked at the doorway. */
	private static Doors seen(DoorScene scene, List<Door> shut) {
		Doors doors = scene.look(shut);
		assertTrue(doors.isDoorway(IN));
		return doors;
	}

	@Test
	void theLeafOfAClosedDoorIsInNobodysWay() {
		Doors doors = DoorScene.of(DOOR).look(List.of());
		assertEquals(Cell.doorway(0, 0), doors.cell(IN));
		assertEquals(Cell.doorway(0, 0), doors.cell(IN.up(1)));
		assertEquals(Cell.SOLID, doors.cell(EAST), "the wall beside it");
		assertEquals(Cell.doorway(0, 0), DoorScene.of(AUTOMATIC).look(List.of()).cell(IN), "one that a pressure plate opens");
	}

	@Test
	void otherDoorsAreAsTheyAre() {
		assertEquals(IRON.closed(), DoorScene.of(IRON).look(List.of()).cell(IN), "one that no click opens");
		assertEquals(DOOR.open(), DoorScene.of(DOOR).open(DOOR).look(List.of()).cell(IN), "one that is open");
	}

	@Test
	void whatHurtsBesideThemIsSeen() {
		DoorScene scene = DoorScene.of(DOOR);
		scene.world.hurting(NORTH).breathing(NORTH);
		assertTrue(scene.look(List.of()).hurts(NORTH));
		assertFalse(scene.look(List.of()).hurts(SOUTH));
		assertTrue(scene.look(List.of()).breath().reach(NORTH));
		assertFalse(scene.look(List.of()).breath().reach(SOUTH));
	}

	@Test
	void oneThatDidNotOpenCountsAsClosedFromThenOn() {
		assertEquals(DOOR.closed(), DoorScene.of(DOOR).look(List.of(DOOR)).cell(IN));
		assertEquals(DOOR.closed(), DoorScene.of(DOOR).open(DOOR).look(List.of(DOOR)).cell(IN.up(1)), "also when it is open now");
		assertEquals(AUTOMATIC.closed(), DoorScene.of(AUTOMATIC).look(List.of(AUTOMATIC)).cell(IN), "one with a pressure plate");
	}

	@Test
	void noRouteEndsInAClosedDoor() {
		assertFalse(seen(DoorScene.of(DOOR), List.of()).canEndAt(IN));
		assertFalse(seen(DoorScene.of(IRON), List.of()).canEndAt(IN), "one that no click opens");
		assertTrue(seen(DoorScene.of(DOOR).open(DOOR), List.of()).canEndAt(IN), "an open one");
		assertTrue(seen(DoorScene.of(DOOR), List.of()).canEndAt(NORTH), "in front of it");
	}

	@Test
	void noRouteEndsOnAFloorThatBurns() {
		DoorScene scene = DoorScene.of(DOOR);
		scene.world.set(NORTH.x(), 0, NORTH.z(), Cell.HOT);
		assertFalse(seen(scene, List.of()).canEndAt(NORTH));
	}

	@Test
	void whoHasNoHealthToSpareHasNoneBehindDoorsEither() {
		DoorScene scene = DoorScene.of(DOOR);
		assertTrue(seen(scene, List.of()).sparesHealth());
		scene.world.withoutHealthToSpare();
		assertFalse(seen(scene, List.of()).sparesHealth());
	}

	@Test
	void aDoorTakesTimeWhenItsLeafIsInTheWay() {
		Doors doors = seen(DoorScene.of(DOOR), List.of());
		assertEquals(Doors.TICKS, doors.delay(NORTH, IN, SOUTH));
		assertEquals(Doors.TICKS, doors.delay(null, IN, NORTH), "out of the doorway");
		assertEquals(0, doors.delay(EAST, IN, SOUTH), "past the leaf");
		assertEquals(0, doors.delay(null, NORTH, IN), "not before the player is in the doorway");
	}

	@Test
	void aDoorIsNoWayWhenItsLeafIsInTheWayOpenAndClosed() {
		assertEquals(Double.POSITIVE_INFINITY, seen(DoorScene.of(DOOR), List.of()).delay(NORTH, IN, WEST));
	}

	@Test
	void aPressurePlateIsAWayOnlyFromItsSide() {
		Doors doors = seen(DoorScene.of(AUTOMATIC), List.of());
		assertEquals(Doors.TICKS, doors.delay(NORTH, IN, SOUTH));
		assertEquals(Double.POSITIVE_INFINITY, doors.delay(SOUTH, IN, NORTH));
		assertEquals(Double.POSITIVE_INFINITY, doors.delay(null, IN, NORTH), "out of the doorway to the side with the leaf");
		assertEquals(0, doors.delay(null, IN, SOUTH), "to the other side");
		assertFalse(doors.canEndAt(IN));
	}

	/** The door is still open then. */
	@Test
	void whoTurnsRoundBehindADoorThatAPressurePlateOpensCountsTheTimeUntilItCloses() {
		assertEquals(Doors.PLATE_TICKS, seen(DoorScene.of(AUTOMATIC), List.of()).delay(IN, SOUTH, IN));
		assertEquals(0, seen(DoorScene.of(AUTOMATIC), List.of()).delay(IN, SOUTH, SOUTH.offset(0, 0, 1)), "whoever goes on");
		assertEquals(0, seen(DoorScene.of(DOOR), List.of()).delay(IN, SOUTH, IN), "one that they close behind them");
		Doors two = seen(DoorScene.of(AUTOMATIC, DoorScene.door(0, 1)), List.of());
		assertTrue(two.isDoorway(SOUTH));
		assertEquals(Doors.TICKS + Doors.PLATE_TICKS, two.delay(IN, SOUTH, IN), "in the doorway of the next door, which they have to open for that");
	}

	@Test
	void onlyWhatCanBeOpenedHasToBe() {
		assertSame(DOOR, seen(DoorScene.of(DOOR), List.of()).toOpen(NORTH, IN, SOUTH));
		assertSame(AUTOMATIC, seen(DoorScene.of(AUTOMATIC), List.of()).toOpen(NORTH, IN, SOUTH));
		assertNull(seen(DoorScene.of(IRON), List.of()).toOpen(NORTH, IN, SOUTH));
		assertNull(seen(DoorScene.of(DOOR), List.of(DOOR)).toOpen(NORTH, IN, SOUTH), "one that did not open");
	}

	@Test
	void onSoulSandTheFeetAreBelowTheDoor() {
		DoorScene scene = DoorScene.of(DOOR);
		scene.world.set(0, 0, 0, Cell.stairs(0, 0));
		Doors doors = scene.look(List.of());
		assertTrue(doors.isDoorway(IN.down(1)));
		assertSame(DOOR, doors.at(IN.down(1)));
		assertFalse(doors.isDoorway(NORTH));
		assertNull(doors.at(NORTH));
	}
}
