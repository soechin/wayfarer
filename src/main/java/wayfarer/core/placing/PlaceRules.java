package wayfarer.core.placing;

/** Where a block must not or cannot be placed. The one place that decides it, before the click and until it is made. */
public final class PlaceRules {
	/**
	 * What the rules need to know about a block and the place for it.
	 *
	 * @param block       id of the block to place, without {@code minecraft:}
	 * @param there       id of a block that is there already and that vanilla does not replace, or null
	 * @param outside     whether the place is above, below or beyond the border of the world
	 * @param fits        whether vanilla would put the block there now
	 * @param bodyInside  whether some part of the player's body is in the place
	 * @param mobInside   whether something else that keeps blocks out is, such as a mob; it may go away
	 * @param fallsOnBody a block that would come down on the player, such as gravel floating beside the place, as
	 *                    {@code gravel at 1,2,3}, or null
	 */
	public record Place(String block, String there, boolean outside, boolean fits, boolean bodyInside, boolean mobInside,
		String fallsOnBody) {
	}

	private PlaceRules() {
	}

	/** Why the block cannot go there, or null if it can, at least once a mob in the place is gone. */
	public static String refusal(Place place) {
		if (place.there() != null) return place.there() + " is already there";
		if (place.outside()) return "that is outside the world";
		if (!place.fits() && place.bodyInside()) return "you are standing in that place";
		if (!place.fits() && !place.mobInside()) {
			return place.block() + " does not hold there; it may need a certain block below or beside it";
		}
		if (place.fallsOnBody() != null) return place.fallsOnBody() + " would fall on you";
		return null;
	}
}
