package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LastSeenTest {
	private static final Pos NEAR = new Pos(0, 64, 0);
	private static final Pos FAR = new Pos(150, 64, 0);

	private final LastSeen<String> seen = new LastSeen<>();

	@Test
	void whatIsTooFarAwayIsAsItWasSeenLast() {
		assertEquals("air", seen.at(FAR, "air"));
		assertEquals("stone", seen.at(FAR, "stone"));
		assertEquals("stone", seen.at(FAR, null));
	}

	@Test
	void whatWasNeverSeenIsUnknown() {
		seen.at(NEAR, "stone");
		assertNull(seen.at(FAR, null));
	}

	@Test
	void otherPlacesThanThoseOfTheDesignAreForgotten() {
		seen.at(NEAR, "stone");
		seen.at(FAR, "stone");
		seen.keep(Set.of(FAR));
		assertNull(seen.at(NEAR, null));
		assertEquals("stone", seen.at(FAR, null));
	}
}
