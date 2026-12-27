package wayfarer.core.breaking;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * Finds out what a block dropped, by comparing the items around it before and after it broke or changed. The amounts are compared, not
 * only which items are new, because vanilla puts items of a kind that lie together into one. Cost: when the player picks up
 * an older item of the same kind at that moment, the drop counts for less, or for nothing.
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
	 * that. Cost: an item that still falls or floats then is listed where it is at that moment.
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

	private List<Item> before = List.of();
	/** The most there ever was of each kind beyond what was there before. It stays when the player picks some up. */
	private final Map<String, Integer> dropped = new LinkedHashMap<>();
	/** How many of each kind are gone that were about to burn when they were last seen: they have burnt, or the player has picked them up. */
	private final Map<String, Integer> burnt = new LinkedHashMap<>();
	private List<Item> left = List.of();
	private int ticks;
	/** How many ticks there was nothing more to come. */
	private int quiet;
	/** In how many ticks it is known whether the player has picked up what is gone. The inventory can come a little later than the news that it is gone. */
	private int unclear;

	/** Takes note of the items around the block, in every tick until it is gone. */
	public void before(List<Item> items) {
		before = items;
	}

	/** Whether {@link #watch} was called, so the block is gone. */
	public boolean watching() {
		return ticks > 0;
	}

	/**
	 * Looks at the items around the place, in every tick once the block is gone; whether there is nothing to wait for any more.
	 *
	 * @param moreToCome whether something else still breaks because of the block
	 * @param falling    whether the player still falls because of it
	 */
	public boolean watch(List<Item> items, boolean moreToCome, boolean falling) {
		ticks++;
		quiet = moreToCome ? 0 : quiet + 1;
		List<Item> last = left;
		left = items.stream().filter(this::isNew).toList();
		List<Item> gone = last.stream().filter(item -> item.burns() && left.stream().noneMatch(now -> now.entity() == item.entity())).toList();
		gone.forEach(item -> burnt.merge(item.kind(), item.count(), Integer::sum));
		unclear = gone.isEmpty() ? Math.max(0, unclear - 1) : NOTHING_TICKS;
		for (String kind : left.stream().map(Item::kind).distinct().toList()) {
			int more = amount(items, kind) - amount(before, kind);
			if (more > 0) dropped.merge(kind, more, Math::max);
		}
		if (ticks > MAX_TICKS) return true;
		if (falling || unclear > 0) return false;
		return dropped.isEmpty() ? quiet > NOTHING_TICKS : !moreToCome && left.stream().allMatch(Item::lies);
	}

	/** Whether the item was not there before, or has grown since. */
	private boolean isNew(Item item) {
		return before.stream().noneMatch(old -> old.entity() == item.entity() && old.count() >= item.count());
	}

	private static int amount(List<Item> items, String kind) {
		return items.stream().filter(item -> item.kind().equals(kind)).mapToInt(Item::count).sum();
	}

	/**
	 * One line per kind, and one more for those that have burnt. Where it lies is left out when it is gone again, as when the player has picked it up.
	 *
	 * @param got how many more the player has of the item with this id since the block broke
	 */
	public List<String> lines(ToIntFunction<String> got) {
		List<String> lines = new ArrayList<>();
		dropped.forEach((kind, n) -> {
			// Over lava, what the player catches is gone just like what burns.
			int gone = Math.clamp(n - amount(left, kind) - got.applyAsInt(kind), 0, burnt.getOrDefault(kind, 0));
			if (n > gone) lines.add(line(kind, n - gone, left.stream().filter(item -> item.kind().equals(kind)).toList()));
			if (gone > 0) lines.add(Kv.of(kind).put("n", gone > 1 ? gone : null).quote("why", BURNT).toString());
		});
		return lines;
	}

	/** What the AI is told of a kind, of which so many dropped and these still lie there. */
	public static String line(String kind, int n, List<Item> lying) {
		return places(Kv.of(kind).put("n", n > 1 ? n : null), lying).toString();
	}

	/** Adds the blocks in which these items lie. */
	public static Kv places(Kv line, List<Item> lying) {
		List<String> places = lying.stream().map(item -> Coords.block(item.x(), item.y(), item.z())).distinct().toList();
		return line.put("pos", places.isEmpty() ? null : places.getFirst())
			.put("others", places.size() > 1 ? places.stream().skip(1).collect(Collectors.joining(";")) : null);
	}
}
