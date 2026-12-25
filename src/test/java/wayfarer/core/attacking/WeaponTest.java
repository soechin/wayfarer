package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import wayfarer.core.attacking.Weapon.Charge;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The numbers of the weapons are those of vanilla. */
class WeaponTest {
	private static final Weapon HAND = new Weapon(1, 4, false, false, false);
	private static final Weapon STONE_SWORD = new Weapon(5, 1.6, true, false, true);
	private static final Weapon STONE_AXE = new Weapon(9, 0.8, false, false, true);
	private static final Weapon WORN_DIAMOND_SWORD = new Weapon(7, 1.6, true, true, true);
	/** It cannot hit what is clicked on. */
	private static final Weapon SPEAR = new Weapon(0, 1, false, false, true);
	private static final double COW = 10;
	private static final double ZOMBIE = 20;

	@Test
	void aHitBeforeTheFullChargeDoesLess() {
		assertEquals(5, STONE_SWORD.damageAfter(12), 0.001);
		assertEquals(5 * (0.2 + 0.8 * 0.84 * 0.84), STONE_SWORD.damageAfter(10), 0.001);
	}

	@Test
	void mobsThatHitBackAreHitAsSoonAsItCounts() {
		assertEquals(10, STONE_AXE.interval(true));
		assertEquals(25, STONE_AXE.interval(false));
		assertEquals(10, HAND.interval(false));
	}

	@Test
	void countsTheHitsUntilTheMobIsDead() {
		assertEquals(6, STONE_SWORD.hits(ZOMBIE, true, UnaryOperator.identity()));
		assertEquals(2, STONE_SWORD.hits(COW, false, UnaryOperator.identity()));
		assertEquals(11, STONE_SWORD.hits(ZOMBIE, true, damage -> damage / 2));
	}

	@Test
	void theOneThatKillsTheSoonestIsTaken() {
		assertEquals(1, best(ZOMBIE, true, false, HAND, STONE_SWORD, STONE_AXE));
		assertEquals(1, best(COW, false, false, STONE_AXE, STONE_SWORD));
	}

	@Test
	void aSwordIsNotTakenWhenSomethingStandsBesideTheMob() {
		assertEquals(0, best(ZOMBIE, true, true, HAND, STONE_SWORD));
	}

	@Test
	void whatIsToBeRepairedComesLast() {
		assertEquals(1, best(ZOMBIE, true, false, WORN_DIAMOND_SWORD, STONE_SWORD));
	}

	@Test
	void whatHitsNothingIsNotTaken() {
		assertEquals(1, best(ZOMBIE, true, false, SPEAR, HAND));
	}

	@Test
	void ofEqualOnesWhatDoesNotWearOutIsTaken() {
		assertEquals(1, best(ZOMBIE, true, false, new Weapon(1, 4, false, false, true), HAND));
	}

	@Test
	void ofEqualOnesTheOneInHandIsTakenThenTheFirst() {
		List<Weapon> weapons = List.of(HAND, HAND, HAND);
		assertEquals(2, Weapon.best(weapons, 2, ZOMBIE, true, false, UnaryOperator.identity()));
		assertEquals(0, Weapon.best(weapons, 5, ZOMBIE, true, false, UnaryOperator.identity()));
	}

	/** What counts is the time since the last hit, on whichever mob. */
	@Test
	void theChargeOfAHitIsComparedToOneThatComesAsSoonAsItCounts() {
		Charge charge = new Charge(1.6, 4);
		assertEquals(1, charge.after(6));
		assertEquals(STONE_SWORD.damageAfter(4) / STONE_SWORD.damageAfter(10), charge.after(0), 1e-9);
		assertEquals(STONE_SWORD.damageAfter(12) / STONE_SWORD.damageAfter(10), charge.between(12), 1e-9);
	}

	/** The best one while something else is in hand. */
	private static int best(double health, boolean hitsBack, boolean careful, Weapon... weapons) {
		return Weapon.best(List.of(weapons), -1, health, hitsBack, careful, UnaryOperator.identity());
	}
}
