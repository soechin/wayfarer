package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The numbers are those of vanilla. */
class MobKindTest {
	/** Each kind of monster begins with 2 unless it says otherwise. */
	private static final double MONSTER = 2;

	@Test
	void mostDoWhatAllOfTheirKindDo() {
		assertEquals(3, grown("zombie").damage(3));
		assertEquals(3, young("zombie").damage(3));
		assertEquals(MONSTER, grown("skeleton").damage(MONSTER));
	}

	@Test
	void aWitherSkeletonDoesMoreThanOtherSkeletons() {
		assertEquals(4, grown("wither_skeleton").damage(MONSTER));
	}

	@Test
	void theBiggerOnesDoMore() {
		assertEquals(6, sized("phantom", 0).damage(MONSTER));
		assertEquals(9, sized("phantom", 3).damage(MONSTER));
		assertEquals(4, sized("slime", 4).damage(MONSTER));
		assertEquals(2, sized("slime", 2).damage(MONSTER));
		assertEquals(6, sized("magma_cube", 4).damage(MONSTER));
		assertEquals(3, sized("magma_cube", 1).damage(MONSTER));
	}

	@Test
	void theSmallestSlimesDoNothing() {
		assertEquals(0, sized("slime", 1).damage(MONSTER));
	}

	@Test
	void theYoungOfSomeDoLess() {
		assertEquals(0.5, young("hoglin").damage(6));
		assertEquals(6, grown("hoglin").damage(6));
		assertEquals(0.5, young("zoglin").damage(6));
		assertEquals(6, grown("zoglin").damage(6));
		assertEquals(1, young("goat").damage(2));
		assertEquals(2, grown("goat").damage(2));
	}

	private static MobKind grown(String id) {
		return new MobKind(id, false, 0);
	}

	private static MobKind young(String id) {
		return new MobKind(id, true, 0);
	}

	private static MobKind sized(String id, int size) {
		return new MobKind(id, false, size);
	}
}
