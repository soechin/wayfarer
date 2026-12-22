package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.MobList.Mob;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobListTest {
	@Test
	void noMobsNoLines() {
		assertEquals(List.of(), MobList.lines(0, 64, 0, List.of()));
	}

	@Test
	void oneLinePerSpeciesWithTheNearest() {
		List<String> lines = MobList.lines(0.5, 64, 0.5, List.of(
			new Mob("pig", 8.5, 64, 0.5),
			new Mob("pig", 3.5, 64, 0.5),
			new Mob("cow", 0.5, 64, -5.5)));
		assertEquals(List.of(
			"pig n=2 pos=3,64,0 dir=e dist=3",
			"cow pos=0,64,-6 dir=n dist=6"), lines);
	}

	@Test
	void nearerSpeciesComeFirst() {
		List<String> lines = MobList.lines(0, 64, 0, List.of(
			new Mob("zombie", -10, 66, 10),
			new Mob("sheep", 1, 64, 0)));
		assertEquals(List.of(
			"sheep pos=1,64,0 dir=e dist=1",
			"zombie pos=-10,66,10 dir=sw dist=14"), lines);
	}

	@Test
	void heightCountsInTheDistance() {
		List<String> lines = MobList.lines(0, 64, 0, List.of(
			new Mob("bat", 0, 70, 0),
			new Mob("sheep", 3, 64, 0)));
		assertEquals(List.of(
			"sheep pos=3,64,0 dir=e dist=3",
			"bat pos=0,70,0 dir=here dist=6"), lines);
	}

	@Test
	void sameDistanceGoesByName() {
		List<String> lines = MobList.lines(0, 64, 0, List.of(
			new Mob("pig", 2, 64, 0),
			new Mob("cow", -2, 64, 0)));
		assertEquals("cow pos=-2,64,0 dir=w dist=2", lines.getFirst());
	}

	@Test
	void nothingIsCountedWhenEverySpeciesFits() {
		List<Mob> mobs = new ArrayList<>();
		for (int i = 0; i < MobList.MAX_SPECIES; i++) mobs.add(new Mob("mob" + i, i + 1, 64, 0));
		assertEquals(MobList.MAX_SPECIES, MobList.lines(0, 64, 0, mobs).size());
	}

	@Test
	void speciesBeyondTheLimitAreCounted() {
		List<Mob> mobs = new ArrayList<>();
		for (int i = 0; i < MobList.MAX_SPECIES + 2; i++) mobs.add(new Mob("mob" + i, i + 1, 64, 0));
		List<String> lines = MobList.lines(0, 64, 0, mobs);
		assertEquals(MobList.MAX_SPECIES + 1, lines.size());
		assertEquals("mob0 pos=1,64,0 dir=e dist=1", lines.getFirst());
		assertEquals("more species=2", lines.getLast());
	}
}
