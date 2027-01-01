package wayfarer.core.nav;

/** See {@link Grid#andBack}. */
class Back extends Changed {
	Back(Grid world) {
		super(world, world::cell);
	}

	@Override
	public boolean allows(Pos place, Pos next) {
		return super.allows(place, next) && (swims(place) || Moves.canClimb(place(next), place(place)));
	}

	/** Farther down than that they do not go, so there is no need to look there. */
	@Override
	public int mostDrop() {
		return Body.MAX_DROP;
	}
}
