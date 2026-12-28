package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.designs.DesignFile;
import wayfarer.core.designs.DesignPart;
import wayfarer.core.designs.Unreadable;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static wayfarer.gametest.GotoDriver.check;

/**
 * The save that {@code designer.py world} writes: the game opens it, and the whole academy stands in it. Python knows nothing about the shapes
 * that blocks take beside each other, and what stands where it cannot stay only falls once something beside it changes, so the game is asked
 * about every block. It is also the game that knows how wide a line on a sign is.
 */
public class FinishedDesignGameTest implements FabricClientGameTest {
	private static final String PROJECT = "sakuragi-academy";
	/** Where the README puts the northwest corner, so that the gate is at X=0, Z=0. */
	private static final BlockPos CORNER = new BlockPos(-250, 64, -500);
	private static final int WIDTH = 501;
	/** The line that says what comes on a sign, as {@code export/text.py} writes it. */
	private static final Pattern SIGN = Pattern.compile("^# sign (\\d+),(\\d+),(\\d+): (.+)$", Pattern.MULTILINE);
	private static final String BAR = " | ";
	/**
	 * Measured on an Apple M6: a thousand chunks load in 2 seconds, at most 2000 ticks. Design choice: ten times as many, for a busy computer.
	 * Cost: a world that never loads fails that late.
	 */
	private static final int LOADING = 20_000;
	/** Design choice: enough to see what the wrong blocks have in common. Cost: the others are only counted. */
	private static final int TOLD = 20;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		TestWorldSave save;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			save = world.getWorldSave();
		}
		// build/run/<name of the run>
		Path checkout = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().toAbsolutePath().normalize()).getParent().getParent().getParent();
		Path designer = checkout.resolve("designer");
		Map<Pos, WantedBlock> blocks = new HashMap<>();
		Map<Pos, String> signs = new HashMap<>();
		try {
			for (String command : List.of("generate", "world")) run(checkout, "python3", "-B", designer.resolve("designer.py").toString(), command, PROJECT);
			replace(save.getSaveDirectory(), designer.resolve("reports").resolve(PROJECT).resolve(PROJECT + ".zip"));
			try (Stream<Path> files = Files.list(designer.resolve("designs").resolve(PROJECT))) {
				for (Path file : files.toList()) {
					String text = Files.readString(file);
					for (DesignPart part : DesignFile.read(text).parts()) blocks.putAll(part.design().blocks());
					for (Matcher sign = SIGN.matcher(text); sign.find();) {
						signs.put(new Pos(Integer.parseInt(sign.group(1)), Integer.parseInt(sign.group(2)), Integer.parseInt(sign.group(3))), sign.group(4));
					}
				}
			}
		} catch (IOException | InterruptedException | Unreadable e) {
			throw new AssertionError("no save of " + PROJECT, e);
		}
		try (TestSingleplayerContext world = save.open()) {
			var server = world.getServer();
			check("0 64 16 creative", server.computeOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				BlockPos feet = player.blockPosition();
				return feet.getX() + " " + feet.getY() + " " + feet.getZ() + " " + player.gameMode.getGameModeForPlayer().getName();
			}), "where the player starts");
			server.runOnServer(s -> chunks().forEach(chunk -> s.overworld().setChunkForced(chunk.x(), chunk.z(), true)));
			server.waitFor(s -> chunks().allMatch(chunk -> completed(s.overworld().getChunk(chunk.x(), chunk.z()))), LOADING);
			none(server.computeOnServer(s -> wrong(s.overworld(), blocks)), "blocks do not stand as designed");
			none(server.computeOnServer(s -> misread(s.overworld(), signs)), "signs do not say what they should");
			int widest = new SignBlockEntity(CORNER, Blocks.CHERRY_WALL_SIGN.defaultBlockState()).getMaxTextLineWidth();
			none(ctx.computeOnClient(mc -> signs.values().stream().flatMap(text -> Stream.of(text.split(Pattern.quote(BAR))))
				.filter(line -> mc.font.width(line) > widest).toList()), "lines are too wide for a sign");
			// The source of the fountain lies above its lantern, and the water falls past it.
			server.waitFor(s -> !s.overworld().getFluidState(CORNER.offset(251, 5, 321)).isEmpty());
		}
	}

	private static void none(List<String> wrong, String problem) {
		if (wrong.isEmpty()) return;
		throw new AssertionError(wrong.size() + " " + problem + ":\n" + String.join("\n", wrong.subList(0, Math.min(TOLD, wrong.size()))));
	}

	private static Stream<ChunkPos> chunks() {
		return ChunkPos.rangeClosed(ChunkPos.containing(CORNER), ChunkPos.containing(CORNER.offset(WIDTH - 1, 0, WIDTH - 1)));
	}

	/** The game completes what a chunk lists as soon as the chunks around it are there, too. */
	private static boolean completed(LevelChunk chunk) {
		return Arrays.stream(chunk.getPostProcessing()).allMatch(places -> places == null || places.isEmpty());
	}

	private static List<String> wrong(ServerLevel level, Map<Pos, WantedBlock> blocks) {
		List<String> wrong = new ArrayList<>();
		blocks.forEach((place, wanted) -> {
			BlockPos pos = CORNER.offset(place.x(), place.y(), place.z());
			BlockState state = level.getBlockState(pos);
			String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
			String problem = null;
			if (!id.equals(wanted.id()) || !wanted.matches(BlockSurroundings.properties(state))) problem = "is " + state;
			else if (!state.canSurvive(level, pos)) problem = "cannot stay";
			else if (Block.updateFromNeighbourShapes(state, level, pos) != state) problem = "has the wrong shape, " + state;
			else if (state.hasBlockEntity() && level.getChunkAt(pos).getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK) == null) problem = "is not listed";
			if (problem != null) wrong.add(wanted.id() + " at " + place + " " + problem);
		});
		return wrong;
	}

	/** @param signs what each sign should say, line by line */
	private static List<String> misread(ServerLevel level, Map<Pos, String> signs) {
		List<String> wrong = new ArrayList<>();
		signs.forEach((place, wanted) -> {
			String text = level.getBlockEntity(CORNER.offset(place.x(), place.y(), place.z())) instanceof SignBlockEntity sign
				? sign.getText(SignTextSlot.FRONT).getMessages(false).stream().map(Component::getString).filter(line -> !line.isEmpty()).collect(Collectors.joining(BAR))
				: null;
			if (!wanted.equals(text)) wrong.add(place + " says " + text + " instead of " + wanted);
		});
		return wrong;
	}

	private static void run(Path folder, String... command) throws IOException, InterruptedException {
		int exit = new ProcessBuilder(command).directory(folder.toFile()).inheritIO().start().waitFor();
		if (exit != 0) throw new AssertionError(String.join(" ", command) + " ended with " + exit);
	}

	/** Puts what the archive holds in place of the world that the test made. */
	private static void replace(Path save, Path archive) throws IOException {
		try (Stream<Path> old = Files.walk(save)) {
			for (Path path : old.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
		}
		try (var in = new ZipInputStream(Files.newInputStream(archive))) {
			for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
				// Without the name of the folder, which is that of the project.
				Path target = save.resolve(entry.getName().substring(PROJECT.length() + 1));
				Files.createDirectories(target.getParent());
				Files.copy(in, target);
			}
		}
	}
}
