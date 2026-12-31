package wayfarer.core.farming;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.farming.Field.Place;
import wayfarer.core.farming.FieldRules.Hoe;
import wayfarer.core.farming.FieldRules.Work;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldTest {
	private static final Wish CARROTS = Wish.of("carrot", false);
	private static final Soil RIPE = new Soil("farmland", false, "wheat", false, true, true);
	private static final Soil GROWING = new Soil("farmland", false, "wheat", false, false, true);
	private static final Soil FARMLAND = new Soil("farmland", false, "air", true, false, true);
	private static final Soil DIRT = new Soil("dirt", true, "air", true, false, true);
	private static final Soil FLOWER = new Soil("dirt", true, "poppy", false, false, true);
	private static final Soil GRASS = new Soil("dirt", true, "short_grass", false, false, true);
	private static final Soil GRASS_ON_FARMLAND = new Soil("farmland", false, "short_grass", false, false, true);
	private static final Soil STONE = new Soil("stone", false, "air", true, false, true);
	private static final Soil UNKNOWN = new Soil("void_air", false, "void_air", true, false, false);

	/** With as many seeds as given, a hoe, and room for everything but wheat. */
	private static final class Bag implements Supplies {
		private final int seeds;
		private final List<Crop> asked = new ArrayList<>();

		private Bag(int seeds) {
			this.seeds = seeds;
		}

		@Override
		public int seeds(Crop crop) {
			return seeds;
		}

		@Override
		public boolean hasInOffHand(Crop crop) {
			return false;
		}

		@Override
		public Hoe hoe() {
			return Hoe.GOOD;
		}

		@Override
		public boolean hasRoom(Crop crop) {
			asked.add(crop);
			return crop != Crop.WHEAT;
		}
	}

	/** One place beside the other, from x=0 on. */
	private static Field field(Supplies supplies, Soil... soils) {
		return field(supplies, _ -> true, soils);
	}

	private static Field field(Supplies supplies, Predicate<Pos> open, Soil... soils) {
		List<Place> places = new ArrayList<>();
		for (Soil soil : soils) places.add(new Place(ground(places.size()), soil, FieldRules.plan(soil, null, CARROTS)));
		return new Field(places, supplies, open);
	}

	private static Pos ground(int x) {
		return new Pos(x, 63, 0);
	}

	private static List<Pos> grounds(List<Place> places) {
		return places.stream().map(Place::ground).toList();
	}

	@Test
	void whatCanBeDoneIsApartFromWhatIsLeft() {
		Field field = field(new Bag(1), RIPE, GROWING, FARMLAND, DIRT, FLOWER, STONE);
		assertEquals(List.of(ground(2)), grounds(field.todo()));
		assertEquals(List.of(ground(0), ground(2), ground(3)), grounds(field.left()));
	}

	@Test
	void groundIsTilledWithMoreSeedsThanThereIsFarmlandWaiting() {
		assertEquals(List.of(ground(0), ground(1), ground(2)), grounds(field(new Bag(2), FARMLAND, DIRT, DIRT).todo()));
	}

	@Test
	void noSeedsAreKeptForFarmlandThatIsGivenUp() {
		assertEquals(List.of(ground(0), ground(1)), grounds(field(new Bag(1), ground -> ground.x() > 0, FARMLAND, FARMLAND, DIRT).todo()));
		assertEquals(List.of(ground(0), ground(1), ground(2)), grounds(field(new Bag(1), ground -> ground.x() > 1, FARMLAND, FARMLAND, DIRT).todo()));
	}

	@Test
	void theReasonIsWhatIsMissingAndOtherwiseWhatWentWrong() {
		Field field = field(new Bag(1), RIPE, FARMLAND, DIRT, UNKNOWN);
		assertEquals(List.of(new Block(new Pos(0, 64, 0), "wheat", "the inventory has no room for what it drops"), new Block(ground(1), "farmland", "failed at 1"),
			new Block(ground(2), "dirt", "you carry no more carrot"), new Block(ground(3), "not_loaded", "the game does not know from here what is there")),
			field.left(pos -> "failed at " + pos.x()));
	}

	@Test
	void whatIsCarriedIsLookedAtOnceForAllOfAKind() {
		Bag bag = new Bag(1);
		assertEquals(3, field(bag, RIPE, RIPE, RIPE).left(_ -> null).size());
		assertEquals(List.of(Crop.WHEAT), bag.asked);
	}

	@Test
	void whatStandsOnTheGroundIsNamed() {
		assertEquals(List.of(new Block(new Pos(1, 64, 0), "poppy", null)), field(new Bag(1), DIRT, FLOWER).taken());
	}

	@Test
	void wildGrassGoesFirstWhereSomethingIsTilledOrPlanted() {
		assertEquals(List.of(GRASS, GRASS_ON_FARMLAND), Stream.of(GRASS, GRASS_ON_FARMLAND, DIRT, FARMLAND, FLOWER, RIPE, GROWING)
			.filter(soil -> new Place(ground(0), soil, FieldRules.plan(soil, null, CARROTS)).isOvergrown()).toList());
	}

	@Test
	void groundBelowWildGrassTakesTheSameAsBareGround() {
		Field field = field(new Bag(1), GRASS_ON_FARMLAND, GRASS);
		assertEquals(List.of(ground(0)), grounds(field.todo()));
		assertEquals(List.of(new Block(ground(0), "farmland", null), new Block(ground(1), "dirt", "you carry no more carrot")), field.left(_ -> null));
	}

	@Test
	void placesAreCountedAlsoForOneCrop() {
		Field field = field(new Bag(1), GROWING, GROWING, STONE);
		assertEquals(2, field.count(Work.GROWS));
		assertEquals(2, field.count(Work.GROWS, Crop.WHEAT));
		assertEquals(0, field.count(Work.GROWS, Crop.CARROTS));
	}

	@Test
	void groundWithSomethingElseOnItIsNotYetAField() {
		assertTrue(field(new Bag(1), STONE, GROWING).isField());
		assertTrue(field(new Bag(1), STONE, DIRT).isField());
		assertTrue(field(new Bag(1), STONE, GRASS).isField());
		assertFalse(field(new Bag(1), STONE, FLOWER).isField());
		assertFalse(field(new Bag(1), STONE, FLOWER).isNothing());
		assertTrue(field(new Bag(1), STONE, STONE).isNothing());
	}
}
