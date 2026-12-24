package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.writing.Texts;
import wayfarer.core.writing.SignOrder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code write_text}: write on a sign, and answer when the server has the text. */
public final class WriteTextTool {
	private WriteTextTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Texts texts = new Texts(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("x of the sign"));
		props.add("y", Args.integerSchema("y of the sign"));
		props.add("z", Args.integerSchema("z of the sign"));
		props.add("text", Args.textSchema("what to write. A line break in it begins a new line, and what is too wide for a line goes on in the next one"));
		props.add("side", Args.textSchema("front or back; the side that you stand before if left out"));
		props.add("replace", Args.flagSchema("true if the text that is there may go; without it such a sign is refused"));
		registry.register("write_text",
			"Write on a sign that you see within reach of where you stand, such as one that you have placed with place_block. A side has four lines, "
				+ "each with room for about 15 letters, or 10 on a hanging sign, and fewer of a script with wide letters. text= is what is there in the "
				+ "end, with / for a line break; altered=true means that the server has changed it, and already=true that it was there before. You "
				+ "write on the side that you stand before; the error for the other one says where to go, and one flat on a wall has only a front. "
				+ "Nobody can write on a waxed sign. A text that is there may be of another player: read it with read_text before you replace it. "
				+ "All players can read what you write, so put nothing there that your user would not want them to know. Does not walk or place a sign. "
				+ "To write down something for yourself, use write_note.",
			ToolRegistry.Hints.NOTE, Args.schema(props, "side", "replace"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				SignOrder order = new SignOrder(Args.text(args, "text"), Args.optionalText(args, "side"), Args.flag(args, "replace"));
				return ActionCall.run("writing", cancelled, stop -> texts.write(pos, order, stop));
			});
	}
}
