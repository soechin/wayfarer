package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

/**
 * How many blocks of one kind a design takes.
 *
 * @param item    id of the item that places them, without {@code minecraft:}
 * @param all     how many the design has
 * @param left    how many of them are still to be placed
 * @param carried how many the player has
 */
public record Need(String item, int all, int left, int carried) {
	/**
	 * All that a design takes, in the order in which it is placed.
	 *
	 * @param left    how many blocks are still to be placed in a place
	 * @param item    the item that places the block with that id
	 * @param carried how many the player has of an item
	 */
	public static List<Need> of(Map<Pos, WantedBlock> blocks, ToIntFunction<Pos> left, UnaryOperator<String> item, ToIntFunction<String> carried) {
		Map<String, Need> needs = new LinkedHashMap<>();
		blocks.forEach((place, block) -> {
			String kind = Alike.counted(item.apply(block.id()));
			Need one = new Need(kind, Alike.each(block), left.applyAsInt(place), 0);
			needs.merge(kind, one, (some, more) -> new Need(kind, some.all + more.all, some.left + more.left, 0));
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
		return needs.stream().filter(need -> need.item.equals(Alike.counted(item))).findFirst().map(need -> Math.clamp(need.carried - need.left, 0, carried)).orElse(carried);
	}

	private Need with(ToIntFunction<String> has) {
		return new Need(item, all, left, Alike.carried(item, has));
	}

	/** How many the player has to get for what is still to be placed. */
	public int missing() {
		return Math.max(0, left - carried);
	}
}
