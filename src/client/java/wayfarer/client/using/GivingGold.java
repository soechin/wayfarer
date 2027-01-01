package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules;
import wayfarer.core.using.AnimalRules.Unfit;
import wayfarer.core.using.BarterProgress;
import wayfarer.core.using.BarterRules;
import wayfarer.core.using.Barters;
import wayfarer.core.using.GiftProgress;
import wayfarer.core.using.GiftProgress.Open;
import wayfarer.core.using.GiftProgress.State;

import java.util.ArrayList;
import java.util.List;

/**
 * Gives gold ingots to piglins, one after the other, and follows what they throw for them. The player stands still. The next ingot is given as
 * soon as the piglin has put away the last one, while what it has thrown still flies: otherwise it would begin to walk around.
 */
final class GivingGold implements Action {
	private static final Item GOLD = PiglinAi.BARTERING_ITEM;
	/**
	 * Vanilla: nobody can pick up what a piglin throws in its first 10 ticks ({@code ItemEntity.setDefaultPickUpDelay}), and the server tells of it a
	 * tick before it tells that the piglin has put away the gold ({@code LivingEntity.tick}). Design choice: an item that the client has known for
	 * longer than those 10 ticks, when the piglin has the gold no more, is something else. Cost: what somebody drops beside the piglin at that very
	 * moment can be taken for it.
	 */
	private static final int NEW = 10;

	private final LocalPlayer player;
	private final ClientInput input = new RestInput();
	private final BarterProgress progress;
	private final Barters barters = new Barters();
	private GiftProgress gift = new GiftProgress();
	/** The piglin that the player has clicked on, or was to click on in the last tick, or null. */
	private Piglin piglin;
	/** How many ingots the player carried then. */
	private int gold;
	/** What the player had when the piglin was last seen with the gold, or has just taken it, and how many game ticks ago that was. */
	private List<ItemList.Item> had;
	private int since;
	/** All that was thrown. */
	private final List<ArrivingItem> thrown = new ArrayList<>();

	/** @param count how many ingots to give */
	GivingGold(LocalPlayer player, int count) {
		this.player = player;
		progress = new BarterProgress(count);
	}

	@Override
	public String doing() {
		return "bartering with a piglin";
	}

	@Override
	public Phrase title() {
		return HudText.BARTERING.of();
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return BarterProgress.MAX_TICKS;
	}

