package wayfarer.core.nav;

import java.util.function.Function;

/** See {@link Grid#andBack}. */
final class Back extends Changed {
	private final Function<Pos, Steps> shared;

	Back(Grid world) {
		this(world, _ -> null);
	}

	/** @param shared tells the steps that are known already, or null for those that are not */
	Back(Grid world, Function<Pos, Steps> shared) {
		super(world, world::cell);
		this.shared = shared;
	}

	@Override
	Steps shared(Pos from) {
		return shared.apply(from);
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
