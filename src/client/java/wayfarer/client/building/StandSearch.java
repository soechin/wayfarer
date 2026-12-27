package wayfarer.client.building;

import wayfarer.client.building.Stands.Stand;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Looks for a place to stand in one way after the other until one of them finds some, a part of it at a time. Client thread only. */
final class StandSearch {
	/** One way to look for it. */
	interface Way {
		/**
		 * Goes on; answers whether it is over.
		 *
		 * @param hasTime asked again and again whether to go on
		 */
		boolean goOn(BooleanSupplier hasTime);

		/** The place that it has found, or null. */
		Stand found();
	}

	private final Deque<Supplier<? extends Way>> ways;
	private Way now;
	private Stand stand;

	/** @param ways each is begun only when those before it have found nothing */
	StandSearch(List<? extends Supplier<? extends Way>> ways) {
		this.ways = new ArrayDeque<>(ways);
	}

	/** Goes on with it; answers whether it is over. */
	boolean goOn(BooleanSupplier hasTime) {
		while (stand == null && (now != null || !ways.isEmpty())) {
			if (now == null) now = ways.remove().get();
			if (!now.goOn(hasTime)) return false;
			stand = now.found();
			now = null;
		}
		return true;
	}

	/** What it has found once it is over, or null when there is no such place. */
	Stand stand() {
		return stand;
	}
}
