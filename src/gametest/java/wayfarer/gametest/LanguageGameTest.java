package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.world.Names;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;

import java.util.concurrent.CompletableFuture;

/** The texts for the player follow the language that they have chosen, together with the names that vanilla has for things. */
public class LanguageGameTest implements FabricClientGameTest {
	private static final Phrase BREAKING = HudText.LINE.of(HudText.BREAKING.of(Names.of(Blocks.IRON_ORE)));

	@Override
	public void runTest(ClientGameTestContext ctx) {
		String before = ctx.computeOnClient(mc -> mc.getLanguageManager().getSelected());
		expect(ctx, "AI: breaking Iron Ore", BREAKING);
		choose(ctx, "zh_tw");
		expect(ctx, "AI：正在挖鐵礦", BREAKING);
		expect(ctx, "正在對牛使用小麥", HudText.USING_ON.of(Names.of(Items.WHEAT), Names.of(EntityTypes.COW)));
		choose(ctx, before);
		expect(ctx, "AI: breaking Iron Ore", BREAKING);
	}

	/** Vanilla: {@code LanguageSelectScreen.onDone}. */
	private static void choose(ClientGameTestContext ctx, String language) {
		CompletableFuture<Void> loaded = ctx.computeOnClient(mc -> {
			mc.getLanguageManager().setSelected(language);
			return mc.reloadResourcePacks();
		});
		ctx.waitFor(_ -> loaded.isDone());
	}

	private static void expect(ClientGameTestContext ctx, String expected, Phrase phrase) {
		String actual = ctx.computeOnClient(_ -> Names.translated(phrase).getString());
		if (!expected.equals(actual)) throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
	}
}
