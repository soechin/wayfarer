package wayfarer.core.brewing;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StandTest {
	private static String told(Stand stand) {
		return stand.tell(Kv.of("OK")).toString();
	}

	@Test
	void whatBrewsIsToldWithWhatItBecomes() {
		assertEquals("OK brewing=potion[water]:3 ingredient=nether_wart:1 makes=potion[awkward]:3 fuel=19",
			told(new Stand(List.of("potion[water]", "potion[water]", "potion[water]"), "nether_wart", 1, 19, 0, 400)));
	}

	@Test
	void bottlesThatTheIngredientDoesNotChangeStayAsTheyAre() {
		assertEquals("OK brewing=potion[awkward]:1,potion[healing]:2 ingredient=sugar:4 makes=potion[healing]:2,potion[swiftness]:1 fuel=0",
			told(new Stand(List.of("potion[healing]", "potion[awkward]", "potion[healing]"), "sugar", 4, 0, 0, 1)));
	}

	@Test
	void whenNothingBrewsItSaysSo() {
		assertEquals("OK brewing=none fuel=0", told(new Stand(List.of(), null, 0, 0, 0, 0)));
	}

	@Test
	void whatIsStillInItIsTold() {
		assertEquals("OK brewing=none bottles=potion[awkward]:1 ingredient=nether_wart:2 fuel=7",
			told(new Stand(List.of("potion[awkward]"), "nether_wart", 2, 7, 0, 0)));
	}

	@Test
	void theBlazePowderThatLiesThereCountsAsFuel() {
		assertEquals("OK brewing=none fuel=43", told(new Stand(List.of(), null, 0, 3, 2, 0)));
	}

	@Test
	void whatWasJustPutInCountsAsBrewing() {
		assertEquals("OK brewing=potion[awkward]:1 ingredient=sugar:1 makes=potion[swiftness]:1 fuel=5",
			told(new Stand(List.of("potion[awkward]"), "sugar", 1, 5, 0, 0).begun(400)));
	}

	@Test
	void eachNameIsCounted() {
		assertEquals("nether_wart:1,potion[awkward]:2", Stand.counted(List.of("potion[awkward]", "nether_wart", "potion[awkward]")));
		assertNull(Stand.counted(List.of()));
	}
}
