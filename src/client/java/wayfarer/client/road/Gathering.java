package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.ItemsAround;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.items.Gain;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.Kv;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the blocks drop that the player breaks, until they have it. Cost: what lay there before and is of the same kinds is picked up as well. What is of
 * other kinds comes along only by chance. Client thread only.
 */
public final class Gathering {
	/** Design choice: an item can roll away or be out of reach after all, but the player does not go after it for ever. Cost: it is left there then. */
	private static final int MAX_TRIES = 3;
	/**
	 * How many ticks to wait at most until what has fallen into water floats. Derived: from the bottom of water one block deep it comes up in 69 ticks, with
	 * 0.0005 more speed a tick, of which 0.98 stays (vanilla {@code ItemEntity.setFluidMovement} and {@code tick}). Design choice: 5 seconds, so that it can
	 * fall in and sink before that. Cost: what comes up from deeper down is looked for where it is by then, and one under a ceiling is waited for in vain.
	 */
	private static final int COMES_UP = 5 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final Predicate<ItemEntity> which;
	private final Supplier<AABB> area;
	private final List<ItemList.Item> before;
	/** Items that are no matter of this work, by their numbers. */
	private final Set<Integer> others = new HashSet<>();
	/** Those that the player has seen there, by their numbers. They belong to this work wherever they get to, as when something that falls pushes them away. */
	private final Set<Integer> own = new HashSet<>();
	/** How often the player has gone for each item. */
	private final Map<Integer, Integer> tries = new HashMap<>();
	/** Those that stay where they are, by their numbers. */
	private final Set<Integer> left = new HashSet<>();
	/** Those to which no way led since the last block was gone, by their numbers. */
	private final Set<Integer> outOfReach = new HashSet<>();
	/** Those that count as lying although they still move: they float, or did not come to rest in the time for that. */
	private final Set<Integer> settled = new HashSet<>();
	/** How many ticks something can still appear or begin to fall because of the last block. */
	private int expecting;
	private int waited;

	/**
	 * @param kinds  which items to pick up, by their ids (without {@code minecraft:})
	 * @param blocks where the blocks are, at least one
	 */
	public Gathering(LocalPlayer player, Predicate<String> kinds, List<Pos> blocks) {
		this(player, ItemsAround.area(blocks.stream().map(pos -> new AABB(BlockSurroundings.at(pos))).reduce(AABB::minmax).orElseThrow()), kinds);
	}

	private Gathering(LocalPlayer player, AABB area, Predicate<String> kinds) {
		this(player, () -> area, item -> kinds.test(Carried.id(item.getItem().getItem())));
	}

	/**
	 * @param area  where to look for it, asked anew each time
	 * @param which which items to pick up
	 */
	public Gathering(LocalPlayer player, Supplier<AABB> area, Predicate<ItemEntity> which) {
		this.player = player;
		this.area = area;
		this.which = which;
		before = ArrivingItem.inventory(player);
	}

	/**
	 * Leaves alone what lies there now, as if it were not there, such as what the player has thrown away to make room.
	 *
	 * @param known the numbers of those that count all the same
	 */
	public void leaveOthers(Set<Integer> known) {
		around().stream().map(ItemEntity::getId).filter(id -> !known.contains(id)).forEach(others::add);
		own.removeAll(others);
	}

	/** The numbers of those that still lie there. */
	public Set<Integer> numbers() {
		return around().stream().map(ItemEntity::getId).collect(Collectors.toSet());
	}

	/** Whether the inventory has room for one of the item with this id, besides those that lie there. */
	public boolean hasRoom(String item) {
		return hasRoom(Carried.item(item));
	}

	/** Whether it has room for one of any item. */
	public boolean hasRoomForAny() {
		// It does not stack, so it needs a slot of its own.
		return hasRoom(Items.SHEARS);
	}

	private boolean hasRoom(Item item) {
		return hasRoom(Stream.of(item.getDefaultInstance()));
	}

	/** Whether it has room for all of these, besides those that lie there. In creative mode it needs none, because blocks drop nothing then. */
	public boolean hasRoom(Stream<ItemStack> items) {
		return player.preventsBlockDrops() || Carried.tooMuch(player, Stream.concat(around().stream().map(there -> there.getItem().copy()), items)) == null;
	}

	/**
	 * To be told when a block is gone from which something can come: in the next ticks something appears or begins to fall. Without the block, a way can also
	 * lead to what was out of reach.
	 */
	public void expect() {
		outOfReach.clear();
		expecting = Drops.NOTHING_TICKS;
		waited = 0;
	}

	/** Whether to stand still for now, because something still falls, or comes to the player in a moment. */
	public boolean waits() {
		return waits(_ -> true);
	}

