package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import wayfarer.core.building.Blueprint;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;

/** What the scenarios for building share: a wide floor high in the air, and the look at everything on it. */
final class BuildScene {
	/** The floor reaches this far to each side of the middle. */
	static final int SIDE = 12;
	/** Higher than anything that is built there, with a pillar on it. */
	private static final int TOP = FEET + 12;

	private BuildScene() {
	}

	/** The floor with nothing on it, and the player in survival mode there. */
	static void build(ClientGameTestContext ctx, TestServerContext server, int x, int z) {
		server.runCommand("gamemode survival @a");
		server.runCommand("gamerule random_tick_speed 0");
		RockScene.fill(server, new BlockPos(-SIDE, Y - 1, -SIDE), new BlockPos(SIDE, Y, SIDE), "stone");
		RockScene.fill(server, new BlockPos(-SIDE, FEET, -SIDE), new BlockPos(SIDE, TOP, SIDE), "air");
		server.runCommand("kill @e[type=item]");
		GotoDriver.teleport(ctx, server, x, FEET, z);
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-SIDE, FEET, -SIDE, SIDE, TOP, SIDE).allMatch(mc.level::isEmptyBlock)
			&& BlockPos.betweenClosedStream(-SIDE, Y, -SIDE, SIDE, Y, SIDE).noneMatch(mc.level::isEmptyBlock));
	}

	/** Fills a box with a block and waits until the client knows it. */
	static void fill(ClientGameTestContext ctx, TestServerContext server, BlockPos from, BlockPos to, String block) {
		RockScene.fill(server, from, to, block);
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(from, to).allMatch(pos -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).getPath()
			.equals(BlockScene.withoutDetails(block))));
	}

	/** The scenes between this and {@link #digAsUsual} do not check how long digging takes. */
	static void digAtOnce(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("effect give @a haste infinite 255 true");
		ctx.waitFor(mc -> mc.player.hasEffect(MobEffects.HASTE));
	}

	static void digAsUsual(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("effect clear @a haste");
		ctx.waitFor(mc -> !mc.player.hasEffect(MobEffects.HASTE));
	}

	static JsonObject blocks(String blocks) {
		JsonObject o = new JsonObject();
		o.addProperty("blocks", blocks);
		return o;
	}

	/** The call without {@code blocks}. */
	static JsonObject flag(String name) {
		JsonObject o = new JsonObject();
		o.addProperty(name, true);
		return o;
	}

	/** That the reply says that everything is there, and nothing else but where the player is. */
	static void checkFinished(int built, String reply, String when) {
		if (!reply.matches("OK built=" + built + " pos=-?\\d+,\\d+,-?\\d+")) throw new AssertionError(when + ": expected all " + built + " blocks, but was <" + reply + ">");
	}

	static void checkEnd(String suffix, String reply, String when) {
		if (!reply.endsWith(suffix)) throw new AssertionError(when + ": expected <..." + suffix + "> but was <" + reply + ">");
	}

	/** That on the floor there is what these designs say and nothing else: no block is missing, and no helper block is left. */
	static void checkThere(TestServerContext server, String when, String... designs) {
		Map<Pos, String> expected = new HashMap<>();
		Stream.of(designs).forEach(design -> Blueprint.read(design).design().blocks().forEach((place, block) -> expected.put(place, block.id())));
		List<String> wrong = server.computeOnServer(s -> {
			List<String> found = new ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(-SIDE, Y - 1, -SIDE, SIDE, TOP, SIDE)) {
				String there = BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(pos).getBlock()).getPath();
				String wanted = expected.getOrDefault(new Pos(pos.getX(), pos.getY(), pos.getZ()), pos.getY() <= Y ? "stone" : "air");
				if (!there.equals(wanted)) found.add(BlockScene.text(pos) + " is " + there + " instead of " + wanted);
			}
			return found;
		});
		if (!wrong.isEmpty()) throw new AssertionError(when + ": " + wrong.size() + " places are wrong: " + String.join("; ", wrong.stream().limit(20).toList()));
	}
}
