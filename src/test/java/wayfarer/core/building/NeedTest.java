package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeedTest {
	@Test
	void eachKindIsCountedWithWhatIsLeftAndCarried() {
		assertEquals(List.of(new Need("stone", 3, 2, 1), new Need("glass", 1, 1, 0)),
			needs("glass at=0,65,0 stone at=0..2,64,0", Set.of(new Pos(0, 64, 0), new Pos(2, 64, 0), new Pos(0, 65, 0)), Map.of("stone", 1, "dirt", 9)));
	}

	@Test
	void whatTheSameItemPlacesIsOneKind() {
		assertEquals(List.of(new Need("torch", 3, 0, 5)),
			needs("torch at=0,64,0 wall_torch[facing=east] at=1,64,0 wall_torch[facing=west] at=2,64,0", Set.of(), Map.of("torch", 5)));
	}

	@Test
	void dirtAndGrassAreOneKind() {
		assertEquals(List.of(new Need("dirt", 2, 1, 7)), needs("grass_block at=0,64,0 dirt at=1,64,0", Set.of(new Pos(0, 64, 0)), Map.of("dirt", 3, "grass_block", 4)));
	}

	@Test
	void onlyWhatIsNotCarriedIsMissing() {
		assertEquals(2, new Need("stone", 9, 5, 3).missing());
		assertEquals(0, new Need("stone", 9, 5, 5).missing());
		assertEquals(0, new Need("stone", 9, 5, 64).missing());
	}

	private static List<Need> needs(String design, Set<Pos> left, Map<String, Integer> carried) {
		return Need.of(Blueprint.read(design).design().blocks(), left, id -> id.replace("wall_", ""), item -> carried.getOrDefault(item, 0));
	}
}
