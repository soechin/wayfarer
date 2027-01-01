package wayfarer.core.farming;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.Stop;
import wayfarer.core.farming.FarmReport.Scene;
import wayfarer.core.farming.Field.Place;
import wayfarer.core.farming.FieldRules.Hoe;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmReportTest {
	private static final Scene SCENE = new Scene("1,64,2", 0, List.of(), List.of());
	private static final String AGAIN = "call farm again with the same arguments";
	private static final Soil RIPE = new Soil("farmland", false, "wheat", false, true, true);
	private static final Soil GROWING = new Soil("farmland", false, "wheat", false, false, true);
	private static final Soil FARMLAND = new Soil("farmland", false, "air", true, false, true);
	private static final Soil TORCH = new Soil("dirt", true, "torch", false, false, true);

	/** Nothing but room for what is harvested. */
	private static final Supplies EMPTY_HANDS = new Supplies() {
		@Override
		public int seeds(Crop crop) {
			return 0;
		}

		@Override
		public boolean hasInOffHand(Crop crop) {
			return false;
		}

		@Override
		public Hoe hoe() {
			return Hoe.NONE;
		}

		@Override
		public boolean hasRoom(Crop crop) {
			return true;
		}
	};

	private static FarmReport report(Tally done, Wish wish, Soil... soils) {
		List<Place> places = new ArrayList<>();
		for (Soil soil : soils) places.add(new Place(new Pos(places.size(), 63, 0), soil, FieldRules.plan(soil, null, wish)));
		Field field = new Field(places, EMPTY_HANDS, _ -> true);
		return new FarmReport(done, field, field.left(_ -> null));
	}

	private static Tally tally(int harvested, int planted, int tilled) {
		Tally tally = new Tally();
		for (int i = 0; i < harvested; i++) tally.harvested(Crop.WHEAT);
		for (int i = 0; i < planted; i++) tally.planted(Crop.CARROTS);
		for (int i = 0; i < tilled; i++) tally.tilled();
		return tally;
	}

	@Test
	void aFieldThatIsDoneTakesOneLineAndWhatCameOfIt() {
		assertEquals("OK harvested=3 planted=2 tilled=1 growing=2 empty=1 dry=3 pos=1,64,2\ncrops\n- wheat harvested=3 growing=2\n- carrots planted=2\ngot\n- wheat n=3\n"
			+ "drops\n- wheat_seeds at=1,64,0", report(tally(3, 2, 1), Wish.of(null, false), GROWING, GROWING, FARMLAND)
			.told(Stop.TIME_UP, new Scene("1,64,2", 3, List.of("wheat n=3"), List.of("wheat_seeds at=1,64,0"))).text());
	}

	@Test
	void aFieldInWhichNothingIsRipeIsNoError() {
		assertEquals("OK harvested=0 planted=0 tilled=0 growing=1 pos=1,64,2\ncrops\n- wheat growing=1", report(tally(0, 0, 0), Wish.of(null, false), GROWING).told(null, SCENE).text());
	}

	@Test
	void ripeCropsThatAreToStayAreNotLeft() {
		assertEquals("OK harvested=0 planted=0 tilled=0 ripe=1 pos=1,64,2\ncrops\n- wheat ripe=1", report(tally(0, 0, 0), Wish.of("carrot", true), RIPE).told(null, SCENE).text());
	}

	@Test
	void whatStandsOnTheGroundIsToldWithTheNextStep() {
		assertEquals("OK harvested=0 planted=1 tilled=0 not_empty=1 pos=1,64,2 hint=\"to plant below what is listed under not_empty, take it away with break_block when nobody "
				+ "needs it, then " + AGAIN + "; otherwise leave it there\"\ncrops\n- carrots planted=1\nnot_empty\n- torch at=0,64,0",
			report(tally(0, 1, 0), Wish.of("carrot", false), TORCH).told(null, SCENE).text());
	}

	@Test
	void whatIsLeftComesFirstWithItsReasonAndNextStep() {
		assertEquals("OK harvested=0 planted=1 tilled=0 not_empty=1 left=1 pos=1,64,2 hint=\"get more carrot, then " + AGAIN + "\"\ncrops\n- carrots planted=1\nleft\n"
			+ "- farmland at=1,63,0 why=\"you carry no more carrot\"\nnot_empty\n- torch at=0,64,0",
			report(tally(0, 1, 0), Wish.of("carrot", false), TORCH, FARMLAND).told(null, SCENE).text());
	}

	@Test
	void afterAStopTheNextStepIsToCallAgain() {
		String late = report(tally(1, 0, 0), Wish.of(null, false), RIPE).told(Stop.TIME_UP, SCENE).text();
		assertTrue(late.startsWith("OK harvested=1 planted=0 tilled=0 left=1 stopped=time_up pos=1,64,2 hint=\"" + AGAIN + "\"\n"), late);
		String called = report(tally(1, 0, 0), Wish.of(null, false), RIPE).told(Stop.EVENT, SCENE).text();
		assertTrue(called.startsWith("OK harvested=1 planted=0 tilled=0 left=1 stopped=event pos=1,64,2 hint=\"decide first what to do about what has happened; to go on, " + AGAIN + "\"\n"), called);
		String stuck = report(tally(1, 0, 0), Wish.of(null, false), RIPE).told(Stop.STUCK, SCENE).text();
		assertTrue(stuck.startsWith("OK harvested=1 planted=0 tilled=0 left=1 stopped=stuck pos=1,64,2 hint=\"" + ErrorCode.NOT_FARMED.hint() + "\"\n"), stuck);
	}

	@Test
	void whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst() {
		assertEquals("ERR NOT_FARMED | nothing was harvested, tilled or planted, and 1 block is left: farmland at=0,63,0 why=\"you carry no more carrot\"; you are at 1,64,2"
			+ " | hint=get more carrot, then " + AGAIN, report(tally(0, 0, 0), Wish.of("carrot", false), FARMLAND).told(null, SCENE).text());
	}

	@Test
	void whatWasOnlyPickedUpIsToldTogetherWithWhatIsLeft() {
		assertEquals("OK harvested=0 planted=0 tilled=0 left=1 pos=1,64,2 hint=\"get more carrot, then " + AGAIN + "\"\ngot\n- wheat n=3\nleft\n"
				+ "- farmland at=0,63,0 why=\"you carry no more carrot\"\ndrops\n- wheat_seeds at=1,64,0",
			report(tally(0, 0, 0), Wish.of("carrot", false), FARMLAND).told(null, new Scene("1,64,2", 0, List.of("wheat n=3"), List.of("wheat_seeds at=1,64,0"))).text());
	}

	@Test
	void groundThatWasOnlyTilledIsSomethingDone() {
		assertTrue(report(tally(0, 0, 1), Wish.of("carrot", false), FARMLAND).told(null, SCENE).ok());
		assertTrue(report(tally(0, 1, 0), Wish.of("carrot", false), FARMLAND).told(null, SCENE).ok());
	}

	@Test
	void anErrorTellsWhatWasDoneBeforeIt() {
		assertEquals("ERR PAUSED | the user paused you; so far harvested=3 planted=2 tilled=1 left=1 | hint=wait",
			report(tally(3, 2, 1), Wish.of(null, false), RIPE, GROWING).addTo(ToolResult.error(ErrorCode.PAUSED, "the user paused you", "wait")).text());
	}
}
