package wayfarer.client.switching;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import wayfarer.client.mixin.TrapDoorInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;
import wayfarer.core.switching.SwitchRules.Kind;

/** Tells which blocks a click switches, and what state they are in. Vanilla: {@code useWithoutItem} of each of them. */
public final class Switches {
	private Switches() {
	}

	/** The block as the rules see it, or null when a click does not switch it. */
	public static Block read(BlockState state, BlockPos pos) {
		Kind kind = kind(state);
		if (kind == null) return null;
		String value = BlockSurroundings.properties(state).get(property(kind).getName());
		return new Block(BlockSurroundings.id(state), BlockSurroundings.text(pos), kind, SwitchRules.state(kind, value), byHand(state));
	}

	/** What clicks set about the block for good, such as the delay of a repeater, or null when they do not, as with a button, an iron door and any other block. */
	public static Property<?> set(BlockState state) {
		Kind kind = kind(state);
		return kind == null || !kind.stays() || !byHand(state) ? null : property(kind);
	}

	/** What a click makes of such a block. A gate can also turn around, which makes no difference to what is around it. */
	public static BlockState clicked(BlockState state) {
		return state.cycle(property(kind(state)));
	}

	private static Kind kind(BlockState state) {
		return switch (state.getBlock()) {
			case DoorBlock _, TrapDoorBlock _, FenceGateBlock _ -> Kind.DOOR;
			case LeverBlock _ -> Kind.LEVER;
			case ButtonBlock _ -> Kind.BUTTON;
			case RepeaterBlock _ -> Kind.REPEATER;
			case ComparatorBlock _ -> Kind.COMPARATOR;
			case DaylightDetectorBlock _ -> Kind.DAYLIGHT_DETECTOR;
			default -> null;
		};
	}

	/** What a click changes about a block of that kind. */
	private static Property<?> property(Kind kind) {
		return switch (kind) {
			case DOOR -> BlockStateProperties.OPEN;
			case LEVER, BUTTON -> BlockStateProperties.POWERED;
			case REPEATER -> BlockStateProperties.DELAY;
			case COMPARATOR -> BlockStateProperties.MODE_COMPARATOR;
			case DAYLIGHT_DETECTOR -> BlockStateProperties.INVERTED;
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
