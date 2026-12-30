package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * One kind of what is around a place: how many there are, and where the nearest few of them are. It keeps only those few, so that
 * there can be hundreds of thousands, as of a kind of block.
 */
public final class KindNearby {
	/** @param distance squared, which gives the same order */
	private record Spot(double x, double y, double z, double distance) {
		String pos() {
			return Coords.block(x, y, z);
		}
	}

	private final String kind;
	private final double x;
	private final double y;
	private final double z;
	private int count;
	/** Nearest first, at most {@link NearbyList#MAX_EACH}. */
	private final List<Spot> nearest = new ArrayList<>();

	/** None yet, as seen from (x, y, z). */
	public KindNearby(String kind, double x, double y, double z) {
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/** Takes in {@code count} of them at one position. Of those at the same distance, the first one stays first. */
	public void add(int count, double x, double y, double z) {
		this.count += count;
		double dx = x - this.x, dy = y - this.y, dz = z - this.z;
		double distance = dx * dx + dy * dy + dz * dz;
		int place = nearest.size();
		while (place > 0 && nearest.get(place - 1).distance() > distance) place--;
		if (place == NearbyList.MAX_EACH) return;
		if (nearest.size() == NearbyList.MAX_EACH) nearest.removeLast();
		nearest.add(place, new Spot(x, y, z, distance));
	}

	/** Counts others whose positions nobody has to know. */
	void more(int count) {
		this.count += count;
	}

	public String kind() {
		return kind;
	}

	/** Whether there is not a single one. */
	public boolean none() {
		return nearest.isEmpty();
	}

	/** How far away the nearest one is, if there is one. */
	double distance() {
		return Math.sqrt(nearest.getFirst().distance());
	}

	/** Such as {@code pig n=2 pos=15,64,-5 dir=e dist=3 others=20,64,-5}, if there is one. */
	String line() {
		Spot first = nearest.getFirst();
		return Kv.of(kind)
			.put("n", count > 1 ? count : null)
			.put("pos", first.pos())
			.put("dir", Compass.toward(first.x() - x, first.z() - z))
			.put("dist", Math.round(distance()))
			.put("others", nearest.size() > 1 ? nearest.stream().skip(1).map(Spot::pos).collect(Collectors.joining(";")) : null).toString();
	}
}
