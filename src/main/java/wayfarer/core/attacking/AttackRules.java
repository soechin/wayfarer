package wayfarer.core.attacking;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Which mobs the player attacks, which of them first, and what to say when it is none. */
public final class AttackRules {
	/** Why the player does not attack a mob. */
	public enum Spared {
		/** Villagers, wandering traders, golems and allays. */
		OF_A_VILLAGE("belongs to a village"),
		TAME("tame"),
		NAMED("has a name"),
		ON_A_LEAD("on a lead"),
		/** Vanilla: the ender dragon has a box for each part of its body, and only these can be hit ({@code EnderDragon.getSubEntities}). */
		IN_PARTS("cannot be aimed at as a whole");

		private final String text;

		Spared(String text) {
			this.text = text;
		}
	}

	/** What matters about a mob in a fight. */
	public enum Trait {
		/** It is of the kind that was asked for. The others are there because they are after the player. */
		WANTED,
		/** It can hurt the player in close combat. */
		HITS_BACK,
		/** It is after somebody now, as far as the client can tell. */
		ANGRY,
		/** The player has hit it in this fight. */
		STRUCK,
		/** It was hurt so shortly ago that another hit would not count. */
		RECOVERING,
		/** It is not grown up. */
		YOUNG
	}

	/**
	 * A mob that the player may have to fight.
	 *
	 * @param spared why the player does not attack it, or null
	 */
	public record Candidate(SeenMob mob, Spared spared, Set<Trait> traits) {
		private boolean isFair() {
			return spared == null;
		}

		/** Whether to wait for it when it is out of reach. An animal that was hit runs away. */
		private boolean comes() {
			return isFair() && traits.contains(Trait.HITS_BACK) && (traits.contains(Trait.ANGRY) || traits.contains(Trait.STRUCK));
		}

		/**
		 * Mobs that hit back come first, as long as a hit pushes them away now, so that several are kept off by turns. Of the others, one is
		 * killed after the other. Design choice: young animals after the grown ones, because they drop nothing. Cost: a grown one farther
		 * away is taken.
		 */
		private int turn() {
			if (traits.contains(Trait.HITS_BACK)) return traits.contains(Trait.RECOVERING) ? 4 : 0;
			if (traits.contains(Trait.STRUCK)) return 1;
			return traits.contains(Trait.YOUNG) ? 3 : 2;
		}

		private double distance() {
			return mob.distance();
		}
	}

	/**
	 * What to hit.
	 *
	 * @param refused the reply when none of the kind that was asked for can be hit or is coming, otherwise null
	 * @param mob     the index of the mob among the candidates; -1 when none can be hit now
	 */
	public record Choice(ToolResult refused, int mob) {
	}

	private AttackRules() {
	}

	/**
	 * @param mobs  all of the kind that are around, and the others that are after the player
	 * @param reach how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(String kind, List<Candidate> mobs, double reach) {
		int best = IntStream.range(0, mobs.size()).filter(i -> mobs.get(i).isFair() && mobs.get(i).mob().inSight()).boxed()
			.min(Comparator.comparing(mobs::get, Comparator.comparing(Candidate::turn).thenComparing(Candidate::distance))).orElse(-1);
		return new Choice(refusal(kind, mobs.stream().filter(mob -> mob.traits().contains(Trait.WANTED)).toList(), reach), best);
	}

	/** Whether one is after the player, so that the fight goes on after a kill. */
	public static boolean goesOn(List<Candidate> mobs) {
		return mobs.stream().anyMatch(Candidate::comes);
	}

	private static ToolResult refusal(String kind, List<Candidate> wanted, double reach) {
		if (wanted.isEmpty()) return SeenMob.none(kind, "mobs");
		List<Candidate> fair = wanted.stream().filter(Candidate::isFair).toList();
		if (fair.isEmpty()) return allSpared(kind, wanted);
		if (fair.stream().anyMatch(mob -> mob.mob().inSight() || mob.comes())) return null;
		return fair.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow().mob().outOfReach(kind, "to attack", reach);
	}

	private static ToolResult allSpared(String kind, List<Candidate> mobs) {
		Map<Spared, Long> reasons = mobs.stream()
			.collect(Collectors.groupingBy(Candidate::spared, () -> new EnumMap<>(Spared.class), Collectors.counting()));
		String why = reasons.entrySet().stream().map(entry -> entry.getKey().text + ": " + entry.getValue()).collect(Collectors.joining(", "));
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "attack does not hit the " + kind + " near you (" + why + ")", "look for others farther away");
	}
}
