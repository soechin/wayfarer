package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.Sweep.Reach;
import wayfarer.core.nav.Way.Spot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SweepTest {
	/** Its head, its neck and its wings as they were in the charge of a real dragon, see {@link DragonFlightTest}, when it looked to 172 degrees. */
	private static final List<Reach> PARTS = List.of(new Reach(-2.98, 5.77, 1.5, -1.06, 1.94), new Reach(-2.52, 4.88, 2.5, -1, 4), new Reach(-4.46, 0.62, 6, -2, 4),
		new Reach(4.46, -0.61, 6, -2, 4));
	private static final Spot PLAYER = new Spot(30.5, 61, 20.48);
	private static final DragonFlight SEEN = DragonFlight.seen(new Spot(-13.759, 62.991, 2.213), -0.501, -0.06, 0.434, 172.2, -6.1);
	private static final Sweep CHARGE = Sweep.charging(PARTS, 172.2, SEEN, PLAYER, 0);
	/** A single part of 2 blocks that flies east, a block in a tick, 10 blocks west of the player. */
	private static final List<Reach> SMALL = List.of(new Reach(0, 0, 1, -1, 1));
	private static final Spot HERE = new Spot(0, 70, 0);

	/** The real one touched whoever stood there 60 ticks later. */
	@Test
	void aChargeTouchesWhoeverStays() {
		int touched = CHARGE.touches(PLAYER, List.of(), true);
		assertEquals(60, touched, 2);
	}

	@Test
	void whoeverRunsFarEnoughToTheSideInTimeIsNotTouched() {
		Spot far = new Spot(PLAYER.x(), PLAYER.y(), PLAYER.z() - 14);
		assertEquals(Sweep.NEVER, CHARGE.touches(PLAYER, List.of(far), true));
		assertTrue(CHARGE.touches(PLAYER, List.of(new Spot(PLAYER.x(), PLAYER.y(), PLAYER.z() - 5)), true) < Sweep.NEVER, "not far enough");
		assertEquals(Sweep.NEVER, CHARGE.touches(far, List.of(), true), "who stands there already");
		Sweep late = Sweep.charging(PARTS, 172.2, SEEN, PLAYER, 50);
		assertTrue(late.touches(PLAYER, List.of(far), true) < Sweep.NEVER, "only 10 ticks before");
	}

	/** It does not stop where the player was, but flies on for a while. */
	@Test
	void aChargeGoesOnBehindThePlayer() {
		Spot behind = new Spot(PLAYER.x() + 8, PLAYER.y(), PLAYER.z());
		assertTrue(CHARGE.touches(behind, List.of(), false) < Sweep.NEVER);
	}

	/** One that keeps away, for which nobody can tell when the charge ends, is looked at only for a while. */
	@Test
	void aChargeThatNeverGetsThereEndsToo() {
		Sweep away = Sweep.charging(SMALL, 0, DragonFlight.seen(HERE, 0, 0, 0, 0, 0), new Spot(0, 70, -5000), 0);
		assertEquals(Sweep.NEVER, away.touches(new Spot(0, 70, -4990), List.of(), false));
	}

	@Test
	void oneThatFliesOnTouchesWhatIsInItsWay() {
		Sweep soon = Sweep.straightOn(SMALL, new Spot(-10, 70, 0), 1, 0, 0, 2, 8);
		// 1 of the part, 0.3 of the body and 1 more: from 7.7 blocks on, of which 2 are flown by then.
		assertEquals(6, soon.touches(HERE, List.of(), false));
		assertEquals(Sweep.NEVER, Sweep.straightOn(SMALL, new Spot(-10, 70, 0), 1, 0, 0, 2, 5).touches(HERE, List.of(), false), "no farther than it is looked at");
		assertEquals(Sweep.NEVER, soon.touches(new Spot(0, 70, 2.4), List.of(), false), "beside it");
		assertEquals(Sweep.NEVER, soon.touches(new Spot(0, 72.1, 0), List.of(), false), "above it");
		assertEquals(Sweep.NEVER, soon.touches(new Spot(0, 66.1, 0), List.of(), false), "below it");
	}

	/** Whoever need not hurry waits also when it should be past by then, because it can be slower. */
	@Test
	void whereItIsOrWillBeItIsNotAway() {
		Sweep soon = Sweep.straightOn(SMALL, new Spot(-10, 70, 0), 1, 0, 0, 2, 8);
		Spot behind = new Spot(-10, 70, 0);
		assertEquals(Sweep.NEVER, soon.touches(behind, List.of(), false));
		assertFalse(soon.isAwayFrom(List.of(behind)), "where it is now");
		assertFalse(soon.isAwayFrom(List.of(new Spot(0, 70, 5), HERE)), "one of two places");
		assertTrue(soon.isAwayFrom(List.of(new Spot(0, 70, 5), new Spot(-13, 70, 0))));
		assertTrue(CHARGE.isAwayFrom(List.of(new Spot(PLAYER.x(), PLAYER.y(), PLAYER.z() - 14))));
	}

	/** Each part that touches them counts in each tick, as it wears off the shield. */
	@Test
	void hitsTheLessTheFartherFromItsMiddle() {
		List<Reach> two = List.of(new Reach(0, 0, 1, -1, 1), new Reach(0, 3, 1, -1, 1));
		Sweep past = Sweep.straightOn(two, new Spot(-30, 70, 0), 1, 0, 0, 2, 40);
		// From 2.3 blocks before it to 2.3 behind it, which are 5 ticks.
		assertEquals(5, past.hits(HERE, List.of(), false, true), "one part");
		Spot between = new Spot(0, 70, 1.5);
		assertEquals(10, past.hits(between, List.of(), false, true), "both parts");
		assertEquals(0, past.hits(new Spot(0, 70, 5.4), List.of(), false, true), "beside it");
		assertEquals(0, past.hits(between, List.of(new Spot(0, 70, 5.4)), true, true), "who is beside it by then");
	}

	/** Whoever wants to get to the other side of a charge that comes too soon for that stops in the middle of it, and rather goes back a little. */
	@Test
	void whoeverRaisesTheShieldStopsOnTheWay() {
		Sweep past = Sweep.straightOn(SMALL, new Spot(-20, 70, 0), 1, 0, 0, 2, 40);
		Spot beside = new Spot(0, 70, 2);
		Spot other = new Spot(0, 70, -2.4);
		assertEquals(0, past.hits(other, List.of(), true, true), "who is there already");
		assertEquals(5, past.hits(beside, List.of(other), true, true), "they stop before they are there");
		assertEquals(0, past.hits(beside, List.of(new Spot(0, 70, 2.4)), true, true));
		assertTrue(past.hits(beside, List.of(other), true, false) < 5, "who runs on without a shield gets through the middle of it");
	}

	/** Around a corner they are touched where they stand when it comes, not where they want to go. */
	@Test
	void goesAlongTheWayAtTheirSpeed() {
		// It stays where it is, 6 blocks east.
		Sweep stands = Sweep.straightOn(SMALL, new Spot(6, 70, 0), 0, 0, 0, 0, 60);
		List<Spot> way = List.of(HERE, new Spot(10, 70, 0));
		// 3.7 blocks at 0.216 in a tick are 17.1, and 1.2 more to begin with.
		assertEquals(19, stands.touches(HERE, way, false));
		assertEquals(15, stands.touches(HERE, way, true));
		assertEquals(Sweep.NEVER, stands.touches(HERE, List.of(new Spot(0, 70, 5), new Spot(5, 70, 5)), false));
	}
}
