package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static wayfarer.core.going.DoorScene.END;
import static wayfarer.core.going.DoorScene.START;

class RouteSearchTest {
	private static final Door DOOR = DoorScene.door(0, 0);
	private static final Door IRON = DoorScene.iron(0, 0);
	private static final Door WITH_TORCH = new Door(DOOR.pos(), "oak_door", DOOR.closed(), DOOR.open(), true, Set.of(), "wall_torch at 0,2,-1");
	private static final ToolResult NO_WAY = ToolResult.error(ErrorCode.NO_PATH, "no way", "look around");

	private final RouteSearch search = new RouteSearch();

	private static int doors(RouteSearch.Found found) {
		return found.route().doors().size();
	}

	private RouteSearch.Found atAnyHeight(DoorScene scene, Pos end) {
		return search.find(scene.world, scene::closed, START, new Goal(end.x(), null, end.z()));
	}

	@Test
	void aShortDetourIsTakenInsteadOfADoorAndALongOneIsNot() {
		assertEquals(0, doors(DoorScene.of(DOOR).gap(1, 0).find(search, START, END)), "2 steps longer");
		assertEquals(1, doors(DoorScene.of(DOOR).gap(2, 0).find(search, START, END)), "4 steps longer");
	}

	@Test
	void whatWouldComeOffKeepsADoorShut() {
		var found = DoorScene.of(WITH_TORCH).find(search, START, END);
		assertNull(found.route());
		assertNull(found.there());
		assertEquals(PathFinder.Failure.NO_ROUTE, found.result().failure());
		assertEquals("ERR NO_PATH | no way; oak_door at 0,1,0 stays closed, because wall_torch at 0,2,-1 would come off or down with it; switch_block opens"
			+ " it all the same | hint=look around", search.withDoors(NO_WAY).text());
	}

	@Test
	void thenItGoesAroundOrThroughAnotherDoor() {
		assertEquals(0, doors(DoorScene.of(WITH_TORCH).gap(5, 0).find(search, START, END)));
		Door other = DoorScene.door(4, 0);
		assertEquals(List.of(other), DoorScene.of(WITH_TORCH).add(other).find(search, START, END).route().doors().stream().map(Route.Passage::door).toList());
	}

	@Test
	void aDoorThatDidNotOpenIsAWallUntilTheCallEnds() {
		DoorScene scene = DoorScene.of(DOOR);
		assertNotNull(scene.find(search, START, END).route());
		search.shut(DOOR, "a mob is in the way");
		assertNull(scene.find(search, START, END).route());
		assertNull(scene.open(DOOR).find(search, START, END).route(), "also when it is open by then");
		assertEquals("ERR NO_PATH | no way; oak_door at 0,1,0 did not open: a mob is in the way | hint=look around", search.withDoors(NO_WAY).text());
	}

	@Test
	void withoutAWayTheNextStepIsToMakeOne() {
		assertEquals("call make_path with the same target, which digs and places blocks", search.otherwise(Goal.at(END)));
		assertEquals("call make_path with the same x and z and with the y where your feet are to be, which digs and places blocks",
			search.otherwise(new Goal(END.x(), null, END.z())));
	}

	@Test
	void aDoorThatStaysClosedIsOpenedBeforeAWayIsMade() {
		DoorScene.of(WITH_TORCH).find(search, START, END);
		assertEquals("open the door that is named here with switch_block, then call goto again; when that fails too, call make_path with the same target,"
			+ " which digs and places blocks", search.otherwise(Goal.at(END)));
	}

	/** Nobody opens it by hand, so the hint is no click on the door itself. */
	@Test
	void anIronDoorThatStaysClosedTakesItsPlateOrALever() {
		Door holding = new Door(IRON.pos(), "iron_door", IRON.closed(), IRON.open(), false, Set.of(new Pos(0, 1, -1)), "wall_torch at 0,2,-1");
		DoorScene.of(holding).find(search, START, END);
		assertEquals("call break_block for what would come off or down with the door that is named here, then call goto again; when that fails too, call make_path"
			+ " with the same target, which digs and places blocks", search.otherwise(Goal.at(END)));

		RouteSearch another = new RouteSearch();
		another.shut(DoorScene.iron(0, 0, new Pos(0, 1, -1)), "the pressure plate in front of it did not open it");
		assertEquals("switch the lever beside the door that is named here with switch_block, or place one right beside it with place_block first, then call goto"
			+ " again; when that fails too, call make_path with the same target, which digs and places blocks", another.otherwise(Goal.at(END)));

		search.shut(DOOR, "a mob is in the way");
		assertEquals("open the door that is named here with switch_block, then call goto again; when that fails too, call make_path with the same target,"
			+ " which digs and places blocks", search.otherwise(Goal.at(END)), "with one more that opens by hand");
	}

	@Test
	void anIronDoorIsAWallThatNobodyNames() {
		assertNull(DoorScene.of(IRON).find(search, START, END).route());
		assertEquals(NO_WAY, search.withDoors(NO_WAY));
	}

	@Test
	void anIronDoorIsAWayOverItsPressurePlateAndNotBack() {
		Door automatic = DoorScene.iron(0, 0, new Pos(0, 1, -1));
		assertEquals(1, doors(DoorScene.of(automatic).find(search, START, END)));
		assertNull(DoorScene.of(automatic).find(search, END, START).route());
		assertEquals(automatic, DoorScene.of(automatic).find(search, START, automatic.pos()).there(), "it is no target");
	}

	/** They would have to go through the doorway a second time, and a route goes to each place only once. */
	@Test
	void whoIsShutInTheDoorwayOfAnIronDoorFindsNoWayPastItsLeaf() {
		Door both = DoorScene.iron(0, 0, new Pos(0, 1, -1), new Pos(0, 1, 1));
		assertNull(DoorScene.of(both).find(search, both.pos(), START).route());
		assertNotNull(DoorScene.of(both).find(search, both.pos(), END).route(), "to the side without the leaf");
	}

	@Test
	void tellsOfTheClosedDoorAtTheTarget() {
		var found = DoorScene.of(DOOR).find(search, START, DOOR.pos());
		assertEquals(PathFinder.Failure.GOAL_NOT_STANDABLE, found.result().failure());
		assertEquals(DOOR, found.there());
		assertEquals(DOOR, DoorScene.of(DOOR).find(search, START, DOOR.pos().up(1)).there(), "its upper half");
		assertNull(DoorScene.of(DOOR).find(search, START, new Pos(1, 1, 0)).there(), "the wall beside it");
	}

	@Test
	void withoutAHeightItDoesNotEndInTheDoorEither() {
		var found = atAnyHeight(DoorScene.of(DOOR), DOOR.pos());
		assertNull(found.route());
		assertEquals(DOOR, found.there(), "it is the reason, as with a height");
		assertEquals(1, found.result().nearest().stepsToColumn(DOOR.pos()));
		assertEquals(IRON, atAnyHeight(DoorScene.of(IRON), IRON.pos()).there(), "one that no click opens");
		assertNull(atAnyHeight(DoorScene.of(IRON), END).there(), "behind that one");
		assertNull(atAnyHeight(DoorScene.of(IRON), new Pos(1, 1, 0)).there(), "the wall beside it");
	}

	@Test
	void whoStandsNowhereIsNotToldOfTheDoor() {
		DoorScene scene = DoorScene.of(DOOR);
		scene.world.set(0, 0, 0, Cell.OPEN);
		var found = scene.find(search, DOOR.pos(), DOOR.pos());
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, found.result().failure());
		assertNull(found.there());
	}
}
