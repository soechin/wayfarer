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
import wayfarer.client.world.Tools;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.function.Predicate;

/** What comes to a place through a click on the side of a block beside it, such as water or fire. Client thread only. */
final class Beside {
	private Beside() {
	}

	/**
	 * The side of a block beside {@code pos} to click on, or null if the player sees none.
	 *
	 * @param clickable whether a click on such a block does what it is for
	 */
	static BlockHitResult side(LocalPlayer player, Vec3 eye, BlockPos pos, Predicate<BlockState> clickable) {
		return Direction.stream().filter(way -> clickable.test(player.level().getBlockState(pos.relative(way))))
			.flatMap(way -> Sight.side(player, eye, pos.relative(way), way.getOpposite()).stream()).findFirst().orElse(null);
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
	 * @param holds whether it stays there
	 */
	static PlaceRules.Place place(LocalPlayer player, BlockPos pos, boolean taken, BlockState then, boolean holds) {
		return BlockSurroundings.place(player, pos, BlockSurroundings.id(then), taken, holds ? then : null, false, false, null, null);
	}

	/** Why nothing can or may come to the {@code place} at {@code pos}, or null. */
	static ToolResult refusal(LocalPlayer player, BlockPos pos, PlaceRules.Place place) {
		String rule = PlaceRules.refusal(place);
		return rule == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, rule, place.there() == null ? "pick another place"
			: "name the empty place beside it instead" + (Tools.mayBreak(player, pos) ? ", or break it first" : ""));
	}
}