	@Override
	public boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		progress.tick();
		State state = advance();
		boolean known = follow();
		return switch (state) {
			case CLICKING, ANSWERED -> give(known);
			case WAITING, TAKEN -> null;
			case BLOCKED -> ended(BarterRules.blocked(Hand.busyWithIt(player)), Open.NOTHING);
			case REFUSED -> ended(BarterRules.refused(at(piglin)), Open.NOTHING);
			case UNANSWERED -> ended(BarterRules.unanswered(at(piglin)), Open.ANSWER);
		};
	}

	/** Goes on with the ingot by what the last tick has brought. */
	private State advance() {
		boolean clicked = piglin != null && key().wayfarer$used();
		boolean holds = piglin != null && holdsGold(piglin);
		State state = gift.tick(clicked, clicked && paid(), holds);
		if (state == State.TAKEN) barters.give();
		if (state == State.ANSWERED) {
			int oldest = NEW + since;
			thrown.add(new ArrivingItem(player, piglin.position(), item -> item.tickCount <= oldest, had));
			gift = new GiftProgress();
		}
		since++;
		if (holds || state == State.TAKEN) {
			had = ArrivingItem.inventory(player);
			since = 0;
		}
		return state;
	}

	/** Tells anew what has become of all that was thrown; answers whether that is known. */
	private boolean follow() {
		barters.items().clear();
		List<ArrivingItem> over = thrown.stream().filter(ArrivingItem::over).toList();
		over.forEach(item -> item.tell(barters.items()));
		return over.size() == thrown.size();
	}

	/**
	 * Whether the server says that the piglin has taken the ingot. Vanilla: the client does not take it away by itself ({@code Piglin.mobInteract}).
	 * In creative mode nobody does, and a player who dies loses all of them, so then only what the piglin holds tells. Cost: gold that the player
	 * puts away or drops in this moment is taken for it, and one that they pick up hides it.
	 */
	private boolean paid() {
		return player.hasInfiniteMaterials() || died() ? holdsGold(piglin) : Carried.count(player, GOLD) < gold;
	}

	/**
	 * Vanilla: the client is told of a death first ({@code ServerPlayer.die}), which opens this screen, then that the inventory is empty
	 * ({@code ServerPlayer.tick}), and then of the health ({@code ServerPlayer.doTick}).
	 */
	private boolean died() {
		return !player.isAlive() || Minecraft.getInstance().gui.screen() instanceof DeathScreen;
	}

	private static boolean holdsGold(Piglin piglin) {
		return piglin.isAlive() && piglin.getOffhandItem().is(GOLD);
	}

	/**
	 * Gives the next ingot, or ends when there is none to give.
	 *
	 * @param known whether it is known what has become of all that was thrown; before that, it does not end
	 */
	private ToolResult give(boolean known) {
		piglin = null;
		ToolResult end = next();
		if (end != null) {
			gift = new GiftProgress();
			return known ? end : null;
		}
		Picked<AbstractPiglin> found = find();
		Hand.hold(player, Carried.slot(player, stack -> stack.is(GOLD)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		if (!player.getMainHandItem().is(GOLD)) return null;
		piglin = (Piglin) found.mob();
		gold = Carried.count(player, GOLD);
		key().wayfarer$use(piglin);
		return null;
	}

	/** The reply when no further ingot can be given now, or null. */
	private ToolResult next() {
		ToolResult end = end();
		if (end != null) return end;
		ToolResult refused = find().refused();
		return refused == null ? null : barters.addTo(refused, Open.NOTHING);
	}

	/** The same, whatever piglins are around. */
	ToolResult end() {
		ToolResult end = progress.end(barters, Carried.count(player, GOLD));
		if (end != null) return end;
		ToolResult refused = BarterRules.armor(isSafe(), armor());
		return refused == null ? null : barters.addTo(refused, Open.NOTHING);
	}

	/** Vanilla: piglins attack nobody whom monsters leave alone ({@code LivingEntity.canAttack}), nor one who wears gold. */
	private boolean isSafe() {
		return PiglinAi.isWearingSafeArmor(player) || !player.canBeSeenAsEnemy() || player.level().getDifficulty() == Difficulty.PEACEFUL;
	}

	private String armor() {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ItemTags.PIGLIN_SAFE_ARMOR)).findFirst()
			.map(ItemStack::getItem).map(Carried::id).orElse(null);
	}

	/** The best piglin around the player, as they stand now. */
	Picked<AbstractPiglin> find() {
		return find(Nearby.of(AbstractPiglin.class, player));
	}

	/** The best one of these. */
	Picked<AbstractPiglin> find(List<AbstractPiglin> piglins) {
		return piglins.isEmpty() ? Picked.none(BarterRules.nobody())
			: Picked.of(player, AnimalRules.toUse(Carried.id(GOLD), MobSight.id(EntityTypes.PIGLIN)), piglins, GivingGold::unfit);
	}

	private static Unfit unfit(AbstractPiglin piglin) {
		if (!(piglin instanceof Piglin)) return Unfit.BRUTE;
		if (piglin.isBaby()) return Unfit.YOUNG;
		if (piglin.isAggressive()) return Unfit.ATTACKING;
		return piglin.getOffhandItem().is(ItemTags.PIGLIN_LOVED) ? Unfit.BUSY : null;
	}

	private static String at(Piglin piglin) {
		return BlockSurroundings.text(piglin.blockPosition());
	}

	/** The error with all that is known at once. */
	private ToolResult ended(ToolResult error, Open open) {
		barters.items().clear();
		thrown.forEach(item -> item.tellNow(barters.items()));
		return barters.addTo(error, open);
	}

	/** Cost: once the server has been told of the click, the piglin goes on with it. */
	@Override
	public ToolResult interrupted(Interruption why) {
		advance();
		return ended(why.reply(doing(), ErrorCode.NOT_BARTERED), gift.open());
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}
}
