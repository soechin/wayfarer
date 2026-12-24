package wayfarer.client.switching;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import wayfarer.client.mixin.TrapDoorInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;
import wayfarer.core.switching.SwitchRules.Kind;

/** Tells which blocks a click switches, and what state they are in. Vanilla: {@code useWithoutItem} of each of them. */
final class Switches {
	private Switches() {
	}

	/** The block as the rules see it, or null when a click does not switch it. */
	static Block read(BlockState state, BlockPos pos) {
		Kind kind = kind(state);
		if (kind == null) return null;
		boolean on = state.getValue(kind == Kind.DOOR ? BlockStateProperties.OPEN : BlockStateProperties.POWERED);
		return new Block(BlockSurroundings.id(state), BlockSurroundings.text(pos), kind, SwitchRules.state(kind, on), byHand(state));
	}

	private static Kind kind(BlockState state) {
		return switch (state.getBlock()) {
			case DoorBlock _, TrapDoorBlock _, FenceGateBlock _ -> Kind.DOOR;
			case LeverBlock _ -> Kind.LEVER;
			case ButtonBlock _ -> Kind.BUTTON;
			default -> null;
		};
	}

	/** Whether a click does anything to it. Vanilla: it does not to doors and trapdoors of iron. */
	private static boolean byHand(BlockState state) {
		return switch (state.getBlock()) {
			case DoorBlock door -> door.type().canOpenByHand();
			case TrapDoorBlock trapdoor -> ((TrapDoorInvoker) trapdoor).wayfarer$type().canOpenByHand();
			default -> true;
		};
	}
}
