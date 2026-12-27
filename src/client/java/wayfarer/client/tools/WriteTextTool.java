package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.writing.Texts;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.writing.Lines;
import wayfarer.core.writing.Pages;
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
		props.add("x", Args.integerSchema("x of the sign; leave out x, y and z to write in a writable_book that you carry"));
		props.add("y", Args.integerSchema("y of the sign"));
		props.add("z", Args.integerSchema("z of the sign"));
		props.add("text", Args.textSchema("what to write. A line break begins a new line, and what is too wide for a line goes on in the next one. In a "
			+ "book, a line with only --- begins a new page. Leave it out to sign a book as it is, with title"));
		props.add("side", Args.textSchema("front or back of the sign; the side that you stand before when left out"));
		props.add("title", Args.textSchema("signs the book with this title of at most " + WriteOrder.MAX_TITLE + " characters. That makes it a written_book, "
			+ "which nobody can change any more, also not you; leave it out to go on writing in the book later"));
		props.add("book", Args.integerSchema("which of the books that you carry: its n= in the list of read_text. Each text that you write in a book can change the "
			+ "numbers of all of them, so take it from a list that is newer than that; for the book that you have just written in, take n= of that reply"));
		props.add("replace", Args.flagSchema("true to replace the text that is there; when left out, a sign or book that has a text stays as it is, and the error says so"));
		registry.register("write_text",
			"Writes on a sign, or in a writable_book that you carry, and signs such a book. All players can read what you write, so write only what "
				+ "the user would want them to know. For what you want to remember yourself, call write_note instead. For a sign, give its x, y and "
				+ "z. Stand at most 4 blocks away from the sign and in sight of it. You write on the side that you stand before; to write on the "
				+ "other one, go to that side first. A sign that is flat on a wall has only a front. A side has " + Lines.ON_SIGN + " lines, each "
				+ "with room for about 15 letters, or 10 on a hanging sign, and fewer of a script with wide letters. For a book, leave x, y and z "
				+ "out. The text fills one page after the other, with 14 lines of about 19 letters each and at most " + Pages.MOST + " pages. A blank "
				+ "writable_book is taken first; give book to choose another one. When there is a text already, call read_text first. When you have "
				+ "written it yourself, or the user wants it changed, give replace=true: the new text then takes the place of all of it, on that side "
				+ "of the sign or on all pages of the book. To add something to it, give the old text and the new one together as text, with "
				+ "replace=true, and for a book also its n= as book. Any other text may be of another player: leave it, and write on another sign, "
				+ "which you place with place_block, or in a blank writable_book. The reply for a sign has text= what is there now, with / for a line "
				+ "break. The reply for a book has n= its number now among the books that you carry. Writing in a book, and moving items, can change "
				+ "the numbers of the others as well: when you want to give the number of another one after that, call read_text first. already=true "
				+ "means that the same text was there before, on the sign or in one of your books, so nothing was done. altered=true means that the "
				+ "server has changed the text.",
			ToolRegistry.Hints.WRITE, Args.schema(props, "x", "y", "z", "text", "side", "title", "book", "replace"), (args, cancelled) -> {
				ReadTarget target = new ReadTarget(Args.optionalInteger(args, "x"), Args.optionalInteger(args, "y"), Args.optionalInteger(args, "z"),
					Args.optionalInteger(args, "book"), null);
				WriteOrder order = new WriteOrder(target, Args.optionalText(args, "text"), Args.optionalText(args, "side"), Args.optionalText(args, "title"),
					Args.flag(args, "replace"));
				// Called again with the same number, it could write over another book.
				return ActionCall.run("writing", ErrorCode.NOT_WRITTEN.hint(), cancelled, stop -> texts.write(order, stop));
			});
	}
}
