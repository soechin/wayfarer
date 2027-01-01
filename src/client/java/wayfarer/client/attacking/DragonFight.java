package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.attacking.Dragon.Hit;
import wayfarer.client.control.Action;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Shelter;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Breath;
import wayfarer.client.world.DragonSight;
import wayfarer.client.world.Health;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.DragonProgress;
import wayfarer.core.attacking.DragonProgress.Next;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.attacking.DragonRules.Stand;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.attacking.Weapon;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.PathFinder.Target;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Fighting the ender dragon. The player waits near the place where it lands, hits it by hand while it sits there, out of its breath, and shoots at it while it
 * flies if they can. They fight whatever else attacks them meanwhile. Client thread only.
 */
final class DragonFight implements Action {
	/** Design choice: how often to look for a better place to stand. Cost: they stay in a worse one for so long, though not in one that hurts. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND / 2;
	/**
	 * Design choice: enough for all places within 20 blocks, and to look at them takes a part of a tick. Who is farther away from the middle looks as far as when the
	 * fight began, or they would stay there. Cost: one behind a longer way around is not found.
	 */
	private static final int MOST_PLACES = 2000;
	/** Design choice: so much less than they reach the player wants to be away from it, because they do not stop at an exact point. Cost: fewer places fit. */
	private static final double CLOSER = 0.3;

	private final LocalPlayer player;
	private final boolean anyway;
	private final Attackers attackers;
	private final DragonProgress progress = new DragonProgress();
	private final DragonShots shots;
	private final ClientInput still = new RestInput();
	private Dragon dragon;
	private Next next;
	/** Whether they do not walk any more. */
	private boolean stands;
	private Breath breath;
	/** The walk to where the player wants to stand, or null while there is none, and where that is, or null when there is no such place. */
	private Action walk;
	private Pos end;
	private int sinceLook = BETWEEN_LOOKS;
	private int sinceHit = Weapon.RECOVERY;
	/** Whether they hit it in this tick, for which they look at it and not where they walk. */
	private boolean hits;
	/** Whether they are about to shoot at it. */
	private boolean shoots;
	/** The fight with other mobs that goes on, or null. */
	private Defense defense;
	/** The other kinds that they have killed. */
	private final Set<String> also = new LinkedHashSet<>();

	private DragonFight(LocalPlayer player, Dragon dragon, boolean anyway, Attackers attackers) {
		this.player = player;
		this.dragon = dragon;
		this.anyway = anyway;
		this.attackers = attackers;
		shots = new DragonShots(player);
		breath = Breath.around(player, PathFinder.MAX_DISTANCE);
	}

	/** The fight with the nearest one, or why there is none. */
	static Ready of(LocalPlayer player, boolean anyway, Attackers attackers) {
		Dragon dragon = Dragon.around(player);
		if (dragon == null) return Ready.answered(player.level().dimension() == Level.END ? DragonRules.lost() : SeenMob.none("ender_dragon"));
		DragonFight fight = new DragonFight(player, dragon, anyway, attackers);
		ToolResult refused = fight.refusal();
		return refused == null ? Ready.to(fight) : Ready.answered(refused);
	}

	private ToolResult refusal() {
		ToolResult healed = healed();
		if (healed != null) return healed;
		ToolResult weak = anyway ? null : DragonRules.refusal(MobFacts.pass(player, dragon.entity()), Health.left(player), player.getMaxHealth());
		if (weak != null) return weak;
		Grid grid = around();
		Pos place = Walking.place(player, grid);
		ToolResult unable = Walking.unable(player, place, Goal.at(place));
		if (unable != null) return unable;
		// Whoever is in the air is somewhere else soon.
		boolean found = !grid.standable(place) || PathFinder.search(grid, place, near(DragonRules.NEAREST, DragonRules.FARTHEST, _ -> true, _ -> false),
			PathFinder.MAX_VISITED).found();
		return found ? null : DragonRules.noWay(BlockSurroundings.text(middle()));
	}

	/** The blocks around the player, who also goes through its breath in a fight, where that is the best way. */
	private Grid around() {
		return Walking.around(player).throughBreath();
	}

