package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import wayfarer.core.control.InventoryProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** One change of what the player carries or wears, with clicks into their inventory, which does not open. The player stands still. */
public abstract class InventoryChange implements Action {
	protected final LocalPlayer player;
	/** The error when it stops before the server has done it. */
	private final ErrorCode unfinished;
	private InventoryProgress progress = new InventoryProgress();
	private final ClientInput input = new RestInput();

	protected InventoryChange(LocalPlayer player, ErrorCode unfinished) {
		this.player = player;
		this.unfinished = unfinished;
	}

	/** Finds what to move, with what the player carries and wears now; answers the reply when there is nothing to move, or null. */
	protected abstract ToolResult prepare();

	/** Asks the server to move it, all in this tick, so that as little as possible comes in between. */
	protected abstract void move();

	/** Whether the server has moved it. */
	protected abstract boolean moved();

	/** The reply, or null when there is more to ask for now that it is there. That begins again with {@link #prepare}. */
	protected abstract ToolResult done();

	/** Whether it can be started now. */
	public final Ready ready() {
		ToolResult answer = prepare();
		return answer == null ? Ready.to(this) : Ready.answered(answer);
	}

	@Override
	public final ClientInput input() {
		return input;
	}

	/** With nothing more to ask for, see {@link #done}. */
	@Override
	public int maxTicks() {
		return InventoryProgress.MAX_TICKS;
	}

	@Override
	public final ToolResult tick() {
		return switch (progress.tick(Minecraft.getInstance().gui.screen() != null, moved())) {
			case WAITING -> null;
			case MOVING -> {
				// The player can have moved items since the last look, while they had a screen open.
				ToolResult answer = prepare();
				if (answer == null) move();
				yield answer;
			}
			case DONE -> {
				ToolResult reply = done();
				if (reply == null) progress = new InventoryProgress();
				yield reply;
			}
			case BLOCKED -> ToolResult.error(unfinished, "the player has a screen open");
			case UNCONFIRMED -> ToolResult.error(unfinished, "the server did not confirm " + doing() + "; it may not allow it");
		};
	}

	/** What the player was doing, for the AI, when it ends early: also whether it may be done all the same. */
	protected String soFar() {
		return progress.soFar(doing());
	}

	@Override
	public final ToolResult interrupted(Interruption why) {
		return why.reply(soFar(), unfinished);
	}

	/**
	 * Clicks on a slot of the inventory without moving anything here yet, see {@link MenuClicks#request}.
	 *
	 * @param slot   its number in {@link Inventory}
	 * @param button the button of the mouse, or what stands for it with this kind of click
	 */
	protected final void click(int slot, int button, ContainerInput kind) {
		InventoryMenu menu = player.inventoryMenu;
		new MenuClicks(player, menu).request(menu.findSlot(player.getInventory(), slot).orElseThrow(), button, kind);
	}
}
