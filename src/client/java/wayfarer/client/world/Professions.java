package wayfarer.client.world;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

/** What villagers do, which decides what they trade. */
public final class Professions {
	private Professions() {
	}

	/** The profession as the AI is told it, such as {@code farmer} or {@code nitwit}, or null for a villager without one. */
	public static String of(Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		return profession.is(VillagerProfession.NONE) ? null : Registered.id(profession);
	}
}
