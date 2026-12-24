package wayfarer.core.items;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack.Part;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StackTest {
	private static final List<Stack> BOWS = List.of(new Stack("bow", 1, 0, 300), new Stack("bow", 1, 1, 5), new Stack("bow", 1, 0, 5),
		new Stack("bow", 1, 1, 300));

	@Test
	void onlyTheItemItselfIsCounted() {
		assertEquals(69, Stack.count(List.of(stack("dirt", 5), stack("stone", 7), stack("dirt", 64)), "dirt"));
		assertEquals(0, Stack.count(List.of(stack("stone", 7)), "dirt"));
	}

	@Test
	void smallStacksGoFirstEitherWay() {
		List<Stack> stacks = List.of(stack("dirt", 64), stack("stone", 1), stack("dirt", 10), stack("dirt", 64));
		for (var first : List.of(Stack.LEAST_MISSED_FIRST, Stack.BEST_FIRST)) {
			assertEquals(List.of(new Part(2, 10), new Part(0, 20)), Stack.take(stacks, "dirt", 30, first));
		}
	}

	@Test
	void thePlainestAndMostWornIsMissedLeast() {
		assertEquals(List.of(new Part(2, 1), new Part(0, 1), new Part(1, 1), new Part(3, 1)), Stack.take(BOWS, "bow", 4, Stack.LEAST_MISSED_FIRST));
	}

	@Test
	void theBestHasTheMostEnchantmentsAndThenTheMostUses() {
		assertEquals(List.of(new Part(3, 1), new Part(1, 1), new Part(0, 1), new Part(2, 1)), Stack.take(BOWS, "bow", 4, Stack.BEST_FIRST));
	}

	@Test
	void whatDoesNotWearOutLastsLongest() {
		List<Stack> stacks = List.of(new Stack("bow", 1, 0, 300), new Stack("bow", 1, 0, null));
		assertEquals(List.of(new Part(1, 1)), Stack.take(stacks, "bow", 1, Stack.BEST_FIRST));
		assertEquals(List.of(new Part(0, 1)), Stack.take(stacks, "bow", 1, Stack.LEAST_MISSED_FIRST));
	}

	@Test
	void withTooFewAllOfThemGo() {
		assertEquals(List.of(new Part(0, 5)), Stack.take(List.of(stack("dirt", 5)), "dirt", 6, Stack.BEST_FIRST));
	}

	private static Stack stack(String id, int count) {
		return new Stack(id, count, 0, null);
	}
}
