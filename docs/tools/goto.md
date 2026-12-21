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

`pos` is where the player stands at the end, which is the target.

## How it walks

- **Route**: A* over places to stand, choosing the route with the fewest game ticks. A place to stand is a full block with two free blocks above it (the player is 1.8 tall).
- **Moves**: one block north, east, south or west on the same level; one block up with a jump, which needs a third free block above the start (a jump rises about 1.25 blocks); or down a drop of up to 3 blocks (a 3-block fall does no damage). It does not walk diagonally, dig, place blocks, swim or jump over gaps.
- **Costs**: calculated from vanilla physics: a flat step 4.6 ticks, a step up 13.6, drops of 1, 2 and 3 blocks 9.6, 11.6 and 13.6. Measured in the game: 4.6, 12.0, 8.6, 11.1 and 13.9.
- **Blocks**:
  - Free: blocks with nothing to bump into, such as air or grass.
  - Never stood on or walked through: liquids, partial blocks (slabs, stairs, dirt paths, farmland, doors), and fire, soul fire, magma blocks, cobwebs, sweet berry bushes, wither roses, powder snow and portals.
  - Unloaded areas count as blocked.
- **Limits**: the target is at most 64 blocks away horizontally, and the search tries at most 25,000 places.
- **Moving**: the player's input is replaced while walking. Each tick the player faces the center of the next block and walks forward, jumping when blocked before a higher block; vanilla physics does the rest. A block counts as reached when the player stands in it.
- **Ending**: when the walk ends for any reason, the keyboard input comes back. The tool answers when the player arrives, after a step takes more than 40 ticks (2 seconds), or when the player pauses the AI.

Known limits: standing on a partial block, such as a dirt path, gives `NO_PATH`. In creative mode, a flying player never lands on a step, so the walk ends as `STUCK`.

## Errors

| Code | When |
|---|---|
| `INVALID_ARGUMENT` | An argument is missing or not a whole number, or the target is more than 64 blocks away |
| `NOT_IN_WORLD` | Outside a world, or the player left the world while walking |
| `NO_PATH` | The player is not standing on a full block, the target is not a place to stand, there is no route, or the search limit was reached |
| `STUCK` | A step took more than 2 seconds, or the player respawned or changed dimension. The reason says where the player stopped |
| `BUSY` | A goto is already running |
| `PAUSED` | The player paused the AI, before or during the walk. During the walk, the reason says where the player stopped |
| `TIMEOUT` | The game stopped ticking (for example the pause menu in singleplayer); the walk is cancelled |

## Tests

Unit tests (`src/test`):

- `CellTest`: full blocks are solid and empty ones open; partial blocks, liquids and waterlogged blocks are avoided; hazards are avoided whatever their shape.
- `BodyTest`: a jump rises about 1.252 blocks, which climbs 1; the body needs 2 blocks and a jump 3; falls of 3 are safe; the ticks to walk a block, climb one and fall 1 to 3.
- `PathFinderTest`: straight walks; standing on the target is an empty route; going around a wall too high to climb; one block up, but not without room to jump; drops of 3 but not 4; no falling into avoided blocks; flat routes preferred over a bump of the same number of steps; deeper drops cost more; unloaded and avoided blocks are not walked on; start and target must be places to stand; the search limit; the distance limit is horizontal.
- `WalkerTest`: facing the center of the next block; moving on when standing in a step; not reaching a step in the air; an empty route has arrived; jumping only when blocked on the ground before a higher step; keeping the facing right above a step; stuck after 40 ticks on one step; each step gets its own time and the walk ends within `maxTicks`.
- `ToolRegistryTest`: missing or non-whole-number arguments are `INVALID_ARGUMENT`.

Game tests (`src/gametest`):

- `GotoGameTest`: on the title screen the reply is exactly the `NOT_IN_WORLD` error. On a stone platform at y=250, the player walks around a 2-block wall and up a 1-block step; the whole reply is exactly as expected, and the player stands there. A target in the air and a target 65 blocks away give the exact errors. Pressing B during a walk gives `ERR PAUSED` with the stopped position, the player is short of the target and has keyboard input again; after pressing B again, the same goto arrives.
