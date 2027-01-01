package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.Afloat;
import wayfarer.core.control.HoldingOn;
import wayfarer.core.nav.HotFloor;

/**
 * Stands in for the keyboard while the AI does something for which the player does not move. In deep water or lava it keeps them at the surface, and on a ladder
 * where they are. Where the floor burns they sneak. Whoever has stood meanwhile and has lost the floor, as one who breaks it, goes down to the next one, also through vines.
 */
public final class RestInput extends ClientInput {
	/** Vanilla: a player who holds jump rises in water and lava ({@code LivingEntity.jumpInLiquid}). */
	private static final Input JUMP = new Input(false, false, false, false, true, false, false);
	private static final Input SNEAK = new Input(false, false, false, false, false, true, false);
	/** Vanilla: a player who holds jump climbs, also while they sneak ({@code LivingEntity.handleRelativeFrictionAndCalculateMovement}). */
	private static final Input CLIMB = new Input(false, false, false, false, true, true, false);

	/** How a player holds on to a ladder. */
	private enum Grip {
		FIRM,
		/** They climb for a tick, so that they still move up in the next one, and do not slide off the lowest rung in it. */
		CLIMBING,
		/** They do not sneak for a tick. */
		LOOSE
	}

	private final boolean sneaks;
	private boolean stood;
	private Grip grip = Grip.FIRM;

	public RestInput() {
		this(false);
	}

	/**
	 * Vanilla: whether the player crouches is decided by the keys of the last tick, so they are there from the start ({@code LocalPlayer.aiStep}).
	 *
	 * @param sneaks whether the player goes on sneaking, as one who leans out over a drop has to
	 */
	RestInput(boolean sneaks) {
		this.sneaks = sneaks;
		if (sneaks) keyPresses = SNEAK;
	}

	/** Whether a player who presses nothing would sink. */
	static boolean sinks(LocalPlayer player) {
		boolean eyesInLava = player.level().getBlockState(BlockPos.containing(player.getEyePosition())).is(Blocks.LAVA);
		return Afloat.pressesJump(player.isInWater() || player.isInLava(), player.onGround(), player.isUnderWater() || eyesInLava,
			player.isPassenger(), player.getAbilities().flying);
	}

	/** Whether a player who presses nothing would slide down what they hang on. */
	public static boolean slides(LocalPlayer player) {
		return HoldingOn.pressesSneak(player.onClimbable(), player.onGround(), player.getInBlockState().is(Blocks.SCAFFOLDING), player.isInWater() || player.isInLava(),
			player.isPassenger(), player.getAbilities().flying);
	}

	/** Whether the floor burns a player who presses nothing. One who rides or flies does not touch it. */
	public static boolean burns(LocalPlayer player) {
		return !player.isPassenger() && !player.getAbilities().flying && HotFloor.burns(LevelGrid.sneaking(player), PlayerMotion.of(player));
	}

	/**
	 * Lets a player who holds on to a ladder not sneak for a tick, which comes after the next one, and hold on again. For a click that has to be without. Where the
	 * floor burns it is the next tick. Cost: it burns them once then.
	 */
	void letGo() {
		if (grip == Grip.FIRM) grip = Grip.CLIMBING;
	}

	@Override
	public void tick() {
		LocalPlayer player = Minecraft.getInstance().player;
		stood |= player.onGround();
		keyPresses = sneaks ? SNEAK : !stood && slides(player) ? holdOn() : burns(player) ? stepCarefully() : sinks(player) ? JUMP : Input.EMPTY;
	}

	private Input stepCarefully() {
		boolean letsGo = grip != Grip.FIRM;
		grip = Grip.FIRM;
		return letsGo ? Input.EMPTY : SNEAK;
	}

	private Input holdOn() {
		return switch (grip) {
			case FIRM -> SNEAK;
			case CLIMBING -> {
				grip = Grip.LOOSE;
				yield CLIMB;
			}
			case LOOSE -> {
				grip = Grip.FIRM;
				yield Input.EMPTY;
			}
		};
	}
}
