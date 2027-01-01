package wayfarer.core.sailing;

import wayfarer.core.others.Matter;
import wayfarer.core.result.Kv;

/** What the AI is told when a call to sail has gone well. */
public final class SailReport {
	private static final String WALK_ON = "call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again";
	private static final String SAIL_ON = "call sail again with the same target to go on from there";
	/** Why the player leaves their own boat on the water, see {@link Shore#picksUp(double, int)}. */
	public static final String TOO_HIGH = "this bank is too high to pick it up from; it stays on the water until you call sail again";

	private SailReport() {
	}

	/**
	 * For one who has got out.
	 *
	 * @param pos  where they are now
	 * @param left about how many steps it still is from there to the target
	 * @param boat the boat that they have left there, such as {@code oak_boat at 1,2,3}, or null
	 * @param why  why they have not taken it along, or null
	 */
	public static String ashore(String pos, int left, String boat, String why) {
		return Kv.of("OK").put("pos", pos).put("left", left == 0 ? null : left).quote("left_boat", boat).quote("why", why).quote("hint", left == 0 ? null : WALK_ON).toString();
	}

	/**
	 * For one who still sits in the boat.
	 *
	 * @param left about how many blocks it still is from there to the target, or 0 when the target is on the water and they are there
	 * @param boat its kind, such as {@code oak_boat}
	 */
	public static String afloat(String pos, int left, String boat) {
		return line(pos, left, boat, null, left == 0 ? null : SAIL_ON);
	}

	/**
	 * For one who has ended the trip on the way, because something has happened that the AI decides about first.
	 *
	 * @param left about how many blocks it still is from there to the target
	 * @param boat the kind of the boat in which they sit, or null for one who is not in it yet
	 */
	public static String stopped(String pos, int left, String boat) {
		return line(pos, left, boat, Matter.STOPPED, Matter.first(SAIL_ON));
	}

	private static String line(String pos, int left, String boat, String stopped, String hint) {
		return Kv.of("OK").put("pos", pos).put("left", left == 0 ? null : left).put("riding", boat).put("stopped", stopped).quote("hint", hint).toString();
	}

	/**
	 * Why the player leaves a boat where it is, or null when they take it along.
	 *
	 * @param shared  whether somebody else sits in it
	 * @param foreign whether it has a chest and the player did not put the boat there themselves
	 * @param fits    whether the inventory has room for it
	 */
	public static String whyLeft(boolean shared, boolean foreign, boolean fits) {
		if (shared) return "somebody else sits in it";
		if (foreign) return "there may be something in its chest";
		return fits ? null : "there is no room for it in the inventory";
	}
}
