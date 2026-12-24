package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/** Fills a glass bottle with water. The source stays. Vanilla: {@code BottleItem.use}. */
record Bottle() implements Use {
	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		Aim aim = Taking.aim(player, pos, Items.GLASS_BOTTLE);
		if (aim.at() == null) return aim;
		ToolResult noRoom = Taking.noRoom(player, Items.GLASS_BOTTLE, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		return noRoom == null ? aim : Aim.no(noRoom);
	}

	@Override
	public boolean press(LocalPlayer player, BlockPos pos) {
		return Taking.press(player, pos);
	}

	/** {@inheritDoc} The water stays as it is, so only the inventory tells. */
	@Override
	public boolean worked(Result result) {
		return result.usedUp();
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.id(result.now())).put("carry", Carried.id(Items.POTION)).put("left", Carried.count(player, Items.GLASS_BOTTLE));
	}
}
