package wayfarer.core.nav;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A drawn world: open everywhere except the blocks set here, and unloaded outside the given x and z range. */
public final class TestGrid implements Grid {
	private final Map<Pos, Cell> cells = new HashMap<>();
	private final Set<Pos> hurting = new HashSet<>();
	private final Set<Pos> breath = new HashSet<>();
	private final int min;
	private final int max;
	private int mostDrop = Body.MAX_DROP;
	private boolean sparesHealth = true;

	/** Loaded where min <= x, z <= max. */
	TestGrid(int min, int max) {
		this.min = min;
		this.max = max;
	}

	/** A floor of full blocks at height y over the whole loaded area. */
	public static TestGrid flat(int min, int max, int y) {
		TestGrid g = new TestGrid(min, max);
		for (int x = min; x <= max; x++) {
			for (int z = min; z <= max; z++) g.set(x, y, z, Cell.SOLID);
		}
		return g;
	}

	public TestGrid set(int x, int y, int z, Cell cell) {
		cells.put(new Pos(x, y, z), cell);
		return this;
	}

	/** A wall of full blocks from y to y + height - 1. */
	public TestGrid column(int x, int y, int z, int height) {
		for (int i = 0; i < height; i++) set(x, y + i, z, Cell.SOLID);
		return this;
	}

	/** A door on the block at height y - 1, open or closed, with its leaf on the side toward the neighbor at this offset. */
	public TestGrid door(int x, int y, int z, int leafX, int leafZ) {
		return set(x, y, z, Cell.doorway(leafX, leafZ)).set(x, y + 1, z, Cell.doorway(leafX, leafZ));
	}

	/** Something that is no block hurts whoever has the feet there. */
	public TestGrid hurting(Pos p) {
		hurting.add(p);
		return this;
	}

	/** Dragon's breath reaches whoever has the feet in one of these places. */
	public TestGrid breathing(Pos... places) {
		breath.addAll(List.of(places));
		return this;
	}

	/** For a player whom no fall hurts, as in creative mode. */
	public TestGrid withoutFallDamage() {
		mostDrop = 100;
		return this;
	}

	/** For a player who has hardly any left. */
	public TestGrid withoutHealthToSpare() {
		sparesHealth = false;
		return this;
	}

	@Override
	public boolean sparesHealth() {
		return sparesHealth;
	}

	@Override
	public int mostDrop() {
		return mostDrop;
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return hurting.contains(new Pos(x, y, z));
	}

	@Override
	public Fumes breath() {
		return breath.isEmpty() ? Fumes.NONE : breath::contains;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		if (x < min || x > max || z < min || z > max) return Cell.UNLOADED;
		return cells.getOrDefault(new Pos(x, y, z), Cell.OPEN);
	}
}
