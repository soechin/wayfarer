package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static wayfarer.core.going.DoorScene.END;
import static wayfarer.core.going.DoorScene.START;

class RouteSearchTest {
	private static final Door DOOR = DoorScene.door(0, 0);
	private static final Door IRON = DoorScene.iron(0, 0);
	private static final Door WITH_TORCH = new Door(DOOR.pos(), "oak_door", DOOR.closed(), DOOR.open(), true, Set.of(), "wall_torch at 0,2,-1");
	private static final ToolResult NO_WAY = ToolResult.error(ErrorCode.NO_PATH, "no way", "look around");

	private static final String MAKE_ONE = "call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks";

	private final RouteSearch search = new RouteSearch();

	private static int doors(RouteSearch.Found found) {
		return found.route().doors().size();
	}

	private RouteSearch.Found atAnyHeight(DoorScene scene, Pos end) {
		return search.find(scene.world, scene::closed, scene.lift, START, new Goal(end.x(), null, end.z()));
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
			+ " it all the same | hint=look around", search.withReasons(NO_WAY).text());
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
		assertEquals("ERR NO_PATH | no way; oak_door at 0,1,0 did not open: a mob is in the way | hint=look around", search.withReasons(NO_WAY).text());
	}

	@Test
	void theWayLeadsStraightThroughAFire() {
		DoorScene scene = new DoorScene();
		scene.world.set(0, 1, 0, Cell.FIRE);
		assertEquals(List.of(new Route.Fire(1, new Pos(0, 1, 0))), scene.find(search, START, END).route().fires());
	}

	@Test
	void aFireThatWasNotPutOutIsAWallUntilTheCallEnds() {
		DoorScene scene = new DoorScene().wall(0).gap(0, 0);
		Pos fire = new Pos(0, 1, 0);
		scene.world.set(0, 1, 0, Cell.FIRE);
		assertNotNull(scene.find(search, START, END).route());
		search.burns(fire, "there is lava beside it");
		assertNull(scene.find(search, START, END).route());
		assertEquals("ERR NO_PATH | no way; you did not put out the fire at 0,1,0: there is lava beside it | hint=look around", search.withReasons(NO_WAY).text());
		assertEquals(List.of(), scene.gap(5, 0).find(search, START, END).route().fires(), "then it goes around");
	}

	/** Right behind the only door. */
	@Test
	void saysWhenOnlyDragonsBreathIsInTheWay() {
		DoorScene scene = DoorScene.of(DOOR);
		scene.world.breathing(new Pos(0, 1, 1));
		assertNull(scene.find(search, START, END).route());
		assertEquals("ERR NO_PATH | no way; dragon's breath is in the way | hint=dragon's breath is gone after a while: call it again, or pick another target",
			search.withReasons(NO_WAY).text());
		search.shut(DOOR, "a mob is in the way");
		assertNull(scene.find(search, START, END).route());
		assertEquals("ERR NO_PATH | no way; oak_door at 0,1,0 did not open: a mob is in the way | hint=look around", search.withReasons(NO_WAY).text(), "the door as well");
	}

	@Test
	void whoWalksAroundForLongerOpensWhatAClickOpens() {
		Door plate = DoorScene.iron(4, 0, new Pos(4, 1, -1));
		Door torch = new Door(new Pos(2, 1, 0), "oak_door", DOOR.closed(), DOOR.open(), true, Set.of(), WITH_TORCH.holds());
		Door stuck = DoorScene.door(-3, 0);
		Door open = DoorScene.door(-5, 0);
		DoorScene scene = DoorScene.of(DOOR).add(plate).add(torch).add(stuck).open(open);
		search.shut(stuck, "a mob is in the way");
		Doors doors = search.doors(scene.world, scene::closed);
		assertEquals(Cell.doorway(0, 0), doors.cell(DOOR.pos()));
		assertEquals(plate.closed(), doors.cell(plate.pos()), "one that a pressure plate opens");
		assertEquals(torch.closed(), doors.cell(torch.pos()), "one with a torch on it");
		assertEquals(stuck.closed(), doors.cell(stuck.pos()), "one that did not open");
		assertEquals(open.open(), doors.cell(open.pos()), "one that is open already");
		assertEquals(Cell.SOLID, doors.cell(new Pos(1, 1, 0)), "the wall");
		assertEquals("ERR NO_PATH | no way; oak_door at -3,1,0 did not open: a mob is in the way | hint=look around", search.withReasons(NO_WAY).text(), "nothing else is told");
	}

	/** A wall that they could climb does not count, because nothing is placed for this. */
	@Test
	void theNearestPlaceThatFitsIsFoundThroughADoorAndOverNoWall() {
		Around south = new Around(END, 1, place -> place.z() > 0);
		DoorScene scene = DoorScene.of(DOOR).carrying(9);
		RouteSearch.Found found = search.find(scene.world, scene::closed, START, south);
		assertEquals(new Pos(0, 1, 1), found.route().places().getLast());
		assertEquals(1, doors(found));

		search.shut(DOOR, "a mob is in the way");
		found = search.find(scene.world, scene::closed, START, south);
		assertNull(found.route());
		assertNull(found.there());
		assertEquals(PathFinder.Failure.NO_ROUTE, found.result().failure());
		assertEquals(PathFinder.Failure.START_NOT_STANDABLE, search.find(scene.world, scene::closed, START.up(1), south).result().failure());
	}

	/** As in a fight, where a wall is climbed and a way that is too long does not count. */
	@Test
	void theNearestPlaceThatFitsIsFoundOverAWallWithinSoManyPlaces() {
		DoorScene scene = new DoorScene().plateau(0, 2).carrying(1);
		Around south = new Around(END.up(2), 1, place -> place.z() > 0);
		assertEquals(1, search.find(scene.world, scene::closed, scene.lift, START, south, PathFinder.MAX_VISITED).route().climbs().size());
		assertEquals(PathFinder.Failure.TOO_FAR_TO_SEARCH, search.find(scene.world, scene::closed, scene.lift, START, south, 2).result().failure());
	}

	@Test
	void withoutAWayTheNextStepIsToMakeOne() {
		assertEquals(MAKE_ONE, search.otherwise(Goal.at(END)));
		assertEquals("call sail when water is in the way, otherwise make_path with the same x and z and with the y where your feet are to be, which digs and places"
			+ " blocks", search.otherwise(new Goal(END.x(), null, END.z())));
	}

	@Test
	void aDoorThatStaysClosedIsOpenedBeforeAWayIsMade() {
		DoorScene.of(WITH_TORCH).find(search, START, END);
		assertEquals("open the door that is named here with switch_block, then call goto again; when that fails too, " + MAKE_ONE,
			search.otherwise(Goal.at(END)));
	}

	/** The gates on the way to that goal, after the search for one was in vain. */
	private String gates(DoorScene scene, Goal goal) {
		assertNull(search.findPart(scene.world, scene::closed, scene.lift, START, goal, false).route());
		search.nameGates(scene.world, scene::closed, scene.lift, START, goal);
		return search.withReasons(NO_WAY).reason();
	}

	/** One in the wall is on the way to the end. The other one is beside the start, where no way leads. */
	@Test
	void aFenceGateOnTheWayIsOpenedBeforeAWayIsMade() {
		DoorScene scene = new DoorScene().wall(0);
		scene.world.set(1, 1, 0, Cell.gate(0, 1)).set(1, 2, 0, Cell.OPEN).set(3, 1, -2, Cell.gate(1, 0));
		assertEquals("no way; the fence gate at 1,1,0 stays closed, because animals could get out", gates(scene, Goal.at(END)));
		assertEquals("open the fence gate that is named here with switch_block, then call goto again; when that fails too, " + MAKE_ONE, search.otherwise(Goal.at(END)));
		scene.gap(4, 0);
		assertEquals(0, doors(scene.find(search, START, END)), "a way around");
	}

	@Test
	void twoFenceGatesAboveEachOtherAreBothNamed() {
		DoorScene scene = new DoorScene().wall(0);
		scene.world.set(1, 1, 0, Cell.gate(0, 1)).set(1, 2, 0, Cell.gate(0, 1));
		assertEquals("no way; the fence gate at 1,1,0 stays closed, because animals could get out; the fence gate at 1,2,0 stays closed, because animals could get out",
			gates(scene, Goal.at(END)));
		assertEquals("open the fence gates that are named here with switch_block, then call goto again; when that fails too, " + MAKE_ONE, search.otherwise(Goal.at(END)));
	}

	/** The goal is not loaded. Nearer to it than the start they get only through the gate. */
	@Test
	void aFenceGateIsNamedAlsoWhenTheGoalIsFarAway() {
		DoorScene scene = new DoorScene().wall(-1);
		scene.world.set(1, 1, -1, Cell.gate(0, 1)).set(1, 2, -1, Cell.OPEN);
		assertEquals("no way; the fence gate at 1,1,-1 stays closed, because animals could get out", gates(scene, Goal.at(new Pos(0, 1, 200))));
	}

	@Test
	void aFenceGateThatLeadsNowhereIsNotNamed() {
		DoorScene scene = new DoorScene().wall(0);
		assertEquals("no way", gates(scene, Goal.at(END)), "without any");
		scene.world.set(3, 1, -2, Cell.gate(1, 0));
		assertEquals("no way", gates(scene, Goal.at(END)));
		assertEquals(MAKE_ONE, search.otherwise(Goal.at(END)));
	}

	/** Nobody opens it by hand, so the hint is no click on the door itself. */
	@Test
	void anIronDoorThatStaysClosedTakesItsPlateOrALever() {
		Door holding = new Door(IRON.pos(), "iron_door", IRON.closed(), IRON.open(), false, Set.of(new Pos(0, 1, -1)), "wall_torch at 0,2,-1");
		DoorScene.of(holding).find(search, START, END);
		assertEquals("call break_block for what would come off or down with the door that is named here, then call goto again; when that fails too, "
			+ MAKE_ONE, search.otherwise(Goal.at(END)));

		RouteSearch another = new RouteSearch();
		another.shut(DoorScene.iron(0, 0, new Pos(0, 1, -1)), "the pressure plate in front of it did not open it");
		assertEquals("switch the lever beside the door that is named here with switch_block, or place one right beside it with place_block first, then call goto"
			+ " again; when that fails too, " + MAKE_ONE, another.otherwise(Goal.at(END)));

		search.shut(DOOR, "a mob is in the way");
		assertEquals("open the door that is named here with switch_block, then call goto again; when that fails too, " + MAKE_ONE,
			search.otherwise(Goal.at(END)), "with one more that opens by hand");
	}

	@Test
	void anIronDoorIsAWallThatNobodyNames() {
		assertNull(DoorScene.of(IRON).find(search, START, END).route());
		assertEquals(NO_WAY, search.withReasons(NO_WAY));
	}

	@Test
	void anIronDoorIsAWayOverItsPressurePlateAndNotBack() {
		Door automatic = DoorScene.iron(0, 0, new Pos(0, 1, -1));
		assertEquals(1, doors(DoorScene.of(automatic).find(search, START, END)));
		assertNull(DoorScene.of(automatic).find(search, END, START).route());
		assertEquals(automatic, DoorScene.of(automatic).find(search, START, automatic.pos()).there(), "it is no target");
	}

	@Test
	void whoIsShutInTheDoorwayOfAnIronDoorGetsPastItsLeafFromThePlateBehind() {
		Pos behind = new Pos(0, 1, 1);
		Door both = DoorScene.iron(0, 0, new Pos(0, 1, -1), behind);
		assertEquals(List.of(both.pos(), behind, both.pos(), new Pos(0, 1, -1), START), DoorScene.of(both).find(search, both.pos(), START).route().places());
		assertNotNull(DoorScene.of(both).find(search, both.pos(), END).route(), "to the side without the leaf");
		Door one = DoorScene.iron(0, 0, new Pos(0, 1, -1));
		assertNull(DoorScene.of(one).find(search, one.pos(), START).route(), "without a plate there");
	}

	/** From the north the open leaf bars the way to the west. So the player goes on to the south, and from there past the door, which is closed again. */
	@Test
	void whereTheOpenLeafIsInTheWayItTurnsRoundBehindTheDoor() {
		DoorScene scene = DoorScene.besideTheLeaf(DOOR);
		Pos front = new Pos(0, 1, -1);
		Pos behind = new Pos(0, 1, 1);
		Route there = scene.find(search, START, DoorScene.BESIDE).route();
		assertEquals(List.of(START, front, DOOR.pos(), behind, DOOR.pos(), DoorScene.BESIDE), there.places());
		assertEquals(List.of(new Route.Passage(DOOR, 2, false, false)), there.doors());
		Route back = scene.find(search, DoorScene.BESIDE, START).route();
		assertEquals(there.places().reversed(), back.places());
		assertEquals(List.of(new Route.Passage(DOOR, 3, false, false)), back.doors());
	}

	/** A door with a wall right behind it, so that one goes on to the east or to the west, where the open leaf is. The ground behind the wall joins both. */
	private static DoorScene aroundACorner(Door door) {
		DoorScene scene = DoorScene.of(door).gap(-1, 0).gap(1, 0);
		scene.world.column(-1, 1, -1, 3).column(1, 1, -1, 3).column(0, 1, 1, 3);
		return scene;
	}

	/** Behind one that a pressure plate has opened the leaf is still in the way. */
	@Test
	void itGoesAroundRatherThanBackPastADoorThatAPressurePlateHasOpened() {
		Door automatic = DoorScene.iron(0, 0, new Pos(0, 1, -1));
		Pos east = new Pos(1, 1, 0);
		Pos end = new Pos(-1, 1, 2);
		List<Pos> around = List.of(START, new Pos(0, 1, -1), automatic.pos(), east, new Pos(1, 1, 1), new Pos(1, 1, 2), new Pos(0, 1, 2), end);
		assertEquals(around, aroundACorner(automatic).find(search, START, end).route().places(), "both take equally long but for the door");
		assertEquals(9, aroundACorner(automatic).find(search, START, DoorScene.BESIDE).route().last(), "4 steps longer");
		DoorScene longer = aroundACorner(automatic);
		longer.world.column(0, 1, 2, 3);
		List<Pos> back = List.of(START, new Pos(0, 1, -1), automatic.pos(), east, automatic.pos(), DoorScene.BESIDE);
		assertEquals(back, longer.find(search, START, DoorScene.BESIDE).route().places(), "6 steps longer");
		assertEquals(back, aroundACorner(DOOR).find(search, START, DoorScene.BESIDE).route().places(), "one that the player closes");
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

	@Test
	void climbsAWallWhereThatIsQuickerThanToGoAround() {
		DoorScene scene = new DoorScene().plateau(0, 2).carrying(1);
		Pos up = END.up(2);
		assertEquals(List.of(new Route.Climb(1, 1)), scene.find(search, START, up).route().climbs());
		scene.world.set(1, 1, -1, Cell.SOLID);
		assertEquals(List.of(), scene.find(search, START, up).route().climbs(), "with a step beside it");
		scene.world.set(1, 1, -1, Cell.OPEN).set(6, 1, -1, Cell.SOLID);
		assertEquals(1, scene.find(search, START, up).route().climbs().size(), "with a step far away");
	}

	@Test
	void withoutEnoughBlocksAWallIsOne() {
		Pos up = END.up(3);
		DoorScene scene = new DoorScene().plateau(0, 3);
		assertNull(scene.find(search, START, up).route());
		assertNull(scene.carrying(1).find(search, START, up).route());
		assertEquals(2, scene.carrying(2).find(search, START, up).route().blocks());
		assertNull(new DoorScene().plateau(0, 4).carrying(9).find(search, START, END.up(4)).route(), "however many the player has when it is higher");
	}

	/** Each of them takes one, and those that are taken away again lie at the foot. */
	@Test
	void theBlocksHaveToBeEnoughForAllWalls() {
		DoorScene scene = new DoorScene().plateau(0, 2).plateau(2, 4);
		Pos up = END.up(4);
		assertEquals(List.of(new Route.Climb(1, 1), new Route.Climb(3, 1)), scene.carrying(2).find(search, START, up).route().climbs());
		assertNull(scene.carrying(1).find(search, START, up).route());
		scene.world.set(6, 1, -1, Cell.SOLID).set(6, 3, 1, Cell.SOLID);
		assertEquals(List.of(), scene.find(search, START, up).route().climbs(), "around both, also where one would do");
	}

	@Test
	void aWallThatThePlayerDidNotGetUpIsClimbedFromSomewhereElse() {
		DoorScene scene = new DoorScene().plateau(0, 2).carrying(1);
		Pos foot = new Pos(0, 1, -1);
		assertEquals(foot, scene.find(search, START, END.up(2)).route().places().get(1));
		search.tooHigh(foot, "something is in the way");
		Route other = scene.find(search, START, END.up(2)).route();
		assertEquals(1, other.climbs().size());
		assertFalse(other.places().contains(foot) && other.places().indexOf(foot) == other.climbs().getFirst().foot());
		assertEquals("ERR NO_PATH | no way; you did not get up the wall from 0,1,-1: something is in the way | hint=look around", search.withReasons(NO_WAY).text());
	}
}
