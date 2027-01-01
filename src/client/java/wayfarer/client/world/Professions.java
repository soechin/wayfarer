package wayfarer.client.world;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

/** What villagers do, which decides what they trade. */
public final class Professions {
	private Professions() {
	}

	/** The profession as the AI is told it, such as {@code farmer} or {@code nitwit}, or null for a villager without one. */
	public static String of(Villager villager) {
		return name(villager.getVillagerData().profession());
	}

	/** The same for the profession with this id, with or without {@code minecraft:}, or null when there is none. */
	public static String named(String id) {
		Identifier identifier = Identifier.tryParse(id);
		return identifier == null ? null : BuiltInRegistries.VILLAGER_PROFESSION.get(identifier).map(Professions::name).orElse(null);
	}

	private static String name(Holder<VillagerProfession> profession) {
		return profession.is(VillagerProfession.NONE) ? null : Registered.id(profession);
	}
}
