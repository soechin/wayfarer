# level_ground

Makes the ground of an area flat, or hollows out a room inside a hill or underground. The player digs everything natural above the floor, up to the height that the AI names, and fills the holes in the floor.

It is there to prepare the place for [build](build.md). It gets to the area over open ways: the way into a hill is made with [make_path](make_path.md).

## Arguments

| Name | Meaning |
|---|---|
| `x1`, `z1`, `x2`, `z2` | Whole numbers: two opposite corners of the area, in any order. Both belong to it, so from 10 to 18 are 9 blocks. At most 32 by 32 |
| `floor_y` | y of the blocks to stand on, which is one below the feet of a player who stands there |
| `height` | How many blocks above the floor are to be free, from 1 to 32. The floor does not count: a room with 3 blocks of air takes 3. On open ground it takes as many as the highest ground, hill or tree in the area |

At most 4,000 blocks may be left to dig and to fill in one call. What is flat already does not count.

## Reply

```
OK dug=164 placed=3 with=dirt,cobblestone left=38 stopped=time_up above=12 torches=1 pos=4,64,-6 hint="call level_ground again with the same arguments"
got
- cobblestone n=120
- dirt n=41
left
- stone n=36 at=2..5,64,-8..-4;2..5,65,-8..-5
- stone at=7,65,-3 why="water is beside it, which would flow out"
- water at=8,65,-3 why="level_ground takes away no water"
```

