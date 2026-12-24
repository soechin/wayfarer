package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FightNewsTest {
	private static final String KILLED = "attacked by=zombie killed=zombie with=none health=20";

	private final FightNews news = new FightNews();

	@Test
	void withoutAnAttackNothingIsToldOrRefused() {
		assertNull(news.fighting());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void duringAFightNoActionStarts() {
		news.begin("zombie,spider");
		assertEquals("zombie,spider", news.fighting());
		assertEquals("ERR ATTACKED | you are fighting off zombie,spider | hint=call get_status until the fight is over, then look around and go on",
			news.refusal().text());
	}

	@Test
	void aFightThatGoesOnIsToldEachTime() {
		news.begin("zombie");
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
	}

	@Test
	void afterAFightNoActionStartsUntilTheAiHasBeenTold() {
		news.begin("zombie");
		news.take();
		news.over(KILLED);
		assertNull(news.fighting());
		assertEquals("ERR ATTACKED | you have been attacked by zombie | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of(KILLED), news.take());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void aSecondFightIsToldWithTheFirst() {
		news.begin("zombie");
		news.over(KILLED);
		news.begin("spider");
		assertEquals(List.of(KILLED, "attacked by=spider fighting=true"), news.take());
	}

	@Test
	void whatIsNotFoughtDoesNotKeepTheAiFromGoingOn() {
		news.tell("attacked by=hoglin fought=false cost=33");
		assertNull(news.refusal());
		assertEquals(List.of("attacked by=hoglin fought=false cost=33"), news.take());
	}

	@Test
	void anotherWorldBeginsAnew() {
		news.begin("zombie");
		news.over(KILLED);
		news.begin("spider");
		news.forget();
		assertNull(news.fighting());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}
}
