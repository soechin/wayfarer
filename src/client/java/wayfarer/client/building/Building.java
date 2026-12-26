package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Need;
import wayfarer.core.building.Unfinished;
import wayfarer.core.hud.HudText;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Builds what the AI has designed, one {@link BuildWork} at a time, or counts what it takes. Client thread only. */
public final class Building {
	private final PlayerControl control;

	public Building(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can build this, and starts until {@code cancelled} is done. For a player in the air it starts a {@link Landing} instead, so
	 * that what they do begins on the ground.
	 *
	 * @param before   the building to go on with, or null for a new one
	 * @param remember is told what is left of it when the work ends, before the reply comes; not when it does not begin
	 */
	public Started start(Blueprint design, Unfinished before, Consumer<Unfinished> remember, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("place");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, design, before, remember), cancelled);
	}

	private static Ready ready(LocalPlayer player, Blueprint design, Unfinished before, Consumer<Unfinished> remember) {
		ToolResult refused = refusal(player, design, before);
		if (refused != null) return Ready.answered(refused);
		Site site = site(player, design);
		List<Pos> left = site.left();
		ToolResult tooMany = BuildRules.tooMany(left.size());
		if (tooMany != null) return Ready.answered(tooMany);
		Grid grid = Walking.around(player).withoutDoorways();
		Pos place = Walking.place(player, grid);
		if (!left.isEmpty()) {
			Pos nearest = left.stream().min(Comparator.comparingDouble(place::distance)).orElseThrow();
			ToolResult unable = Walking.unable(player, place, Goal.at(nearest));
			if (unable != null) return Ready.answered(unable);
			if (Landing.isNeeded(player)) return Ready.to(new Landing(player, null, "building at " + design.box().text(), HudText.BUILDING.of()));
			if (!grid.standable(place) && !grid.swims(place)) return Ready.answered(Walking.noStart(player, "build", ""));
		}
		return Ready.to(new BuildWork(player, site, new HelperBlocks(FloorBlocks.ALL, design.blocks().values().stream().distinct().map(block -> Materials.item(block.id()))
			.collect(Collectors.toSet())), remember));
	}

	/** The answer when the AI only wants to know how many blocks it takes; the arguments are those of {@link #start}. */
	public ToolResult count(Blueprint design, Unfinished before, Consumer<Unfinished> remember) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		ToolResult refused = refusal(player, design, before);
		if (refused != null) return refused;
		Site site = site(player, design);
		List<Pos> left = site.left();
		ToolResult tooMany = BuildRules.tooMany(left.size());
		if (tooMany != null) return tooMany;
		List<Need> needs = site.needs(left);
		remember.accept(site.unfinished(needs));
		return BuildReport.counted(design, needs, (int) left.stream().filter(place -> !site.isLoaded(place)).count(), before != null);
	}

	private static ToolResult refusal(LocalPlayer player, Blueprint design, Unfinished before) {
		ToolResult elsewhere = before == null ? null : before.refusal(player.level().dimension().identifier().toString());
		return elsewhere != null ? elsewhere : Materials.refusal(player, design.blocks().values());
	}

	private static Site site(LocalPlayer player, Blueprint design) {
		return new Site(player, design, new LevelGrid(Minecraft.getInstance().level));
	}
}
