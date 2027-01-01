package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.Columns;
import wayfarer.core.building.DugItems;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Stretch;
import wayfarer.core.building.TearReport;
import wayfarer.core.building.TearRules;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.NaturalBlocks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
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
	/** The places of the part on which the player works before they go on to the next one; none until they have begun with one. */
	private Set<Pos> stretch = Set.of();
	/** How many places were not loaded at the last look. */
	private long unknown;
	/** Whether ways over which the player gets to other blocks that are to go may go now, because nothing else can be done. The last one that leads away stays. */
	private boolean cutsWays;
	/**
	 * The blocks of such ways that may go before it comes to that, as long as they do not cut off each other: the highest ones, because no way leads up to them
	 * any more once those below are gone.
	 */
	private Set<Pos> tops = Set.of();
	/** The helper blocks of a building over which the player comes down. They go last, under their feet: from beside them, the player would be left up there. */
	private final List<Pos> wayDown;
	private int broke;
	private final Set<Pos> gone = new HashSet<>();

	/**
	 * @param lying    as for {@link DigWork}
	 * @param standing the same
	 * @param tell     is told all places from which blocks were taken, again and again
	 */
	TearWork(LocalPlayer player, TearSite site, Set<Integer> lying, LeftHelpers standing, Consumer<Set<Pos>> tell) {
		super(player, site, ErrorCode.NOT_TORN_DOWN, lying, standing, true);
		this.site = site;
		this.tell = tell;
		Set<Pos> named = site.helpers();
		wayDown = helpers.takeWaysDown(named);
		helpers.takeOver(before.entrySet().stream().filter(block -> !named.contains(block.getKey())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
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
		return broke + wayDown.size() - onWayDown().size();
	}

	/** What is still there of the way down. */
	private List<Pos> onWayDown() {
		return wayDown.stream().filter(site::isSolid).toList();
	}

	@Override
	int lookAgain() {
		todo = site.look(helpers::has);
		long before = unknown;
		unknown = todo.stay().stream().filter(TearSite::isUnknown).count();
		if (unknown < before) {
			// More of it has come into sight, so that what is in reach and where it ends can be different.
			keepWays();
			hasChanged();
		}
		if (gone.addAll(wayDown.stream().filter(pos -> !site.isSolid(pos)).toList())) tell.accept(Set.copyOf(gone));
		columns = new Columns(todo.go().stream().filter(this::isOpen).toList());
		return todo.go().size() + onWayDown().size();
	}

	/**
	 * One part after the other, and in each what hangs first, also so that doors are gone before the player needs to get in. The rest is done as for
	 * {@link LevelWork}, the highest layers first. But whoever stands on a pillar does all that they get at on their way down to its foot, or they would need
	 * another one there for the rest. What is farther down takes none there, such as the storeys below an upper floor, over which they get to the rest of the roof.
	 */
	@Override
	List<Task> tasks() {
		List<Task> open = open(todo.go().stream().map(Task::digging)).toList();
		if (!stretch.isEmpty() && open.stream().noneMatch(task -> stretch.contains(task.pos()))) {
			partIsDone(open);
			stretch = Set.of();
		}
		List<Task> here = stretch.isEmpty() ? open : open.stream().filter(task -> stretch.contains(task.pos())).toList();
		List<Pos> pillar = helpers.pillar();
		if (!pillar.isEmpty()) return here.stream().filter(task -> task.pos().y() >= pillar.getFirst().y()).toList();
		if (!stretch.isEmpty()) return first(here);
		// The next part is the one to which they get soonest on foot. As the crow flies, another one can be nearer that is behind a wall.
		Map<Pos, Task> all = here.stream().collect(Collectors.toMap(Task::pos, task -> task));
		return Stretch.parts(all.keySet()).stream().flatMap(part -> first(part.stream().map(all::get).toList()).stream()).toList();
	}

	/** What comes first of these, which belong to one part. */
	private List<Task> first(List<Task> part) {
		List<Task> hanging = part.stream().filter(task -> site.hangs(task.pos())).toList();
		return hanging.isEmpty() ? highest(part) : hanging;
	}

	@Override
	boolean keepsWay(Look look, Pos from, Pos pos) {
		return super.keepsWay(look, from, pos) && (cutsWays || tops.contains(pos) && !cutsOff(look, from, pos, tops::contains) || !cutsOff(look, from, pos, columns::has));
	}

	private static boolean cutsOff(Look look, Pos from, Pos pos, Predicate<Pos> isLeft) {
		return look.cutsOff(from, pos, other -> !other.equals(pos) && isLeft.test(other));
	}

	@Override
	boolean begin(Look look, Task task) {
		if (!moving.isUpright()) return true;
		Pos pos = task.pos();
		// The part of the world that comes next can be on its way still. Who does not wait for it may cut off the rest of a bridge.
		if (site.goesOnUnseen(pos) && progress.postpone(pos)) return false;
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
		if (!hasTimeFor(pos)) return true;
		// What falls is not gone, but lies farther down.
		List<Pos> named = with.stream().filter(other -> other.equals(pos) || todo.go().contains(other) && !BlockSurroundings.falls(site.state(other))).toList();
		boolean begins = begin(look, pos, Breaking.ready(player, at), () -> {
			broke += named.size();
			gone.addAll(with);
			tell.accept(Set.copyOf(gone));
		});
		if (begins && stretch.isEmpty()) {
			partBegins();
			stretch = Stretch.around(pos, todo.go()::contains);
		}
		return begins;
	}

	/** Whether a block may come off or down with another one: when it is to go as well, is natural, or is no more than the light in a portal. */
	private boolean mayGo(Pos pos) {
		return TearRules.isPortal(site.there(pos)) || todo.go().contains(pos) || NaturalDigging.isNatural(site.state(pos)) || Optional.ofNullable(site.otherHalf(pos)).filter(todo.go()::contains).isPresent();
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
	void worked(Pos block) {
		super.worked(block);
		keepWays();
	}

	private void keepWays() {
		cutsWays = false;
		tops = Set.of();
	}

	@Override
	boolean goOn(Look look, List<Task> tasks, Reachable reachable) {
		// The way up to a high wall can take longer than a pillar in front of it, however high that one is.
		helpers.goHigher(look.region().ticks().keySet());
		if (go(look, reachable, helpers.growth()) || moving.clear(look, _ -> false)) return true;
		// What is below can be in reach although the highest layers are not, and what goes there can open a way to these.
		if (leave(tasks) || waitsFor(todo.go().stream()) || tryAgain()) return true;
		if (!cutsWays && !columns.isEmpty()) {
			if (tops.isEmpty()) {
				tops = tops();
			} else {
				cutsWays = true;
			}
			forgetReach();
			return true;
		}
		if (comesDown(look)) return true;
		if (moving.back(look)) {
			// From below they get at others.
			forgetReach();
			return true;
		}
		if (goHigher(look, _ -> true)) return true;
		end();
		return false;
	}

	/** The highest blocks of each part that is left. */
	private Set<Pos> tops() {
		return Stretch.parts(todo.go().stream().filter(this::isOpen).collect(Collectors.toSet())).stream().flatMap(part -> {
			int top = part.stream().mapToInt(Pos::y).max().orElseThrow();
			return part.stream().filter(pos -> pos.y() == top);
		}).collect(Collectors.toSet());
	}

	/**
	 * Begins with the block under the player's feet, as on top of a pole, if they fall only one block and are not left in a hole at the end; answers whether
	 * they do.
	 */
	private boolean comesDown(Look look) {
		Pos under = under(look);
		if (!columns.has(under) || !attempts.mayTry(under, look.place) || !TearRules.mayBreakUnderFeet(look.blocks, under)) return false;
		Pos last = under;
		while (columns.has(last.down(1))) last = last.down(1);
		if (look.leavesWayDown(last)) return begin(look, Task.digging(under));
		steps.add(under);
		return false;
	}

	/** The block that the player stands on. In a low one, such as a slab, the feet are in the block itself. */
	private static Pos under(Look look) {
		return look.blocks.floor(look.place) > look.place.y() ? look.place : look.place.down(1);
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
		lookAgain();
		lookHigher(look);
		List<BlockLines.Block> all = new ArrayList<>();
		todo.go().forEach(pos -> all.add(new BlockLines.Block(pos, site.there(pos), why(pos, look, TearRules.lastWay(), other -> whyOutOfReach(other, look)))));
		all.addAll(todo.stay());
		List<Pos> still = onWayDown();
		still.forEach(pos -> all.add(new BlockLines.Block(pos, site.there(pos), null)));
		List<BlockLines.Block> there = helpers.told().stream().filter(helper -> !still.contains(helper.pos())).toList();
		leaves(there);
		return new TearReport(done(), all, there);
	}

	private String whyOutOfReach(Pos pos, Look look) {
		if (pos.equals(under(look)) && !TearRules.mayBreakUnderFeet(look.blocks, pos)) return TearRules.holdsYou();
		return columns.carries(pos) ? LevelRules.carriesOthers() : outOfReach(pos);
	}
}
