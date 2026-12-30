package wayfarer.client.penning;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Nearby;

import java.util.Comparator;
import java.util.List;

/** The leads that lie around the player, so that a call can tell at the end where its own one lies. Client thread only. */
final class Leads {
	private final LocalPlayer player;
	private final List<ItemEntity> before;

	Leads(LocalPlayer player) {
		this.player = player;
		before = around(player);
	}

	private static List<ItemEntity> around(LocalPlayer player) {
		return player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(Nearby.RADIUS), item -> item.getItem().is(Items.LEAD)).stream()
			.sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
	}

	/** Where the nearest one lies that did not lie there before, or null. */
	String fallen() {
		return around(player).stream().filter(item -> !before.contains(item)).findFirst().map(Leads::text).orElse(null);
	}

	/** Where the nearest one lies now, or null. */
	static String nearest(LocalPlayer player) {
		return around(player).stream().findFirst().map(Leads::text).orElse(null);
	}

	private static String text(ItemEntity item) {
		return BlockSurroundings.text(item.blockPosition());
	}
}
