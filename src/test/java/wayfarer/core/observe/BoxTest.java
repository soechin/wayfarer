package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoxTest {
	@Test
	void theCornersComeInAnyOrder() {
		assertEquals(new Box(-5, 60, -3, 1, 64, 2), Box.between(1, 60, -3, -5, 64, 2));
		assertEquals(new Box(-5, 60, -3, 1, 64, 2), Box.between(-5, 64, 2, 1, 60, -3));
	}

	@Test
	void bothCornersBelongToIt() {
		assertEquals(3 * 2, new Box(-1, 64, 5, 1, 64, 6).size());
	}

	@Test
	void asManyBlocksAsAllowedAreFine() {
		assertNull(new Box(0, 0, 0, 9, 9, 9).refusal());
		assertNull(new Box(0, 0, 0, Box.MAX_BLOCKS - 1, 0, 0).refusal());
	}

	@Test
	void moreAreRefusedWithTheLimit() {
		assertRefused("a box of 10 by 11 by 10", new Box(0, 0, 0, 9, 10, 9));
	}

	@Test
	void theLargestThatCanBeAskedForIsRefused() {
		assertRefused("a box of 4294967296 by 4294967296 by 4294967296", Box.between(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE,
			Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE));
	}

	@Test
	void itsPlacesGoFromTheBottomUp() {
		assertEquals(List.of("1,64,-3", "2,64,-3", "1,64,-2", "2,64,-2", "1,65,-3", "2,65,-3", "1,65,-2", "2,65,-2"),
			new Box(1, 64, -3, 2, 65, -2).places().stream().map(Box::text).toList());
	}

	@Test
	void theLastPlaceThatCanBeAskedForIsOnlyOne() {
		int last = Integer.MAX_VALUE;
		assertEquals(1, new Box(last, last, last, last, last, last).places().size());
	}

	@Test
	void severalStandInOneText() {
		assertEquals("1..5,64,-3;2,65,-3", Box.text(List.of(new Box(1, 64, -3, 5, 64, -3), new Box(2, 65, -3, 2, 65, -3))));
	}

	@Test
	void twoOverlapWhenTheyHaveAPlaceInCommon() {
		Box box = new Box(0, 0, 0, 4, 4, 4);
		for (Box other : List.of(box, new Box(4, 4, 4, 9, 9, 9), new Box(-9, -9, -9, 0, 0, 0), new Box(1, 1, 1, 2, 2, 2), new Box(-9, 2, -9, 9, 2, 9))) {
			assertTrue(box.overlaps(other) && other.overlaps(box), other.text());
		}
		for (Box other : List.of(new Box(5, 0, 0, 9, 4, 4), new Box(0, 5, 0, 4, 9, 4), new Box(0, 0, 5, 4, 4, 9))) {
			assertFalse(box.overlaps(other) || other.overlaps(box), other.text());
		}
	}

	private static void assertRefused(String what, Box box) {
		assertEquals("ERR INVALID_ARGUMENT | " + what + " has more than 1000 blocks | hint=call it once for each part of the box",
			box.refusal().text());
	}
}
