package wayfarer.core.nav;

import java.util.Map;
import java.util.function.ToIntFunction;

/** A world with other blocks in some places. Only around these the steps are other ones, so that a search in it takes little more than what is known already. */
final class Patched extends Changed {
	private final Grid world;
	private final Pos low;
	private final Pos high;

	/** @param cells at least one */
	Patched(Grid world, Map<Pos, Cell> cells) {
		super(world, (x, y, z) -> {
			Cell cell = cells.get(new Pos(x, y, z));
			return cell == null ? world.cell(x, y, z) : cell;
		});
		this.world = world;
		low = new Pos(least(cells, Pos::x), least(cells, Pos::y), least(cells, Pos::z));
		high = new Pos(-least(cells, p -> -p.x()), -least(cells, p -> -p.y()), -least(cells, p -> -p.z()));
	}

	private static int least(Map<Pos, Cell> cells, ToIntFunction<Pos> of) {
		return cells.keySet().stream().mapToInt(of).min().orElseThrow();
	}

	@Override
	public Cell cell(int x, int y, int z) {
		boolean outside = x < low.x() || x > high.x() || y < low.y() || y > high.y() || z < low.z() || z > high.z();
		return outside ? world.cell(x, y, z) : super.cell(x, y, z);
	}

	@Override
	public Steps steps(Pos from) {
		return Steps.reads(this, from, low, high) ? super.steps(from) : world.steps(from);
	}

	/** Which ways back there are has to be said anew where the blocks are other ones. */
	@Override
	public Grid andBack() {
		Grid back = world.andBack();
		return new Back(this) {
			@Override
			public Steps steps(Pos from) {
				return Steps.reads(this, from, low, high) ? super.steps(from) : back.steps(from);
			}
		};
	}
}
