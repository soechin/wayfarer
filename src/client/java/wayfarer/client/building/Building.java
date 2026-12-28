package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.LastSeen;
import wayfarer.core.building.Need;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** Builds what the AI has designed, one {@link BuildWork} or {@link CommandWork} at a time, or counts what it takes. Client thread only. */
public final class Building {
	private final PlayerControl control;
	/** What was in the places of the design that was built last, for the next call. */
	private final LastSeen<BlockState> seen = new LastSeen<>();
	/** Where that was. In another world the places are others. */
	private WeakReference<Level> world = new WeakReference<>(null);

	public Building(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can build this, and starts until {@code cancelled} is done. For a player in the air it starts a {@link Landing} instead, so
	 * that what they do begins on the ground.
	 *
	 * @param before   the building to go on with, or null for a new one
	 * @param helpers  the helper blocks that an earlier call has left there, each with its id
	 * @param goesOn   whether the next call will know of the building and of its helper blocks when this one does not finish it
	 * @param remember is told what is left of it again and again, and for the last time before the reply comes; not when the work does not begin
	 */
	public Started start(Blueprint design, Unfinished before, Map<Pos, String> helpers, boolean goesOn, Consumer<Unfinished> remember, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("place");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, design, before, helpers, goesOn, remember), cancelled);
	}

	private Ready ready(LocalPlayer player, Blueprint design, Unfinished before, Map<Pos, String> helpers, boolean goesOn, Consumer<Unfinished> remember) {
		ToolResult refused = refusal(player, design, before);
		if (refused != null) return Ready.answered(refused);
		Site site = site(player, design);
		seen.keep(design.blocks().keySet());
		if (CommandWork.isPossible(player)) return Ready.to(new CommandWork(player, site, helpers, remember));
		List<Pos> left = site.left();
		ToolResult tooMany = BuildRules.tooMany(BuildReport.left(site.needs()));
		if (tooMany != null) return Ready.answered(tooMany);
		return from(player, Walking.around(player), left, "build", new BuildWork(player, site, helpers, goesOn, remember));
	}

	/**
	 * The work, when it can begin where the player is; for one in the air a {@link Landing}, or else why not.
	 *
	 * @param grid the world as this work walks in it
	 * @param left where there is something to do; with nothing to do it does not matter where the player is
	 * @param tool the name of the tool
	 */
	static Ready from(LocalPlayer player, Grid grid, List<Pos> left, String tool, Action work) {
		Pos place = Walking.place(player, grid);
		Pos nearest = left.stream().min(Comparator.comparingDouble(place::distance)).orElse(null);
		if (nearest == null) return Ready.to(work);
		ToolResult unable = Walking.unable(player, place, Goal.at(nearest));
		if (unable != null) return Ready.answered(unable);
		if (Landing.isNeeded(player)) return Ready.to(new Landing(player, null, work.doing(), work.title()));
		return grid.standable(place) || grid.swims(place) ? Ready.to(work) : Ready.answered(Walking.noStart(player, tool, ""));
	}

	/** The answer when the AI only wants to know how many blocks it takes; the arguments are those of {@link #start}. */
	public ToolResult count(Blueprint design, Unfinished before, Map<Pos, String> helpers, Consumer<Unfinished> remember) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		ToolResult refused = refusal(player, design, before);
		if (refused != null) return refused;
		Site site = site(player, design);
		seen.keep(design.blocks().keySet());
		List<Need> needs = site.needs();
		ToolResult tooMany = BuildRules.tooMany(BuildReport.left(needs));
		if (tooMany != null && !CommandWork.isPossible(player)) return tooMany;
		remember.accept(site.unfinished(needs, site.stillThere(helpers)));
		return BuildReport.counted(design, needs, (int) site.left().stream().filter(place -> !site.isKnown(place)).count(), before != null);
	}

	/** What is left of a building as far as is known, or null when some of it was never seen. */
	public Unfinished recount(Unfinished building) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || refusal(player, building.design(), building) != null) return null;
		Site site = site(player, building.design());
		return building.design().blocks().keySet().stream().allMatch(site::isKnown) ? site.unfinished(site.needs(), site.stillThere(building.helpers())) : null;
	}

	private static ToolResult refusal(LocalPlayer player, Blueprint design, Unfinished before) {
		ToolResult elsewhere = before == null ? null : before.refusal(player.level().dimension().identifier().toString());
		if (elsewhere != null) return elsewhere;
		ToolResult outside = Plot.outsideWorld(player, "the design", design.boxWithHalves());
		return outside != null ? outside : Materials.refusal(player, design.blocks().values());
	}

	private Site site(LocalPlayer player, Blueprint design) {
		if (!world.refersTo(player.level())) {
			world = new WeakReference<>(player.level());
			seen.keep(Set.of());
		}
		return new Site(player, design, new LevelGrid(player), seen);
	}
}
