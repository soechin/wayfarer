package wayfarer.client;

import wayfarer.Wayfarer;
import wayfarer.client.attacking.Blocking;
import wayfarer.client.attacking.Attackers;
import wayfarer.client.attacking.Defending;
import wayfarer.client.attacking.Dodging;
import wayfarer.client.attacking.DragonDodging;
import wayfarer.client.attacking.HittingBack;
import wayfarer.client.building.Building;
import wayfarer.client.building.LeftHelpers;
import wayfarer.client.chatting.Chat;
import wayfarer.client.control.LateScreens;
import wayfarer.client.control.LostFocus;
import wayfarer.client.control.MouseLook;
import wayfarer.client.control.OffHand;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.SentLook;
import wayfarer.client.control.Watchable;
import wayfarer.client.escaping.Escaping;
import wayfarer.client.escaping.Falling;
import wayfarer.client.escaping.LeavingBreath;
import wayfarer.client.marks.Marks;
import wayfarer.client.respawning.DeathWatch;
import wayfarer.client.road.PickingUp;
import wayfarer.client.tools.AnvilTool;
import wayfarer.client.tools.AttackTool;
import wayfarer.client.tools.BarterTool;
import wayfarer.client.tools.BreakBlockTool;
import wayfarer.client.tools.BrewTool;
import wayfarer.client.tools.BuildTool;
import wayfarer.client.tools.ChestTool;
import wayfarer.client.tools.CraftTool;
import wayfarer.client.tools.CutStoneTool;
import wayfarer.client.tools.DesignTools;
import wayfarer.client.tools.DropTool;
import wayfarer.client.tools.EatTool;
import wayfarer.client.tools.EnchantTool;
import wayfarer.client.tools.EnterPortalTool;
import wayfarer.client.tools.EquipTool;
import wayfarer.client.tools.FarmTool;
import wayfarer.client.tools.FindBlocksTool;
import wayfarer.client.tools.FindDarkPlacesTool;
import wayfarer.client.tools.FindMobsTool;
import wayfarer.client.tools.FindPlacesTool;
import wayfarer.client.tools.FishTool;
import wayfarer.client.tools.GetStatusTool;
import wayfarer.client.tools.GetSurroundingsTool;
import wayfarer.client.tools.GotoTool;
import wayfarer.client.tools.GrindstoneTool;
import wayfarer.client.tools.InspectAreaTool;
import wayfarer.client.tools.LevelGroundTool;
import wayfarer.client.tools.MakePathTool;
import wayfarer.client.tools.MineTool;
import wayfarer.client.tools.NotesTools;
import wayfarer.client.tools.OrderPetTool;
import wayfarer.client.tools.PenAnimalTool;
import wayfarer.client.tools.PlaceBlockTool;
import wayfarer.client.tools.ReadTextTool;
import wayfarer.client.tools.RespawnTool;
import wayfarer.client.tools.SailTool;
import wayfarer.client.tools.SayTool;
import wayfarer.client.tools.ShootTool;
import wayfarer.client.tools.SleepTool;
import wayfarer.client.tools.SmeltTool;
import wayfarer.client.tools.SmithTool;
import wayfarer.client.tools.SwitchBlockTool;
import wayfarer.client.tools.TakePictureTool;
import wayfarer.client.tools.TearDownTool;
import wayfarer.client.tools.TradeTool;
import wayfarer.client.tools.UseTool;
import wayfarer.client.tools.WriteTextTool;
import wayfarer.client.world.BrewWatch;
import wayfarer.client.world.FreezeWatch;
import wayfarer.client.world.FurnaceWatch;
import wayfarer.client.world.LootWatch;
import wayfarer.client.world.OthersWatch;
import wayfarer.client.world.PlaceWatch;
import wayfarer.client.world.RoomWatch;
import wayfarer.client.world.SkyWatch;
import wayfarer.client.world.WearWatch;
import wayfarer.client.world.WorldNotes;
import wayfarer.core.brewing.BrewNews;
import wayfarer.core.chatting.ChatNews;
import wayfarer.core.control.Control;
import wayfarer.core.control.HudLine;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.notes.NotesNews;
import wayfarer.core.observe.FreezeNews;
import wayfarer.core.observe.RoomNews;
import wayfarer.core.observe.SkyNews;
import wayfarer.core.observe.WearNews;
import wayfarer.core.others.OthersNews;
import wayfarer.core.respawning.DeathNews;
import wayfarer.core.smelting.FurnaceNews;
import wayfarer.mcp.McpServer;
import wayfarer.mcp.RuntimeFile;
import wayfarer.mcp.ToolRegistry;
import wayfarer.notes.DesignFolder;
import wayfarer.notes.DesignWriter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class WayfarerClient implements ClientModInitializer {
	/**
	 * Design choice: a fixed starting port keeps the address the same across restarts. Picked to be unlikely to
	 * clash with other programs; not checked against the IANA registry. The next free port is used if it is taken. Cost: a client that was given the
	 * address by hand does not find the game then; {@code runtime.json} has the right one.
	 */
	public static final int PREFERRED_PORT = 47800;

	private final Control control = new Control();
	/** Runs as long as the game; CLIENT_STOPPING closes it. */
	private McpServer server;
	private volatile boolean running;
	/** Null without a folder for the connection info: then there are no tools. */
	private PlayerControl player;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category keys = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Wayfarer.MOD_ID, "main"));
		ReflexNews reflexes = new ReflexNews();
		PauseControls.register(control, () -> running, reflexes::goesOn, this::fights, this::doing, keys);
		LootWatch.register(control.loot());
		MouseKey.register(keys);
		LostFocus.register(control);
		Optional<Path> configured = RuntimeFile.home();
		if (configured.isEmpty()) {
			Wayfarer.LOGGER.error("MCP server not started: set -D{}=<folder> for runtime.json (./gradlew runClient sets build/wayfarer-home)",
				RuntimeFile.HOME_PROPERTY);
			return;
		}
		Path home = configured.get();

		DeathNews deaths = new DeathNews();
		DeathWatch.register(deaths);
		SkyNews sky = new SkyNews();
		SkyWatch.register(sky);
		FreezeNews freeze = new FreezeNews();
		FreezeWatch.register(freeze);
		FurnaceNews furnaces = new FurnaceNews();
		FurnaceWatch.register(furnaces);
		BrewNews brews = new BrewNews();
		BrewWatch.register(brews);
		WearNews wear = new WearNews();
		WearWatch.register(wear, control.notice(), () -> HudLine.showsNotice(control, reflexes.goesOn()));
		RoomNews room = new RoomNews();
		RoomWatch.register(room);
		OthersNews others = new OthersNews();
		OthersWatch.register(others);
		ChatNews said = new ChatNews();
		Chat chat = Chat.register(said);
		NotesNews notes = new NotesNews();
		WorldNotes.register(notes);
		Attackers attackers = new Attackers();
		Defending defending = new Defending(reflexes, attackers, PickingUp::andTellInShort);
		ToolRegistry registry = new ToolRegistry(control, reflexes, others, said, deaths, sky, freeze, furnaces, brews, wear, room, notes);
		GetStatusTool.register(registry, control, reflexes);
		GetSurroundingsTool.register(registry);
		FindBlocksTool.register(registry);
		FindMobsTool.register(registry);
		FindPlacesTool.register(registry, PlaceWatch.register());
		InspectAreaTool.register(registry);
		FindDarkPlacesTool.register(registry);
		TakePictureTool.register(registry);
		LateScreens.register();
		player = new PlayerControl(control, List.of(new Falling(), new HittingBack(), new Blocking(), new DragonDodging(attackers)),
			List.of(new Escaping(reflexes), new LeavingBreath(reflexes), defending), List.of(new Dodging(attackers)), new OffHand(attackers::areAfter), others);
		ClientTickEvents.START_CLIENT_TICK.register(player::tick);
		MouseLook.register(player);
		SentLook.register(player);
		Marks.register(player::watched, control::paused);
		GotoTool.register(registry, player);
		BreakBlockTool.register(registry, player);
		MineTool.register(registry, player);
		MakePathTool.register(registry, player);
		PlaceBlockTool.register(registry, player);
		Building building = new Building(player);
		BuildTool.register(registry, building);
		Path game = FabricLoader.getInstance().getGameDir();
		DesignFolder designs = new DesignFolder(game);
		designs.make();
		DesignTools.register(registry, building, designs, new DesignWriter(game));
		LeftHelpers left = new LeftHelpers();
		LevelGroundTool.register(registry, player, left);
		TearDownTool.register(registry, player, left);
		FarmTool.register(registry, player);
		CraftTool.register(registry, player);
		SmeltTool.register(registry, player, furnaces);
		BrewTool.register(registry, player, brews);
		ChestTool.register(registry, player);
		EnchantTool.register(registry, player);
		AnvilTool.register(registry, player);
		GrindstoneTool.register(registry, player);
		SmithTool.register(registry, player);
		CutStoneTool.register(registry, player);
		TradeTool.register(registry, player);
		EquipTool.register(registry, player);
		DropTool.register(registry, player);
		UseTool.register(registry, player);
		SwitchBlockTool.register(registry, player);
		FishTool.register(registry, player);
		BarterTool.register(registry, player);
		PenAnimalTool.register(registry, player);
		OrderPetTool.register(registry, player);
		AttackTool.register(registry, player, attackers);
		ShootTool.register(registry, player);
		SailTool.register(registry, player, attackers::isUnderFire);
		EnterPortalTool.register(registry, player);
		EatTool.register(registry, player);
		SleepTool.register(registry, player);
		RespawnTool.register(registry, player, deaths);
		ReadTextTool.register(registry, player);
		WriteTextTool.register(registry, player);
		SayTool.register(registry, chat);
		NotesTools.register(registry, notes);

		String token = McpServer.newToken();
		String version = FabricLoader.getInstance().getModContainer(Wayfarer.MOD_ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
		server = new McpServer(registry, token, version);
		RuntimeFile file;
		try {
			int port = server.start(PREFERRED_PORT);
			file = RuntimeFile.write(home, port, token);
			Wayfarer.LOGGER.info("MCP server on 127.0.0.1:{}, connection info in {}", port, file.path());
			running = true;
		} catch (IOException e) {
			Wayfarer.LOGGER.error("Could not start the MCP server", e);
			server.close();
			return;
		}
		ClientLifecycleEvents.CLIENT_STOPPING.register(_ -> {
			server.close();
			file.delete();
		});
	}

	/** Whether the player is fighting a mob now. */
	private boolean fights() {
		Watchable watched = player == null ? null : player.watched();
		return watched != null && watched.foe() != null;
	}

	/** For the HUD line: what the player is doing and how far they have come, or null. */
	private Phrase doing() {
		Watchable watched = player == null ? null : player.watched();
		if (watched == null) return null;
		String howFar = watched.howFar();
		return howFar == null ? watched.title() : HudText.PROGRESS.of(watched.title(), howFar);
	}
}
