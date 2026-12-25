# goto

Walks the player to a block position and answers when the walk ends.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `get_status`. North is -z, east is +x |
| `y` | The height of that block, also a whole number. Left out, the player goes to the place at `x` and `z` that is reached soonest, whatever its height |

## Reply

```
OK pos=15,252,-5
```

`pos` is where the player has come to rest, which is the target.

- The whole body is inside that block, so the player stands on nothing else. A player who is in it already, but reaches over its side, moves inside first.
- On a partial block, such as a slab or a dirt path, the feet are in that block itself, so `y` is its own `y`, not the one above.
- A target that is half a block off is understood: the block of stairs means the place on top of them, and the block above a slab or a dirt path means the place on it.

## The route

A* over places to stand, choosing the route with the fewest game ticks, except that it keeps away from danger (below). Among routes that take equally long, it keeps near the straight line to the target.

A place to stand is a floor with room for the body above it (the player is 1.8 tall).

### Limits

- The target is at most 64 blocks away horizontally.
- The search tries at most 25,000 places.

### Moves

A move goes one block north, east, south or west.

| Move | When |
|---|---|
| Walk | The feet end at most 0.6 blocks higher or lower, as from slab to slab or on stairs |
| Jump | Up to about 1.25 blocks up |
| Drop | Less than 4 blocks down, which does no damage |

The head needs room at the higher of the two heights, on both blocks.

