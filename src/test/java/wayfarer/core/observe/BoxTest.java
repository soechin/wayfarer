package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BoxTest {
	@Test
	void theCornersComeInAnyOrder() {
		assertEquals(new Box(-5, 60, -3, 1, 64, 2), Box.between(1, 60, -3, -5, 64, 2));
		assertEquals(new Box(-5, 60, -3, 1, 64, 2), Box.between(-5, 64, 2, 1, 60, -3));
	}

	@Test
	void bothCornersBelongToIt() {
		assertEquals(3 * 2, new Box(-1, 64, 5, 1, 64, 6).blocks());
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

	private static void assertRefused(String what, Box box) {
		assertEquals("ERR INVALID_ARGUMENT | " + what + " has more than 1000 blocks | hint=ask for a smaller box, or for one part after the other",
			box.refusal().text());
	}
}
