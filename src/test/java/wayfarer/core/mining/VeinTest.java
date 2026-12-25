package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VeinTest {
	private static final Pos START = new Pos(5, 60, -3);

	@Test
	void blocksThatTouchAtASideAnEdgeOrACornerAreConnected() {
		Pos side = START.up(1);
		Pos edge = side.offset(1, 1, 0);
		Pos corner = edge.offset(-1, -1, -1);
		Pos far = edge.offset(2, 0, 0);
		assertEquals(Set.of(START, side, edge, corner), Set.copyOf(Vein.around(START, List.of(), Set.of(START, side, edge, corner, far)::contains)));
	}

	@Test
	void theNamedBlockComesFirstAndThenTheNearestSteps() {
		List<Pos> trunk = List.of(START, START.up(1), START.up(2), START.up(3));
		assertEquals(trunk, Vein.around(START, List.of(), trunk::contains));
	}

	@Test
	void thereIsAMostThatIsTaken() {
		assertEquals(Vein.MAX_BLOCKS, Vein.around(START, List.of(), _ -> true).size());
	}

	@Test
	void whatBelongedToItCountsAlthoughItIsNoLongerConnected() {
		Pos gone = START.up(1);
		Pos apart = START.up(4);
		Pos besideApart = START.up(5);
		assertEquals(List.of(START, apart, besideApart), Vein.around(START, List.of(START, gone, apart), Set.of(START, apart, besideApart)::contains));
	}
}
