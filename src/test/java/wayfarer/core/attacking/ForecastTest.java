package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Stride.Fell;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.CHARGED;
import static wayfarer.core.attacking.Fights.FEET;
import static wayfarer.core.attacking.Fights.ZOMBIE;
import static wayfarer.core.attacking.Fights.around;
import static wayfarer.core.attacking.Fights.foe;
import static wayfarer.core.attacking.Fights.me;
import static wayfarer.core.attacking.Fights.noFalls;
import static wayfarer.core.attacking.Fights.path;
import static wayfarer.core.attacking.Fights.zombie;

/** The player is at 0 0 and looks south, and a zombie comes from there that would cost 3 health. */
class ForecastTest {
	private static final Path STANDING = path(0, 20);
	/** It is aimed in 2 ticks, flies for 5, and strays by so little that it hits whoever stands. */
	private static final Shot ARROW = Shot.coming(0, 8, 2, 0, 0.03, 4);

	@Test
	void theFartherAheadTheServerIsTheMoreBlowsLand() {
		List<List<Blow>> courses = new Forecast(STANDING, noFalls(STANDING), around(List.of(at(2.2)), List.of(), List.of(), null, false, 0))
			.courses(Hits.none(List.of(at(2.2))));
		assertEquals(Melee.UNSEEN + 1, courses.size());
		assertTrue(courses.getLast().getFirst().tick() < courses.getFirst().getFirst().tick());
	}

	@Test
	void theBlowsOfAllAreInTheOrderInWhichTheyLand() {
		Blast blast = new Blast(0, 2, _ -> 20);
		Around all = around(List.of(at(1)), List.of(blast), List.of(ARROW), null, false, 0);
		List<Blow> blows = new Forecast(STANDING, noFalls(STANDING), all).courses(Hits.none(all.mobs())).getFirst();
		assertEquals(List.of(1, 2, 2 + 5), blows.stream().filter(blow -> blow.likely() == 1).map(Blow::tick).toList());
	}

	@Test
	void theLossIsWhatItIsOnAverage() {
		assertEquals(3, of(around(List.of(at(1)), List.of(), List.of(), null, false, 0)).loss(), 0.5, "it may strike again too soon");
		double some = of(around(List.of(at(3.9)), List.of(), List.of(), null, false, 0)).loss();
		assertTrue(some > 0 && some < 3, "but was " + some);
		assertEquals(0, new Forecast(STANDING, noFalls(STANDING), around(List.of(at(1)), List.of(), List.of(), null, false, 0)).outlook(0, Hits.none(List.of(at(1))), _ -> 1).loss());
	}

	@Test
	void tellsHowLikelyItKillsThePlayer() {
		assertEquals(0, dies(20, at(1)), 1e-6);
		assertEquals(1, dies(3, at(1)), 1e-9);
		double maybe = dies(3, at(3.9));
		assertTrue(maybe > 0 && maybe < 1, "but was " + maybe);
	}

	/** A fall on the way, which ends in the tenth tick. A mob that they walk into holds them up. */
	@Test
	void aFallOnTheWayCostsWhatItDoesUnlessSomethingHoldsThemUpBefore() {
		Path way = path(0.1, 20);
		Path falls = new Path(way.now(), way.after(), way.higher(), List.of(new Fell(10, 4)));
		assertEquals(4, loss(falls));
		assertEquals(4, loss(falls.heldFrom(21)), "not at all");
		assertEquals(4, loss(falls.heldFrom(11)), "only then");
		assertEquals(0, loss(falls.heldFrom(10)));
	}

	private static double loss(Path path) {
		return new Forecast(path, noFalls(path), around(List.of(), List.of(), List.of(), null, false, 0)).outlook(0, Hits.none(List.of()), _ -> 0).loss();
	}

	@Test
	void toBeThrownOverADropCostsAllOfTheirHealth() {
		Ground edge = new Ground((_, y, z) -> y == 0 && z >= 0 ? Cell.SOLID : Cell.OPEN);
		Around zombie = around(List.of(at(1)), List.of(), List.of(), null, false, 0);
		Forecast thrown = new Forecast(STANDING, new Falls(edge, FEET, STANDING, 20), zombie);
		assertTrue(thrown.outlook(0, Hits.none(zombie.mobs()), _ -> 0).loss() >= 20);
		Around arrow = around(List.of(), List.of(), List.of(ARROW), null, false, 0);
		assertEquals(24, new Forecast(STANDING, new Falls(edge, FEET, STANDING, 20), arrow).outlook(0, Hits.none(List.of()), _ -> 0).loss(), 1e-9);
	}

	@Test
	void whatIsNearEnoughToTheGoalIsAsGood() {
		assertEquals(0, of(around(List.of(), List.of(), List.of(), new Goal(0, 2, 3), false, 0)).far());
		assertEquals(0, of(around(List.of(), List.of(), List.of(), null, false, 0)).far());
	}

