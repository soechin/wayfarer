# tear_down

Takes down blocks that somebody has placed: a house or a part of it, a wall in the wrong place, a bridge, or helper blocks. The AI names the kinds of blocks and where they are. The player walks around by themselves, takes them down from the top, and picks up what drops.

It is the opposite of [build](build.md). For the ground there is [level_ground](level_ground.md), and for a single block [break_block](break_block.md).

## Arguments

| Name | Meaning |
|---|---|
| `blocks` | The blocks to take down, one line for each kind, written as in the [design of a building](build.md#the-design). The lines of [inspect_area](inspect_area.md) can be used as they are |
| `natural` | Optional: `true` to take down also what the world itself makes, such as pillars of `oak_log` |

```
cobblestone at=9..19,64..69,-6..4
oak_planks at=9..19,64..69,-6..4
oak_door at=9..19,64..69,-6..4
open at=12,65,-2
```

- A block goes only where the kind really stands that is named for that place. So one box around the whole house for each kind is enough. Something else there is left alone, and air counts as done.
- Kinds can overlap: what stands in a place goes when any of the lines names it there.
- The id counts, not how the block is turned. The item that places a block names it as well: `torch` is also the `wall_torch`.
- Of a door or a bed it is enough to name one half. It counts as one block.
- `open` takes its places out of the lines before it, so that everything there stays. When it takes one half of a door or a bed, both stay, because they only come off together; the reply lists the other half with the reason.

At most 4,000 blocks may be left to take down in one call, and all boxes together have at most 32,768 places. A box that several lines name counts once, because its places are looked at once. So a house of 20 by 20 by 10 can have a line for each of its kinds, however many it has.

## Reply

```
OK broke=118 left=86 stopped=time_up pos=14,64,-7 hint="call tear_down again with the same arguments"
got
- cobblestone n=104
- oak_door n=1
left
- cobblestone n=84 at=9..19,64,-6..-1;9,65..66,-6..2
- chest at=17,65,3 why="it can have something in it"
- oak_log at=9,65,4 why="the world itself makes blocks of this kind, and natural=true is not set"
drops
- cobblestone n=2 pos=8,64,-3
```

| Key | Meaning |
|---|---|
| `broke` | How many blocks this call has taken down |
| `none_there` | `true` when none of the blocks stands there any more, or never did |
| `left` | How many of them still stand; left out when there are none |
| `stopped` | Why the call ended before it had tried them all, see [below](#when-it-stops) |
| `pos` | Where the player is now |
| `hint` | The next step, when something is left |

- `got` lists what came into the inventory, and `drops` what the blocks dropped and still lies there.
- `left` lists where the others stand. `why` is what keeps them there; without it, it was not their turn yet. `cut=true` means that there are more places than fit into the line. What stays on purpose comes last: what can have something in it, and then what is natural.
- `helper_blocks` lists the blocks to stand on that could not be taken away again.
- When nothing was taken down although something is left, the reply is an error with the first reason and the blocks that stay for it.
- When some of the blocks were a part of the [unfinished building](build.md#the-unfinished-building), a line `unfinished_build` says that it is still remembered, and that `forget=true` of `build` ends that.

The same call again goes on where the last one has stopped, because it looks at what is there.

## What it leaves alone

Each of these is listed under `left`, and the others are taken down all the same:

| What | Next step |
|---|---|
| What can have something in it: everything that holds items, such as chests, furnaces, hoppers, shelves, lecterns and campfires, and the ender chest. A crafting table holds nothing and goes | Take out what is in it and break it with `break_block`, before the call or after it |
| What the world itself makes, [as `make_path` sees it](make_path.md#what-it-digs), such as stone, dirt, sand and logs. So the ground below a house stays. Cobblestone and planks are not natural, and neither are the helper blocks that [build](build.md#helper-blocks) has left at the building that is remembered, whatever they are made of | Set `natural=true`, with lines for only what is to go |
| Water and lava, every block beside them, because they would flow out, and blocks with water in them | Place a block into it with `place_block` |
| Ice on top of another block, because it becomes water when it breaks. Ice over nothing but air goes, and so does all of it in creative mode | Take it up with `break_block` and `enchantment=silk_touch` |
| What carries or holds something that is not named and not natural, such as a torch on a wall. Both stay | Name it as well, if nobody needs it |
| What would drop nothing, because the player carries no tool that is good enough, or only one that is about to break and worth a repair | Craft the tool that the reason names, or repair the one |
| The light in the frame of a nether portal, when only that is named | Name the `obsidian` of the frame: the light goes with it |
| What is behind something that is no block, from wherever the player can stand: something that does not go away, such as a painting on another block or an armor stand, or a mob that has stayed there | Make a way to another side of it. When it was a mob, call it again later |
| What no open way leads to | Go beside it with `goto` |
| What is too high for the blocks that the player carries [to stand on](#how-high-it-gets), such as the top of a wall, with all that is below it, so that nothing is left in the air | Get as many more as the hint says. The reason tells how many it takes in all |
| The last way down or out of a hole, and what the player stands on when there is no floor right below it | Go to the ground beside the lowest of them |
| What the game has not loaded | Go there with `goto` |

For the safety of the player, [the rules of break_block](break_block.md#what-it-leaves-alone) hold for every block, such as the one that nothing falls on them. As these depend on where the player stands, it tries up to 3 places. A block with water or lava right below it stays as well.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. Of the stretch on which the player works, see below, what only holds on to something else comes first, such as torches, carpets and doors. So a house whose door is named is open before anything else of it is done. It opens no door itself.
2. Then it takes what is in sight and reach, the highest first, and of these the nearest. From the ground it begins with nothing that is more than 5 layers below the highest block that is left, and nowhere with a block that carries others from where the highest of these is out of reach.
3. When there is none, the player goes to the nearest place from which they get at more, or stands on a [pillar of helper blocks](#how-high-it-gets) when they are at work sooner on that, such as in front of a high wall whose top is a long way round. Of the places for a pillar they take the one from which they get at the most for the time that it takes. On the way down to its foot they take all that is in reach, so that they need no second one there. What is farther down waits for its turn, such as the storeys below an upper floor on which the pillar stands: over these they get to the rest of the roof.
   - It finishes one stretch before it goes on to the next one, beginning with the one to which the player gets soonest: what hangs together, up to 16 blocks to each side of where it has begun there and from the ground to the top, such as one of two towers or a piece of a long wall. An ordinary house is one stretch. Before the player goes on to the next one, they pick up what they may not get back to: what lies as high as their feet or higher, and before they go down, all that lies higher than the place to which they go, such as on a terrace to which no way leads back up. What lies lower, such as below a long bridge, they leave until they come down there, so that they stay up until all of the bridge is gone. When all that is left is more than 16 blocks away, they pick up everything first.
4. What the player walks on goes last, and from its far end: a bridge or a stairway is taken down in such a way that nothing of it is left where they do not get any more, or only by a long way round: down at one end of a bridge and up again at the other. When every block that is left is a way to another one, the highest goes first, from its far end, because nobody gets up to it once the stairs are gone. When a bridge is longer than the player sees, they first walk to where it ends. During a call they remember what is out of sight by then, such as the land from which they have come.
5. On top of a pillar or a wall, they take away the block under their feet and come down with it, one block at a time, if they get away from where it ends. When one of the pillars that `build` has left for its next call is the way down, such as from a roof, the player walks onto its top for that after everything else is done, instead of taking it away from beside it.
6. When nothing more is to be done, it picks up what lies around. An item frame or a painting comes off up to 5 seconds after the block that it hangs on, and the player waits for that. In work that takes several calls, it does so as soon as something has lain there for as long as a call takes, because items vanish after 5 minutes.

Something that may go away, such as a mob in front of a block, is tried again as with [build](build.md#how-it-works). A player in the air [comes down first](goto.md#in-the-air), and one who is pushed into water swims ashore and goes on.

While it works, other calls of `tear_down`, `build` and `level_ground` are answered with `BUSY`.

## How high it gets

With a way up, such as stairs, there is no limit. Without one, the player stands on a pillar of helper blocks beside the work, takes down what is in reach from there, the highest first, and comes down by taking the pillar away block by block. The player gets back what drops: dirt always, but cobblestone only with a pickaxe.

- From a pillar they reach blocks that begin up to 5 above their feet. A column is only begun when its top is no higher than that. So what stands on the ground and is 6 high takes no pillar, and everything that is higher takes one block more for each layer: 5 for a wall 11 high, 14 for one 20 high.
- The pillar is as high as the blocks that the player carries, but no higher than they get up and down on in half of the time of a call. That is about 40 blocks such as dirt, and 7 of cobblestone for a player without a pickaxe.
- With too few blocks for the top, none of the column is taken down, and the reason says how many it takes: `it takes a pillar of 6 blocks such as dirt, and you carry 4`.
- When the time is up, the player still takes down what would be left in the air above a gap that they have just made, takes the pillar away and comes down before the call answers. The next call stands on a new one.
- When something ends the call at once, such as the player who pauses the AI, the pillar stays with the player on it, and the error names it. The next call of `tear_down` or `level_ground` there goes on from it, and takes it away as if it were its own.

## When it stops

| `stopped` | When |
|---|---|
| `time_up` | After 2 minutes it begins with no further block, but still takes down what would be left in the air above a gap, takes its helper blocks away and picks up what lies there. It answers after 140 seconds at the latest |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). It ends as with `time_up`, and when there is time for it, the player also goes elsewhere for what would be left in the air |
| `inventory_full` | There is no room for what the next block drops. So nothing has to stay behind. Glass drops nothing and needs no room; for a block that drops something else than itself, such as a bookshelf, it wants two free slots. In creative mode it needs no room, because blocks drop nothing there |
| `stuck` | Three things in a row went wrong in the same place, such as blocks that the server puts back |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how much is done: `; so far broke=5 left=20`.

With iron tools, one call takes down about 70 to 150 blocks.

## On the screen

`AI: taking blocks down (120/273)`: how many blocks are gone, and how many it is in all. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing. Up to four of the blocks that come next are marked, too.

## Limits

- When a call ends early, a part of a house can be gone while the rest still stands.
- It cannot tell who has placed a block. What is named goes, also when it belongs to a village.
- With `natural=true` it takes the named kinds in the whole box, also the ground and the trees in it.
- `grass_block` and `dirt` are two kinds here, other than with `build`: only what is named goes.
- Item frames and paintings are no blocks. They come off with what they hang on, and `broke` does not count them.
- Beehives and suspicious sand do not count as something that has something in it.
- Sand and gravel that were held up by a block that goes fall down. They count as gone only when they are named and dug where they lie then.
- What falls outside while the player is shut in, because a closed door is not named, can vanish before they get there.
- What lay there before the call is not picked up on purpose, such as what the AI has thrown away. The player still picks it up when they walk over it.
- The game tells of items at most 96 blocks away, and not farther than the view distance. With Entity Distance below 100 % in the video settings it is less. In work that is longer, one that lies beyond that can stay there without being in `drops`.
- It does not watch out for mobs.
- When something ends the call at once, its helper blocks stay. The error names them, and the next call there takes them away. It no longer knows of them after the player was in another dimension or has left the world; then `tear_down` takes them down when they are named.

## Errors

- `INVALID_ARGUMENT`
  - `blocks` is missing, or a line of it cannot be read; the error names the line.
  - The game knows no block of that name.
  - More than 4,000 blocks are left to take down, or all different boxes together have more than 32,768 places.
  - A place is above or below the world.
  - The nearest block is too far away to walk there at once, more than 64 blocks. The hint says how to get closer.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`: the player is in adventure or spectator mode, or rides something.
- `NO_PATH`
  - The player does not stand on a floor, or is still in the air after 3 seconds.
  - The player is in a doorway. `goto` leads out of it.
  - The player was pushed into water, and there is [no shore](goto.md#out-of-water).
- `NOT_TORN_DOWN`
  - Nothing could be taken down; the reason says why. This also comes when only chests or natural blocks are left.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `BUSY`: another call of `tear_down`, `build` or `level_ground` is at work, or another action.
- `PAUSED`, `ATTACKED`, `INTERRUPTED`, `IN_LAVA`, `DEAD`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

### TearDownGameTest

On a stone floor at y=250. After each scene the whole place is compared: what was to go is gone, and nothing else is changed. The house, the bridge, the pole, the tower, the high wall and the block high up are taken down with haste, because how long digging takes is not checked there.

- A house of 9 by 9 blocks on grass, with a closed door, windows, torches inside and outside, carpets, a bed, a crafting table, a furnace with coal in it and a chest with 5 diamonds in it. The list has one box around all of it for each kind, and the ground: all 298 blocks go, and the furnace, the chest with the diamonds and the grass stay, each with its reason. The player carries everything that has dropped.
- A bridge of 13 blocks between two hills that are too high to come down from, with the player in the middle: all of it goes.
- A pole of 12 blocks with the player on top: they come down with it, and all of it goes. The same with a slab on top, in which their feet are.
- A trench 5 deep and 3 long, filled with blocks: some of them stay as steps, also after a second call, and `goto` brings the player out.
- A lit nether portal: with the light alone, the reply says that it goes with its frame. With the obsidian, all 14 blocks go, and the light with them, also when only one slot of the inventory is free.
- Two blocks with an item frame on the lower one: the player waits until the frame comes off, and has it with the diamond that was in it.
- A wall with a painting and an armor stand in front of it: all of it goes, taken from the free side, and the player has the painting.
- A wall with an item frame on both sides of each block: all 36 blocks go, and the player has all 72 frames.
- A villager in front of blocks at the end of a tunnel: when it stays, they are left with the reason. When it goes away while the player waits, they go.
- Sand on planks, both named: the sand falls and is dug where it lies then, and counts once.
- Cobblestone, snow, a cobweb and planks without any tool: the planks go, and each of the others names the tool that it takes.
- A tower of 12 blocks, from the ground, with 4 blocks to stand on: all of it stays, the reason says that it takes 6, and the next step is to get 2 more. With natural steps beside it, all of the tower goes and the steps stay.
- A wall of dirt, 9 long and 11 high, from the ground, with just the 5 blocks that it takes: all 99 blocks go in one call, the player is back on the ground, and carries them and the 5.
- Two towers 10 high, 22 blocks apart: the first one is gone, and nothing of it lies there, when the second one begins.
- A bridge of 19 blocks, 9 above the ground, with stairs down at both ends, and a lantern on the ground below it: the player stays up there until all of the bridge is gone, and then takes the lantern and picks up what has dropped.
- Planks at both ends of a wall more than 20 blocks long and 10 high, with stairs at one end, and a lantern on the ground at the other: the player takes both planks before they go down.
- A beam with stairs of planks up to it, and at its far end the rest of a wall: the player begins on the ground, where the stairs are nearer, and takes the beam first, so that nothing is left.
- A bridge of 81 blocks, with a view of 3 chunks, so that one sees only one end of it, once with stairs at both ends and once with stairs only where the player begins: all of it goes in one call, and the reply names nothing that is left.
- Two columns 8 high on an upper floor, with 6 blocks to stand on: nothing of that floor goes before the top of both is gone.
- Planks on both sides of a wall of stone that is too high to climb: the player goes around it at most twice to take down and pick up all of them.
- Planks on a height of 3 blocks to which no way leads back up, and another one at its foot: the player picks up all that lies up there before they go down.
- A wall 8 high, with stairs behind it that lead up to it in a wide turn: the player stands on a pillar in front of it instead of going round.
- A tower of 12 blocks, and pressing B while the player stands on 6 helper blocks beside it: the error names them. The next call takes the rest of the tower down, and the player comes down with every block.
- A block 8 above the ground: the player gets it from on top of helper blocks, none of which is left.
- Planks that appear on two blocks, at the far end of a niche, while the player takes others down: they have both at the end.
- A wall of logs with planks on it: the planks go, and the logs stay with the reason. With `natural=true` the logs go, too.
- A basin with water in it: the 4 blocks that hold the water stay, the others go, and nothing flows out.
- Ice on the floor and a roof of ice over nothing but air: the roof goes, and the ice on the floor stays with the reason. In creative mode it goes, too.
- A wall with a torch and a flower that are not named: the block that carries the torch stays with the torch, and the flower goes.
- A wall with a door, with `open` for its lower half and then for its upper one: the wall goes, and the whole door stays with the reason. Without `open`, naming one half takes all of it.
- A ceiling with sand on it, with the player below: the ceiling goes, the sand lies on the floor, and the player is not hurt.
- With room for two more cobblestones: it takes two and all of the glass, stops with `stopped=inventory_full`, and nothing lies around. The next call is refused.
- In creative mode with a full inventory: a wall goes all the same.
- `build` while it works: `ERR BUSY`, and it goes on.
- Pressing B while it works stops it, the error says how much is done, and the keyboard input is back. The next call does the rest, and the player has every block.
- A part of the remembered building: the reply says that it is still remembered, and `forget=true` of `build` ends that.
- The pillar that `build` has left, with the player beside it on top of a rock: they come down over it unhurt. The scenes for that are [those of build](build.md#buildstopsgametest).
- Nothing that is named stands there, and a block that does not exist: the exact replies.

### Not checked in the game

- `stopped=time_up`, because a call takes 2 minutes until then. `WorkProgressTest` and `TearReportTest` check it, and the scene with the pause checks that the same call goes on.
- Items that are picked up early so that they do not vanish, for the same reason. The rule is in `DugItemsTest`.
- What only holds on to something else goes first. The order cannot be seen in the reply.
- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=stuck`, a tool that is about to break, and what is not loaded. They are rules of `WorkProgressTest` and `TearRulesTest`.
- The next step after each reason, see [TearRulesTest](../unit-tests/building.md#tearrulestest).
