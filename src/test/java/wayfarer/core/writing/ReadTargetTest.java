package wayfarer.core.writing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadTargetTest {
	@Test
	void aWholePositionIsAPlaceAndNoneIsABook() {
		ReadTarget place = new ReadTarget(1, 2, 3, null, null);
		assertTrue(place.isPlace());
		assertNull(place.refusal());
		ReadTarget book = new ReadTarget(null, null, null, 2, null);
		assertFalse(book.isPlace());
		assertNull(book.refusal());
	}

	@Test
	void aPartOfAPositionIsRefused() {
		String reply = "ERR INVALID_ARGUMENT | a position needs x, y and z | hint=give all three for a sign or a lectern, or none of them for a book that you carry";
		assertEquals(reply, new ReadTarget(null, 2, 3, null, null).refusal().text());
		assertEquals(reply, new ReadTarget(1, null, 3, null, null).refusal().text());
		assertEquals(reply, new ReadTarget(1, 2, null, null, null).refusal().text());
	}

	@Test
	void aBookIsOnlyChosenAmongThoseCarried() {
		assertEquals("ERR INVALID_ARGUMENT | book is for one that you carry, and not for a position | hint=leave one of them out",
			new ReadTarget(1, 2, 3, 1, null).refusal().text());
	}

	@Test
	void pagesBeginWithOne() {
		assertEquals(1, new ReadTarget(null, null, null, null, null).from());
		assertEquals(3, new ReadTarget(null, null, null, null, 3).from());
		assertNull(new ReadTarget(null, null, null, null, 1).refusal());
		assertEquals("ERR INVALID_ARGUMENT | page must be at least 1", new ReadTarget(null, null, null, null, 0).refusal().text());
	}
}
