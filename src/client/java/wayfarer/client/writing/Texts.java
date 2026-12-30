package wayfarer.client.writing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Books;
import wayfarer.client.world.Signs;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.writing.ReadTarget;
import wayfarer.core.writing.Reading;
import wayfarer.core.writing.WriteOrder;

import java.util.concurrent.Future;

/** Reads what stands on signs and in books, and writes there. Client thread only. */
public final class Texts {
	private final PlayerControl control;

	public Texts(PlayerControl control) {
		this.control = control;
	}

	/** Answers what the client knows already, or starts opening a lectern until {@code cancelled} is done. */
	public Started read(ReadTarget target, Future<?> cancelled) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return Started.answered(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"));
		if (!target.isPlace()) return Started.answered(Reading.carried(Books.carried(player), target.book(), target.from()));
		BlockPos pos = new BlockPos(target.x(), target.y(), target.z());
		if (ReadingLectern.isLectern(player.level().getBlockState(pos))) return open(player, new ReadingLectern(player, pos, target.from()), cancelled);
		SignBlockEntity sign = Signs.at(player.level(), pos);
		if (sign != null) return Started.answered(Reading.sign(Signs.view(player, sign)));
		return Started.answered(ToolResult.error(ErrorCode.CANNOT_REACH, "there is no sign or lectern at " + BlockSurroundings.text(pos)
			+ " as far as you know the world from here", "go closer with goto and call it again; when that fails too, call find_blocks to look for one"));
	}

	/** Checks whether the player can write that there, and starts it until {@code cancelled} is done. */
	public Started write(WriteOrder order, Future<?> cancelled) {
		ReadTarget target = order.target();
		// Vanilla: a spectator can use nothing that they carry (ServerPlayerGameMode.useItem).
		ToolResult unavailable = target.isPlace() ? control.unavailableTo("change") : control.unavailableToSpectators("write in a book");
		if (unavailable != null) return Started.answered(unavailable);
		ToolResult refused = order.refusal(text -> StringUtil.filterText(text, true));
		if (refused != null) return Started.answered(refused);
		LocalPlayer player = Minecraft.getInstance().player;
		if (!target.isPlace()) return control.start(player, WritingBook.ready(player, order), cancelled);
		BlockPos pos = new BlockPos(target.x(), target.y(), target.z());
		WritingSign writing = new WritingSign(player, pos, order);
		Started answered = Started.refused(() -> Hindrance.of(player, pos, Signs.at(player.level(), pos) != null, writing.answer()));
		return answered != null ? answered : control.start(player, writing, cancelled);
	}

	private Started open(LocalPlayer player, ReadingLectern lectern, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		ToolResult refused = unavailable != null ? unavailable : lectern.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, lectern, cancelled);
	}
}
