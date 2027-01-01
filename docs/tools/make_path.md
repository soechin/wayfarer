# make_path

Gets the player to a block position: walks where it can, digs where walking does not get there, and places blocks where a floor is missing. It answers when the player has arrived, when there is no way, or after a part of a long one.

It is the same on the surface, underground and in the Nether, for example out of a pit, down to ores, through a hill, or over a gap or a lake of lava. What it leaves behind is a way that any player can walk in both directions, without digging, placing or jumping over gaps.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block where the player's feet will be, the same as `pos` in `get_status`. It can be any distance away, and inside rock. In the air, it builds stairs up to it |

## Reply

At the target:

```
OK pos=12,64,-5 dug=43
```

After a part of the way:

```
OK pos=1,40,3 left=85 dug=43 placed=21 torches=2
```

| Key | Meaning |
|---|---|
| `pos` | Where the player is now |
| `left` | The fewest steps that are still missing. Each goes one block to a side, and at most one up or down with it, so the way itself is usually longer. Left out at the target |
| `dug` | How many blocks the player has dug in this call, plants included; left out when there were none |
| `placed` | How many blocks the player has placed in this call, without torches; left out when there were none |
| `torches` | How many [torches](#light) the player has put up in this call; left out when there were none |
| `stopped` | `event` when something has happened [to another player](README.md#when-something-happens-to-another-player), so that the work ended on the way; left out otherwise |
| `hint` | What to do on [a way that was open](#a-way-that-was-open), or after `stopped`; left out otherwise |

- With `left`, the AI calls it again with the same target.
- As with [goto](goto.md#reply), a target that is half a block off is understood: the block above a slab means the place on it.

### A way that was open

When the player has got to the target by walking alone, the reply says so:

```
OK pos=-154,35,42 hint="this way was open, goto walks it as well; also to get back, call goto first, and make_path when goto finds no way"
```

- In one game the AI called `make_path` 77 times and [goto](goto.md) 32 times, although 24 of those ways were open: nothing had told it. Its next way may then be a new one beside one that is there, because it looks only [near the straight line](#how-far-it-looks).
- The description of the tool names `goto` first, for the same reason. Cost: one more call where `goto` finds no way.
- It is not refused instead: whether the way is open is known only at its end, and walking it takes about as long as with `goto`.
- After a part of a way, with `left`, there is no hint, because the rest is not known yet. Nor is there one when the player has put up a torch, which `goto` never does, or was at the target already.

### No way

Without a way, the error says how near to the target it can get and what it left alone:

```
ERR NO_PATH | no way to 12,64,-5 by walking, digging and placing; the nearest place it can get to is 3,60,2; what it left alone, not always in the way: water or lava, blocks that are not natural; you got as far as 1,60,2, dug=12 | hint=call make_path to that nearest place, then break_block what is not natural in the way, or place_block where a floor is missing; when that fails too, make the path to a place more than 16 blocks to one side first
```

- What it left alone is all that was not dug or placed anywhere in the search. It can be to the side of the way to the target.
- From a place farther to one side, the straight line to the target is another one, and so is [where it looks](#how-far-it-looks). That is the way past a wide flow of lava, or a wide wall that nothing breaks.
- `places without a floor, for which you carry too few blocks` is listed when more blocks could have made a way. The hint then is to get more of them, and names those that it places. A player who carries none sees this nearly always, also when something else is in the way.
- A drop is never listed: it places no floor for [a step down](#steps).
- `dragon's breath` is listed when it kept the search from a step, because [no step leads into it](goto.md#keeping-away-from-danger). It is gone after a while, so the hint then begins with calling `make_path` again with the same target.
- When digging or placing a block went wrong in this call, the error says why, such as a mob in front of it.
  - When it went wrong during the work, the hint is to call it again, because the next call tries every block anew.
  - When it was refused before it began, as [place_block](place_block.md) would refuse it from there, too, the hint stays as it is.
- How far the player got is left out when the call has done nothing yet.

## How it works

The player does one small thing at a time, and then looks at the world as it is by then:

1. place one block beside the floor they stand on, where the road has to be [3 blocks wide](#how-wide)
2. dig one block that is in the way of the next step
3. place one block for the floor of the next step
4. walk along the road as far as nothing has to be dug or placed

Before each of these, it puts up a [torch](#light) where it is dark.

Nothing is remembered of what was done, so gravel that has come down is dug like any other block. When something goes wrong, it looks again and finds another way.

The player sees which blocks it is going to dig and to place, see [On the screen](README.md#on-the-screen).

## The road

### Where it begins

- On the ground it begins where the player stands.
- A player in water swims ashore first, in the same way as with [goto](goto.md#out-of-water), also down a waterfall. It is the shore from which the target seems soonest reached: what is left from there counts as in the search for the road, twice the time that walking takes, and more for each block up or down. So nobody climbs out at the top of a waterfall when the target is at its foot. When no shore is found that way, as on a wide sea, it is the nearest one.
- A player in the air [comes down first](goto.md#in-the-air), as with `goto`.

### Steps

- One block north, east, south or west, never diagonal. The player walks it from block to block, too, and does not cut corners over open ground as [goto](goto.md#straight-ways) does: only the road itself is sure to have a floor and safe sides.
- At most as high as a jump goes, about 1.25 blocks, and no further down than that, so that the way back is possible.
- The body has 2 blocks of room, and 3 where the road goes up or down.
- Where there is no floor, it places one for a step on the same height or up. For a step down there must be a floor already, or rock to dig into.
- Slabs, soul sand, dirt paths and other partial blocks are walked on and stay.
- Over magma blocks the player sneaks, and with 3 hearts or less takes no step down from one, as with [goto](goto.md#magma-blocks).
- A fire or a soul fire in the way is put out, and counts as one block in `dug`.
- It leads around doors, open or not, and does not begin in a doorway. To go through one, use [goto](goto.md#doors).
- Where the walls of a room are natural, such as in a room dug out of rock, it digs through one of them and leaves the door alone, so the room is open afterwards. In one game this opened the closed room around a portal to the Nether. The description says so, and to go out through the door with `goto` first. A room that lies on the straight way can still be dug through from outside.

### How wide

The road is 1 block wide on firm ground. It is 3 wide where it hangs, so that a hit does not throw the player off, on natural cliffs and ridges, too. At each place, a block goes to each of the 4 sides where the player would otherwise

- get into something that hurts, such as lava, however deep below
- fall 4 blocks or more, unless into water
- fall off a bridge into water

There is no such block:

- where there is no room beside the player anyway, as in a tunnel
- where water or lava flows
- where something is that a block does not replace, such as twisting vines
- beside a place with a partial floor, such as soul sand, unless there is a full block below the new one
- beside a place whose floor is gravel or the like that hangs in the air, because it would come down
- on ground that is there already, when the player has run out of blocks: then it walks on without them
- where a block could not be placed in this call: the road goes on without it

### Which way

It takes what costs the fewest game ticks, in the time that walking takes and digging with the tools the player carries, and 12 ticks for each block to place, those beside the road included. On top of that:

| What | Counts for |
|---|---|
| Walking beside something that hurts or a drop that kills, or beside one that only hurts | 10 times or 2 times as much, as for [goto](goto.md#keeping-away-from-danger), except above the blocks that the road places beside itself. A [fire](goto.md#fires) counts 2 times, so that the road leads through it and not around it |
| A turn | 20 ticks more, so that the road is easy to walk |
| Digging away a floor that somebody can stand on, or placing one in the room above it | 100 ticks more, so that a road hardly ever cuts through an earlier one |
| Being more than 4 blocks above or below the straight slope from where the call began to the target, unless that is steeper than 1 block in 2 | 2 ticks more a step for each block beyond the 4 |

The way found is a good one, but not always the best one by this count.

No step leads down through the air, so whoever is on a bridge higher than the target may never get down from it. When a search finds such a bridge, it looks on for a way that ends nearer to the height of the target, or just as near but on firm ground, and takes the bridge only when there is none. It does not try any bridge that is higher than that one. So from a cliff over a sea of lava, a road first digs down to the height of the target, and then crosses. It neither climbs to a ledge far above the target nor digs a tunnel far below the sea.

Where the road places blocks beside itself, whoever slips lands on them, so what is below them does not count, such as the lava below a bridge. Lava at the height of the body counts there, too, such as where it comes down beside the way. When the blocks run out, all of it counts.

### How far it looks

- It looks for a way that gets 24 steps nearer, uses the first 8 steps of it, and then looks again. On a detour it uses more of them, until it is nearer to the target than before, so that it does not go in circles.
- It stays within 4 blocks beside the straight line to the target. Only when there is no way there, it tries 8, and then 16.
- Each of these searches tries at most 25,000 places. The player stands still while it looks, mostly for 7 ticks or less, and for about 4 seconds at most.

## Digging

It digs like [break_block](break_block.md#how-it-breaks): the best tool that the player carries, the same checks before every hit, and the same rules for what is dangerous. Without a pickaxe it digs stone by hand, which is slow and drops nothing.

### What it digs

Only natural blocks, which are those that the world itself makes, with a few exceptions:

- dirt, sand, gravel, clay, snow and the like
- stone of all kinds, netherrack, basalt, ores, but not nether gold ore, which makes the piglins around angry
- logs, leaves, mushrooms, plants

It does not dig cobblestone, planks, glass, obsidian, ice that melts, blocks of other mods, or anything else that a player may have built with. The whole list is in `NaturalBlocks`.

A plant in front of a block, such as a vine or tall grass, is dug first. So is one where the player stands or leans out to when they place a block, because it can hide where to click.

### What it leaves alone

- A block with water or lava in it or on one of its six sides. The same holds for the gravel above it that would come down.
- What would let gravel or the like fall on the player, or go away under them.
- What nothing the player carries can break, or not within 30 seconds.
- What `break_block` would refuse for another reason, such as a vine with water beside it that comes off with the block.
- What holds something that is not natural and would come off or down with it, such as a torch, a ladder, a rail or a door.
- What could not be dug in this call, for example because a mob stood in front.

The road leads around these.

## Placing

It places like [place_block](place_block.md#how-it-places): the player sneaks, leans out over the edge where they do not see where to click, and walks back into the middle.

### What it places

`cobblestone`, `cobbled_deepslate`, `andesite`, `diorite`, `granite`, `tuff`, `basalt`, `blackstone`, `end_stone`, `dirt` and `netherrack`, as far as the player carries them, or [in creative mode](README.md#blocks-in-creative-mode) without that. Which one depends on the place:

- **On the ground**, so that it looks as before, the first of these:
  1. The same as below, or else as beside it. For stone that is cobblestone, for deepslate cobbled deepslate, for grass dirt: what they drop.
  2. Another natural one: andesite, diorite, granite, tuff, basalt, blackstone, end stone, dirt, netherrack.
  3. Cobblestone, then cobbled deepslate.
- **Where the floor hangs**, over a deep drop, lava or water, the first in the order at the top. Cobblestone and cobbled deepslate are not natural, so a later road does not dig them away. The fireball of a ghast destroys only dirt and netherrack (calculated).

A road never digs away what it has placed itself in the same call.

### How many blocks it takes

- About 3 for each step over a gap.
- On ways of 200 to 500 steps in the Nether to the nearest fortress it was between 15 and 493.
- When there are not enough for a floor and what belongs beside it, that step is not possible, and the way goes around or ends.

### Where it places a floor

- Into air, grass and other things that a block replaces, and into still water and lava, such as a lake or the sea of lava in the Nether.
- Not where water or lava flows. The road leads around that.
- Not when the player stands on gravel or the like that hangs in the air: it would come down.
- From a partial block, such as soul sand, only on top of a full block.
- Not where a block could not be placed in this call.

## Light

Monsters appear in the dark. So the player puts up a torch on the floor where they stand, as long as they carry any, where all of this holds:

- No daylight gets there: not in the open at night, and not at the mouth of a cave, where monsters still appear at night.
- No block gives any light there. A torch gives 14, one less with each block, so the next one comes 14 blocks later, and in between it is dark nowhere.
- A few torches keep monsters away, so not in the Nether: most mobs there do not go by light, and skeletons and endermen appear up to a light of 7, for which it would take twice as many.
- There is nothing else in the place, such as grass, and a torch holds on the floor.

It takes only `torch`, no lanterns or other torches. Without any, or when one cannot be placed, the road goes on without light.

So each torch marks a place on the road where the player can stand, and `x`, `y`, `z` can be its position. The description says so. [find_blocks](find_blocks.md) lists the torches. Which torch is on the road that it wants is up to the AI: others can stand on the floor of a house, and a road in the Nether has none. `find_blocks` counts torches on walls, such as those in mineshafts, as another kind, `wall_torch`.

## Ending

The call ends when:

- the player stands at the target, and the road there is as wide as it has to be
- there is no way
- 2 minutes are over. The walk, dig or block to place that is still going on is finished first, for at most 20 seconds more; a dig that takes longer is left half done
- the player is more than 56 blocks away from where the call began, horizontally in a straight line. One `goto` still brings them back from there
- a walk, a dig or placing a block went wrong 3 times, and the player has not got nearer to the target than ever before in between
- the player pauses the AI, or the AI cancels the call

While a singleplayer game is paused, the work waits, and that time does not count.

When it ends for any reason, the keyboard input comes back.

## Limits

### On purpose

- It does not go down through the air, for example from a cliff to a target below it with nothing in between. It gets down where there is ground, or rock to dig stairs into.
- It does not cross water or lava that flows. A player who is in water first swims [ashore](#where-it-begins), and the road begins there.
- It does not go and get blocks to place. The AI has to carry them, except in creative mode.
- It does not pick up what drops, except what the player walks over.
- Of all mobs it keeps away only from the head and the neck of an ender dragon that sits, as with [goto](goto.md#keeping-away-from-danger), and it does not fight. A hit or an arrow while the player leans out to place a bridge can throw them off, into lava too.
- It does not craft torches. The AI has to carry them.
- It does not get right below where the player stands, 1 or 2 blocks deeper, because it would have to dig away their own floor. 3 blocks deeper is possible.
- It does not get to a place in the air right above the player either, 1 to 3 blocks up, because the floor there would be in the way where they stand. The error may then ask for blocks, but these do not help. A place beside it is possible, such as the edge of the hole that the player is in, and so is 4 blocks up.
- It does not dig away the block below a torch, also one that it has put up itself, see [what it leaves alone](#what-it-leaves-alone).
- To walk back, use `goto`: another `make_path` looks for a way of its own and may dig again.

### Known problems

- What players build of natural blocks counts as natural: a log cabin, a wall of dirt, a pumpkin farm. So does what an earlier call has placed, unless it is of cobblestone or cobbled deepslate.
- It does not see a painting or an item frame on a block that it digs. These drop.
- It puts blocks into still water on its way, also where it could walk around, because one block takes less time than two turns. So a field, a ditch or a pool that never runs dry can lose its water.
- It can cut through the floor of an earlier road, or put a block into the room above it, although that counts for more.
- Blocks can run out on the way, and leave the player where it does not go on.
- Where one call ends on a bridge and the next begins, a block beside the road can be missing.
- A road can still end on a bridge or a ledge above the target from which no step leads down, such as after a wall in the sea that it must not dig and had to bridge over.
- Gravel that comes down beside the way can block or take away a part of the road that was walked already.
- A call knows nothing of the one before. After a long detour, the next call can lead back into the same dead end; `left` then does not get less.
- Where nothing has to be dug, the player still stops every 8 steps to look for the next part. Each stop costs 3 ticks on flat ground (measured), and more where the search takes longer.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number.
  - The target is outside the world.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_PATH`
  - There is no way, or none was found within the search limit. It neither digs nor walks beyond the border of the world.
  - The target is beyond that border.
  - A block that is not natural or that the player cannot break, such as bedrock, is at the target itself, at the height of the feet or of the head. The reason names it, and nobody looks for a way. While the target is not loaded yet, a later call says so.
  - The player is in water without a [shore](goto.md#out-of-water) to swim to.
  - The player is not in a place to stand, or still in the air after 3 seconds. The reason then names the block under them, or the cobweb in which they hang.
  - The player is in a doorway. `goto` leads out of it.
- `STUCK`: the reason says why.
  - A walk, a dig or placing a block went wrong 3 times, for example because a mob stands in the way, or because the server does not allow changing blocks there. It names the last reason.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `NOT_ALLOWED`
  - The player is in adventure or spectator mode.
  - The player is riding something, and would get off to place a block.
- `DEAD`: the player is dead, or died meanwhile. The reason then says where.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or during the work. In the latter case the reason says where the player is.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### MakePathGameTest

In a rock of stone with its top at y=250. Which way the player takes is not checked, only what holds for every good one.

Bridges:

- Over a gap 6 blocks wide with lava 3 blocks below, with 64 cobblestone: it arrives, each row of the gap has 3 blocks side by side, and there is as much lava as before. Then `goto` walks back over the bridge and there again.
- Over a lake of lava 6 blocks wide, where planks above keep the bridge on the lake and pale hanging moss hides where to click. It arrives, the bridge is 3 blocks wide, and no lava flows.
- Over a sea of lava 34 blocks wide, too wide to see from the shore where the road ends: with 192 cobblestone it arrives.
- Over the first gap with 6 basalt, 6 blackstone and 64 end stone: it arrives, each row has 3 of these side by side, and all the basalt and blackstone are in the bridge.
- Over the first gap without blocks: the reply is exactly the `NO_PATH` error, which says which blocks to get. Nothing is dug or placed. In creative mode it arrives without blocks, over a bridge of cobblestone.
- To the edge of the gap, where the target is in grass: the grass is dug, and a block placed beyond the edge.

Arriving:

- Out of a pit 6 blocks deep, with an iron pickaxe. The keyboard input is back, and `goto` then walks down to the bottom of the pit and up again.
- The same while the server confirms every block before the next tick, as one that is near does.
- Through a wall with lava in the middle of the straight way. The lava is still there and has not flowed.
- Through a wall in which one block straight ahead comes back each time that it is dug.
- Through a wall in which one block straight ahead has a torch on its far side. The torch is still there.
- Through a wall that is covered with vines.
- Out of a nether portal, with rock right in front of it.
- On from a fire that comes to where the player is on the way, in the same call. Nothing is dug or placed, so the reply ends with the [hint](#a-way-that-was-open) to call `goto`.
- Through a fire on open ground, through three in a row between walls that the player could climb, and through one that comes onto the way while they walk. `dug` is the number of fires, none is left, and the player does not burn.
- On a flat way that is longer than 56 blocks it answers on the way, with `left`.
- 17 blocks straight through dark rock, with 5 torches: it puts up exactly 2, says so, and no place on the way is without light.
- From a hole in the rock beside that tunnel to the torch that `find_blocks` names as the nearest. The torch is still there, and `goto` goes on along the tunnel.
- Through dark rock where the torch is taken back, as by a server that does not allow it: it arrives, and does not try another one.

Not arriving:

- Shut in by planks with an open door between them, with 64 cobblestone: the reply is exactly the `NO_PATH` error, which names blocks that are not natural. No plank is broken.
- In front of a wall of bedrock that goes on as stone beyond the border of the world, and to a target beyond the border: the reply is exactly the `NO_PATH` error.
- To a target with planks at the height of the head, or bedrock at that of the feet: the `NO_PATH` error names the block. As its hint says, the way to beside it is made.
- In the doorway of that door: the reply is exactly the `NO_PATH` error, which says so.
- In a portal on a ledge 1 block wide, with 64 cobblestone: the `NO_PATH` error says that the portal is in front of where the floor has to go.
- Pressing B while the player digs: `ERR PAUSED` with the position. The keyboard input is back, and the stone stays.

### BreathGameTest

What it checks is listed with [goto](goto.md#breathgametest): dragon's breath between the player and the target.

### DragonGameTest

What it checks is listed with [attack](attack.md#dragongametest): past the head of an ender dragon that sits.

### WaterGameTest

What it checks is listed with [goto](goto.md#watergametest): from the bottom of a river, without a shore, and from in and around a waterfall.

### Not checked in the game

- Gravel that comes down into the way and is dug again. That is a rule of its own in `RoadPlanTest`.
- The end of a call because its time is up or because too much went wrong. When that is, are rules of their own in `RoadProgressTest`; the reply is not checked.
- The error when digging or placing went wrong during the work and there is no way around it, and what happens when the server refuses a block that is placed.
- Steps up through the air, floors beside a cliff or over water, the way around lava that flows, and blocks that run out on the way. The rules for these are in `PavingTest`, `DiggingTest` and `RoadSearchTest`.
- That there is no torch in daylight and in the Nether. That is a rule of its own in `DarknessTest`.
- Natural terrain, and mobs that push the player while they lean out.
- Dying, changing dimension and cancelling. `PlayerControlGameTest` checks these for all actions together.
