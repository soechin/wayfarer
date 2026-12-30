package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.mining.Rock.Spot;
import wayfarer.core.nav.Pos;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FaceTest {
	private static final Pos HERE = new Pos(0, 1, 0);
	private static final Pos THERE = new Pos(4, 1, 0);
	private static final int STAIRS = 5;
	private final TestRock rock = new TestRock();

	/** @param ticks how long it takes to get {@link #THERE} */
	private static Map<Pos, Double> places(double ticks) {
		Map<Pos, Double> places = new LinkedHashMap<>();
		places.put(HERE, 0.0);
		places.put(THERE, ticks);
		return places;
	}

	/** A wall to the east of {@link #THERE}, three wide and so high. */
	private void wall(int high) {
		rock.set(new Pos(5, 1, -1), new Pos(5, high, 1), Spot.WANTED);
	}

	@Test
	void onFlatGroundStairsLeadStraightDownToAWholeRow() {
		Face face = Face.find(places(20), STAIRS, rock);
		assertEquals(HERE, face.from());
		assertEquals(9, face.worth());
		// Its highest blocks are at y=0.
		assertEquals(-2, face.tunnel().end().y());
		assertEquals(3, face.tunnel().end().stepsToColumn(HERE));
		assertEquals(3 * WayIn.STEP, face.ticks());
	}

	@Test
	void aWallIsBetterWhenThePlayerIsThereSooner() {
		wall(3);
		assertEquals(new Face(THERE, new Tunnel(THERE, 1, 0, false), 9, 20), Face.find(places(20), STAIRS, rock));
		assertEquals(HERE, Face.find(places(3 * WayIn.STEP), STAIRS, rock).from());
	}

	@Test
	void aWholeRowIsWorthMoreThanANearOne() {
		wall(2);
		rock.set(new Pos(-9, 0, -9), new Pos(9, 0, 9), Spot.OTHER);
		Face face = Face.find(places(20), STAIRS, rock);
		assertEquals(9, face.worth());
		assertEquals(4 * WayIn.STEP, face.ticks());
	}

	@Test
	void withoutAWholeRowTheOneThatBringsTheMostIsTaken() {
		wall(2);
		rock.set(new Pos(-1, 1, 1), new Pos(1, 1, 1), Spot.WANTED);
		assertEquals(new Face(THERE, new Tunnel(THERE, 1, 0, false), 6, 20), Face.find(places(20), 0, rock));
		assertEquals(new Tunnel(HERE, 0, 1, false), Face.find(Map.of(HERE, 0.0), 0, rock).tunnel());
	}

	@Test
	void stairsEndWhereSomethingHasToStay() {
		rock.set(new Pos(-1, 0, -1), new Pos(1, 0, 1), Spot.KEPT);
		assertNull(Face.find(Map.of(HERE, 0.0), STAIRS, rock));
	}

	@Test
	void thereIsNoneWhereNothingOfTheKindMayBeDug() {
		assertNull(Face.find(places(20), 0, rock));
		TestRock beside = new TestRock() {
			@Override
			public boolean isKind(Pos pos) {
				return pos.y() == 1;
			}
		};
		assertNull(Face.find(places(20), 0, beside));
	}
}
