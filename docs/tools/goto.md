# goto

Walks the player to a block position, through doors that it opens and closes and [fires](#fires) that it puts out, and up and down [ladders and the like](#ladders-vines-and-scaffolding), and answers when the walk ends. A [far target](#far-targets) takes several calls.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `get_status`. North is -z, east is +x |
| `y` | The height of that block, also a whole number. Left out, the player goes to the place at `x` and `z` that is reached soonest, whatever its height |
| `anyway` | `true` to stop also [where a slip kills](#where-a-slip-kills). Left out, the walk ends before such a place |

## Reply

```
OK pos=15,252,-5
```

`pos` is where the player has come to rest, which is the target.

- The whole body is inside that block, so the player stands on nothing else. A player who is in it already, but reaches over its side, moves inside first.
- On a partial block, such as a slab or a dirt path, the feet are in that block itself, so `y` is its own `y`, not the one above.
- A target that is half a block off is understood: the block of stairs means the place on top of them, and the block above a slab or a dirt path means the place on it.

```
OK pos=15,252,-5 left_open=12,64,-5
```

`left_open` is only there when the player has opened a door on the way that could not be closed again and is still open. It is the lower half of the door, and several are separated by `;`.

```
OK pos=15,252,-5 one_way=12,64,-5
```

`one_way` is only there when the player has come through an iron door that [does not open](#pressure-plates) from the side where they came out. They cannot go back through it. It is written like `left_open`.

```
OK pos=15,252,-5 left_blocks=12,64,-5
```

`left_blocks` is only there when the player has [climbed a wall](#climbing-walls) and could not take away a block that they had placed for it. Several are separated by `;`.

```
OK pos=79,252,-5 left=36 hint="call goto again with the same target to go on from there"
```

`left` is only there when the player is not at the target yet, and `pos` is where they are now. It is about how many steps are still to go: the fewest it can take, one block to a side each, as in [make_path](make_path.md). The `hint` says how to go on. As here, the player has gone [a part of the way](#far-targets) to a far target, or the target is one [where a slip kills](#where-a-slip-kills). With `stopped=event`, something has happened [to another player](README.md#when-something-happens-to-another-player): the walk ends at the next place where the player stands on the ground and has no door to close.

## The route

A* over places to stand, choosing the route with the fewest game ticks, except that it keeps away from danger (below). Among routes that take equally long, it keeps near the straight line to the target.

A place to stand is a floor with room for the body above it (the player is 1.8 tall).

### Limits

- One call goes about 64 blocks far, in a straight line seen from above. A detour does not count.
- The search tries at most 25,000 places.

### Far targets

When the target is more than 64 blocks away, or is not loaded yet, a call can end on the way there. The next one with the same target looks for the way again and goes on.

- **When the way to the target is found**, the player goes along it, so they do not walk into a dead end. The call ends at the first place that is 64 blocks from where it began.
- **When it is not found**, because the target is not loaded or the search stopped at its limit, the player goes toward the place nearest to the target that they can get to, also at most about 64 blocks. That can be a dead end. From there more of the world is loaded, and the next call looks for a way out of it as well.
- **Each call ends nearer to the target than it began**, so that two of them do not lead back and forth. Where the way leads away from the target at first, the walk is longer than 64 blocks for that.
- **The player does not stop** in a doorway, in water, on a ladder, on a [magma block](#magma-blocks), beside something that hurts, or, without `anyway=true`, beside a drop that kills. They go on to the next place, or stop before it when the way from there is not known.
- **When no such place is nearer to the target**, the player does not move, and the error says that there is [no route](#no-route) or [no way out](#no-way-out).

A target at most 64 blocks away that is loaded is reached in one call or not at all.

### Moves

A move goes one block north, east, south or west.

| Move | When |
|---|---|
| Walk | The feet end at most 0.6 blocks higher or lower, as from slab to slab or on stairs |
| Jump | Up to about 1.25 blocks up |
| Drop | Less than 4 blocks down, which does no damage. Any height for a player whom no fall hurts, as in creative mode |
| [Climb](#climbing-walls) | Up a wall of 2 or 3 blocks, when the player carries blocks for it |
| [Up and down](#ladders-vines-and-scaffolding) | On ladders, vines and scaffolding, however high they are |

The head needs room at the higher of the two heights, on both blocks.

The route itself never goes diagonally, but over open ground the player walks [straight](#straight-ways) all the same. It does not jump over gaps, digs and places blocks only to climb a wall, and never leads into water. A player who is in water already swims [ashore](#out-of-water) first.

### Costs

Calculated from vanilla physics, in ticks.

| Move | Calculated | Measured in the game |
|---|---|---|
| A walked step | 4.6 | 4.6 |
| A jump up | 13.6 | 12.0 |
| A drop of 1 block | 9.6 | 10.0 |
| A drop of 2 blocks | 11.6 | 13.0 |
| A drop of 3 blocks | 13.6 | 14.0 |
| A closed door on the way | | 11 more |
| A [fire](#fires) on the way | | 4 more |
| A climb with 1 or 2 blocks, besides a jump | | 19, and for each block 17 and the time to dig it |
| 1 block up on a ladder, vines or scaffolding | 8.5 | 8.5 |
| 1 block down there | 6.7 | 6.7 |
| A step over a [magma block](#magma-blocks) | 15.4 | |
| A step down from one, on top of the drop | 80 more | |

A door costs the time to stop, open it, turn round, close it and go on. So a detour of 2 steps is taken instead of a door, and one of 4 is not. Each click on a server that is far away takes a round trip longer, which does not count.

Dirt that is dug by hand takes 15 ticks, so a wall of 2 blocks counts as 51 more than a jump, which is as long as 11 steps, and one of 3 blocks as 83, or 18 steps. A shorter way around is taken instead.

To stop before a ladder, vines or scaffolding and after it takes about 3 ticks more on the way up and 10 on the way down, which do not count.

Soul sand counts as any other floor, although a block of it takes 8.0 ticks (calculated). So the player walks across, also where a way around it would be quicker.

A door that a pressure plate opens counts as much, although it takes only 0 to 2 ticks more. So a detour of 2 steps is taken there as well. To turn round behind it and go back into its doorway counts 20 ticks more, because it can stay open that long after the player has left the plate (vanilla), with the leaf in the way to one side.

### Blocks

| Kind | Blocks |
|---|---|
| Free | Blocks with nothing to bump into, such as air or grass |
| Free but for the leaf | [Doors](#doors) |
| Climbed | [Ladders, vines and scaffolding](#ladders-vines-and-scaffolding). Whoever is on top of scaffolding stands on it |
| Stood on | Full blocks, stairs (upside-down ones too), and every other block with a flat top from side to side, such as slabs, dirt paths, farmland, soul sand, mud, snow, carpets and closed trapdoors. Water in them does not matter where the top is as high as the block, as on mangrove roots |

Never stood on or walked through:

- liquids, see also [Out of water](#out-of-water)
- blocks without such a top, such as fences, walls and chests
- stairs, slabs and other lower blocks with water in them
- beds and azaleas
- everything that hurts, as listed under [Keeping away from danger](#keeping-away-from-danger), but for [magma blocks](#magma-blocks) and [fires](#fires)
- cobwebs, portals, big dripleaves, brittle ice, sculk sensors and sculk shriekers

Also:

- Farmland is walked on, but never dropped onto, nor stepped down onto from a slab or stairs half a block above it: a fall of more than half a block can trample the crop.
- To go through a portal there is [enter_portal](enter_portal.md). A player who is already in a nether portal, as after coming through it, walks out of it, also through the other blocks of that portal when something closes the way right in front of them.
- The same holds for a player who is already in something that hurts, such as a fire. The walk also goes on when a fire comes to the block that the middle of the player is over, as from the fireball of a blaze. When it comes to one beside that, which the body only reaches into, the walk can end right there.
- A player who is already in a cobweb walks out of it, at a quarter of the speed. In one above the ground they sink only a block in 13 seconds (derived), so they [do not come down](#in-the-air) in time. The error then says where the cobweb is, and to break it with `break_block`, unless the fall would not be safe.
- It does not walk through or onto more of what hurts: a player with campfires on every side is shut in.
- It does not lead out of lava. From there the player [gets out by themselves](README.md#out-of-lava).
- Unloaded areas count as blocked, and so does everything beyond the border of the world. A player who is beyond it already can walk back.

### Doors

A door is a leaf on one side of its block, as high and as wide as the block and 3/16 thick. The rest of the block is room for the body, whether the door is open or closed and whatever it is made of.

- The player can cross every side of that block but the one with the leaf. So as a rule an open door leaves the way free, and a closed one does not.
- `goto` [opens](#opening-doors) closed doors of wood and copper that are in the way.
- It goes through a closed iron door only over a [pressure plate](#pressure-plates) of wood or stone. Any other closed iron door bars the way, and so does an open door whose leaf is across it. The route then leads around.
- Closed fence gates stay closed, because animals would get out, and so do closed trapdoors, but for those [above a ladder](#trapdoors-above-a-ladder). [switch_block](switch_block.md) opens them. When there would be a way through a closed gate, the error says where it is, and the hint is to open it.
- The player can set out in a doorway, and stop in one when the door is open. A closed door is no target, whatever it is made of. The error says so, and its hint is to pick a place in front of the door or behind it. Without `y`, that is the error when the player cannot walk to any other height there.
- The route does not drop into a doorway, because the player could land on the leaf.

### Ladders, vines and scaffolding

The player climbs whatever vanilla lets a player climb (the block tag `climbable`): ladders, vines, those of the Nether and of caves, and scaffolding. An open trapdoor right above a ladder goes on with it when both face the same way, and a closed one they [open](#trapdoors-above-a-ladder).

- **The way up and down** is straight. From one ladder to another one beside it, the route goes over a floor.
- **The player gets on** from the floor at its foot, with a jump when it begins one block above the floor, from a floor beside it, and over the edge at its top. From a floor beside it they do not get onto the lowest rung, unless there is a floor under that: they would slide out of it at once and fall.
- **They get off** onto any floor beside it with room for the head, over the edge at its top, and at its foot. Below the lowest rung they let go where the floor is less than 4 blocks down.
- **A gap** ends the way up. On the way down the player falls onto what comes next, less than 4 blocks below.
- **The side on which a ladder hangs** is closed there, as that of the [leaf of a door](#doors). Vines leave every side free.
- **No doorway** is reached right from a ladder, nor a ladder right from a doorway. The player has to stop in front of a door.
- **Scaffolding** is climbed inside. On each block of it the player can stand and walk off to a side. Nobody gets on top of it from a lower floor beside it, not even from half a block lower: from there they walk into it. Scaffolding with nothing below, such as an arm to the side, is only walked over. A player who has [sunk into it](README.md#on-a-ladder) jumps back on top first. Where vines or a ladder hang right above scaffolding, no way leads down into it.
- **In water** a ladder counts as water: the player swims up, and climbs on above the surface.
- **[Danger](#keeping-away-from-danger)** beside a ladder counts as beside any other place.

How they climb:

- They stop before the ladder and after it, look at it, and keep to the middle of what it leaves free.
- When the walk ends on it, whatever ends it, they [hold on](README.md#on-a-ladder). The next `goto` goes on from there.

Besides `goto`, the tools that walk to [get within reach](README.md#getting-within-reach) of something climb as well. All others go around ladders and scaffolding, and through vines as if there were none. So do the way to what has [dropped](README.md#picking-up-what-drops) and a [fight](README.md#fighting-back). When such a tool, as [make_path](make_path.md), [mine](mine.md) or [build](build.md), is called for a player on a ladder, they first climb to the nearest place off it where somebody stands who does not climb.

#### Trapdoors above a ladder

`goto` opens a closed trapdoor of wood or copper right above a ladder and closes it again behind the player, by the same rules as [a door](#opening-doors). It can be at the top of the ladder or in the middle of a long one, and in the upper half of its block or the lower one.

- **On the way up** the player stops on the ladder two blocks below the trapdoor, where the head is right under it, and opens it from there. They close it from the first place beside it, or two blocks above it where the ladder goes on.
- **On the way down** they open it from beside it, or from two blocks above it on the ladder, and close it once they hang two blocks below it. Whoever stands on the trapdoor steps off it first, and whoever hangs right below it climbs down first.
- **For whoever walks over it** a closed trapdoor is a floor, and stays closed.
- **It can be the target**, as a floor: whoever comes up through it closes it from beside it and then steps onto it.
- **Two blocks below it** the player has to stand or hang. Where there is water, or the ladder has only one rung above the water, there is no way through.
- **One of iron** stays closed, and so does one with something on it that would come off, such as a torch. One whose hinge is not on the side where the ladder hangs, or that is above vines or scaffolding, is no way on when it is open either, because vanilla lets nobody climb in it.

When such a trapdoor is what keeps the player from the target, the error names it and says why:

```
ERR NO_PATH | no walking route to 0,261,4: you cannot walk out of the area you are in; the nearest place you can reach is 0,251,0; iron_trapdoor at 0,260,1 stays closed, because it does not open by hand | hint=switch the lever beside the trapdoor that is named here with switch_block, or place one right beside it with place_block first, then call goto again; when that fails too, call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks
```

### Keeping away from danger

The route stays one block away from danger, where there is another way that is not much longer.

| Danger | A step from a place beside it counts as |
|---|---|
| What hurts: lava, campfires, cactuses, sweet berry bushes, wither roses, powder snow | 10 steps |
| [Fire](#fires) and soul fire, which the player can put out | 2 steps, and 10 in adventure mode |
| The head and the neck of an [ender dragon](attack.md#the-ender-dragon) that sits | 10 steps, and 50 from where they touch the player |
| [Dragon's breath](README.md#dragons-breath) | 10 steps, and no step leads into it |
| Lava farther below, and any drop that kills: 23 blocks or more, or the void | 10 steps |
| A drop of 4 to 22 blocks, which hurts | 2 steps |

- Where there is no other way, the player walks right past, and also past the head of that dragon.
- Dragon's breath is like a wall: the way leads around it or there is none. Only a player who is in it already walks through it, to get out. When nothing else is in the way, the error says so at once, and its hint is to call `goto` again, because the breath is gone after a while.
- What counts is how it ends for a player who slips there with all 20 health. After losing some, a shorter fall can kill, too. A fall into water does not hurt, and a player whom no fall hurts, as in creative mode, keeps away only from what hurts and from the void.
- Other mobs are not taken into account.

#### Where a slip kills

A walk does not end in a place that counts 10 steps or more in the table above, because a push there kills, and the AI cannot see that from the coordinates.

- **When the target is such a place**, the player goes up to the last one on the way that is less dangerous, and the reply says why:

```
OK pos=14,64,-5 left=1 hint="15,64,-5 is right beside something that hurts, such as lava or fire, so this walk ended before it; to go there all the same, call goto again with the same target and anyway=true"
```

- **When there is no such place ahead**, as in the next call without `anyway`, they stay where they are, and the answer is `NOT_ALLOWED` with the same hint.
- **When no way to the target is known** and the nearest place is such a one, such as the edge of an island over the void, they do not go there. The error names it and says `right beside a drop that kills, where goto goes only with anyway=true`.
- **With `anyway=true`** they go all the way. On a long bridge without rails that is needed for each call that is to end on it. Without it, the call goes on to the other end.
- **Whoever is at the target already** stays, whatever is beside it.

[Getting within reach](README.md#getting-within-reach) of something does not depend on it: a tool such as [break_block](break_block.md) looks by itself for a place that is not beside something that hurts.

### Magma blocks

A magma block takes half a heart at a time from whoever stands on it, but not from who sneaks there (vanilla). So it is a floor, and the player sneaks as long as any part of the body is over one.

- **Level, up, and down onto one**, it does not hurt.
- **A step down from one**, of more than 0.6 blocks, can take half a heart: who sneaks does not get over an edge (vanilla), so the player lets go of sneak there. It counts as 80 ticks more, which is how long it takes to heal (vanilla).
- **With 3 hearts or less** the player takes no such step down.
- **Sneaking is slow**, so another way is taken when it is not three times as long.
- **No walk ends on one**, and it is no target.

The tools that [get within reach](README.md#getting-within-reach) of something go over magma blocks as well. So do [make_path](make_path.md), [mine](mine.md) and the way to what has [dropped](README.md#picking-up-what-drops), which can also end on one: the player [goes on sneaking](README.md#on-a-magma-block) there. A [fight](README.md#fighting-back) leads over them on the way to a mob, too, but whoever strikes or steps aside on one does not sneak, which can take half a heart. All others lead around them.

### Fires

One hit puts out a fire or a soul fire, whatever is in the hand (vanilla). So one that is in the way counts as open: the player stops in the place before it, puts it out and goes on. That holds for every fire where their body passes, also for one at the height of the head.

- **It takes 4 ticks longer** than the same way without a fire. So the way leads straight through a fire, unless another one is about as short.
- **Beside the way** a fire stays, and the player can be pushed into it. A step there counts as 2, so that the way does not lead around a fire that the player puts out.
- **The target can be where a fire is**, or right behind one: it is out by then. Right beside a fire that is not in the way, a target is [one where a slip kills](#where-a-slip-kills).
- **A fire that comes onto the way** during the walk ends it in front of that fire. The player looks again, and puts it out.
- **A fire that they do not see** from the place before it is in the way like a wall: on top of a wall that they would [climb](#climbing-walls), and 3 blocks below a ledge.
- **One that they may not put out**, or that is still there afterwards, is in the way until the call ends, and the route leads around it. When there is no other way, the error names it and says why, such as `you did not put out the fire at 12,64,-5: there is lava in or beside it, which would flow out`. The rules are those of [break_block](break_block.md).
- **In adventure mode** every fire stays, and the route keeps away from it.
- **A campfire** is a block that a hit would take away, so the route leads around it.

The tools that [get within reach](README.md#getting-within-reach) of something put out fires as well, and so does a [fight](README.md#fighting-back) on the way to a monster. To an animal they only go where no fire is in the way. [make_path](make_path.md) puts out those in its way, too, and so does [mine](mine.md) on a way that it digs. All others lead around fires.

### Out of water

When the player is in water, the route begins there, wherever that is:

- Up to the surface first, and then along it to a shore. A block up counts as 5.7 ticks, and one to a side as 10.2, a little more than twice as long as to walk (derived from the vanilla physics).
- It is not always the nearest shore, but the one from which the target is reached soonest, also over a river 13 blocks wide.
- A shore is a place to stand that is not higher than the water: ground level with its surface, or up to a block lower. The edge of a pool that is one block higher is a wall, because nobody can jump that high from the water.
- Above the water there have to be two blocks of air right at the shore, and one on the way to it. One is enough at the end of a flooded tunnel, where the water is one block deep and the floor goes on.
- In a waterfall the player also gets down: they dive in the middle of it to the water at its foot, at 4.4 ticks for a block (derived), and swim ashore from there. So whoever a waterfall has carried up while the AI was thinking gets to a target below as well as to one above. Nobody dives anywhere else.
- A current counts as still water. The player is faster than it is.
- **Bubble columns** carry whoever is in them up or down, over magma blocks and soul sand. No route leads through one. A player who is in one gets out to the nearest side first, and the route begins there. In a water elevator, with walls around, it carries them on until there is a way out.
- **Geysers** throw up whoever is in them, by several blocks. They are water up to 4 blocks deep above potent sulfur with a magma block or lava below it, and count as bubble columns, also between two eruptions.

It ends with `NO_PATH` when there is no such shore. The hint then says how to make one with [break_block](break_block.md) or [place_block](place_block.md), which both work from the water.

### From something that is no floor

A player on something that is [no floor](#blocks), such as a fence, a chest or a stalagmite, or under a ceiling that is too low, first steps down to a place right beside it, and the route begins there. So does one whom only the edge of such a thing holds up, more than a step (0.6 blocks) above the floor below the middle of their body: they can come down to that floor as well. A place that a creature fills counts for neither, such as the shulker that they stand on. They choose the place farthest from danger, then the highest, then the nearest. The drop is at most 3 blocks, which does not hurt. The same holds for the other tools that walk, for a [fight](README.md#fighting-back), and when they have to [dodge](README.md#dodging).

Where there is no such place, as between walls or above a deep drop, the reply is the `NO_PATH` error with what to do.

### In the air

A player in the air, such as one that a waterfall has just thrown off, comes down first, and the route begins where they land. With a part of the body still in the waterfall, they dive beside it. One who hangs on a [ladder](#ladders-vines-and-scaffolding), or stands on its upper edge, is not in the air: the route begins right there.

A player who flies in creative mode, such as one whom the user has just moved, ends that and comes down as well. Above lava, the void and what is not loaded they stay in the air.

Who has not come down after 3 seconds gets the `NO_PATH` error that they are not standing on a floor. The same goes for one who is still in a bubble column by then, as in a water elevator that goes farther than 42 blocks up or 18 down (derived); the next call goes on from there. So the hint is to call it again, and to ask the player only when that fails too. And it goes for one whom a geyser throws up: above a magma block that ends by itself, but above lava it does not, and the player stays up there.

### Without a height

- On open land the player ends on the ground, however high it is.
- With several floors above each other, it is the one reached soonest, which may be a cave or a lower floor. When the floor matters, give `y`.
- Without a route, the nearest place is measured horizontally only.

### Wrong height

When nobody can stand at the given `y`, the player does not move.

- The hint names the height the player would get to without `y`, for example `call goto with y=139, the height there that you can walk to`, and [sail](sail.md) or [make_path](make_path.md) for when it has to be the other height.
- If there is none, the error is the same as without `y`: there is no route at any height, or a [closed door](#doors) is there.

### No route

The error names the place nearest to the target among those the search reached, in a straight line if `y` is given.

- One right below the target means that the target is too high, for example on a roof.
- One beside it means that something is in between.
- When the search stopped at its limit, there may be a nearer one.

The hint is to call [sail](sail.md) when water is in the way, and otherwise [make_path](make_path.md) with the same target. It is the same text each time: `goto` looks neither for water nor for a boat. When the search stopped at its limit, the hint is to go to that nearest place first and to call `goto` again from there, and the other two come after that. A player who is at that nearest place already gets the hint for these at once.

### No way out

When there is no route and none of the places the player can reach is beside an area that is not loaded, the player is shut in, for example on a roof, in a pit or in a room with a closed iron door.

The error then says so, and its hint is to call [sail](sail.md) when water is in the way, and otherwise [make_path](make_path.md) with the same target. Where a [door stays closed](#opening-doors), what opens it comes first.

## The walk

### Moving

The player's input is replaced while walking.

- Each tick the player faces the center of the next block, or of one farther on where the ground is open, and walks forward, jumping when blocked before a higher block. Vanilla physics does the rest.
- Over open ground they [sprint](#sprinting). The auto-jump option does nothing meanwhile.
- They look along the next 6 steps of the way: straight ahead on level ground, up on the way up and down on the way down. The look turns up or down by 5 degrees a tick, so that it does not jump after digging or placing. This makes no difference to the walk.
- A block counts as reached when the player is in it, at most 0.6 blocks above its floor.

### Straight ways

Over open ground the player walks in a straight line at any angle. Each tick it looks at the next 6 steps of the route and heads for the farthest one with an open way to it. The way is open when all that the body passes over, to the very corners,

- is level: nothing in it is more than 1/16 of a block higher than the rest, as grass is beside a dirt path
- is not beside [danger](#keeping-away-from-danger), so the player keeps the same distance from it as the route does

When the player sets out on it, there is also room on both sides for the slide to a side and 0.1 blocks more. A straight way goes on to the middle of its last step, so on open ground the player does not turn to a side right before the target.

Everywhere else, such as on stairs and slabs, through a doorway, before a jump or a drop, on soul sand and past danger, the player goes from block to block.

### Sprinting

On a [straight way](#straight-ways) the player sprints as long as

- they have 19 food points or more. A block at a sprint adds 0.1 exhaustion, and 4 of that take one point of saturation or then of food (vanilla), so 40 blocks cost one point. With 18 or more the player heals, so a sprint never takes the food that they need for that
- they would come to rest more than a block before the end of that way. So they are at walking speed again when they get to a turn, a jump, a drop, a door or the target

They begin only with room for two blocks of it, so that they do not begin again and again on uneven ground.

Everywhere else they walk, so nothing changes on stairs, on ledges and past danger. The route is chosen by the times at a walk.

### Doorways

The leaf of a door leaves 0.8125 blocks, and the body is 0.6 wide. In the middle of the block it would have only 0.0125 blocks to spare. So the player

- heads for the middle of what the leaf leaves free, with 0.1 blocks to spare on each side
- lines up for that in the block before, and does not go on while the body would touch the leaf
- brakes a slide to a side that would end at the leaf

When somebody closes the door on the way, the walk ends because the blocks changed.

### Opening doors

- The player stops in front of the door and opens it as [switch_block](switch_block.md) does, by the same rules. In a doorway, they open the next door from there.
- They walk through and stop at the first place behind it that is in no doorway. There they turn round and close it the same way.
- Where doorways follow one another and the way turns in one of them, they close the doors behind them from there. From behind the corner, the wall can hide a door.
- A door that is open when they come stays open, also when somebody else or a pressure plate has just opened it.
- Of a double door, only the leaf on the route is opened.
- The open leaf can be in the way out of the doorway to a side. When no other way there is shorter, the player walks through, closes the door and goes back into the doorway.

A door stays closed when something would come off or down with it, such as a torch on it. The route then leads around it, or through another door.

When a door does not open, it counts as a wall until the call ends, and the player looks for another way from where they are. That is so when:

- `switch_block` would refuse to open it
- something is in front of it for 3 seconds, such as a mob
- the server takes it back, as in a protected area
- the pressure plate in front of it has not opened it after 3 seconds

When there is no other way, the error names each of these doors and says why:

```
ERR NO_PATH | no walking route to 0,64,4: you cannot walk out of the area you are in; the nearest place you can reach is 0,64,1; oak_door at 0,64,2 stays closed, because wall_torch at 0,65,1 would come off or down with it; switch_block opens it all the same | hint=open the door that is named here with switch_block, then call goto again; when that fails too, call sail when water is in the way, otherwise make_path with the same target, which digs and places blocks
```

The hint for an iron door is another one, because it does not open by hand: to take off with [break_block](break_block.md) what the door holds, such as the torch. When the pressure plate did not open it, it is to switch a lever beside it, or to place one there first.

A door that does not close again does not stop the player. The reply tells of it as [`left_open`](#reply). When the call ends early between opening a door and closing it, the error tells which one is open:

```
ERR PAUSED | the user paused you; stopped at 0,64,2; left open: oak_door at 0,64,2 | hint=call get_status until it no longer says paused=true, then go on
```

Neither of them names a door that somebody else has closed by then.

It always comes to an end: each door is opened at most once from each side on a route, and each new route has one door less to open. After 140 seconds the call [ends](#ending) in any case.

### Pressure plates

When a pressure plate of wood or stone is right in front of a door, the player does not click. They stop on the plate, wait until the door is open and walk through. The plate closes the door behind them. It is the same for doors of iron, wood and copper.

- The plate has to be on the place from which the player goes into the doorway, at the height of the lower half of the door. There it opens the door whatever else is built around it.
- The door closes 0 to 20 ticks after the player has left the plate. They are past the leaf 8 to 10 ticks after they have stepped on it.
- For an iron door without such a plate on the side where the player comes out, the reply has [`one_way`](#reply). When the call ends early behind it, the error says `does not open from this side: iron_door at 0,64,2`.

These iron doors stay walls:

- those with a pressure plate of iron or gold. Such a plate goes up after at most 10 ticks, so the door could close in front of the player
- those with a button or a lever, or with a plate that is farther away, on a step or on soul sand. A lever that is switched on with [switch_block](switch_block.md) keeps the door open for the next `goto`. A button does not: the door closes again after 1 to 1.5 seconds (vanilla), before the AI makes its next call

### Climbing walls

A wall of 2 or 3 blocks is too high for a jump. The player gets up it all the same, and leaves the world as it was:

1. They stop in the middle of the place in front of it.
2. They jump and place a block under their feet, once for 2 blocks and twice for 3.
3. They jump onto the wall.
4. They sneak to its edge and dig the blocks away again, the highest first.

It takes:

- blocks of the kinds that [make_path](make_path.md) makes a road of, such as dirt or cobblestone. They drop at the foot of the wall and are not fetched, so each climb uses them up. For all walls on the way together the player needs enough of them. With fewer, the route has no climb at all
- a whole floor to stand on, with room above it and above the top of the wall. Where a carpet, a torch or a flower is in the place, no block goes there. Grass, leaf litter or a thin layer of snow gives way to the block and is gone afterwards
- no water or lava beside the blocks, because it would flow once they are gone

When something goes wrong on the way up, the player takes the blocks away and comes down again. From that place no wall is climbed any more until the call ends. They look for another way, and when there is none, the error says `you did not get up the wall from 0,64,1` and why.

When the call ends in the middle of it, the blocks stay, and the error names them:

```
ERR PAUSED | the user paused you; stopped at 0,65,1; blocks that you placed to climb and that are still there: 0,64,1 | hint=call get_status until it no longer says paused=true, then go on
```

Only `goto` and a [fight](attack.md#the-way-to-a-mob) get the player up walls. The other tools that walk go around, and so does the way to what has [dropped](README.md#picking-up-what-drops).

### Stairs and steps down

- Up and down stairs the player walks at full speed without a jump.
- Before a stop or a turn, it comes down the last half block slowly, as before a drop, so that it lands inside the block.

### Corners

From block to block, the player turns only when its whole body is inside the block, so that it does not touch the block at the inner corner, which may be fire. This takes about one tick more a turn.

The same holds at the start:

- Close to the side of its block, the player heads for the middle first.
- At the very edge, with the middle of the body already over a drop or a lower floor, the walk starts from the block that holds the player up (vanilla `Entity.mainSupportingBlockPos`). It then comes down slowly, as before any drop. When that block is no floor, such as a chest, the player [steps down](#from-something-that-is-no-floor) first.

### Braking

The player slides on after the keys are released: about 0.26 blocks on ordinary ground and 1.7 on ice (calculated). So it brakes by pressing back when a part of the body would slide out of:

- the target, a turn or a landing, already in the block before it
- the side of the way, for example after a turn on ice, or beside a straight way that is not open there

On ordinary ground this never slows it down before a turn.

Before a drop of more than 0.6 blocks it lets go of the keys and slides slowly off the ledge, so that it lands inside the block and not partly in the one behind.

### Slime

After a drop onto slime the player bounces and goes on toward the next step in the air. When the bounce carries it onto the edge of the higher step after that, it goes on from there.

### Checks on the way

Every tick:

- The player must be in the last step, the next one, between them or in the air above them.
- The next step must still be possible in the world as it is now.
- Once the player is in that step, it must still be a place to stand, even while the block behind holds the player up.
- No [dragon's breath](#keeping-away-from-danger) and no [fire](#fires) may have come onto what is left of the way, up to the next door. When some has, the player brakes, and looks for the way again from there.

On a straight way the player is beside these steps instead, and the way must still be open. When it no longer is, the player heads for a nearer step, or goes on from block to block.

A player who is beside the steps after that, or after a push, goes straight to the first of the next 6 steps that it gets to on level ground. One where the slide to a side has room comes first, because there may be a fire beside the way.

Otherwise the walk ends. But when the player has [stepped aside](README.md#dodging), such as from an arrow, and has not got to another step since, they look for the way again from where they are.

### Game paused

While a singleplayer game is paused (the pause menu), the walk waits.

### Ending

The tool answers the AI only when the walk is over. The walk is over when:

- the player has come to rest with the whole body in the target, or in the place where [this part of the way](#far-targets) ends
- a step takes more than 50 ticks (2.5 seconds)
- a check on the way fails
- 140 seconds are over, so that the AI gets its answer. The same `goto` then goes on from there
- the player pauses the AI
- the AI cancels the call, ends its session or connects again

When the walk ends for any reason, the keyboard input comes back. On a ladder the player goes on [holding on](README.md#on-a-ladder) until somebody presses a key.

- A walk that fails brakes first, for at most 20 ticks.
- Pausing, cancelling and the end of the 140 seconds give the keyboard back at once, without braking, and a new goto can start right away.

The player sees a line along the way and a mark at the target, see [On the screen](README.md#on-the-screen). The line shows the route from block to block, also behind doors that are still closed, so the player, who walks straight where they can, may be a little beside it.

## Limits

### On purpose

- It does not climb a wall of 4 blocks or more. From 2 blocks under the feet the player gets down again without harm, and from more they would not.
- A player whom a fall hurts does not go down 4 blocks, not even from the edge of a roof where stairs make the fall shorter. One who may fly, as in creative mode, takes no damage (vanilla `Player.causeFallDamage`) and drops from any height, also where there is no way back up.
- It does not climb a ladder that begins 2 blocks or more above the floor: a jump does not get that high.
- It does not climb from one column of vines to the next. Where some end and others beside them go on, the way ends.
- It does not sneak to land softly on slime: nobody walks down stairs like that.
- It walks over pressure plates and through tripwire, also those of a trap: players build with them, for example automatic doors.
- It opens doors whatever is behind them, such as mobs.
- Only `goto` and [attack](attack.md#hunting) sprint. The other tools that walk, such as [make_path](make_path.md) and [enter_portal](enter_portal.md), do not.

### Known problems

- A drop of 2 or 3 right after a bounce on slime starts from the top of the bounce and costs half a heart or a heart (measured).
- On a target of slime, the answer can come at the first touch, while the player is still bouncing.
- On ice next to a drop, a push, a pause or a cancelled call can slide the player over the edge.
- What pushes the player off a ladder, such as an arrow, lets them fall, however high they are.
- An armadillo rolls up when the player sprints within 7 blocks of it (vanilla `Armadillo.isScaredBy`). [use](use.md) then says that it unrolls some seconds later.
- Under ice there is no shore, and the hint does not help: `break_block` breaks no ice over water.
- With Slowness VI, as from a strong potion of the Turtle Master, a block takes 46 ticks (measured), and a step may take 50. So before a turn, and between reaching the target block and being inside it with the whole body, the walk can end as `STUCK`. The same `goto` then goes on from there.
- After a push off the block in front of a doorway, the walk ends as `STUCK`, because no straight way leads back to the door.
- Through two doors right behind each other with the leaves on opposite sides, the player brushes the leaves. On ice they can get stuck there.
- When the second of two doors right behind each other does not open and there is no other way, the player stays in the doorway of the first one, and that stays open. The error says so.
- When a call ends before the server has answered a click on a door, the error goes by what the client shows: it can say that a door is open which the server then keeps closed.
- When `goto` is called while the player stands on the pressure plate already, the door can close in front of them in the doorway, because nobody knows when the plate goes up. The walk then ends as `STUCK`. The same `goto` then goes back onto the plate and through the door.
- When a pressure plate opens a door, and every other way to a place beside its doorway takes over 20 ticks longer or there is none, the player goes through the door and back into the doorway. The door can still be open then, with the leaf in the way. The walk then ends as `STUCK` in the doorway, and the same `goto` goes on once the door has closed.
- An error does not say `does not open from this side` when the call ends before the first stop behind the door. Neither the reply nor an error tells of an iron door that was open already when the player came.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while walking.
- `NO_PATH`
  - The player is not in a place to stand, and does not [come down](#in-the-air) to one. The reason then names the block under them, as `get_surroundings` does, or the cobweb in which they hang. For one who stands on something like a fence and does not [get down from it](#from-something-that-is-no-floor), the hint is to break it with [break_block](break_block.md), or to place a block right above it when it has to stay, such as a chest; the user is asked only when neither helps. [In lava](README.md#without-a-shore) it is to call `get_status` until they are out.
  - The player hangs on a [ladder](#ladders-vines-and-scaffolding) from which no way leads to a place to stand, such as below a trapdoor that stays closed and too high above the floor. The hint says how to make one.
  - The player is in water without a [shore](#out-of-water) to swim to.
  - The target is [far away or not loaded yet](#far-targets), and the player gets no nearer.
  - The target is not a place to stand. The hint then names the height there that can be walked to.
  - The target is beyond the border of the world.
  - The target is a closed door.
  - There is no route. The reason then names the doors that [did not open](#opening-doors), the walls that the player [did not get up](#climbing-walls) and the [fires](#fires) that they did not put out.
  - [Dragon's breath](#keeping-away-from-danger) is on the only way. The hint is to call the same `goto` again.
  - The player cannot walk out of the area they are in.
  - The search limit was reached.
  - The player is riding something or is a spectator. In a boat the hint is to go ashore with [sail](sail.md).
- `NOT_ALLOWED`: a slip at the target [kills](#where-a-slip-kills), the player is as near to it as they get without that, and `anyway` is not `true`.
- `STUCK`: the reason says where the player stopped, and which door they have left open and which [blocks](#climbing-walls) they have left.
  - A step took more than 2.5 seconds.
  - Something moved the player off the route, to where no level way leads back. When they have [stepped aside](#checks-on-the-way) by themselves, they look for the way again instead.
  - The blocks on the way changed.
  - The walk took 140 seconds. The reason then also names the doors that [did not open](#opening-doors), and the hint is to call the same `goto` again.
  - The player respawned or changed dimension.
  - The AI cancelled the call, ended its session or connected again. It does not see this reply.
- `DEAD`
  - The player is dead.
  - The player died during the walk. The reason then says where.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player got [into lava](README.md#out-of-lava).
- `BUSY`: another action is already running.
- `PAUSED`
  - The player paused the AI before the walk.
  - The player paused the AI during the walk. The reason then says where the player stopped.
- `TIMEOUT`: the walk did not end in the time it can take, for example because a singleplayer game stayed paused. The walk is cancelled.

## Tests

### GotoGameTest

Before a world is open:

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.

In a world, on a stone platform at y=250:

- A block in a far chunk reads as unloaded.
- The player walks around a 2-block wall and up a 1-block step. The whole reply is exactly as expected, and the player stands there.
- Without `y`, the player walks from the step down to the platform.
- A target where the player already stands gives `OK`.
- Stairs at an inner corner read as high on every side, upside-down stairs as a full block, with water in them or not, and other stairs with water in them as something to avoid.
- Up and along upside-down stairs, as on the edge of a roof, and back down.
- From mangrove roots over a slab in the upper half of its block onto leaves, all with water in them, and down from them.
- Across an open platform, 16 blocks to the east and 8 to the south, the player, who looks at their feet at first, looks straight ahead at the end. They stay within a block of the straight line and arrive sooner than they could along the rows at a sprint.

Targets that cannot be walked to:

- In the air above the player, and above a place behind the wall: the exact error, which names the height to stand at.
- Above the wall, which cannot be climbed: the error says that there is no route at any height.
- From a fence: the player steps down from it and arrives. Between walls, the error says that they are not standing on a floor, and names the fence.
- From a chest between walls: the same error. With dirt placed right above the chest, as the hint says for it, `goto` arrives, and the chest is still there.
- From the edge of a chest and of a wall, with the middle of the body over the floor beside it, and from a chest close to its side: the player comes down and arrives.
- From a shulker: the player gets down beside it and arrives.
- The top of the wall: the error names the nearest place and says that the player cannot walk out of the area. It no longer says the latter once a row of blocks leads into an area that is not loaded.
- The wall without `y`: the error says that there is no route at any height.
- The top of a pillar on open ground: the exact error, which says that the search limit was reached and names the nearest place. From beside the pillar, which is that place, the hint is `make_path` at once.

Far targets, along a row of blocks 74 blocks long:

- When all of it is loaded, the first call ends after exactly 64 blocks with `left=10` and the hint, and the second one arrives.
- At the smallest render distance, where the target is not loaded, each call ends nearer to it with the right `left`, and the last one arrives. It takes more than one.

Pausing and cancelling:

- Pressing B during a walk gives `ERR PAUSED` with the stopped position. The player is short of the target and has keyboard input again.
- After pressing B again, the same goto arrives.
- A cancelled call ends with the stopped position and gives the keyboard back, and a goto sent right after it arrives.
- The same holds after connecting again during a walk.
- When the player changes dimension or leaves the world during a walk, the reply is the exact error for that.

### GotoDoorwayGameTest

On a platform at y=250, with a wall across it and a door in the wall.

- For doors that face each way, with the hinge on each side, open and closed, the leaf is read on the right side of the block.
- Through an open oak door with the hinge on either side, and through an open iron door, the player walks both ways. They come from one side of the door and go to the other, and run into nothing on the way.
- The player sets out in a doorway, walks into it and stops there, and goes on from there to the other side.
- Up a step with an open door on it, down behind it, and back.
- An open door with its leaf across the way, and a closed iron door: the error says that the player cannot walk out of the area. With a gap in the wall, the player walks around through that.

### GotoOpensDoorsGameTest

On the same platform. The whole reply is exactly as expected each time, and the doors are checked on the server afterwards.

- Through a closed oak door into a closed room and out again, with the leaf on either side of the block and the hinge on either side: the door is closed behind the player.
- Through an oak door and a copper door, there and back, with room between them and right behind each other: both are closed afterwards.
- Through three doors right behind each other, with a turn to the side in the last doorway: all three are closed afterwards.
- Over a step with a closed door on it, and back.
- Out of the doorway of a closed door: to the side of the leaf it is opened and closed, to the other side it stays closed.
- Out of the doorway of a closed iron door with a pressure plate on both sides, to the side of the leaf: the player goes back onto the plate on the other side and through the door.
- To a place beside the doorway, where the open leaf is in the way, and back: the player closes the door behind it and goes back into the doorway.
- An open door stays open. A door that only a pressure plate can open is walked through, and the plate closes it.
- With a gap in the wall right beside the door, the player walks around and the door stays closed. With the gap 3 blocks away, they go through the door.
- A closed iron door, also with a pressure plate of iron in front of it: the `NO_PATH` error.
- In a pen with a closed gate: the error names the gate, also for a target in the air or 200 blocks away, and after `switch_block` there the same `goto` gets out. `chest` for one outside only says that no way leads to it.
- Through an iron door with a pressure plate on both sides, back with a turn on the plate, and through once more, with the leaf on either side of the block, the hinge on either side, and plates of stone and of oak: the plates close the door each time.
- An iron door with a pressure plate on one side only: the reply names it as `one_way`, and there is no way back.
- A pressure plate that does not open the door: the error says so after 3 seconds, and its hint names a lever.
- An iron door with a pressure plate and a torch on it: it stays closed, and the hint is to break what is on the door. After `break_block` on the torch, the same `goto` goes through.
- An oak door with a pressure plate only behind it: the player opens it, closes it while standing on that plate, and it stays closed.
- A door with a torch on it: the error names both, the torch stays where it is, and with a gap in the wall the player walks around. When the torch is put on the door only while the player walks up to it, the door stays closed, too, and the error gives the same reason.
- A door that the server does not let the player open: the error says so. With a gap in the wall the player goes around through that instead.
- A door behind a villager: the error says so after 3 seconds.
- A door that the server does not let the player close again: the player arrives, and `left_open` names it.
- A pause right after the click, and one in the doorway: the error names the door that is left open.
- A door that somebody else closes right after the player has opened it: the walk ends, and the error names no door. One that the player could not close, but somebody else does while they walk on: there is no `left_open`.
- A closed door as the target, by either half, without a height, and one block below or above it: the error names the door.

### GotoClimbsGameTest

On the same platform, up to a plateau of stone. The whole reply is exactly as expected each time.

- Up 2 blocks and up 3 blocks, with dirt and with cobblestone: afterwards each block of the platform and the plateau is as it was, and 1 or 2 of the blocks carried are gone.
- Up 4 blocks, up 3 with a single block of dirt, and up 2 with a stick: there is no route, and nothing has changed.
- With a step beside the wall, the player takes that and no block.
- With water beside the nearest place at the foot of the wall, the player climbs beside it and leaves no block.
- Pressing B when the first of 2 blocks is under the feet: the error names it.
- When something carries the player away from the edge before they dig the 2 blocks away, they go on to the target, and the reply names both.

Tried once besides, as a measurement: on 1,303 walks over 11 by 11 columns of random heights, the player climbed 435 times. Each time all was as before, and they kept all of their health.

### GotoLaddersGameTest

On the same platform, with a wall and an upper floor, and a hole in that. The whole reply is exactly as expected each time, and no fall hurts the player.

- Up a ladder through the hole to the upper floor and down again, also when it begins a block above the floor.
- The same with an open trapdoor above the ladder. With the trapdoor open on another side, the error is that there is no route.
- Up and down vines on a wall, and vines of the Nether with nothing behind them.
- Up onto scaffolding and down through it, also from an arm of it with nothing below. The same with `goto` and with `make_path` for a player who has sneaked there and has sunk into the arm.
- With a bucket of water in hand, up and down the ladder and the scaffolding as without one.
- When the call is cancelled in the middle of the way down with that bucket, the player holds on, and the keyboard moves them afterwards.
- Up a ladder to a ledge in the middle, below a ceiling 2 blocks above it, on to the upper floor and back down to it.
- Up a ladder with a gap there is no route; down it the player gets.
- Out of a well up the ladder on its wall.
- Pressing B in the middle of a high ladder, on the way up and on the way down: the player stays there while paused, afterwards and after a `get_status`. The same `goto` then goes on.
- After pressing B, a press of the key to walk lets the player go.
- Pressing B while the player still stands on the upper edge of a ladder that ends above a hole: they hold on once they have slid onto it, and the same `goto` then goes on.
- From the upper edge of a ladder that ends in the middle of a wall, `goto` and `make_path` lead down the ladder.
- `make_path` from the middle of a ladder: the player first gets off it, down to the floor, and up to the upper one when the ladder ends too high above the lower.
- `switch_block` on a lever upstairs: the player climbs there.
- On a ladder below a closed trapdoor with a torch on it and above a hole, `goto` and `make_path` say that no way leads off it. From there `place_block` puts a ladder below, `switch_block` opens the trapdoor with a pickaxe in hand, and `goto` gets through.

### GotoTrapdoorsGameTest

A ladder of 9 blocks in the same house, so that the trapdoor in the hole above it is out of reach from the floor. The player has a pickaxe in hand.

- Up through a closed trapdoor and down again, with it in the lower half of its block and in the upper one: it is closed afterwards each time.
- Down from the top of the trapdoor on which the player stands.
- Over the closed trapdoor between two walls: nobody opens it.
- Pressing B while the player climbs through it: the error says that it is left open. The same `goto` then goes on.
- `switch_block` for a lever on the lower floor, called from the upper one: the player gets there through the trapdoor.
- Onto the trapdoor from below: the player stands on it, and it is closed.
- From right below one in the upper half of its block, where the player hangs.
- With the ladder going on for 9 more blocks above it, up past it and down again, and to the floor beside it and on from there in both directions.
- The error says why a trapdoor stays closed: with a torch on it, made of iron, and with its hinge on another side. With stone in its place it names none.

### GotoSafetyGameTest

At y=250.

On a platform:

- To a target beside lava, and to one at the edge high above the ground, the player walks up to the block before it, and the reply says why. The same call once more gives `NOT_ALLOWED`, and with `anyway=true` they get there.
- The player walks around the place beside a trench on the straight way, once with lava in the trench and once with a deep drop.
- From corner to corner of an open square, past a fire and past a deep hole beside the straight line, the player is never in a block next to it.
- From the edge of a pit of lava, with the middle of the body over the lava, the player gets to the other side unhurt, although the way around is long.
- Behind a wall whose near end is beyond the border of the world, the player walks around the far end. A target beyond the border gives `NO_PATH`. From beyond it the player walks back in.

On rows one block wide:

- On ice and blue ice, straight and around a corner, the player is still in the target block with the whole body 2 seconds after the answer.
- The same after 13 blocks of blue ice, and after 8 with Speed II, with fire on the other sides of the target or right behind the corner: the player is unhurt.
- The same around a corner of stone, faster with Speed II and slower with Slowness IV.
- After drops of 1, 2 and 3 with a fire right behind the landing, the player is unhurt.
- The same after a drop of 3 onto slime, with a fire right behind the target one block further.
- After a drop of 3 onto slime, one block further and up a step, the player arrives.
- From the end of a row, and from its corner, with the middle of the body over the drop, the player walks to the other end and onto the last block itself. The same from the edge of a dirt path, with the middle of the body above the lower floor beside it.
- From the edge of a full block down to the slab beside it, with Speed II and a fire right behind the slab, the player is unhurt.
- From the side of stairs, held up by their lower half, the player walks to the other end of the row.
- From right at a fence post, with the middle of the body in its block, the player walks to the other end of the row.
- To the block it is in, but reaching over the side of, the player moves inside.
- Out of a fire that was lit where the player stands, to the other end of the row. The same from the end of the row, with the middle of the body over the drop and the fire on the block that holds it up, and off a magma block.
- Out of a cobweb two blocks high, from its middle and from the edge of the block that holds the player up.
- A walk waits through the pause menu and then arrives, and does not sprint beside the drop.

Over open ground:

- With 19 food points the player sprints and arrives sooner than with 18, with which they walk. Both times they stand in the target with the whole body.

Errors:

- A second goto gives `BUSY`.
- A hole in the way, a teleport off the route and being unable to move give `STUCK` with their reasons.
- With Slowness VI, a row of 64 blocks takes longer than 140 seconds: the reply is `STUCK` with the hint to go on, and the same goto, without the effect, then arrives.
- Riding and spectator mode give `NO_PATH`, and so does a player who rises for 3 seconds instead of coming down, with the hint to call it again.
- A player who hangs in a cobweb above the ground gets the `NO_PATH` error that names it. After `break_block` there, the same goto arrives.
- From the top of a tower of 90 blocks there is no way down in survival mode. In creative mode the player drops to the foot of it, and walks on to the target.
- A player who flies a little above the floor or 6 blocks above it comes down and walks to the target. Above lava they stay in the air and get the `NO_PATH` error.
- When the player dies during a walk, the reply is `DEAD`, and so is the reply to the next goto.

Keyboard:

- The keyboard input is back after arriving, after a hole in the way, after getting stuck, after 140 seconds and after waiting in vain for the player to come down.

### BreathGameTest

At y=250, with a cloud of dragon's breath 3 blocks wide to each side between the player and the target. The same for `goto` and [make_path](make_path.md), and the player is never hurt:

- On a wide floor they go around it.
- When it comes while they walk there, they go around it, too.
- On a bridge that it covers they stay in front of it, and the reply is the `NO_PATH` error that names it. After it is gone, the same call arrives.

### WaterGameTest

In a deep river between two banks at y=250. What the player does in water by themselves is in the [tests of shared rules](README.md#watergametest).

- From the middle of the river to the east bank and to the west bank, also where the other one is nearer. The whole reply is as expected, the player stands in the target, and keyboard input is back.
- The same in creative mode, after 40, 44, 48 and 52 ticks in the water: the player never takes off. When they do so with the jump key, they come down and get there as well.
- From one bank to the other: the exact `NO_PATH` error, and the player does not go into the water.
- From 7 blocks below the surface, with `goto` and with `make_path`.
- Pausing in the middle of the river stops with `ERR PAUSED` and gives the keyboard back.
- With an edge that is one block higher than the water: the exact `NO_PATH` error from both tools. After `break_block` on the edge, or `place_block` in the water in front of it, `goto` gets out.
- Under ice: the `NO_PATH` error.
- Against a stream to its spring.
- Away from the foot of a waterfall 5 blocks high, with `goto` and with `make_path`, which digs nothing for it: right after getting there and 5, 10, 20, 40, 50, 60 and 100 ticks later. Meanwhile the water carries the player up into the middle of it, over the top and into the air beside it, and at last down and away.
- From the stream above that waterfall down to the same target, with both tools.
- Out of a flooded tunnel that is two blocks high.
- Out of a bubble column over magma and over soul sand, one block wide and three, from the bottom, from the middle and from the surface, with `goto` and with `make_path`. Up a water elevator and out at its top.
- Around a geyser on the straight way to the shore, with both tools: it does not throw the player up.

### MagmaGameTest

Ways one block wide in the air, and a rock with magma blocks in it.

- Across magma blocks, around two corners and a block up, and 3 blocks down onto some: the player keeps all of their health.
- Down from them twice, a block each: it takes at most half a heart each time. With 3 hearts left, the same way is `NO_PATH`, and the player stays where they are.
- To ore in the middle of magma blocks, with `mine` and with `make_path`: the player ends on a magma block, and has all of their health 2 seconds later.
- Down through a layer of magma blocks to ore below it, with both tools: it takes at most half a heart.
- To ore to which the only way is a step down from a magma block, with both tools and no blocks to place. With 3 hearts left: no way, and the player keeps all 3. With all of their health they get there, and it takes at most half a heart.

### GotoFireGameTest

Ways one block wide in the air, with fires on them that neither spread nor go out. Each time the player keeps all of their health and does not burn, and no fire is left.

- Through one after a run of 7 blocks, through three in a row, of which one is a soul fire, and to a target right behind a corner where one burns.
- Up a step onto a place with a fire, and down 1 and 2 blocks onto one. With one 3 blocks down it is `NO_PATH`.
- Through one that hangs on wood at the height of the head.
- Over open ground, straight through the one in the middle.
- Past one that is lit in front of the player while they walk.
- With `break_block` to dirt behind one, and with `attack` to an enderman behind one.
- A campfire stays, and so does a fire in adventure mode: `NO_PATH`.

### GotoMazeGameTest

A maze of five floors at y=250, drawn in `src/gametest/resources/maze.txt`. The player is in adventure mode there, in which [fires](#fires) stay, so that the hairpins around them are some. No fire may be gone at the end.

The player walks 45 legs between named places. On each leg:

- The whole reply is as expected.
- Nothing hurts the player.
- At the end they stand with the whole body in the target, with keyboard input back.

All legs are walked, then every problem is reported at once.

- **Cellar**
  - A labyrinth whose shortcuts are a closed iron door, a fence, a chest, brittle ice about to break and a gap one block high.
  - A causeway over lava past a gap, magma and water.
  - A low ceiling past a step it leaves no room to climb.
- **Garden**
  - A hedge spiral that starts by leading away.
  - Hairpins around fire, soul fire, a cactus, a campfire, sweet berries and a wither rose.
  - A stop in a corner and a start from there past soul fire.
  - Plants, rails and other things to walk through.
  - A minefield.
- **Cliffs**
  - Drops and steps up with fire straight ahead.
  - A drop onto slime, a step up onto slime and a walk along it.
  - A ridge open on both sides with corners, steps and drops.
- **Glacier**
  - On ice and blue ice: long runs, a turn on every block, and corners and a step down next to fire.
  - A drop into a pit.
- **Village**
  - A street of dirt paths and grass.
  - Slabs half a block up and down, with a turn and a stop before fire.
  - A hill of stairs, on the way back without a jump although auto-jump is on.
  - Winding stairs with a turn on every step.
  - Carpet, snow and a closed trapdoor.
  - A field of wheat, which is not trampled.
  - Soul sand.
  - Stairs from the side, from behind and at corners.
  - The way back through all of it.
  - A start on the lower half of stairs, and targets in the block of stairs and above a dirt path, arrive at the place that belongs to them.
- **Between the floors**
  - Stairs, one of them under a cobweb.
  - A well with a ledge for every drop.
  - A spiral staircase to the place straight above.
  - The way from the top of it back to the start, about 200 blocks.
  - A walk of about 160 blocks to a place on the same floor that can only be reached over the roof and through the cellar.

Errors in the maze:

- An island in the lava and the way out of the pit give the exact `NO_PATH` error. It says that the player cannot walk out of the area and names the nearest place: the pit itself, and a corridor of the labyrinth behind the wall beside the lava.
- When a wall appears on the way, the reply is the exact `STUCK` error, and the same goto then arrives by another way.
