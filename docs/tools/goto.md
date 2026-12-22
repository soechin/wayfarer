# goto

Walks the player to a block position and answers when the walk ends.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `status`. North is -z, east is +x |

## Reply

```
OK pos=15,252,-5
```

`pos` is where the player has come to rest, which is the target.

## How it walks

- **Route**: A* over places to stand, choosing the route with the fewest game ticks. A place to stand is a full block with two free blocks above it (the player is 1.8 tall).
- **Moves**: one block north, east, south or west on the same level; one block up with a jump, which needs a third free block above the start (a jump rises about 1.25 blocks); or down a drop of up to 3 blocks (a 3-block fall does no damage). It does not walk diagonally, dig, place blocks, swim or jump over gaps.
- **Costs**: calculated from vanilla physics: a flat step 4.6 ticks, a step up 13.6, drops of 1, 2 and 3 blocks 9.6, 11.6 and 13.6. Measured in the game: 4.6, 12.0, 10.0, 13.0 and 14.0.
- **Blocks**:
  - Free: blocks with nothing to bump into, such as air or grass.
  - Never stood on or walked through: liquids, partial blocks (slabs, stairs, dirt paths, farmland, doors), and fire, soul fire, magma blocks, cobwebs, sweet berry bushes, wither roses, powder snow and portals.
  - Unloaded areas count as blocked.
- **Limits**: the target is at most 64 blocks away horizontally, and the search tries at most 25,000 places.
- **Moving**: the player's input is replaced while walking. Each tick the player faces the center of the next block and walks forward, jumping when blocked before a higher block; vanilla physics does the rest. The player walks and never sprints. A block counts as reached when the player stands in it.
- **Corners**: the player turns only when its whole body is inside the block, so that it does not touch the block at the inner corner, which may be fire. The same holds at the start: close to the side of its block, the player heads for the middle first. This takes about one tick more a turn.
- **Braking**: the player slides on after the keys are released, about 0.26 blocks on ordinary ground and 1.7 on ice (calculated), so it brakes by pressing back: at the target, before sliding sideways out of a turn on ice, and in a drop. Before a drop it lets go of the keys and slides slowly off the ledge, so that it lands inside the block and not partly in the one behind.
- **Slime**: after a drop onto slime the player bounces and goes on toward the next step in the air. When the next step is a drop of 2 or 3 as well, the fall starts from the top of the bounce and costs half a heart or a heart (measured). When the target itself is slime, the answer can come at the first touch, and the player goes on bouncing in place.
- **Checks on the way**: every tick, the player must be in the last step, the next one, between them or in the air above them, and the next step must still be possible in the world as it is now. Otherwise the walk ends.
- **Game paused**: while a singleplayer game is paused (the pause menu, or the window losing focus), the walk waits.
- **Ending**: when the walk ends for any reason, the keyboard input comes back. The tool answers when the player has come to rest at the target, when a step takes more than 40 ticks (2 seconds), when a check on the way fails, or when the player pauses the AI. A walk that fails brakes first, for at most 20 ticks; pausing gives the keyboard back at once, without braking.

Known limits: standing on a partial block, such as a dirt path, gives `NO_PATH`. In creative mode, a flying player never lands on a step, so the walk ends as `STUCK`. A push or a pause on ice next to a drop can still slide the player over the edge. If the AI cancels its call, the walk goes on until it ends; the player can stop it with the pause key.

## Errors

| Code | When |
|---|---|
| `INVALID_ARGUMENT` | An argument is missing or not a whole number, or the target is more than 64 blocks away |
| `NOT_IN_WORLD` | Outside a world, or the player left the world while walking |
| `NO_PATH` | The player is not standing on a full block, the target is not loaded yet or is not a place to stand, there is no route, the search limit was reached, or the player is riding something or is a spectator |
| `STUCK` | A step took more than 2 seconds, something moved the player off the route, the blocks on the way changed, or the player died, respawned or changed dimension. The reason says where the player stopped |
| `BUSY` | A goto is already running |
| `PAUSED` | The player paused the AI, before or during the walk. During the walk, the reason says where the player stopped |
| `TIMEOUT` | The walk did not end in the time it can take, for example because a singleplayer game stayed paused; the walk is cancelled |

## Tests

- `GotoGameTest`: on the title screen the reply is exactly the `NOT_IN_WORLD` error. A block in a far chunk reads as unloaded. On a stone platform at y=250, the player walks around a 2-block wall and up a 1-block step; the whole reply is exactly as expected, and the player stands there. A target in the air and a target 65 blocks away give the exact errors. So does a target 64 blocks away at the smallest render distance, which is not loaded. Pressing B during a walk gives `ERR PAUSED` with the stopped position, the player is short of the target and has keyboard input again; after pressing B again, the same goto arrives.
- `GotoSafetyGameTest`: on rows one block wide at y=250. On ice and blue ice, straight and around a corner, the player is still in the target block 2 seconds after the answer. After drops of 1, 2 and 3 with a fire right behind the landing, the player is unhurt. A walk waits through the pause menu and then arrives, and does not sprint. A second goto gives `BUSY`; a hole in the way, a teleport off the route and being unable to move give `STUCK` with their reasons; riding and spectator mode give `NO_PATH`. The keyboard input is back after arriving, after a hole in the way and after getting stuck.
- `GotoMazeGameTest`: a maze of four floors at y=250, drawn in `src/gametest/resources/maze.txt`. The player walks 34 legs between named places; on each the whole reply is as expected, nothing hurts the player, and at the end they stand on the target with keyboard input back. All legs are walked, then every problem is reported at once.
  - Cellar: a labyrinth whose shortcuts are a door, a fence, a slab and a gap one block high; a causeway over lava past a gap, magma and water; a low ceiling past a step it leaves no room to climb.
  - Garden: a hedge spiral that starts by leading away; hairpins around fire, soul fire, a cactus, a campfire, sweet berries and a wither rose; a stop in a corner and a start from there past soul fire; plants, rails and other things to walk through; a minefield.
  - Cliffs: drops and steps up with fire straight ahead, a drop onto slime, a step up onto slime and a walk along it, and a ridge open on both sides with corners, steps and drops.
  - Glacier: on ice and blue ice, long runs, a turn on every block, and corners and a step down next to fire; a drop into a pit.
  - Between the floors: stairs, one of them under a cobweb, a well with a ledge for every drop, a spiral staircase to the place straight above, the way from the top of it back to the start, about 200 blocks, and a walk of about 160 blocks to a place on the same floor that can only be reached over the roof and through the cellar.
  - An island in the lava and the way out of the pit give the exact `NO_PATH` error. When a wall appears on the way, the reply is the exact `STUCK` error, and the same goto then arrives by another way.
