package wayfarer.core.shooting;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Set;

/** When the player does not shoot at a block or an end crystal, and what to say then. */
public final class ShotRules {
	/** Vanilla: an end crystal explodes with a power of 6 ({@code EndCrystal.hurtServer}), which hurts up to twice as far ({@code ServerExplosion.hurtEntities}). */
	public static final int BLAST = 2 * 6;
	/** Vanilla: an arrow breaks the first ({@code DecoratedPotBlock.onProjectileHit}), and one that burns lights the other ({@code TntBlock.onProjectileHit}). */
	private static final Set<String> NOT_TO_HIT = Set.of("decorated_pot", "tnt");

	private static final String GET_ARROWS = "get some: craft makes 4 arrow of flint, stick and feather";

	/**
	 * An end crystal as the player sees it.
	 *
	 * @param pos    such as {@code 1,2,3}
	 * @param far    how far away the player is from it, in blocks
	 * @param placed whether a player has put it there
	 * @param beside what its explosion would hurt that is not to be hurt, such as {@code villager at 1,2,3}, or null
	 */
	public record Crystal(String pos, double far, boolean placed, String beside) {
		/** Why the player must not let it explode with an arrow, or null. */
		public ToolResult refusal() {
			if (placed || far > BLAST) return spared("shoot");
			return ToolResult.error(ErrorCode.NOT_ALLOWED, name() + " is " + (int) far + " blocks away, and its explosion hurts you up to " + BLAST
				+ " blocks away", "go with goto to a place " + (BLAST + 1) + " blocks or more away from it, then call shoot again");
		}

		/**
		 * The same for one who does it from wherever they are.
		 *
		 * @param tool with which they do it
		 */
		public ToolResult spared(String tool) {
			if (placed) return ToolResult.error(ErrorCode.NOT_ALLOWED, name() + " was put there by a player", "leave it, and go on with something else");
			return beside == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, "the explosion of " + name() + " would hurt " + beside,
				"call " + tool + " again when that is more than " + BLAST + " blocks away from it");
		}

		private String name() {
			return "the end_crystal at " + pos;
		}
	}

	private ShotRules() {
	}

	/** Why the player cannot shoot at all, or null. */
	public static ToolResult unarmed(boolean bow, boolean arrows) {
		if (!bow) {
			return ToolResult.error(ErrorCode.NO_ITEM, "you carry no bow to shoot with; one that is about to break is spared when it is enchanted",
				"get one: craft makes a bow of 3 stick and 3 string");
		}
		return arrows ? null : ToolResult.error(ErrorCode.NO_ITEM, "you carry no arrow", GET_ARROWS);
	}

	/** Why the player must not shoot at a block, or null. */
	public static ToolResult block(String id, String pos) {
		if (!NOT_TO_HIT.contains(id)) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "an arrow can break or light the " + id + " at " + pos, "shoot at something else; to take that away, call break_block");
	}

	public static ToolResult noCrystal() {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no end_crystal within " + (int) Aim.FARTHEST + " blocks of you",
			"they are on top of the obsidian pillars around the middle of the end; when you are there, all of them may be gone");
	}

	/** When it is gone before the first arrow has been shot. */
	public static ToolResult gone(String target) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, "the " + target + " is gone", "call get_surroundings to see what is there now");
	}

	/**
	 * Why no arrow gets there from here.
	 *
	 * @param target   such as {@code end_crystal at 1,2,3}
	 * @param obstacle what an arrow meets first, written the same way, or null when the target is too far away
	 */
	public static ToolResult outOfReach(String target, String obstacle) {
		if (obstacle == null) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, "the " + target + " is too far away; an arrow gets " + (int) Aim.FARTHEST + " blocks far",
				"go closer with goto, then call shoot again");
		}
		return ToolResult.error(ErrorCode.CANNOT_REACH, obstacle + " is in the way of an arrow to the " + target,
			"go with goto to where nothing is between you and it, then call shoot again" + (obstacle.startsWith("iron_bars ")
				? "; when iron_bars are all around it, call attack with entity=end_crystal, which breaks those in its way" : ""));
	}

	/**
	 * The reply when none of the arrows has hit.
	 *
	 * @param shots  how many were shot
	 * @param arrows how many the player still has
	 */
	public static ToolResult missed(String target, int shots, int arrows) {
		String missed = shots == 1 ? "the arrow has missed the " + target : "none of " + shots + " arrows has hit the " + target;
		return ToolResult.error(ErrorCode.NOT_HIT, missed + "; you have " + arrows + " left", arrows == 0 ? GET_ARROWS
			: "call shoot again, with count= how many arrows to shoot at most; from nearer, fewer miss");
	}

	/**
	 * The reply when one has hit.
	 *
	 * @param now    what the block is now, or null for an entity
	 * @param left   how many others of its kind are still there, or null for a block
	 * @param shots  how many arrows it took
	 * @param arrows how many the player still has
	 */
	public static Kv hit(String target, String pos, String now, Integer left, int shots, int arrows) {
		return Kv.of("OK").put("hit", target).put("pos", pos).put("now", now).put("left", left).put("shots", shots).put("arrows", arrows);
	}
}
