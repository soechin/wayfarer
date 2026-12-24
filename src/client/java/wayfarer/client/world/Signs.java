package wayfarer.client.world;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.observe.Compass;
import wayfarer.core.writing.SignSide;

import java.util.List;
import java.util.stream.Stream;

/** What stands on signs. The server tells it with the blocks around the player, so they do not have to see it. Client thread only. */
public final class Signs {
	private Signs() {
	}

	/** The sign at that place, or null. */
	public static SignBlockEntity at(Level level, BlockPos pos) {
		return level.getBlockState(pos).getBlock() instanceof SignBlock && level.getBlockEntity(pos) instanceof SignBlockEntity sign ? sign : null;
	}

	/** Its sides that can be read: the wall hides the back of one that is flat on it. */
	public static List<SignSide> sides(SignBlockEntity sign) {
		boolean flat = sign.getBlockState().getBlock() instanceof WallSignBlock;
		return (flat ? Stream.of(SignTextSlot.FRONT) : Stream.of(SignTextSlot.FRONT, SignTextSlot.BACK)).map(slot -> side(sign, slot)).toList();
	}

	private static SignSide side(SignBlockEntity sign, SignTextSlot slot) {
		boolean front = slot == SignTextSlot.FRONT;
		return new SignSide(front ? "front" : "back", faces(sign.getBlockState(), front),
			sign.getText(slot).getMessages(Minecraft.getInstance().isTextFilteringEnabled()).stream().map(Component::getString).toList());
	}

	/** The direction in which a player has to stand to read this side. */
	private static String faces(BlockState state, boolean front) {
		Vec3 way = Vec3.directionFromRotation(0, ((SignBlock) state.getBlock()).getYRotationDegrees(state)).scale(front ? 1 : -1);
		return Compass.toward(way.x, way.z);
	}
}