| Key | Meaning |
|---|---|
| `dug` | How many blocks this call has dug |
| `placed` | How many holes it has filled |
| `with` | What it has filled them with; left out when there were none |
| `already_level` | `true` when there was nothing to do |
| `left` | How many places are not as they should be; left out when there are none |
| `stopped` | Why the call ended before it had tried them all, see [below](#when-it-stops) |
| `above` | How many natural blocks lie right on top of the area: the ceiling of a room, or the rest of a hill for which `height` was too small; left out when there are none |
| `torches` | How many torches the player has put up; left out when there were none |
| `pos` | Where the player is now |
| `hint` | The next step, when something is left |

- `got` lists what came into the inventory, and `drops` what the blocks dropped and still lies there.
- `left` lists the places that are not as they should be, written as in the [design of a building](build.md#the-design). `floor` is a hole in the floor. `why` is what keeps it so; without it, it was not its turn yet. `cut=true` means that there are more places than fit into the line.
- `helper_blocks` lists the blocks to stand on that could not be taken away again.
- When nothing was dug or placed although something is left, the reply is an error with the first reason and the blocks that stay for it.

The same call again goes on where the last one has stopped, because it looks at what is there.

## What it digs

The blocks that [make_path](make_path.md#what-it-digs) counts as natural, such as stone, dirt, sand, ore, trees and plants, and nothing outside the area. It cannot tell who has placed them: a hut of dirt goes like the ground.

It fills a hole one block deep, with [what `make_path` places](make_path.md#what-it-places), which it [takes by itself in creative mode](README.md#blocks-in-creative-mode). In a floor of water it does the same. What is below the floor stays hollow. A floor of something else, such as planks or slabs, counts as a floor.

## What it leaves alone

Each of these is listed under `left`, and the others are dug all the same:

| What | Next step |
|---|---|
| What is not natural, because somebody may have built it. A log that [may be a part of a house](mine.md#what-it-refuses) counts as built, too | Take it away with `break_block` or [tear_down](tear_down.md), if nobody needs it |
| The ground below something like that, down to the floor, so that no house hangs in the air, and what something is attached to, such as a torch | The same |
| The ground below something like that which stands right on top of the area | Name a smaller `height`, so that a layer of ground stays under it |
| Water and lava above the floor, holes in the floor that are out of reach below them, lava in the floor, and every block beside water or lava, because it would flow out | Place a block into it with `place_block` |
| Stone and ore that would drop nothing, because no pickaxe that the player carries is good enough, or because the only good one is about to break and worth a repair. Snow is dug with anything | Craft the pickaxe that the reason names, or repair the one |
| What is too high for the blocks that the player carries [to stand on](tear_down.md#how-high-it-gets), with all that is below it, so that nothing is left in the air | Get as many more as the hint says. The reason tells how many it takes in all |
| What is behind something that is no block, from wherever the player can stand: something that does not go away, such as a painting or an armor stand, or a mob that has stayed there | Make a way to another side of it. When it was a mob, call it again later |
| The last steps of the way out of a pit | Dig stairs into the ground beside the area |
| What no open way leads to | Go beside it with `goto` |
| Leaves that are out of reach | Call it again some minutes later when they are still there. They go by themselves when no log is near them |
| What the game has not loaded | Go there with `goto` |

Torches right above the floor stay as well, but do not count as left: nobody has to go around them.

For the safety of the player, [the rules of break_block](break_block.md#what-it-leaves-alone) hold for every block: none that holds them up over something deep, and none that keeps gravel from falling on them. As these depend on where the player stands, it tries up to 3 places. A block with water or lava right below it stays as well. On top of these, it digs neither the block that the player stands on nor any below that one, so that no hole deeper than one step comes to be in front of them.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. It fills the holes in the floor first, so that nothing falls into a cave below, when the player carries a block for each of them, or at least 8. Then it digs what is in sight and reach: the highest first, and of these the nearest. Leaves come last of all, because many of them go by themselves when the logs are gone.
2. When there is none, it goes to where it gets at the most for the time that the way takes.
3. It puts up a torch when it stands on the floor of the area and it is dark there, in the same places as [make_path](make_path.md#light).
4. When nothing more is to be done, it picks up what lies around. Without a block for the holes, it does that before it fills them. In work that takes several calls, it does so as soon as something has lain there for as long as a call takes, because items vanish after 5 minutes.

A hill is dug from the top down, the highest layer that is left together with the 5 below it, which is as much as the player reaches from the floor. A part of a hill that is higher than that is not begun from below, and no block that carries others is dug from where the highest of these is out of reach. When it cannot be walked up, the player digs a way up into it, inside the area, or stands on up to 3 [helper blocks](build.md#helper-blocks). They stand on these for the upper part of a tree, too. What is still out of reach when everything else is done, such as a wall of dirt without a way up, they dig from on top of a higher pillar and come down over it, with the limits that [tear_down](tear_down.md#how-high-it-gets) has. For leaves that go by themselves they stand on no more than 3.

Something that may go away, such as a mob in a hole or in front of a block, is tried again as with [build](build.md#how-it-works). A player in the air [comes down first](goto.md#in-the-air), and one who is pushed into water swims ashore and goes on.

While it works, other calls of `level_ground`, `build` and `tear_down` are answered with `BUSY`.

## When it stops

| `stopped` | When |
|---|---|
| `time_up` | After 2 minutes it begins with no further block, but still digs what would be left in the air above a gap, takes its helper blocks away and picks up what lies there. It answers after 140 seconds at the latest |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). It ends as with `time_up`, and when there is time for it, the player also goes elsewhere for what would be left in the air |
| `inventory_full` | There is no room for what the next block drops. So nothing has to stay behind. In creative mode it needs no room, because blocks drop nothing there |
| `no_blocks` | Holes are left, and the player carries nothing to fill them with |
| `stuck` | Three things in a row went wrong in the same place, such as blocks that the server puts back |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how much is done: `; so far dug=5 placed=0 left=20`.

How much one call digs, about:

| | Blocks |
|---|---|
| Dirt with an iron shovel | 253 |
| Stone with an iron pickaxe | 166 |
| Stone with a stone pickaxe | 130 |
| Dirt by hand | 111 |

## On the screen

`AI: leveling the ground (120/273)`: how many blocks are done, and how many it is in all. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing. Up to four of the blocks that come next are marked, too.

## Limits

- When a call ends early, a part of a hill can be gone while the rest still stands.
- A block right above water in the floor stays until that water is filled. When there are blocks all around it, the player does not see the water, and both stay.
- A tree on the edge is felled as far as it stands inside the area. Leaves outside stay until they decay.
- Of a tree that is higher than the player gets with the blocks that they carry, the upper part stays.
- What lay there before the call is not picked up on purpose, such as what the AI has thrown away. The player still picks it up when they walk over it.
- It does not watch out for mobs.
- When something ends the call at once, its helper blocks stay. The error names them, and the next call of `level_ground` or `tear_down` there takes them away. It no longer knows of them after the player was in another dimension or has left the world.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number.
  - The area is larger than 32 by 32, `height` is not from 1 to 32, or more than 4,000 blocks are left to do.
  - The area reaches above or below the world.
  - The nearest block to dig or to fill is too far away to walk there at once, more than 64 blocks. The hint says how to get closer.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`: the player is in adventure or spectator mode, or rides something.
- `NO_PATH`
  - The player does not stand on a floor, or is still in the air after 3 seconds.
  - The player is in a doorway. `goto` leads out of it.
  - The player was pushed into water, and there is [no shore](goto.md#out-of-water).
- `NOT_LEVELED`
  - Nothing could be dug or placed; the reason says why.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `BUSY`: another call of `level_ground`, `build` or `tear_down` is at work, or another action.
- `PAUSED`, `ATTACKED`, `INTERRUPTED`, `IN_LAVA`, `DEAD`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

### LevelGroundGameTest

On a floor or a rock at y=250. After each area that gets flat, every block on the floor and in it is as expected, and nothing else is changed. The room, the hill and the pit are dug with haste, because how long digging takes is not checked there.

- A slope of 3 by 5 blocks and up to 3 high, with a shovel that breaks on the way: all of it is gone, the player goes on with another shovel, and carries every block of it.
- A hole, a pond of 3 by 3 in the floor, a flower, and a tree whose leaves reach out of the area: the holes are filled, the tree is gone, and the leaves outside stay.
- Leaves too high to reach: they are left with the reason, and the next step is to come back later.
- Holes in the floor beside dirt, with no block to fill them: the player digs the dirt first and fills them with it.
- A room of 7 by 7 by 3 in rock, from a tunnel: exactly these 147 blocks are gone, `above=49`, and no place on its floor is dark.
- A hill 8 high with steep sides, without a block to stand on: the player gets up and digs all of it. The same with a chest on top in the middle: the chest stays with the 8 blocks below it, and the way up goes around them.
- A pole of dirt 12 high, without a block to stand on: nothing of it is dug, although its lower half is in reach. With just the 6 blocks that it takes, all of it goes, and the player carries these again.
- A wall of dirt, 9 long and 11 high, by hand, with just the 5 blocks to stand on that it takes, which needs more than one call: after each, `goto` brings the player away over the ground, no helper block is left, and no part of the wall is up in the air. In the end all of it is gone.
- A wall of planks, a chest on two blocks of dirt, a torch on a wall of dirt, a log without leaves, and iron ore without a pickaxe: all of them stay with what carries them, each with its exact reason.
- A tree that touches a log of a house at an edge, with planks beside that log outside the area: all the logs stay, and the reason names the planks.
- Planks right on top of the area: the ground below them stays, and the next step is a smaller `height`.
- Stone, snow and dirt without any tool: the stone stays and names the pickaxe that it takes, and the others are dug.
- A tree of which only half fits into the inventory, and whose leaves are gone before the next call: that one digs the rest. Logs that are placed there later count as built.
- Holes in the floor below stone, with as many blocks as holes and no room for anything else: the holes are filled first, and then there is room for the stone.
- Water beside the area and in it: what is beside it stays, and it does not flow. The same with lava in the wall of a room.
- Sand with gravel on it, which comes down from above the area: all of it is dug.
- A pit 4 deep, dug from above: exactly the 3 steps of a stairway stay, and `goto` brings the player out.
- With room for two more cobblestones, it stops after two with `stopped=inventory_full`, and nothing lies around. The next call is refused. The same on the way up into a hill.
- In creative mode with a full inventory: a layer of dirt is dug all the same, and nothing comes into the inventory.
- One block of dirt for three holes: `stopped=no_blocks` with the exact next step. Dirt that lay there before the call is not picked up. In creative mode all three are filled with cobblestone, without any block to begin with.
- A villager in a hole: the other hole is filled, and this one is left with the reason.
- `build` while it digs: `ERR BUSY`, and it goes on.
- Pressing B while it digs stops it, the error says how much is done, and the keyboard input is back. The next call does the rest and picks up what the first one has left.
- A room without a way in, an area that is flat already, and one that is too large: the exact replies.

### Not checked in the game

- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=stuck`, a tool that is about to break, and what is not loaded. They are rules of `WorkProgressTest` and `LevelRulesTest`.
- Items that are picked up early so that they do not vanish, because that takes minutes, too. The rule is in `DugItemsTest`.
- That no hole deeper than one step comes to be in front of the player. The rule is in `DigOrderTest`.
- What is behind a painting or a mob. That works the same in [tear_down](tear_down.md#teardowngametest), where it is checked.
- The next step after each reason, see [LevelRulesTest](../unit-tests/building.md#levelrulestest).
