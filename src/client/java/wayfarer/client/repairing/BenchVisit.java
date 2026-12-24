package wayfarer.client.repairing;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.Carried;
import wayfarer.core.repairing.Answer;
import wayfarer.core.repairing.BenchRules;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.Piece;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Stream;

/**
 * One visit to a block that makes one thing out of several: puts them in, hears from the server what comes out, and takes that if it was
 * asked to, or else what was put in.
 *
 * @param <M> the menu of its screen
 */
abstract class BenchVisit<M extends AbstractContainerMenu> extends StationVisit<M> {
	/** What the AI calls the block. */
	private final String kind;
	/** Whether to take what comes out. */
	private final boolean apply;
	private Answer answer = new Answer();
	/** Null before it is open. */
	private M menu;
	private Bench bench;
	private Choice choice;
	private Piece before;
	private Piece makes;
	/** Whether the server was asked for what comes out, and is not known to have refused it. */
	private boolean asked;
	/** Whether it has given it. */
	private boolean done;
	/** Why it did not work out or what would come out, or null. */
	private ToolResult reply;

	BenchVisit(LocalPlayer player, BlockPos pos, String kind, Class<? extends AbstractContainerScreen<? extends M>> screen, boolean apply) {
		super(player, pos, kind, screen, ErrorCode.NOT_CHANGED);
		this.kind = kind;
		this.apply = apply;
	}

	/** What the AI calls the tool: by its block, if this does not say otherwise. */
	String tool() {
		return kind;
	}

	/** The block once it is open. Vanilla: the slots of an anvil and of a grindstone have the same numbers ({@code AnvilMenu}, {@code GrindstoneMenu}). */
	Bench bench(M menu) {
		return new Bench(player, menu, AnvilMenu.RESULT_SLOT, AnvilMenu.INPUT_SLOT, AnvilMenu.ADDITIONAL_SLOT);
	}

	/** What to put in, out of what the player carries now. */
	abstract Choice choose(List<Piece> carried);

	/** Tells the server what else it has to know to make the right thing. Answers whether it had to, because it was not told yet, or something else since. */
	boolean prepare(M menu, Piece before) {
		return false;
	}

	/** Why there is no use in what comes out, or null; {@code makes} is null when nothing does. */
	abstract ToolResult useless(Piece before, Piece makes);

	/** Why the player cannot pay for it, or null. This is called just before they take it. */
	ToolResult unaffordable(Choice choice) {
		return null;
	}

	/** The reply that tells what would come out. */
	abstract ToolResult offered(Choice choice, Piece before, Piece makes);

	/** The reply after it was taken. */
	abstract ToolResult taken(Choice choice, Piece before, Piece makes);

	@Override
	protected final ToolResult refusal() {
		return choose(Bench.pieces(player.getInventory().getNonEquipmentItems().stream())).answer();
	}

	@Override
	protected final ToolResult move(M menu) {
		this.menu = menu;
		bench = bench(menu);
		List<Piece> carried = bench.carried();
		choice = choose(carried);
		if (choice.answer() != null) return choice.answer();
		before = carried.get(choice.first());
		bench.putIn(choice);
		prepare(menu, before);
		bench.ask();
		return null;
	}

	@Override
	protected final boolean worked() {
		return done || reply != null;
	}

	@Override
	protected final void goOn() {
		switch (answer.tick(asked ? bench.isTaken() || bench.isRefused() : bench.isTold())) {
			case WAITING -> {
			}
			case TOLD -> {
				if (asked) finish();
				else look();
			}
			case SILENT -> reply = notChanged("the server " + (bench.isFilled() ? "did not answer" : "put the items back") + "; it may not allow using this " + kind);
		}
	}

	private void look() {
		if (prepare(menu, before)) {
			bench.ask();
			answer = new Answer();
			return;
		}
		makes = bench.result().isEmpty() ? null : Bench.piece(bench.result());
		reply = useless(before, makes);
		if (reply == null) reply = apply ? impossible() : offered(choice, before, makes);
		if (reply == null) {
			bench.take();
			asked = true;
			answer = new Answer();
		} else {
			bench.giveBack();
		}
	}

	private ToolResult impossible() {
		ToolResult unaffordable = unaffordable(choice);
		if (unaffordable != null) return unaffordable;
		return Carried.tooMuch(player, Stream.of(bench.result().copy())) == null ? null : BenchRules.noRoom(makes);
	}

	private void finish() {
		done = bench.isTaken();
		if (done) return;
		asked = false;
		bench.giveBack();
		reply = notChanged("the server did not do it, so nothing has changed; it may not allow it");
	}

	@Override
	protected final int goOnTicks() {
		return 2 * Answer.MAX_TICKS;
	}

	@Override
	protected final boolean mayClose() {
		return asked && bench.isTaken();
	}

	/** Vanilla: what is still in it comes back when it closes ({@code ItemCombinerMenu.removed}). */
	@Override
	protected final boolean kept() {
		return true;
	}

	/**
	 * Asks what the player carries now. When the server gives out something while the screen closes, it tells only the screen, which is gone
	 * here, and then takes it for told ({@code ServerPlayer.doCloseContainer}). So the client would not know that the player has it.
	 */
	@Override
	protected final void closed() {
		new MenuClicks(player, player.inventoryMenu).askForEverything();
	}

	@Override
	protected final String unconfirmed() {
		return !asked ? null : bench.isTaken() ? BenchRules.confirmed(makes) : BenchRules.unconfirmed(tool(), choice);
	}

	@Override
	protected final ToolResult done() {
		if (bench.isStuck()) {
			String known = unconfirmed();
			return ToolResult.error(ErrorCode.NOT_CHANGED, "you picked up something, and there is no room any more for what you put in, so it falls on the ground"
				+ (known == null ? "" : "; " + known), "make room, and pick it up");
		}
		return done ? taken(choice, before, makes) : reply;
	}

	/** With what is known, so that the AI does not do it twice. */
	private ToolResult notChanged(String reason) {
		String known = unconfirmed();
		return ToolResult.error(ErrorCode.NOT_CHANGED, reason + (known == null ? "" : "; " + known));
	}
}
