package wayfarer.client.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.core.hud.HudText;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.MineRules;
import wayfarer.core.mining.Vein;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.Future;

/** Mines whole veins and fells whole trees, one {@link MineWork} at a time. Client thread only. */
public final class Mining {
	private final PlayerControl control;
	/** What was mined last. The blocks that are left of it need not be connected any more, but still belong together. */
	private List<Pos> last = List.of();
	/** Where that was. */
	private WeakReference<Level> world = new WeakReference<>(null);

	public Mining(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can mine what is connected with the block at {@code pos}, and starts until {@code cancelled} is done. For a player in the
	 * air it starts a {@link Landing} instead, because what they reach depends on where they come down.
	 */
	public Started start(BlockPos pos, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, pos), cancelled);
	}

	private Ready ready(LocalPlayer player, BlockPos pos) {
		Pos start = BlockSurroundings.pos(pos);
		Grid grid = new MineGrid(player);
		Pos place = Walking.place(player, grid);
		ToolResult unable = Walking.unable(player, place, Goal.at(start));
		if (unable != null) return Ready.answered(unable);
		if (grid.cell(start).kind() == Cell.Kind.UNLOADED) {
			return Ready.answered(ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.text(pos) + " is not loaded, so its block is unknown", "go closer with goto, then call it again"));
		}
		BlockState state = player.level().getBlockState(pos);
		Lode lode = Lode.of(BlockSurroundings.id(state));
		if (lode == null) return Ready.answered(MineRules.notLode(BlockSurroundings.name(player.level(), pos)));
		if (Landing.isNeeded(player)) {
			return Ready.to(new Landing(player, null, "mining " + lode.name() + " at " + BlockSurroundings.text(pos), HudText.MINING.of(Names.of(state))));
		}
		if (grid.swims(place)) return Ready.answered(MineRules.inWater());
		if (!grid.standable(place)) return Ready.answered(Walking.noStart(player, "mine", ""));
		boolean goesOn = world.refersTo(player.level()) && last.contains(start);
		List<Pos> vein = Vein.around(start, goesOn ? last : List.of(), at -> lode.has(BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(at)))));
		if (lode.tree() && !goesOn && vein.stream().noneMatch(at -> hasLeaves(player, BlockSurroundings.at(at)))) return Ready.answered(MineRules.noTree(lode.name()));
		MineWork work = new MineWork(player, lode, vein);
		return switch (Tools.outcome(player, state, pos)) {
			case NO_DROP -> Ready.answered(MineRules.noTool(lode, Tools.needed(state)));
			case WEARS_OUT -> Ready.answered(MineRules.wornOut(lode));
			case DROPS -> work.hasRoom() ? begin(player, work) : Ready.answered(MineRules.noRoom(lode));
		};
	}

	private Ready begin(LocalPlayer player, MineWork work) {
		world = new WeakReference<>(player.level());
		last = work.vein();
		return Ready.to(work);
	}

	/** Whether leaves have grown on the log, or what grows on a huge fungus instead. Vanilla: leaves that a player has placed are persistent. */
	private static boolean hasLeaves(LocalPlayer player, BlockPos log) {
		for (Direction side : Direction.values()) {
			BlockState state = player.level().getBlockState(log.relative(side));
			if (state.is(BlockTags.WART_BLOCKS) || state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) return true;
		}
		return false;
	}
}
