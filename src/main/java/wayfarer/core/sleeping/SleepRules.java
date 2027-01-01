package wayfarer.core.sleeping;

import wayfarer.core.going.Approach;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.function.Supplier;

/** What a click on a bed brings, and what the replies say about it. Whether the player can sleep is up to the server. */
public final class SleepRules {
	/**
	 * Vanilla: how far from the head of the bed a monster keeps the player from sleeping, to each side (literal in
	 * {@code ServerPlayer.startSleepInBed}).
	 */
	public static final int MONSTERS_ASIDE = 8;
	/** Vanilla: the same, but up or down. */
	public static final int MONSTERS_ABOVE = 5;

	/**
	 * Vanilla: how far from the player's feet one half of the bed is at most for them to lie down, to each side, measured to the middle of its bottom (literal in
	 * {@code ServerPlayer.isReachableBedBlock}).
	 */
	public static final int LIES_DOWN_ASIDE = 3;
	/** Vanilla: the same, but up or down. */
	private static final int LIES_DOWN_ABOVE = 2;
	/** How far away another bed is looked for when somebody sleeps in this one, in blocks: as far as one call walks to it. */
	public static final int OTHER_BEDS = Approach.MOST_BLOCKS;

	/** What the server says to a click on a bed when the player cannot sleep, or not through the night. */
	public enum Refusal {
		TOO_FAR,
		/** There is no room above the bed. */
		COVERED,
		/** Somebody else sleeps in it. */
		OCCUPIED,
		/** It is not dark. The bed has become the spawn all the same, if it is of that kind. */
		DAY,
		/** Monsters are near. The bed has become the spawn all the same, if it is of that kind. */
		MONSTERS,
		/** The world does not let anybody sleep through the night. The player lies down all the same. */
		NIGHT_STAYS
	}

	/**
	 * The bed that was clicked on.
	 *
	 * @param name      such as {@code red_bed at 1,2,3}
	 * @param cover     the block that leaves no room above it, such as {@code stone at 1,3,3}, or null
	 * @param setsSpawn whether the player comes back to life at it after a click on it, even if they cannot sleep
	 * @param breaks    whether it is gone once somebody has slept in it, as a straw bed is
	 * @param monsters  the monsters that are near, one line per kind
	 */
	public record Bed(String name, String cover, boolean setsSpawn, boolean breaks, List<String> monsters) {
		/** What a click has changed, even if the player did not lie down. */
		private String spawn() {
			return spawn("is");
		}

		/** What has changed once the player lay in it, even if they did not sleep through the night. */
		private String left() {
			return left("is");
		}

		private String spawn(String is) {
			return setsSpawn ? "; the bed " + is + " your spawn now" : "";
		}

		private String left(String is) {
			return spawn(is) + (breaks ? "; the bed " + is + " gone" : "");
		}
	}

	private SleepRules() {
	}

	/** Whether the player can lie down in a bed with its bottom so far from their feet in each direction; near one half of it is enough. */
	public static boolean isBeside(double x, double y, double z) {
		return Math.abs(x) <= LIES_DOWN_ASIDE && Math.abs(y) <= LIES_DOWN_ABOVE && Math.abs(z) <= LIES_DOWN_ASIDE;
	}

	/**
	 * The answer where nobody can sleep, and a click destroys the bed. Vanilla ({@code StrawBedBlock.destroyOnUse}): one of straw does not explode.
	 *
	 * @param straw     whether it is a straw bed
	 * @param dimension id of the dimension
	 * @param known     whether it is known to be like that there, and not only possible
	 */
	public static ToolResult destroyed(boolean straw, String dimension, boolean known) {
		String does = straw ? "a straw_bed breaks" : "a bed explodes";
		String mayDo = straw ? "a straw_bed may break" : "a bed may explode";
		return ToolResult.error(ErrorCode.NOT_ALLOWED, (known ? does : mayDo) + " when you use it in " + dimension, "sleep in the overworld");
	}

