package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NoticeTest {
	private final Notice notice = new Notice();

	private String failed(ErrorCode code, String reason) {
		notice.failed("goto", ToolResult.error(code, reason));
		return notice.text();
	}

	@Test
	void itIsShownForFourSeconds() {
		assertNull(notice.text(), "at first");
		notice.tell("one");
		for (int i = 1; i < Notice.SHOWN; i++) notice.tick();
		assertEquals("one", notice.text());
		notice.tick();
		assertNull(notice.text());
		notice.tick();
		assertNull(notice.text());
	}

	@Test
	void onlyTheLastOneIsShownAndForItsWholeTime() {
		notice.tell("one");
		notice.tick();
		notice.tell("two");
		for (int i = 1; i < Notice.SHOWN; i++) notice.tick();
		assertEquals("two", notice.text());
	}

	@Test
	void aFailureNamesTheToolAndTheReasonWithoutTheDetails() {
		assertEquals("goto failed: no way to 1,2,3", failed(ErrorCode.NO_PATH, "no way to 1,2,3; the nearest place is 1,2,2"));
	}

	@Test
	void aLongReasonEndsAfterAWholeWord() {
		String longest = "four ".repeat(Notice.LONGEST / 5 - 1) + "fives";
		assertEquals("goto failed: " + longest, failed(ErrorCode.STUCK, longest), "as long as it may be");
		assertEquals("goto failed: " + longest.replace(" fives", "…"), failed(ErrorCode.STUCK, longest + "s"));
		assertEquals("goto failed: " + "x".repeat(Notice.LONGEST - 1) + "…", failed(ErrorCode.STUCK, "x".repeat(Notice.LONGEST + 1)), "a word that is too long");
	}

	@Test
	void whatTheLineTellsByItselfIsLeftOut() {
		assertNull(failed(ErrorCode.PAUSED, "the player paused the AI"));
		assertNull(failed(ErrorCode.ATTACKED, "a mob attacked you"));
	}
}
