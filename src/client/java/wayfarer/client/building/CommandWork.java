package wayfarer.client.building;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Landing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.OtherPlayers;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.FillCommands;
import wayfarer.core.building.FillCommands.Command;
import wayfarer.core.building.Need;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Unfinished;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Building with commands instead of clicks, for a player in creative mode who may use them. Again and again it sends the commands for what can come now, waits
 * until the server has carried them out, and looks at the world as it is by then. Where the game knows no blocks from here, the player goes there with a
 * command as well, and back at the end.
 */
final class CommandWork implements Action {
	/**
	 * Design choice: how many boxes to send before looking at what has come of them. Measured in a singleplayer world at 20 ticks per second with 17,946 blocks
	 * in 2,380 boxes of a school: 7.7 s with 50 at a time, 1.4 s with 500 and 1.1 s with 5000. Cost: so many still come after the player has paused the AI.
	 */
	private static final int MOST = 500;
	/** Design choice: how long to wait for what the server does not do. Cost: a call takes longer by that when something goes wrong, and gives up on a server that hangs for longer. */
	private static final int ANSWER_TICKS = 5 * WaitLimits.SECOND;
	/** Design choice: the same for the blocks around a place that the player has come to, which the server may have to make first. */
	private static final int LOAD_TICKS = 20 * WaitLimits.SECOND;
	/**
	 * Derived: water flows on after 5 ticks ({@code WaterFluid.getTickDelay}), and sand falls after 2 ({@code FallingBlock.getDelayAfterPlace}), so what does not
	 * stay is gone by then. Cost: every call takes half a second longer.
	 */
	private static final int SETTLE_TICKS = 10;
	/** Design choice: a block that did not come is asked for once more. Cost: one that comes only at the third time takes another call. */
	private static final int MAX_TRIES = 2;
	/** Design choice: how far above the building the player is while it comes, so that they are in none of its blocks. Cost: none, they see all of it. */
	private static final int ABOVE = 3;
	/** Design choice: nearer than this, the player is where a command has brought them. The server rounds nothing, so any small number does. */
	private static final double ARRIVED = 0.5;
	/** Derived: once to where the player was, and once out of what stands there now. */
	private static final int MAX_RETURNS = 2;

	private final LocalPlayer player;
	private final Site site;
	private final Map<Pos, String> helpers;
	/** Those of them that were asked to go. */
	private final Set<Pos> cleared = new HashSet<>();
	private final Consumer<Unfinished> remember;
	private final WorkProgress progress = new WorkProgress();
	private final ClientInput input = new RestInput();
	/** Where the player was before, and whether they flew there. */
	private final Vec3 home;
	private final boolean flew;
	/** How often each place was asked for. */
	private final Map<Pos, Integer> tries = new HashMap<>();
	/** Why these stay without their block. */
	private final Map<Pos, String> kept = new HashMap<>();
	/** The places that were seen with their block after it was asked for, with how many items that would have taken. */
	private final Map<Pos, Integer> built = new HashMap<>();
	/** What is still to be asked for of all that was open when the player looked last at the whole design. */
	private FillCommands commands;
	/** What was asked for last, with how many items that would take. */
	private Map<Pos, Integer> sent = Map.of();
	/** Until when to wait for what was asked for last. */
	private int until;
	/** Where a command brings the player, or null when they are there. */
	private Vec3 goal;
	/** Whether the player has left the place where they were before. */
	private boolean away;
	/** How often a command has brought them back. */
	private int returns;
	/** Whether what does not stay is gone by now. */
	private boolean settled;
	private Stop stop;
	private int all;
	private int left;

	/**
	 * @param helpers  the helper blocks that an earlier call has left at this building, each with its id
	 * @param remember as for {@link BuildWork}
	 */
	CommandWork(LocalPlayer player, Site site, Map<Pos, String> helpers, Consumer<Unfinished> remember) {
		this.player = player;
		this.site = site;
		this.helpers = new HashMap<>(helpers);
		this.remember = remember;
		commands = site.commands(_ -> false);
		home = player.position();
		flew = player.getAbilities().flying;
		count(site.needs());
	}

