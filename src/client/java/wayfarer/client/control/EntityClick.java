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
		int harmless = Carried.slot(player, stack -> !changesMobs(stack));
		if (aim == null || harmless < 0) return;
		Hand.hold(player, harmless);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
		if (changesMobs(player.getMainHandItem())) return;
		((UseKey) Minecraft.getInstance()).wayfarer$use(mob);
		pressed = true;
	}

	/**
	 * Whether a click with it on a mob can do something else than what the mob does by itself: name it, bring a young one
	 * ({@code Mob.checkAndHandleImportantInteractions}), or cut the leads that it holds, such as those of a wandering trader's llamas
	 * ({@code Entity.interact}).
	 */
	private static boolean changesMobs(ItemStack stack) {
		return stack.is(Items.NAME_TAG) || stack.is(Items.SHEARS) || stack.getItem() instanceof SpawnEggItem;
	}

	@Override
	public boolean clicked() {
		return pressed && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	@Override
	public String obstacle() {
		String busy = Hand.busy(player);
		return busy != null ? busy : "something is in the way of " + name;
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
