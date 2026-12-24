package wayfarer.core.brewing;

import wayfarer.core.result.Kv;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * What is in a brewing stand at one moment.
 *
 * @param bottles    the names of the bottles in it, such as {@code potion[water]}
 * @param ingredient what lies there to brew with, or null
 * @param count      how many of it
 * @param uses       for how many brews the blaze powder that was used last is still enough
 * @param powder     how much more blaze powder lies there
 * @param ticks      game ticks until the bottles are done; 0 when it does not brew
 */
public record Stand(List<String> bottles, String ingredient, int count, int uses, int powder, int ticks) {
	/** Vanilla: {@code BrewingStandMenu.BOTTLE_SLOT_START} to {@code BOTTLE_SLOT_END}. */
	public static final int PLACES = 3;
	/** Vanilla: {@code BrewingStandBlockEntity.DEFAULT_FUEL_USES}, and {@code data/minecraft/context_int_provider/brewing/uses_default.json}. */
	public static final int USES = 20;

	/** Whether the bottles are changing right now. */
	public boolean brews() {
		return ticks > 0;
	}

	/** The same when the server has not said yet that it brews. */
	public Stand begun(int ticks) {
		return new Stand(bottles, ingredient, count, uses, powder, ticks);
	}

	/** For how many more brews there is fuel. */
	int fuel() {
		return uses + powder * USES;
	}

	/**
	 * Adds to a reply what it is doing, and what is in it. Not how long it takes, because an AI that sees the time run down waits for the end
	 * instead of doing something else; {@link BrewNews} tells when it is done.
	 */
	public Kv tell(Kv reply) {
		reply.put("brewing", brews() ? counted(bottles) : "none").put("bottles", brews() ? null : counted(bottles))
			.put("ingredient", ingredient == null ? null : ingredient + ":" + count);
		return reply.put("makes", brews() ? made() : null).put("fuel", fuel());
	}

	/** What the bottles become. */
	String made() {
		return counted(bottles.stream().map(name -> Brews.after(name, ingredient)).toList());
	}

	/** Each name once, with how many there are of it, such as {@code potion[awkward]:2,potion[water]:1}; null for none. */
	public static String counted(List<String> names) {
		Map<String, Long> counts = names.stream().collect(Collectors.groupingBy(name -> name, TreeMap::new, Collectors.counting()));
		return counts.isEmpty() ? null : counts.entrySet().stream().map(one -> one.getKey() + ":" + one.getValue()).collect(Collectors.joining(","));
	}
}
