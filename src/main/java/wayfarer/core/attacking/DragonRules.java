package wayfarer.core.attacking;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/** What the ender dragon does to the player, and what to say of the fight with it. */
public final class DragonRules {
	/** Vanilla: what its head and its neck do to whom they touch ({@code EnderDragon.hurt}), before armor. */
	public static final double HEAD = 10;
	/** Vanilla: the same for its wings ({@code EnderDragon.knockBack}). */
	public static final double WING = 5;
	/** Vanilla: what the cloud of its fireball does once a second, whatever the player wears ({@code DragonFireball.onHit}): half of a second instant damage. */
	public static final double BREATH = 6;
	/**
	 * How near to the middle the player waits and rests, and how far from it. Derived: when it lands it flies up to 7 blocks past the middle towards the player (measured),
	 * and its wings hit 10.5 blocks to a side. Vanilla: it looks for players up to 20 blocks away, and flies at one farther away when it finds none ({@code
	 * DragonSittingScanningPhase}). Cost: two seconds until they are at its head.
	 */
	public static final int NEAREST = 17;
	public static final int FARTHEST = 19;
	/** Derived: from the middle to the head it is 6.5 blocks, and the player reaches 3 more and stands in the middle of a block. */
	public static final int REACH = 11;
	/**
	 * How near to the middle the player waits for the way back, and how far from it. Vanilla: the portal is 2 blocks wide on each side and has a rim ({@code
	 * EndPodiumFeature}), and what the dragon leaves flies to a player within 8 blocks ({@code ExperienceOrb}).
	 */
	public static final int BESIDE = 5;
	public static final int STILL_BESIDE = 7;
	/**
	 * How far away the player shoots at it at most. Decided by the user. Measured, without end crystals: within 40 blocks 77 of 100 arrows hit it, and farther away
	 * 61, because it turns while they fly.
	 */
	public static final int FARTHEST_SHOT = 40;

	/**
	 * How the fight is when it stops.
	 *
	 * @param left   how much health the dragon has left
	 * @param health how much the player has left
	 * @param pass   how much a pass of the dragon can cost them
	 * @param most   how much they have when it is full
	 */
	public record Stand(double left, double health, double pass, double most) {
		private String alive() {
			return "the ender_dragon still has " + (int) Math.ceil(left) + " of its health";
		}

		/** The reply when the fight is not over, but a good moment to stop has come. */
		public ToolResult goesOn() {
			return ToolResult.error(ErrorCode.NOT_KILLED, alive() + "; your health is " + (int) health, "call attack again to go on");
		}

		/** The reply when the player has too little health for more. */
		public ToolResult isWeak() {
			return ToolResult.error(ErrorCode.NOT_KILLED, alive() + "; you have stopped with health=" + (int) health + ", because it can take " + (int) Math.ceil(pass)
				+ " at once", pass < most ? rest(pass, most) : rest(pass, most) + ANYWAY);
		}
	}

	private static final String ANYWAY = ". To fight although it may kill you, call attack again with anyway=true";

	private DragonRules() {
	}

	/**
	 * How much health the dragon can cost the player before they get away from it: a blow of the head, and a cloud of its breath for a second. Vanilla: a blow of a
	 * wing right before or after that adds nothing, because only the greatest of them counts for half a second ({@code LivingEntity.hurtServer}).
	 *
	 * @param head what a blow of its head costs them with what they wear
	 */
	public static double pass(double head, double breath) {
		return head + breath;
	}

	/**
	 * Why it is of no use to fight it before all end crystals are gone, or null. Measured in iron armor with an iron sword: without them the player killed it in 30 of 31
	 * fights with 1 to 4 calls each, and with 2, 4 or all 10 of them in none of 8, with up to 14 calls each.
	 *
	 * @param crystals how many heal it
	 */
	public static ToolResult healed(int crystals) {
		if (crystals == 0) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, crystals + " end_crystal on the pillars heal the ender_dragon, so that it gets back what you take from it",
			"with a bow, go to where you see one and call shoot with entity=end_crystal; without a bow, or where no arrow gets to it, call attack with entity=end_crystal; when"
				+ " none is left, call attack again. To fight it all the same, although it may kill you, call attack again with anyway=true");
	}

	/**
	 * Why the player had better not fight it now, or null.
	 *
	 * @param most how much health they have when it is full
	 */
	public static ToolResult refusal(double pass, double health, double most) {
		if (pass < health) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the ender_dragon can take " + (int) Math.ceil(pass) + " health at once from you with what you wear, and you have "
			+ (int) health, rest(pass, most) + (pass < most ? "; better armor helps, too" : "") + ANYWAY);
	}

	/** What to do until they have enough. On hard, even full health can be too little. */
	private static String rest(double pass, double most) {
		String enough = pass < most ? (int) pass + 1 + " or more, then call attack again"
			: (int) most + ". That is still too little with what you wear, so put on better armor with equip, then call attack again";
		return "stay " + NEAREST + " to " + FARTHEST + " blocks away from the middle of the end, call eat until food is 18 or more, call get_status until health is " + enough;
	}

	/** When the player cannot get to where it lands. */
	public static ToolResult noWay(String middle) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "the ender_dragon lands at " + middle + ", and there is no way from here to near that",
			"go within " + FARTHEST + " blocks of it with goto, then call attack again");
	}

	/** When the player does not know of it any more. */
	public static ToolResult lost() {
		return ToolResult.error(ErrorCode.NOT_KILLED, "the ender_dragon is out of sight",
			"it flies in wide circles around the middle of the end: go within " + FARTHEST + " blocks of that with goto, then call attack again. When it is out of sight from"
				+ " there, too, it is dead, and get_surroundings tells where the end_portal is");
	}

	/**
	 * The reply when it is dead.
	 *
	 * @param also   the other kinds that the player has killed, or null
	 * @param with   what they have in hand
	 * @param portal where the way back is, or null when it has not opened yet
	 */
	public static Kv won(String also, String with, float health, String portal) {
		return Kv.of("OK").put("killed", "ender_dragon").put("also", also).put("with", with).put("health", health).put("end_portal", portal)
			.quote("hint", portal == null ? "the end_portal in the middle opens a few seconds after its death: look for it with get_surroundings"
				: "the end_portal takes you back to your spawn: call enter_portal there when you are done here");
	}
}
