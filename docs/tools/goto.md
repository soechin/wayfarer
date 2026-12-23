# goto

Walks the player to a block position and answers when the walk ends.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `status`. North is -z, east is +x |
| `y` | The height of that block, also a whole number. Left out, the player goes to the place at `x` and `z` that is reached soonest, whatever its height |

## Reply

```
OK pos=15,252,-5
```

`pos` is where the player has come to rest, which is the target. On a partial block, such as a slab or a dirt path, the feet are in that block itself, so `y` is its own `y`, not the one above. A target that is half a block off is understood: the block of stairs means the place on top of them, and the block above a slab or a dirt path means the place on it.

## How it walks

- **Route**: A* over places to stand, choosing the route with the fewest game ticks, except that it keeps away from danger (below). A place to stand is a floor with room for the body above it (the player is 1.8 tall).
- **Without a height**: on open land the player ends on the ground, however high it is. With several floors above each other, it is the one reached soonest, which may be a cave or a lower floor; when the floor matters, give `y`. Without a route, the nearest place is measured horizontally only.
- **Wrong height**: when nobody can stand at the given `y`, the player does not move, and the hint names the height the player would get to without `y`, for example `at this x and z you can walk to y=139`. If there is none, the error is the same as without `y`: there is no route at any height.
- **Moves**: one block north, east, south or west: walking, if the feet end at most 0.6 blocks higher or lower, as from slab to slab or on stairs; with a jump, up to about 1.25 blocks; or down a drop of less than 4 blocks (which does no damage). The head needs room at the higher of the two heights, on both blocks. It does not walk diagonally, dig, place blocks, swim or jump over gaps.
- **Costs**: calculated from vanilla physics: a walked step 4.6 ticks, a jump up 13.6, drops of 1, 2 and 3 blocks 9.6, 11.6 and 13.6. Measured in the game: 4.6, 12.0, 10.0, 13.0 and 14.0.
- **Keeping away from danger**: the route stays one block away from what hurts (lava, fire, soul fire, campfires, magma blocks, cactuses, sweet berry bushes, wither roses, powder snow) and from drops of 4 blocks or more, where there is another way that is not much longer. A step from a place beside something that hurts counts as 10 steps, and beside such a drop as 2. Where there is no other way, the player walks right past. Mobs are not taken into account.
- **Blocks**:
  - Free: blocks with nothing to bump into, such as air or grass.
  - Stood on: full blocks, stairs, and every other block with a flat top from side to side, such as slabs, dirt paths, farmland, soul sand, mud, snow, carpets and closed trapdoors.
  - Never stood on or walked through: liquids; blocks without such a top, such as doors, fences, walls, chests and beds; everything that hurts, as listed above; and cobwebs, portals, big dripleaves, brittle ice, sculk sensors and sculk shriekers.
  - Farmland is walked on, but never dropped onto: a fall tramples the crop.
  - Unloaded areas count as blocked.
- **Limits**: the target is at most 64 blocks away horizontally, and the search tries at most 25,000 places.
- **No way out**: when there is no route and none of the places the player can reach is beside an area that is not loaded, the player is shut in, for example on a roof, in a pit or in a room with a closed door. The error then says so, and its hint is to pick a target inside that area.
- **Nearest place**: without a route, the error names the place nearest to the target, in a straight line if `y` is given, among those the search reached. One right below the target means that the target is too high, for example on a roof; one beside it means that something is in between. When the search stopped at its limit, there may be a nearer one.
- **Moving**: the player's input is replaced while walking. Each tick the player faces the center of the next block and walks forward, jumping when blocked before a higher block; vanilla physics does the rest. The player walks and never sprints, and the auto-jump option does nothing meanwhile. A block counts as reached when the player is in it, at most 0.6 blocks above its floor.
- **Stairs and steps down**: up and down stairs the player walks at full speed without a jump. Before a stop or a turn, it comes down the last half block slowly, as before a drop, so that it lands inside the block.
- **Corners**: the player turns only when its whole body is inside the block, so that it does not touch the block at the inner corner, which may be fire. The same holds at the start: close to the side of its block, the player heads for the middle first. So does a player at the very edge, with the middle of the body already over a drop: the walk starts from the block that holds the player up (vanilla `Entity.mainSupportingBlockPos`). This takes about one tick more a turn.
- **Braking**: the player slides on after the keys are released, about 0.26 blocks on ordinary ground and 1.7 on ice (calculated), so it brakes by pressing back: at the target, before sliding sideways out of a turn on ice, and in a drop. Before a drop of more than 0.6 blocks it lets go of the keys and slides slowly off the ledge, so that it lands inside the block and not partly in the one behind.
- **Slime**: after a drop onto slime the player bounces and goes on toward the next step in the air.
- **Checks on the way**: every tick, the player must be in the last step, the next one, between them or in the air above them, and the next step must still be possible in the world as it is now. Once the player is in that step, it must still be a place to stand, even while the block behind holds the player up. Otherwise the walk ends.
- **Game paused**: while a singleplayer game is paused (the pause menu, or the window losing focus), the walk waits.
- **Ending**: when the walk ends for any reason, the keyboard input comes back. The tool answers when the player has come to rest at the target, when a step takes more than 40 ticks (2 seconds), when a check on the way fails, when the player pauses the AI, or when the AI cancels the call, ends its session or connects again. A walk that fails brakes first, for at most 20 ticks; pausing and cancelling give the keyboard back at once, without braking, and a new goto can start right away.

## Limits

On purpose:

- It does not go down 4 blocks, not even from the edge of a roof where stairs make the fall shorter.
- It does not sneak to land softly on slime: nobody walks down stairs like that.
- It walks over pressure plates and through tripwire, also those of a trap: players build with them, for example automatic doors.

