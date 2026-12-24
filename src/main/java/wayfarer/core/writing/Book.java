package wayfarer.core.writing;

import java.util.List;

/**
 * What is in a book.
 *
 * @param kind   its id, such as {@code written_book}
 * @param title  null when it is not signed, so that it can still be written in
 * @param author the same
 */
public record Book(String kind, String title, String author, List<String> pages) {
	/** Whether nobody can change it any more. */
	boolean isSigned() {
		return title != null;
	}

	/** Whether it can be written in without losing a text. */
	boolean isBlank() {
		return !isSigned() && pages.stream().allMatch(String::isBlank);
	}
}
