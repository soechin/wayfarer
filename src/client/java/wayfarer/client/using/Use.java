package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/** What a sneaking player does with one kind of item to change a place. Client thread only. */
interface Use {
	/**
	 * Where to look to use the item, or why that is not possible.
	 *
	 * @param at      the point to look at, or null, also while a mob is in the way
	 * @param refused the reply when it is not possible, or null
	 */
	record Aim(Vec3 at, ToolResult refused) {
		static Aim no(ToolResult refused) {
			return new Aim(null, refused);
		}
	}

	/** Where to look to use the item on the place at {@code pos}, or why the player cannot or may not. */
	Aim aim(LocalPlayer player, BlockPos pos);

	/**
	 * Presses the use key in the coming tick, if as the player looks now that changes the place at {@code pos} and no other; answers
	 * whether it does.
	 */
	boolean press(LocalPlayer player, BlockPos pos);

	/**
	 * Adds to the reply what has come of it.
	 *
	 * @param before what was in the place before
	 * @param now    what was there when the server answered
	 */
	void tell(Kv reply, LocalPlayer player, BlockState before, BlockState now);
}
