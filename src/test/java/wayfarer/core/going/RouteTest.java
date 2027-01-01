package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.nav.Way;
import wayfarer.core.switching.SwitchRules;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RouteTest {
	private static final Door DOOR = DoorScene.door(0, 0);

	/** From north to south through the middle. */
	private static Route route(DoorScene scene, int from, int to) {
		return route(scene, from, to, 1);
	}

	private static Route route(DoorScene scene, int from, int to, int height) {
		Pos start = new Pos(0, 1, from);
		return scene.find(new RouteSearch(), start, new Pos(0, height, to)).route();
	}

	@Test
	void aDoorIsOpenedFromThePlaceBeforeIt() {
		Route route = route(DoorScene.of(DOOR), -2, 2);
		assertEquals(List.of(new Pos(0, 1, -2), new Pos(0, 1, -1), new Pos(0, 1, 0), new Pos(0, 1, 1), new Pos(0, 1, 2)), route.places());
		assertEquals(List.of(new Route.Passage(DOOR, 2, false, false)), route.doors());
		assertEquals(1, route.doors().getFirst().from());
		assertEquals(Set.of(2), route.doorways());
	}

	@Test
	void aPartOfItHasOnlyTheDoorsAndWallsUpToItsEnd() {
		Door next = DoorScene.door(0, 2);
		Route route = route(DoorScene.of(DOOR, next).plateau(4, 2).carrying(9), -2, 6, 3);
		assertEquals(List.of(2, 4), route.doors().stream().map(Route.Passage::doorway).toList());
		assertEquals(List.of(new Route.Climb(5, 1)), route.climbs());
		Route part = route.upTo(3, 7, "go on");
		assertEquals(route.places().subList(0, 4), part.places());
		assertEquals(route.doors().subList(0, 1), part.doors());
		assertEquals(Set.of(2), part.doorways());
		assertEquals(List.of(), part.climbs());
		assertEquals(7, part.left());
		assertEquals("go on", part.goOn());
		assertEquals(route.climbs(), route.upTo(6, 7, null).climbs());
	}

	@Test
	void fromItsDoorwayWhenThePlayerSetsOutThere() {
		Route route = route(DoorScene.of(DOOR), 0, -2);
		assertEquals(List.of(new Route.Passage(DOOR, 0, false, false)), route.doors());
		assertEquals(0, route.doors().getFirst().from());
	}

	@Test
	void aPressurePlateOpensADoorByItselfAndCanBeOnBothSides() {
		Pos before = new Pos(0, 1, -1);
		Pos behind = new Pos(0, 1, 1);
		Door oneWay = DoorScene.iron(0, 0, before);
		assertEquals(List.of(new Route.Passage(oneWay, 2, true, true)), route(DoorScene.of(oneWay), -2, 2).doors());
		Door both = DoorScene.iron(0, 0, before, behind);
		assertEquals(List.of(new Route.Passage(both, 2, true, false)), route(DoorScene.of(both), -2, 2).doors());
		assertEquals(List.of(new Route.Passage(both, 2, true, false)), route(DoorScene.of(both), 2, -2).doors());
	}

	@Test
	void aDoorWhoseLeafIsNotInTheWayStaysClosed() {
		Route route = route(DoorScene.of(DOOR), 0, 2);
		assertEquals(List.of(), route.doors(), "out of the doorway to the other side");
		assertEquals(Set.of(0), route.doorways());
	}

	@Test
	void aDoorThatIsOpenIsOnlyADoorway() {
		Route route = route(DoorScene.of(DOOR).open(DOOR), -2, 2);
		assertEquals(List.of(), route.doors());
		assertEquals(Set.of(2), route.doorways());
	}

	@Test
	void behindDoorwaysThatFollowOneAnother() {
		Route route = route(DoorScene.of(DOOR, DoorScene.door(0, 1)), -2, 3);
		assertEquals(Set.of(2, 3), route.doorways());
		assertEquals(4, route.beyond(2));
		assertEquals(0, route.beyond(-1), "the start is in none");
		assertEquals(route.last(), route.beyond(route.last()));
	}

	/** From behind the corner, the wall beside the second door can hide the first one. */
	@Test
	void whereTheWayTurnsInADoorwayTheDoorsBeforeItAreClosedFromThere() {
		Pos start = new Pos(0, 1, -1);
		DoorScene scene = DoorScene.of(DOOR, DoorScene.door(0, 1), DoorScene.door(0, 2));
		// Past the third door only to the east, because its open leaf is to the west.
		scene.world.set(1, 1, 2, Cell.OPEN).set(1, 2, 2, Cell.OPEN).column(0, 1, 3, 3);
		Route route = scene.find(new RouteSearch(), start, new Pos(1, 1, 3)).route();
		assertEquals(List.of(start, new Pos(0, 1, 0), new Pos(0, 1, 1), new Pos(0, 1, 2), new Pos(1, 1, 2), new Pos(1, 1, 3)), route.places());
		assertEquals(3, route.beyond(1), "the first door");
		assertEquals(3, route.beyond(2), "the second one");
		assertEquals(4, route.beyond(3), "the one where it turns");
	}

	@Test
	void whoSetsOutInADoorwayLeavesItFirst() {
		Route route = route(DoorScene.of(DOOR).open(DOOR), 0, 2);
		assertEquals(1, route.beyond(-1));
	}

	@Test
	void theLastDoorwayCanBeTheEnd() {
		Door second = DoorScene.door(0, 1);
		Route route = route(DoorScene.of(DOOR, second).open(second), -2, 1);
		assertEquals(Set.of(2, 3), route.doorways());
		assertEquals(3, route.beyond(2));
	}

	@Test
	void findsTheWallsThatAreTooHighForAJump() {
		DoorScene scene = new DoorScene().plateau(0, 1).plateau(2, 4).carrying(2);
		Route route = scene.find(new RouteSearch(), new Pos(0, 1, -2), new Pos(0, 5, 3)).route();
		Route.Climb climb = new Route.Climb(3, 2);
		assertEquals(List.of(climb), route.climbs(), "and not the step before it");
		assertEquals(climb, route.climb(3));
		assertNull(route.climb(4), "from the top on");
	}

	@Test
	void theWayOutOfWaterIsNoWall() {
		DoorScene scene = new DoorScene().carrying(2);
		scene.world.set(0, 0, -2, Cell.WATER).set(0, -1, -2, Cell.SOLID);
		Route route = scene.find(new RouteSearch(), new Pos(0, 0, -2), new Pos(0, 1, 0)).route();
		assertEquals(3, route.places().size());
		assertEquals(List.of(), route.climbs());
	}

	@Test
	void eachDoorAddsTwoClicksAndTwoWalksToThem() {
		assertEquals(4 * Walker.STEP_TICKS + Walker.maxTicks(1), route(DoorScene.of(), -2, 2).maxTicks());
		assertEquals(4 * Walker.STEP_TICKS + 3 * Walker.maxTicks(1) + 2 * SwitchRules.Kind.DOOR.maxTicks(), route(DoorScene.of(DOOR), -2, 2).maxTicks());
	}

	/** From a block on a pillar of 20 down to the floor. */
	@Test
	void aDeepFallAddsItsTime() {
		DoorScene scene = new DoorScene();
		scene.world.withoutFallDamage().column(0, 1, 0, 20);
		Route route = scene.find(new RouteSearch(), new Pos(0, 21, 0), new Pos(0, 1, 1)).route();
		assertEquals(List.of(new Pos(0, 21, 0), new Pos(0, 1, 1)), route.places());
		assertEquals(Walker.STEP_TICKS + Walker.fallTicks(route.places()) + Walker.maxTicks(1), route.maxTicks());
	}

	@Test
	void showsWhatIsAheadToTheEnd() {
		DoorScene scene = DoorScene.of(DOOR);
		Route route = route(scene, -2, 2);
		Way way = route.way(scene.world, 1, 3);
		assertEquals(List.of(new Way.Spot(0.5, 1, -0.5), new Way.Spot(0.5, 1, 0.5), new Way.Spot(0.5, 1, 1.5), new Way.Spot(0.5, 1, 2.5)), way.ahead());
		assertEquals(new Way.Spot(0.5, 1, 2.5), way.goal());
		assertEquals("1/4", way.progress());
		assertEquals(2, way.sprinted());
		assertEquals(1, route.way(scene.world, 4, 0).ahead().size(), "at the end");
		assertEquals(0, route.way(scene.world, 4, 0).sprinted(), "a walk that is over");
	}

	/** The player hangs on it where a jump would not get them, and gets up without a block. */
	@Test
	void aLadderIsNoWallAndTheWalkAfterItHasItsOwnTime() {
		DoorScene scene = new DoorScene().plateau(2, 4).carrying(9);
		for (int y = 1; y <= 4; y++) scene.world.set(0, y, 1, Cell.climbable(0, 1));
		Route route = route(scene, 0, 3, 5);
		assertEquals(List.of(new Pos(0, 1, 0), new Pos(0, 1, 1), new Pos(0, 2, 1), new Pos(0, 3, 1), new Pos(0, 4, 1), new Pos(0, 5, 2), new Pos(0, 5, 3)), route.places());
		assertEquals(List.of(), route.climbs());
		assertEquals(6 * Walker.STEP_TICKS + 2 * Walker.maxTicks(1), route.maxTicks());
		assertEquals(5 * Walker.STEP_TICKS + 2 * Walker.maxTicks(1), route(scene, 1, 3, 5).maxTicks(), "from its foot");
	}

	@Test
	void theFirstHurdleIsADoorAndBehindItTheNextWall() {
		DoorScene scene = DoorScene.of(DOOR).plateau(3, 2).carrying(9);
		Hurdle.Leg toTheDoor = route(scene, -2, 4, 3).leg(_ -> true);
		assertEquals(List.of(new Pos(0, 1, -1)), toTheDoor.steps());
		assertEquals(new Hurdle.Shut(new Pos(0, 1, -1), DOOR), toTheDoor.next());
		Hurdle.Leg toTheWall = route(scene.open(DOOR), -2, 4, 3).leg(_ -> true);
		assertEquals(List.of(new Pos(0, 1, -1), new Pos(0, 1, 0), new Pos(0, 1, 1), new Pos(0, 1, 2)), toTheWall.steps());
		assertEquals(new Hurdle.Wall(new Pos(0, 1, 2), 1), toTheWall.next());
	}

	@Test
	void anOpenDoorwayIsPassedFromPlaceToPlace() {
		DoorScene scene = DoorScene.of(DOOR).open(DOOR);
		Hurdle.Leg leg = route(scene, -2, 3).leg(place -> !scene.world.isDoorway(place));
		assertEquals(new Hurdle.Leg(List.of(new Pos(0, 1, -1)), new Hurdle.Narrow(new Pos(0, 1, -1), List.of(new Pos(0, 1, 0), new Pos(0, 1, 1)))), leg);
		assertEquals(new Hurdle.Leg(List.of(), new Hurdle.Narrow(new Pos(0, 1, 0), List.of(new Pos(0, 1, 1)))), route(scene, 0, 3).leg(place -> !scene.world.isDoorway(place)),
			"from inside");
	}

	@Test
	void withoutAHurdleItGoesToTheEnd() {
		Hurdle.Leg leg = route(new DoorScene(), -1, 1).leg(_ -> true);
		assertEquals(List.of(new Pos(0, 1, 0), new Pos(0, 1, 1)), leg.steps());
		assertNull(leg.next());
		assertEquals(List.of(), route(new DoorScene(), 0, 0).leg(_ -> true).steps());
	}

	@Test
	void aLadderIsOneHurdleUpToTheFloorAboveAndDownAgain() {
		DoorScene scene = new DoorScene().plateau(2, 4).carrying(9);
		for (int y = 1; y <= 4; y++) scene.world.set(0, y, 1, Cell.climbable(0, 1));
		Predicate<Pos> stands = place -> scene.world.cell(place).kind() != Cell.Kind.CLIMBABLE;
		Hurdle.Leg up = route(scene, -1, 3, 5).leg(stands);
		assertEquals(List.of(new Pos(0, 1, 0)), up.steps());
		List<Pos> rungs = List.of(new Pos(0, 1, 1), new Pos(0, 2, 1), new Pos(0, 3, 1), new Pos(0, 4, 1));
		assertEquals(new Hurdle.Narrow(new Pos(0, 1, 0), Stream.concat(rungs.stream(), Stream.of(new Pos(0, 5, 2))).toList()), up.next());
		assertEquals(new Hurdle.Narrow(rungs.getFirst(), List.of(rungs.get(1), rungs.get(2), rungs.get(3), new Pos(0, 5, 2))), route(scene, 1, 3, 5).leg(stands).next(),
			"from its foot");
		assertEquals(new Hurdle.Narrow(rungs.getLast(), List.of(new Pos(0, 5, 2))), scene.find(new RouteSearch(), rungs.getLast(), new Pos(0, 5, 3)).route().leg(stands).next(),
			"from its highest rung");
		Route down = scene.find(new RouteSearch(), new Pos(0, 5, 2), new Pos(0, 1, 0)).route();
		assertEquals(new Hurdle.Narrow(new Pos(0, 5, 2), Stream.concat(rungs.reversed().stream(), Stream.of(new Pos(0, 1, 0))).toList()), down.leg(stands).next());
		Route toItsFoot = scene.find(new RouteSearch(), new Pos(0, 5, 2), rungs.getFirst()).route();
		assertEquals(new Hurdle.Narrow(new Pos(0, 5, 2), rungs.reversed()), toItsFoot.leg(stands).next());
	}

	/** In a way one block wide. */
	private static DoorScene burning(Pos... fires) {
		DoorScene scene = new DoorScene();
		for (int z = -6; z <= 6; z++) scene.world.column(-1, 1, z, 3).column(1, 1, z, 3);
		for (Pos fire : fires) scene.world.set(fire.x(), fire.y(), fire.z(), Cell.FIRE);
		return scene;
	}

	@Test
	void aFireIsPutOutFromThePlaceBeforeIt() {
		Pos first = new Pos(0, 1, 0);
		Pos head = new Pos(0, 2, 2);
		Route route = route(burning(first, head), -2, 3);
		assertEquals(List.of(new Route.Fire(1, first), new Route.Fire(3, head)), route.fires());
		assertEquals(List.of(new Route.Fire(1, first)), route.upTo(3, 7, null).fires());
		assertEquals(Map.of(), route.putOut(1), "in front of it");
		assertEquals(Map.of(first, Cell.OPEN), route.putOut(3));
		assertEquals(Map.of(first, Cell.OPEN, head, Cell.OPEN), route.putOut(5));
	}

	@Test
	void aFireIsAHurdle() {
		Pos fire = new Pos(0, 1, 0);
		Predicate<Pos> stands = place -> !place.equals(fire);
		assertEquals(new Hurdle.Leg(List.of(new Pos(0, 1, -1)), new Hurdle.Burning(new Pos(0, 1, -1), fire)), route(burning(fire), -2, 2).leg(stands));
		DoorScene behind = DoorScene.of(DOOR).open(DOOR);
		Pos next = new Pos(0, 1, 1);
		behind.world.set(0, 1, 1, Cell.FIRE);
		for (int x = -6; x <= 6; x++) {
			if (x != 0) behind.world.column(x, 1, 1, 3);
		}
		assertEquals(new Hurdle.Narrow(new Pos(0, 1, -1), List.of(fire)), route(behind, -1, 2).leg(place -> !behind.world.isDoorway(place)).next(), "up to the doorway before it");
		assertEquals(new Hurdle.Burning(fire, next), route(behind, 0, 2).leg(place -> !behind.world.isDoorway(place)).next());
	}
}
