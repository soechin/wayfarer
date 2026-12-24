package wayfarer.core.observe;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** How a block and its state are written where many blocks are listed: as short as a command needs it, {@code wheat[age=7]}. */
public final class BlockKind {
	/**
	 * What a player neither sees nor needs. Vanilla {@code LeavesBlock.DISTANCE} and {@code ScaffoldingBlock.DISTANCE}: how far it is to the
	 * log or to the support, which would make up to 7 kinds of the leaves of one tree.
	 */
	private static final Set<String> UNTOLD = Set.of("distance");

	private BlockKind() {
	}

	/**
	 * The id, and those properties that are not as usual.
	 *
	 * @param state the properties of the block, with their values
	 * @param usual those of the same block when nothing is said about them, as in a command
	 */
	public static String text(String id, Map<String, String> state, Map<String, String> usual) {
		String told = state.entrySet().stream()
			.filter(property -> !UNTOLD.contains(property.getKey()) && !property.getValue().equals(usual.get(property.getKey())))
			.map(property -> property.getKey() + "=" + property.getValue()).collect(Collectors.joining(","));
		return told.isEmpty() ? id : id + "[" + told + "]";
	}
}
