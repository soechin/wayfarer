package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenPlayer.Body;
import wayfarer.core.observe.SeenPlayer.Where;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeenPlayerTest {
	private static final Body WELL = new Body(20, 20, false);

	private static String line(Where where, Body body) {
		return SeenPlayer.lines(0.5, 64, 0.5, List.of(new SeenPlayer("Alex", where, body))).getFirst();
	}

	@Test
	void whoIsInSightHasAPlaceAndTheirHealth() {
		assertEquals("Alex pos=10,65,0 dir=e dist=10 health=20/20", line(new Where.At(10.5, 65, 0.5), WELL));
		assertEquals("Alex pos=0,64,-5 dir=n dist=5 health=7.5/20 sleeping=true", line(new Where.At(0.5, 64, -4.5), new Body(7.5F, 20, true)));
	}

	@Test
	void fartherAwayOnlyAsMuchAsTheServerTells() {
		assertEquals("Alex pos=100,70,0 dir=e dist=100", line(new Where.At(100, 70, 0), null));
		assertEquals("Alex near=-200,8 dir=w dist=201", line(new Where.Around(-200, 8), null));
		assertEquals("Alex dir=se far=true", line(new Where.Toward(3, 3), null));
		assertEquals("Alex where=unknown", line(new Where.Unknown(), null));
	}

	@Test
	void theNearestComesFirstAndWhoseDistanceIsUnknownLast() {
		List<SeenPlayer> players = List.of(new SeenPlayer("Gone", new Where.Unknown(), null), new SeenPlayer("Far", new Where.Toward(0, 1), null),
			new SeenPlayer("Chunk", new Where.Around(200, 0), null), new SeenPlayer("Below", new Where.At(0.5, 44, 0.5), WELL),
			new SeenPlayer("Beside", new Where.At(2.5, 64, 0.5), WELL), new SeenPlayer("Abroad", new Where.Unknown(), null));
		assertEquals(List.of("Beside", "Below", "Chunk", "Far", "Abroad", "Gone"),
			SeenPlayer.lines(0.5, 64, 0.5, players).stream().map(line -> line.substring(0, line.indexOf(' '))).toList());
	}

	@Test
	void whoIsInTheWayIsNamed() {
		assertEquals("Alex at 1,64,0 is in the way of dirt at 1,64,0", SeenPlayer.inTheWay("Alex at 1,64,0", "dirt at 1,64,0"));
		assertEquals("something is in the way of dirt at 1,64,0, such as a mob", SeenPlayer.inTheWay(null, "dirt at 1,64,0"));
	}
}
