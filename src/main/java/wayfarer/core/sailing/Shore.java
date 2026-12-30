package wayfarer.core.sailing;

import wayfarer.core.going.PartWay;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;

import java.util.Objects;
import java.util.stream.Stream;

/** Where somebody gets out of a boat. */
final class Shore {
	private Shore() {
	}

	/**
	 * The place onto which they get out of a boat that floats beside that block, or null when there is none where a walk may end. Vanilla: that is a floor from the
	 * bottom of the water block up to just below two blocks above it ({@code AbstractBoat.getDismountLocationForPassenger}). On a bank that is a whole block higher
	 * than the water they would end up on top of the boat instead.
	 *
	 * @param block beside the water, at its height
	 */
	static Pos beside(Grid land, Pos block) {
		return Stream.of(block.up(1), block).map(land::place).filter(Objects::nonNull).findFirst().map(Place::pos)
			.filter(place -> land.standable(place) && PartWay.mayStop(land, place)).orElse(null);
	}
}
