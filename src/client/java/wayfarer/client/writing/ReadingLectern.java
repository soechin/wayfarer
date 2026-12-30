package wayfarer.client.writing;

import net.minecraft.client.gui.screens.inventory.LecternScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.Station;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Books;
import wayfarer.core.control.StationProgress;
import wayfarer.core.control.StationProgress.Menu;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.writing.Book;
import wayfarer.core.writing.Reading;

/**
 * Reads the book on a lectern. The server tells what is in it only while its screen is open, so this opens it and closes it again, without
 * turning a page. The player stands still. Client thread only.
 */
final class ReadingLectern implements Action {
	private final LocalPlayer player;
	private final BlockPos pos;
	/** The first page to tell, from 1. */
	private final int from;
	private final Station<LecternScreen> station;
	private final StationProgress progress = new StationProgress();
	private final ClientInput input = new RestInput();

	ReadingLectern(LocalPlayer player, BlockPos pos, int from) {
		this.player = player;
		this.pos = pos;
		this.from = from;
		this.station = new Station<>(player, pos, "the lectern", LecternScreen.class);
	}

	static boolean isLectern(BlockState state) {
		return state.getBlock() instanceof LecternBlock;
	}

	/** Why the player cannot read there, or null. An empty lectern would take a book out of their hand. */
	ToolResult refusal() {
		BlockState state = player.level().getBlockState(pos);
		ToolResult impossible = BlockClick.impossible(player, pos, "lectern", isLectern(state));
		// Nobody walks for what only reads.
		if (impossible != null) return ToolResult.error(impossible.code(), impossible.reason(), "go with goto to where you see and reach it, then call it again");
		if (state.getValue(LecternBlock.HAS_BOOK)) return null;
		return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no book on the lectern at " + BlockSurroundings.text(pos),
			"name the position of another lectern");
	}

	@Override
	public String doing() {
		return "reading the book on the lectern at " + BlockSurroundings.text(pos);
	}

	@Override
	public Phrase title() {
		return HudText.READING_BOOK.of();
	}

	@Override
	public Work work() {
		return Work.using(pos);
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return StationProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		station.remember();
		// Nothing is moved, so nothing after MOVING comes.
		ToolResult result = switch (progress.tick(menu(), station.clicked(), true, true)) {
			case OPENING -> {
				ToolResult refused = refusal();
				if (refused == null) station.open();
				yield refused;
			}
			case WAITING, WORKING, DONE, TAKEN_BACK -> null;
			case MOVING -> read();
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_READ, station.obstacle());
			case CLOSED -> ToolResult.error(ErrorCode.NOT_READ, station.closed());
			case UNCONFIRMED -> ToolResult.error(ErrorCode.NOT_READ, "the lectern did not open");
		};
		if (result != null) station.close();
		return result;
	}

	private Menu menu() {
		LecternScreen screen = station.screen();
		if (screen == null) return Menu.CLOSED;
		if (!station.isOpen()) return Menu.GONE;
		// The number of a menu's contents is 0 until the server has sent them.
		return screen.getMenu().getStateId() == 0 ? Menu.CLOSED : Menu.OPEN;
	}

	private ToolResult read() {
		Book book = Books.of(station.screen().getMenu().getBook());
		if (book == null) return ToolResult.error(ErrorCode.NOT_READ, "the server does not tell what is on the lectern");
		return Reading.book(book, BlockSurroundings.text(pos), from);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		station.close();
		return why.reply(doing(), ErrorCode.NOT_READ);
	}
}