	/** The same only for what is higher up than the eyes of the player, before they go down from where they may get at it. */
	public boolean waitsForWhatIsAbove() {
		return waits(item -> item.getY() > player.getEyeY());
	}

	/** The same only for some of it. */
	public boolean waits(Predicate<ItemEntity> what) {
		if (expecting > 0) {
			expecting--;
			return true;
		}
		wanted().filter(item -> ItemFlight.of(item).floats(player.level())).forEach(this::settles);
		boolean coming = wanted().filter(what).anyMatch(item -> !lies(item)) || coming().anyMatch(what);
		waited = coming ? waited + 1 : 0;
		if (waited <= (wanted().anyMatch(ItemEntity::isInWater) ? COMES_UP : Drops.MAX_TICKS)) return coming;
		// What has not come by now does not, and what still moves does not come to rest.
		coming().filter(what).toList().forEach(this::giveUp);
		wanted().filter(what).forEach(this::settles);
		return false;
	}

	/** The nearest item that lies there to go for, or null. */
	public ItemEntity next() {
		return lyingThere().findFirst().orElse(null);
	}

	/** All items to go for that lie there, the nearest first. */
	public Stream<ItemEntity> lyingThere() {
		return wanted().filter(this::lies).sorted(Comparator.comparingDouble(player::distanceToSqr));
	}

	/** Takes note that the player goes for it now. */
	public void goesFor(ItemEntity item) {
		tries.merge(item.getId(), 1, Integer::sum);
	}

	/** Takes note that something below it is gone, so that it falls in a moment, or else can be tried as often again. */
	public void isFreer(ItemEntity item) {
		tries.remove(item.getId());
		left.remove(item.getId());
		settled.remove(item.getId());
		expect();
	}

	/** Leaves the item where it is. */
	public void giveUp(ItemEntity item) {
		left.add(item.getId());
	}

	/** Takes note that no way leads to the item, so that the player looks for one again only when another block is gone. */
	public void findsNoWay(ItemEntity item) {
		outOfReach.add(item.getId());
	}

	/** Whether there was no way to the item with this number when the player looked last. */
	boolean isOutOfReach(int item) {
		return outOfReach.contains(item);
	}

	private void settles(ItemEntity item) {
		settled.add(item.getId());
	}

	/** Whether it has come to rest. What has fallen into water has not, not even at the bottom, because it comes up again. */
	private boolean lies(ItemEntity item) {
		return settled.contains(item.getId()) || ItemFlight.of(item).lies() && !item.isInWater();
	}

	/** What the player still goes for. */
	private Stream<ItemEntity> wanted() {
		return fitting().filter(item -> tries.getOrDefault(item.getId(), 0) < MAX_TRIES && !isOutOfReach(item.getId()));
	}

	/** What comes to the player where they are, also when they have gone for it for the last time. */
	private Stream<ItemEntity> coming() {
		return fitting().filter(item -> ItemFlight.comesTo(player, item));
	}

	private Stream<ItemEntity> fitting() {
		return around().stream().filter(item -> !left.contains(item.getId()) && Carried.tooMuch(player, Stream.of(item.getItem().copy())) == null);
	}

	private List<ItemEntity> around() {
		player.level().getEntitiesOfClass(ItemEntity.class, area.get(), item -> !others.contains(item.getId()) && which.test(item)).forEach(item -> own.add(item.getId()));
		return own.stream().map(player.level()::getEntity).filter(ItemEntity.class::isInstance).map(ItemEntity.class::cast).filter(Predicate.not(ItemEntity::isRemoved)).toList();
	}

	/** One line for each kind of item of which the player has more than at first, whatever it came from. */
	public List<String> got() {
		return gotKinds().stream().map(id -> Kv.of(id).put("n", got(id)).toString()).toList();
	}

	/** The ids of these kinds. */
	List<String> gotKinds() {
		return ArrivingItem.inventory(player).stream().map(ItemList.Item::id).distinct().filter(id -> got(id) > 0).toList();
	}

	/** How many more of the item with this id the player has than at first. */
	int got(String id) {
		return Gain.of(id, before, ArrivingItem.inventory(player));
	}

	/** One line for each kind of item that is still there. */
	public List<String> lying() {
		List<Drops.Item> items = ItemsAround.read(around());
		return items.stream().map(Drops.Item::kind).distinct().map(kind -> {
			List<Drops.Item> same = items.stream().filter(item -> item.kind().equals(kind)).toList();
			return Drops.line(kind, same.stream().mapToInt(Drops.Item::count).sum(), same);
		}).toList();
	}
}
