package wayfarer.designer;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** A world that {@code designer.py world} writes, for the game to open. */
final class SavedDesign {
	private SavedDesign() {
	}

	/** Writes the design and its save anew, and puts it in place of a world that the game has made. */
	static TestWorldSave write(ClientGameTestContext ctx, String project) {
		TestWorldSave save;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			save = world.getWorldSave();
		}
		Path designer = designer(ctx);
		try {
			for (String command : List.of("generate", "world")) {
				run(designer, "python3", "-B", designer.resolve("designer.py").toString(), command, project);
			}
			replace(save.getSaveDirectory(), designer.resolve("reports").resolve(project).resolve(project + ".zip"), project);
		} catch (IOException | InterruptedException e) {
			throw new AssertionError("no save of " + project, e);
		}
		return save;
	}

	/** The folder of the designer in the checkout. The game runs in {@code build/run/<name of the run>}. */
	static Path designer(ClientGameTestContext ctx) {
		Path game = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().toAbsolutePath().normalize());
		return game.getParent().getParent().getParent().resolve("designer");
	}

	private static void run(Path folder, String... command) throws IOException, InterruptedException {
		int exit = new ProcessBuilder(command).directory(folder.toFile()).inheritIO().start().waitFor();
		if (exit != 0) throw new AssertionError(String.join(" ", command) + " ended with " + exit);
	}

	private static void replace(Path save, Path archive, String project) throws IOException {
		try (Stream<Path> old = Files.walk(save)) {
			for (Path path : old.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
		}
		try (var in = new ZipInputStream(Files.newInputStream(archive))) {
			for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
				// Without the name of the folder, which is that of the project.
				Path target = save.resolve(entry.getName().substring(project.length() + 1));
				Files.createDirectories(target.getParent());
				Files.copy(in, target);
			}
		}
	}
}
