package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.CampfireRules;

/**
 * Puts food onto a campfire, one piece with each click. It drops there when it is done. Vanilla: {@code CampfireBlock.useItemOn} and {@code CampfireBlockEntity}. The
 * server tells the client what lies on it, and which items a campfire takes.
 */
record Cooking(Item food) implements OnTheBlock {
	/**
	 * Whether the item is meant to be cooked.
	 *
	 * @param there what it is used on, or null when nothing is named. Some of what can be cooked is also planted or placed, such as a potato.
	 */
	static boolean isFor(LocalPlayer player, Item item, BlockState there) {
		return player.level().recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(new ItemStack(item))
			&& (there != null && isAt(there) || !(item instanceof BlockItem));
	}

	private static boolean isAt(BlockState state) {
		return state.getBlock() instanceof CampfireBlock;
	}

	@Override
	public boolean sneaks() {
		return false;
	}

	@Override
	public ToolResult refusal(LocalPlayer player, BlockPos pos) {
		BlockState there = player.level().getBlockState(pos);
		return CampfireRules.refusal(Carried.id(food), BlockSurroundings.name(player.level(), pos), isAt(there), CampfireBlock.isLitCampfire(there),
			isFull(player.level(), pos) ? pieces(player.level(), pos) : null);
	}

	/** {@inheritDoc} The campfire itself stays as it is, so only the inventory tells. */
	@Override
	public boolean worked(Result result) {
		return result.usedUp();
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.id(result.now())).put("cooking", pieces(player.level(), result.pos())).put("done_in", CampfireRules.SECONDS + "s")
			.put("left", Carried.count(player, food));
	}

	private static boolean isFull(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire && campfire.getItems().stream().noneMatch(ItemStack::isEmpty);
	}

	private static int pieces(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire ? (int) campfire.getItems().stream().filter(piece -> !piece.isEmpty()).count() : 0;
	}
}
