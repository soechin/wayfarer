package wayfarer.core.road;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A drawn world: one kind of block everywhere except where others are set, and unloaded outside the given x and z range. */
final class TestGround implements Ground {
	/** A kind of block. */
	record Block(Cell cell, Material material) {
	}

	static final Block AIR = new Block(Cell.OPEN, new Material(false, false, false, true, 0));
	/** Nothing to collide with, but it stays when a block is placed there. */
	static final Block TORCH = new Block(Cell.OPEN, new Material(false, false, false, false, 0));
	/** Hides what is behind it, and stays when a block is placed there. */
	static final Block VINE = new Block(Cell.OPEN, new Material(true, false, false, false, 1));
	/** A block can be placed there. */
	static final Block GRASS = new Block(Cell.OPEN, new Material(true, false, false, true, 1));
	static final Block STONE = new Block(Cell.SOLID, new Material(true, false, false, false, 10));
	static final Block GRAVEL = new Block(Cell.SOLID, new Material(true, true, false, false, 10));
	/** A partial floor, 0.875 high. */
	static final Block SOUL_SAND = new Block(Cell.of("soul_sand", false, false, 0.875), new Material(true, false, false, false, 10));
	static final Block FARMLAND = new Block(Cell.of("farmland", false, false, 0.9375), new Material(false, false, false, false, 10));
	static final Block PLANKS = new Block(Cell.SOLID, new Material(false, false, false, false, 10));
	static final Block ANVIL = new Block(Cell.AVOID, new Material(false, true, false, false, 10));
	/** Natural, but too hard for what the player carries. */
	static final Block TOO_HARD = new Block(Cell.SOLID, new Material(true, false, false, false, Material.UNBREAKABLE));
	static final Block BEDROCK = new Block(Cell.SOLID, new Material(false, false, false, false, Material.UNBREAKABLE));
	/** Still, so that a block can be placed there, like {@link #WATER}. */
	static final Block LAVA = new Block(Cell.HARMFUL, new Material(false, false, true, true, Material.UNBREAKABLE));
	static final Block FIRE = new Block(Cell.FIRE, new Material(true, false, false, true, 1));
	static final Block MAGMA = new Block(Cell.HOT, new Material(true, false, false, false, 10));
	static final Block WATER = new Block(Cell.WATER, new Material(false, false, true, true, Material.UNBREAKABLE));
	static final Block FLOWING_LAVA = new Block(Cell.HARMFUL, new Material(false, false, true, false, Material.UNBREAKABLE));

	private static final Block UNLOADED = new Block(Cell.UNLOADED, new Material(false, false, false, false, 0));

	private final Map<Pos, Block> blocks = new HashMap<>();
	private final Set<Pos> breath = new HashSet<>();
	private final Block filling;
	private final int size;
	private int carried;
	private boolean sparesHealth = true;

	/** Loaded where x and z are between -size and size. */
	TestGround(Block filling, int size) {
		this.filling = filling;
		this.size = size;
	}

	/** Stone up to y = 0, and air above it. */
	static TestGround flat(int size) {
		return new TestGround(AIR, size).fill(new Pos(-size, 0, -size), new Pos(size, 0, size), STONE);
	}

	/** Stone everywhere, except for the room of a player who stands in {@code place}. */
	static TestGround rock(int size, Pos place) {
		return new TestGround(STONE, size).set(place, AIR).set(place.up(1), AIR);
	}

	/** Air everywhere, except for one block under a player who stands in {@code place}. */
	static TestGround air(int size, Pos place) {
		return new TestGround(AIR, size).set(place.down(1), STONE);
	}

	/** For a player who has hardly any left. */
	TestGround withoutHealthToSpare() {
		sparesHealth = false;
		return this;
	}

	@Override
	public boolean sparesHealth() {
		return sparesHealth;
	}

	/** The player carries so many blocks to place; none if this is not called. */
	TestGround carrying(int blocks) {
		carried = blocks;
		return this;
	}

	TestGround set(int x, int y, int z, Block block) {
		return set(new Pos(x, y, z), block);
	}

	TestGround set(Pos pos, Block block) {
		blocks.put(pos, block);
		return this;
	}

	/** Sets all blocks between two corners. */
	TestGround fill(Pos from, Pos to, Block block) {
		for (int x = from.x(); x <= to.x(); x++) {
			for (int y = from.y(); y <= to.y(); y++) {
				for (int z = from.z(); z <= to.z(); z++) set(x, y, z, block);
			}
		}
		return this;
	}

	/** Dragon's breath reaches whoever has the feet in one of these places. */
	TestGround breathing(Pos... places) {
		breath.addAll(List.of(places));
		return this;
	}

	/** Digs all that a step needs. */
	void dig(Step step) {
		for (Pos pos : step.dig()) set(pos, AIR);
	}

	@Override
	public Cell cell(int x, int y, int z) {
		return at(new Pos(x, y, z)).cell();
	}

	@Override
	public Fumes breath() {
		return breath.isEmpty() ? Fumes.NONE : breath::contains;
	}

	@Override
	public Material material(Pos p) {
		return at(p).material();
	}

	@Override
	public int blocks() {
		return carried;
	}

	private Block at(Pos p) {
		if (Math.abs(p.x()) > size || Math.abs(p.z()) > size) return UNLOADED;
		return blocks.getOrDefault(p, filling);
	}
}
