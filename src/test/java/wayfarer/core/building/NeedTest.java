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
	void twoSlabsInOnePlaceAreTwo() {
		assertEquals(List.of(new Need("oak_slab", 5, 3, 1)), Need.of(Blueprint.read("oak_slab[type=double] at=0..1,64,0 oak_slab[type=top] at=2,64,0").design().blocks(),
			place -> 2 - place.x(), _ -> false, id -> id, _ -> 1));
	}

	@Test
	void onlyWhatIsNotCarriedIsMissing() {
		assertEquals(2, new Need("stone", 9, 5, 3).missing());
		assertEquals(0, new Need("stone", 9, 5, 5).missing());
		assertEquals(0, new Need("stone", 9, 5, 64).missing());
	}

	@Test
	void whatTheDesignStillTakesIsNotToSpare() {
		List<Need> needs = List.of(new Need("dirt", 9, 5, 7), new Need("cobblestone", 9, 5, 4), new Need("tuff", 9, 0, 3));
		assertEquals(0, Need.spare(needs, "cobblestone", 4), "fewer than it takes");
		assertEquals(3, Need.spare(needs, "tuff", 3), "it has all of them already");
		assertEquals(8, Need.spare(needs, "granite", 8), "it takes none");
	}

	@Test
	void ofDirtAndGrassTogetherTheRestIsToSpare() {
		List<Need> needs = List.of(new Need("dirt", 9, 5, 7));
		assertEquals(2, Need.spare(needs, "dirt", 4));
		assertEquals(1, Need.spare(needs, "dirt", 1), "the others are grass blocks");
	}

	@Test
	void whatIsThereAndOnlyToBeSetIsLeftButTakesNoItem() {
		List<Need> needs = Need.of(Blueprint.read("repeater[delay=4] at=0..2,64,0").design().blocks(), place -> place.x() > 0 ? 1 : 0, place -> place.x() == 1, id -> id, _ -> 1);
		assertEquals(List.of(new Need("repeater", 3, 2, 1, 1)), needs);
		assertEquals(0, needs.getFirst().missing());
		assertEquals(0, Need.spare(needs, "repeater", 1));
		assertEquals(1, Need.spare(List.of(new Need("repeater", 3, 1, 1, 1)), "repeater", 1));
	}

	private static List<Need> needs(String design, Set<Pos> left, Map<String, Integer> carried) {
		return Need.of(Blueprint.read(design).design().blocks(), place -> left.contains(place) ? 1 : 0, _ -> false, id -> id.replace("wall_", ""), item -> carried.getOrDefault(item, 0));
	}
}
