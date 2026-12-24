package wayfarer.core.observe;

import java.util.Collection;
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
	}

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

	/** What to do then, and what helps to know about these reasons. */
	public static <R extends Enum<R> & Reason> String hint(Collection<R> reasons) {
		Stream<String> notes = reasons.stream().distinct().sorted().flatMap(reason -> Stream.ofNullable(reason.note()));
		return Stream.concat(Stream.of("look for others farther away"), notes).collect(Collectors.joining("; "));
	}
}
