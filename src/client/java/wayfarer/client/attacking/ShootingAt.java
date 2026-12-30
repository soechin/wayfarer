package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.ShotProgress;
import wayfarer.core.shooting.ShotRules;

/** Shooting at something that is no mob until an arrow hits it. The player stands still. */
final class ShootingAt implements Action {
	private final LocalPlayer player;
	private final Target target;
	private final Bow bow;
	private final ClientInput input = new RestInput();
	private final ShotProgress progress;

	/** @param count how many arrows to shoot at most */
	ShootingAt(LocalPlayer player, Target target, int count) {
		this.player = player;
		this.target = target;
		progress = new ShotProgress(Bow.DRAWN, count);
		bow = new Bow(player);
	}

	@Override
	public String doing() {
		return "shooting at " + target.name();
	}

	@Override
	public Phrase title() {
		return HudText.SHOOTING.of(target.title());
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return progress.maxTicks();
	}

	@Override
	public ToolResult tick() {
		return switch (progress.tick(target.sign())) {
			case HIT -> ToolResult.ok(target.hit(progress.shots()));
			case MISSED -> ShotRules.missed(target.name(), progress.shots(), Bow.arrows(player));
			case BLOCKED -> blocked();
			case FLYING -> null;
			case SHOOTING -> shoot();
		};
	}

	private ToolResult shoot() {
		ToolResult refused = Bow.unarmed(player);
		if (refused == null) refused = target.refusal();
		if (refused == null && bow.draw(target.mark())) {
			progress.shot();
			target.shot();
		}
		return refused;
	}

	/** Why the player could not shoot for a while, although they could when they began. */
	private ToolResult blocked() {
		if (Bow.aim(player, target.mark()) == null) return Shooting.whyNot(player, target);
		String busy = Hand.busyWithIt(player);
		return ToolResult.error(ErrorCode.NOT_HIT, busy != null ? busy : "something was in the way of " + doing());
	}

	/** Cost: an arrow that flies already can still hit. */
	@Override
	public ToolResult interrupted(Interruption why) {
		bow.lower();
		return why.reply(doing(), ErrorCode.NOT_HIT);
	}
}
