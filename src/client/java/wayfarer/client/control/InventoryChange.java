package wayfarer.client.control;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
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
	private final InventoryProgress progress = new InventoryProgress();
	private final ClientInput input = new ClientInput();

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

	@Override
	public final int maxTicks() {
		return InventoryProgress.MAX_TICKS;
	}

	@Override
	public final ToolResult tick() {
		return switch (progress.tick(Minecraft.getInstance().gui.screen() != null, moved())) {
			case WAITING -> null;
			case MOVING -> {
				// The player can have moved items since the call began, while they had a screen open.
				ToolResult answer = prepare();
				if (answer == null) move();
				yield answer;
			}
			case DONE -> done();
			case BLOCKED -> ToolResult.error(unfinished, "the player has a screen open");
			case UNCONFIRMED -> ToolResult.error(unfinished, "the server did not confirm " + doing() + "; it may not allow it");
		};
	}

	/** Cost: once the server has been asked, it goes on with it. */
	@Override
	public final ToolResult interrupted(Interruption why) {
		return why.reply(doing(), unfinished);
	}

	/**
	 * Clicks on a slot of the inventory without moving anything here yet, unlike vanilla. So what the client sees afterwards is what
	 * the server has done. Cost: it takes a round trip until the player sees it.
	 *
	 * <p>Vanilla ({@code ServerGamePacketListenerImpl.handleContainerClick}): the server tells what the first click has changed, as the
	 * packet does not say that the client knows. That makes the state id of the clicks after it in the same tick an old one, and to
	 * those the server answers with everything, also with what the mouse holds.
	 *
	 * @param slot   its number in {@link Inventory}
	 * @param button the button of the mouse, or what stands for it with this kind of click
	 */
	protected final void click(int slot, int button, ContainerInput kind) {
		InventoryMenu menu = player.inventoryMenu;
		int index = menu.findSlot(player.getInventory(), slot).orElseThrow();
		player.connection.send(new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), (short) index, (byte) button, kind,
			Int2ObjectMaps.emptyMap(), HashedStack.create(menu.getCarried(), player.connection.decoratedHashOpsGenenerator())));
	}
}
