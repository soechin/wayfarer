package wayfarer.core.nav;

/** See {@link Grid#andBack}. */
class Back extends Changed {
	Back(Grid world) {
		super(world, world::cell);
	}

	@Override
	public double delay(Pos before, Pos place, Pos next) {
		return swims(place) || Moves.canClimb(place(next), place(place)) ? super.delay(before, place, next) : Double.POSITIVE_INFINITY;
	}

	/** Farther down than that they do not go, so there is no need to look there. */
	@Override
	public int mostDrop() {
		return Body.MAX_DROP;
	}
}
