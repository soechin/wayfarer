package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.Comparator;
import java.util.List;

/**
 * Another player in the game, as far as this one knows where they are.
 *
 * @param name  as {@code ForeignText.word} writes it
 * @param where what is known of the place
 * @param body  how they are, or null when they are too far away to see that
 */
public record SeenPlayer(String name, Where where, Body body) {
	/** What is known of the place of another player. */
	public sealed interface Where {
		/** Their very place. */
		record At(double x, double y, double z) implements Where {
		}

		/** The middle of the chunk that they are in, which is as much as the server tells from farther away. */
		record Around(double x, double z) implements Where {
		}

		/** Only in which direction they are, as a vector of any length. */
		record Toward(double dx, double dz) implements Where {
		}

		/** Nothing, such as when they are in another dimension. */
		record Unknown() implements Where {
		}
	}

	/** @param sleeping whether they lie in a bed */
	public record Body(float health, float maxHealth, boolean sleeping) {
	}

	/**
	 * Why something does not work that somebody stands in front of, or where somebody stands.
	 *
	 * @param who  the name of another player with where they are, or null when it is not known to be one
	 * @param what what does not work
	 */
	public static String inTheWay(String who, String what) {
		return who == null ? "something is in the way of " + what + ", such as a mob" : who + " is in the way of " + what;
	}

	/** One line for each as seen from (x, y, z), nearest first, and those without a distance last. */
	public static List<String> lines(double x, double y, double z, List<SeenPlayer> players) {
		return players.stream().sorted(Comparator.comparingDouble((SeenPlayer one) -> one.distance(x, y, z)).thenComparing(SeenPlayer::name))
			.map(one -> one.seenFrom(Kv.of(one.name), x, y, z).toString()).toList();
	}

	private double distance(double x, double y, double z) {
		return switch (where) {
			case Where.At at -> Math.hypot(Math.hypot(at.x() - x, at.z() - z), at.y() - y);
			case Where.Around around -> Math.hypot(around.x() - x, around.z() - z);
			case Where.Toward _ -> Double.MAX_VALUE;
			case Where.Unknown _ -> Double.POSITIVE_INFINITY;
		};
	}

	/** Adds to the line where they are as seen from (x, y, z), and how they are, such as {@code pos=10,64,5 dir=ne dist=12 health=20/20}. */
	public Kv seenFrom(Kv line, double x, double y, double z) {
		switch (where) {
			case Where.At at -> line.put("pos", Coords.block(at.x(), at.y(), at.z())).put("dir", Compass.toward(at.x() - x, at.z() - z))
				.put("dist", Math.round(distance(x, y, z)));
			case Where.Around around -> line.put("near", (long) Math.floor(around.x()) + "," + (long) Math.floor(around.z()))
				.put("dir", Compass.toward(around.x() - x, around.z() - z)).put("dist", Math.round(distance(x, y, z)));
			case Where.Toward toward -> line.put("dir", Compass.toward(toward.dx(), toward.dz())).put("far", true);
			case Where.Unknown _ -> line.put("where", "unknown");
		}
		if (body != null) line.put("health", Kv.share(body.health(), body.maxHealth())).put("sleeping", body.sleeping() ? true : null);
		return line;
	}
}
