package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.core.control.LateScreen;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

/**
 * One click with the use key on a mob that has a screen, such as a villager. In each tick the player looks at it where it is then, so it does
 * not matter that it walks around.
 */
public final class EntityClick implements Click {
	private final LocalPlayer player;
	private final Entity mob;
	/** What the player calls it, such as {@code the villager at 1,2,3}. */
	private final String name;
	/** Whether the use key has been pressed on it. */
	private boolean pressed;

	public EntityClick(LocalPlayer player, Entity mob, String name) {
		this.player = player;
		this.mob = mob;
		this.name = name;
	}

	@Override
	public void click() {
		Vec3 aim = MobSight.of(player, mob).aim();
		int harmless = harmless(player);
		if (aim == null || harmless < 0 || Hand.busyToOpen(player) != null || !Hand.hold(player, harmless)) return;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
		((UseKey) Minecraft.getInstance()).wayfarer$use(mob);
		pressed = true;
	}

	/** A slot with something, or nothing, that a click on a mob does not use, or a negative number when there is none. */
	public static int harmless(LocalPlayer player) {
		return Carried.slot(player, stack -> !changesMobs(stack));
	}

	/**
	 * Whether a click with it on a mob can do something else than what the mob does by itself: name it, bring a young one
	 * ({@code Mob.checkAndHandleImportantInteractions}), or cut the leads that it holds, such as those of a wandering trader's llamas
	 * ({@code Entity.interact}).
	 */
	private static boolean changesMobs(ItemStack stack) {
		return stack.is(Items.NAME_TAG) || stack.is(Items.SHEARS) || stack.getItem() instanceof SpawnEggItem;
	}

	/** Whether the key has been pressed, so that the click may have been made. */
	public boolean isPressed() {
		return pressed;
	}

	@Override
	public boolean clicked() {
		return pressed && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	@Override
	public ToolResult blocked(ErrorCode code) {
		String busy = Hand.busyToOpen(player);
		return busy != null ? ToolResult.error(code, busy) : ToolResult.error(code, "something is in the way of " + name, NextStep.PAST_WHO_IS_IN_FRONT);
	}

	/** Vanilla: the server answers only clicks on blocks and in the air ({@code ServerGamePacketListenerImpl.handleInteract}). */
	@Override
	public LateScreen lateScreen() {
		return LateScreen.unanswered(lastSent());
	}

	@Override
	public int lastSent() {
		return ((UseKey) Minecraft.getInstance()).wayfarer$entityClicks();
	}

	@Override
	public int acknowledged() {
		return 0;
	}
}
