package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.ItemsAround;
import wayfarer.core.breaking.Drops;
import wayfarer.core.items.Gain;
import wayfarer.core.mining.Lode;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.Kv;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * What a vein or a tree drops, until the player has it. Cost: what lay there before and is of the same kind is picked up as well. What other blocks drop
 * that are dug on the way comes along only by chance. Client thread only.
 */
final class Gathering {
	/** Design choice: an item can roll away or be out of reach after all, but the player does not go after it for ever. Cost: it is left there then. */
	private static final int MAX_TRIES = 3;

	private final LocalPlayer player;
	private final Lode lode;
	private final AABB area;
	private final List<ItemList.Item> before;
	/** How often the player has gone for each item. */
	private final Map<Integer, Integer> tries = new HashMap<>();
	/** How many ticks something can still appear or begin to fall because of the last block. */
	private int expecting;
	private int waited;

	Gathering(LocalPlayer player, Lode lode, List<Pos> vein) {
		this.player = player;
		this.lode = lode;
		area = ItemsAround.area(vein.stream().map(pos -> new AABB(BlockSurroundings.at(pos))).reduce(AABB::minmax).orElseThrow());
		before = ArrivingItem.inventory(player);
	}

	/** Whether the inventory has room for one more, besides those that lie there. */
	boolean hasRoom() {
		return Carried.tooMuch(player, Stream.concat(around().stream().map(item -> item.getItem().copy()),
			Stream.of(Carried.item(lode.drop()).getDefaultInstance()))) == null;
	}

	/** To be told when a block is gone from which something can come: in the next ticks something appears or begins to fall. */
	void expect() {
		expecting = Drops.NOTHING_TICKS;
		waited = 0;
	}

	/** Whether to stand still for now, because something still falls, or comes to the player in a moment. */
	boolean waits() {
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
	ItemEntity next() {
		return lyingThere().findFirst().orElse(null);
	}

	/** All items to go for that lie there, the nearest first. */
	Stream<ItemEntity> lyingThere() {
		return wanted().filter(ItemEntity::onGround).sorted(Comparator.comparingDouble(player::distanceToSqr));
	}

	/** Takes note that the player goes for it now. */
	void goesFor(ItemEntity item) {
		tries.merge(item.getId(), 1, Integer::sum);
	}

	/** Takes note that something below it is gone, so that it falls in a moment, or else can be tried as often again. */
	void isFreer(ItemEntity item) {
		tries.remove(item.getId());
		expect();
	}

	/** Leaves the item where it is. */
	void giveUp(ItemEntity item) {
		tries.put(item.getId(), MAX_TRIES);
	}

	/** Whether the item is where the player picks it up, or gone. */
	boolean isNear(ItemEntity item) {
		return item.isRemoved() || ItemFlight.pickup(player).intersects(item.getBoundingBox());
	}

	private Stream<ItemEntity> wanted() {
		return around().stream().filter(item -> tries.getOrDefault(item.getId(), 0) < MAX_TRIES)
			.filter(item -> Carried.tooMuch(player, Stream.of(item.getItem().copy())) == null);
	}

	private List<ItemEntity> around() {
		return player.level().getEntitiesOfClass(ItemEntity.class, area, item -> lode.gives(Carried.id(item.getItem().getItem())));
	}

	/** One line for each kind of item of which the player has more than at first, whatever it came from. */
	List<String> got() {
		List<ItemList.Item> now = ArrivingItem.inventory(player);
		return now.stream().map(ItemList.Item::id).distinct().filter(id -> Gain.of(id, before, now) > 0)
			.map(id -> Kv.of(id).put("n", Gain.of(id, before, now)).toString()).toList();
	}

	/** One line for each kind of item that is still there. */
	List<String> lying() {
		List<Drops.Item> items = ItemsAround.read(around());
		return items.stream().map(Drops.Item::kind).distinct().map(kind -> {
			List<Drops.Item> same = items.stream().filter(item -> item.kind().equals(kind)).toList();
			return Drops.line(kind, same.stream().mapToInt(Drops.Item::count).sum(), same);
		}).toList();
	}
}
