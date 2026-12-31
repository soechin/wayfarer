package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.SpawnLight.Dark;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DarkPlacesTest {
	private static final int TORCH = 14;
	private static final Box AREA = Box.between(-20, 60, -20, 100, 70, 20);
	private static final String BEGIN = "OK from=-20,60,-20 to=100,70,20";

	private final DarkPlaces found = new DarkPlaces(new Pos(0, 64, 0), TORCH);

	@Test
	void whereNothingIsDarkThereIsNone() {
		assertEquals(BEGIN + " none=true", found.describe(AREA));
	}

	@Test
	void whatIsBrightEnoughIsNotTold() {
		found.add(new Pos(1, 64, 0), Dark.NEVER);
		assertEquals(BEGIN + " none=true", found.describe(AREA));
	}

	@Test
	void whatIsAlwaysDarkComesFirst() {
		found.add(new Pos(1, 64, 0), Dark.AT_NIGHT);
		found.add(new Pos(0, 62, 9), Dark.ALWAYS);
		assertEquals(BEGIN + "\n- dark_always pos=0,62,9 dir=s dist=9\n- dark_at_night pos=1,64,0 dir=e dist=1", found.describe(AREA));
	}

	@Test
	void whatIsNotKnownIsSaidWithAndWithoutAPlace() {
		found.unknown();
		assertEquals(BEGIN + " partly_loaded=true none=true hint=\"the light in a part of the box is still unknown: go closer with goto, then call find_dark_places again\"", found.describe(AREA));
		found.add(new Pos(1, 64, 0), Dark.ALWAYS);
		assertEquals(BEGIN + " partly_loaded=true hint=\"the light in a part of the box is still unknown: go closer with goto, then call find_dark_places again\"\n- dark_always pos=1,64,0 dir=e dist=1", found.describe(AREA));
	}

	@Test
	void whatATorchAtOneWouldLightIsOnlyCounted() {
		for (int x = 30; x >= 0; x--) found.add(new Pos(x, 64, 0), Dark.ALWAYS);
		assertEquals(BEGIN + "\n- dark_always n=31 pos=0,64,0 dir=here dist=0 others=14,64,0;28,64,0", found.describe(AREA));
	}

	@Test
	void lightGoesAsFarUpAsToTheSide() {
		found.add(new Pos(0, 64, 0), Dark.ALWAYS);
		found.add(new Pos(4, 69, 4), Dark.ALWAYS);
		found.add(new Pos(4, 70, 4), Dark.ALWAYS);
		assertEquals(BEGIN + "\n- dark_always n=3 pos=0,64,0 dir=here dist=0 others=4,70,4", found.describe(AREA));
	}

	@Test
	void ofALongCaveOnlyTheNearestAreNamed() {
		for (int x = 0; x <= 100; x++) found.add(new Pos(x, 64, 0), Dark.ALWAYS);
		assertEquals(BEGIN + "\n- dark_always n=101 pos=0,64,0 dir=here dist=0 others=14,64,0;28,64,0;42,64,0;56,64,0;70,64,0", found.describe(AREA));
	}
}
