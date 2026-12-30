package wayfarer.core.breaking;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * What has dropped because of something the player has done, by comparing the items around with those from before it: which are new, and which have grown,
 * because vanilla puts items of a kind that lie together into one. Cost: what something else drops there meanwhile counts as well, and so does what
 * lay there before when it goes into a new one.
 */
public final class Drops {
	/**
	 * Measured: the first item is there in the tick in which the server confirms the break, also when it comes from sugar cane
	 * above a block that drops nothing itself. Design choice: 3 ticks more, for a connection that delivers the two apart. Cost:
	 * a block that drops nothing is answered that much later.
	 */
	public static final int NOTHING_TICKS = 3;
	/**
	 * Measured: most items lie still after 10 to 20 ticks, those of bamboo 12 blocks high after 40. Design choice: no longer than
	 * that. Cost: an item that still falls or floats then is listed where it is at that moment, or counts as lying there for who picks it up.
	 * Derived: a player who has lost the floor lands before that. They fall less than 4 blocks, which takes 11 ticks with 0.08 more
	 * speed a tick, and 32 with the 0.01 of Slow Falling, when 0.98 of the speed stays (vanilla {@code LivingEntity.travelInAir} and
	 * {@code getEffectiveGravity}). Only one who floats, as with Levitation, does not.
	 */
	public static final int MAX_TICKS = 2 * WaitLimits.SECOND;

	static final String BURNT = "it has burnt in lava or fire";

	/**
	 * An item in the world.
	 *
	 * @param entity its number, which stays the same as long as it exists
	 * @param kind   id of the item
	 * @param lies   whether it has come to rest on the ground
	 * @param burns  whether it is in lava or fire or falls right into lava, and is nothing that withstands that
	 */
	public record Item(int entity, String kind, int count, double x, double y, double z, boolean lies, boolean burns) {
	}

	/** How many there were of each item in the world before anything dropped, by its number. */
	private final Map<Integer, Integer> before;
	/** The most there ever was of each kind beyond that. It stays when the player picks some up. */
	private final Map<String, Integer> dropped = new LinkedHashMap<>();
	/** How many of each kind are gone that were about to burn when they were last seen: they have burnt, or the player has picked them up. */
	private final Map<String, Integer> burnt = new LinkedHashMap<>();
	private List<Item> left = List.of();
	/** In how many ticks it is known whether the player has picked up what is gone. The inventory can come a little later than the news that it is gone. */
	private int unclear;

	/** @param items all that are known before anything drops */
	public Drops(List<Item> items) {
		before = items.stream().collect(Collectors.toMap(Item::entity, Item::count));
	}

	/** How many of the item have come since. */
	public int added(Item item) {
		return item.count() - before.getOrDefault(item.entity(), 0);
	}

	/** Takes note of the items that are around now, in every tick in which something can have dropped. */
	public void look(List<Item> items) {
		List<Item> last = left;
		left = items.stream().filter(item -> added(item) > 0).toList();
		List<Item> gone = last.stream().filter(item -> left.stream().noneMatch(now -> now.entity() == item.entity())).toList();
		gone.stream().filter(Item::burns).forEach(item -> burnt.merge(item.kind(), added(item), Integer::sum));
		unclear = gone.isEmpty() ? Math.max(0, unclear - 1) : NOTHING_TICKS;
		left.stream().map(Item::kind).distinct().forEach(kind -> dropped.merge(kind, amount(kind), Math::max));
	}

	/** Whether the next ticks still tell whether the player has got what is gone. */
	public boolean isUnclear() {
		return unclear > 0;
	}

	/** What still lies there of all that has dropped. */
	public List<Item> left() {
		return left;
	}

	private int amount(String kind) {
		return left.stream().filter(item -> item.kind().equals(kind)).mapToInt(this::added).sum();
	}

	/**
	 * What the player has not got: one line for each kind of item that still lies there and each reason, and one for those that have burnt.
	 *
	 * @param got how many more the player has of the item with this id than before
	 * @param why the reason why the item still lies there, or null for none
	 */
	public List<String> lines(ToIntFunction<String> got, Function<Item, String> why) {
		List<String> lines = new ArrayList<>();
		dropped.forEach((kind, n) -> {
			// A reason can be null, which groupingBy does not take.
			Map<Optional<String>, List<Item>> lying = left.stream().filter(item -> item.kind().equals(kind))
				.collect(Collectors.groupingBy(item -> Optional.ofNullable(why.apply(item)), LinkedHashMap::new, Collectors.toList()));
			lying.forEach((reason, items) -> lines.add(line(Kv.of(kind), items.stream().mapToInt(this::added).sum(), items)
				.quote("why", reason.orElse(null)).toString()));
			// Over lava, what the player catches is gone just like what burns.
			int gone = Math.clamp(n - amount(kind) - got.applyAsInt(kind), 0, burnt.getOrDefault(kind, 0));
			if (gone > 0) lines.add(line(Kv.of(kind), gone, List.of()).quote("why", BURNT).toString());
		});
		return lines;
	}

	/** What the AI is told of a kind, of which so many dropped and these still lie there. */
	public static String line(String kind, int n, List<Item> lying) {
		return line(Kv.of(kind), n, lying).toString();
	}

	private static Kv line(Kv kind, int n, List<Item> lying) {
		return places(kind.put("n", n > 1 ? n : null), lying);
	}

	/** Adds the blocks in which these items lie. */
	public static Kv places(Kv line, List<Item> lying) {
		List<String> places = lying.stream().map(item -> Coords.block(item.x(), item.y(), item.z())).distinct().toList();
		return line.put("pos", places.isEmpty() ? null : places.getFirst())
			.put("others", places.size() > 1 ? places.stream().skip(1).collect(Collectors.joining(";")) : null);
	}
}
