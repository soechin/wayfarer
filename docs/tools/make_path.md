# make_path

Gets the player to a block position: walks where it can, and digs where walking does not get there. It answers when the player has arrived, when there is no way, or after a part of a long one.

It is the same on the surface, underground and in the Nether, for example out of a pit, down to ores or through a hill. What it leaves behind is a way that any player can walk in both directions, without digging, placing or jumping over gaps.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `get_status`. It can be any distance away, and inside rock |

## Reply

At the target:

```
OK pos=12,64,-5 dug=43
```

After a part of the way:

```
OK pos=1,40,3 left=85 dug=43
```

| Key | Meaning |
|---|---|
| `pos` | Where the player is now |
| `left` | The fewest steps that are still missing. Each goes one block to a side, and at most one up or down with it, so the way itself is usually longer. Left out at the target |
| `dug` | How many blocks the player has dug in this call, plants included; left out when there were none |

- With `left`, the AI calls it again with the same target.
- As with [goto](goto.md#reply), a target that is half a block off is understood: the block above a slab means the place on it.

Without a way, the error says how near to the target it can get and what it did not dig:

```
ERR NO_PATH | no way to 12,64,-5 by walking and digging; the nearest place it can get to is 3,60,2; what it left alone, not always in the way: water or lava, blocks that are not natural; you got as far as 1,60,2, dug=12 | hint=call make_path to that place, then place_block where a floor is missing or break_block what it left alone, or pick another target
```

- What it left alone is all that was not dug anywhere in the search. It can be to the side of the way to the target.
- A missing floor, as at a gap, is never listed.
- When a block could not be dug in this call, the error says why, such as a mob in front of it. The hint is then to call it again, because the next call tries every block anew.
- How far the player got is left out when the call has done nothing yet.

## How it works

The player does one small thing at a time, and then looks at the world as it is by then:

1. walk along the road as far as nothing has to be dug
2. dig one block

Nothing is remembered of what was done, so gravel that has come down is dug like any other block. When something goes wrong, it looks again and finds another way.

## The road

### Steps

- One block north, east, south or west, never diagonal.
- At most as high as a jump goes, about 1.25 blocks, and no further down than that, so that the way back is possible.
- The body has 2 blocks of room, and 3 where the road goes up or down.
- There must be a floor already: nothing is placed.
- Slabs, soul sand, dirt paths and other partial blocks are walked on and stay.

### Which way

It takes what costs the fewest game ticks, in the time that walking and digging take with the tools the player carries. On top of that:

| What | Counts for |
|---|---|
| Walking beside something that hurts, or beside a drop of 4 blocks or more | 10 times or 2 times as much, as for [goto](goto.md#keeping-away-from-danger) |
| A turn | 20 ticks more, so that the road is easy to walk |
| Digging away a floor that somebody can stand on | 100 ticks more, so that a road hardly ever cuts through an earlier one |
| Being more than 4 blocks above or below the straight slope from where the call began to the target, unless that is steeper than 1 block in 2 | 2 ticks more a step for each block beyond the 4 |

The way found is a good one, but not always the best one by this count.

### How far it looks

- It looks for a way that gets 24 steps nearer, uses the first 8 steps of it, and then looks again.
- It stays within 4 blocks beside the straight line to the target. Only when there is no way there, it tries 8, and then 16.
- Each of these searches tries at most 25,000 places. The player stands still while it looks: 4 ticks or less in 9 of 10 cases (measured on natural terrain), 2 seconds at most (calculated).

## Digging

It digs like [break_block](break_block.md#how-it-breaks): the best tool that the player carries, the same checks before every hit, and the same rules for what is dangerous. Without a pickaxe it digs stone by hand, which is slow and drops nothing.

### What it digs

Only natural blocks, which are those that the world itself makes, with a few exceptions:

- dirt, sand, gravel, clay, snow and the like
- stone of all kinds, netherrack, basalt, ores
- logs, leaves, mushrooms, plants

It does not dig cobblestone, planks, glass, obsidian, ice that melts, blocks of other mods, or anything else that a player may have built with. The whole list is in `NaturalBlocks`.

A plant in front of a block, such as a vine or tall grass, is dug first.

### What it leaves alone

- A block with water or lava in it or on one of its six sides. The same holds for the gravel above it that would come down.
- What would let gravel or the like fall on the player, or go away under them.
- What nothing the player carries can break, or not within 30 seconds.
- What `break_block` would refuse for another reason, such as a vine with water beside it that comes off with the block.
- What could not be dug in this call, for example because a mob stood in front.

The road leads around these.

## Ending

The call ends when:

- the player has come to rest at the target
- there is no way
- 2 minutes are over. The walk or dig that is still going on is finished first, for at most 20 seconds more; a dig that takes longer is left half done
- the player is more than 56 blocks away from where the call began, horizontally in a straight line. One `goto` still brings them back from there
- a walk or a dig went wrong 3 times, and the player has not got nearer to the target than ever before in between
- the player pauses the AI, or the AI cancels the call

While a singleplayer game is paused, the work waits, and that time does not count.

When it ends for any reason, the keyboard input comes back.

## Limits

### On purpose

- It places nothing, so it does not get across gaps, water or lava, and not up where there is only air. In the Nether that is often not enough.
- It does not pick up what drops, except what the player walks over.
- It knows nothing of mobs and does not fight.
- It leaves no light behind.
- It does not get right below where the player stands, 1 or 2 blocks deeper, because it would have to dig away their own floor. 3 blocks deeper is possible.
- To walk back, use `goto`: another `make_path` looks for a way of its own and may dig again.

### Known problems

- What players build of natural blocks counts as natural: a log cabin, a wall of dirt, a pumpkin farm.
- It can cut through the floor of an earlier road, although that counts for more.
- Gravel that comes down beside the way can block or take away a part of the road that was walked already.
- A call knows nothing of the one before. After a long detour, the next call can lead back into the same dead end; `left` then does not get less.
- In rare cases a road leads in circles until the time is over (1 of 223, measured outside the game).
- Where nothing has to be dug, the player still stops every 8 steps to look for the next part. Each stop costs 3 to 6 ticks (measured).

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number.
  - The target is outside the world.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_PATH`
  - There is no way, or none was found within the search limit.
  - The player is not in a place to stand. The reason then names the block under them.
  - The player is riding something.
- `STUCK`: the reason says why.
  - A walk or a dig went wrong 3 times, for example because a mob stands in the way, or because the server does not allow breaking blocks there. It names the last reason.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `NOT_ALLOWED`: the player is in adventure or spectator mode.
- `DEAD`: the player is dead, or died meanwhile. The reason then says where.
- `BUSY`: another action is already running.
- `PAUSED`: the player paused the AI, before or during the work. In the latter case the reason says where the player is.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### MakePathGameTest

In a rock of stone with its top at y=250. Which way the player takes is not checked, only what holds for every good one.

Arriving:

- Out of a pit 6 blocks deep, with an iron pickaxe. The keyboard input is back, and `goto` then walks down to the bottom of the pit and up again.
- The same while the server confirms every block before the next tick, as one that is near does.
- Through a wall with lava in the middle of the straight way. The lava is still there and has not flowed.
- Through a wall in which one block straight ahead comes back each time that it is dug.
- Through a wall that is covered with vines.
- Out of a nether portal, with rock right in front of it.
- On a flat way that is longer than 56 blocks it answers on the way, with `left`.

Not arriving:

- Shut in by planks: the reply is exactly the `NO_PATH` error, which names blocks that are not natural. No plank is broken.
- Pressing B while the player digs: `ERR PAUSED` with the position. The keyboard input is back, and the stone stays.

### Not checked in the game

- Gravel that comes down into the way and is dug again. That is a rule of its own in `RoadPlanTest`.
- The end of a call because its time is up or because too much went wrong. When that is, are rules of their own in `RoadProgressTest`; the reply is not checked.
- The error when a block could not be dug and there is no way around it.
- Dying, changing dimension and cancelling. `PlayerControlGameTest` checks these for all actions together.
