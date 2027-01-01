package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.CHARGED;
import static wayfarer.core.attacking.Fights.ZOMBIE;
import static wayfarer.core.attacking.Fights.foe;
import static wayfarer.core.attacking.Fights.me;
import static wayfarer.core.attacking.Fights.path;
import static wayfarer.core.attacking.Fights.worth;
import static wayfarer.core.attacking.Fights.zombie;

/** The player stands at 0 0 and reaches 3 blocks. */
class HitsTest {
	private static final Path STANDING = path(0, 20);

	@Test
	void hitsAtOnceWhatIsInReach() {
		Hits hits = soon(me(0), at(2.5, 0));
		assertEquals(0, hits.first());
		assertArrayEquals(new int[] {2}, hits.landings());
	}

	@Test
	void waitsUntilItComesOrTheNextHitCounts() {
		assertArrayEquals(new int[] {6 + 2}, soon(me(0), at(2.5, 6)).landings());
		assertTrue(soon(me(0), at(4, 0)).landings()[0] > 2);
		assertEquals(Hits.NOBODY, soon(me(0), at(4, 0)).first());
		assertArrayEquals(new int[] {Hits.NEVER}, soon(me(0), at(9, 0)).landings());
	}

	@Test
	void hitsTheNearestFirstAndTheNextOneInTheNextTick() {
		Hits hits = soon(me(0), at(2.8, 0), at(1.8, 0));
		assertEquals(1, hits.first());
		assertArrayEquals(new int[] {3, 2}, hits.landings());
	}

	@Test
	void waitsForTheAnswerToTheLastHit() {
		assertArrayEquals(new int[] {3}, soon(new Me(0, 1, CHARGED, 20, Hurt.NOT), at(2.5, 0)).landings());
	}

	@Test
	void whatWasSentAlreadyLandsWithoutAnotherHit() {
		Melee sent = new Melee(at(2.5, 0).at(), 0.3, 1.43, _ -> 3, _ -> true, 0, 0, 1, true, 5, ZOMBIE, Melee.Sight.CLEAR);
		Hits hits = soon(me(0), sent);
		assertArrayEquals(new int[] {1}, hits.landings());
		assertFalse(Hits.canHit(sent, sent.walk(STANDING), STANDING, 0));
		assertEquals(0, hits.saved());
		assertEquals(Hits.NEVER, hits.next(List.of(sent)));
		assertEquals(3, new Hits(0, new int[] {1, 3}, new boolean[2], 0).next(List.of(sent, at(2, 0))));
	}

	@Test
	void whatIsBehindSomethingCannotBeHitNow() {
		Melee hidden = new Melee(at(2.5, 0).at(), 0.3, 1.43, _ -> 3, _ -> true, 0, 0, Melee.NOT_SENT, false, 0, ZOMBIE, Melee.Sight.CLEAR);
		assertFalse(Hits.canHit(hidden, hidden.walk(STANDING), STANDING, 0));
		assertTrue(Hits.canHit(hidden, hidden.walk(STANDING), STANDING, 1), "it may come out");
	}

	@Test
	void doesNotForeseeAHitFromWhereABlockIsInBetween() {
		Path ahead = new Path(new At(0, 0), List.of(new At(0.2, 0), new At(0.4, 0), new At(0.6, 0)));
		Melee aroundTheCorner = new Melee(at(2.5, 0).at(), 0.3, 1.43, _ -> 3, _ -> true, 0, 0, Melee.NOT_SENT, false, 0, ZOMBIE, (from, _) -> from.x() > 0.5);
		List<Boolean> hits = IntStream.rangeClosed(0, 3).mapToObj(t -> Hits.canHit(aroundTheCorner, aroundTheCorner.walk(ahead), ahead, t)).toList();
		assertEquals(List.of(false, false, false, true), hits);
	}

	/** One tick after another hit it has hardly any charge: by the vanilla formula 28% of the damage of one after 10 ticks. */
	@Test
	void aHitSavesAsMuchAsItsChargeAllows() {
		Charge now = new Charge(1.6, 10);
		assertEquals(3, soon(new Me(0, 0, now, 20, Hurt.NOT), worth(3, at(2.5, 0))).saved(), 1e-9);
		assertEquals(3 + 3 * now.between(1), soon(new Me(0, 0, now, 20, Hurt.NOT), worth(3, at(2.5, 0)), worth(3, at(2.4, 0))).saved(), 1e-9);
		assertEquals((0.2 + 0.8 * 0.12 * 0.12) / (0.2 + 0.8 * 0.84 * 0.84), now.between(1), 1e-9);
	}

	@Test
	void oneHitAtSomeMomentOrNone() {
		List<Melee> mobs = List.of(worth(3, at(2.5, 0)), at(2.5, 0));
		Hits later = Hits.one(around(me(0), mobs), 0, 4);
		assertEquals(Hits.NOBODY, later.first());
		assertArrayEquals(new int[] {6, Hits.NEVER}, later.landings());
		assertEquals(3 * CHARGED.after(4), later.saved(), 1e-9);
		assertEquals(0, Hits.one(around(me(0), mobs), 0, 0).first());
		assertEquals(Hits.NEVER, Hits.none(mobs).next(mobs));
	}

	/** With one hit left it dies from a full one, but not from one right after a hit on another mob. */
	@Test
	void tellsWhichHitKills() {
		Melee nearly = zombie(0, 2.5, 0, 0, foe(1, 3, 0.23, 0, true, 2, Attack.HITS, false));
		assertEquals(2, soon(me(0), nearly).dead(0));
		assertEquals(Hits.NEVER, soon(me(0), at(2.5, 0)).dead(0));
		assertEquals(Hits.NEVER, soon(me(0), nearly, at(2.4, 0)).dead(0));
		assertEquals(4 + 2, Hits.one(around(me(0), List.of(nearly)), 0, 4).dead(0));
		assertEquals(Hits.NEVER, Hits.one(around(new Me(0, 0, new Charge(1.6, 1), 20, Hurt.NOT), List.of(nearly)), 0, 0).dead(0));
		assertEquals(Hits.NEVER, Hits.none(List.of(nearly)).dead(0));
	}

	private static Hits soon(Me me, Melee... mobs) {
		return Hits.soon(around(me, List.of(mobs)), STANDING, List.of(mobs).stream().map(mob -> mob.walk(STANDING)).toList());
	}

	private static Around around(Me me, List<Melee> mobs) {
		return new Around(mobs, List.of(), List.of(), null, false, me, Patience.ANY_TIME);
	}

	private static Melee at(double z, int recovering) {
		return zombie(0, z, recovering, 0, ZOMBIE);
	}
}
