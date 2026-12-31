package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the AI is told of an animal that is tame, besides its kind.
 *
 * @param yours   whether it is known to belong to the player
 * @param sitting whether it sits
 * @param health  how much it has left
 * @param full    how much it has when it is not hurt
 */
public record TameAnimal(boolean yours, boolean sitting, float health, float full) {
	/** Such as {@code yours,sitting,health=12/40}. The health is there only for one of the player's own that is hurt, because the others are not theirs to heal. */
	public String text() {
		return Stream.of(yours ? "yours" : "tame", sitting ? "sitting" : null, yours && health < full ? "health=" + Kv.share(health, full) : null)
			.flatMap(Stream::ofNullable).collect(Collectors.joining(","));
	}
}
