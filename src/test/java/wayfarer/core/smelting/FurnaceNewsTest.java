package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.smelting.Furnace.Stack;
import wayfarer.core.smelting.FurnaceNews.Look;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FurnaceNewsTest {
	private static final String FUEL = " hint=\"call smelt at pos= with fuel to go on\"";
	private static final String LOOK = " hint=\"go to pos= with goto, then call get_surroundings to see whether what was in it lies there\"";
	private static final BlockPlace HERE = new BlockPlace("overworld", 1, 64, -3);
	/** Smelting 5 with fuel for 8, which takes 1000 ticks. */
	private static final Furnace FIVE = furnace(new Stack("raw_iron", 5, 0), null, null, 1601, 0);
	private static final String DONE = "smelt_done pos=1,64,-3 smelted=raw_iron n=5";

	private final FurnaceNews news = new FurnaceNews();
	private long now;

	/** A plain furnace. */
	private static Furnace furnace(Stack input, Stack fuel, Stack result, int lit, int cooked) {
		return new Furnace(FurnaceKind.FURNACE, input, fuel, result, lit, cooked);
	}

	/** The player closes a furnace, and it is some game time later. */
	private void close(Furnace furnace) {
		news.see(now, _ -> Look.FAR);
		news.closed(HERE, furnace, true);
	}

	private void pass(int ticks, Look look) {
		now += ticks;
		news.see(now, _ -> look);
	}

	@Test
	void whenEverythingIsSmeltedThatIsToldOnce() {
		close(FIVE);
		pass(999, Look.BURNING);
		assertEquals(List.of(), news.take());
		pass(1, Look.BURNING);
		pass(1, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
		pass(100, Look.OUT);
		assertEquals(List.of(), news.take());
	}

	@Test
	void whatWasDoneAlreadyCountsAsWell() {
		close(furnace(FIVE.input(), null, new Stack("iron_ingot", 2, 0), 1601, 0));
		pass(1000, Look.BURNING);
		assertEquals(List.of("smelt_done pos=1,64,-3 smelted=raw_iron n=7"), news.take());
	}

	@Test
	void aFurnaceThatGoesOutTooEarlyHasStopped() {
		close(furnace(FIVE.input(), null, new Stack("iron_ingot", 2, 0), 1601, 0));
		pass(590, Look.BURNING);
		pass(20, Look.OUT);
		assertEquals(List.of(), news.take());
		pass(1, Look.OUT);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=4 left=3 reason=went_out" + FUEL), news.take());
	}

	@Test
	void aFurnaceCanBeOutForAMoment() {
		close(FIVE);
		pass(1, Look.OUT);
		pass(979, Look.BURNING);
		pass(20, Look.OUT);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void whenTheFuelIsUsedUpItHasStopped() {
		close(furnace(FIVE.input(), null, null, 401, 0));
		pass(400, Look.BURNING);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=2 left=3 reason=went_out" + FUEL), news.take());
	}

	@Test
	void aFurnaceThatIsGoneHasStopped() {
		close(FIVE);
		pass(590, Look.BURNING);
		pass(20, Look.GONE);
		assertEquals(List.of(), news.take());
		pass(1, Look.GONE);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=2 left=3 reason=gone" + LOOK), news.take());
	}

	@Test
	void aFurnaceThatIsGoneWhenItWouldBeDoneHasStoppedToo() {
		close(FIVE);
		pass(990, Look.BURNING);
		pass(21, Look.GONE);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=4 left=1 reason=gone" + LOOK), news.take());
	}

	@Test
	void aFurnaceThatTheServerPutsBackIsNotGone() {
		close(FIVE);
		pass(990, Look.BURNING);
		pass(20, Look.GONE);
		pass(1, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void farAwayItStandsStill() {
		close(FIVE);
		pass(500, Look.BURNING);
		pass(5000, Look.FAR);
		pass(499, Look.BURNING);
		assertEquals(List.of(), news.take());
		pass(1, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aFurnaceThatIsOutWhenThePlayerComesBackIsDone() {
		close(FIVE);
		pass(5000, Look.FAR);
		pass(21, Look.OUT);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aFurnaceThatIsGoneWhenThePlayerComesBackHasStopped() {
		close(FIVE);
		pass(5000, Look.FAR);
		pass(21, Look.GONE);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=0 left=5 reason=gone" + LOOK), news.take());
	}

	@Test
	void usingTheFurnaceAgainReplacesWhatThereWasToTell() {
		close(FIVE);
		pass(1000, Look.BURNING);
		close(FIVE);
		assertEquals(List.of(), news.take());
		pass(1000, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
		close(FIVE);
		pass(995, Look.BURNING);
		close(furnace(null, null, null, 606, 0));
		pass(100, Look.BURNING);
		assertEquals(List.of(), news.take());
	}

	@Test
	void whatTheAiDidNotTakeOutStaysToBeTold() {
		Furnace done = furnace(null, null, new Stack("iron_ingot", 5, 0), 600, 0);
		close(FIVE);
		pass(1000, Look.BURNING);
		news.closed(HERE, done, false);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aFurnaceThatWasBusyIsFollowedToo() {
		news.closed(HERE, FIVE, false);
		pass(1000, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void eachFurnaceHasItsOwnNews() {
		BlockPlace there = new BlockPlace("overworld", 5, 64, -3);
		close(FIVE);
		news.closed(there, FIVE, true);
		pass(1000, Look.BURNING);
		news.closed(new BlockPlace("overworld", 9, 64, -3), FIVE, true);
		assertEquals(List.of(DONE, "smelt_done pos=5,64,-3 smelted=raw_iron n=5"), news.take());
	}

	@Test
	void aFurnaceThatDoesNotBurnIsNoNews() {
		close(furnace(FIVE.input(), null, null, 0, 0));
		close(furnace(null, FIVE.fuel(), null, 0, 0));
		pass(5000, Look.OUT);
		assertEquals(List.of(), news.take());
	}

	@Test
	void anotherWorldBeginsWithoutNews() {
		close(FIVE);
		pass(1000, Look.BURNING);
		news.forget();
		assertEquals(List.of(), news.take());
		close(FIVE);
		news.forget();
		pass(1000, Look.BURNING);
		assertEquals(List.of(), news.take());
	}

	@Test
	void aFasterFurnaceIsDoneInHalfTheTime() {
		close(new Furnace(FurnaceKind.BLAST_FURNACE, FIVE.input(), null, null, 801, 0));
		pass(499, Look.BURNING);
		assertEquals(List.of(), news.take());
		pass(1, Look.BURNING);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aFasterFurnaceThatGoesOutHasMadeTwiceAsMany() {
		close(new Furnace(FurnaceKind.BLAST_FURNACE, FIVE.input(), null, null, 801, 0));
		pass(290, Look.BURNING);
		pass(21, Look.OUT);
		assertEquals(List.of("smelt_stopped pos=1,64,-3 smelting=raw_iron made=2 left=3 reason=went_out" + FUEL), news.take());
	}
}