The route itself never goes diagonally, but over open ground the player walks [straight](#straight-ways) all the same. It does not dig, place blocks, swim or jump over gaps.

### Costs

Calculated from vanilla physics, in ticks.

| Move | Calculated | Measured in the game |
|---|---|---|
| A walked step | 4.6 | 4.6 |
| A jump up | 13.6 | 12.0 |
| A drop of 1 block | 9.6 | 10.0 |
| A drop of 2 blocks | 11.6 | 13.0 |
| A drop of 3 blocks | 13.6 | 14.0 |

### Blocks

| Kind | Blocks |
|---|---|
| Free | Blocks with nothing to bump into, such as air or grass |
| Free but for the leaf | [Doors](#doors) |
| Stood on | Full blocks, stairs (upside-down ones too), and every other block with a flat top from side to side, such as slabs, dirt paths, farmland, soul sand, mud, snow, carpets and closed trapdoors |

Never stood on or walked through:

- liquids
- blocks without such a top, such as fences, walls and chests
- beds, scaffolding and azaleas
- everything that hurts, as listed under [Keeping away from danger](#keeping-away-from-danger)
- cobwebs, portals, big dripleaves, brittle ice, sculk sensors and sculk shriekers

Also:

- Farmland is walked on, but never dropped onto: a fall tramples the crop.
- To go through a portal there is [enter_portal](enter_portal.md). A player who is already in a nether portal, as after coming through it, walks out of it.
- The same holds for a player who is already in something that hurts, such as a fire or lava. The walk also goes on when a fire comes to the block that the middle of the player is over, as from the fireball of a blaze. When it comes to one beside that, which the body only reaches into, the walk can end right there.
- A player who is already on a magma block walks off it.
- It does not walk through or onto more of what hurts: a player with fire on every side is shut in. Nor does it get out of lava that is a block or more lower than the floor around it.
- Unloaded areas count as blocked.

### Doors

A door is a leaf on one side of its block, as high and as wide as the block and 3/16 thick. The rest of the block is room for the body, whether the door is open or closed and whatever it is made of.

- The player can cross every side of that block but the one with the leaf. So as a rule an open door leaves the way free, and a closed one does not.
- `goto` opens no doors. [switch_block](switch_block.md) does.
- An open door whose leaf is across the way bars it. The route then leads around, as for a closed one.
- A doorway is a place to stand like any other: the player can set out in one and stop in one, also beside the leaf of a closed door.
- The route does not drop into a doorway, because the player could land on the leaf.

### Keeping away from danger

The route stays one block away from danger, where there is another way that is not much longer.

| Danger | A step from a place beside it counts as |
|---|---|
| What hurts: lava, fire, soul fire, campfires, magma blocks, cactuses, sweet berry bushes, wither roses, powder snow | 10 steps |
| A drop of 4 blocks or more | 2 steps |

- Where there is no other way, the player walks right past.
- Mobs are not taken into account.

### Without a height

- On open land the player ends on the ground, however high it is.
- With several floors above each other, it is the one reached soonest, which may be a cave or a lower floor. When the floor matters, give `y`.
- Without a route, the nearest place is measured horizontally only.

### Wrong height

When nobody can stand at the given `y`, the player does not move.

- The hint names the height the player would get to without `y`, for example `at this x and z you can walk to y=139`.
- If there is none, the error is the same as without `y`: there is no route at any height.

### No route

The error names the place nearest to the target among those the search reached, in a straight line if `y` is given.

- One right below the target means that the target is too high, for example on a roof.
- One beside it means that something is in between.
- When the search stopped at its limit, there may be a nearer one.

### No way out

When there is no route and none of the places the player can reach is beside an area that is not loaded, the player is shut in, for example on a roof, in a pit or in a room with a closed door.

The error then says so, and its hint is to pick a target inside that area.

## The walk

### Moving

The player's input is replaced while walking.

- Each tick the player faces the center of the next block, or of one farther on where the ground is open, and walks forward, jumping when blocked before a higher block. Vanilla physics does the rest.
- The player walks and never sprints, and the auto-jump option does nothing meanwhile.
- A block counts as reached when the player is in it, at most 0.6 blocks above its floor.

### Straight ways

Over open ground the player walks in a straight line at any angle. Each tick it looks at the next 6 steps of the route and heads for the farthest one with an open way to it. The way is open when all that the body passes over, to the very corners,

- is level: nothing in it is more than 1/16 of a block higher than the rest, as grass is beside a dirt path
- is not beside [danger](#keeping-away-from-danger), so the player keeps the same distance from it as the route does

When the player sets out on it, there is also room on both sides for the slide to a side and 0.1 blocks more. A straight way goes on to the middle of its last step, so on open ground the player does not turn to a side right before the target.

Everywhere else, such as on stairs and slabs, through a doorway, before a jump or a drop, on soul sand and past danger, the player goes from block to block.

Measured in the game, on a stone platform and on natural ground (windswept hills, forest and meadow):

| Walk | From block to block | Straight |
|---|---|---|
| 40 blocks along a row | 188 ticks | 188 ticks |
| 28 blocks east and 28 south | 264 ticks | 187 ticks |
| 36 blocks east and 18 south | 255 ticks | 190 ticks |
| 67 walks of about 40 blocks on natural ground | 21,173 ticks | 18,959 ticks |

The 67 are all the walks that arrived both times. The generated ground was not quite the same in the two runs. In 61 of the walks the route had as many steps and height changes both times: they took 19,104 and 17,216 ticks, and none was slower. Of the other 6, one was slower, on a longer route.

### Doorways

The leaf of a door leaves 0.8125 blocks, and the body is 0.6 wide. In the middle of the block it would have only 0.0125 blocks to spare. So the player

- heads for the middle of what the leaf leaves free, with 0.1 blocks to spare on each side
- lines up for that in the block before, and does not go on while the body would touch the leaf
- brakes a slide to a side that would end at the leaf

When somebody closes the door on the way, the walk ends because the blocks changed.

### Stairs and steps down

- Up and down stairs the player walks at full speed without a jump.
- Before a stop or a turn, it comes down the last half block slowly, as before a drop, so that it lands inside the block.

### Corners

From block to block, the player turns only when its whole body is inside the block, so that it does not touch the block at the inner corner, which may be fire. This takes about one tick more a turn.

The same holds at the start:

- Close to the side of its block, the player heads for the middle first.
- At the very edge, with the middle of the body already over a drop or a lower floor, the walk starts from the block that holds the player up (vanilla `Entity.mainSupportingBlockPos`). It then comes down slowly, as before any drop.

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

On a straight way the player is beside these steps instead, and the way must still be open. When it no longer is, the player heads for a nearer step, or goes on from block to block.

A player who is beside the steps after that, or after a push, goes straight to the first of the next 6 steps that it gets to on level ground. One where the slide to a side has room comes first, because there may be a fire beside the way.

Otherwise the walk ends.

### Game paused

While a singleplayer game is paused (the pause menu, or the window losing focus), the walk waits.

### Ending

The tool answers the AI only when the walk is over. The walk is over when:

- the player has come to rest with the whole body in the target
- a step takes more than 50 ticks (2.5 seconds)
- a check on the way fails
- the player pauses the AI
- the AI cancels the call, ends its session or connects again

When the walk ends for any reason, the keyboard input comes back.

- A walk that fails brakes first, for at most 20 ticks.
- Pausing and cancelling give the keyboard back at once, without braking, and a new goto can start right away.

The player sees the way and the target as particles, see [On the screen](README.md#on-the-screen). They show the route from block to block, so beside a straight way they are a little off the line.

## Limits

### On purpose

- It does not go down 4 blocks, not even from the edge of a roof where stairs make the fall shorter.
- It does not sneak to land softly on slime: nobody walks down stairs like that.
- It walks over pressure plates and through tripwire, also those of a trap: players build with them, for example automatic doors.

### Known problems

- A drop of 2 or 3 right after a bounce on slime starts from the top of the bounce and costs half a heart or a heart (measured).
- On a target of slime, the answer can come at the first touch, while the player is still bouncing.
- On ice next to a drop, a push, a pause or a cancelled call can slide the player over the edge.
- A player flying in creative mode never lands on a step, so the walk ends as `STUCK`.
- After a push off the block in front of a doorway, the walk ends as `STUCK`, because no straight way leads back to the door.
- Through two doors right behind each other with the leaves on opposite sides, the player brushes the leaves. On ice they can get stuck there: in 6 of 4,000 simulated walks.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number.
  - The target is more than 64 blocks away.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while walking.
- `NO_PATH`
  - The player is not in a place to stand. The reason then names the block under them, as `get_surroundings` does.
  - The target is not loaded yet.
  - The target is not a place to stand. The hint then names the height there that can be walked to.
  - There is no route.
  - The player cannot walk out of the area they are in.
  - The search limit was reached.
  - The player is riding something or is a spectator.
- `STUCK`: the reason says where the player stopped.
  - A step took more than 2.5 seconds.
  - Something moved the player off the route, to where no level way leads back.
  - The blocks on the way changed.
  - The player respawned or changed dimension.
  - The AI cancelled the call, ended its session or connected again. It does not see this reply.
- `DEAD`
  - The player is dead.
  - The player died during the walk. The reason then says where.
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
- Stairs at an inner corner read as high on every side, upside-down stairs as a full block, and stairs with water in them as something to avoid.
- Up and along upside-down stairs, as on the edge of a roof, and back down.
- Across an open platform, 16 blocks to the east and 8 to the south, the player stays within a block of the straight line and arrives sooner than it could along the rows.

Targets that cannot be walked to:

- In the air above the player, and above a place behind the wall: the exact error, which names the height to stand at.
- Above the wall, which cannot be climbed: the error says that there is no route at any height.
- 64.4 blocks away: the exact error, with the distance rounded up.
- 64 blocks away at the smallest render distance, where it is not loaded: the exact error.
- From a fence: the error says that the player is not standing on a floor, and names the fence.
- The top of the wall: the error names the nearest place and says that the player cannot walk out of the area. It no longer says the latter once a row of blocks leads into an area that is not loaded.
- The wall without `y`: the error says that there is no route at any height.
- The top of a pillar on open ground: the exact error, which says that the search limit was reached and names the nearest place.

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

### GotoSafetyGameTest

At y=250.

On a platform:

- The player walks around the place beside a trench on the straight way, once with lava in the trench and once with a deep drop.
- From corner to corner of an open square, past a fire and past a deep hole beside the straight line, the player is never in a block next to it.
- From the edge of a pit of lava, with the middle of the body over the lava, the player gets to the other side unhurt, although the way around is long.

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
- To the block it is in, but reaching over the side of, the player moves inside.
- Out of a fire that was lit where the player stands, to the other end of the row. The same from the end of the row, with the middle of the body over the drop and the fire on the block that holds it up, and off a magma block.
- A walk waits through the pause menu and then arrives, and does not sprint.

Errors:

- A second goto gives `BUSY`.
- A hole in the way, a teleport off the route and being unable to move give `STUCK` with their reasons.
- Riding and spectator mode give `NO_PATH`.
- When the player dies during a walk, the reply is `DEAD`, and so is the reply to the next goto.

Keyboard:

- The keyboard input is back after arriving, after a hole in the way and after getting stuck.

### GotoMazeGameTest

A maze of five floors at y=250, drawn in `src/gametest/resources/maze.txt`.

The player walks 45 legs between named places. On each leg:

- The whole reply is as expected.
- Nothing hurts the player.
- At the end they stand with the whole body in the target, with keyboard input back.

All legs are walked, then every problem is reported at once.

- **Cellar**
  - A labyrinth whose shortcuts are a closed door, a fence, a chest, brittle ice about to break and a gap one block high.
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
