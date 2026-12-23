package wayfarer.core.using;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Which of several animals of a kind an item is used on, and what to say when it is none of them. */
public final class AnimalRules {
	/** Why an item is not used on an animal now. */
	public enum Unfit {
		YOUNG("too young", null),
		SHEARED("sheared already", "the wool comes back when a sheep eats grass"),
		ON_A_LEAD("on a lead", "a click would only take the lead off"),
		/** Only armadillos do that. Vanilla: undead mobs scare them, and players who sprint or ride ({@code Armadillo.isScaredBy}). */
		ROLLED_UP("rolled up", "it unrolls some seconds after no undead mob and no sprinting or riding player is near"),
		/** Vanilla: 600 game ticks after it was fed, or 6000 after it had young ({@code Animal.setInLove} and {@code finalizeSpawnChildFromBreeding}). */
		NOT_HUNGRY("not hungry", "an animal eats again within 5 minutes after it was fed or had young"),
		UNMOVED("no reaction", "the server may not allow it here");

		private final String text;
		/** What helps to know about it, or null. */
		private final String note;

		Unfit(String text, String note) {
			this.text = text;
			this.note = note;
		}
	}

	/**
	 * An animal of the kind that was asked for.
	 *
	 * @param pos      the position of its feet, such as {@code 1,2,3}
	 * @param distance how far it is from the player's eyes, in blocks
	 * @param young    whether it is not grown up
	 * @param unfit    why the item is not used on it now, or null
	 * @param inSight  whether the player can click on it from here
	 * @param blocker  what is in front of it when it is near enough, such as {@code oak_fence at 1,2,3}; otherwise null
	 */
	public record Candidate(String pos, double distance, boolean young, Unfit unfit, boolean inSight, String blocker) {
		/** Design choice: a young one that is fed only grows faster, and nothing is bred. Cost: a grown one is taken even if it does not eat now. */
		private static final Comparator<Candidate> GROWN_THEN_NEAR = Comparator.comparing(Candidate::young).thenComparing(Candidate::distance);
	}

	/**
	 * What to click on.
	 *
	 * @param refused the reply when it is no animal, otherwise null
	 * @param animal  the index of the animal among the candidates; -1 when refused
	 */
	public record Choice(ToolResult refused, int animal) {
	}

	private AnimalRules() {
	}

	/**
	 * Of those that the item does something to and that the player can click on, takes the nearest grown one, then the nearest young one.
	 *
	 * @param animals all of the kind that are around
	 * @param reach   how far the player reaches from their eyes, in blocks
	 */
	public static Choice choose(String item, String kind, List<Candidate> animals, double reach) {
		List<Integer> fit = IntStream.range(0, animals.size()).filter(i -> animals.get(i).unfit() == null).boxed()
			.sorted(Comparator.comparing(animals::get, Candidate.GROWN_THEN_NEAR)).toList();
		return fit.stream().filter(i -> animals.get(i).inSight()).findFirst().map(i -> new Choice(null, i))
			.orElseGet(() -> new Choice(fit.isEmpty() ? none(item, kind, animals) : outOfReach(item, kind, animals.get(fit.getFirst()), reach), -1));
	}

	/**
	 * What to say when nothing came of it with as many as are tried, but there is another one. The hint makes that one the nearest.
	 *
	 * @param next the position of its feet, such as {@code 1,2,3}
	 */
	public static ToolResult triedEnough(String item, String kind, int tried, String next) {
		return ToolResult.error(ErrorCode.NOT_USED, "nothing came of using " + item + " on " + tried + " " + kind + " near you",
			"go next to another one, such as the one at " + next);
	}

	private static ToolResult outOfReach(String item, String kind, Candidate next, double reach) {
		if (next.blocker() != null) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, next.blocker() + " is in front of the " + kind + " at " + next.pos(),
				"go where nothing is between you and it");
		}
		// Rounded up, so that it never looks as if it were in reach.
		return ToolResult.error(ErrorCode.CANNOT_REACH, "the next " + kind + " to use " + item + " on is at " + next.pos() + ", "
			+ Math.ceil(next.distance() * 10) / 10 + " blocks away; you reach " + reach + " blocks from your eyes");
	}

	/** What to say when the item does nothing to any of those around, so that no other one near is worth going to. */
	private static ToolResult none(String item, String kind, List<Candidate> animals) {
		if (animals.isEmpty()) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no " + kind + " near you", "get_surroundings lists the animals around you");
		}
		Map<Unfit, Long> reasons = animals.stream()
			.collect(Collectors.groupingBy(Candidate::unfit, () -> new EnumMap<>(Unfit.class), Collectors.counting()));
		String why = reasons.entrySet().stream().map(entry -> entry.getKey().text + ": " + entry.getValue()).collect(Collectors.joining(", "));
		Stream<String> notes = reasons.keySet().stream().flatMap(unfit -> Stream.ofNullable(unfit.note));
		Candidate nearest = animals.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, item + " does nothing now to the " + kind + " near you (" + why + "); the nearest is at "
			+ nearest.pos(), Stream.concat(Stream.of("look for others farther away"), notes).collect(Collectors.joining("; ")));
	}
}
