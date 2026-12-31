package wayfarer.client.farming;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.FieldArea;
import wayfarer.core.farming.Wish;
import wayfarer.core.nav.Pos;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** What a call has harvested and left undone, so that the next one goes on with it, also when something has ended the first in the middle. Client thread only. */
final class Unfinished {
	/**
	 * Design choice: what appears so soon after the end of a call that was breaking a crop or grass was dropped by that. The server may hear only then that it is broken.
	 * Cost: what the AI throws away as fast as that is picked up again.
	 */
	private static final int LATE = WaitLimits.REACTION;

	private final Map<Pos, Crop> owed = new HashMap<>();
	/** The numbers of the items that the last call has left there. */
	private final Set<Integer> lying = new HashSet<>();
	/** For how many ticks the player had been there at its end, or -1 when nothing more drops because of it. */
	private int ended = -1;
	/** Where that was. */
	private WeakReference<Level> world = new WeakReference<>(null);

	/** At the beginning of a call: forgets what this one does not go on with. */
	void begin(LocalPlayer player, FieldArea area, Wish wish) {
		if (!world.refersTo(player.level())) {
			world = new WeakReference<>(player.level());
			owed.clear();
			lying.clear();
		}
		forgetPlanted(player.level());
		area.ground().blocks().filter(owed::containsKey).filter(ground -> !wish.goesOnWith(hasSeeds(player, owed.get(ground)))).forEach(owed::remove);
	}

	/** What was harvested in each place, by its ground, and has not been planted again yet. Who works on the field changes it. */
	Map<Pos, Crop> owed() {
		return owed;
	}

	/** At the beginning of a call: those of the items with these numbers that the last one has left there, or that have dropped because of it since then. */
	Set<Integer> takeOver(LocalPlayer player, Set<Integer> there) {
		if (ended >= 0) there.stream().filter(item -> isLate(player, player.level().getEntity(item))).forEach(lying::add);
		ended = -1;
		return Set.copyOf(lying);
	}

	private boolean isLate(LocalPlayer player, Entity item) {
		// Vanilla counts the ticks of both in the same way (Entity.tickCount), so the difference tells when the item has appeared.
		int appeared = player.tickCount - item.tickCount;
		return appeared >= ended && appeared <= ended + LATE;
	}

	/**
	 * @param there    the numbers of the items that the call leaves there
	 * @param breaking whether it ends while something may still drop from a crop or grass
	 */
	void end(LocalPlayer player, Set<Integer> there, boolean breaking) {
		// What the player was about to harvest may stand there still.
		forgetPlanted(player.level());
		lying.clear();
		lying.addAll(there);
		ended = breaking ? player.tickCount : -1;
	}

	private void forgetPlanted(Level level) {
		owed.keySet().removeIf(ground -> Crop.ofBlock(BlockSurroundings.id(level.getBlockState(BlockSurroundings.at(ground.up(1))))) != null);
	}

	private static boolean hasSeeds(LocalPlayer player, Crop crop) {
		return Carried.toPlace(player, Carried.item(crop.seed())) > 0;
	}
}
