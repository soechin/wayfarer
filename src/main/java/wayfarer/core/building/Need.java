package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

/**
 * How many blocks of one kind a design takes.
 *
 * @param item    id of the item that places them, without {@code minecraft:}
 * @param all     how many the design has
 * @param left    how many of them are still to come, or to be set
 * @param unset   how many of these are there already, and only a click is missing that sets them, such as the delay of a repeater
 * @param carried how many the player has
 */
public record Need(String item, int all, int left, int unset, int carried) {
	/** For blocks of which none is left to be set. */
	public Need(String item, int all, int left, int carried) {
		this(item, all, left, 0, carried);
	}

	/**
	 * All that a design takes, in the order in which it is placed.
	 *
	 * @param left    how many blocks are still to come to a place
	 * @param unset   whether the block of a place is there, and is only to be set
	 * @param item    the item that places the block with that id
	 * @param carried how many the player has of an item
	 */
	public static List<Need> of(Map<Pos, WantedBlock> blocks, ToIntFunction<Pos> left, Predicate<Pos> unset, UnaryOperator<String> item, ToIntFunction<String> carried) {
		Map<String, Need> needs = new LinkedHashMap<>();
		blocks.forEach((place, block) -> {
			String kind = Alike.counted(item.apply(block.id()));
			Need one = new Need(kind, Alike.each(block), left.applyAsInt(place), unset.test(place) ? 1 : 0, 0);
			needs.merge(kind, one, (some, more) -> new Need(kind, some.all + more.all, some.left + more.left, some.unset + more.unset, 0));
		});
		return needs.values().stream().map(need -> need.with(carried)).toList();
	}

	/**
	 * How many of an item the player carries besides what a design still takes.
	 *
	 * @param needs   what the design takes
	 * @param carried how many of the item they carry
	 */
	public static int spare(List<Need> needs, String item, int carried) {
		return needs.stream().filter(need -> need.item.equals(Alike.counted(item))).findFirst().map(need -> Math.clamp(need.carried - need.toPlace(), 0, carried)).orElse(carried);
	}

	private Need with(ToIntFunction<String> has) {
		return new Need(item, all, left, unset, Alike.carried(item, has));
	}

	private int toPlace() {
		return left - unset;
	}

	/** How many the player has to get for what is still to be placed. */
	public int missing() {
		return Math.max(0, toPlace() - carried);
	}
}
