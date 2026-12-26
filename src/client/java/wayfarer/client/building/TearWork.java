package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.breaking.Tools;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.DigOrder;
import wayfarer.core.building.DugItems;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.Stop;
import wayfarer.core.building.TearReport;
import wayfarer.core.building.TearRules;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Taking down what somebody has placed: first what hangs on something else, then the rest from the top down. What the player walks on goes from its far end,
 * so that nothing of it is left where they do not get any more. Client thread only.
 */
final class TearWork extends DigWork {
	private final TearSite site;
	private final Consumer<Set<Pos>> tell;
	/** What there was to do at the last look. */
	private TearSite.Todo todo;
	/** How high the blocks reach that lie one on top of the other and are still to go, for each of them. */
	private final Map<Pos, Integer> tops = new HashMap<>();
	/** Whether ways over which the player gets to other blocks that are to go may go now, because nothing else can be done. The last one that leads away stays. */
	private boolean cutsWays;
	private int broke;
	private final Set<Pos> gone = new HashSet<>();

	/**
	 * @param lying as for {@link DigWork}
	 * @param tell  is told all places from which blocks were taken, again and again
	 */
	TearWork(LocalPlayer player, TearSite site, Set<Integer> lying, Consumer<Set<Pos>> tell) {
		super(player, site, ErrorCode.NOT_TORN_DOWN, lying);
		this.site = site;
		this.tell = tell;
		left = lookAgain();
	}

	@Override
	public String doing() {
		return "taking down blocks at " + site.box().text();
	}

	@Override
	public Phrase title() {
		return HudText.TEARING_DOWN.of();
	}

	@Override
	int done() {
		return broke;
	}

	@Override
	int lookAgain() {
		todo = site.look(helpers::has);
		return todo.go().size();
	}

	/** What hangs comes first, also so that doors are gone before the player needs to get in. The rest is done as for {@link LevelWork}, the highest layers first. */
	@Override
	List<Task> tasks() {
		tops.clear();
		List<Pos> fromTheTop = new ArrayList<>(todo.go());
		fromTheTop.sort(Collections.reverseOrder(Pos.UPWARD));
		for (Pos pos : fromTheTop) if (isOpen(pos)) tops.put(pos, tops.getOrDefault(pos.up(1), pos.y()));
		List<Task> open = open(todo.go().stream().map(Task::digging)).toList();
		List<Task> hanging = open.stream().filter(task -> site.hangs(task.pos())).toList();
		if (!hanging.isEmpty()) return hanging;
		int highest = open.stream().mapToInt(task -> task.pos().y()).max().orElse(0);
		return open.stream().filter(task -> task.pos().y() >= DigOrder.lowestWith(highest)).toList();
	}

	@Override
	boolean mayFrom(int feet, int higher, Task task) {
		return task.pos().y() >= DigOrder.lowestFrom(feet) && !DigOrder.isTooHigh(feet + higher, tops.getOrDefault(task.pos(), task.pos().y()));
	}

	@Override
	boolean keepsWay(Look look, Pos from, Pos pos) {
		return super.keepsWay(look, from, pos) && (cutsWays || !look.cutsOff(from, pos, other -> !other.equals(pos) && tops.containsKey(other)));
	}

	@Override
	boolean begin(Look look, Task task) {
		if (!moving.isUpright()) return true;
		Pos pos = task.pos();
		BlockPos at = BlockSurroundings.at(pos);
		List<Pos> with = BlockSurroundings.goesWith(player.level(), at).stream().map(BlockSurroundings::pos).toList();
		Optional<Pos> stays = with.stream().filter(other -> !other.equals(pos) && !mayGo(other)).findFirst();
		if (stays.isPresent()) {
			attempts.giveUp(pos, BlockSurroundings.name(player.level(), BlockSurroundings.at(stays.get())) + NaturalBlocks.GOES_WITH_IT);
			return false;
		}
		if (!gathering.hasRoom(with.stream().flatMap(this::drops))) {
			stop = Stop.INVENTORY_FULL;
			return true;
		}
		if (!progress.hasTimeFor(Tools.ticks(player, site.state(pos), at).orElse(0) + helpers.ticks())) return true;
		// What falls is not gone, but lies farther down.
		List<Pos> named = with.stream().filter(other -> other.equals(pos) || todo.go().contains(other) && !BlockSurroundings.falls(site.state(other))).toList();
		return begin(look, pos, Breaking.ready(player, at, false), () -> {
			broke += named.size();
			gone.addAll(with);
			tell.accept(Set.copyOf(gone));
		});
	}

	/** Whether a block may come off or down with another one: when it is to go as well, or is natural. */
	private boolean mayGo(Pos pos) {
		return todo.go().contains(pos) || NaturalDigging.isNatural(site.state(pos)) || Optional.ofNullable(site.otherHalf(pos)).filter(todo.go()::contains).isPresent();
	}

	/** What the inventory has to have room for when the block there goes. */
	private Stream<ItemStack> drops(Pos pos) {
		BlockState state = site.state(pos);
		String id = BlockSurroundings.id(state);
		if (DugItems.isLost(id)) return Stream.empty();
		return DugItems.of(id, Carried.id(state.getBlock().asItem())).map(item -> Stream.of(new ItemStack(Carried.item(item), DugItems.count(BlockSurroundings.properties(state)))))
			// Two items that do not stack, because it can be two things at once, such as a pot and its plant.
			.orElseGet(() -> Stream.of(new ItemStack(Items.SHEARS), new ItemStack(Items.SHEARS)));
	}

	@Override
	void worked() {
		super.worked();
		cutsWays = false;
	}

	@Override
	boolean goOn(Look look, List<Task> tasks, Reachable reachable) {
		if (go(look, reachable, 0) || moving.clear(look, _ -> false) || go(look, reachable, helpers.growth())) return true;
		// What is below can be in reach although the highest layers are not, and what goes there can open a way to these.
		if (leave(tasks) || tryAgain()) return true;
		if (!cutsWays && !tops.isEmpty()) {
			cutsWays = true;
			forgetReach();
			return true;
		}
		if (comesDown(look)) return true;
		end();
		return false;
	}

	/** Begins with the block under the player's feet, as on top of a pole, if they fall only one block; answers whether they do. */
	private boolean comesDown(Look look) {
		Pos under = look.place.down(1);
		return tops.containsKey(under) && attempts.mayTry(under, look.place) && TearRules.mayBreakUnderFeet(look.blocks, look.place) && begin(look, Task.digging(under));
	}

	@Override
	ToolResult report() {
		return report(look()).told(stop, new TearReport.Scene(BlockSurroundings.text(player.blockPosition()), gathering.got(), gathering.lying()));
	}

	@Override
	ToolResult addTo(ToolResult error) {
		return report(null).addTo(error);
	}

	/** @param look for the reasons, or null when nobody can look around any more */
	private TearReport report(Look look) {
		tellWhatLies();
		lookAgain();
		List<BlockLines.Block> all = new ArrayList<>();
		todo.go().forEach(pos -> all.add(new BlockLines.Block(pos, site.there(pos), why(pos, look, TearRules.lastWay(), other -> whyOutOfReach(other, look)))));
		all.addAll(todo.stay());
		return new TearReport(broke, all, helpers.told());
	}

	private String whyOutOfReach(Pos pos, Look look) {
		if (pos.equals(look.place.down(1))) return TearRules.holdsYou();
		return tops.containsKey(pos.up(1)) ? TearRules.carriesOthers() : LevelRules.outOfReach(helpers.most());
	}
}
