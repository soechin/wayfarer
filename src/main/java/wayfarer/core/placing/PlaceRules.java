package wayfarer.core.placing;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.LinkedHashMap;
import java.util.Map;

/** Where a block must not or cannot be placed. The one place that decides it, before the click and until it is made. */
public final class PlaceRules {
	/**
	 * What the rules need to know about a block and the place for it.
	 *
	 * @param block       id of the block to place, without {@code minecraft:}
	 * @param there       id of a block that is there already and that vanilla does not replace, or null
	 * @param outside     whether the place is above, below or beyond the border of the world
	 * @param fits        whether vanilla would put the block there now
	 * @param jump        when the player's body keeps the block out of the place: the jump to get it out of there, or null
	 * @param lean        when the player sees no side to click on from where they stand: how they would lean out over the edge of
	 *                    the block they stand on to see one, or null
	 * @param hurts       id of the block to place if it would hurt the player, whose body is in the place and does not keep it out, or
	 *                    null
	 * @param mobInside   whether something else that keeps blocks out is, such as a mob; it may go away
	 * @param givesWay    a block below the player that comes down because of the new one, so that nothing holds them any more, as
	 *                    {@code gravel at 1,2,3}, or null
	 * @param fallsOnBody a block that would come down on the player, such as gravel floating beside the place, as
	 *                    {@code gravel at 1,2,3}, or null
	 * @param half        what keeps the other half of the block out, or null
	 */
	public record Place(String block, String there, boolean outside, boolean fits, Jump jump, Lean lean,
		String hurts, boolean mobInside, String givesWay, String fallsOnBody, Half half) {
	}

	/**
	 * The other half of a block that takes two places, when something is there.
	 *
	 * @param pos   where it would come to, as {@code 1,2,3}
	 * @param there id of what is there
	 * @param lies  whether it comes beside the first one, as that of a bed does, and not above it
	 */
	public record Half(String pos, String there, boolean lies) {
	}

	/**
	 * A jump on the spot, during which the block is placed below the player.
	 *
	 * @param over       whether the middle of the player's body is over the place, so that they come down well on the block
	 * @param highEnough whether the player can jump now, and gets above the block
	 * @param ceiling    what the body would get into, as {@code stone at 1,2,3}, or null
	 * @param badFloor   id of the block to place if the player must not come down on it, or null
	 */
	public record Jump(boolean over, boolean highEnough, String ceiling, String badFloor) {
	}

	/**
	 * Leaning out over the edge, which goes on until the block is there.
	 *
	 * @param into      what the body would get into on the way, as {@code stone at 1,2,3}, or null
	 * @param bodyInWay whether the body would then be in the way of the block
	 */
	public record Lean(String into, boolean bodyInWay) {
	}

	private static final String PARTLY_IN = "you are partly in that place";
	/** Vanilla: the head of a bed comes to the side to which the player looks ({@code AbstractBedBlock.getStateForPlacement}). */
	private static final String TURN_THE_BED = "a bed lies the way you look: for one that lies to the north of the place, stand to the south of it; call goto to"
		+ " another side of the place, then call it again";

	private PlaceRules() {
	}

	/**
	 * The answer when a chest would only stay a single one beside another single one, because the player does not see where to click to make one large chest of the two.
	 *
	 * @param beside where that one is, as {@code 1,2,3}
	 */
	public static ToolResult staysSingle(WantedBlock chest, String beside) {
		Map<String, String> single = new LinkedHashMap<>(chest.state());
		single.put("type", "single");
		return ToolResult.error(ErrorCode.CANNOT_REACH, "from where you stand, you do not see the side of the chest at " + beside + " against which this one becomes the other half of a large chest",
			"to place it as a single chest, call place_block with " + new WantedBlock(chest.id(), single).describe(chest.id(), single));
	}

	/** The next step after a {@link #refusal}. A few steps take the player out of a place that they are only partly in, so that it can still be used. */
	public static String hint(Place place) {
		String refusal = refusal(place);
		if (PARTLY_IN.equals(refusal)) return "call goto with the pos= of get_status, which takes you out of it, then call it again";
		if (place.half() == null || !noRoom(place).equals(refusal)) return "pick another place";
		return place.half().lies() ? TURN_THE_BED : "pick a place with room for two blocks above each other";
	}

	private static String noRoom(Place place) {
		return "the other half of " + place.block() + " would come to " + place.half().pos() + ", and " + place.half().there() + " is there";
	}

	/** Why the block cannot go there, or null if it can, at least once a mob in the place is gone. */
	public static String refusal(Place place) {
		if (place.there() != null) return place.there() + " is already there";
		if (place.outside()) return "that is outside the world";
		if (place.jump() != null) {
			String jump = refusal(place.jump());
			if (jump != null) return jump;
		} else if (!place.fits() && !place.mobInside()) {
			if (place.half() != null) return noRoom(place);
			return place.block() + " does not hold there; it may need a certain block below or beside it";
		}
		if (place.hurts() != null) return "you are in that place, and " + place.hurts() + " would hurt you";
		if (place.lean() != null) {
			String lean = refusal(place.lean());
			if (lean != null) return lean;
		}
		if (place.givesWay() != null) return place.givesWay() + " would give way under you";
		if (place.fallsOnBody() != null) return place.fallsOnBody() + " would fall on you";
		return null;
	}

	private static String refusal(Lean lean) {
		String edge = "you would have to lean out over the edge to see where to place it, ";
		if (lean.into() != null) return edge + "and into " + lean.into();
		if (lean.bodyInWay()) return edge + "and be in the way yourself";
		return null;
	}

	private static String refusal(Jump jump) {
		if (!jump.over()) return PARTLY_IN;
		if (!jump.highEnough()) return "you are in that place, and a jump does not get you out of it";
		if (jump.ceiling() != null) return "you are in that place, and would jump into " + jump.ceiling();
		if (jump.badFloor() != null) return "you are in that place, and would come down on " + jump.badFloor();
		return null;
	}
}
