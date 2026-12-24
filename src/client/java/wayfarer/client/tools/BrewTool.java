package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.brewing.Brewing;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.brewing.BrewNews;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code brew}: take out of a brewing stand what is done, put in bottles and an ingredient, and answer while it brews. */
public final class BrewTool {
	private BrewTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control, BrewNews news) {
		Brewing brewing = new Brewing(control, news);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("brewing stand x"));
		props.add("y", Args.integerSchema("brewing stand y"));
		props.add("z", Args.integerSchema("brewing stand z"));
		props.add("ingredient", Args.textSchema("id of the item to brew with, such as nether_wart or magma_cream; leave it out to only take out what is "
			+ "done"));
		props.add("bottles", Args.textSchema("which bottles to put in, such as potion[water], potion[awkward] or splash_potion[healing]; needed with "
			+ "ingredient. potion is enough when you carry only one kind that the ingredient changes"));
		registry.register("brew",
			"Brew potions in a brewing stand that you see within reach of where you stand. First takes out what is in it, then puts in up to 3 of the "
				+ "bottles that you name, one ingredient for all of them, and a blaze_powder if there is no fuel, which is enough for 20 brews. Answers "
				+ "at once: brewing takes 20 seconds, so do something else meanwhile. When it is done, the event brew_done comes with the next answer "
				+ "of any tool, or brew_stopped when the brewing stand is gone or something was taken out of it. Then call it again. Bottles that it "
				+ "has just brewed can go straight into the next brew with one call. Begin with nether_wart and potion[water], which gives "
				+ "potion[awkward], and brew that with what makes the effect; nearly everything else makes useless potions of water. To get "
				+ "potion[water], use a glass_bottle on water. With only the position it takes out what is done, and while the stand still brews it "
				+ "only tells what. Puts in all or nothing. When the ingredient does not change the bottles, the error says which it does change, and "
				+ "when you do not have them, which you carry and which are still in the stand; get_status tells which potion it is with kind=. Renamed items "
				+ "are not put in. The reply has took= what came out; fuel_added= the blaze_powder that was put in as fuel; brewing= the bottles that "
				+ "are changing now, or none, with ingredient=, and makes= what they become; and fuel= for how many more brews there is fuel. Does not "
				+ "walk there or place a brewing stand.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "ingredient", "bottles"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String ingredient = Args.optionalText(args, "ingredient");
				String bottles = Args.optionalText(args, "bottles");
				if ((ingredient == null) != (bottles == null)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "ingredient and bottles need each other", "give both, or none to only take out what is done");
				}
				return ActionCall.run("using a brewing stand", cancelled, stop -> brewing.start(pos, ingredient, bottles, stop));
			});
	}
}
