package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InVainTest {
	private static final Pos FEET = new Pos(0, 3, 0);
	private static final Pos BLOCK = new Pos(2, 5, 0);

	private final InVain vain = new InVain(5);

	@Test
	void holdsForThatBlockFromThatPlaceOnly() {
		vain.add(FEET, BLOCK);
		assertTrue(vain.has(FEET, BLOCK));
		assertFalse(vain.has(FEET.up(1), BLOCK), "a block higher up");
		assertFalse(vain.has(FEET, BLOCK.up(1)), "another block");
	}

	/** 5 blocks from the eyes are at most 6.8 from the feet. */
	@Test
	void isForgottenWhenABlockInReachChanges() {
		vain.add(FEET, BLOCK);
		vain.changed(new Pos(7, 3, 0));
		assertTrue(vain.has(FEET, BLOCK), "too far away to matter");
		vain.changed(new Pos(0, 9, 3));
		assertFalse(vain.has(FEET, BLOCK));
	}

	@Test
	void canBeForgottenAsAWhole() {
		vain.add(FEET, BLOCK);
		vain.add(BLOCK, FEET);
		vain.clear();
		assertFalse(vain.has(FEET, BLOCK));
		assertFalse(vain.has(BLOCK, FEET));
	}
}