	/** Why it is of no use as long as end crystals heal it, or null. They come into sight only when the player is near enough. */
	private ToolResult healed() {
		return anyway ? null : DragonRules.healed(TargetCrystal.left(player));
	}

	@Override
	public String doing() {
		return "attacking " + MobSight.id(dragon.entity().getType());
	}

	@Override
	public Phrase title() {
		return defense == null ? HudText.ATTACKING.of(Names.of(dragon.entity().getType())) : defense.title();
	}

	@Override
	public boolean weighsShots() {
		return defense != null && defense.weighsShots();
	}

	@Override
	public Phrase quickMove() {
		if (defense != null) return defense.quickMove();
		return shoots ? HudText.SHOOTING.of(Names.of(dragon.entity().getType())) : null;
	}

	@Override
	public Entity foe() {
		return defense == null ? dragon.entity() : defense.foe();
	}

	@Override
	public ClientInput input() {
		if (defense != null) return defense.input();
		return walk == null || hits ? still : walk.input();
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	@Override
	public void afterAnAside() {
		progress.waited();
	}

	/** It fights whatever else attacks the player, and keeps them out of the breath. */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.ATTACKED || why == Interruption.IN_BREATH;
	}

	@Override
	public ToolResult tick() {
		hits = false;
		shoots = false;
		Dragon now = Dragon.around(player);
		if (now != null) dragon = now;
		double pass = MobFacts.pass(player, dragon.entity());
		DragonProgress.Dragon doing = now == null ? DragonProgress.Dragon.GONE : now.doing();
		Next last = next;
		next = progress.tick(doing, !anyway && Health.left(player) <= pass, next == Next.LEAVE && stands && !passes(doing));
		// They want to be somewhere else now.
		if (next != last) sinceLook = BETWEEN_LOOKS;
		ToolResult over = over(pass);
		if (over != null) {
			rest();
			return over;
		}
		breath = Breath.around(player, PathFinder.MAX_DISTANCE);
		shots.watch(dragon);
		if (defends()) return null;
		if (next != Next.WATCH && next != Next.LEAVE && hit()) return null;
		stands = !walks();
		shoots = stands && doing == DragonProgress.Dragon.FLIES && shots.shoot(dragon);
		if (shoots) return null;
		shots.lower();
		if (stands) player.lookAt(EntityAnchorArgument.Anchor.EYES, dragon.entity().getBoundingBox().getCenter());
		return null;
	}

	/** Whether it flies so near to the player that it could hurt them before an AI has answered. Cost: the call takes a little longer. */
	private boolean passes(DragonProgress.Dragon doing) {
		return doing == DragonProgress.Dragon.FLIES && dragon.entity().distanceTo(player) < DragonRules.FARTHEST;
	}

	private ToolResult over(double pass) {
		Stand stand = new Stand(dragon.entity().getHealth(), Health.left(player), pass, player.getMaxHealth());
		return switch (next) {
			case HIT, WAIT -> healed();
			case LEAVE, WATCH -> null;
			case WON -> ToolResult.ok(DragonRules.won(also.isEmpty() ? null : String.join(",", also), Weapons.name(player.getMainHandItem()), player.getHealth(), portal()));
			case WEAK -> stand.isWeak();
			case ENOUGH -> stand.goesOn();
			case LOST -> DragonRules.lost();
		};
	}

