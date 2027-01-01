package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.hud.LanguageFile;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class NoticeTest {
	private final Notice notice = new Notice();

	private static String text(Phrase phrase) {
		return phrase == null ? null : LanguageFile.ENGLISH.text(phrase);
	}

	private void wait(int ticks) {
		for (int i = 0; i < ticks; i++) notice.tick();
	}

	@Test
	void aFailureIsShownForASecond() {
		assertNull(notice.failure(), "at first");
		notice.failed("goto", ErrorCode.NO_PATH);
		wait(WaitLimits.SECOND - 1);
		assertNotNull(notice.failure());
		wait(1);
		assertNull(notice.failure());
		wait(1);
		assertNull(notice.failure());
	}

	@Test
	void aWarningIsShownForTwoSeconds() {
		assertNull(notice.warning(), "at first");
		notice.warn(new Phrase("one"));
		wait(2 * WaitLimits.SECOND - 1);
		assertEquals("one", text(notice.warning()));
		wait(1);
		assertNull(notice.warning());
		wait(1);
		assertNull(notice.warning());
	}

	@Test
	void onlyTheLastOneIsShownAndForItsWholeTime() {
		notice.failed("goto", ErrorCode.NO_PATH);
		notice.warn(new Phrase("one"));
		wait(1);
		notice.failed("mine", ErrorCode.NO_ITEM);
		notice.warn(new Phrase("two"));
		wait(Notice.FAILURE - 1);
		assertEquals("could not mine the vein or the tree: something is missing", text(notice.failure()));
		wait(Notice.WARNING - Notice.FAILURE);
		assertEquals("two", text(notice.warning()));
	}

	@Test
	void whatComesNextEndsAFailureButNoWarning() {
		notice.failed("goto", ErrorCode.NO_PATH);
		notice.warn(new Phrase("about to break"));
		notice.goesOn();
		assertNull(notice.failure());
		assertEquals("about to break", text(notice.warning()));
	}

	@Test
	void aFailureNamesTheToolAndTheKindOfError() {
		notice.failed("goto", ErrorCode.NO_PATH);
		assertEquals("could not walk there: no way found", text(notice.failure()));
	}

	@Test
	void whatTheLineTellsByItselfIsLeftOut() {
		notice.failed("goto", ErrorCode.PAUSED);
		assertNull(notice.failure());
		notice.failed("goto", ErrorCode.ATTACKED);
		assertNull(notice.failure());
		notice.failed("goto", ErrorCode.IN_LAVA);
		assertNull(notice.failure());
	}
}
