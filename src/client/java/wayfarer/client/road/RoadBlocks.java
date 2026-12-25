package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.Carried;
import wayfarer.core.road.FloorBlocks;

import java.util.Optional;

/** What the player has with them to make a floor of. Client thread only. */
public final class RoadBlocks {
	private RoadBlocks() {
	}

	/** Id of the first of the {@link FloorBlocks} that the player carries, which is the one to place, if there is any. */
	public static Optional<String> first(LocalPlayer player) {
		return FloorBlocks.ALL.stream().filter(block -> Carried.count(player, Carried.item(block)) > 0).findFirst();
	}
}
