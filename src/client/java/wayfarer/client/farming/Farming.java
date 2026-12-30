package wayfarer.client.farming;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.road.Worksite;
import wayfarer.core.farming.Field;
import wayfarer.core.farming.FieldArea;
import wayfarer.core.farming.FieldRules;
import wayfarer.core.farming.Wish;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;
import java.util.stream.Stream;

/** Looks after fields, one {@link FarmWork} at a time. Client thread only. */
public final class Farming {
	private final PlayerControl control;
	private final Unfinished unfinished = new Unfinished();

	public Farming(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can look after the field, and starts until {@code cancelled} is done. For a player in the air it starts a
	 * {@link wayfarer.client.nav.Landing} instead, so that what they do begins on the ground.
	 */
	public Started start(FieldArea area, Wish wish, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, area, wish), cancelled);
	}

	private Ready ready(LocalPlayer player, FieldArea area, Wish wish) {
		ToolResult outside = Worksite.outsideWorld(player, "the area", area.ground());
		if (outside != null) return Ready.answered(outside);
		unfinished.begin(player, area, wish);
		FarmWork work = new FarmWork(player, area, wish, unfinished);
		if (!work.field().isField()) {
			int y = area.ground().y1();
			Integer other = Stream.of(y - 1, y + 1).filter(height -> !player.level().isOutsideBuildHeight(height) && work.lookAt(height).isField()).findFirst().orElse(null);
			if (other != null || work.field().isNothing()) return Ready.answered(FieldRules.noField(y, other, wish));
		}
		return Worksite.ready(player, FarmWork.around(player), work.field().left().stream().map(Field.Place::ground).toList(), "farm", work);
	}
}
