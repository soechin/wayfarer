package wayfarer.client.building;

import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;

/** The numbers of the items that the last call of a tool has left lying around, so that the next one still picks them up. Client thread only. */
final class LeftItems {
	private final Set<Integer> numbers = new HashSet<>();
	/** Where that was. In another world the numbers stand for other things. */
	private WeakReference<Level> world = new WeakReference<>(null);

	/** Those in this world, to be changed by whoever works there. */
	Set<Integer> in(Level level) {
		if (!world.refersTo(level)) {
			world = new WeakReference<>(level);
			numbers.clear();
		}
		return numbers;
	}
}
