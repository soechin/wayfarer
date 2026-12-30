package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Keys;
import wayfarer.core.penning.Gate;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.function.BooleanSupplier;

/** A few steps along the middle line of a gate: up to its planks, or out through it. Client thread only. */
final class AlongGate implements Action {
	private final LocalPlayer player;
	private final Gate gate;
	/** See {@link Gate#depth}. */
	private final double toward;
	private final BooleanSupplier there;
	private final String otherwise;
	private final int maxTicks;
	private final WalkInput input = new WalkInput();
	private int ticks;

	/**
	 * @param toward    how far past the middle of the gate the player walks, if they are not {@code there} before
	 * @param there     whether they are where they are to be
	 * @param otherwise what to say when they do not get there
	 * @param maxTicks  after how long they do not
	 */
	AlongGate(LocalPlayer player, Gate gate, double toward, BooleanSupplier there, String otherwise, int maxTicks) {
		this.player = player;
		this.gate = gate;
		this.toward = toward;
		this.there = there;
		this.otherwise = otherwise;
		this.maxTicks = maxTicks;
	}

	@Override
	public String doing() {
		return "walking through the gate";
	}

	@Override
	public Phrase title() {
		return HudText.WALKING.of(BlockSurroundings.text(BlockSurroundings.at(gate.pos())));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return maxTicks;
	}

	@Override
	public ToolResult tick() {
		if (there.getAsBoolean()) return ToolResult.ok("OK");
		if (++ticks >= maxTicks) return ToolResult.error(ErrorCode.STUCK, otherwise);
		player.setYRot(gate.yaw(player.getX(), player.getZ(), toward));
		input.set(Keys.FORWARD, false, false);
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
