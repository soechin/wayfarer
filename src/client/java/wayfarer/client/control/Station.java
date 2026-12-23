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
 *
 * @param <S> its screen
 */
public final class Station<S extends Screen> {
	private final LocalPlayer player;
	private final BlockPos pos;
	/** What the player calls the block, such as {@code the crafting table}. */
	private final String name;
	private final Class<S> kind;
	private final MouseHold mouse = new MouseHold();
	/** Whether the player has looked at the block for a tick, in which the server heard that they do not sneak. */
	private boolean looked;
	/** Whether the use key has been pressed on it. */
	private boolean pressed;
	/** What the click has opened, or null before that. */
	private S screen;

	public Station(LocalPlayer player, BlockPos pos, String name, Class<S> kind) {
		this.player = player;
		this.pos = pos;
		this.name = name;
		this.kind = kind;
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

	/** The screen that the server has opened after the click, or null before that; also when it is closed by now. */
	public S screen() {
		Screen now = Minecraft.getInstance().gui.screen();
		if (screen == null && clicked() && kind.isInstance(now)) screen = kind.cast(now);
		return screen;
	}

	/** Whether its screen is open. */
	public boolean isOpen() {
		return screen() != null && Minecraft.getInstance().gui.screen() == screen;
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

	/** Closes its screen as the player would, if it is open. */
	public void close() {
		if (isOpen()) mouse.close(screen);
	}
}
