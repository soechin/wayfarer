package wayfarer.core.nav;

/** A world with some blocks instead of others. All else that is to be known of it stays as it is. */
class Changed implements Grid {
	private final Grid world;
	private final Cells cells;

	Changed(Grid world, Cells cells) {
		this.world = world;
		this.cells = cells;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		return cells.cell(x, y, z);
	}

	/** The steps from there when they are known to be the same as in another world that remembers them, otherwise null. */
	Steps shared(Pos from) {
		return null;
	}

	static Steps shared(Grid world, Pos from) {
		return world instanceof Changed changed ? changed.shared(from) : null;
	}

	@Override
	public Steps steps(Pos from) {
		Steps elsewhere = shared(from);
		return elsewhere == null ? Steps.of(this, from) : elsewhere;
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return world.hurts(x, y, z);
	}

	@Override
	public Fumes breath() {
		return world.breath();
	}

	@Override
	public boolean canEndAt(Pos place) {
		return world.canEndAt(place);
	}

	@Override
	public boolean allows(Pos place, Pos next) {
		return world.allows(place, next);
	}

	@Override
	public double delay(Pos before, Pos place, Pos next) {
		return world.delay(before, place, next);
	}

	@Override
	public int mostLift() {
		return world.mostLift();
	}

	@Override
	public double lift(Pos foot, int blocks) {
		return world.lift(foot, blocks);
	}

	@Override
	public int mostDrop() {
		return world.mostDrop();
	}

	@Override
	public boolean sparesHealth() {
		return world.sparesHealth();
	}
}
