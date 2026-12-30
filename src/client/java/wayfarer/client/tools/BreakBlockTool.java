package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.PickingUp;
import wayfarer.core.breaking.ToolWish;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code break_block}: break one block within reach and answer when the server has confirmed it. */
public final class BreakBlockTool {
	private BreakBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Breaking breaking = new Breaking(control, PickingUp::andBack);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x, such as 12; east is +x"));
		props.add("y", Args.integerSchema("block y, such as 63; the block you stand on is one below your feet, or at your feet if it is a partial one such as a slab"));
		props.add("z", Args.integerSchema("block z, such as -5; south is +z, north is -z"));
		ToolArgs.addTo(props);
		registry.register("break_block",
			"Breaks one block of any kind with the best tool you carry, or with the one that you choose: natural ones and those that a player has built or placed. Use it for example "
				+ "to take stone, sand or a ripe crop, to open a wall, to dig down, or to take a crafting_table with you. For ore and trees, call "
				+ "mine, which takes all of them and picks up what drops. For many blocks that somebody has placed, such as a wall or a whole house, "
				+ "call tear_down. For a field of crops, call farm. To get to a place, call goto, and make_path when goto finds no way. "
				+ ReachText.of("block") + "Stone and ore need a pickaxe that is good enough: they break also with a wrong tool, but then drop "
				+ "nothing. For obsidian, that is a diamond_pickaxe or netherite_pickaxe. Shears and tools with silk touch are used last, so leaves, "
				+ "vines and glass drop what they drop by hand; to get the block itself, such as glass, ice or an ore, give enchantment=silk_touch. "
				+ "With tool or enchantment, only such a tool is used. You have to carry it, and for stone and ore it has to be good enough; the error lists the tools that you carry. To dig down, break the block you stand on: you land on the floor below, when that is "
				+ "less than 4 blocks down. To keep you safe, a block stays when you would fall deeper or onto something that hurts, when water or "
				+ "lava above or beside it would flow out, or when something such as gravel would fall on you. The error says which it is and what to do. With "
				+ "lava below the block, what it drops falls in and burns. When the block is gone, you pick up what it dropped, as "
				+ "far as you can walk there and back, and go back to where you stood. The reply comes after that. got lists what you have picked up, "
				+ "or got none=true. drops lists what is left of it, with pos= and others= where it lies, and why= the reason, such as no room in the "
				+ "inventory. you= is where you are now, when that is another place than before, such as after a fall.",
			ToolRegistry.Hints.BREAK, Args.schema(props, ToolArgs.TOOL, ToolArgs.ENCHANTMENT), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				ToolWish wish = ToolArgs.read(args);
				return ActionCall.runInReach(control, "breaking a block", cancelled, stop -> breaking.start(pos, wish, stop));
			});
	}
}
