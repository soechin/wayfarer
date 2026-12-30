package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import wayfarer.client.nav.Walking;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.road.Worksite;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.TearList;
import wayfarer.core.building.TearRules;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** Takes down what somebody has placed, one {@link TearWork} at a time. Client thread only. */
public final class Tearing {
	private final PlayerControl control;
	private final LeftHelpers standing;
	private final LeftItems left = new LeftItems();

	/** @param standing what this tool and the others that dig have left */
	public Tearing(PlayerControl control, LeftHelpers standing) {
		this.control = control;
		this.standing = standing;
	}

	/**
	 * Checks whether the player can take these blocks down, and starts until {@code cancelled} is done. For a player in the air it starts a
	 * {@link wayfarer.client.nav.Landing} instead, so that what they do begins on the ground.
	 *
	 * @param natural whether what the world itself makes goes as well
	 * @param helpers the helper blocks that a call of {@code build} has left, each with its id
	 * @param tell    is told all places from which blocks were taken, again and again
	 */
	public Started start(TearList list, boolean natural, Map<Pos, String> helpers, Consumer<Set<Pos>> tell, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, list, natural, helpers, tell), cancelled);
	}

	private Ready ready(LocalPlayer player, TearList list, boolean natural, Map<Pos, String> helpers, Consumer<Set<Pos>> tell) {
		ToolResult unknown = TearRules.unknown(list.ids().stream().filter(id -> BlockSurroundings.block(id) == null && !(Carried.item(id) instanceof BlockItem)).toList());
		if (unknown != null) return Ready.answered(unknown);
		ToolResult outside = Worksite.outsideWorld(player, "the box around all blocks", list.box());
		if (outside != null) return Ready.answered(outside);
		Map<Pos, String> placed = new HashMap<>(helpers);
		placed.putAll(standing.at(player, list.box()));
		TearSite site = new TearSite(player, list, natural, placed);
		List<Pos> go = List.copyOf(site.look(_ -> false).go());
		ToolResult tooMany = TearRules.tooMany(go.size());
		if (tooMany != null) return Ready.answered(tooMany);
		return Worksite.ready(player, Walking.around(player).withoutDoorways(), go, "tear_down", new TearWork(player, site, left.in(player.level()), standing, tell));
	}
}
