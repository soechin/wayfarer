package wayfarer.client.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Trees;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.hud.HudText;
import wayfarer.core.mining.Amount;
import wayfarer.core.mining.GatherRules;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.MineRules;
import wayfarer.core.mining.Tunnel;
import wayfarer.core.mining.Vein;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.BlockIds;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/** Mines veins, fells trees and digs tunnels into ground and rock, one {@link MiningSteps work} at a time. Client thread only. */
public final class Mining {
	private final PlayerControl control;
	/** What was left of the last vein or tree when its work ended. These blocks need not be connected any more, but still belong together. */
	private List<Pos> last = List.of();
	/** The tunnel with which the next call goes on, for each kind of ground and rock by what that drops, see {@link FloorBlocks#like}. */
	private final Map<String, Tunnel> tunnels = new HashMap<>();
	/** Where all that was. */
	private WeakReference<Level> world = new WeakReference<>(null);

	public Mining(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can mine what is connected with the block at {@code pos}, and starts until {@code cancelled} is done. For a player in the
	 * air it starts a {@link Landing} instead, because what they reach depends on where they come down.
	 *
	 * @param count how many blocks the AI wants, see {@link Amount}
	 * @param wish  with what
	 */
	public Started start(BlockPos pos, int count, ToolWish wish, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unfit = Tools.refusal(player, wish);
		return control.start(player, unfit != null ? Ready.answered(unfit) : ready(player, pos, count, wish), cancelled);
	}

	private Ready ready(LocalPlayer player, BlockPos pos, int count, ToolWish wish) {
		Pos start = BlockSurroundings.pos(pos);
		Grid grid = MiningSteps.around(player);
		Pos place = Walking.place(player, grid);
		ToolResult unable = Walking.unable(player, place, Goal.at(start));
		if (unable != null) return Ready.answered(unable);
		if (grid.cell(start).kind() == Cell.Kind.UNLOADED) {
			return Ready.answered(ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.text(pos) + " is not loaded, so its block is unknown"));
		}
		BlockState state = player.level().getBlockState(pos);
		Lode lode = Lode.of(BlockSurroundings.id(state));
		if (lode == null) return Ready.answered(MineRules.notLode(BlockSurroundings.name(player.level(), pos)));
		if (Landing.isNeeded(player)) {
			return Landing.ready(player, "mining " + lode.name() + " at " + BlockSurroundings.text(pos), HudText.MINING.of(Names.of(state)));
		}
		if (grid.swims(place)) return Ready.answered(MineRules.inWater());
		if (!grid.standable(place)) return Ready.answered(Walking.noStart(player, "mine", ""));
		forgetOtherWorlds(player.level());
		boolean goesOn = last.contains(start);
		List<Pos> vein = Vein.around(start, goesOn ? last : List.of(), at -> lode.has(BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(at)))));
		if (lode.tree() && !goesOn && vein.stream().noneMatch(at -> Trees.hasLeaves(player.level(), BlockSurroundings.at(at)))) return Ready.answered(MineRules.noTree(lode.name()));
		MineWork work = new MineWork(player, lode, vein, count, wish, left -> last = left);
		ToolResult refused = refusal(player, state, pos, lode.name(), wish);
		if (refused != null) return Ready.answered(refused);
		if (!work.hasRoom(start)) return Ready.answered(MineRules.noRoom(work.drop(start)));
		last = List.of();
		return Ready.to(work);
	}

	/** The same for the kind of ground or rock with this id, see {@link TunnelWork}. */
	public Started gather(String id, int count, ToolWish wish, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableTo("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unfit = Tools.refusal(player, wish);
		return control.start(player, unfit != null ? Ready.answered(unfit) : readyToGather(player, id, count, wish), cancelled);
	}

	private Ready readyToGather(LocalPlayer player, String id, int count, ToolWish wish) {
		Block kind = BlockSurroundings.block(id);
		ToolResult unknown = BlockIds.refusal(List.of(new BlockIds.Asked(id, kind != null, false)));
		if (unknown != null) return Ready.answered(unknown);
		BlockState state = kind.defaultBlockState();
		String name = BlockSurroundings.id(state);
		ToolResult refused = GatherRules.refusal(name, Tools.hasSilkTouch(player, state, player.blockPosition(), wish));
		if (refused != null) return Ready.answered(refused);
		if (Landing.isNeeded(player)) return Landing.ready(player, "mining " + name, HudText.MINING.of(Names.of(kind)));
		Grid grid = MiningSteps.around(player);
		Pos place = Walking.place(player, grid);
		if (grid.swims(place)) return Ready.answered(MineRules.inWater());
		if (!grid.standable(place)) return Ready.answered(Walking.noStart(player, "mine", ""));
		forgetOtherWorlds(player.level());
		String drop = FloorBlocks.like(name);
		TunnelWork work = new TunnelWork(player, kind, count, wish, tunnels.get(drop), end -> tunnels.put(drop, end));
		ToolResult unable = refusal(player, state, player.blockPosition(), name, wish);
		if (unable != null) return Ready.answered(unable);
		return work.hasRoom() ? Ready.to(work) : Ready.answered(MineRules.noRoom("what " + name + " drops"));
	}

	private void forgetOtherWorlds(Level level) {
		if (world.refersTo(level)) return;
		world = new WeakReference<>(level);
		last = List.of();
		tunnels.clear();
	}

	/** Why such a tool gets nothing out of the block, or is to be repaired before it does, or null. */
	private static ToolResult refusal(LocalPlayer player, BlockState state, BlockPos pos, String name, ToolWish wish) {
		return switch (Tools.outcome(player, state, pos, wish)) {
			case NO_DROP -> wish.isAny() ? MineRules.noTool(name, Tools.needed(state)) : Tools.noDrop(player, state, wish);
			case WEARS_OUT -> MineRules.wornOut(name, !wish.isAny());
			case DROPS -> null;
		};
	}
}
