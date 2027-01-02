# enter_portal

Goes through an open portal to the other dimension, and answers on the other side.

| Argument | Meaning |
|---|---|
| `x`, `y`, `z` | Any block of the portal, not of its frame. [get_surroundings](get_surroundings.md) lists the portals nearby |

## Reply

```
OK dim=minecraft:the_nether pos=12,64,-5
```

| Key | Meaning |
|---|---|
| `dim` | The dimension the player is in now |
| `pos` | Block position `x,y,z` of the player's feet now |

## Which portals

| Block | From | To | Taken away |
|---|---|---|---|
| `nether_portal` | the overworld | the nether | after 4 seconds |
| `nether_portal` | the nether | the overworld | after 4 seconds |
| `end_portal` | a stronghold | the end | at once |
| `end_portal` | the end, once the dragon is dead | where the player comes back to life | at once |

- The portal has to be open. [use](use.md) lights a [nether portal](use.md#lighting-a-nether-portal) and opens an [end portal](use.md#opening-the-end-portal).
- An `end_gateway` is not supported.
- Only the portal in the End or death leads out of the End. The portal opens when the ender dragon is dead, which the AI kills with [attack](attack.md#the-ender-dragon). The description says so, because in the End it is too late. How to prepare is up to the AI, such as to sleep in a bed first and to leave in a chest what it wants to keep.

### Getting to the end portal

1. An [ender eye that is thrown](use.md#finding-a-stronghold) tells where the stronghold begins, but not how deep.
2. There, [find_blocks](find_blocks.md) looks for `end_portal_frame` and `stone_bricks`, up to 64 blocks away and through rock. The top of a stronghold is at least 10 blocks below the sea, and can be near the bottom of the world (vanilla `StructurePiecesBuilder.moveBelowSeaLevel`). So when it finds neither, the AI goes 50 blocks down and looks again.
3. [make_path](make_path.md) leads there, but does not dig `stone_bricks`, which players build with, too. [break_block](break_block.md) opens the wall.
4. The portal can be more than 100 blocks away from where the stronghold begins, so the AI looks again on the way through its rooms.

## How it gets there

- It walks like [goto](goto.md), without digging or placing, but only to a portal at most 64 blocks away. A player in the air [comes down](goto.md#in-the-air) first. Unlike `goto`, it opens no doors and does not sprint. From farther away, or without a way to walk, come near with `goto` first.
- As with `goto`, a player who has [stepped aside](README.md#dodging), such as from an arrow, and does not get back to the route looks for the way again from where they are.
- The way there may take 78 seconds, so that the AI gets its answer also when the portal takes its time. The same call then goes on from where the player stopped.
- In a nether portal it goes to the lowest block of the column that was asked for, and stands there.
- Into an end portal it walks over the frames around it. In a stronghold there is lava below the portal, but the player is gone before they fall into it.
- A portal of the other kind stays avoided on the way.
- `goto` and `make_path` never walk into a portal, so the player does not change dimension on the way to somewhere else.

## What it waits for

1. The portal has taken the player away, for at most 30 seconds. The first time, the server also has to make the land and the portal on the other side.
2. The world there has loaded. After 30 seconds vanilla lets the player in anyway.

So a `goto` can follow at once.

### After a nether portal

- The player stands in the portal on the other side. Vanilla does not take them back before they have left it.
- `goto` walks out of it, by any block of the portal. [find_places](find_places.md) tells for the way back where it is.
- The portal is a pane in the middle of its blocks (vanilla `NetherPortalBlock.SHAPES`). Whoever stands in the middle of one has their eyes in the pane, and wherever they look, they click on nothing but the portal. So the other tools first take [a step closer](README.md#getting-within-reach) to what they need, out of the pane. This way [switch_block](switch_block.md) opens a gate right in front of the portal, or closes it, from inside, and `goto` opens a door there.
- Called in there, the tool answers `NOT_ALLOWED` instead of waiting for nothing.

### The credits

- The first time a player leaves the End by its portal, vanilla shows the poem and the credits, and the server waits until they are closed.
- The tool closes them, as Esc does. The player can still watch the credits from the options of the game.

## Errors

- `NOT_IN_WORLD`: the player is not in a world, or left it meanwhile.
- `INVALID_ARGUMENT`
  - There is no open portal at that position. The error says what is there.
  - The portal is more than 64 blocks away.
- `NOT_ALLOWED`: the player is in a nether portal already.
- `NO_PATH`: there is no way to walk there, as for [goto](goto.md#errors), or none any more from where the player has stepped aside to.
- `STUCK`
  - The walk stopped before the portal, as for `goto`.
  - The way to the portal took 78 seconds. The hint is to call the tool again.
  - Something moved the player out of the portal, or it is gone.
  - The AI cancelled the call. The AI does not get this reply.
- `TIMEOUT`
  - The portal did not take the player away. The server may not allow it.
  - The player is on the other side, but the world around them has not loaded.
  - It did not end within the longest time it can take. It is cancelled.
- `DEAD`: the player is dead, or died meanwhile, also in a world that brings them back at once.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player got [into lava](README.md#out-of-lava).
- `BUSY`: another action is running.
- `PAUSED`: the player paused the AI. In a portal, the game still takes them away.

## Tests

### EnterPortalGameTest

On a platform high up, 2 blocks in front of the portal.

Through:

- Into a lit nether portal behind an open door, by a block that is not its lowest. The call comes while the player is in the air, and they come down first. Out of the one on the other side with `goto`, and back through it into the first one.
- Into an end portal from outside its frames, with lava below it as in a stronghold. The player does not catch fire.
- Through an end portal in the End, for the first time, so with the credits. The player is at their spawn point.
- Out of a portal with stone in front of the half that the player stands in, and nothing in front of the other one, with `goto`.
- Out of a portal with a closed door right in front of the player, with `goto`, which closes it again.
- When something holds the player back in the portal, so that they do not get closer to such a door, the error says after a few seconds that the door did not open.
- Out of a portal with a fence gate in front of each half: `switch_block` opens either of them from inside, and `goto` walks out.
- Each time the reply of `enter_portal` says where the player is, no screen is open, and the keyboard input is back.

Not through:

- `INVALID_ARGUMENT`: where there is no portal.
- `NOT_ALLOWED`: in the portal that the player has just come through.
- `TIMEOUT`: where the game rule `allow_entering_nether_using_portals` is off.
- `STUCK`: when the portal goes out while the player is in it, and with Slowness VI on a way of 41 blocks.
- `DEAD`: when the player dies on the way and is back at once, before the server has told that they have no health left.

### Not checked in the game

- A world that does not load. When it ends is a rule of its own, checked by `PortalProgressTest`.
- The portal that opens when the dragon dies. The one in the test lies in the floor of the End.
