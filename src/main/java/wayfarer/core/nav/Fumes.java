package wayfarer.core.nav;

import java.util.List;

/** Where dragon's breath hurts a player for as long as they are in it. No way leads into it, but whoever is in it already gets out. */
@FunctionalInterface
public interface Fumes {
	/** Nowhere. */
	Fumes NONE = _ -> false;
	/** Why there is no way, for a player whom only this keeps from where they want to go. */
	String IN_THE_WAY = "dragon's breath is in the way";
	/** How the hint begins then. */
	String GOES_AWAY = "dragon's breath is gone after a while: ";

	/** Whether they are in it with the feet there. */
	boolean reach(Pos feet);

	/** Whether that step leads into it from outside. */
	default boolean bar(Pos from, Pos to) {
		return reach(to) && !reach(from);
	}

	/** Whether a step on that way does. */
	default boolean barAny(Pos from, List<Pos> way) {
		Pos last = from;
		for (Pos next : way) {
			if (bar(last, next)) return true;
			last = next;
		}
		return false;
	}
}
