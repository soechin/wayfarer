package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.core.breaking.ToolWish;
import wayfarer.mcp.Args;

/** With what the AI wants blocks broken, as two arguments that can both be left out. */
final class ToolArgs {
	static final String TOOL = "tool";
	static final String ENCHANTMENT = "enchantment";

	private ToolArgs() {
	}

	static void addTo(JsonObject props) {
		props.add(TOOL, Args.textSchema("the id of the tool to use, such as diamond_pickaxe; left out, you take the best one"));
		props.add(ENCHANTMENT, Args.textSchema("what the tool must have, such as silk_touch, fortune:3 with the level, or efficiency:4,unbreaking:3 for several, as "
			+ "get_status lists it; alone or together with tool. Of several tools that fit, you take the one with the fewest enchantments"));
	}

	static ToolWish read(JsonObject args) throws Args.Invalid {
		return new ToolWish(Args.optionalText(args, TOOL), Args.optionalText(args, ENCHANTMENT));
	}
}
