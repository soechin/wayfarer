package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.world.Nearby;
import wayfarer.core.observe.DayTime;

import java.util.List;
import java.util.stream.Stream;

/**
 * {@code get_surroundings} refuses outside a world, and in one describes a fixed scene: the player on a stone platform high in
 * the air at noon in clear weather, first alone, then with crops, then with animals, a husk (safe in daylight) and a hoglin, all without AI
 * so they stay put, and with items that lie around and a few blocks worth telling about. Animals are listed from farther away. It names
 * the block that holds the player up, on a slab and at an edge too, the biome, and the time and the weather, but only where there is any. Each
 * part of the day begins on the tick when the game itself starts to do what it stands for. The next reply of any tool tells once
 * that the time or the weather has changed.
 */
public class GetSurroundingsGameTest implements FabricClientGameTest {
	private static final int X = 12;
	private static final int Z = -5;
	/** High above any terrain, so no other block or mob is within {@link Nearby#ANIMAL_RADIUS}. */
	private static final int Y = 250;
	private static final int PLATFORM_HALF_WIDTH = 6;
	/** Unequal distances, so the line order does not depend on ties. */
	private static final int PIG_EAST = 3;
	private static final int HUSK_WEST = 4;
	private static final int SECOND_PIG_EAST = 5;
	private static final int HOGLIN_WEST = 6;
	private static final int BOOTS_WEST = 2;
	private static final int TORCHES_SOUTH = 5;
	private static final int LAST_TORCH_SOUTH = 6;
	private static final int LOGS_NORTH = 6;
	/** Below the feet, in the middle of a cube of stone, so that no side of it shows. */
	private static final int COAL_DOWN = 3;
	/** Both east and north, which makes 17 blocks in a straight line. */
	private static final int FAR_ASIDE = 12;
	/** The same for animals: 65 blocks in a straight line. */
	private static final int FAR_ANIMAL_ASIDE = 46;
	/** Each as it is when it is fully grown, and the same one step earlier. */
	private static final List<String> CROPS = List.of("wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]",
		"sweet_berry_bush[age=3]", "cocoa[age=2]");
	private static final List<String> YOUNG_CROPS = List.of("wheat[age=6]", "carrots[age=6]", "potatoes[age=6]", "beetroots[age=2]",
		"sweet_berry_bush[age=2]", "cocoa[age=1]");

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		check("ERR NOT_IN_WORLD | not in a world | hint=ask the player to open a world, then call get_status", mcp.call(ctx, "get_surroundings"),
			"on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			// Crops would break where they do not hold.
			server.runCommand("gamerule random_tick_speed 0");
			server.runCommand("fill " + (X - PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z - PLATFORM_HALF_WIDTH) + " "
				+ (X + PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z + PLATFORM_HALF_WIDTH) + " stone");
			int feet = Y + 1;
			// From a little above, for the reason given at checkUnder.
			server.runCommand("tp @a " + (X + 0.5) + " " + (feet + 0.5) + " " + (Z + 0.5));
			ctx.waitFor(mc -> mc.player != null && mc.player.getX() == X + 0.5 && mc.player.getY() == feet && mc.player.onGround());
			String first = "OK pos=" + X + "," + feet + "," + Z + " under=stone biome=plains time=day weather=clear\n";
			check(first
				+ "mobs r=" + Nearby.RADIUS + " none=true\n"
				+ "animals r=" + Nearby.ANIMAL_RADIUS + " none=true\n"
				+ "drops r=" + Nearby.RADIUS + " none=true\n"
				+ "blocks r=" + Nearby.RADIUS + " none=true",
				mcp.call(ctx, "get_surroundings"), "alone on the platform");
			listsCropsThatAreRipe(ctx, server, mcp, first);

			summon(server, "pig", X + PIG_EAST, feet, Z);
			summon(server, "pig", X + SECOND_PIG_EAST, feet, Z);
			summon(server, "husk", X - HUSK_WEST, feet, Z);
			// Vanilla has it among the animals, too, but it attacks players.
			summon(server, "hoglin", X - HOGLIN_WEST, feet, Z);
			summon(server, "sheep", X + Nearby.ANIMAL_RADIUS, feet, Z);
			summon(server, "sheep", X + FAR_ANIMAL_ASIDE, feet, Z + FAR_ANIMAL_ASIDE);
			// Not a mob, although vanilla counts it as a living entity.
			server.runCommand("summon armor_stand " + (X + 0.5) + " " + feet + " " + (Z + 2.5));
			int coal = feet - COAL_DOWN;
			server.runCommand("fill " + (X - 1) + " " + (coal - 1) + " " + (Z - 1) + " " + (X + 1) + " " + (coal + 1) + " " + (Z + 1) + " stone");
			server.runCommand("setblock " + X + " " + coal + " " + Z + " coal_ore");
			server.runCommand("fill " + X + " " + feet + " " + (Z - LOGS_NORTH) + " " + X + " " + (feet + 1) + " " + (Z - LOGS_NORTH) + " oak_log");
			// The farthest that counts, and one that is as near along each axis but too far in a straight line.
			int tableZ = Z + Nearby.RADIUS;
			BlockPos chest = new BlockPos(X + FAR_ASIDE, feet, Z - FAR_ASIDE);
			server.runCommand("setblock " + X + " " + feet + " " + tableZ + " crafting_table");
			server.runCommand("setblock " + chest.getX() + " " + feet + " " + chest.getZ() + " chest");
			summon(server, "husk", chest.getX(), feet + 1, chest.getZ());
			dropItem(server, "iron_boots", 1, X - BOOTS_WEST, feet, Z);
			dropItem(server, "torch", 22, X, feet, Z + TORCHES_SOUTH);
			dropItem(server, "torch", 1, X, feet, Z + LAST_TORCH_SOUTH);
			dropItem(server, "coal", 1, chest.getX(), feet + 1, chest.getZ());
			ctx.waitFor(mc -> mc.level.getBlockState(chest).is(Blocks.CHEST)
				&& mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(Nearby.RADIUS)).size() == 4
				&& mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(Nearby.ANIMAL_RADIUS),
					e -> !(e instanceof Player)).size() == 8);

			check(first
				+ "mobs r=" + Nearby.RADIUS + "\n"
				+ "- husk pos=" + (X - HUSK_WEST) + "," + feet + "," + Z + " dir=w dist=" + HUSK_WEST + "\n"
				+ "- hoglin pos=" + (X - HOGLIN_WEST) + "," + feet + "," + Z + " dir=w dist=" + HOGLIN_WEST + "\n"
				+ "animals r=" + Nearby.ANIMAL_RADIUS + "\n"
				+ "- pig n=2 pos=" + (X + PIG_EAST) + "," + feet + "," + Z + " dir=e dist=" + PIG_EAST
				+ " others=" + (X + SECOND_PIG_EAST) + "," + feet + "," + Z + "\n"
				+ "- sheep pos=" + (X + Nearby.ANIMAL_RADIUS) + "," + feet + "," + Z + " dir=e dist=" + Nearby.ANIMAL_RADIUS + "\n"
				+ "drops r=" + Nearby.RADIUS + "\n"
				+ "- iron_boots pos=" + (X - BOOTS_WEST) + "," + feet + "," + Z + " dir=w dist=" + BOOTS_WEST + "\n"
				+ "- torch n=23 pos=" + X + "," + feet + "," + (Z + TORCHES_SOUTH) + " dir=s dist=" + TORCHES_SOUTH
				+ " others=" + X + "," + feet + "," + (Z + LAST_TORCH_SOUTH) + "\n"
				+ "blocks r=" + Nearby.RADIUS + "\n"
				+ "- coal_ore pos=" + X + "," + coal + "," + Z + " dir=here dist=" + COAL_DOWN + "\n"
				+ "- oak_log n=2 pos=" + X + "," + feet + "," + (Z - LOGS_NORTH) + " dir=n dist=" + LOGS_NORTH
				+ " others=" + X + "," + (feet + 1) + "," + (Z - LOGS_NORTH) + "\n"
				+ "- crafting_table pos=" + X + "," + feet + "," + tableZ + " dir=s dist=" + Nearby.RADIUS,
				mcp.call(ctx, "get_surroundings"), "with mobs, items and blocks around");

			server.runCommand("setblock " + X + " " + feet + " " + Z + " smooth_stone_slab");
			ctx.waitFor(mc -> !mc.level.getBlockState(new BlockPos(X, feet, Z)).isAir());
			checkUnder(ctx, server, mcp, X + 0.5, feet + 0.5, "smooth_stone_slab", "on a slab");
			// The middle of the body is over the drop beside the platform.
			checkUnder(ctx, server, mcp, X + PLATFORM_HALF_WIDTH + 1.2, feet, "stone", "at the edge");

			tellsTheBiomeAtTheFeet(ctx, server, mcp);

			// As they follow from noon on, so that the time changes only at each start.
			for (DayTime time : List.of(DayTime.DUSK, DayTime.NIGHT, DayTime.DAWN, DayTime.DAY)) checkStart(ctx, server, mcp, time);

			server.runCommand("weather rain");
			ctx.waitFor(mc -> mc.level.isRaining());
			checkEvent(ctx, mcp, "weather_changed weather=rain");
			checkFirstLine(ctx, mcp, " weather=rain", "in the rain");
			server.runCommand("weather thunder");
			ctx.waitFor(mc -> mc.level.isThundering());
			checkEvent(ctx, mcp, "weather_changed weather=thunder");
			checkFirstLine(ctx, mcp, " weather=thunder", "in a thunderstorm");
			GotoDriver.teleportAboveTheNether(ctx, server, X, Z);
			checkFirstLine(ctx, mcp, " under=bedrock biome=nether_wastes", "in the nether, which has no day and no weather");
		}
	}

	/**
	 * Those that still grow are to the west, and nearer than any of the others. Melons and pumpkins are always fully grown. The nether wart is
	 * freshly planted, as in a fortress, and has a line all the same. None of them would
	 * hold there, so they stand only as world generation leaves blocks.
	 */
	private static void listsCropsThatAreRipe(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String first) {
		int feet = Y + 1;
		List<String> ripe = Stream.concat(CROPS.stream(), Stream.of("nether_wart", "melon", "pumpkin")).toList();
		StringBuilder lines = new StringBuilder();
		for (int i = 0; i < ripe.size(); i++) {
			BlockPos pos = new BlockPos(X + YOUNG_CROPS.size() + 1 + i, feet, Z);
			BlockScene.placeAsGenerated(ctx, server, pos, ripe.get(i));
			lines.append("\n- ").append(BlockScene.withoutDetails(ripe.get(i))).append(" pos=").append(BlockScene.text(pos)).append(" dir=e dist=")
				.append(pos.getX() - X);
		}
		for (int i = 0; i < YOUNG_CROPS.size(); i++) BlockScene.placeAsGenerated(ctx, server, new BlockPos(X - 1 - i, feet, Z), YOUNG_CROPS.get(i));
		check(first
			+ "mobs r=" + Nearby.RADIUS + " none=true\n"
			+ "animals r=" + Nearby.ANIMAL_RADIUS + " none=true\n"
			+ "drops r=" + Nearby.RADIUS + " none=true\n"
			+ "blocks r=" + Nearby.RADIUS + lines, mcp.call(ctx, "get_surroundings"), "with crops around");
		server.runCommand("fill " + (X - Nearby.RADIUS) + " " + feet + " " + Z + " " + (X + Nearby.RADIUS) + " " + feet + " " + Z + " air strict");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(X - Nearby.RADIUS, feet, Z, X + Nearby.RADIUS, feet, Z).allMatch(mc.level::isEmptyBlock));
	}

	/** Only the few blocks around the player's feet are in it; the rest stays as it was. */
	private static void tellsTheBiomeAtTheFeet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos feet = ctx.computeOnClient(mc -> mc.player.blockPosition());
		server.runCommand("fillbiome " + BlockScene.text(feet).replace(',', ' ') + " " + BlockScene.text(feet).replace(',', ' ') + " cherry_grove");
		ctx.waitFor(mc -> mc.level.getBiome(feet).is(Biomes.CHERRY_GROVE));
		checkFirstLine(ctx, mcp, " biome=cherry_grove time=day weather=clear", "in another biome");
	}

	/** Puts a mob into the middle of the block, where it stays, also in the air. */
	private static void summon(TestServerContext server, String id, int x, int y, int z) {
		server.runCommand("summon " + id + " " + (x + 0.5) + " " + y + " " + (z + 0.5) + " {NoAI:1b,PersistenceRequired:1b}");
	}

	/** Lets a pile lie in the middle of the block. Nobody can pick it up, nor does it become one with another pile. */
	private static void dropItem(TestServerContext server, String id, int count, int x, int y, int z) {
		server.runCommand("summon item " + (x + 0.5) + " " + y + " " + (z + 0.5) + " {Item:{id:" + id + ",count:" + count
			+ "},PickupDelay:32767}");
	}

	/** One tick earlier it is not yet that time, neither for the tool nor for the game. */
	private static void checkStart(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, DayTime time) {
		setTime(ctx, server, time.start() - 1);
		checkFirstLine(ctx, mcp, " time=" + DayTime.at(time.start() - 1) + " weather=clear", "just before " + time);
		if (hasBegun(server, time)) throw new AssertionError("in the game, " + time + " begins before " + time.start());
		setTime(ctx, server, time.start());
		checkEvent(ctx, mcp, "time_changed time=" + time);
		checkFirstLine(ctx, mcp, " time=" + time + " weather=clear", "at the start of " + time);
		if (!hasBegun(server, time)) throw new AssertionError("in the game, " + time + " begins after " + time.start());
	}

	private static void setTime(ClientGameTestContext ctx, TestServerContext server, int ticks) {
		server.runCommand("time set " + ticks);
		ctx.waitFor(mc -> mc.level.getOverworldClockTime() == ticks);
		// The server reckons the light of the sky once a tick.
		ctx.waitTick();
	}

	/** Whether the game does what this part of the day stands for, under the open sky above the platform. */
	private static boolean hasBegun(TestServerContext server, DayTime time) {
		return server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos sky = new BlockPos(X, Y + Nearby.RADIUS, Z);
			boolean monstersAppear = level.getMaxLocalRawBrightness(sky) <= level.dimensionType().monsterSpawnLightTest().maxInclusive();
			return switch (time) {
				case DAY -> level.environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, sky);
				case DUSK -> level.isDarkOutside();
				case NIGHT -> monstersAppear;
				case DAWN -> !monstersAppear;
			};
		});
	}

	/** Asks another tool, so that the replies of {@code get_surroundings} that follow have no events any more. */
	private static void checkEvent(ClientGameTestContext ctx, McpTestClient mcp, String event) {
		String actual = mcp.call(ctx, "get_status");
		if (!actual.startsWith("OK ") || !actual.endsWith("\nevents\n- " + event)) {
			throw new AssertionError("get_status should end with the event <" + event + "> but was <" + actual + ">");
		}
	}

	/** The first line has to end so, and there must be no events. */
	private static void checkFirstLine(ClientGameTestContext ctx, McpTestClient mcp, String end, String when) {
		String actual = mcp.call(ctx, "get_surroundings");
		if (actual.contains("\nevents")) throw new AssertionError("get_surroundings " + when + ": nothing has changed, but was <" + actual + ">");
		String first = actual.lines().findFirst().orElseThrow();
		if (!first.startsWith("OK pos=") || !first.endsWith(end)) {
			throw new AssertionError("get_surroundings " + when + ": the first line should end with <" + end + "> but was <" + first + ">");
		}
	}

	/**
	 * Lets the player fall onto the block, because right after a teleport on the ground the client still has the block that held
	 * the player up before.
	 */
	private static void checkUnder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, double x, double y, String under,
		String when) {
		server.runCommand("tp @a " + x + " " + (y + 0.5) + " " + (Z + 0.5));
		ctx.waitFor(mc -> mc.player.getX() == x && mc.player.getY() == y && mc.player.onGround());
		String actual = mcp.call(ctx, "get_surroundings");
		String expected = "OK pos=" + (int) x + "," + (int) y + "," + Z + " under=" + under + " ";
		if (!actual.startsWith(expected)) throw new AssertionError("get_surroundings " + when + ": expected <" + expected + "...> but was <" + actual + ">");
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("get_surroundings " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
