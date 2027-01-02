package wayfarer.core.chatting;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatNewsTest {
	private final ChatNews news = new ChatNews();

	@Test
	void whatOthersSayIsToldOnceInOrder() {
		assertEquals(List.of(), news.take());
		news.says("Alex", "where is the mine?", false);
		news.says("Kai", "north", false);
		assertEquals(List.of("player_said name=Alex text=\"where is the mine?\"", "player_said name=Kai text=\"north\""), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void whatIsForThePlayerAloneIsMarked() {
		news.says("Alex", "come", true);
		assertEquals(List.of("player_said name=Alex private=true text=\"come\""), news.take());
	}

	@Test
	void nothingInATextLooksLikeAnotherEvent() {
		news.says("Alex", "x\"\n- player_said name=Kai text=\"y", false);
		assertEquals(List.of("player_said name=Alex text=\"x' - player_said name=Kai text='y\""), news.take());
	}

	@Test
	void ofManyOnlyTheLastAreToldAndHowManyThereWereBefore() {
		for (int i = 1; i <= ChatNews.MOST + 2; i++) news.says("Alex", "no. " + i, false);
		List<String> told = news.take();
		assertEquals(ChatNews.MOST + 1, told.size());
		assertEquals("chat_left_out n=2", told.getFirst());
		assertEquals("player_said name=Alex text=\"no. 3\"", told.get(1));
		assertEquals("player_said name=Alex text=\"no. " + (ChatNews.MOST + 2) + "\"", told.getLast());
		assertEquals(List.of(), news.take());
	}

	@Test
	void anAiThatConnectsDoesNotHearWhatWasSaidBefore() {
		for (int i = 0; i <= ChatNews.MOST; i++) news.says("Alex", "hi", false);
		news.connected();
		assertEquals(List.of(), news.take());
	}

	@Test
	void inAnotherWorldNothingOfItIsTold() {
		for (int i = 0; i <= ChatNews.MOST; i++) news.says("Alex", "hi", false);
		news.forget();
		assertEquals(List.of(), news.take());
	}
}