	/** Where the way back is open, or null. Vanilla: it lies on the floor around the pillar in the middle. */
	private String portal() {
		BlockPos beside = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, middle().east());
		return player.level().getBlockState(beside).is(Blocks.END_PORTAL) ? BlockSurroundings.text(beside) : null;
	}

	private BlockPos middle() {
		return player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, dragon.middle());
	}

	/** Fights other mobs that attack the player, but not in the breath of the dragon; answers whether that takes up this tick. */
	private boolean defends() {
		boolean hurts = Breath.hurts(player);
		if (defense == null) {
			List<Mob> foes = hurts || PlayerMotion.inTheAir(player) ? List.of() : attackers.of(player).stream().filter(MobFacts::mayFight).toList();
			if (foes.isEmpty()) return false;
			rest();
			defense = new Defense(player, foes, null, attackers);
		}
		if (!hurts && defense.tick() == null) return true;
		if (hurts) defense.interrupted(Interruption.CANCELLED);
		defense.killed().forEach(kind -> also.add(MobSight.id(kind)));
		defense = null;
		return false;
	}

	/** Hits the dragon if that counts now; answers whether the player does. As with other mobs they do not wait for the full charge. */
	private boolean hit() {
		sinceHit++;
		if (sinceHit < Weapon.RECOVERY || dragon.entity().hurtTime > 0) return false;
		Hit hit = dragon.any(player.getEyePosition(), player.entityInteractionRange());
		if (hit == null) return false;
		shots.lower();
		if (!Hand.hold(player, Weapons.best(player, dragon.entity(), hit.part().getBoundingBox()))) return false;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, hit.aim());
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(hit.part());
		sinceHit = 0;
		hits = true;
		return true;
	}

	/**
	 * Goes on to where the player wants to be; answers whether they are still on the way. A walk also ends when something pushes them off it. Measured: the wings of the
	 * dragon can throw them more than 10 blocks up, and from there is no way.
	 */
	private boolean walks() {
		boolean flies = PlayerMotion.inTheAir(player) && !player.getAbilities().flying;
		if (walk == null && flies) return true;
		Grid grid = around();
		Pos place = Walking.place(player, grid);
		sinceLook++;
		if (!flies && (sinceLook > BETWEEN_LOOKS || walk == null && (grid.hurts(place) || breath.reaches(player, grid, place, false)))) {
			sinceLook = 0;
			int most = new DragonSight(dragon.entity()).away(player) > DragonRules.FARTHEST ? PathFinder.MAX_VISITED : MOST_PLACES;
			PathFinder.Result way = targets(grid).stream().map(target -> PathFinder.search(grid, place, target, most)).filter(PathFinder.Result::found)
				.findFirst().orElse(null);
			if (way == null) rest();
			else go(grid, place, way.steps());
		}
		if (walk != null && walk.tick() != null) walk = null;
		return walk != null || flies || end != null && !end.equals(Walking.place(player, grid));
	}

	/** Where to stand, the best first. */
	private List<Target> targets(Grid grid) {
		Predicate<Pos> isFree = p -> !grid.hurts(p);
		Predicate<Pos> hurts = p -> breath.reaches(player, grid, p, false);
		double reach = player.entityInteractionRange() - CLOSER;
		Stream<Target> best = switch (next) {
			case HIT -> Stream.of(near(0, DragonRules.REACH, isFree.and(p -> dragon.vital(eyes(grid, p), reach) != null), hurts),
				near(0, DragonRules.REACH, isFree.and(p -> dragon.any(eyes(grid, p), reach) != null), hurts));
			case WATCH -> Stream.of(near(DragonRules.BESIDE, DragonRules.STILL_BESIDE, isFree, hurts));
			default -> Stream.empty();
		};
		return Stream.concat(best, Shelter.targets(player, grid, breath, Double.POSITIVE_INFINITY).stream()).toList();
	}

	private Target near(double least, double most, Predicate<Pos> fits, Predicate<Pos> hurts) {
		return Refuge.around(BlockSurroundings.pos(dragon.middle()), least, most, fits, hurts);
	}

	private void go(Grid grid, Pos place, List<Pos> steps) {
		Pos to = steps.isEmpty() ? place : steps.getLast();
		// Whoever is there already does not go there again.
		if (steps.isEmpty() && walk == null && to.equals(end)) return;
		end = to;
		walk = Walking.sprinting(player, grid, Goal.at(to), place, steps);
	}

	private Vec3 eyes(Grid grid, Pos place) {
		return new Vec3(place.x() + 0.5, grid.floor(place) + player.getEyeHeight(Pose.STANDING), place.z() + 0.5);
	}

	private void rest() {
		walk = null;
		end = null;
		shots.lower();
	}

	/** Cost: a click that was sent still counts. */
	@Override
	public ToolResult interrupted(Interruption why) {
		rest();
		if (defense != null) defense.interrupted(why);
		return why.reply(doing(), ErrorCode.NOT_KILLED);
	}
}
