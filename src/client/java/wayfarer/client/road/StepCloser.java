package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import wayfarer.client.control.Action;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Closer;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * The last bit of the way to an item that does not come to the player from where a walk has ended: they sneak toward it without leaving the place, until they
 * have it or are as close as they get. An animal beside them can push them away again meanwhile. Client thread only.
 */
final class StepCloser implements Action {
	private final LocalPlayer player;
	private final Pos place;
	private final ItemEntity item;
	private final SneakInput input = new SneakInput();
	private int ticks;

	/** @param place where the player stands */
	StepCloser(LocalPlayer player, Pos place, ItemEntity item) {
		this.player = player;
		this.place = place;
		this.item = item;
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public String doing() {
		return "going closer to an item";
	}

	@Override
	public Phrase title() {
		return HudText.WALKING.of(BlockSurroundings.text(item.blockPosition()));
	}

	@Override
	public int maxTicks() {
		return WaitLimits.BLOCKED;
	}

	/** {@inheritDoc} It also ends when the time is up, as for a player whom something holds back or who has no room for the item. */
	@Override
	public ToolResult tick() {
		Motion motion = PlayerMotion.of(player);
		boolean comes = ItemFlight.comesTo(player, item);
		boolean over = item.isRemoved() || !comes && Closer.isThere(motion, place, item.getX(), item.getZ()) || ++ticks >= maxTicks();
		if (over) return ToolResult.ok("OK");
		float yaw = Closer.yaw(motion, place, item.getX(), item.getZ());
		if (!Float.isNaN(yaw)) player.setYRot(yaw);
		// Before they sneak, one tick would take them farther than there is room for.
		input.walk(comes || Float.isNaN(yaw) || !player.isShiftKeyDown() ? Keys.NONE : Keys.FORWARD);
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
