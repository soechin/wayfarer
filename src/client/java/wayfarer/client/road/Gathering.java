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

	private final LocalPlayer player;
	private final Predicate<ItemEntity> which;
	private final Supplier<AABB> area;
	private final List<ItemList.Item> before;
	/** Items that are no matter of this work, by their numbers. */
	private final Set<Integer> others = new HashSet<>();
	/** How often the player has gone for each item. */
	private final Map<Integer, Integer> tries = new HashMap<>();
	/** Those to which no way led since the last block was gone, by their numbers. */
	private final Set<Integer> outOfReach = new HashSet<>();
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
	Gathering(LocalPlayer player, Supplier<AABB> area, Predicate<ItemEntity> which) {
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
		if (expecting > 0) {
			expecting--;
			return true;
		}
		boolean coming = wanted().anyMatch(item -> !item.onGround() || isNear(item));
		waited = coming ? waited + 1 : 0;
		if (waited <= Drops.MAX_TICKS) return coming;
		// What has not come by now does not.
		wanted().filter(this::isNear).toList().forEach(this::giveUp);
		return false;
	}

	/** The nearest item that lies there to go for, or null. */
	public ItemEntity next() {
		return lyingThere().findFirst().orElse(null);
	}

	/** All items to go for that lie there, the nearest first. */
	public Stream<ItemEntity> lyingThere() {
		return wanted().filter(ItemEntity::onGround).sorted(Comparator.comparingDouble(player::distanceToSqr));
	}

	/** Takes note that the player goes for it now. */
	public void goesFor(ItemEntity item) {
		tries.merge(item.getId(), 1, Integer::sum);
	}

	/** Takes note that something below it is gone, so that it falls in a moment, or else can be tried as often again. */
	public void isFreer(ItemEntity item) {
		tries.remove(item.getId());
		expect();
	}

	/** Leaves the item where it is. */
	public void giveUp(ItemEntity item) {
		tries.put(item.getId(), MAX_TRIES);
	}

	/** Whether the item is where the player picks it up, or gone. */
	public boolean isNear(ItemEntity item) {
		return item.isRemoved() || ItemFlight.pickup(player).intersects(item.getBoundingBox());
	}

	/** Takes note that no way leads to the item, so that the player looks for one again only when another block is gone. */
	public void findsNoWay(ItemEntity item) {
		outOfReach.add(item.getId());
	}

	/** Whether there was no way to the item with this number when the player looked last. */
	boolean isOutOfReach(int item) {
		return outOfReach.contains(item);
	}

	private Stream<ItemEntity> wanted() {
		return around().stream().filter(item -> tries.getOrDefault(item.getId(), 0) < MAX_TRIES && !isOutOfReach(item.getId()))
			.filter(item -> Carried.tooMuch(player, Stream.of(item.getItem().copy())) == null);
	}

	private List<ItemEntity> around() {
		return player.level().getEntitiesOfClass(ItemEntity.class, area.get(), item -> !others.contains(item.getId()) && which.test(item));
	}

	/** One line for each kind of item of which the player has more than at first, whatever it came from. */
	public List<String> got() {
		return ArrivingItem.inventory(player).stream().map(ItemList.Item::id).distinct().filter(id -> got(id) > 0)
			.map(id -> Kv.of(id).put("n", got(id)).toString()).toList();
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
