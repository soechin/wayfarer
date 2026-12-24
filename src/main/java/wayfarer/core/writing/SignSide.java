package wayfarer.core.writing;

import java.util.List;

/**
 * One side of a sign.
 *
 * @param name  {@code front} or {@code back}
 * @param faces the direction it can be read from, such as {@code s}
 */
public record SignSide(String name, String faces, List<String> lines) {
}
