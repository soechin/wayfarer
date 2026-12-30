package wayfarer.core.escaping;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * The world as it would be after digging, for a player in lava whose edge is too high to climb. The body needs the two blocks above the height of the
 * lava, so all that may be dug there is room, and what is below holds the player up. A way ashore through this world tells what to dig.
 */
public final class DugEdge implements Grid {
	private final Grid grid;
	private final int surface;
	private final ToDoubleFunction<Pos> digging;
	private final Map<Pos, Double> known = new HashMap<>();

	/**
	 * @param grid    the world as it is, in which the player swims in lava
	 * @param place   where they swim
	 * @param digging how many ticks a block takes, or NaN if it has to stay
	 */
	public DugEdge(Grid grid, Pos place, ToDoubleFunction<Pos> digging) {
		this.grid = grid;
		this.digging = digging;
		Pos top = place;
		while (grid.swims(top.up(1))) top = top.up(1);
		surface = top.y();
	}

	@Override
	public Cell cell(int x, int y, int z) {
		return isDug(new Pos(x, y, z)) ? Cell.OPEN : grid.cell(x, y, z);
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return grid.hurts(x, y, z);
	}

	@Override
	public double delay(Pos before, Pos place, Pos next) {
		return blocks(place, next).stream().mapToDouble(this::ticks).sum();
	}

	/** What has to be dug for a way that begins at {@code start}, in this order. */
	public List<Pos> blocks(Pos start, List<Pos> way) {
		List<Pos> blocks = new ArrayList<>();
		Pos from = start;
		for (Pos next : way) {
			blocks.addAll(blocks(from, next));
			from = next;
		}
		return blocks;
	}

	/** Along the surface only the head needs room; to climb, the body is higher on both sides of the edge. */
	private List<Pos> blocks(Pos from, Pos to) {
		List<Pos> room = grid.swims(to) ? List.of(above(to, 1)) : List.of(above(from, 2), above(to, 2), above(to, 1));
		return room.stream().filter(this::isDug).toList();
	}

	private Pos above(Pos column, int blocks) {
		return new Pos(column.x(), surface + blocks, column.z());
	}

	private boolean isDug(Pos p) {
		if (p.y() <= surface || p.y() > surface + 2) return false;
		Cell.Kind kind = grid.cell(p).kind();
		return kind != Cell.Kind.OPEN && kind != Cell.Kind.UNLOADED && !grid.swims(p) && !Double.isNaN(ticks(p));
	}

	private double ticks(Pos p) {
		return known.computeIfAbsent(p, digging::applyAsDouble);
	}
}
