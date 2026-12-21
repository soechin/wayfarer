package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.MobList.Mob;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static wayfarer.core.observe.MobList.Kind.HOSTILE;
import static wayfarer.core.observe.MobList.Kind.PASSIVE;

class MobListTest {
	@Test
	void noMobsNoLines() {
		assertEquals(List.of(), MobList.lines(0, 64, 0, List.of()));
	}

	@Test
	void oneLinePerSpeciesWithTheNearest() {
		List<String> lines = MobList.lines(0.5, 64, 0.5, List.of(
			new Mob("pig", PASSIVE, 8.5, 64, 0.5),
			new Mob("pig", PASSIVE, 3.5, 64, 0.5),
			new Mob("cow", PASSIVE, 0.5, 64, -5.5)));
		assertEquals(List.of(
			"passive species=pig n=2 pos=3,64,0 dir=e dist=3",
			"passive species=cow pos=0,64,-6 dir=n dist=6"), lines);
	}

	@Test
	void hostileComesFirstEvenWhenFarther() {
		List<String> lines = MobList.lines(0, 64, 0, List.of(
			new Mob("sheep", PASSIVE, 1, 64, 0),
			new Mob("zombie", HOSTILE, -10, 66, 10)));
		assertEquals(List.of(
			"hostile species=zombie pos=-10,66,10 dir=sw dist=14",
			"passive species=sheep pos=1,64,0 dir=e dist=1"), lines);
	}

	@Test
	void sameKindSameDistanceGoesByName() {
		List<String> lines = MobList.lines(0, 64, 0, List.of(
			new Mob("pig", PASSIVE, 2, 64, 0),
			new Mob("cow", PASSIVE, -2, 64, 0)));
		assertEquals("passive species=cow pos=-2,64,0 dir=w dist=2", lines.getFirst());
	}

	@Test
	void speciesBeyondTheLimitAreCounted() {
		List<Mob> mobs = new ArrayList<>();
		for (int i = 0; i < MobList.MAX_SPECIES + 2; i++) mobs.add(new Mob("mob" + i, PASSIVE, i + 1, 64, 0));
		List<String> lines = MobList.lines(0, 64, 0, mobs);
		assertEquals(MobList.MAX_SPECIES + 1, lines.size());
		assertEquals("passive species=mob0 pos=1,64,0 dir=e dist=1", lines.getFirst());
		assertEquals("more species=2", lines.getLast());
	}
}
