package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.LanguageFile;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NoticeTest {
	private final Notice notice = new Notice();

	private String text() {
		return notice.text() == null ? null : LanguageFile.ENGLISH.text(notice.text());
	}

	@Test
	void itIsShownForFourSeconds() {
		assertNull(text(), "at first");
		notice.tell(new Phrase("one"));
		for (int i = 1; i < Notice.SHOWN; i++) notice.tick();
		assertEquals("one", text());
		notice.tick();
		assertNull(text());
		notice.tick();
		assertNull(text());
	}

	@Test
	void onlyTheLastOneIsShownAndForItsWholeTime() {
		notice.tell(new Phrase("one"));
		notice.tick();
		notice.tell(new Phrase("two"));
		for (int i = 1; i < Notice.SHOWN; i++) notice.tick();
		assertEquals("two", text());
	}

	@Test
	void aFailureNamesTheToolAndTheKindOfError() {
		notice.failed("goto", ErrorCode.NO_PATH);
		assertEquals("could not walk there: no way found", text());
	}

	@Test
	void whatTheLineTellsByItselfIsLeftOut() {
		notice.failed("goto", ErrorCode.PAUSED);
		assertNull(text());
		notice.failed("goto", ErrorCode.ATTACKED);
		assertNull(text());
		notice.failed("goto", ErrorCode.IN_LAVA);
		assertNull(text());
	}
}
