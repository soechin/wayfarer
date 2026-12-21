package wayfarer.client;

import wayfarer.Wayfarer;
import wayfarer.client.tools.StatusTool;
import wayfarer.mcp.McpServer;
import wayfarer.mcp.RuntimeFile;
import wayfarer.mcp.ToolRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

public class WayfarerClient implements ClientModInitializer {
	/** The first port tried; the next free one is used if it is taken. */
	public static final int PREFERRED_PORT = 47800;

	@Override
	@SuppressWarnings("PMD.CloseResource") // The server lives until CLIENT_STOPPING closes it.
	public void onInitializeClient() {
		Optional<Path> configured = RuntimeFile.home();
		if (configured.isEmpty()) {
			Wayfarer.LOGGER.error("MCP server not started: set -D{}=<folder> for runtime.json (./gradlew runClient sets build/wayfarer-home)",
				RuntimeFile.HOME_PROPERTY);
			return;
		}
		Path home = configured.get();

		ToolRegistry registry = new ToolRegistry();
		StatusTool.register(registry);

		String token = McpServer.newToken();
		String version = FabricLoader.getInstance().getModContainer(Wayfarer.MOD_ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
		McpServer server = new McpServer(registry, token, version);
		try {
			int port = server.start(PREFERRED_PORT);
			Path file = RuntimeFile.write(home, port, token);
			Wayfarer.LOGGER.info("MCP server on 127.0.0.1:{}, connection info in {}", port, file);
		} catch (IOException e) {
			Wayfarer.LOGGER.error("Could not start the MCP server", e);
			server.close();
			return;
		}
		ClientLifecycleEvents.CLIENT_STOPPING.register(_ -> {
			server.close();
			RuntimeFile.delete(home, token);
		});
	}
}
