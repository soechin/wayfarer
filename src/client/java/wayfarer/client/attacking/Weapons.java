package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Hand;
import wayfarer.client.world.Carried;
import wayfarer.core.attacking.Weapon;
import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.observe.Durability;

import java.util.List;

/** What the player carries as weapons. Client thread only. */
final class Weapons {
	private Weapons() {
	}

	/** The inventory slot with the best weapon against the mob. It does not depend on the health that is left, so it stays the same in a fight. */
	static int best(LocalPlayer player, Mob mob) {
		return best(player, mob, mob.getBoundingBox());
	}

	/** The same for a hit on that part of its body. */
	static int best(LocalPlayer player, Mob mob, AABB part) {
		return Weapon.best(carried(player), player.getInventory().getSelectedSlot(), mob.getMaxHealth(), MobFacts.hitsBack(mob),
			MobFacts.hasBystander(player, mob, part), damage -> afterArmor(mob, damage, player.damageSources().playerAttack(player)));
	}

	/** How many hits with that kill it. */
	static int hits(LocalPlayer player, Mob mob) {
		return carried(player).get(best(player, mob)).hits(mob.getHealth(), MobFacts.hitsBack(mob),
			damage -> afterArmor(mob, damage, player.damageSources().playerAttack(player)));
	}

	/** How strong the next hits with that are. */
	static Charge charge(LocalPlayer player, Mob mob) {
		int since = Math.round(player.getAttackStrengthScale(0) * player.getCurrentItemAttackStrengthDelay());
		return new Charge(carried(player).get(best(player, mob)).speed(), since);
	}

	/** Its id, or none for the bare hand. */
	static String name(ItemStack item) {
		return item.isEmpty() ? "none" : Carried.id(item.getItem());
	}

	/** What they can take in hand now, by its slot: only the hotbar while they may be moving items themselves. */
	private static List<Weapon> carried(LocalPlayer player) {
		int slots = Hand.showsItems() ? Inventory.SELECTION_SIZE : Inventory.INVENTORY_SIZE;
		return player.getInventory().getNonEquipmentItems().stream().limit(slots).map(item -> weapon(player, item)).toList();
	}

	/** What the item does. Cost: enchantments do not count, because only the server works out what they add. */
	private static Weapon weapon(LocalPlayer player, ItemStack item) {
		double damage = modifiers(item).compute(Attributes.ATTACK_DAMAGE, player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), EquipmentSlot.MAINHAND);
		double speed = modifiers(item).compute(Attributes.ATTACK_SPEED, player.getAttributeBaseValue(Attributes.ATTACK_SPEED), EquipmentSlot.MAINHAND);
		Integer uses = Carried.uses(item);
		// Vanilla: a spear does not hit what is clicked on, but what is in its way (Minecraft.startAttack).
		return new Weapon(item.has(DataComponents.PIERCING_WEAPON) ? 0 : damage, speed, item.is(ItemTags.SWORDS),
			uses != null && Durability.toRepair(Carried.precious(item), item.isEnchanted(), uses), uses != null);
	}

	/** What the item adds to the attributes of who holds it. The client does not know the sum: the server does not tell it. */
	static ItemAttributeModifiers modifiers(ItemStack item) {
		return item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
	}

	/** What the armor of {@code hurt} leaves of a hit. Cost: enchantments do not count here either. */
	static double afterArmor(LivingEntity hurt, double damage, DamageSource source) {
		return CombatRules.getDamageAfterAbsorb(hurt, (float) damage, source, hurt.getArmorValue(), (float) hurt.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
	}
}
