package wayfarer.core.farming;

import java.util.EnumMap;
import java.util.Map;

/** Counts what the server has confirmed in one call. */
public final class Tally {
	private final Map<Crop, Integer> harvested = new EnumMap<>(Crop.class);
	private final Map<Crop, Integer> planted = new EnumMap<>(Crop.class);
	private int tilled;

	public void harvested(Crop crop) {
		harvested.merge(crop, 1, Integer::sum);
	}

	public void planted(Crop crop) {
		planted.merge(crop, 1, Integer::sum);
	}

	public void tilled() {
		tilled++;
	}

	int harvestedOf(Crop crop) {
		return harvested.getOrDefault(crop, 0);
	}

	int plantedOf(Crop crop) {
		return planted.getOrDefault(crop, 0);
	}

	boolean isNothing() {
		return harvested.isEmpty() && planted.isEmpty() && tilled == 0;
	}

	/** Such as {@code harvested=4 planted=3 tilled=0}. */
	String text() {
		return "harvested=" + sum(harvested) + " planted=" + sum(planted) + " tilled=" + tilled;
	}

	private static int sum(Map<Crop, Integer> counts) {
		return counts.values().stream().mapToInt(Integer::intValue).sum();
	}
}
