package wayfarer.core.nav;

/** A world that ends at some distance to each side. Well within that the steps are the same, so that a search in it takes little more than what is known already. */
final class Bounded extends Changed {
	private final Grid world;
	private final Pos low;
	private final Pos high;

	/** @param low the least x and z that belong to it, and {@code high} the greatest */
	Bounded(Grid world, Pos low, Pos high) {
		super(world, (x, y, z) -> isIn(x, z, low, high, 0) ? world.cell(x, y, z) : Cell.AVOID);
		this.world = world;
		this.low = low;
		this.high = high;
	}

	private static boolean isIn(int x, int z, Pos low, Pos high, int inside) {
		return x >= low.x() + inside && x <= high.x() - inside && z >= low.z() + inside && z <= high.z() - inside;
	}

	/** Whether nothing beyond the end matters for the steps from there. */
	private boolean isWithin(Pos from) {
		return isIn(from.x(), from.z(), low, high, Steps.ASIDE);
	}

	@Override
	public Steps steps(Pos from) {
		return isWithin(from) ? world.steps(from) : super.steps(from);
	}

	@Override
	public Grid andBack() {
		Grid back = world.andBack();
		return new Back(this) {
			@Override
			public Steps steps(Pos from) {
				return isWithin(from) ? back.steps(from) : super.steps(from);
			}
		};
	}
}
