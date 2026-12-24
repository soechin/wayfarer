package wayfarer.client.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import wayfarer.core.writing.Book;

import java.util.List;
import java.util.Objects;

/** What is in books, as the player would read it. Client thread only. */
public final class Books {
	private Books() {
	}

	/** What is in it, or null if it is nothing that can be read. */
	public static Book of(ItemStack stack) {
		BookViewScreen.BookAccess pages = BookViewScreen.BookAccess.fromItem(stack);
		if (pages == null) return null;
		WrittenBookContent signed = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		return new Book(Carried.id(stack.getItem()), signed == null ? null : signed.title().get(Minecraft.getInstance().isTextFilteringEnabled()),
			signed == null ? null : signed.author(), pages.pages().stream().map(Component::getString).toList());
	}

	/** Those in the inventory, in the order of its slots, which begin with the hotbar. */
	public static List<Book> carried(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().map(Books::of).filter(Objects::nonNull).toList();
	}
}
