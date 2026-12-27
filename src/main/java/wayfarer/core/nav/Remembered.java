package wayfarer.core.nav;

import java.util.HashMap;
import java.util.Map;

/** See {@link Grid#remembered}. */
final class Remembered extends Changed {
	/** Design choice: the blocks are kept in cubes of so many to each side, a power of two. Cost: one block alone takes the room of all of them. */
	private static final int SIZE = 16;

	private final Map<Pos, Cell[]> cubes = new HashMap<>();
	private final Map<Pos, Steps> steps = new HashMap<>();
	/** The cube that was looked at last, because the next block is nearly always in the same one, and where it is. */
	private Cell[] cube;
	private int cubeX;
	private int cubeY;
	private int cubeZ;
	private Grid back;

	Remembered(Grid world) {
		super(world, world::cell);
	}

	@Override
	public Cell cell(int x, int y, int z) {
		int atX = Math.floorDiv(x, SIZE);
		int atY = Math.floorDiv(y, SIZE);
		int atZ = Math.floorDiv(z, SIZE);
		if (cube == null || atX != cubeX || atY != cubeY || atZ != cubeZ) {
			cube = cubes.computeIfAbsent(new Pos(atX, atY, atZ), _ -> new Cell[SIZE * SIZE * SIZE]);
			cubeX = atX;
			cubeY = atY;
			cubeZ = atZ;
		}
		Cell[] around = cube;
		int index = (Math.floorMod(x, SIZE) * SIZE + Math.floorMod(y, SIZE)) * SIZE + Math.floorMod(z, SIZE);
		if (around[index] == null) around[index] = super.cell(x, y, z);
		return around[index];
	}

	@Override
	public Steps steps(Pos from) {
		Steps known = steps.get(from);
		if (known == null) {
			known = super.steps(from);
			steps.put(from, known);
		}
		return known;
	}

	@Override
	public Grid andBack() {
		if (back == null) back = new Remembered(new Back(this));
		return back;
	}
}
