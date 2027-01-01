package wayfarer.core.breaking;

import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * Why the tool that the AI has chosen will not do, and what came of having none that is good enough. What is carried instead of a chosen one is told each time,
 * so that the AI can choose again at once.
 */
public final class ToolRules {
	/** Never to leave the tool out: the block would break all the same, and what it drops would be lost. */
	private static final String ANOTHER = "give tool and enchantment of one of these that is good enough, or get one first";
	private static final String NONE = "get such a tool first, or leave tool and enchantment out for a block that drops something by hand";

	private ToolRules() {
	}

	/** The answer when the item is nothing to break blocks with. */
	public static ToolResult noTool(String item) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, item + " is no tool", "write the id of a pickaxe, axe, shovel, hoe, sword or shears, such as diamond_pickaxe,"
			+ " or leave tool out for the best one");
	}

	/** The answer when the player carries no such tool, or none any more. */
	public static ToolResult missing(ToolWish wish, List<ItemList.Item> tools) {
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no " + wish.text() + instead(tools), tools.isEmpty() ? NONE : ANOTHER);
	}

	/**
	 * The answer when no such tool that the player carries gets anything out of the block.
	 *
	 * @param needed the simplest tool that is good enough, or null if none of vanilla is
	 */
	public static ToolResult noDrop(ToolWish wish, String block, String needed, List<ItemList.Item> tools) {
		return ToolResult.error(ErrorCode.NO_ITEM, "with your " + wish.text() + ", " + block + " would break and drop nothing"
			+ (needed == null ? "" : "; it takes " + needed + " or better") + instead(tools), ANOTHER);
	}

	/**
	 * What came of breaking the block without a tool that is good enough. What was in it, as in a furnace, drops all the same.
	 *
	 * @param needed as for {@link #noDrop}
	 */
	public static String lost(String block, String needed) {
		return (needed == null ? "with what you carry" : "without " + needed + " or better") + ", " + block + " drops nothing of its own";
	}

	/** The answer when such a tool does nothing to the block, as a sword in creative mode. */
	public static ToolResult breaksNothing(ToolWish wish, String block) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "your " + wish.text() + " cannot break " + block, "leave tool and enchantment out, so that you take what can break it");
	}

	private static String instead(List<ItemList.Item> tools) {
		return tools.isEmpty() ? ", and no other tool" : "; the tools you carry are " + String.join("; ", ItemList.lines(tools));
	}
}
