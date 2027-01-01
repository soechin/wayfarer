package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Journey.Next;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.going.DoorScene.END;
import static wayfarer.core.going.DoorScene.START;

class JourneyTest {
	private static final Door DOOR = DoorScene.door(0, 0);
	/** Right behind it, with no place in between. */
	private static final Door NEXT = DoorScene.door(0, 1);
	private static final ToolResult SWITCHED = ToolResult.ok("OK block=oak_door pos=0,1,0 state=open");
	private static final ToolResult UNCHANGED = ToolResult.ok("OK block=oak_door pos=0,1,0 state=open changed=false");
	private static final ToolResult REFUSED = ToolResult.error(ErrorCode.NOT_SWITCHED, "something is in the way");
	private static final ToolResult STUCK = ToolResult.error(ErrorCode.STUCK, "stuck", "try again");

	private final RouteSearch search = new RouteSearch();

	private Journey journey(DoorScene scene) {
		return new Journey(search, scene.find(search, START, END).route());
	}

	/** A walk along the middle, from one z to another. */
	private static Next walk(int from, int to) {
		return new Next.Walk(at(from), IntStream.rangeClosed(from + 1, to).mapToObj(JourneyTest::at).toList());
	}

	private static Pos at(int z) {
		return new Pos(0, 1, z);
	}

	private static void walks(Journey journey, int from, int to) {
		assertEquals(walk(from, to), journey.next());
		journey.walked();
	}

	private static void opens(Journey journey, Door door, ToolResult reply, boolean open) {
		assertEquals(new Next.Open(door), journey.next());
		journey.opened(reply, open);
	}

	private static void closes(Journey journey, Door door, ToolResult reply, boolean open) {
		assertEquals(new Next.Close(door), journey.next());
		journey.closed(reply, open);
	}

	private static ToolResult arrived(Journey journey, String pos) {
		return journey.arrived(pos, _ -> false);
	}

	private static ToolResult ended(Journey journey) {
		return journey.ended(STUCK, _ -> false);
	}

	@Test
	void withoutADoorItIsOneWalk() {
		Journey journey = journey(DoorScene.of());
		walks(journey, -2, 3);
		assertEquals(new Next.Arrived(), journey.next());
		assertEquals("OK pos=0,1,3", arrived(journey, "0,1,3").text());
		assertEquals(STUCK, ended(journey));
	}

	@Test
	void onAPartOfTheWayTheReplySaysHowMuchIsLeftAndHowToGoOn() {
		Journey journey = new Journey(search, DoorScene.of().find(search, START, END).route().upTo(3, 40, Journey.GO_ON));
		walks(journey, -2, 1);
		assertEquals(new Next.Arrived(), journey.next());
		assertEquals("OK pos=0,1,1 left=40 hint=\"call goto again with the same target to go on from there\"", arrived(journey, "0,1,1").text());
	}

	@Test
	void opensADoorAndClosesItFromTheFirstPlaceBehindIt() {
		Journey journey = journey(DoorScene.of(DOOR));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		walks(journey, 1, 3);
		assertEquals(new Next.Arrived(), journey.next());
		assertEquals("OK pos=0,1,3", arrived(journey, "0,1,3").text());
	}

	@Test
	void leavesADoorThatSomebodyElseHasOpened() {
		Journey journey = journey(DoorScene.of(DOOR));
		walks(journey, -2, -1);
		opens(journey, DOOR, UNCHANGED, true);
		assertEquals(STUCK, ended(journey));
		walks(journey, -1, 3);
		assertEquals(new Next.Arrived(), journey.next());
	}

	@Test
	void waitsForAPressurePlateAndLeavesTheDoorToIt() {
		Door both = DoorScene.iron(0, 0, at(-1), at(1));
		Journey journey = journey(DoorScene.of(both));
		walks(journey, -2, -1);
		assertEquals(new Next.Await(both), journey.next());
		assertFalse(journey.awaited(false));
		assertEquals(new Next.Await(both), journey.next());
		assertTrue(journey.awaited(true));
		assertEquals(STUCK, ended(journey), "the door is not the player's to close");
		walks(journey, -1, 3);
		assertEquals(new Next.Arrived(), journey.next());
		assertEquals("OK pos=0,1,3", arrived(journey, "0,1,3").text());
	}

