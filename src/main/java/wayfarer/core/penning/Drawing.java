package wayfarer.core.penning;

import wayfarer.core.nav.Pos;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * How the lead draws an animal outside of a pen right up to the closed gate while the player stands in the pen.
 *
 * @param around the places outside that it finds a way to, none when it stands in none
 * @param taut   from which distance on the lead is taut: then the animal no longer looks for a way but is pulled
 */
public record Drawing(Enclosure pen, Gate gate, List<Pos> around, double taut) {
	/**
	 * Where the player stands in the pen for that, null when the animal comes to the gate from nowhere. Of these places, those near the middle line of the gate
	 * are better, so that it keeps to that when it goes on, and then those far from the gate, so that it comes all the way.
	 *
	 * @param sees whether they can open the gate from there
	 */
	public Pos place(Footprint animal, Predicate<Pos> sees) {
		return pen.places().stream().filter(p -> gate.pos().distance(p) >= Enclosure.FOLLOWS && gate.outside().distance(p) <= taut && animal.distance(p) <= taut)
			.sorted(best()).filter(p -> gate.isAt(rest(animal, p)) && sees.test(p)).findFirst().orElse(null);
	}

	/** Whether there is such a place once the player has gone in alone, through the gate that they stand before now. */
	public boolean works(Footprint animal) {
		return place(rest(animal, gate.inside()), _ -> true) != null;
	}

	/**
	 * Where the player leads the animal first when that is not so, such as when it stands around a corner of the fence: as far straight away from the gate as the
	 * lead is slack, so that it stands before the gate and not beside the fence when they come back. Null when it would not come from there either.
	 */
	public Pos leadingPlace(Footprint animal) {
		return around.stream().filter(p -> gate.depth(p.x() + 0.5, p.z() + 0.5) < 0 && gate.outside().distance(p) <= taut).sorted(best())
			.filter(p -> works(rest(rest(animal, p), gate.outside()))).findFirst().orElse(null);
	}

	/** Near the middle line of the gate, and then far from it. */
	private Comparator<Pos> best() {
		return Comparator.comparing((Pos p) -> Enclosure.beside(gate, p)).thenComparing(p -> -gate.pos().distance(p)).thenComparing(Pos.UPWARD);
	}

	/**
	 * Where the animal comes to rest while the player stays in that place. Vanilla: it walks to the first place that is right beside the block toward which it
	 * goes, or to the one nearest to that when it does not get there ({@code PathFinder.findPath}), which can be on another side of the pen than the gate. From
	 * there it looks for the next such block. It is where it is when it stands in none of the places, as in a jump.
	 */
	private Footprint rest(Footprint animal, Pos player) {
		Footprint at = animal;
		// More steps than there are places would lead it in a circle.
		for (Pos _ : around) {
			Pos here = around.stream().min(Comparator.comparingDouble(at.block()::straight)).orElseThrow();
			Pos to = Enclosure.toward(at.x(), at.z(), here.y(), player);
			if (here.stepsToColumn(to) < Enclosure.COMES_ON) return at;
			Pos next = around.stream().min(Comparator.comparingDouble((Pos p) -> p.stepsToColumn(to) < Enclosure.COMES_ON ? 0 : to.straight(p))
				.thenComparing(here::straight)).orElseThrow();
			if (next.equals(here)) return at;
			at = at.stoppedIn(next);
		}
		return at;
	}
}
