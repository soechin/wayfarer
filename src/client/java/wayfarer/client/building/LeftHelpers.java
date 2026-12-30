package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.BlockLines;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The helper blocks that a call which digs has left because something ended it at once, such as the user who paused the AI. The next one there takes them
 * away. Otherwise the player would stay up on a pillar from which nobody knows a way down. Client thread only.
 */
public final class LeftHelpers {
	/** Each with its id. */
	private final Map<Pos, String> blocks = new HashMap<>();
	/** Where that was. In another world the places are others. */
	private WeakReference<Level> world = new WeakReference<>(null);

	/** Those that a player who works in that box stood on, or on which this one stands now, each with its id. */
	Map<Pos, String> at(LocalPlayer player, Box box) {
		if (!world.refersTo(player.level())) {
			world = new WeakReference<>(player.level());
			blocks.clear();
		}
		int reach = (int) Math.ceil(player.blockInteractionRange());
		Pos here = BlockSurroundings.pos(player.blockPosition());
		return blocks.entrySet().stream().filter(block -> {
			Pos at = block.getKey();
			boolean near = at.x() >= box.x1() - reach && at.x() <= box.x2() + reach && at.z() >= box.z1() - reach && at.z() <= box.z2() + reach;
			return near || at.x() == here.x() && at.z() == here.z();
		}).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	/**
	 * Takes note of what is there at the end of a call.
	 *
	 * @param gone  which of these it has taken away
	 * @param there those that it has not taken away of its own
	 */
	void keep(Collection<Pos> gone, List<BlockLines.Block> there) {
		gone.forEach(blocks::remove);
		there.forEach(block -> blocks.put(block.pos(), block.kind()));
	}
}