	@Test
	void whoLeavesDoesNotCareAboutHits() {
		Outlook leaving = of(around(List.of(at(9)), List.of(), List.of(), new Goal(0, -9, 2), true, 0));
		assertEquals(0, leaving.landing());
		assertEquals(7, leaving.far());
	}

	@Test
	void whoHasWaitedLongEnoughHasToGetOn() {
		assertEquals(0, of(around(List.of(at(2)), List.of(), List.of(), null, false, 0)).late());
		assertEquals(Double.POSITIVE_INFINITY, presses(STANDING, null, Hits.none(List.of(at(2)))).late());
		assertEquals(0, presses(STANDING, null, new Hits(0, new int[] {2}, new boolean[1], 0)).late(), "they hit it");
		assertEquals(Double.POSITIVE_INFINITY, presses(STANDING, new Goal(0, 9, 1), Hits.none(List.of(at(2)))).late());
		assertEquals(4, presses(path(0.2, 20), new Goal(0, 9, 1), Hits.none(List.of(at(2)))).late(), 1e-9, "they go on, and this far is left");
	}

	@Test
	void aHitThatComesTooLateDoesNotGetThemOn() {
		Hits later = new Hits(Hits.NOBODY, new int[] {5 + 2}, new boolean[1], 0);
		assertEquals(0, within(5, STANDING, null, later).late());
		assertEquals(Double.POSITIVE_INFINITY, within(4, STANDING, null, later).late());
	}

	/** It explodes 3 blocks away from a player who stands, and leaves alone one who goes. */
	@Test
	void noHitMakesUpForACreeperThatExplodes() {
		Around both = around(List.of(at(3), at(1)), List.of(new Blast(0, 15, _ -> 0)), List.of(), null, false, 0);
		Hits zombie = Hits.one(both, 1, 0);
		assertEquals(Hits.NEVER, new Forecast(STANDING, noFalls(STANDING), both).outlook(0, zombie, _ -> 1).landing());
		Path away = path(-0.9, 20);
		assertEquals(2, new Forecast(away, noFalls(away), both).outlook(0, zombie, _ -> 1).landing());
	}

	@Test
	void whatIsKilledNeitherExplodesNorStrikes() {
		Melee nearly = zombie(0, 1, 0, 18, foe(1, 3, 0.23, 1, true, 2, Attack.HITS, false));
		Around alone = around(List.of(nearly), List.of(new Blast(0, 15, _ -> 20)), List.of(), null, false, 0);
		Forecast forecast = new Forecast(STANDING, noFalls(STANDING), alone);
		Outlook killed = forecast.outlook(0, Hits.one(alone, 0, 0), _ -> 0);
		assertEquals(0, killed.loss());
		assertEquals(2, killed.landing());
		assertEquals(0, killed.room());
		assertTrue(forecast.outlook(0, Hits.none(alone.mobs()), _ -> 0).loss() > 20);
	}

	@Test
	void theFartherFromACreeperThatSwellsTheBetter() {
		Around creeper = around(List.of(zombie(0, 3, 0, 0, foe(4, 0, 0, 0, true, 2, Attack.EXPLODES, false))), List.of(new Blast(0, 19, _ -> 0)), List.of(), null, false, 0);
		Path away = path(-0.1, 20);
		double going = new Forecast(away, noFalls(away), creeper).outlook(0, Hits.none(creeper.mobs()), _ -> 0).room();
		assertTrue(going > new Forecast(STANDING, noFalls(STANDING), creeper).outlook(0, Hits.none(creeper.mobs()), _ -> 0).room());
	}

	@Test
	void theMobHadBetterStayInTheMiddleOfTheWindow() {
		assertEquals(0, of(around(List.of(at(9)), List.of(), List.of(), null, false, 0)).room());
		assertTrue(of(around(List.of(at(2)), List.of(), List.of(), null, false, 0)).room() < 0);
	}

	private static double dies(double health, Melee mob) {
		return of(new Around(List.of(mob), List.of(), List.of(), null, false, new Me(0, 0, CHARGED, health, Hurt.NOT), Patience.ANY_TIME)).dies();
	}

	private static Outlook presses(Path path, Goal goal, Hits hits) {
		return within(5, path, goal, hits);
	}

	private static Outlook within(int ticks, Path path, Goal goal, Hits hits) {
		return new Forecast(path, noFalls(path), new Around(List.of(at(2)), List.of(), List.of(), goal, false, me(0), ticks)).outlook(0, hits, _ -> 0);
	}

	private static Outlook of(Around around) {
		return new Forecast(STANDING, noFalls(STANDING), around).outlook(0, Hits.none(around.mobs()), _ -> 0);
	}

	private static Melee at(double z) {
		return zombie(0, z, 0, 0, ZOMBIE);
	}
}
