package wayfarer.core.observe;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Says why none of the mobs of a kind around the player is of any use now, for those who want one. */
public final class Unsuited {
	/** Why one of them is not. An enum, in the order in which the reasons are told. */
	public interface Reason {
		/** Such as {@code too young}. */
		String text();

		/** What helps to know about it, or null. */
		String note();

		/** Whether the note says what to do so that this one is of use after all. */
		boolean hasRemedy();
	}

	private static final String OTHERS = "go on with goto, and call get_surroundings to look for others";

	private Unsuited() {
	}

	/**
	 * Each reason once, with how many it holds for, such as {@code too young: 1, asleep: 2}.
	 *
	 * @param reasons one for each mob
	 */
	public static <R extends Enum<R> & Reason> String counted(Collection<R> reasons) {
		return reasons.stream().collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting())).entrySet().stream()
			.map(entry -> entry.getKey().text() + ": " + entry.getValue()).collect(Collectors.joining(", "));
	}

	/** What to do then: what helps with those that are here comes before the search for others, and what else helps to know comes last. */
	public static <R extends Enum<R> & Reason> String hint(Collection<R> reasons) {
		Map<Boolean, List<String>> notes = reasons.stream().distinct().sorted().filter(reason -> reason.note() != null)
			.collect(Collectors.partitioningBy(Reason::hasRemedy, Collectors.mapping(Reason::note, Collectors.toList())));
		List<String> remedies = notes.get(true);
		return Stream.of(remedies, List.of(remedies.isEmpty() ? OTHERS : "when that fails too, " + OTHERS), notes.get(false)).flatMap(List::stream)
			.collect(Collectors.joining("; "));
	}
}
