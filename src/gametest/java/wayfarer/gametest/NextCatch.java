package wayfarer.gametest;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** What the player is going to catch in a scenario. */
public final class NextCatch {
	private static final Queue<ItemStack> NEXT = new ConcurrentLinkedQueue<>();

	private NextCatch() {
	}

	/** From now on these are caught, one after the other, and then what chance brings. */
	static void set(ItemStack... stacks) {
		NEXT.clear();
		NEXT.addAll(List.of(stacks));
	}

	/** The next one, or what chance has brought when there is none. */
	public static ObjectArrayList<ItemStack> instead(ObjectArrayList<ItemStack> random) {
		ItemStack next = NEXT.poll();
		return next == null ? random : ObjectArrayList.of(next);
	}
}
