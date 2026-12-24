package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.writing.Texts;
import wayfarer.core.writing.ReadTarget;
import wayfarer.core.writing.WriteOrder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code write_text}: write on a sign or in a book, and answer when the server has the text. */
public final class WriteTextTool {
	private WriteTextTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Texts texts = new Texts(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("x of a sign; leave x, y and z out for a writable_book that you carry"));
		props.add("y", Args.integerSchema("y of the sign"));
		props.add("z", Args.integerSchema("z of the sign"));
		props.add("text", Args.textSchema("what to write. A line break in it begins a new line, and what is too wide for a line goes on in the next one. In "
			+ "a book, a line with only --- begins a new page. Leave it out to sign a book as it is"));
		props.add("side", Args.textSchema("front or back of the sign; the side that you stand before if left out"));
		props.add("title", Args.textSchema("signs the book with this title, up to " + WriteOrder.MAX_TITLE + " characters, and makes it a written_book "
			+ "that nobody can change any more, also not you"));
		props.add("book", Args.integerSchema("which one of the books that you carry, by its n as read_text and this tool tell it"));
		props.add("replace", Args.flagSchema("true if the text that is there may go; without it such a sign or book is refused"));
		registry.register("write_text",
			"Write on a sign that you see within reach of where you stand, such as one that you have placed with place_block, or without a position in a "
				+ "writable_book that you carry. A side of a sign has four lines, each with room for about 15 letters, or 10 on a hanging sign, and "
				+ "fewer of a script with wide letters. text= is what is there in the end, with / for a line break. You write on the side that you "
				+ "stand before; the error for the other one says where to go, and one flat on a wall has only a front. Nobody can write on a waxed "
				+ "sign. In a book the text fills one page after the other, with 14 lines of about 19 letters each and at most 100 pages. A blank book is "
				+ "taken first; give book to choose another one, and with replace all its pages go. n= is the number of the book after that, which can "
				+ "change when you move items. altered=true means that the server has changed the text, and already=true that it was there before, or "
				+ "in one of your books. A text that is there may be of another player: read it with read_text before you replace it. All players can "
				+ "read what you write, so put nothing there that your user would not want them to know. Does not walk or place a sign. To write "
				+ "down something for yourself, use write_note.",
			ToolRegistry.Hints.NOTE, Args.schema(props, "x", "y", "z", "text", "side", "title", "book", "replace"), (args, cancelled) -> {
				ReadTarget target = new ReadTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalInteger(args, "book"), null);
				WriteOrder order = new WriteOrder(target, Args.optionalText(args, "text"), Args.optionalText(args, "side"), Args.optionalText(args, "title"),
					Args.flag(args, "replace"));
				return ActionCall.run("writing", cancelled, stop -> texts.write(order, stop));
			});
	}
}
