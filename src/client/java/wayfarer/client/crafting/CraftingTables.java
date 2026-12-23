package wayfarer.client.crafting;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.Sight;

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
			.filter(pos -> spot(player, pos) != null).findFirst().orElse(null);
	}

	/** A point on it to click on, or null if the player cannot see or reach any. */
	static BlockHitResult spot(LocalPlayer player, BlockPos table) {
		return Direction.stream().flatMap(side -> Sight.side(player, player.getEyePosition(), table, side).stream()).findFirst().orElse(null);
	}
}
