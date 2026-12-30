package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import wayfarer.client.nav.Walking;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.road.Worksite;
import wayfarer.core.building.LevelArea;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/** Makes the ground of an area flat, one {@link LevelWork} at a time. Client thread only. */
public final class Leveling {
	private final PlayerControl control;
	private final LeftHelpers helpers;
	private final LeftItems left = new LeftItems();
	/** Where the last call was, and with it what is known of there. */
	private WeakReference<Level> world = new WeakReference<>(null);
	private GrownTrees trees;

	/** @param helpers what this tool and the others that dig have left */
	public Leveling(PlayerControl control, LeftHelpers helpers) {
		this.control = control;
		this.helpers = helpers;
	}

	/**
	 * Checks whether the player can level this area, and starts until {@code cancelled} is done. For a player in the air it starts a
	 * {@link wayfarer.client.nav.Landing} instead, so that what they do begins on the ground.
	 */
	public Started start(LevelArea area, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, area), cancelled);
	}

	private Ready ready(LocalPlayer player, LevelArea area) {
		ToolResult outside = Worksite.outsideWorld(player, "the area", area.all());
		if (outside != null) return Ready.answered(outside);
		if (!world.refersTo(player.level())) {
			world = new WeakReference<>(player.level());
			trees = new GrownTrees();
		}
		trees.lookAgain();
		Terrain terrain = new Terrain(player, area, trees);
		Terrain.Todo todo = terrain.look();
		ToolResult tooMuch = LevelArea.tooMuch(todo.size());
		if (tooMuch != null) return Ready.answered(tooMuch);
		List<Pos> places = Stream.concat(todo.dig().stream(), todo.fill().stream()).toList();
		return Worksite.ready(player, Walking.around(player).withoutDoorways(), places, "level_ground", new LevelWork(player, terrain, left.in(player.level()), helpers));
	}
}
