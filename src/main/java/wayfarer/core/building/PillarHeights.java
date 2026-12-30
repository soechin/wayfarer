package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * On how many helper blocks a player has to stand at the least to begin with each of some columns, whether they carry as many or not. They need not see its
 * top from there: from right beside it they see only a block further down, and what is above that one through the gap.
 */
public final class PillarHeights {
	/** What a player gets at from the top of a pillar. */
	@FunctionalInterface
	public interface View {
		/**
		 * @param place   where it stands
		 * @param higher  how many blocks it has
		 * @param isAsked which blocks to look for, because to look for one takes long
		 */
		Stream<Pos> from(Pos place, int higher, Predicate<Pos> isAsked);
	}

	private final UnaryOperator<Pos> column;
	/** For each column. */
	private final Map<Pos, Integer> least = new HashMap<>();

	/**
	 * @param places where a pillar can stand
	 * @param room   how many blocks it can have there at the most, or -1 when nobody can stand there
	 * @param column the highest block of the column in which a block is
	 */
	public PillarHeights(Collection<Pos> places, ToIntFunction<Pos> room, UnaryOperator<Pos> column, View view) {
		this.column = column;
		for (Pos place : places) {
			int most = room.applyAsInt(place);
			for (int higher = 0; higher <= most; higher++) {
				int now = higher;
				view.from(place, higher, block -> least.getOrDefault(column.apply(block), Integer.MAX_VALUE) > now).forEach(block -> least.put(column.apply(block), now));
			}
		}
	}

	/**
	 * How many helper blocks it takes for that block when the player carries too few to get at it, otherwise 0. It is as many as the highest of all pillars
	 * for which they carry too few has, so that whoever gets these need not come back for more.
	 */
	public int lacking(Pos block, int carried) {
		if (least.getOrDefault(column.apply(block), 0) <= carried) return 0;
		return least.values().stream().mapToInt(Integer::intValue).max().orElseThrow();
	}
}
