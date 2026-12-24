package wayfarer.core.writing;

import java.util.List;

/**
 * One side of a sign.
 *
 * @param name  {@code front} or {@code back}
 * @param faces the direction it can be read from, such as {@code s}
 * @param plain whether players can change it. Commands can put more than plain words there, such as the name of a block in the language of
 *              each player
 */
public record SignSide(String name, String faces, List<String> lines, boolean plain) {
	boolean isEmpty() {
		return lines.stream().allMatch(String::isBlank);
	}
}
