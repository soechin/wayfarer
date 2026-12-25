package wayfarer.core.brewing;

import org.junit.jupiter.api.Test;
import wayfarer.core.brewing.Order.Load;
import wayfarer.core.brewing.Order.Supplies;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderTest {
	private static final Stand EMPTY = stand(0, 0, 0);
	private static final Order WART = new Order("nether_wart", "potion[water]");
	private static final String CHOOSE = " | hint=name bottles that it changes, or another ingredient";

	/** Without bottles or anything to brew with. */
	private static Stand stand(int uses, int powder, int ticks) {
		return new Stand(List.of(), null, 0, uses, powder, ticks);
	}

	/** With nothing in the brewing stand that comes out. */
	private static Supplies carried(List<String> bottles, int ingredients, int powder) {
		return new Supplies(bottles, List.of(), ingredients, powder);
	}

	private static void expectImpossible(String error, String ingredient, String bottles) {
		assertEquals(error, new Order(ingredient, bottles).impossible().text());
	}

	private static void expectRefused(String error, Load load) {
		assertEquals(error, load.refused().text());
		assertEquals(new Load(load.refused(), null, 0, 0), load);
	}

	@Test
	void takingOutIsAlwaysPossibleAndPutsNothingIn() {
		Order nothing = new Order(null, null);
		assertNull(nothing.impossible());
		assertEquals(new Load(null, null, 0, 0), nothing.load(EMPTY, carried(List.of("potion[water]"), 0, 5)));
		assertEquals(new Load(null, null, 0, 0), nothing.load(stand(1, 0, 200), carried(List.of(), 0, 0)));
	}

	@Test
	void whatIsNoIngredientIsRefused() {
		expectImpossible("ERR NO_RECIPE | nothing is brewed with dirt | hint=name another ingredient, such as nether_wart, which makes potion[awkward] of potion[water]",
			"dirt", "potion[water]");
	}

	@Test
	void anIngredientThatDoesNotChangeTheBottlesSaysWhichItDoes() {
		assertNull(WART.impossible());
		assertNull(new Order("magma_cream", "potion").impossible());
		expectImpossible("ERR NO_RECIPE | magma_cream does not change potion[healing]; it changes potion[awkward], potion[water]" + CHOOSE,
			"magma_cream", "potion[healing]");
		expectImpossible("ERR NO_RECIPE | golden_carrot does not change splash_potion[water]; it changes splash_potion[awkward]" + CHOOSE,
			"golden_carrot", "splash_potion[water]");
		expectImpossible("ERR NO_RECIPE | nether_wart does not change glass_bottle; it changes potion[water]" + CHOOSE, "nether_wart", "glass_bottle");
	}

	@Test
	void whatMakesAnotherBottleSaysOfWhichKind() {
		assertNull(new Order("gunpowder", "potion[healing]").impossible());
		expectImpossible("ERR NO_RECIPE | gunpowder does not change splash_potion[healing]; it changes any brewed potion" + CHOOSE, "gunpowder",
			"splash_potion[healing]");
		expectImpossible("ERR NO_RECIPE | dragon_breath does not change potion; it changes any brewed splash_potion" + CHOOSE, "dragon_breath", "potion");
	}

	@Test
	void upToThreeBottlesGoIn() {
		assertEquals(new Load(null, "potion[water]", 2, 1), WART.load(EMPTY, carried(List.of("potion[water]", "potion[awkward]", "potion[water]"), 1, 1)));
		assertEquals(new Load(null, "potion[water]", 3, 1),
			WART.load(EMPTY, carried(List.of("potion[water]", "potion[water]", "potion[water]", "potion[water]"), 9, 9)));
	}

	@Test
	void blazePowderIsAddedOnlyWithoutFuel() {
		Supplies one = carried(List.of("potion[water]"), 1, 0);
		assertEquals(new Load(null, "potion[water]", 1, 0), WART.load(stand(1, 0, 0), one));
		assertEquals(new Load(null, "potion[water]", 1, 0), WART.load(stand(0, 1, 0), one));
		expectRefused("ERR NO_ITEM | the brewing_stand has no fuel, and you carry no blaze_powder | hint=craft blaze_powder out of a blaze_rod",
			WART.load(EMPTY, one));
	}

	@Test
	void theBlazePowderThatBurnsIsTold() {
		assertEquals("blaze_powder:1", new Load(null, "potion[water]", 3, 1).fuel());
		assertNull(new Load(null, "potion[water]", 3, 0).fuel());
		assertEquals("before that you put in potion[water]:3,nether_wart:1 and blaze_powder:1 as fuel, which the server has not confirmed",
			WART.unconfirmed(null, new Load(null, "potion[water]", 3, 1)));
		assertEquals("before that you took out potion[healing]:1 and put in potion[awkward]:1,blaze_powder:1 and blaze_powder:1 as fuel, which the server has not "
			+ "confirmed", new Order("blaze_powder", "potion").unconfirmed("potion[healing]:1", new Load(null, "potion[awkward]", 1, 1)));
	}

	@Test
	void theBlazePowderToBrewWithDoesNotBurn() {
		Order strength = new Order("blaze_powder", "potion[awkward]");
		List<String> bottles = List.of("potion[awkward]");
		expectRefused("ERR NO_ITEM | the brewing_stand has no fuel, and you carry no blaze_powder besides the one to brew with | hint=craft blaze_powder out of a blaze_rod",
			strength.load(EMPTY, carried(bottles, 1, 1)));
		assertEquals(new Load(null, "potion[awkward]", 1, 1), strength.load(EMPTY, carried(bottles, 2, 2)));
		assertEquals(new Load(null, "potion[awkward]", 1, 0), strength.load(stand(5, 0, 0), carried(bottles, 1, 1)));
	}

	@Test
	void aBrewingStandThatBrewsIsNotDisturbed() {
		Stand busy = new Stand(List.of("potion[awkward]"), "sugar", 1, 3, 0, 1);
		expectRefused("ERR NOT_ALLOWED | the brewing_stand is still brewing potion[swiftness]:1 | hint=use another brewing_stand,"
			+ " or call brew again when a reply has ended with brew_done",
			WART.load(busy, carried(List.of("potion[water]"), 1, 1)));
	}

	@Test
	void bottlesThatThePlayerDoesNotCarryAreNamedWithThoseTheyDo() {
		String hint = " | hint=name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water";
		expectRefused("ERR NO_ITEM | you carry no potion[water]; you carry potion[awkward]:2,splash_potion[water]:1" + hint,
			WART.load(EMPTY, carried(List.of("potion[awkward]", "splash_potion[water]", "potion[awkward]"), 1, 1)));
		expectRefused("ERR NO_ITEM | you carry no potion[water]" + hint, WART.load(EMPTY, carried(List.of(), 1, 1)));
	}

	@Test
	void whatIsStillInTheBrewingStandIsNotSaidToBeCarried() {
		String hint = " | hint=name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water";
		List<String> done = List.of("potion[healing]", "potion[healing]", "potion[healing]");
		expectRefused("ERR NO_ITEM | you carry no potion[water]; you carry potion[awkward]:1; the brewing_stand still holds potion[healing]:3" + hint,
			WART.load(EMPTY, new Supplies(List.of("potion[awkward]"), done, 1, 1)));
		expectRefused("ERR NO_ITEM | you carry no potion[water]; the brewing_stand still holds potion[healing]:3" + hint,
			WART.load(EMPTY, new Supplies(List.of(), done, 1, 1)));
		expectRefused("ERR INVALID_ARGUMENT | sugar changes several kinds of potion: you carry potion[water]:1; the brewing_stand still holds potion[awkward]:1"
			+ " | hint=give one of these as bottles",
			new Order("sugar", "potion").load(EMPTY, new Supplies(List.of("potion[water]"), List.of("potion[healing]", "potion[awkward]"), 1, 1)));
	}

	@Test
	void whatComesOutCanGoInAgain() {
		assertEquals(new Load(null, "potion[water]", 3, 0),
			WART.load(stand(1, 0, 0), new Supplies(List.of("potion[water]"), List.of("potion[water]", "potion[water]"), 1, 0)));
	}

	@Test
	void withoutThePotionTheOneKindThatTheIngredientChangesIsMeant() {
		Order any = new Order("nether_wart", "potion");
		assertEquals(new Load(null, "potion[water]", 1, 1), any.load(EMPTY, carried(List.of("potion[healing]", "potion[water]", "potion[awkward]"), 1, 1)));
		expectRefused("ERR NO_RECIPE | nether_wart does not change potion[healing], potion[awkward]; it changes potion[water]" + CHOOSE,
			any.load(EMPTY, carried(List.of("potion[healing]", "potion[awkward]", "potion[healing]"), 1, 1)));
	}

	@Test
	void ofSeveralKindsTheAiMustNameOne() {
		expectRefused("ERR INVALID_ARGUMENT | sugar changes several kinds of potion: you carry potion[awkward]:1,potion[water]:1 | hint=give one of these as bottles",
			new Order("sugar", "potion").load(EMPTY, carried(List.of("potion[water]", "potion[healing]", "potion[awkward]"), 1, 1)));
	}

	@Test
	void withoutTheIngredientNothingIsPutIn() {
		expectRefused("ERR NO_ITEM | you carry no nether_wart | hint=get some first", WART.load(EMPTY, carried(List.of("potion[water]"), 0, 1)));
	}

	@Test
	void anErrorTellsWhatWasMoved() {
		Load load = new Load(null, "potion[water]", 3, 0);
		assertEquals("before that you put in potion[water]:3,nether_wart:1, which the server has not confirmed", WART.unconfirmed(null, load));
		assertEquals("before that you took out potion[healing]:1 and put in potion[water]:3,nether_wart:1, which the server has not confirmed",
			WART.unconfirmed("potion[healing]:1", load));
		assertEquals("before that you took out potion[healing]:1, which the server has not confirmed",
			new Order(null, null).unconfirmed("potion[healing]:1", new Load(null, null, 0, 0)));
		assertNull(new Order(null, null).unconfirmed(null, new Load(null, null, 0, 0)));
	}
}
