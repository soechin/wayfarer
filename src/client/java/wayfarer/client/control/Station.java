package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;

/**
 * A block with a screen, such as a crafting table, that an action opens with a click and closes at the end. One for each action, whose
 * input must press nothing: with something in hand, a sneaking player would use that on the block instead of opening it. Client thread only.
 */
public final class Station {
	private final LocalPlayer player;
	private final BlockPos pos;
	/** What the player calls the block, such as {@code the crafting table}. */
	private final String name;
	private final MouseHold mouse = new MouseHold();
	/** Whether the player has looked at the block for a tick, in which the server heard that they do not sneak. */
	private boolean looked;
	/** Whether the use key has been pressed on it. */
	private boolean pressed;

	public Station(LocalPlayer player, BlockPos pos, String name) {
		this.player = player;
		this.pos = pos;
		this.name = name;
	}

	/** A point on the block to click on, or null if the player cannot see or reach any. */
	public static BlockHitResult spot(LocalPlayer player, BlockPos pos) {
		return Direction.stream().flatMap(side -> Sight.side(player, player.getEyePosition(), pos, side).stream()).findFirst().orElse(null);
	}

	/** To be called in every tick of the action, before anything else. */
	public void remember() {
		mouse.remember();
	}

	/** Looks at the block and clicks on it in the coming tick, if nothing is in the way. */
	public void open() {
		BlockHitResult spot = spot(player, pos);
		if (spot == null) return;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.getLocation());
		if (looked) {
			((UseKey) Minecraft.getInstance()).wayfarer$use(pos, spot.getDirection());
			pressed = true;
		}
		looked = true;
	}

	/** Whether the server has been sent the click. */
	public boolean clicked() {
		return pressed && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	/** What has kept the player from clicking on it. */
	public String obstacle() {
		return Minecraft.getInstance().gui.screen() != null ? "the player has a screen open"
			: player.isUsingItem() ? "the player is using an item, such as a shield"
			: "something is in the way of " + name + " at " + BlockSurroundings.text(pos) + ", such as a mob";
	}

	/** Why its screen is gone before the action is over. */
	public String closed() {
		return name + " was closed; the player did it, or it is out of reach or gone";
	}

	/** Closes its screen as the player would. */
	public void close(Screen screen) {
		mouse.close(screen);
	}
}
