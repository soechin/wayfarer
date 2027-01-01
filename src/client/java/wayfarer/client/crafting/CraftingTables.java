package wayfarer.client.crafting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.BlockClick;
import wayfarer.client.world.BlockSearch;
import wayfarer.core.going.Approach;

import java.util.Comparator;
import java.util.List;

/** Finds crafting tables that the player can use. Client thread only. */
final class CraftingTables {
	/** As far as one call walks to one. Cost: the hand would get to one that is up to 4 blocks farther away. */
	static final int RADIUS = Approach.MOST_BLOCKS;

	private CraftingTables() {
	}

	/** All that are at most {@link #RADIUS} blocks away, the nearest first. */
	static List<BlockPos> around(LocalPlayer player) {
		Vec3 eye = player.getEyePosition();
		// Vanilla: only this block opens the menu to craft with (CraftingMenu.stillValid).
		return BlockSearch.all(player.level(), player.blockPosition(), RADIUS, state -> state.is(Blocks.CRAFTING_TABLE)).stream()
			.sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(eye))).toList();
	}

	/** The nearest of these that the player sees and reaches from where they stand, or null. */
	static BlockPos nearest(LocalPlayer player, List<BlockPos> tables) {
		Vec3 eye = player.getEyePosition();
		// Nobody reaches one whose middle is farther away, and a look to each would take long.
		return tables.stream().filter(pos -> pos.closerToCenterThan(eye, player.blockInteractionRange() + 1))
			.sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(eye))).filter(pos -> BlockClick.spot(player, pos) != null).findFirst().orElse(null);
	}
}
