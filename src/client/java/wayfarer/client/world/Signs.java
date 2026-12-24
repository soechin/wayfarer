package wayfarer.client.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.observe.Compass;
import wayfarer.core.writing.SignSide;
import wayfarer.core.writing.SignView;

import java.util.stream.Stream;

/** What stands on signs. The server tells it with the blocks around the player, so they do not have to see it. Client thread only. */
public final class Signs {
	private Signs() {
	}

	/** The sign at that place, or null. */
	public static SignBlockEntity at(Level level, BlockPos pos) {
		return level.getBlockState(pos).getBlock() instanceof SignBlock && level.getBlockEntity(pos) instanceof SignBlockEntity sign ? sign : null;
	}

	public static SignView view(LocalPlayer player, SignBlockEntity sign) {
		// The wall hides the back.
		boolean flat = sign.getBlockState().getBlock() instanceof WallSignBlock;
		Stream<SignTextSlot> slots = flat ? Stream.of(SignTextSlot.FRONT) : Stream.of(SignTextSlot.FRONT, SignTextSlot.BACK);
		return new SignView(BlockSurroundings.id(sign.getBlockState()), BlockSurroundings.text(sign.getBlockPos()), sign.isWaxed(),
			name(sign.getSlotPlayerIsFacing(player)), slots.map(slot -> side(sign, slot)).toList());
	}

	/** What the AI calls a side. */
	public static String name(SignTextSlot slot) {
		return slot == SignTextSlot.FRONT ? "front" : "back";
	}

	private static SignSide side(SignBlockEntity sign, SignTextSlot slot) {
		boolean filtered = Minecraft.getInstance().isTextFilteringEnabled();
		SignText text = sign.getText(slot);
		return new SignSide(name(slot), faces(sign.getBlockState(), slot == SignTextSlot.FRONT),
			text.getMessages(filtered).stream().map(Component::getString).toList(), text.hasEditableText(filtered));
	}

	/** The direction in which a player has to stand to read this side. */
	private static String faces(BlockState state, boolean front) {
		Vec3 way = Vec3.directionFromRotation(0, ((SignBlock) state.getBlock()).getYRotationDegrees(state)).scale(front ? 1 : -1);
		return Compass.toward(way.x, way.z);
	}
}
