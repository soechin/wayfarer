package wayfarer.client.sailing;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import wayfarer.client.control.Action;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** Gets out of a boat to the side to which the player looks. Vanilla: whoever sneaks gets off ({@code Player.rideTick}). Client thread only. */
final class GettingOut implements Action {
	private final LocalPlayer player;
	private final AbstractBoat boat;
	/** Which way to look, or null when it does not matter where the player gets to. */
	private final Float yaw;
	private final SneakInput input = new SneakInput();
	private int ticks;
	private int out;

	GettingOut(LocalPlayer player, AbstractBoat boat, Float yaw) {
		this.player = player;
		this.boat = boat;
		this.yaw = yaw;
	}

	@Override
	public String doing() {
		return "getting out of the " + Boats.name(boat);
	}

	@Override
	public Phrase title() {
		return HudText.USING.of(Names.of(boat.getType()));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return WaitLimits.UNCONFIRMED + WaitLimits.LANDING;
	}

	@Override
	public ToolResult tick() {
		if (player.getVehicle() != boat) return BlockSurroundings.stands(player) || ++out >= WaitLimits.LANDING ? ToolResult.ok("out") : null;
		// A boat that still turns takes the look of whoever sits in it along.
		if (yaw != null) player.setYRot(yaw);
		return ++ticks < WaitLimits.UNCONFIRMED ? null : ToolResult.error(ErrorCode.STUCK, "the server did not let you out of the " + Boats.name(boat));
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
