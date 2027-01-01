package wayfarer.core.building;

import org.junit.jupiter.api.Test;

import wayfarer.core.nav.Pos;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnfinishedTest {
	private static final String OVERWORLD = "minecraft:overworld";
	private static final String NETHER = "minecraft:the_nether";

	@Test
	void onlyWhatIsStillToBePlacedIsLeft() {
		Unfinished building = Unfinished.of(OVERWORLD, design("stone at=0..8,64,0"), List.of(new Need("stone", 9, 2, 5), new Need("glass", 3, 0, 1), new Need("dirt", 4, 4, 0)), Map.of());
		assertEquals(Map.of("stone", 2, "dirt", 4), building.left());
		assertFalse(building.isFinished());
		assertTrue(Unfinished.of(OVERWORLD, design("stone at=0..8,64,0"), List.of(new Need("stone", 9, 0, 0)), Map.of()).isFinished());
	}

	@Test
	void withAHelperBlockThatAnotherCallCanTakeAwayItIsNotFinished() {
		Map<Pos, String> helpers = Map.of(new Pos(9, 64, 0), "dirt");
		Unfinished building = new Unfinished(OVERWORLD, design("stone at=0..8,64,0"), Map.of(), helpers);
		assertFalse(building.isFinished());
		assertEquals(building, building.ended(Stop.TIME_UP));
		assertEquals(building, building.ended(Stop.EVENT));
		assertTrue(building.ended(null).isFinished(), "the player did not get at it");
		assertTrue(building.ended(Stop.STUCK).isFinished());
		assertTrue(new Unfinished(OVERWORLD, building.design(), Map.of(), Map.of()).ended(Stop.TIME_UP).isFinished());
		Unfinished more = new Unfinished(OVERWORLD, building.design(), Map.of("stone", 3), helpers);
		assertEquals(more, more.ended(null), "the next call goes on with the building anyway");
	}

	@Test
	void theLineTellsWhereItIsAndWhatHasToBeGot() {
		Map<String, Integer> left = new LinkedHashMap<>();
		left.put("oak_planks", 800);
		left.put("glass", 44);
		left.put("torch", 4);
		Unfinished building = new Unfinished(OVERWORLD, design("oak_planks at=0..19,64..74,0..14"), left, Map.of());
		Map<String, Integer> carried = Map.of("oak_planks", 30, "torch", 4);
		assertEquals("unfinished_build at=0..19,64..74,0..14 dim=minecraft:overworld missing=oak_planks:770,glass:44", building.line(item -> carried.getOrDefault(item, 0)));
		assertEquals("unfinished_build at=0..19,64..74,0..14 dim=minecraft:overworld", building.line(_ -> 800));
	}

	@Test
	void grassIsCarriedForDirt() {
		Unfinished building = new Unfinished(OVERWORLD, design("dirt at=0..4,64,0"), Map.of("dirt", 5), Map.of());
		assertEquals("unfinished_build at=0..4,64,0 dim=minecraft:overworld missing=dirt:2", building.line(item -> item.equals("grass_block") ? 3 : 0));
	}

	@Test
	void itIsCoveredByADesignThatNamesAllOfItsPlaces() {
		Unfinished building = at(OVERWORLD, "stone at=0..8,64,0");
		assertTrue(building.isCoveredBy(new Unfinished(OVERWORLD, design("stone at=0..4,64,0;5..8,64,0"), Map.of("stone", 1), Map.of())));
		assertTrue(building.isCoveredBy(at(OVERWORLD, "dirt at=0..8,64..70,0 glass at=2,64,0 open at=3,64,0")), "with a window, a doorway and more on top");
		assertFalse(building.isCoveredBy(at(OVERWORLD, "stone at=0..7,64,0")), "one place is not named");
		assertFalse(building.isCoveredBy(at(NETHER, "stone at=0..8,64,0")));
	}

	@Test
	void itTakesThePlaceOfTheOneBeforeInTheSamePlace() {
		Unfinished before = at(OVERWORLD, "stone at=0..8,64..70,0..8");
		assertNull(before.notInsteadOf(null));
		assertNull(before.notInsteadOf(before));
		assertNull(at(OVERWORLD, "glass at=8..20,70,8").notInsteadOf(before));
		String why = "another one is remembered: at=0..8,64..70,0..8 dim=minecraft:overworld; to remember this one instead, call build with only forget=true,"
			+ " and then with these blocks and only_count=true";
		assertEquals(why, at(OVERWORLD, "glass at=9..20,70,8").notInsteadOf(before));
		assertEquals(why, at(NETHER, "glass at=8..20,70,8").notInsteadOf(before));
	}

	@Test
	void inAnotherDimensionItIsRefused() {
		Unfinished building = at(OVERWORLD, "stone at=0..8,64..70,0..8");
		assertNull(building.refusal(OVERWORLD));
		assertEquals("ERR CANNOT_REACH | the unfinished building is in another dimension: at=0..8,64..70,0..8 dim=minecraft:overworld, and you are in minecraft:the_nether"
			+ " | hint=go to minecraft:overworld first, then call build again; to build something else here, call build with blocks", building.refusal(NETHER).text());
	}

	@Test
	void whenForgottenItsDesignIsTold() {
		assertEquals("OK forgotten=true at=0..8,64,0 dim=minecraft:overworld\ndesign\n- stone at=0..8,64,0\n- open at=1,64,0",
			at(OVERWORLD, "stone at=0..8,64,0 open at=1,64,0").forgotten().text());
	}

	@Test
	void whenAnotherTakesItsPlaceItsBoxAndWhatWasLeftAreTold() {
		Map<String, Integer> left = new LinkedHashMap<>();
		left.put("oak_planks", 770);
		left.put("glass", 44);
		assertEquals("forgotten_build at=0..19,64..74,0..14 dim=minecraft:overworld left=oak_planks:770,glass:44",
			new Unfinished(OVERWORLD, design("oak_planks at=0..19,64..74,0..14"), left, Map.of()).forgottenLine());
		assertEquals("forgotten_build at=0..8,64,0 dim=minecraft:overworld",
			new Unfinished(OVERWORLD, design("stone at=0..8,64,0"), Map.of(), Map.of(new Pos(9, 64, 0), "dirt")).forgottenLine(), "with only a helper block left");
	}

	@Test
	void itsHelperBlocksGoWithADesignInTheSamePlace() {
		Map<Pos, String> helpers = Map.of(new Pos(9, 64, 0), "dirt");
		Unfinished building = new Unfinished(OVERWORLD, design("stone at=0..8,64,0"), Map.of("stone", 3), helpers);
		assertEquals(helpers, building.helpersFor(OVERWORLD, building.design()));
		assertEquals(helpers, building.helpersFor(OVERWORLD, design("glass at=8,64,0")));
		assertEquals(Map.of(), building.helpersFor(OVERWORLD, design("stone at=9,64,0")), "it is somewhere else");
		assertEquals(Map.of(), building.helpersFor("minecraft:the_nether", building.design()));
	}

	private static Unfinished at(String dimension, String blocks) {
		return new Unfinished(dimension, design(blocks), Map.of("stone", 3), Map.of());
	}

	private static Blueprint design(String blocks) {
		return Blueprint.read(blocks).design();
	}
}
