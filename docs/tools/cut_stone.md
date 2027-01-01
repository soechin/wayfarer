# cut_stone

Cuts blocks of stone, bricks, copper, concrete, packed ice and the like that the player carries into something else, such as stairs, slabs or walls, at a stonecutter within reach. Without `result` it lists what can be made of a block. It cuts everything that was ordered, or nothing. Answers when the player has what comes out.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the stonecutter, whole numbers |
| `item` | Id of the block to cut: `stone`, `copper_block`, `white_concrete`. `minecraft:` in front may be left out, also below |
| `result` | Id of what to make of it: `stone_bricks`, `stone_brick_stairs`. Without it the tool only lists what can be made |
| `count` | How many blocks to cut, 1 to 64, which is one stack. Without it one. Only with `result` |

## Reply

Without `result`:

```
OK item=copper_block carried=5
results
- chiseled_copper n=4
- copper_grate n=4
- cut_copper n=4
- cut_copper_slab n=8
- cut_copper_stairs n=4
```

With `result=stone_slab` and `count=5`:

```
OK made=stone_slab n=10 carry=10 cut=stone used=5 left=59
```

| Key | Meaning |
|---|---|
| `item` | The block |
| `carried` | How many of it the player carries that can be cut. Renamed ones do not count |
| `results` | What can be made of it, one line each, with `n`: how many come out of one block |
| `made`, `n` | What was made, and how many |
| `carry` | How many of that the player carries now |
| `cut`, `used` | What was cut, and how many blocks |
| `left` | How many of those blocks they still carry that can be cut |

## How it uses the stonecutter

### Which stonecutter

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach). That also holds for the list, because a player only sees it there.
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand. For the list they do not have to.
- Its screen is usually open for less than a second, and closes then.

### Which blocks

- Out of the smallest stacks first, because that empties the most slots. This is the rule of [chest](chest.md) and [drop](drop.md).
- Never one with a name or anything else that it did not have when it was made.
- What the player has in the off hand stays.

### What comes out

All of this is vanilla:

- What can be cut, what can be made of it, and how many come out of one block, are the recipes for the stonecutter. The client has them from the server, and they do not have to be unlocked.
- Stairs cost one block each, and six blocks for four when they are [crafted](craft.md).
- It costs no fuel and takes no time.

### Doing it

- With too few blocks, or no room for everything that comes out, nothing is cut, and the reason has the numbers. The slots that the blocks leave empty count as room.
- The tool puts the blocks in and picks the result. The server tells what comes out, and the tool looks at the room once more before it takes it.
- `OK` means that the server has cut everything, and that the player has all that came out. The tool asks for it, and asks then what is in the stonecutter and in the inventory. It never goes by what the client expects.
- It asks for it only once, and waits up to 5 seconds until the server has done or refused it. When something else changes meanwhile, such as when the player picks up an item, that does not count as an answer.
- It cannot be undone.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the stonecutter
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The stonecutter closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- Blocks that were put in and not cut come back. When it ends early, the server does that, and they can be in another slot then.
- When that happens after the tool has asked for what comes out, the reason says what was cut, or that it may be done:

  ```
  ERR NOT_CUT | the stonecutter was closed; the user did it, or it is out of reach or gone; you took the stone_slab, so it may be done already; it is not if you still carry 64 stone | hint=call get_status to see what you carry
  ```

- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **More than 64 blocks** take several calls. A stonecutter holds one stack.
- **From which blocks something can be cut** is not listed, only what can be made of one.
- **An item on the ground**: if the player picks something up in the moment when the server cuts, a part of what comes out can fall on the ground. The reason says how much. Only when they pick up more of the same in that very moment, the number can be too low, or the reply can be `OK`.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `item` is missing or empty.
  - There is no such item.
  - `count` is not from 1 to 64, or is given without `result`.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the stonecutter.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no stonecutter.
- `NO_RECIPE`: a stonecutter does not cut this block, or does not make the result out of it.
- `NO_ITEM`: the player carries too few of the block that may be cut. The reason says how many.
- `NOT_ALLOWED`
  - There is no room for everything that comes out. The reason says for how many there is.
  - The player is in spectator mode.
- `NOT_CUT`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the stonecutter.
  - The stonecutter did not open within 5 seconds, or it was closed too early.
  - The server did not cut anything.
  - The server cut only a part, because the player picked something up meanwhile. The reason says how many blocks are cut, and into what.
  - The server had not answered after 5 seconds, or had put the blocks back. When it was asked for what comes out by then, the reason says that it may be done.
  - The server cut everything, but the player picked something up meanwhile, and there was no room any more for a part of what came out. The reason says how much of it fell on the ground.
  - The player picked something up meanwhile, and there is no room any more for the blocks that were put in. They fall on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the stonecutter.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the stonecutter.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### CutStoneGameTest

What the player carries is compared on the server and on the client.

Listing and cutting:

- The lists for stone, and for a copper block, white concrete and packed ice that the player does not carry, are the recipes of the game.
- Five stone out of a stack of 64 and one of 3 become ten slabs: the small stack goes first, and a renamed stone stays. Then one stone without `count`, and one more into a stack of slabs that is there already.
- 64 copper blocks out of two stacks become 512 slabs.
- With every slot taken, three stone become six slabs, because the last stone leaves its slot.

Refused, with nothing cut:

- `NO_ITEM`: one stone too few, only renamed ones, and blocks in the off hand.
- `NOT_ALLOWED`: room for one of four slabs, no room at all, and spectator mode.
- `NO_RECIPE`: dirt, with and without `result`, and an oak slab out of stone.
- `CANNOT_REACH`: no stonecutter there. To one out of reach the player walks.
- `INVALID_ARGUMENT`: items that do not exist, `count` alone, 0 and 65.

Stopped:

- A server that does not open the stonecutter, one that puts the blocks back at once, one that never answers, and one that stops answering when it is asked for the slabs, are named as the reason. With the last one the reply says that it may be done.
- When the server hears of the clicks half a second late and the player picks up dirt meanwhile, the tool waits for it.
- When dirt takes the only free slot meanwhile, two of five stone are cut, the reply says so, and the other three come back. When there is no room left at all, nothing is cut and everything comes back.
- When dirt, or one more slab, takes the room for the last one of ten slabs meanwhile, all five stone are cut, the reply says that one slab fell on the ground, and it lies there.
- B stops it while the stonecutter is open, tried 0 to 8 ticks after it opened. Either everything comes back or everything is cut, the client knows which, and the reply never hides that it is cut.
- When the stonecutter is closed right after the server has cut the stone, the reply says that it may be done or that it is.

### Not checked in the game

- No room any more for the blocks that were put in. The reply is the one of the anvil, see [anvil](anvil.md#anvilgametest).
- Waiting for what is in the way, and a stonecutter that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
