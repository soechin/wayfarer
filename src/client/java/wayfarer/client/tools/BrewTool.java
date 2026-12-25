package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import wayfarer.client.brewing.Brewing;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.world.BlockPlaces;
import wayfarer.core.brewing.BrewNews;
import wayfarer.core.brewing.Stand;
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
		props.add("ingredient", Args.textSchema("id of the item to brew with, such as nether_wart or magma_cream; leave it out to take out what is done"));
		props.add("bottles", Args.textSchema("which bottles to put in, such as potion[water], potion[awkward] or splash_potion[healing]. Give it whenever "
			+ "you give ingredient. potion is enough when you carry a single kind that the ingredient changes"));
		registry.register("brew",
			"Brews potions in a brewing_stand. Each call takes out what is in it, puts in up to " + Stand.PLACES + " bottles of one kind and one "
				+ "ingredient for all of them, and answers at once while it brews. When the stand has no fuel, it also puts in a blaze_powder that "
				+ "you carry, which is enough for " + Stand.USES + " brews. Stand within reach of the brewing_stand: at most 4 blocks away and in "
				+ "sight of it. Call goto first when you are farther away. When there is none, place one with place_block. Begin with nether_wart "
				+ "and potion[water]: that gives potion[awkward]. Then brew potion[awkward] with what makes the effect, such as magma_cream for "
				+ "fire_resistance or glistering_melon_slice for healing. potion[weakness] takes no nether_wart: brew potion[water] with "
				+ "fermented_spider_eye. To get potion[water], call use with glass_bottle on water. get_status tells with kind= which potions you "
				+ "carry. Brewing takes " + BrewingStandBlockEntity.BREWING_TIME_SECONDS + " seconds. Go on with something else until it is done. "
				+ "The next successful reply of any tool then ends with the line brew_done. Call brew again then: with only the position it takes "
				+ "out the potions; with ingredient and bottles it also starts the next brew, for which it can use the bottles that it has just "
				+ "taken out. The line brew_stopped says that the brewing_stand is gone (reason=gone) or that something was taken out of it "
				+ "(reason=taken): call brew with only the position to get the rest. While it still brews, a call with only the position tells what "
				+ "it brews and leaves everything in it. It goes on while you are at most " + BlockPlaces.WORKS_WITHIN + " blocks away. Farther away "
				+ "or in another dimension it can stand still; then brew_done comes only after you are back. The tool puts in everything or nothing; "
				+ "the error then says what is missing, or which bottles the ingredient changes. Renamed items, and what get_status marks with "
				+ "offhand=true, do not count. The reply has took= what came out; brewing= the bottles that are changing now, or none, with "
				+ "ingredient=, and makes= what they become; fuel_added= the blaze_powder that was put in as fuel; and fuel= for how many more brews "
				+ "there is fuel.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "ingredient", "bottles"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String ingredient = Args.optionalText(args, "ingredient");
				String bottles = Args.optionalText(args, "bottles");
				if ((ingredient == null) != (bottles == null)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "ingredient and bottles need each other", "give both, or leave out both to take out what is done");
				}
				return ActionCall.run("using a brewing stand", cancelled, stop -> brewing.start(pos, ingredient, bottles, stop));
			});
	}
}
