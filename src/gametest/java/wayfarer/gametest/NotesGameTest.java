package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import wayfarer.gametest.mixin.JoinedServer;
import wayfarer.gametest.mixin.OwnServer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * What {@code write_note} writes is in the save folder of the world, and {@code read_notes} tells it again after the world was left and
 * opened again, but not in another world. The first reply after opening it tells that there are notes, and so does the first one to an AI
 * that connects later. Outside a world both refuse. Those of a world on a server are in the folder of the game, and are found again by the name
 * of a LAN world or a Realm, or by the address of any other server.
 */
public class NotesGameTest implements FabricClientGameTest {
	private static final String NOTES = "OK n=2\n- note name=bed text=\"12,64,-5 in the overworld, 'home'\"\n- note name=wishes text=\"a cabin by the river\"";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp = connect();
		String outside = "ERR NOT_IN_WORLD | not in a world | hint=ask the player to open a world, then call get_status";
		check(outside, mcp.call(ctx, "read_notes"), "reading on the title screen");
		check(outside, write(ctx, mcp, "bed", "x"), "writing on the title screen");

		TestWorldSave save;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			save = world.getWorldSave();
			check("OK n=0", mcp.call(ctx, "read_notes"), "in a new world");
			check("OK name=bed n=1", write(ctx, mcp, "bed", "under a tree"), "writing the first one");
			check("OK name=wishes n=2", write(ctx, mcp, "wishes", "a cabin\nby the river"), "writing a second one");
			check("OK name=bed n=2 was=\"under a tree\"", write(ctx, mcp, "bed", "12,64,-5 in the overworld, \"home\""), "writing one again");
			check("OK name=mine n=3", write(ctx, mcp, "mine", "north"), "writing a third one");
			check("OK name=mine removed=true n=2 was=\"north\"", write(ctx, mcp, "mine", null), "removing it");
			check(NOTES, mcp.call(ctx, "read_notes"), "after writing");
			checkFile(ctx.computeOnClient(mc -> mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT)));
		}
		try (TestSingleplayerContext _ = ctx.worldBuilder().create()) {
			expectEvent(false, mcp.call(ctx, "get_status"), "in another world");
			check("OK n=0", mcp.call(ctx, "read_notes"), "in another world");
		}
		try (TestSingleplayerContext _ = save.open()) {
			expectEvent(true, mcp.call(ctx, "get_status"), "in the first reply after opening the world again");
			expectEvent(false, mcp.call(ctx, "get_status"), "in the second reply");
			check(NOTES, mcp.call(ctx, "read_notes"), "after opening the world again");
			McpTestClient next = connect();
			expectEvent(true, next.call(ctx, "get_status"), "in the first reply to an AI that has just connected");
			expectEvent(false, next.call(ctx, "get_status"), "in the second reply to it");
			checkServers(ctx, next);
			check(NOTES, next.call(ctx, "read_notes"), "after all the servers");
		}
	}

	private static void checkServers(ClientGameTestContext ctx, McpTestClient mcp) {
		ServerData lan = new ServerData("Steve - New World", "192.168.1.5:50123", ServerData.Type.LAN);
		on(ctx, lan, () -> {
			check("OK n=0", mcp.call(ctx, "read_notes"), "in a LAN world");
			check("OK name=bed n=1", write(ctx, mcp, "bed", "on LAN"), "writing in a LAN world");
		});
		on(ctx, new ServerData("Steve - New World", "192.168.1.7:61000", ServerData.Type.LAN), () ->
			check("OK n=1\n- note name=bed text=\"on LAN\"", mcp.call(ctx, "read_notes"), "in the same LAN world with another address"));
		on(ctx, new ServerData("Steve - Old World", lan.ip, ServerData.Type.LAN), () ->
			check("OK n=0", mcp.call(ctx, "read_notes"), "in another LAN world with the same address"));

		on(ctx, new ServerData(lan.name, lan.ip, ServerData.Type.REALM), () -> {
			check("OK n=0", mcp.call(ctx, "read_notes"), "in a Realm");
			check("OK name=bed n=1", write(ctx, mcp, "bed", "in a Realm"), "writing in a Realm");
		});
		on(ctx, new ServerData(lan.name, "10.0.0.1:3000", ServerData.Type.REALM), () ->
			check("OK n=1\n- note name=bed text=\"in a Realm\"", mcp.call(ctx, "read_notes"), "in the same Realm with another address"));

		on(ctx, new ServerData(lan.name, "Play.Example.com", ServerData.Type.OTHER), () -> {
			check("OK n=0", mcp.call(ctx, "read_notes"), "on a server");
			check("OK name=bed n=1", write(ctx, mcp, "bed", "on a server"), "writing on a server");
		});
		on(ctx, new ServerData("Minecraft Server", "play.example.com:25565", ServerData.Type.OTHER), () ->
			check("OK n=1\n- note name=bed text=\"on a server\"", mcp.call(ctx, "read_notes"), "on the same server with another name in the list"));
		on(ctx, new ServerData(lan.name, "play.example.com:25566", ServerData.Type.OTHER), () ->
			check("OK n=0", mcp.call(ctx, "read_notes"), "on another server at the same address"));

		on(ctx, null, () -> check("ERR NOT_ALLOWED | the game does not say which server this is, so its notes could not be found again"
			+ " | hint=go on without notes", mcp.call(ctx, "read_notes"), "on a server that the game knows nothing of"));

		Path folder = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("wayfarer").resolve("notes"));
		try (Stream<Path> worlds = Files.list(folder)) {
			check("[lan, realm, server]", worlds.filter(world -> Files.exists(world.resolve("notes.json")))
				.map(world -> world.getFileName().toString().replaceFirst("-.*", "")).sorted().toList().toString(), "in the folder of the game");
		} catch (IOException e) {
			throw new AssertionError("the notes should be in " + folder, e);
		}
	}

	/** Runs {@code checks} while the game believes that the player has joined {@code server}, because the tests have no second game to join. */
	private static void on(ClientGameTestContext ctx, ServerData server, Runnable checks) {
		AtomicReference<IntegratedServer> own = new AtomicReference<>();
		ctx.runOnClient(mc -> {
			own.set(mc.getSingleplayerServer());
			join(mc, null, server);
		});
		try {
			checks.run();
		} finally {
			ctx.runOnClient(mc -> join(mc, own.get(), null));
		}
	}

	private static void join(Minecraft mc, IntegratedServer own, ServerData server) {
		((OwnServer) mc).wayfarer$setSingleplayerServer(own);
		((JoinedServer) mc.getConnection()).wayfarer$setServerData(server);
	}

	private static McpTestClient connect() {
		try {
			return McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
	}

	private static void expectEvent(boolean expected, String reply, String when) {
		if (!reply.startsWith("OK in_world=true ") || reply.endsWith("\nevents\n- notes n=2") != expected || reply.contains("- notes") != expected) {
			throw new AssertionError(when + " there should be " + (expected ? "the event" : "no event") + " about notes, but was <" + reply + ">");
		}
	}

	/** @param text null to leave it out */
	private static String write(ClientGameTestContext ctx, McpTestClient mcp, String name, String text) {
		JsonObject args = new JsonObject();
		args.addProperty("name", name);
		if (text != null) args.addProperty("text", text);
		return mcp.call(ctx, "write_note", args);
	}

	private static void checkFile(Path world) {
		if (!Files.exists(world.resolve("level.dat"))) throw new AssertionError(world + " should be the save folder of the world");
		try {
			check("{\n  \"bed\": \"12,64,-5 in the overworld, 'home'\",\n  \"wishes\": \"a cabin by the river\"\n}",
				Files.readString(world.resolve("wayfarer").resolve("notes.json")), "in the file");
		} catch (IOException e) {
			throw new AssertionError("the notes should be in " + world, e);
		}
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("notes " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
