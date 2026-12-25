package wayfarer.client.writing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.Station;
import wayfarer.client.mixin.SignScreenAccessor;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Signs;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.writing.Lines;
import wayfarer.core.writing.SignProgress;
import wayfarer.core.writing.SignRules;
import wayfarer.core.writing.SignView;
import wayfarer.core.writing.WriteOrder;

import java.util.List;

/**
 * Writes on one side of a sign: clicks on it, fills in the screen that the server then opens, and closes it, which sends the text. Until the
 * server has told the new text, the player sees the old one. The player stands still. Client thread only.
 */
final class WritingSign implements Action {
	private final LocalPlayer player;
	private final BlockPos pos;
	private final WriteOrder order;
	private final Station<AbstractSignEditScreen> station;
	private final SignProgress progress = new SignProgress();
	private final ClientInput input = new RestInput();
	/** Which side to write on, and what is to be there; known once it can be done. */
	private String side;
	private List<String> lines;
	/** What was there before. */
	private List<String> before;
	/** The number of the click, or -1 before it. */
	private int sent = -1;

	WritingSign(LocalPlayer player, BlockPos pos, WriteOrder order) {
		this.player = player;
		this.pos = pos;
		this.order = order;
		this.station = new Station<>(player, pos, "the sign", AbstractSignEditScreen.class);
	}

	/** Looks at the sign as it is now; answers the reply when there is nothing to do, such as why the player cannot write on it, or null. */
	ToolResult answer() {
		SignBlockEntity sign = Signs.at(player.level(), pos);
		ToolResult impossible = BlockClick.impossible(player, pos, "sign", sign != null);
		if (impossible != null) return impossible;
		Lines.Layout layout = Lines.onSign(order.text(), sign.getMaxTextLineWidth(), Minecraft.getInstance().font::width);
		if (layout.refused() != null) return layout.refused();
		SignView view = Signs.view(player, sign);
		ToolResult answer = SignRules.answer(view, order, layout.lines());
		if (answer != null) return answer;
		side = SignRules.side(view, order);
		lines = layout.lines();
		return harmless() >= 0 ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"with anything you carry in hand, a click on the sign could do something else, such as place a block", Room.MAKE);
	}

	/** An inventory slot to click on the sign with, or -1. */
	private int harmless() {
		return Carried.slot(player, WritingSign::isHarmless);
	}

	/**
	 * Whether a click with it on a sign does nothing else. Vanilla: dye, ink and honeycomb change the sign ({@code SignApplicator}), and when the
	 * server does not open the screen, a block would be placed beside it. Design choice: only the bare hand and items without a class of their
	 * own, such as food and most tools. Cost: others that would do nothing either, such as a map, are put away for it.
	 */
	private static boolean isHarmless(ItemStack stack) {
		return stack.isEmpty() || stack.getItem().getClass() == Item.class;
	}

	@Override
	public String doing() {
		return "writing on the sign at " + BlockSurroundings.text(pos);
	}

	@Override
	public Phrase title() {
		return HudText.WRITING_SIGN.of();
	}

	@Override
	public Work work() {
		return Work.using(pos);
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return SignProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		station.remember();
		BlockChanges changes = (BlockChanges) player.level();
		boolean clicked = station.clicked();
		if (clicked && sent < 0) sent = changes.wayfarer$lastSent();
		ToolResult result = switch (progress.tick(clicked, clicked && changes.wayfarer$acknowledged() >= sent, station.isOpen(), changed())) {
			case OPENING -> {
				ToolResult answer = answer();
				if (answer == null) open();
				yield answer;
			}
			case WAITING -> null;
			case WRITING -> write();
			case DONE -> SignRules.written(Signs.view(player, Signs.at(player.level(), pos)), side, lines);
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_WRITTEN, station.obstacle());
			case NOT_OPENED -> notOpened();
			case UNCONFIRMED -> ToolResult.error(ErrorCode.NOT_WRITTEN, "the server did not confirm the text; it may not allow it");
		};
		if (result != null) station.close();
		return result;
	}

	private ToolResult notOpened() {
		// The player can close it before the next tick.
		if (station.screen() != null) return ToolResult.error(ErrorCode.NOT_WRITTEN, station.closed());
		return ToolResult.error(ErrorCode.NOT_WRITTEN, "the server does not let you write on it; another player may be writing there now, or this place is "
			+ "protected", "call write_text again; when that fails too, write on another sign");
	}

	private void open() {
		Hand.hold(player, harmless());
		// The player can have a screen open, in which nothing is taken in hand.
		if (isHarmless(player.getMainHandItem())) station.open();
	}

	/** Puts the text into the open screen and closes it; answers why that is not possible, or null. */
	private ToolResult write() {
		SignScreenAccessor screen = (SignScreenAccessor) station.screen();
		if (!Signs.name(screen.wayfarer$slot()).equals(side)) return ToolResult.error(ErrorCode.NOT_WRITTEN, "you have come before its other side meanwhile");
		before = now();
		for (int i = 0; i < lines.size(); i++) screen.wayfarer$lines()[i] = lines.get(i);
		station.close();
		return null;
	}

	/** Whether the server has told the sign with another text than before. */
	private boolean changed() {
		List<String> now = progress.written() ? now() : null;
		return now != null && !now.equals(before);
	}

	/** What stands on the side now, or null when the sign is gone. */
	private List<String> now() {
		SignBlockEntity sign = Signs.at(player.level(), pos);
		return sign == null ? null : Signs.view(player, sign).lines(side);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		station.close();
		ToolResult reply = why.reply(doing(), ErrorCode.NOT_WRITTEN);
		return progress.written() ? ToolResult.error(reply.code(), reply.reason() + "; the text may be there") : reply;
	}
}
