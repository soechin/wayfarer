package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TameAnimalTest {
	@Test
	void whoseItIsAndWhetherItSits() {
		assertEquals("yours", new TameAnimal(true, false, 40, 40).text());
		assertEquals("yours,sitting", new TameAnimal(true, true, 40, 40).text());
		assertEquals("tame", new TameAnimal(false, false, 40, 40).text());
		assertEquals("tame,sitting", new TameAnimal(false, true, 40, 40).text());
	}

	@Test
	void onlyOnesOwnIsSaidToBeHurt() {
		assertEquals("yours,sitting,health=12/40", new TameAnimal(true, true, 12, 40).text());
		assertEquals("yours,health=39.5/40", new TameAnimal(true, false, 39.5F, 40).text());
		assertEquals("tame", new TameAnimal(false, false, 12, 40).text());
	}
}