	@Test
	void tellsOfADoorThatDoesNotOpenFromTheOtherSide() {
		Door first = DoorScene.iron(0, 0, at(-1));
		Door second = DoorScene.iron(0, 2, at(1));
		Journey journey = journey(DoorScene.of(first, second));
		walks(journey, -2, -1);
		assertTrue(journey.awaited(true));
		assertEquals(STUCK, ended(journey), "not yet through");
		walks(journey, -1, 1);
		assertEquals("ERR STUCK | stuck; does not open from this side: iron_door at 0,1,0 | hint=try again", ended(journey).text());
		assertTrue(journey.awaited(true));
		walks(journey, 1, 3);
		assertEquals("OK pos=0,1,3 one_way=0,1,0;0,1,2", arrived(journey, "0,1,3").text());
	}

	@Test
	void inTheDoorwayTheOtherSideIsStillToCome() {
		Door automatic = DoorScene.iron(0, 0, at(-1));
		Journey journey = journey(DoorScene.of(automatic, NEXT));
		walks(journey, -2, -1);
		assertTrue(journey.awaited(true));
		walks(journey, -1, 0);
		assertEquals(STUCK, ended(journey));
		opens(journey, NEXT, SWITCHED, true);
	}

	@Test
	void looksForAnotherWayWhenAPressurePlateDoesNotOpenTheDoor() {
		Door first = DoorScene.iron(0, 0, at(-1));
		Door second = DoorScene.iron(0, 2, at(1));
		Journey journey = journey(DoorScene.of(first, second));
		walks(journey, -2, -1);
		assertFalse(journey.awaited(false));
		assertTrue(journey.awaited(true));
		walks(journey, -1, 1);
		for (int i = 1; i < WaitLimits.BLOCKED; i++) assertFalse(journey.awaited(false), "each door has its own 3 seconds");
		assertTrue(journey.awaited(false));
		assertEquals(new Next.LookAgain(), journey.next());
		assertEquals("ERR STUCK | stuck; iron_door at 0,1,2 did not open: the pressure plate in front of it did not open it | hint=try again",
			search.withReasons(STUCK).text());
	}

	@Test
	void closesTheFirstDoorBeforeItOpensTheSecond() {
		Door second = DoorScene.door(0, 2);
		Journey journey = journey(DoorScene.of(DOOR, second));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		walks(journey, 1, 1);
		opens(journey, second, SWITCHED, true);
		walks(journey, 1, 3);
		closes(journey, second, SWITCHED, false);
		walks(journey, 3, 3);
		assertEquals(new Next.Arrived(), journey.next());
	}

