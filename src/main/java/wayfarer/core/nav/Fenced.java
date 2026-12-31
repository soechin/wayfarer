package wayfarer.core.nav;

/** See {@link Grid#notOntoFences}. */
final class Fenced extends Changed {
	Fenced(Grid world) {
		super(world, world::cell);
	}

	@Override
	public double delay(Pos before, Pos place, Pos next) {
		boolean jumps = floor(next) - floor(place) > Body.STEP_HEIGHT;
		return jumps && cell(next.down(1)).kind() == Cell.Kind.AVOID ? Double.POSITIVE_INFINITY : super.delay(before, place, next);
	}
}
