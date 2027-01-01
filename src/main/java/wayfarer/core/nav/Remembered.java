package wayfarer.core.nav;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** See {@link Grid#remembered}. */
public final class Remembered extends Changed {
	/** Design choice: the blocks are kept in cubes of so many to each side, a power of two. Cost: one block alone takes the room of all of them. */
	private static final int SIZE = 16;

	/** What is known in one of them, with null for what is not. */
	private static final class Cube {
		private final Cell[] cells;
		private Steps[] steps;

		private Cube() {
			this(new Cell[SIZE * SIZE * SIZE], null);
		}

		private Cube(Cell[] cells, Steps[] steps) {
			this.cells = cells;
			this.steps = steps;
		}

		private Cube copy() {
			return new Cube(cells.clone(), steps == null ? null : steps.clone());
		}

		private static int index(int x, int y, int z) {
			return (Math.floorMod(x, SIZE) * SIZE + Math.floorMod(y, SIZE)) * SIZE + Math.floorMod(z, SIZE);
		}

		private static int index(Pos place) {
			return index(place.x(), place.y(), place.z());
		}
	}

	private final Grid world;
	private final Map<Pos, Cube> cubes = new HashMap<>();
	/** The cube that was looked at last, because the next block is nearly always in the same one, and where it is. */
	private Cube cube;
	private int cubeX;
	private int cubeY;
	private int cubeZ;
	private Remembered back;

	Remembered(Grid world) {
		super(world, world::cell);
		this.world = world;
	}

	private static Pos cubeOf(Pos place) {
		return new Pos(Math.floorDiv(place.x(), SIZE), Math.floorDiv(place.y(), SIZE), Math.floorDiv(place.z(), SIZE));
	}

	private Cube cube(int x, int y, int z) {
		int atX = Math.floorDiv(x, SIZE);
		int atY = Math.floorDiv(y, SIZE);
		int atZ = Math.floorDiv(z, SIZE);
		if (cube == null || atX != cubeX || atY != cubeY || atZ != cubeZ) {
			cube = cubes.computeIfAbsent(new Pos(atX, atY, atZ), _ -> new Cube());
			cubeX = atX;
			cubeY = atY;
			cubeZ = atZ;
		}
		return cube;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		Cell[] around = cube(x, y, z).cells;
		int index = Cube.index(x, y, z);
		if (around[index] == null) around[index] = super.cell(x, y, z);
		return around[index];
	}

	@Override
	public Steps steps(Pos from) {
		Steps elsewhere = shared(from);
		if (elsewhere != null) return elsewhere;
		Cube around = cube(from.x(), from.y(), from.z());
		if (around.steps == null) around.steps = new Steps[SIZE * SIZE * SIZE];
		int index = Cube.index(from);
		if (around.steps[index] == null) around.steps[index] = super.steps(from);
		return around.steps[index];
	}

	@Override
	Steps shared(Pos from) {
		return shared(world, from);
	}

	@Override
	public Remembered andBack() {
		if (back == null) back = new Remembered(backOf());
		return back;
	}

	private Grid backOf() {
		Grid other = world.andBack();
		return new Back(this, from -> shared(other, from));
	}

	@Override
	public Remembered remembered() {
		return this;
	}

	/**
	 * The same for how the world is now, for whoever looks at it again and again: what is known already stays known, but for the steps around what has changed since.
	 * Whoever still has this one finds in it what they have seen before.
	 *
	 * @param world   the same world as it is now, in which nothing but blocks are others
	 * @param changed where there can be another block than before; that there is the same one still does no harm
	 * @param low     what is not between these two corners, whatever its height, is looked at anew, because nobody has said what has changed there
	 */
	public Remembered then(Grid world, Collection<Pos> changed, Pos low, Pos high) {
		Remembered now = new Remembered(world);
		cubes.forEach((at, around) -> {
			boolean isBetween = at.x() * SIZE >= low.x() && (at.x() + 1) * SIZE <= high.x() + 1 && at.z() * SIZE >= low.z() && (at.z() + 1) * SIZE <= high.z() + 1;
			if (isBetween) now.cubes.put(at, around);
		});
		List<Pos> others = changed.stream().filter(place -> now.isOther(place, world.cell(place))).toList();
		now.change(others);
		if (back != null) {
			now.back = back.then(now.backOf(), others, low, high);
		}
		return now;
	}

	private boolean isOther(Pos place, Cell now) {
		Cube around = cubes.get(cubeOf(place));
		Cell before = around == null ? null : around.cells[Cube.index(place)];
		return before != null && !before.equals(now);
	}

	/** Looks at these places again, and forgets the steps that depend on them. */
	private void change(Collection<Pos> places) {
		Set<Pos> own = new HashSet<>();
		for (Pos place : places) {
			own(own, place).cells[Cube.index(place)] = world.cell(place);
			for (Pos from : Steps.readers(this, place)) {
				Cube around = cubes.get(cubeOf(from));
				if (around != null && around.steps != null && around.steps[Cube.index(from)] != null) own(own, from).steps[Cube.index(from)] = null;
			}
		}
	}

	/** The cube around that place, which nobody else has. */
	private Cube own(Set<Pos> own, Pos place) {
		Pos at = cubeOf(place);
		return own.add(at) ? cubes.merge(at, new Cube(), (shared, _) -> shared.copy()) : cubes.get(at);
	}
}
