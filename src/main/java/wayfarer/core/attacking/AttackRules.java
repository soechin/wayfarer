package wayfarer.core.attacking;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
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
		/** The ender dragon. Vanilla: it has a box for each part of its body, and only these can be hit ({@code EnderDragon.getSubEntities}). */
		IN_PARTS("has a fight of its own");

		private final String text;

		Spared(String text) {
			this.text = text;
		}
	}

	/** What matters about a mob in a fight. */
	public enum Trait {
		/** It is of the kind that was asked for. The others are there because they are after the player. */
		WANTED,
		/** It can hurt the player. */
		HITS_BACK,
		/** It is after somebody now, as far as the client can tell. */
		ANGRY,
		/** The player has hit it in this fight. */
		STRUCK,
		/** It was hurt so shortly ago that another hit would not count. */
		RECOVERING,
		/** It is not grown up. */
		YOUNG,
		/** The player has found no way to it. */
		CUT_OFF,
		/** The player hits it or goes after it already. */
		HUNTED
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

		/**
		 * Whether to hit it now. Design choice: one that the player has found no way to is left alone also when they come past it, because it
		 * may be in the fence of somebody. Cost: the AI has to go next to it and call again when it means that one.
		 */
		private boolean isInReach() {
			return isFair() && mob.inSight() && !traits.contains(Trait.CUT_OFF);
		}

		/** Whether to wait for it when it is out of reach. An animal that was hit runs away. */
		private boolean comes() {
			return isFair() && traits.contains(Trait.HITS_BACK) && (traits.contains(Trait.ANGRY) || traits.contains(Trait.STRUCK));
		}

		/** Whether the player goes after it. One that hits back is safer to wait for. */
		private boolean isPrey() {
			return isFair() && traits.contains(Trait.WANTED) && !traits.contains(Trait.HITS_BACK) && !traits.contains(Trait.CUT_OFF) && !isTooFar();
		}

		/** Whether it is too far away to set out for it. How long they stay after it then, {@link HuntProgress} says. */
		private boolean isTooFar() {
			return !traits.contains(Trait.HUNTED) && distance() > HuntProgress.FARTHEST;
		}

		/** Whether the player rather goes after that one than hits this one, which is in reach. */
		private boolean isLeftFor(Candidate prey) {
			return !traits.contains(Trait.HITS_BACK) && prey.turn() < turn();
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
	 * @param mob     the index of the mob to hit among the candidates; -1 when none is in reach, or when there is prey
	 * @param prey    the same of one to go after, which was asked for and does not hit back; -1 when there is none or a mob to hit
	 */
	public record Choice(ToolResult refused, int mob, int prey) {
	}

	private static final String TO_ATTACK = "to attack";

	private AttackRules() {
	}

	/**
	 * @param mobs  all of the kind that are around, and the others that are after the player
	 * @param reach how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(String kind, List<Candidate> mobs, double reach) {
		ToolResult refused = refusal(kind, mobs.stream().filter(mob -> mob.traits().contains(Trait.WANTED)).toList(), reach);
		int hit = first(mobs, Candidate::isInReach);
		int prey = first(mobs, Candidate::isPrey);
		boolean goes = prey >= 0 && (hit < 0 || mobs.get(hit).isLeftFor(mobs.get(prey)));
		return goes ? new Choice(refused, -1, prey) : new Choice(refused, hit, -1);
	}

	private static int first(List<Candidate> mobs, Predicate<Candidate> which) {
		return IntStream.range(0, mobs.size()).filter(i -> which.test(mobs.get(i))).boxed()
			.min(Comparator.comparing(mobs::get, Comparator.comparing(Candidate::turn).thenComparing(Candidate::distance))).orElse(-1);
	}

	/** Whether one is after the player, so that the fight goes on after a kill. */
	public static boolean goesOn(List<Candidate> mobs) {
		return mobs.stream().anyMatch(Candidate::comes);
	}

	private static ToolResult refusal(String kind, List<Candidate> wanted, double reach) {
		if (wanted.isEmpty()) return SeenMob.none(kind);
		List<Candidate> fair = wanted.stream().filter(Candidate::isFair).toList();
		if (fair.isEmpty()) return allSpared(kind, wanted);
		if (fair.stream().anyMatch(mob -> mob.isInReach() || mob.comes())) return null;
		Candidate next = fair.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow();
		return next.traits().contains(Trait.HITS_BACK) || !next.isTooFar() ? next.mob().outOfReach(kind, TO_ATTACK, reach)
			: next.mob().tooFar(kind, TO_ATTACK, "attack goes after one that is at most " + HuntProgress.FARTHEST + " blocks away");
	}

	private static ToolResult allSpared(String kind, List<Candidate> mobs) {
		Map<Spared, Long> reasons = mobs.stream()
			.collect(Collectors.groupingBy(Candidate::spared, () -> new EnumMap<>(Spared.class), Collectors.counting()));
		String why = reasons.entrySet().stream().map(entry -> entry.getKey().text + ": " + entry.getValue()).collect(Collectors.joining(", "));
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "attack does not hit the " + kind + " near you (" + why + ")",
			"go on with goto, and call get_surroundings to look for others");
	}
}