	/**
	 * Whether the player builds like that. Vanilla: the server tells only operators and the owner of a singleplayer world with commands that they have this
	 * permission ({@code MinecraftServer.getProfilePermissions}), and these may send as many commands as they like ({@code
	 * ServerGamePacketListenerImpl.detectRateSpam}); it is the one that {@code /fill}, {@code /setblock} and {@code /tp} ask for.
	 */
	static boolean isPossible(LocalPlayer player) {
		return player.isCreative() && player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	@Override
	public String doing() {
		return "building at " + site.box().text();
	}

	@Override
	public Phrase title() {
		return HudText.BUILDING.of();
	}

	@Override
	public String howFar() {
		return all - left + "/" + all;
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return WorkProgress.MAX_TICKS;
	}

	@Override
	public boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		if (progress.tick()) return report();
		if (goal != null) {
			// Once is not enough: vanilla ends it for whoever stands on the ground (LocalPlayer.aiStep), as they still do until the server has moved them.
			if (!player.getAbilities().flying) fly(true);
			boolean there = player.position().distanceTo(goal) < ARRIVED && isKnown(BlockSurroundings.pos(player.blockPosition()));
			if (!there && player.tickCount < until) return null;
			if (!there) stop = Stop.STUCK;
			goal = null;
		}
		if (!isAnswered()) return null;
		if (stop == null) stop = progress.stop(null);
		return stop == null && goesOn() || !isBack() ? null : report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		// Who has left the world or respawned is another player now, whom this has not made fly.
		if (!flew && player == Minecraft.getInstance().player) Landing.stopFlying(player);
		return left(unfinished()).addTo(why.reply(doing(), ErrorCode.NOT_BUILT));
	}

	/** Whether the last commands were carried out, as far as they ever will be. Takes note of what has come. */
	private boolean isAnswered() {
		if (sent.isEmpty()) return player.tickCount >= until;
		Set<Pos> missing = new HashSet<>(sent.keySet());
		missing.removeIf(site::isDone);
		if (!missing.isEmpty() && player.tickCount < until) return false;
		sent.forEach((place, items) -> {
			if (missing.contains(place)) return;
			built.put(place, items);
			left -= items;
		});
		// Where the server does nothing at all, it is the same thing that goes wrong, wherever that is.
		if (missing.size() == sent.size()) progress.failed(new Pos(site.box().x1(), site.box().y1(), site.box().z1()));
		else progress.worked();
		sent = Map.of();
		return true;
	}

	/**
	 * Sends the next commands, or goes to where there is more to do; answers whether there is anything to do or to wait for. It looks at the whole design again
	 * only when all that was open the last time has had its turn.
	 */
	private boolean goesOn() {
		if (sendNext()) return true;
		List<Need> needs = site.needs();
		count(needs);
		boolean clears = clearHelpers();
		remember.accept(site.unfinished(needs, helpers));
		if (clears) {
			// One of them can be where the design has a block.
			until = player.tickCount + SETTLE_TICKS;
			return true;
		}
		List<Pos> open = site.left().stream().filter(place -> !kept.containsKey(place)).toList();
		List<Pos> here = open.stream().filter(this::isKnown).toList();
		// A pumpkin on a body that is still to come wakes nobody yet, but it would when the body comes.
		if (send(here, place -> !site.canWake(place)) || send(here, site::canWake)) return true;
		if (here.stream().anyMatch(place -> !progress.isDue(place))) return true;
		for (Pos place : here) kept.put(place, why(place));
		Pos far = open.stream().filter(place -> !isKnown(place)).min(Comparator.comparingDouble(BlockSurroundings.pos(player.blockPosition())::distance)).orElse(null);
		if (far != null) {
			away = true;
			go(new Vec3(far.x() + 0.5, site.box().y2() + ABOVE, far.z() + 0.5));
			return true;
		}
		if (here.isEmpty() && settled) return false;
		// What was washed away or has fallen meanwhile is seen in the next look.
		settled = true;
		until = player.tickCount + SETTLE_TICKS;
		return true;
	}

	/** Begins to ask for those of the places that can get their block now; answers whether there are any. */
	private boolean send(List<Pos> places, Predicate<Pos> chosen) {
		Set<Pos> now = new HashSet<>(places);
		commands = site.commands(place -> now.contains(place) && chosen.test(place));
		return sendNext();
	}

	/** Asks for the next of them, as many as go at once; answers whether there are any. */
	private boolean sendNext() {
		List<Command> next = commands.next(place -> isPossible(place) ? site.put(place) : null, MOST);
		if (next.isEmpty()) return false;
		sent = new HashMap<>();
		for (Command command : next) {
			run(command.text());
			for (Pos place : command.places()) sent.computeIfAbsent(place, _ -> site.itemsLeft(place));
		}
		sent.keySet().forEach(place -> tries.merge(place, 1, Integer::sum));
		until = player.tickCount + ANSWER_TICKS;
		settled = false;
		return true;
	}

