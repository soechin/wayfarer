package wayfarer.core.mining;

import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Drawn ground: from y=0 down it is of the kind, and above it is air, except in the places set here. */
class TestRock implements Rock {
	private final Map<Pos, Spot> spots = new HashMap<>();
	private final Set<Pos> caveFloors = new HashSet<>();

	/** Sets all places between these two corners. */
	TestRock set(Pos low, Pos high, Spot spot) {
		for (int x = low.x(); x <= high.x(); x++) {
			for (int y = low.y(); y <= high.y(); y++) {
				for (int z = low.z(); z <= high.z(); z++) spots.put(new Pos(x, y, z), spot);
			}
		}
		return this;
	}

	TestRock set(Pos pos, Spot spot) {
		return set(pos, pos, spot);
	}

	TestRock caveFloor(Pos pos) {
		caveFloors.add(pos);
		return this;
	}

	@Override
	public Spot spot(Pos pos) {
		return spots.getOrDefault(pos, pos.y() > 0 ? Spot.FREE : Spot.WANTED);
	}

	@Override
	public boolean isKind(Pos pos) {
		return spot(pos) == Spot.WANTED;
	}

	@Override
	public boolean isFloor(Pos pos) {
		return spot(pos) != Spot.FREE;
	}

	@Override
	public boolean isCaveFloor(Pos pos) {
		return caveFloors.contains(pos);
	}
}
