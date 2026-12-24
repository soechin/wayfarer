package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/**
 * A block or a mob with a screen, such as a crafting table, that an action opens with a {@link Click} and closes at the end. One for each
 * action. Client thread only.
 *
 * @param <S> its screen
 */
public final class Station<S extends Screen> {
	/** The one that an action has open or is opening, or null. */
	private static Station<?> current;

	private final LocalPlayer player;
	/** What the player calls it, such as {@code the crafting table}. */
	private final String name;
	private final Click click;
	private final Class<? extends S> kind;
	private final MouseHold mouse = new MouseHold();
	/** What the click has opened, or null before that. */
	private S screen;

	public Station(LocalPlayer player, BlockPos pos, String name, Class<? extends S> kind) {
		this(player, new BlockClick(player, pos, name), name, kind);
	}

	Station(LocalPlayer player, Click click, String name, Class<? extends S> kind) {
		this.player = player;
		this.name = name;
		this.click = click;
		this.kind = kind;
	}

	/** Whether an action has opened this screen and uses it now, and not the player. */
	public static boolean isUsed(Screen screen) {
		return current != null && current.screen() == screen;
	}

	/** To be called in every tick of the action, before anything else. */
	public void remember() {
		if (screen == null) mouse.remember();
	}

	/** Looks at it and clicks on it in the coming tick, if nothing is in the way. */
	public void open() {
		current = this;
		click.click();
	}

	/** Whether the server has been sent the click. */
	public boolean clicked() {
		return click.clicked();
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
		return click.obstacle();
	}

	/** Why its screen is gone before the action is over. */
	public String closed() {
		return name + " was closed; the player did it, or it is out of reach or gone";
	}

	/** Leaves the mouse as it was before the screen opened, when it was the server that closed it. Vanilla then takes the mouse. */
	public void giveBackMouse() {
		current = null;
		mouse.restore();
	}

	/** Closes its screen as the player would. If the server has yet to open it, that is done as soon as it has. */
	public void close() {
		if (isOpen()) mouse.close(screen);
		else if (screen == null && clicked()) LateScreens.expect(player, kind, mouse, click);
		current = null;
	}
}
