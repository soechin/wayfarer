package wayfarer.client.sailing;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import wayfarer.client.control.EntityClick;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.Names;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.BoatClick;

/** Gets into a boat in front of the player. Client thread only. */
final class Boarding implements Trip.OneClick {
	private final LocalPlayer player;
	private final AbstractBoat boat;
	private final EntityClick use;
	private final ClientInput input = new RestInput();
	private final BoatClick click = new BoatClick();

	Boarding(LocalPlayer player, AbstractBoat boat) {
		this.player = player;
		this.boat = boat;
		use = new EntityClick(player, boat, "the " + Boats.name(boat));
	}

	@Override
	public boolean hasClicked() {
		return use.isPressed();
	}

	@Override
	public String doing() {
		return "getting into the " + Boats.name(boat);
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
		return BoatClick.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		if (boat.isRemoved()) return ToolResult.error(ErrorCode.STUCK, "the " + Boats.name(boat) + " is gone");
		return switch (click.tick(use.clicked(), player.getVehicle() == boat)) {
			case CLICKING -> {
				// Vanilla: a click on a chest boat without a free seat opens its chest (AbstractChestBoat.interact).
				if (!Boats.hasSeat(boat, player)) yield notIn();
				use.click();
				yield null;
			}
			case WAITING -> null;
			case DONE -> ToolResult.ok("boarded");
			case BLOCKED -> use.blocked(ErrorCode.STUCK);
			case NOTHING -> notIn();
		};
	}

	private ToolResult notIn() {
		return ToolResult.error(ErrorCode.STUCK, "you did not get into the " + Boats.name(boat) + (boat.isVehicle() ? ", because somebody else sits in it" : ""));
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
