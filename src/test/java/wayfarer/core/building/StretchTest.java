package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StretchTest {
	private static final Pos FIRST = new Pos(3, 64, -2);

	@Test
	void whatHangsTogetherIsOneStretchAlsoOverACorner() {
		Set<Pos> tree = Set.of(FIRST, FIRST.up(1), FIRST.offset(1, 2, 1), FIRST.offset(0, 3, 0));
		assertEquals(tree, Stretch.around(FIRST, tree::contains));
	}

	@Test
	void whatStandsApartIsNot() {
		Pos other = FIRST.offset(2, 0, 0);
		assertEquals(Set.of(FIRST), Stretch.around(FIRST, Set.of(FIRST, other)::contains));
	}

	@Test
	void aLongWallIsPartedOnEachSide() {
		Set<Pos> stretch = Stretch.around(FIRST, place -> place.z() == FIRST.z() && Math.abs(place.y() - FIRST.y()) <= 1);
		assertEquals((2 * Stretch.FAR + 1) * 3, stretch.size());
		assertTrue(stretch.contains(FIRST.offset(Stretch.FAR, 0, 0)));
		assertFalse(stretch.contains(FIRST.offset(-Stretch.FAR - 1, 0, 0)));
	}

	@Test
	void aDeepWallIsPartedToo() {
		assertEquals(2 * Stretch.FAR + 1, Stretch.around(FIRST, place -> place.x() == FIRST.x() && place.y() == FIRST.y()).size());
	}

	@Test
	void allPlacesAreInOnePartEach() {
		Pos apart = FIRST.offset(5, 0, 0);
		assertEquals(List.of(Set.of(FIRST, FIRST.up(1)), Set.of(apart)), Stretch.parts(List.of(FIRST, apart, FIRST.up(1))));
		assertEquals(List.of(), Stretch.parts(List.of()));
	}

	@Test
	void aWallThatIsLongerThanOnePartHasSeveral() {
		List<Pos> wall = IntStream.range(0, 3 * Stretch.FAR).mapToObj(x -> FIRST.offset(x, 0, 0)).toList();
		List<Set<Pos>> parts = Stretch.parts(wall);
		assertEquals(List.of(Stretch.FAR + 1, Stretch.FAR + 1, Stretch.FAR - 2), parts.stream().map(Set::size).toList());
		assertEquals(Set.copyOf(wall), parts.stream().flatMap(Set::stream).collect(Collectors.toSet()));
	}

	@Test
	void farIsWhereItWouldNotGoOnWhateverTheHeight() {
		assertFalse(Stretch.isFar(FIRST, FIRST.offset(Stretch.FAR, 90, -Stretch.FAR)));
		assertTrue(Stretch.isFar(FIRST, FIRST.offset(Stretch.FAR + 1, 0, 0)));
		assertTrue(Stretch.isFar(FIRST, FIRST.offset(0, 0, -Stretch.FAR - 1)));
	}

	@Test
	void aHighPierIsOneStretchFromTheGroundToItsTop() {
		Set<Pos> pier = IntStream.range(-5, 90).mapToObj(FIRST::up).collect(Collectors.toSet());
		assertEquals(pier, Stretch.around(FIRST, pier::contains));
	}

	@Test
	void theWorldAroundABlockEndsWhereItsStretchWould() {
		Grid around = Stretch.around((_, _, _) -> Cell.SOLID, FIRST);
		assertEquals(Cell.SOLID, around.cell(FIRST.offset(Stretch.FAR, 90, -Stretch.FAR)));
		assertEquals(Cell.AVOID, around.cell(FIRST.offset(Stretch.FAR + 1, 0, 0)));
		assertEquals(Cell.AVOID, around.cell(FIRST.offset(0, 0, -Stretch.FAR - 1)));
	}

	@Test
	void itBeginsWithTheFirstBlockWhateverThatIs() {
		assertEquals(Set.of(FIRST), Stretch.around(FIRST, _ -> false));
	}
}
