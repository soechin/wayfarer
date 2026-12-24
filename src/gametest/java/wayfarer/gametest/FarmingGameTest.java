package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

import java.util.List;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.use;

/** From a hoe to the harvest in a real world, with the tools that the AI has for it, and what {@code place_block} plants. */
public class FarmingGameTest implements FabricClientGameTest {
	/** A block of the floor, on which a plant at {@link BlockScene#FLOOR} stands. */
	private static final BlockPos GROUND = FLOOR.below();
	private static final String FLOOR_TEXT = text(FLOOR);

	/**
	 * What grows out of an item.
	 *
	 * @param ground what it needs below it
	 * @param plant  the block that is there then
	 */
	private record Plant(String item, String ground, String plant) {
	}

	private static final List<Plant> PLANTS = List.of(new Plant("wheat_seeds", "farmland", "wheat"), new Plant("carrot", "farmland", "carrots"),
		new Plant("potato", "farmland", "potatoes"), new Plant("beetroot_seeds", "farmland", "beetroots"),
		new Plant("melon_seeds", "farmland", "melon_stem"), new Plant("pumpkin_seeds", "farmland", "pumpkin_stem"),
		new Plant("nether_wart", "soul_sand", "nether_wart"), new Plant("sweet_berries", "grass_block", "sweet_berry_bush"),
		new Plant("oak_sapling", "dirt", "oak_sapling"));

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			growsWheat(ctx, server, mcp);
			plantsWhatGrows(ctx, server, mcp);
			plantsCocoa(ctx, server, mcp);
			plantsNothingOnGroundThatIsNotTilled(ctx, server, mcp);
		}
	}

	/** It takes 2 to 4 bone meal until the wheat is ripe. */
	private static void growsWheat(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, GROUND, "grass_block");
		carry(ctx, server, 0, List.of("wooden_hoe", "wheat_seeds 2", "bone_meal 4"));
		check("OK used=wooden_hoe pos=" + text(GROUND) + " now=farmland[moisture=0]", use(ctx, mcp, "wooden_hoe", GROUND), "on grass");
		check("OK placed=wheat pos=" + FLOOR_TEXT + " left=1", placeBlock(ctx, mcp, "wheat_seeds"), "to plant wheat");
		String young = mcp.call(ctx, "get_surroundings");
		if (young.contains("- wheat")) throw new AssertionError("wheat that has just been planted should not be listed, but the reply was " + young);
		String grown = use(ctx, mcp, "bone_meal", FLOOR, 4);
		if (!grown.contains(" now=wheat[age=7]")) throw new AssertionError("the wheat should be ripe, but the reply was " + grown);
		String ripe = mcp.call(ctx, "get_surroundings");
		if (!ripe.contains("\n- wheat pos=" + FLOOR_TEXT)) throw new AssertionError("ripe wheat should be listed, but the reply was " + ripe);
		String harvest = mcp.call(ctx, "break_block", target(FLOOR));
		// It has no position when the player has picked it up at once, which depends on where it was thrown.
		if (!harvest.startsWith("OK broke=wheat pos=" + FLOOR_TEXT) || harvest.lines().noneMatch(line -> line.equals("- wheat") || line.startsWith("- wheat "))) {
			throw new AssertionError("the wheat should be harvested, but the reply was " + harvest);
		}
		expectOnServer(server, GROUND, "farmland", "after the harvest");
		clear(ctx, server);
	}

	private static void plantsWhatGrows(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, PLANTS.stream().map(plant -> plant.item() + " 2").toList());
		for (Plant plant : PLANTS) {
			place(ctx, server, GROUND, plant.ground());
			check("OK placed=" + plant.plant() + " pos=" + FLOOR_TEXT + " left=1", placeBlock(ctx, mcp, plant.item()), "to plant " + plant.item());
			expectOnServer(server, FLOOR, plant.plant(), "after planting " + plant.item());
			clear(ctx, server);
		}
	}

	/** On the side of a jungle log, not on the ground. */
	private static void plantsCocoa(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("cocoa_beans 2"));
		place(ctx, server, FLOOR.south(), "jungle_log");
		check("OK placed=cocoa pos=" + FLOOR_TEXT + " left=1", placeBlock(ctx, mcp, "cocoa_beans"), "to plant cocoa_beans");
		expectOnServer(server, FLOOR, "cocoa", "after planting cocoa_beans");
		clear(ctx, server);
	}

	private static void plantsNothingOnGroundThatIsNotTilled(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("wheat_seeds"));
		place(ctx, server, GROUND, "dirt");
		check("ERR NOT_ALLOWED | wheat_seeds does not hold there; it may need a certain block below or beside it | hint=pick another place",
			placeBlock(ctx, mcp, "wheat_seeds"), "to plant wheat on dirt");
	}

	private static String placeBlock(ClientGameTestContext ctx, McpTestClient mcp, String item) {
		JsonObject args = target(FLOOR);
		args.addProperty("block", item);
		return mcp.call(ctx, "place_block", args);
	}
}
