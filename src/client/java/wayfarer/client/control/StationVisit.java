package wayfarer.client.control;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.core.control.StationProgress;
import wayfarer.core.control.StationProgress.Menu;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * One visit to a block or a mob with a screen, such as a furnace: opens it, moves items, lets it work on them if it does so
 * at once, waits until the server would have put them back, and closes it. The player stands still. Client thread only.
 *
 * @param <M> the menu of its screen
 */
public abstract class StationVisit<M extends AbstractContainerMenu> implements Action {
	protected final LocalPlayer player;
	/** What the AI calls it, such as {@code furnace}. */
	private final String kind;
	/** The error when it stops before the server has confirmed what was moved. */
	private final ErrorCode unfinished;
	private final Station<AbstractContainerScreen<? extends M>> station;
	private final StationProgress progress = new StationProgress();
	private final ClientInput input = new RestInput();
	private final String doing;
	private final Phrase title;
	/** The block that is opened, or null when it is a mob. */
	private final Work work;
	/** Null before the server has sent what is in it. */
	private M menu;

	/** @param screen what the server opens for such a block */
	protected StationVisit(LocalPlayer player, BlockPos pos, String kind, Class<? extends AbstractContainerScreen<? extends M>> screen,
			ErrorCode unfinished) {
		this(player, new BlockClick(player, pos, "the " + kind, true), kind, "using the " + kind + " at " + BlockSurroundings.text(pos),
			HudText.USING.of(Names.of(player.level().getBlockState(pos))), Work.using(pos), screen, unfinished);
	}

	/**
	 * A visit to a mob.
	 *
	 * @param click  opens it
	 * @param kind   what the AI calls it, such as {@code furnace}
	 * @param doing  what the player does meanwhile, such as {@code using the furnace at 1,2,3}
	 * @param title  the same for the player
	 * @param screen what the server opens for it
	 */
	protected StationVisit(LocalPlayer player, Click click, String kind, String doing, Phrase title,
			Class<? extends AbstractContainerScreen<? extends M>> screen, ErrorCode unfinished) {
		this(player, click, kind, doing, title, null, screen, unfinished);
	}

	private StationVisit(LocalPlayer player, Click click, String kind, String doing, Phrase title, Work work,
			Class<? extends AbstractContainerScreen<? extends M>> screen, ErrorCode unfinished) {
		this.player = player;
		this.kind = kind;
		this.unfinished = unfinished;
		this.station = new Station<>(player, click, "the " + kind, screen);
		this.doing = doing;
		this.title = title;
		this.work = work;
	}

	/**
	 * Why it must not be clicked on now, or null. This is asked until the click, because the world can change while something is in the
	 * way.
	 */
	protected ToolResult refusal() {
		return null;
	}

	/**
	 * Looks at what is in it, and moves the items, all in this tick, so that nothing can come in between. Answers why that is not possible, or
	 * null; with an answer nothing may be moved. This is called once, and before everything below.
	 */
	protected abstract ToolResult move(M menu);

	/** What there is to say about it when the server has not opened it, such as {@code ; it may be locked}. */
	protected String whyUnopened() {
		return "";
	}

	/** Whether the block has done all that it has to do with the items while its screen is open, such as to enchant one. */
	protected boolean worked() {
		return true;
	}

	/** Goes on with what the block does with the items. This is called in every tick after {@link #move} until it has {@link #worked}. */
	protected void goOn() {
	}

	/** The most game ticks from {@link #move} until it has {@link #worked}, and that {@link #done} waits. */
	protected int goOnTicks() {
		return 0;
	}

	/**
	 * Whether the server has done all that was asked for, so that it does not matter any more when the screen closes. An anvil can break then.
	 * This is only called after {@link #move}.
	 */
	protected boolean mayClose() {
		return false;
	}

	/** Whether the server has not put the items back. */
	protected abstract boolean kept();

	/** What the error says when not everything was {@link #kept}. */
	protected String putBack() {
		return "the server put the items back";
	}

	/**
	 * What has been moved when it stops before {@link #done}, such as {@code before that you put in 3 dirt}, or null if nothing was. This is
	 * only called after {@link #move}.
	 */
	protected String unconfirmed() {
		return null;
	}

	/** The reply once the server has not put the items back, or null to be asked again in the next tick. */
	protected abstract ToolResult done();

	/** Called just before the screen closes, as long as there is something to see in it. */
	protected void closing() {
	}

	@Override
	public final String doing() {
		return doing;
	}

	@Override
	public final Phrase title() {
		return title;
	}

	@Override
	public final Work work() {
		return work;
	}

	@Override
	public final ClientInput input() {
		return input;
	}

	@Override
	public final int maxTicks() {
		return StationProgress.MAX_TICKS + goOnTicks();
	}

	@Override
	public final ToolResult tick() {
		station.remember();
		// The number of a menu's contents is 0 until the server has sent them.
		if (menu == null && station.screen() != null && station.screen().getMenu().getStateId() != 0) menu = station.screen().getMenu();
		boolean looked = progress.looked();
		Menu now = menu == null ? Menu.CLOSED : station.isOpen() || looked && mayClose() ? Menu.OPEN : Menu.GONE;
		ToolResult result = switch (progress.tick(now, station.clicked(), looked && worked(), looked && kept())) {
			case OPENING -> {
				ToolResult refused = refusal();
				if (refused == null) station.open();
				yield refused;
			}
			case WAITING -> null;
			case MOVING -> move(menu);
			case WORKING -> {
				goOn();
				yield null;
			}
			case DONE -> done();
			case BLOCKED -> ToolResult.error(unfinished, station.obstacle());
			case CLOSED -> stopped(ToolResult.error(unfinished, station.closed()));
			case TAKEN_BACK -> ToolResult.error(unfinished, putBack() + "; it may not allow using this " + kind);
			case UNCONFIRMED -> ToolResult.error(unfinished, "the " + kind + " did not open" + whyUnopened());
		};
		if (result != null) close();
		return result;
	}

	/** The reply when the inventory has no room any more for what still lies in it. Vanilla throws it on the ground when the screen closes. */
	protected final ToolResult falls() {
		String known = unconfirmed();
		return ToolResult.error(unfinished, "you picked up something, and there is no room any more for what you put in, so it falls on the ground"
			+ (known == null ? "" : "; " + known), Room.PICK_UP);
	}

	/** Adds to the error what has been moved, so that the AI does not move it again. */
	private ToolResult stopped(ToolResult error) {
		String moved = progress.looked() ? unconfirmed() : null;
		return moved == null ? error : ToolResult.error(error.code(), error.reason() + "; " + moved);
	}

	private void close() {
		boolean looked = progress.looked();
		if (looked) closing();
		if (looked && mayClose() && !station.isOpen()) station.giveBackMouse();
		else station.close();
	}

	@Override
	public final ToolResult interrupted(Interruption why) {
		ToolResult reply = stopped(why.reply(doing, unfinished));
		close();
		return reply;
	}
}