Known problems:

- A drop of 2 or 3 right after a bounce on slime starts from the top of the bounce and costs half a heart or a heart (measured).
- On a target of slime, the answer can come at the first touch, while the player is still bouncing.
- On ice next to a drop, a push, a pause or a cancelled call can slide the player over the edge.
- A player flying in creative mode never lands on a step, so the walk ends as `STUCK`.

## Errors

| Code | When |
|---|---|
| `INVALID_ARGUMENT` | An argument is missing or not a whole number, or the target is more than 64 blocks away |
| `NOT_IN_WORLD` | Outside a world, or the player left the world while walking |
| `NO_PATH` | The player is not in a place to stand (the reason then names the block under them, as `surroundings` does), the target is not loaded yet or is not a place to stand (the hint then names the height there that can be walked to), there is no route, the player cannot walk out of the area they are in, the search limit was reached, or the player is riding something or is a spectator |
| `STUCK` | A step took more than 2 seconds, something moved the player off the route, the blocks on the way changed, the player respawned or changed dimension, or the AI cancelled the call, ended its session or connected again (it does not see this reply). The reason says where the player stopped |
| `DEAD` | The player is dead, or died during the walk. During the walk, the reason says where |
| `BUSY` | A goto, break_block or place_block is already running |
| `PAUSED` | The player paused the AI, before or during the walk. During the walk, the reason says where the player stopped |
| `TIMEOUT` | The walk did not end in the time it can take, for example because a singleplayer game stayed paused; the walk is cancelled |

## Tests

- `GotoGameTest`: on the title screen the reply is exactly the `NOT_IN_WORLD` error. A block in a far chunk reads as unloaded. On a stone platform at y=250, the player walks around a 2-block wall and up a 1-block step; the whole reply is exactly as expected, and the player stands there. A target in the air above the step gives the exact error, which names the height of the step; above the wall, which cannot be climbed, it says that there is no route at any height. A target 64.4 blocks away gives the exact error, with the distance rounded up. Without `y`, the player walks from the step down to the platform. So does a target 64 blocks away at the smallest render distance, which is not loaded. On a fence, the error says that the player is not standing on a floor, and names the fence. The top of the wall cannot be reached: the error names the nearest place and says that the player cannot walk out of the area; it no longer says the latter once a row of blocks leads into an area that is not loaded. Without `y`, the error says that there is no route at any height. Pressing B during a walk gives `ERR PAUSED` with the stopped position, the player is short of the target and has keyboard input again; after pressing B again, the same goto arrives. A cancelled call ends with the stopped position and gives the keyboard back, and a goto sent right after it arrives. The same holds after connecting again during a walk.
- `GotoSafetyGameTest`: at y=250. On a platform, the player walks around the place beside a trench on the straight way, once with lava in the trench and once with a deep drop. The rest is on rows one block wide. On ice and blue ice, straight and around a corner, the player is still in the target block 2 seconds after the answer. After drops of 1, 2 and 3 with a fire right behind the landing, the player is unhurt. From the end of a row, and from its corner, with the middle of the body over the drop, the player walks to the other end and onto the last block itself. A walk waits through the pause menu and then arrives, and does not sprint. A second goto gives `BUSY`; a hole in the way, a teleport off the route and being unable to move give `STUCK` with their reasons; riding and spectator mode give `NO_PATH`. When the player dies during a walk, the reply is `DEAD`, and so is the reply to the next goto. The keyboard input is back after arriving, after a hole in the way and after getting stuck.
- `GotoMazeGameTest`: a maze of five floors at y=250, drawn in `src/gametest/resources/maze.txt`. The player walks 45 legs between named places; on each the whole reply is as expected, nothing hurts the player, and at the end they stand on the target with keyboard input back. All legs are walked, then every problem is reported at once.
  - Cellar: a labyrinth whose shortcuts are a door, a fence, a chest, brittle ice about to break and a gap one block high; a causeway over lava past a gap, magma and water; a low ceiling past a step it leaves no room to climb.
  - Garden: a hedge spiral that starts by leading away; hairpins around fire, soul fire, a cactus, a campfire, sweet berries and a wither rose; a stop in a corner and a start from there past soul fire; plants, rails and other things to walk through; a minefield.
  - Cliffs: drops and steps up with fire straight ahead, a drop onto slime, a step up onto slime and a walk along it, and a ridge open on both sides with corners, steps and drops.
  - Glacier: on ice and blue ice, long runs, a turn on every block, and corners and a step down next to fire; a drop into a pit.
  - Village: a street of dirt paths and grass; slabs half a block up and down, with a turn and a stop before fire; a hill of stairs, on the way back without a jump although auto-jump is on, and winding stairs with a turn on every step; carpet, snow and a closed trapdoor; a field of wheat, which is not trampled; soul sand; stairs from the side, from behind and at corners; and the way back through all of it. A start on the lower half of stairs, and targets in the block of stairs and above a dirt path, arrive at the place that belongs to them.
  - Between the floors: stairs, one of them under a cobweb, a well with a ledge for every drop, a spiral staircase to the place straight above, the way from the top of it back to the start, about 200 blocks, and a walk of about 160 blocks to a place on the same floor that can only be reached over the roof and through the cellar.
  - An island in the lava and the way out of the pit give the exact `NO_PATH` error, which says that the player cannot walk out of the area and names the nearest place: the pit itself, and a corridor of the labyrinth behind the wall beside the lava. When a wall appears on the way, the reply is the exact `STUCK` error, and the same goto then arrives by another way.
