package wayfarer.client.crafting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.BlockClick;

import java.util.Comparator;

/** Finds crafting tables that the player can use from where they stand. Client thread only. */
final class CraftingTables {
	private CraftingTables() {
	}

	/** The nearest one that the player sees and reaches, or null. */
	static BlockPos nearest(LocalPlayer player) {
		Vec3 eye = player.getEyePosition();
		// Vanilla: only this block opens the menu to craft with (CraftingMenu.stillValid).
		return BlockPos.betweenClosedStream(AABB.ofSize(eye, 0, 0, 0).inflate(player.blockInteractionRange()))
			.filter(pos -> player.level().getBlockState(pos).is(Blocks.CRAFTING_TABLE)).map(BlockPos::immutable)
			.sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(eye)))
			.filter(pos -> BlockClick.spot(player, pos) != null).findFirst().orElse(null);
	}
}
