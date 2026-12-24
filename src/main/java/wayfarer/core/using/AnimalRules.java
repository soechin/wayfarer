package wayfarer.core.using;

import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Which of several animals of a kind, or of the piglins, an item is used on, and what to say when it is none of them. */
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
		UNMOVED("no reaction", "the server may not allow it here"),
		/** Only piglins have this one and the next ones. */
		BRUTE("a piglin_brute", "a piglin_brute never barters, and attacks everybody"),
		/** Vanilla: it stays angry for 600 ticks ({@code PiglinAi.ANGER_DURATION}). */
		ATTACKING("attacking somebody", "a piglin that a player has made angry is calm again after 30 seconds"),
		/** Vanilla: for 119 ticks ({@code PiglinAi.ADMIRE_DURATION}). */
		BUSY("busy with other gold", "a piglin looks at gold for 6 seconds, so try again then");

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
	 * @param young whether it is not grown up
	 * @param unfit why the item is not used on it now, or null
	 */
	public record Candidate(SeenMob mob, boolean young, Unfit unfit) {
		/** Design choice: a young one that is fed only grows faster, and nothing is bred. Cost: a grown one is taken even if it does not eat now. */
		private static final Comparator<Candidate> GROWN_THEN_NEAR = Comparator.comparing(Candidate::young).thenComparing(Candidate::distance);

		private double distance() {
			return mob.distance();
		}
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
		return fit.stream().filter(i -> animals.get(i).mob().inSight()).findFirst().map(i -> new Choice(null, i))
			.orElseGet(() -> new Choice(fit.isEmpty() ? none(item, kind, animals)
				: animals.get(fit.getFirst()).mob().outOfReach(kind, "to use " + item + " on", reach), -1));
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

	/** What to say when the item does nothing to any of those around, so that no other one near is worth going to. */
	private static ToolResult none(String item, String kind, List<Candidate> animals) {
		if (animals.isEmpty()) return SeenMob.none(kind, "animals");
		Map<Unfit, Long> reasons = animals.stream()
			.collect(Collectors.groupingBy(Candidate::unfit, () -> new EnumMap<>(Unfit.class), Collectors.counting()));
		String why = reasons.entrySet().stream().map(entry -> entry.getKey().text + ": " + entry.getValue()).collect(Collectors.joining(", "));
		Stream<String> notes = reasons.keySet().stream().flatMap(unfit -> Stream.ofNullable(unfit.note));
		Candidate nearest = animals.stream().min(Comparator.comparing(Candidate::distance)).orElseThrow();
		return ToolResult.error(ErrorCode.NOT_ALLOWED, item + " does nothing now to the " + kind + " near you (" + why + "); the nearest is at "
			+ nearest.mob().pos(), Stream.concat(Stream.of("look for others farther away"), notes).collect(Collectors.joining("; ")));
	}
}
