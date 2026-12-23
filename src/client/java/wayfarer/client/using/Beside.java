package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** What comes to a place through a click on the side of a block beside it, such as water. Client thread only. */
final class Beside {
	private Beside() {
	}

	/** The side of a block beside {@code pos} to click on, or null if the player sees none. */
	static BlockHitResult side(LocalPlayer player, Vec3 eye, BlockPos pos) {
		return Direction.stream().flatMap(way -> Sight.side(player, eye, pos.relative(way), way.getOpposite()).stream()).findFirst().orElse(null);
	}

	/** Whether what comes of a click there gets to {@code pos}. */
	static boolean leadsTo(BlockPos pos, BlockHitResult click) {
		return click.getType() == HitResult.Type.BLOCK && click.getBlockPos().relative(click.getDirection()).equals(pos);
	}

	/**
	 * What the rules have to know about the place at {@code pos}.
	 *
	 * @param taken whether what is there stays, so that nothing can come there
	 * @param then  what comes there
	 */
	static PlaceRules.Place place(LocalPlayer player, BlockPos pos, boolean taken, BlockState then) {
		return BlockSurroundings.place(player, pos, BlockSurroundings.id(then), taken, then, false, false, null);
	}

	/** Why nothing can or may come there, or null. */
	static ToolResult refusal(PlaceRules.Place place) {
		String rule = PlaceRules.refusal(place);
		return rule == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, rule, "pick another place");
	}
}