	/** Whether the block is missing, and a command may bring it there now, and it would stay. */
	private boolean isPossible(Pos place) {
		if (!isKnown(place) || site.isDone(place)) return false;
		if (tries.getOrDefault(place, 0) >= MAX_TRIES || !isFree(place) || site.falls(place) || site.wakes(place) || !site.holdsNow(place)) return false;
		if (!progress.isDue(place)) return false;
		if (site.places(place).stream().noneMatch(site::isOccupied)) return true;
		if (!progress.postpone(place)) kept.put(place, BuildRules.inTheWay(OtherPlayers.at(player, BlockSurroundings.at(place)), site.wanted(place)));
		return false;
	}

	/** Whether nothing is there that has to stay. What a command has brought there the wrong way may be replaced. */
	private boolean isFree(Pos place) {
		return site.isFree(place) || tries.containsKey(place) && site.isSameBlock(place);
	}

	/** Why the block has not come. */
	private String why(Pos place) {
		String wanted = site.wanted(place);
		if (!isFree(place)) return BuildRules.taken(site.there(place));
		if (built.containsKey(place)) return BuildRules.gone(wanted, site.isWet(place));
		if (tries.getOrDefault(place, 0) >= MAX_TRIES) return BuildRules.notDone(wanted);
		if (site.falls(place)) return BuildRules.falls(wanted);
		if (site.wakes(place)) return BuildRules.wakes(wanted);
		return site.neverHolds(place) ? BuildRules.notHeld(wanted) : BuildRules.waits();
	}

	/** Takes away the helper blocks of an earlier call, unless something else is there by now; answers whether it has asked for any. */
	private boolean clearHelpers() {
		helpers.keySet().retainAll(site.stillThere(helpers).keySet());
		List<Pos> now = helpers.keySet().stream().filter(this::isKnown).filter(cleared::add).toList();
		for (Pos place : now) run(FillCommands.clear(place));
		return !now.isEmpty();
	}

	/** Whether the game knows what is there and right beside it, so that it can tell whether something holds a block. */
	private boolean isKnown(Pos place) {
		return site.isLoaded(place) && place.beside().stream().allMatch(site::isLoaded);
	}

	private void go(Vec3 there) {
		goal = there;
		until = player.tickCount + LOAD_TICKS;
		run(String.format(Locale.ROOT, "tp %.3f %.3f %.3f", there.x(), there.y(), there.z()));
	}

	/**
	 * Whether the player is back where they were before, or above it when the building fills that place now. If not, it brings them there: first to where the
	 * game knows what is in that place, and then out of it.
	 */
	private boolean isBack() {
		if (!away && isFree(player.position()) || returns == MAX_RETURNS) return true;
		Vec3 free = home;
		if (isKnown(BlockSurroundings.pos(BlockPos.containing(home)))) while (!isFree(free)) free = free.add(0, 1, 0);
		if (player.position().distanceTo(free) < ARRIVED) return true;
		returns++;
		go(free);
		return false;
	}

	/** Whether the player has room there. */
	private boolean isFree(Vec3 feet) {
		return player.level().noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())));
	}

	private void fly(boolean flies) {
		player.getAbilities().flying = flies;
		player.onUpdateAbilities();
	}

	private void run(String command) {
		CommandReplies.hide();
		Minecraft.getInstance().getConnection().sendCommand(command);
	}

	private void count(List<Need> needs) {
		all = BuildReport.all(needs);
		left = BuildReport.left(needs);
	}

	private ToolResult report() {
		if (player.getAbilities().flying != flew) fly(flew);
		return left(unfinished().ended(stop)).told(stop, BlockSurroundings.text(player.blockPosition()), Look.isClosedIn(player, site, 0));
	}

	private Unfinished unfinished() {
		return site.unfinished(site.needs(), helpers);
	}

	/** What is left now, which is remembered. */
	private BuildReport left(Unfinished now) {
		List<Need> needs = site.needs();
		remember.accept(now);
		List<BlockLines.Block> places = new ArrayList<>();
		for (Pos place : site.left()) places.add(new BlockLines.Block(place, site.wanted(place), kept.get(place)));
		return new BuildReport(built.entrySet().stream().filter(place -> !kept.containsKey(place.getKey())).mapToInt(Map.Entry::getValue).sum(), places, needs,
			helpers.entrySet().stream().map(helper -> new BlockLines.Block(helper.getKey(), helper.getValue(), null)).toList(), List.of());
	}
}