	@Test
	void withoutAPlaceBetweenTwoDoorsItClosesBothBehindTheSecond() {
		Journey journey = journey(DoorScene.of(DOOR, NEXT));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 0);
		opens(journey, NEXT, SWITCHED, true);
		walks(journey, 0, 2);
		closes(journey, DOOR, SWITCHED, false);
		walks(journey, 2, 2);
		closes(journey, NEXT, SWITCHED, false);
		walks(journey, 2, 3);
		assertEquals(new Next.Arrived(), journey.next());
	}

	/** The open leaf bars the way to that side. */
	@Test
	void aroundTheLeafItClosesTheDoorBehindItAndGoesBackIntoTheDoorway() {
		DoorScene scene = DoorScene.besideTheLeaf(DOOR);
		Journey journey = new Journey(search, scene.find(search, START, DoorScene.BESIDE).route());
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		assertEquals(new Next.Walk(at(1), List.of(at(0), DoorScene.BESIDE)), journey.next());
		journey.walked();
		assertEquals(new Next.Arrived(), journey.next());

		Journey back = new Journey(search, scene.find(search, DoorScene.BESIDE, START).route());
		assertEquals(new Next.Walk(DoorScene.BESIDE, List.of(at(0), at(1))), back.next());
		back.walked();
		opens(back, DOOR, SWITCHED, true);
		assertEquals(new Next.Walk(at(1), List.of(at(0), at(-1))), back.next());
		back.walked();
		closes(back, DOOR, SWITCHED, false);
	}

	@Test
	void fromTheDoorwayOfAnIronDoorItGoesBackOntoThePlate() {
		Door both = DoorScene.iron(0, 0, at(-1), at(1));
		Journey journey = new Journey(search, DoorScene.of(both).find(search, at(0), START).route());
		walks(journey, 0, 1);
		assertEquals(new Next.Await(both), journey.next());
		assertTrue(journey.awaited(true));
		assertEquals(new Next.Walk(at(1), List.of(at(0), at(-1), at(-2))), journey.next());
		journey.walked();
		assertEquals("OK pos=0,1,-2", arrived(journey, "0,1,-2").text());
	}

	@Test
	void looksForAnotherWayWhenADoorDoesNotOpen() {
		DoorScene scene = DoorScene.of(DOOR).gap(2, 0);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, REFUSED, false);
		assertEquals(new Next.LookAgain(), journey.next());
		assertNull(journey.way(scene.world, 0, 0));
		assertEquals(STUCK, ended(journey), "the door is not open");
		Route around = scene.find(search, at(-1), END).route();
		journey.goOn(around);
		assertEquals(new Next.Walk(at(-1), around.places().subList(1, 9)), journey.next());
		journey.walked();
		assertEquals(new Next.Arrived(), journey.next());
	}

	@Test
	void aDoorThatIsOpenAlthoughItWentWrongIsThePlayersToClose() {
		DoorScene scene = DoorScene.of(DOOR).gap(2, 0);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, REFUSED, true);
		assertEquals("ERR STUCK | stuck; left open: oak_door at 0,1,0 | hint=try again", ended(journey).text());
		journey.goOn(scene.find(search, at(-1), END).route());
		walks(journey, -1, -1);
		closes(journey, DOOR, SWITCHED, false);
		assertEquals(STUCK, ended(journey));
	}

	@Test
	void onAnotherWayItClosesTheDoorOnceThePlayerIsOutOfItsDoorway() {
		DoorScene scene = DoorScene.of(DOOR, NEXT).gap(6, 0).gap(6, 1);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 0);
		opens(journey, NEXT, REFUSED, false);
		journey.goOn(scene.open(DOOR).find(search, at(0), END).route());
		assertEquals(new Next.Walk(at(0), List.of(at(-1))), journey.next());
		journey.walked();
		closes(journey, DOOR, SWITCHED, false);
	}

	@Test
	void tellsOfADoorThatDidNotCloseAndGoesOn() {
		Journey journey = journey(DoorScene.of(DOOR));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, REFUSED, true);
		walks(journey, 1, 3);
		assertEquals("OK pos=0,1,3 left_open=0,1,0", arrived(journey, "0,1,3").text());
		assertEquals("ERR STUCK | stuck; left open: oak_door at 0,1,0 | hint=try again", ended(journey).text());
	}

	@Test
	void namesEachDoorThatIsLeftOpen() {
		Journey journey = journey(DoorScene.of(DOOR, NEXT));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 0);
		opens(journey, NEXT, SWITCHED, true);
		walks(journey, 0, 2);
		closes(journey, DOOR, REFUSED, true);
		assertEquals("ERR STUCK | stuck; left open: oak_door at 0,1,0, oak_door at 0,1,1 | hint=try again", ended(journey).text(),
			"one that did not close, and one that it had yet to close");
		assertEquals(List.of(DOOR, NEXT), journey.open(_ -> false).toList());
		assertEquals(List.of(NEXT), journey.open(DOOR::equals).toList(), "not one that is closed by now");
		walks(journey, 2, 2);
		closes(journey, NEXT, REFUSED, true);
		assertEquals("OK pos=0,1,3 left_open=0,1,0;0,1,1", arrived(journey, "0,1,3").text());
	}

	@Test
	void aDoorThatIsClosedAllTheSameIsNotLeftOpen() {
		Journey journey = journey(DoorScene.of(DOOR));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, REFUSED, false);
		assertEquals("OK pos=0,1,3", arrived(journey, "0,1,3").text());
	}

	@Test
	void aDoorThatSomebodyElseHasClosedSinceIsNotLeftOpen() {
		Journey journey = journey(DoorScene.of(DOOR, NEXT));
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		assertEquals(STUCK, journey.ended(STUCK, DOOR::equals), "one that it had yet to close");
		walks(journey, -1, 0);
		opens(journey, NEXT, SWITCHED, true);
		walks(journey, 0, 2);
		closes(journey, DOOR, REFUSED, true);
		walks(journey, 2, 2);
		closes(journey, NEXT, REFUSED, true);
		assertEquals("ERR STUCK | stuck; left open: oak_door at 0,1,1 | hint=try again", journey.ended(STUCK, DOOR::equals).text());
		assertEquals("OK pos=0,1,3 left_open=0,1,1", journey.arrived("0,1,3", DOOR::equals).text());
		assertEquals("OK pos=0,1,3", journey.arrived("0,1,3", _ -> true).text());
	}

	@Test
	void aDoorThatItClosesLaterIsNoLongerLeftOpen() {
		DoorScene scene = DoorScene.of(DOOR);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, REFUSED, true);
		// Somebody else has closed it, and a door farther on has sent the player back.
		journey.goOn(scene.find(search, at(1), START).route());
		assertEquals(new Next.Walk(at(1), List.of()), journey.next());
		journey.walked();
		opens(journey, DOOR, SWITCHED, true);
		assertEquals(new Next.Walk(at(1), List.of(at(0), at(-1))), journey.next());
		journey.walked();
		closes(journey, DOOR, SWITCHED, false);
		assertEquals("OK pos=0,1,-2", arrived(journey, "0,1,-2").text());
	}

	@Test
	void showsTheWholeWayAlsoInFrontOfADoor() {
		DoorScene scene = DoorScene.of(DOOR);
		Journey journey = journey(scene);
		assertEquals("0/5", journey.way(scene.world, 1, 0).progress());
		assertEquals(6, journey.way(scene.world, 1, 0).ahead().size());
		walks(journey, -2, -1);
		assertEquals("1/5", journey.way(scene.world, 0, 0).progress(), "while it opens the door");
		journey.opened(SWITCHED, true);
		assertEquals("1/5", journey.way(scene.world, 3, 0).progress(), "with one more step to the middle of the place where it is");
		assertEquals("2/5", journey.way(scene.world, 1, 0).progress());
	}

	@Test
	void showsWhereTheySprintBetweenTheDoors() {
		DoorScene scene = DoorScene.of(DOOR);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		journey.opened(SWITCHED, true);
		assertEquals(1, journey.way(scene.world, 2, 1).sprinted());
		assertEquals(0, journey.way(scene.world, 3, 1).sprinted(), "only in the place where it is");
		assertEquals(0, journey.way(scene.world, 2, 0).sprinted());
	}

	/** What comes behind a door shows once the player is through it. */
	@Test
	void looksForAnotherWayWhenDragonsBreathComesOntoTheRestOfIt() {
		DoorScene scene = DoorScene.of();
		Journey journey = journey(scene);
		assertEquals(walk(-2, 3), journey.next());
		assertFalse(journey.stopped(scene.world, 5), "something else stopped the player");
		assertFalse(journey.stopped(scene.world.breathing(at(-1)), 3), "it is behind them");
		assertEquals(walk(-2, 3), journey.next());
		assertTrue(journey.stopped(scene.world.breathing(at(1)), 3));
		assertEquals(new Next.LookAgain(), journey.next());
		journey.goOn(DoorScene.of().find(search, at(0), END).route());
		assertEquals(walk(0, 3), journey.next());

		DoorScene door = DoorScene.of(DOOR);
		Journey withDoor = journey(door);
		assertEquals(walk(-2, -1), withDoor.next());
		assertFalse(withDoor.stopped(door.world.breathing(at(1)), 1), "behind the door");
	}

	@Test
	void looksForAnotherWayWhenTheyDoNotGetBackAfterSteppingAside() {
		DoorScene scene = DoorScene.of();
		Journey journey = journey(scene);
		journey.steppedAside(3);
		assertEquals(walk(-2, 3), journey.next(), "they can get back by themselves");
		assertFalse(journey.stopped(scene.world, 2), "they have got to the next step since, so something else stopped them");
		journey.steppedAside(2);
		assertTrue(journey.stopped(scene.world, 2));
		assertEquals(new Next.LookAgain(), journey.next());
		journey.goOn(scene.find(search, at(1), END).route());
		assertEquals(walk(1, 3), journey.next());
		assertFalse(journey.stopped(scene.world, 2), "the other way begins where they stand");
	}

	/** Such as from an arrow that was on its way already when the call began. */
	@Test
	void looksForAnotherWayWhenTheyHaveSteppedAsideBeforeTheWalk() {
		DoorScene scene = DoorScene.of(DOOR);
		Journey journey = journey(scene);
		journey.steppedAside();
		assertEquals(walk(-2, -1), journey.next());
		assertTrue(journey.stopped(scene.world, 1));
		journey.goOn(scene.find(search, START, END).route());
		walks(journey, -2, -1);
		journey.steppedAside();
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		assertEquals(walk(1, 3), journey.next());
		assertFalse(journey.stopped(scene.world, 2), "they have been on the route since");
	}

	@Test
	void hasTimeForOtherWaysOnlyWhenThereIsADoor() {
		Route open = DoorScene.of().find(search, START, END).route();
		assertEquals(open.maxTicks(), new Journey(search, open).maxTicks());
		assertEquals(WaitLimits.LONGEST_CALL, journey(DoorScene.of(DOOR)).maxTicks());
	}

	/** It has no door, but each of its steps may take 50 ticks. */
	@Test
	void takesNoLongerThanACallMayOnALongWay() {
		Route route = new Route(IntStream.rangeClosed(0, 64).mapToObj(JourneyTest::at).toList(), List.of(), Set.of(), List.of(), List.of(), 0, null);
		assertTrue(route.maxTicks() > WaitLimits.LONGEST_CALL);
		Journey journey = new Journey(search, route);
		assertEquals(WaitLimits.LONGEST_CALL, journey.maxTicks());
		for (int i = 1; i < journey.maxTicks(); i++) assertFalse(journey.tick());
		assertTrue(journey.tick());
	}

	@Test
	void whenTheTimeIsUpItSaysWhichDoorsDidNotOpenAndHowToGoOn() {
		Journey journey = journey(DoorScene.of(DOOR));
		String late = "ERR STUCK | still on the way to 0,1,3 after 140 seconds, the most that this call takes; stopped at 0,1,-1";
		String hint = " | hint=call goto again with the same target to go on from there";
		assertEquals(late + hint, journey.tooLate("0,1,3", "0,1,-1").text());
		walks(journey, -2, -1);
		opens(journey, DOOR, REFUSED, false);
		assertEquals(late + "; oak_door at 0,1,0 did not open: something is in the way" + hint, journey.tooLate("0,1,3", "0,1,-1").text());
	}

	private static final Pos FOOT = at(-1);
	private static final Pos TOP = at(0).up(2);

	/** To the end of the way up a wall, which is one step in front of the player. */
	private Journey climbing(DoorScene scene) {
		return new Journey(search, scene.carrying(1).find(search, START, END.up(2)).route());
	}

	@Test
	void stopsAtTheFootOfAWallToClimbItAndGoesOnFromTheTop() {
		Journey journey = climbing(new DoorScene().plateau(0, 2));
		assertEquals(WaitLimits.LONGEST_CALL, journey.maxTicks());
		walks(journey, -2, -1);
		assertEquals(new Next.Climb(FOOT, TOP, 1), journey.next());
		journey.climbed(ToolResult.ok("OK"), List.of());
		assertEquals(new Next.Walk(TOP, List.of(TOP.offset(0, 0, 1), TOP.offset(0, 0, 2), TOP.offset(0, 0, 3))), journey.next());
		journey.walked();
		assertEquals(new Next.Arrived(), journey.next());
		assertEquals("OK pos=0,3,3", arrived(journey, "0,3,3").text());
	}

	@Test
	void looksForAnotherWayWhenThePlayerDoesNotGetUp() {
		DoorScene scene = new DoorScene().plateau(0, 2);
		Journey journey = climbing(scene);
		walks(journey, -2, -1);
		journey.climbed(REFUSED, List.of());
		assertEquals(new Next.LookAgain(), journey.next());
		journey.goOn(scene.find(search, FOOT, END.up(2)).route());
		assertTrue(journey.next() instanceof Next.Walk(Pos from, List<Pos> steps) && from.equals(FOOT) && steps.size() == 1, "to a place beside it");
	}

	@Test
	void tellsOfTheBlocksThatAreStillThere() {
		Journey journey = climbing(new DoorScene().plateau(0, 2));
		walks(journey, -2, -1);
		journey.climbed(ToolResult.ok("OK"), List.of(FOOT, FOOT.up(1)));
		assertEquals("OK pos=0,3,0 left_blocks=0,1,-1;0,2,-1", arrived(journey, "0,3,0").text());
		assertEquals("ERR STUCK | stuck; blocks that you placed to climb and that are still there: 0,1,-1, 0,2,-1 | hint=try again", ended(journey).text());
	}

	@Test
	void closesADoorBeforeItClimbs() {
		DoorScene scene = DoorScene.of(DOOR).plateau(2, 2);
		Journey journey = climbing(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		walks(journey, 1, 1);
		assertEquals(new Next.Climb(at(1), at(2).up(2), 1), journey.next());
	}

	private static final Pos FIRE = at(0);

	/** The only way leads through it. */
	private static DoorScene burning() {
		DoorScene scene = new DoorScene().wall(0).gap(0, 0);
		scene.world.set(0, 1, 0, Cell.FIRE);
		return scene;
	}

	@Test
	void putsOutAFireFromThePlaceBeforeIt() {
		for (boolean outByItself : new boolean[] {false, true}) {
			Journey journey = journey(burning());
			walks(journey, -2, -1);
			assertEquals(new Next.PutOut(FIRE), journey.next());
			journey.putOut(outByItself ? REFUSED : SWITCHED, false);
			walks(journey, -1, 3);
			assertEquals(new Next.Arrived(), journey.next());
			assertEquals("OK pos=0,1,3", arrived(journey, "0,1,3").text());
		}
	}

	@Test
	void opensAndClosesTheDoorBeforeItPutsOutTheFireBehindIt() {
		DoorScene scene = DoorScene.of(DOOR).wall(2).gap(0, 2);
		scene.world.set(0, 1, 2, Cell.FIRE);
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		walks(journey, -1, 1);
		closes(journey, DOOR, SWITCHED, false);
		walks(journey, 1, 1);
		assertEquals(new Next.PutOut(at(2)), journey.next());
	}

	@Test
	void looksForAnotherWayWhenAFireIsNotPutOut() {
		DoorScene scene = burning();
		Journey journey = journey(scene);
		walks(journey, -2, -1);
		assertEquals(new Next.PutOut(FIRE), journey.next());
		journey.putOut(REFUSED, true);
		assertEquals(new Next.LookAgain(), journey.next());
		assertNull(scene.find(search, at(-1), END).route());
		journey.goOn(scene.gap(1, 0).find(search, at(-1), END).route());
		assertEquals(0, ((Next.Walk) journey.next()).steps().stream().filter(FIRE::equals).count());
	}

	@Test
	void looksAgainWhenAFireComesOntoTheRestOfTheWalk() {
		for (Pos fire : List.of(at(1), at(1).up(1))) {
			DoorScene scene = new DoorScene();
			Journey journey = journey(scene);
			assertEquals(walk(-2, 3), journey.next());
			scene.world.set(fire.x(), fire.y(), fire.z(), Cell.FIRE);
			assertFalse(journey.stopped(scene.world, 1), "it is behind them");
			assertTrue(journey.stopped(scene.world, 3));
			assertEquals(new Next.LookAgain(), journey.next());
			journey.goOn(scene.find(search, at(0), END).route());
			walks(journey, 0, 0);
			assertEquals(new Next.PutOut(fire), journey.next());
		}
	}

	@Test
	void hasTimeForOtherWaysWhenThereIsAFire() {
		assertEquals(WaitLimits.LONGEST_CALL, journey(burning()).maxTicks());
	}

	@Test
	void onTheWayItCanEndUnlessADoorIsStillToBeClosed() {
		Journey journey = journey(DoorScene.of(DOOR));
		assertTrue(journey.canEnd());
		walks(journey, -2, -1);
		opens(journey, DOOR, SWITCHED, true);
		assertFalse(journey.canEnd());
		assertEquals("OK pos=0,1,-1 left=4 stopped=event hint=\"decide first what to do about what has happened; to go on, call goto again with the same target to go on from"
			+ " there\"", journey.stopped("0,1,-1", 4, _ -> false).text());
	}
}
