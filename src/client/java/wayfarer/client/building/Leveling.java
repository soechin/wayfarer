package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.LevelArea;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/** Makes the ground of an area flat, one {@link LevelWork} at a time. Client thread only. */
public final class Leveling {
	private final PlayerControl control;
	/** Where the last call was, and with it what is known of there. */
	private WeakReference<Level> world = new WeakReference<>(null);
	private GrownTrees trees;
	/** The numbers of the items that it has left there. */
	private final Set<Integer> lying = new HashSet<>();

	public Leveling(PlayerControl control) {
		this.control = control;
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
		Stream<Pos> ends = Stream.of(new Pos(area.floor().x1(), area.floor().y1(), area.floor().z1()), new Pos(area.free().x2(), area.free().y2(), area.free().z2()));
		if (ends.anyMatch(end -> !player.level().isInWorldBounds(BlockSurroundings.at(end)))) {
			return Ready.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the area reaches outside the world"));
		}
		if (!world.refersTo(player.level())) {
			world = new WeakReference<>(player.level());
			trees = new GrownTrees();
			lying.clear();
		}
		trees.lookAgain(player.level());
		Terrain terrain = new Terrain(player, area, trees);
		Terrain.Todo todo = terrain.look();
		ToolResult tooMuch = LevelArea.tooMuch(todo.size());
		if (tooMuch != null) return Ready.answered(tooMuch);
		List<Pos> places = Stream.concat(todo.dig().stream(), todo.fill().stream()).toList();
		return Building.from(player, places, "level_ground", new LevelWork(player, terrain, lying));
	}
}
