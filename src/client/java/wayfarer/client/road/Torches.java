package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.Ready;
import wayfarer.client.placing.Placing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Darkness;

import java.util.Map;
import java.util.function.Predicate;

/**
 * The torches that the player puts up on the way, as long as they carry any: one on the floor where they stand when it is {@link Darkness dark}
 * there. Nothing depends on them, so the work goes on when one cannot be placed. One object for each call of a tool. Client thread only.
 */
public final class Torches {
	/**
	 * How many blocks the light of a torch reaches, and so how far apart they stand at least where it is dark. Vanilla: it gets 1 weaker with each
	 * block, and monsters appear only where there is none ({@code DimensionType.monsterSpawnBlockLightLimit}).
	 */
	public static final int LIGHT = Blocks.TORCH.defaultBlockState().getLightEmission();

	private final LocalPlayer player;
	private final Predicate<Pos> where;
	/** Where the last one was to go. One that does not hold there, as on leaves, is not tried again before the player is somewhere else. */
	private Pos last;
	/** Whether one could not be placed that should have held, as on a server that does not allow it. */
	private boolean failed;
	private int placed;

	public Torches(LocalPlayer player) {
		this(player, _ -> true);
	}

	/** @param where in which places the player may put one up */
	public Torches(LocalPlayer player, Predicate<Pos> where) {
		this.player = player;
		this.where = where;
	}

	/** Putting up a torch where the player stands, or null when there is none to put up. */
	public Ready ready(Pos place) {
		if (failed || place.equals(last) || !where.test(place) || Carried.count(player, Items.TORCH) == 0 || !isDark(place)) return null;
		last = place;
		Ready torch = Placing.ready(player, BlockSurroundings.at(place), new WantedBlock(Carried.id(Items.TORCH), Map.of()));
		return torch.action() == null ? null : torch;
	}

	/** To be told how it ended. */
	public void ended(ToolResult result) {
		if (result.ok()) placed++;
		else failed = true;
	}

	/** How many were put up, or null for none, as it is written in a reply. */
	public Integer placed() {
		return placed > 0 ? placed : null;
	}

	/** Whether there is nothing in the place that a torch would replace, such as grass, and it needs one. */
	private boolean isDark(Pos place) {
		return player.level().getBlockState(BlockSurroundings.at(place)).isAir() && Darkness.needsTorch(light(LightLayer.BLOCK, place), light(LightLayer.SKY, place),
			player.level().dimensionType().monsterSpawnBlockLightLimit(), LIGHT);
	}

	/** Vanilla brings it up to date once a frame ({@code ClientLevel.update}), so it is right by the time that the player gets into a place just dug. */
	private int light(LightLayer from, Pos place) {
		return player.level().getBrightness(from, BlockSurroundings.at(place));
	}
}
