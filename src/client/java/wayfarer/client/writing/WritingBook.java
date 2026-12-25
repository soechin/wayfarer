package wayfarer.client.writing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import wayfarer.client.control.InventoryChange;
import wayfarer.client.control.Ready;
import wayfarer.client.world.Books;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.writing.Book;
import wayfarer.core.writing.BookRules;
import wayfarer.core.writing.Pages;
import wayfarer.core.writing.WriteOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Writes in a writable_book that the player carries, and signs it when there is a title. Vanilla: the screen of the book only sends its pages at
 * the end ({@code BookEditScreen.saveChanges}, {@code BookSignScreen.saveChanges}), so it does not have to open.
 *
 * <p>The server takes them only for a book in the hotbar ({@code ServerGamePacketListenerImpl.handleEditBook}), and at once, while it leaves a
 * click for its next tick ({@code PacketUtils.ensureRunningOnSameThread}). So a book from elsewhere is brought there first, and the pages are
 * sent once the server has told that it is there: before, they would go into whatever book is in its place. Client thread only.
 */
final class WritingBook extends InventoryChange {
	private final WriteOrder order;
	/** What is to be in it, or null to sign it as it is. */
	private final List<String> wanted;
	/** Where it is, and from the click on, where it is to be. */
	private int slot;
	/** The one that was chosen when the call began, as it was then. */
	private Book book;
	/** Whether the pages have been sent. */
	private boolean sent;

	private WritingBook(LocalPlayer player, WriteOrder order, List<String> wanted) {
		super(player, ErrorCode.NOT_WRITTEN);
		this.order = order;
		this.wanted = wanted;
	}

	static Ready ready(LocalPlayer player, WriteOrder order) {
		if (order.text() == null) return new WritingBook(player, order, null).ready();
		Font font = Minecraft.getInstance().font;
		// Vanilla: BookEditScreen.init.
		Pages.Layout layout = Pages.of(order.text(), BookEditScreen.TEXT_HEIGHT / font.lineHeight, text -> lines(font, text));
		return layout.refused() != null ? Ready.answered(layout.refused()) : new WritingBook(player, order, layout.pages()).ready();
	}

	/** Where the lines begin, broken as in the field in which a player types them ({@code MultilineTextField.reflowDisplayLines}). */
	private static List<Integer> lines(Font font, String text) {
		List<Integer> starts = new ArrayList<>();
		font.getSplitter().splitLines(text, BookEditScreen.TEXT_WIDTH, Style.EMPTY, false, (_, from, _) -> starts.add(from));
		return starts;
	}

	@Override
	public String doing() {
		return sent ? "writing in a book, which may be done by now" : "writing in a book";
	}

	/** While the server only brings the book into the hotbar, nothing is written yet. */
	@Override
	protected String soFar() {
		return doing();
	}

	@Override
	public Phrase title() {
		return HudText.WRITING_BOOK.of();
	}

	/** Derived: once to bring the book into the hotbar, and once to write in it. */
	@Override
	public int maxTicks() {
		return 2 * super.maxTicks();
	}

	@Override
	protected ToolResult prepare() {
		if (book != null) return BookRules.refusal(there(slot), book);
		List<Book> books = Books.carried(player);
		BookRules.Choice choice = BookRules.choose(books, order, wanted);
		if (choice.answer() != null) return choice.answer();
		slot = Books.slots(player).get(choice.book());
		book = books.get(choice.book());
		return null;
	}

	/** What is in the book in that slot, or null if there is none. */
	private Book there(int slot) {
		return Books.of(player.getInventory().getItem(slot));
	}

	/** Changes nothing here yet, so what the client has in the slot afterwards is what the server has done. */
	@Override
	protected void move() {
		if (Inventory.isHotbarSlot(slot)) {
			player.connection.send(new ServerboundEditBookPacket(slot, wanted == null ? book.pages() : wanted, Optional.ofNullable(order.title())));
			sent = true;
			return;
		}
		int hotbar = player.getInventory().getSuitableHotbarSlot();
		// When there is one with the same in it, that one does as well, and one could not see whether they have changed places.
		if (!book.equals(there(hotbar))) click(slot, hotbar, ContainerInput.SWAP);
		slot = hotbar;
	}

	@Override
	protected boolean moved() {
		return sent ? BookRules.isWritten(there(slot), book, order) : book.equals(there(slot));
	}

	@Override
	protected ToolResult done() {
		if (!sent) return null;
		return BookRules.written(Books.carried(player), Books.slots(player).indexOf(slot), wanted == null ? book.pages() : wanted);
	}
}
