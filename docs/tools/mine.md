# mine

Mines a vein of ore, or fells a tree. The AI names one block and how many it wants; the player digs that block and those of the same kind that are connected with it, and picks up what drops.

It also gets what the ground and the rock are made of, such as stone or dirt: for that the AI names the kind of block instead, and the player digs a tunnel, see [below](#ground-and-rock).

[break_block](break_block.md) breaks one block, whatever it is. This tool never wastes ore.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: any block of the vein or log of the tree, at most 64 blocks away, seen from above. [find_blocks](find_blocks.md) tells where they are, also those hidden in the rock |
| `block` | Instead of these three: the id of a kind of ground or rock to dig for, such as `stone` |
| `count` | Always: how many blocks the AI wants, 1 to 64 |
| `tool`, `enchantment` | Which tool to use, such as `diamond_pickaxe` and `fortune`; both can be left out, see [below](#the-tool) |

### How many it takes

- **With the right tool, `count` is rounded up to a whole**: the whole vein, however far away it is, the whole tree, or whole rows of a tunnel, and all of the stairs down to it. So no half tree is left, and a tunnel stays even.
- **Without it, exactly `count`**, whatever it is: logs without an axe, or dirt, sand and gravel without a shovel. Of a tree it takes the lowest logs first then, so that what is left still has its leaves, and is a tree for the next call as well.
- The right tool is one that is made for the block, of any material. It is looked up before each block, so when the only axe breaks, the rest counts as without one. In creative mode everything counts as with the right tool.
- Ore and rock that would drop nothing are [refused](#what-it-refuses) in any case.

### The tool

Left out, the player takes what [break_block](break_block.md#tool) would take. With `tool`, `enchantment` or both, they use [only a tool that fits](break_block.md#a-tool-that-the-ai-chooses):

- **It holds for the blocks that count**: the vein, the logs, or the blocks of the kind, on the stairs down to the tunnel as well.
- **What is in the way may be dug with any tool**, in the same order as ever: an ordinary one before one of diamond or netherite, and one with silk touch last. Of those that are spared alike, the chosen one goes first when it is plain, and last when it has enchantments. So a stone pickaxe that the AI has chosen digs the stone as well and spares an iron one, and a pickaxe with Fortune is not worn out on stone. The cost is that the stone pickaxe is slower.
- **It is checked before the first block, and again before each one.** When the last tool that fits is gone, it ends with `stopped=no_tool`, although the player carries another one. One that is [about to break and worth a repair](#what-it-refuses) is kept here as well, unlike with `break_block`.
- With silk touch the blocks themselves are what drops, such as `stone` instead of cobblestone, and there has to be room for them.

## Reply

```
OK mined=iron_ore n=5 left=3 stopped=time_up pos=12,40,-5 torches=1 hint="call mine again with the x, y and z of one of the blocks under left"
got
- raw_iron n=5
- cobblestone n=4
left
- iron_ore pos=14,41,-6 why="there is lava in or beside it, which would flow out"
- iron_ore n=2 pos=15,42,-6 others=15,43,-6
drops
- raw_iron pos=13,38,-6
```

| Key | Meaning |
|---|---|
| `mined` | What it is; ore in deepslate is called the same as in stone |
| `n` | How many blocks of it are mined |
| `left` | How many of the vein or the tree are still there; left out when there are none |
| `stopped` | Why the call ended before it had tried them all, or why there are fewer than `count`, see [below](#when-it-stops); otherwise left out |
| `pos` | Where the player is now |
| `torches` | How many torches the player has put up; left out when there were none |
| `slow` | Only when the player digs [without the right tool](#how-many-it-takes), or would have to go on without it because theirs has broken: the simplest one that is made for the block, and what it costs to have none |
| `hint` | After `stopped`: the next step |

- `got` lists what came into the inventory, whatever it came from, such as cobblestone from the way or saplings from the leaves. When nothing did, the line is `got none=true`.
- `left` lists the blocks that are still there, those with the same reason in one line, with at most 6 positions. `why` is what kept them there; without it, it was not their turn yet, or there were enough.
- `drops` lists what the blocks dropped and still lies there, because the player did not get to it or had no room for it.
- When not a single block was mined, the reply is an error with the reason.

To go on after `stopped=time_up`, the AI calls it again with one of the blocks under `left`. That call takes all that was left, also what is no longer connected. What is gone by then does not belong to it any more: logs that somebody places where a tree stood need [leaves](#what-it-refuses) again.

## Ground and rock

With `block`, the player digs a tunnel, 3 blocks wide and 3 high, row after row in one direction:

```
OK mined=stone n=23 stopped=none_near pos=12,64,-5 torches=1 nearest=30,66,-12 dist=20 hint="call goto to nearest=, then call mine again with the same block"
got
- cobblestone n=23
```

- **Kinds**: the [natural blocks](make_path.md#what-it-digs) that the ground and the rock are made of, such as stone, deepslate, dirt, sand, gravel, clay and netherrack. Kinds that drop the same count as one: `dirt` takes grass blocks, podzol and mycelium, too. Packed ice, blue ice, brittle ice and sculk drop nothing without silk touch: they take `enchantment=silk_touch`, and are refused without it. What never drops anything, such as powder snow, is refused in any case.
- **Where it begins**: at the end of the tunnel that the last call for that kind has dug, when a way of at most 64 blocks leads there. Otherwise where a whole row is of the kind, right in front of a place within 16 blocks, as at a hillside or in a cave, or at the foot of up to 16 stairs that lead straight down from there, whichever the player gets to sooner. Where no whole row is, as in a thin layer, it begins with the one that brings the most.
- **Which way it goes**: straight on, always at the same height, as long as more than half of what is to dig in the next row is of the kind. Where it ends, the next one begins in the same way, mostly in a wall of the first, so that it all stays one mine.
- **What else is in a row**: other natural blocks are dug as well and picked up, but do not count. Blocks of the kind on the stairs do count.
- **What stays**: the floor. A row is dug as a whole or not at all, so the tunnel ends in front of one with a block in it that has to stay: one with water or lava on any side, one beside something that is not natural, such as planks, because that may be a part of a building, one that would drop nothing with what the player carries, and those that the [rules of break_block](break_block.md#what-it-leaves-alone) keep. It ends in front of a gap in the floor, too, and where it would take away the floor of a cave or of an earlier tunnel above it: then it begins one block deeper, below that floor.
- **How**: it digs only what is right beside the player, so that the drops come to them, and picks up the rest before the next row. It places no blocks, but puts up torches where it is dark, as on [the way to ore](#how-it-works).
- **The stairs** are [a path](make_path.md) 1 wide and 2 high, and stay open: `goto` leads out again.
- **`stopped=none_near`**: no such place is left within 16 blocks. `nearest` is the nearest place farther away that the player can walk to and that is beside more, or one stair above it, and `dist` how far it is from the player. To go on, the AI calls `goto` with it, and then this tool again. Without `nearest`, none was found, and the `hint` leads to [find_blocks](find_blocks.md).
- The other values of `stopped` are [the same](#when-it-stops). `left` is never there.
- When there is not a single block to take, the reply is the error `NOT_MINED` with the nearest place and the call that leads there.

The mod remembers the end of a tunnel for each kind until the player leaves the world or the dimension. After that, the next call begins where it finds the best place, which is the old tunnel when the player is in it.

## What belongs together

- **Ores**: coal, iron, copper, gold, redstone, lapis lazuli, diamond and emerald ore, also in deepslate, where one vein can have both; nether quartz ore, nether gold ore and ancient debris.
- **Trees**: logs of one kind, and the stems of huge fungi in the Nether. Stripped logs, wood and mushroom blocks do not count.
- Blocks are connected when they touch at a side, an edge or a corner. Many veins go on like that, and so do the branches of trees. Two trees whose logs touch are one.
- At most 256 blocks are taken for one vein or tree.

## What it refuses

Before the first block:

- **Ore that would drop nothing**, because no pickaxe that the player carries is good enough. The error names the simplest one that is.
- **Ore for which there is only a tool that is about to break and worth a repair**: one of diamond or netherite, or with an enchantment, with 10 uses or fewer left.
- **A tool that the AI has chosen** and that the player does not carry, or with which the block would drop nothing. The error lists the tools that they carry.
- **Logs that may be a part of a house**. These are logs of a tree: leaves have grown on one of all that are connected, and nothing that may be built touches any of them at a side.
  - Leaves that a player has placed do not count. A tree that lies on the ground has none and is refused, too; `break_block` takes those.
  - What may be built is anything that one bumps into and that is not [natural](make_path.md#what-it-digs), such as planks, glass or a door. What grows on trees, such as bee nests and cocoa, is no sign of a house, and a torch is none either.
  - Where a tree and a house hang together, nothing tells where one ends and the other begins, so all of it stays. This is wrong for a tree that touches a fence. The error names the block and where it is.
  - A wall of nothing but the same logs is felled together with a tree that it touches.
- Anything that is no ore and no log. With `block`: anything that is no [ground or rock](#ground-and-rock); for cobblestone, the hint names stone.
- When there is no room in the inventory for what it drops, or the player is in water.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. It digs the nearest block that is in sight and reach, with the tool that [break_block](break_block.md#tool) would take, or [the one that the AI has chosen](#the-tool). When there is none, it digs a natural block in front of one, such as stone or leaves.
2. It waits for what dropped, and goes to where it lies. An item that lies on leaves or the like up in the tree falls when it digs these.
3. It walks to the nearest place from which it gets at one of the other blocks, right beside it if possible, so that the drops come to the player.
4. When it cannot walk there, it digs a way to ore, 1 wide and 2 high, like `make_path`, but without placing blocks. It begins where the player gets to the ore the soonest: a cave or a tunnel that is there already, when a walk to it saves digging, or else the place above the ore. To a tree it digs no way.
   - The way leads toward the place of the ore itself and ends as soon as the player sees and reaches it.
   - When the place of the ore cannot be got into, such as with lava two blocks above it, with planks on top of it or with no floor below it, a way to a place from which the ore is in reach will do. What a way must not dig stays as it is.
   - It does the same to get at what has dropped.
   - Ore to which it finds no way at all is still mined when the player gets at it from where they are for another block.

On the way to ore it puts up torches where it is dark, as long as the player carries any, in the same places as [make_path](make_path.md#light), also while the player walks through a cave or an old tunnel. It puts none on ore of the kind that it mines, and none at trees.

A player in the air [comes down first](goto.md#in-the-air), as with `goto`. One who is pushed into water meanwhile swims ashore and goes on.

The player can walk back with [goto](goto.md):

- It never walks further down at once than a jump goes up, which is a block and a quarter. So it does go from stone down onto mud or soul sand 1.125 blocks lower.
- The blocks on which the player has walked are not dug to get at something else.
- Where it has mined ore, or dug what was in front of it, and that was a floor to stand on, it places a block in the hole, the same kind as [make_path](make_path.md#what-it-places) would. So a way from an earlier call that leads over ore stays whole, and so does the floor of a cave. What was below the floor stays hollow.
- It mends a hole as soon as it can from where the player is, and goes back for the others when all is mined, but not while there is ore of the vein right below. It never does so from further down, where that could shut the player in.
- What it digs as a way of its own to ore stays open.
- Only from a field that lies lower than the ground around it there is no way back: it steps up from the farmland, and `goto` [never drops onto farmland](goto.md#blocks).

Over magma blocks the player sneaks, and with 3 hearts or less takes no step down from one, as with [goto](goto.md#magma-blocks). One in the way is dug like any other natural block.

It goes around doors, open or not, and does not begin in a doorway. It does not go over leaves either, which go when the logs are gone.

### High trees

From the ground the player reaches the first 7 logs of a trunk. For more, they place up to 3 blocks under their own feet, and take them away again afterward.

- They use what `make_path` places ([the same list](make_path.md#what-it-places)), such as dirt or cobblestone: of what they carry, that which they can take away the soonest. They pick it up again.
- They never stand on the logs of the tree. Without enough other blocks they take the logs that they reach, and the rest is listed under `left`, where `why` says that they carry too few blocks to stand on. With 3 blocks such as dirt in the inventory, the next call for one of these logs takes them, also when the leaves are gone by then, unless there was another vein or tree in between. The player does not get the dirt by themselves.
- It places none where vines or other plants grow that one can climb, because a player hangs in them instead of jumping.
- Before they take the pillar away, they wait until what has dropped above them has come to rest, and get down from the leaves what they reach from up there. They place no more blocks for a drop: one that they do not reach stays, and is listed under `drops`.
- The pillar is not higher, because a fall of 3 blocks does not hurt. So of a tree with more than 10 logs above each other, such as a large jungle tree or spruce, the rest is left.

## What it leaves alone

Each block that has to stay is listed under `left`, and the others are mined all the same:

- What `break_block` [refuses](break_block.md#what-it-leaves-alone) to keep the player safe: a block that holds back water or lava, one without which the player would fall too deep, or that keeps gravel from falling on them. As the last two depend on where the player stands, it tries up to 3 places. Unlike `break_block`, it also leaves a block with water or lava right below it.
- Ore from which the drop would fall into lava.
- The block that the player stands on; it digs that from beside it.

What is in the way is dug only when it is [natural](make_path.md#what-it-digs), nothing that a player may have put there comes off with it, such as a torch, and it is no other ore for which the pickaxe is not good enough.

## When it stops

| `stopped` | When |
|---|---|
| `time_up` | After 42 seconds it begins with no further block, but still gets down from its pillar and picks up what lies there. It answers after 55 seconds at the latest, because Claude Code waits 60 for a tool when nobody has told it otherwise |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). It ends as with `time_up` |
| `no_more` | There are fewer than `count`, and nothing more of the vein or the tree can be mined |
| `none_near` | There are fewer than `count`, and [no place to dig more](#ground-and-rock) is near |
| `inventory_full` | There is no room for one more of what drops. In creative mode it needs no room, because blocks drop nothing there |
| `no_tool` | The last pickaxe that is good enough has broken, or the last tool of those that the AI has chosen |
| `tool_wears_out` | Only a tool is left that is about to break and worth a repair |
| `stuck` | Three things in a row went wrong, such as blocks that the server puts back |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how many blocks are mined: `; mined 3 of 7 iron_ore so far`.

## On the screen

`AI: mining Iron Ore (3/7)`: how many blocks are gone, and how many the vein or the tree has. For ground and rock, and without the right tool, the second number is `count`, so that with the right tool the first one can get higher for ground and rock. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing.

## Limits

- What lay there before and is of the same kind is picked up as well, but not when it digs for ground and rock.
- What a player has built of ground and rock alone, such as a wall of sandstone, is dug like the natural blocks.
- A tunnel has no roof of its own: on flat ground its first row reaches up to the surface, so that it is a trench there, open to the sky. Below a layer of something else, such as stone below dirt, that layer is its roof.
- Sand and gravel above a tunnel fall into it, and are dug again.
- What drops in a row at the side of a cliff can fall out of it.
- When it looks for ground or rock and finds none near, that search can hold up the game for up to half a second.
- What other blocks drop that are in the way comes along only by chance.
- Whether a drop falls into lava is looked up straight below the block only.
- Without a block to place, or when the time runs out, a hole stays where it has dug a floor. [make_path](make_path.md) leads out then.
- A hole stays when something is in the way of the block, such as a mob in it, which takes 3 seconds to find out, or when it is out of sight from three places. After three holes in a row with something in the way, it mends no more in that call. So this costs about 9 seconds, or more where others in between can be mended.
- A drop can roll away or fall deep. After 3 tries it is left, and listed under `drops`. The same goes for one to which there is still no way when the last block is mined.
- When the time is over on top of the pillar, or something ends the call there, its blocks stay. The player can walk down from it. That is most likely with cobblestone but no pickaxe, because each block takes 10 seconds then, and drops nothing.
- A vein to which two ways in a row could not be dug is left.
- When only a place near the ore can be got to, whether the ore can be seen from there shows only once the player is there. Where something like planks hides it, the way was dug for nothing. After three such places the ore is left.
- Adult piglins within 16 blocks attack the player who breaks gold ore, also in the Nether, see [break_block](break_block.md#limits).
- It does not watch out for mobs.
- It does not go anywhere only to light it: where the player does not walk, it stays dark.

## Errors

- `INVALID_ARGUMENT`: an argument is missing or not a whole number, `count` is not from 1 to 64, or the block is more than 64 blocks away; or `block` is no id of a block, or is there together with `x`, `y` or `z`; or `tool` is no id of an item or nothing to break blocks with.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`
  - The block is no ore and no log, or a log that may be a part of a house.
  - `block` is no kind of ground or rock that drops something.
  - The player is in adventure or spectator mode, or rides something.
- `NO_ITEM`: no tool is good enough, or the only one is about to break, or the player does not carry the one that the AI has chosen.
- `CANNOT_REACH`: the block is not loaded, or the player is in water.
- `NO_PATH`
  - The block is beyond the border of the world.
  - The player does not stand on a floor, or is still in the air after 3 seconds.
  - The player is in a doorway. `goto` leads out of it.
  - The player was pushed into water, and there is [no shore](goto.md#out-of-water).
- `NOT_MINED`
  - Not a single block could be mined; the reason says why.
    - When only blocks to stand on were missing, the hint is to get 3 and to call it again.
    - When only the time was over on the way there, it says how far the nearest one is, and the hint is to call it again for the same block: it goes on from where the player is.
    - When it has found no way to the block, the hint is to go to a place beside it with [goto](goto.md), for ore with [make_path](make_path.md) when `goto` finds none, and to call it again there. `goto` opens doors and looks for longer ways, and `make_path` can place blocks. So the player gets out of a closed house to a tree.
    - When another call would end in the same way, as with lava beside the block or a log too high above the ground, the hint is to pick another block.
  - No ground or rock of that kind can be dug near here; the hint is where to go.
  - There is no room in the inventory.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `PAUSED`, `ATTACKED`, `INTERRUPTED`, `IN_LAVA`, `DEAD`, `BUSY`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

### MineGameTest

On a rock at y=250. Where nothing else is said, `count` is 1, so that all the other blocks are there because it was rounded up.

- A vein of four blocks that touch only at edges and corners, one of which shows in a wall while two are in deepslate behind it: all are mined, and the player has what they dropped.
- A vein 6 blocks below the player: afterward `goto` brings them up again.
- A step of a stairway, as an earlier call leaves it, is of coal ore two blocks deep: both are mined, and `goto` still walks up the stairs.
- Coal ore all over the floor of a cave of diorite, 5 by 3 blocks and up to 3 deep: all 18 are mined, and the whole floor is of diorite again, although the player carries cobblestone, too.
- Five blocks of coal ore in the floor of a cave, each with a tiny armor stand in it that keeps other blocks out: all are mined, the holes stay, and it takes at most 35 seconds instead of the whole time of a call.
- Coal ore at the end of a dark tunnel 18 blocks long, with 5 torches: it puts up exactly 2, one of them in the middle of the walk, says so, and no place in the tunnel is without light.
- Coal ore 10 blocks deep, near the end of old stairs that begin on the other side of the rock: the way to it begins there, so that less stone is dug than on a way from above.
- A tree of 9 logs in a crown, with an axe and 3 blocks of dirt: all logs are gone, the player has them and all of the dirt, has stood on dirt and never on a log, and is on the ground. It takes at most 30 seconds, so that nobody places blocks and digs them again for nothing.
- A tree of 9 logs, the last of which drops onto the leaves beside the trunk, where the player gets at it only from the top of the pillar: they have all 9 logs and all of the dirt.
- The first tree with nothing but an axe: 7 logs are gone, the upper two are left with the exact reason, and no log was placed at any time. With dirt, the next call takes these two.
- 2 of 4 logs by hand: exactly the lower two are gone, the others are listed under `left`, and `slow` names the axe.
- One log of a tree with an axe that lasts for one: the other three are left, and `slow` names the axe.
- A log, and another one that lies in a gap one block high, against the wall at the back: the player has both.
- A log on soul sand 1.125 blocks below the stone that the player stands on: it is felled. One on stone 1.875 blocks below soul sand: the exact error, which does not ask for blocks to stand on, because they do not help there, but to go there with `goto`, and the log stays.
- From inside a closed house of planks, for a tree and for ore outside: the exact hint to go to a place beside them first. With `goto` the player gets to the tree, and the next call fells it.
- A log 10 blocks above the ground, with an axe and 3 blocks of dirt: the exact error, and the hint to pick another block.
- From an open doorway: the exact error, and the ore stays. The same when the player gets into the doorway on the way to the ore.
- When the player is moved into a pool in the middle of a tree of 4 logs, they swim ashore, and all logs are gone at the end. With an edge one block higher than the water: the `NO_PATH` error with the number of logs so far.
- Iron ore with a wooden pickaxe: the exact error, and the ore stays.
- Three blocks of ore, one with lava behind it: two are mined, the third is left with the reason, and the lava does not flow.
- Ore above lava stays.
- Ore deep in rock with lava two blocks above it: it is mined from the side, the player has what it dropped, and the lava does not flow.
- 16 logs by hand: the first call ends with `stopped=time_up` and the right numbers, and the second one, for a block under `left`, takes the rest.
- Coal ore deep in the rock, for a player who digs slowly: the first call ends on the way with the exact error, and the second one, for the same block, mines it.
- Logs without leaves in the very places of a tree that it has just felled are refused, and stay.
- With room for two more raw iron, it stops after two blocks. The next call is refused, and the ore stays.
- In creative mode with a full inventory: both blocks of ore are mined.
- 3 blocks of ore with a stone pickaxe that lasts for two and a wooden one: it stops after two, without `slow`, because the wooden one gets nothing out of the third.
- With only a diamond pickaxe that is about to break, it refuses.
- A wall of logs with leaves that a player has placed, and a stone, are refused.
- A cabin of logs with a floor of planks, and a tree that touches one of its corners at an edge: a log of either is refused, and all of them stay.
- Pressing B while it digs stops it: the ore stays, and the keyboard input is back.

### GatherGameTest

On the same rock, with `block`.

- 20 blocks of stone in a hill: exactly the 27 of three rows are gone, 3 wide and 3 high. The next call, for one block and from another place at the hill, goes on with the fourth row, and nothing beside the tunnel is gone.
- Stone below flat ground: the first call, for one block, digs the three stairs, and the second one a row at their foot. `goto` then leads up again.
- 18 blocks of stone from a dark chamber: two rows, one torch, and the reply says so.
- Stone below a cave with walls of planks: three stairs lead through its floor, the rest of the floor stays, and `goto` leads to the other end of the cave.
- Dirt without a shovel: 4 blocks are exactly 4, and the 5 of the next call finish the row that was begun. Both replies name the shovel under `slow`.
- A heap of 27 blocks of sand: all of it is mined, with `stopped=none_near`; sand that lay there before stays.
- The first of two blocks of dirt is moved 8 blocks away as soon as it drops: the player fetches it.
- Dirt with grass blocks on top of it, wider than one tunnel: all of both is taken, and all that dropped is picked up.
- Four blocks of dirt, three of which are beside water, lava or planks: only the free one is mined.
- Two layers of gravel in the floor of stone: at least 40 of 50 are mined, no stone is gone, and `goto` leads out.
- Clay too far away: the exact error with the nearest place. After `goto` to that place, the same call mines it.
- Iron ore, cobblestone, an unknown id, stone without a pickaxe, `block` together with `x`, `y`, `z`, a call without `count`, and one for 65 are refused.

### ChosenToolGameTest

On the same rock, with `tool` or `enchantment`. What it checks for `break_block` is on [its page](break_block.md#chosentoolgametest).

- Two blocks of iron ore behind stone, with a plain pickaxe and one with silk touch, which is chosen: the player gets the ore itself, and the pickaxe with silk touch has lost exactly two uses, so that the stone was dug with the other one.
- Iron ore behind stone, with an iron pickaxe and a stone one, which is chosen: the iron one has lost no use.
- A vein of three with a chosen stone pickaxe that lasts for two: it stops after two with `stopped=no_tool`, although the player carries an iron pickaxe, too.
- A chosen diamond pickaxe that is about to break: refused with the exact error, also with an iron pickaxe in the inventory. One with two uses more digs two blocks of the stairs down and then stops with `stopped=tool_wears_out`.
- An iron axe for diamond ore: refused with the exact error and the tools that are carried.
- Stone with silk touch: the player gets as many blocks of stone as are gone, from the stairs and from the tunnel.
- With room for four blocks of stone and none for cobblestone, it stops after four.
- Packed ice: refused without silk touch, and with it a row of nine is mined.

### Not checked in the game

- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=stuck`. It is a rule of `MineProgressTest`.