	/**
	 * The answer when the server has refused, or {@link Refusal#NIGHT_STAYS} and the player got up again.
	 *
	 * @param free looks for the nearest other bed up to {@link #OTHER_BEDS} blocks away in which the player has room, such as {@code blue_bed at 4,5,6}, or null
	 *             when there is none; only asked when somebody sleeps in this one
	 */
	public static ToolResult refused(Refusal refusal, Bed bed, Supplier<String> free) {
		return switch (refusal) {
			case TOO_FAR -> ToolResult.error(ErrorCode.CANNOT_REACH, "you are too far away to lie down in " + bed.name, "go beside the bed with goto");
			case COVERED -> notAllowed((bed.cover == null ? "a block" : bed.cover) + " leaves no room above " + bed.name,
				"break that block first, or use another bed");
			case OCCUPIED -> occupied(bed, free.get());
			case DAY -> bed.setsSpawn ? ToolResult.ok(slept(false, bed))
				: notAllowed("you can sleep only at night or in a thunderstorm, and " + bed.name + " does not become your spawn",
					"go on, and sleep when time in get_surroundings is dusk or night");
			case MONSTERS -> bed.monsters.isEmpty() ? notAllowed("a monster was near " + bed.name + ", but is gone" + bed.spawn(), "call sleep again")
				: notAllowed("you cannot sleep while monsters are near " + bed.name + ": " + String.join("; ", bed.monsters) + bed.spawn(),
					"attack them, then call sleep again; when that fails too, sleep in a bed that is farther than " + MONSTERS_ASIDE
						+ " blocks away from them");
			case NIGHT_STAYS -> nightStays(bed);
		};
	}

	private static ToolResult occupied(Bed bed, String free) {
		String reason = "somebody sleeps in " + bed.name;
		return free == null
			? notAllowed(reason + ", and no other bed within " + OTHER_BEDS + " blocks of you is free", "place one with place_block and call sleep with it, or go on without sleeping")
			: notAllowed(reason, "call sleep with the nearest free bed, " + free);
	}

	private static ToolResult nightStays(Bed bed) {
		return notAllowed("nobody can sleep through the night in this world" + bed.left(), "go on without sleeping");
	}

	private static ToolResult notAllowed(String reason, String hint) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, reason, hint);
	}

	/**
	 * How many players sleep, as the server has told it last.
	 *
	 * @param needed with how many the night passes
	 */
	public record Sleepers(int sleeping, int needed) {
		public boolean areTooFew() {
			return sleeping < needed;
		}
	}

	/**
	 * The answer when the player got up because the night did not pass.
	 *
	 * @param last how many slept until then, with the player themselves, or null when the server has not told
	 */
	public static ToolResult stillNight(Bed bed, Sleepers last) {
		String count = last == null || !last.areTooFew() ? "" : ": " + last.sleeping + (last.sleeping == 1 ? " player" : " players") + " slept, and it takes " + last.needed;
		return ToolResult.error(ErrorCode.NOT_SLEPT, "you lay in " + bed.name + ", but the night does not pass while others are awake" + count + bed.left(),
			"go on without sleeping, or call sleep again when they go to bed");
	}

	/**
	 * The answer when the player is awake again.
	 *
	 * @param morning whether a new day has begun
	 * @param stopped whether it is the same time as when they lay down. Vanilla ({@code ServerLevel.tick}): where time stands still, those who
	 *                sleep get up as if the night were over, but it is not.
	 */
	public static ToolResult awake(Bed bed, boolean morning, boolean stopped) {
		if (stopped) return nightStays(bed);
		return morning ? ToolResult.ok(slept(true, bed)) : ToolResult.error(ErrorCode.NOT_SLEPT, "you woke up in " + bed.name
			+ " before the night was over, such as because something hurt you or the user got up" + bed.left());
	}

	/**
	 * What to add to the error when something else ends it, such as an attack.
	 *
	 * @param clicked whether the server has been told of the click on the bed, which it may have carried out or not
	 * @param lain    whether the player has lain in it
	 */
	public static String soFar(Bed bed, boolean clicked, boolean lain) {
		if (lain) return bed.left();
		return clicked ? bed.left("may be") : "";
	}

	private static Kv slept(boolean slept, Bed bed) {
		return Kv.of("OK").put("slept", slept).put("spawn", bed.setsSpawn ? "set" : "unchanged").put("bed", slept && bed.breaks ? "gone" : null);
	}
}
