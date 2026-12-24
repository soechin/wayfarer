package wayfarer.core.writing;

import java.util.List;

/**
 * A sign as the player has it before them.
 *
 * @param kind   its id, such as {@code oak_sign}
 * @param pos    such as {@code 1,2,3}
 * @param waxed  whether nobody can write on it any more
 * @param facing the name of the side that the player would write on from where they stand
 * @param sides  those that can be seen: only the front of one that is flat on a wall
 */
public record SignView(String kind, String pos, boolean waxed, String facing, List<SignSide> sides) {
	/** What stands on the side with this name, which there must be. */
	public List<String> lines(String name) {
		return side(name).lines();
	}

	/** The side with this name, or null. */
	SignSide side(String name) {
		return sides.stream().filter(side -> side.name().equals(name)).findFirst().orElse(null);
	}
}
