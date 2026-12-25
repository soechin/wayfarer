package wayfarer.core.items;

/** What the AI is told when the inventory of the player has no room for something. */
public final class Room {
	/** The next step then, for the hint of the error. */
	public static final String MAKE = "make room with drop, then call it again";
	/** The next step when something fell on the ground because of that, for the hint of the error. */
	public static final String PICK_UP = "make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up";

	private Room() {
	}
}
