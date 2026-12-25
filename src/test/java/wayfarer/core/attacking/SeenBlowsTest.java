package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeenBlowsTest {
	private static final int REST = 18;

	private final SeenBlows<String> blows = new SeenBlows<>();

	@Test
	void aMobStrikesWhenItBeginsToSwingAnArm() {
		blows.watch(Set.of("zombie"), Set.of(), 100);
		blows.watch(Set.of("zombie"), Set.of(), 101);
		assertEquals(REST - 1, blows.quiet("zombie", REST, 101), "the same blow");
		blows.watch(Set.of(), Set.of(), 106);
		blows.watch(Set.of("zombie"), Set.of(), 120);
		assertEquals(REST, blows.quiet("zombie", REST, 120), "the next one");
	}

	/** Vanilla: a polar bear stands up before its blow, and swings no arm. */
	@Test
	void aMobOnItsHindLegsStrikesWhenItComesDown() {
		blows.watch(Set.of(), Set.of("polar_bear"), 100);
		blows.watch(Set.of(), Set.of("polar_bear"), 101);
		assertEquals(0, blows.quiet("polar_bear", REST, 101), "still standing");
		blows.watch(Set.of(), Set.of(), 109);
		assertEquals(REST, blows.quiet("polar_bear", REST, 109));
	}

	@Test
	void whatHasRestedOrWasNotSeenMayStrikeAtAnyTime() {
		blows.watch(Set.of("zombie"), Set.of(), 100);
		assertEquals(0, blows.quiet("zombie", REST, 100 + REST + 5));
		assertEquals(0, blows.quiet("husk", REST, 100));
	}
}
