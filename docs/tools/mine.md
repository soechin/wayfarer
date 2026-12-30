# mine

Mines a whole vein of ore, or fells a whole tree. The AI names one block; the player digs it and all blocks of the same kind that are connected with it, and picks up what drops.

It also gathers what the ground and the rock are made of, such as stone or dirt: for that the AI names only the kind of block, see [below](#ground-and-rock).

[break_block](break_block.md) breaks one block, whatever it is. This tool never wastes ore.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: any block of the vein or log of the tree, at most 64 blocks away, seen from above. [find_blocks](find_blocks.md) tells where they are, also those hidden in the rock |
| `block` | Instead of these three: the id of a kind of ground or rock to gather around the player, such as `stone` |

## Reply

```
OK mined=iron_ore n=5 left=3 stopped=time_up pos=12,40,-5 torches=1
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
| `left` | How many are still there; left out when there are none |
| `stopped` | Why the call ended before it had tried them all, see [below](#when-it-stops); left out when it tried them all |
| `pos` | Where the player is now |
| `torches` | How many torches the player has put up; left out when there were none |

- `got` lists what came into the inventory, whatever it came from, such as cobblestone from the way or saplings from the leaves. When nothing did, the line is `got none=true`.
- `left` lists the blocks that are still there, those with the same reason in one line, with at most 6 positions. `why` is what kept them there; without it, it was not their turn yet.
- `drops` lists what the blocks dropped and still lies there, because the player did not get to it or had no room for it.
- When not a single block was mined, the reply is an error with the reason.

To go on after `stopped=time_up`, the AI calls it again with one of the blocks under `left`. That call takes all that was left, also what is no longer connected. What is gone by then does not belong to it any more: logs that somebody places where a tree stood need [leaves](#what-it-refuses) again.

## Ground and rock

With only `block`, the player gathers up to 64 blocks around the place where the call began:

```
OK mined=stone n=23 stopped=none_near pos=12,64,-5 nearest=30,66,-12 dist=20
got
- cobblestone n=23
```

- **Kinds**: the [natural blocks](make_path.md#what-it-digs) that the ground and the rock are made of, such as stone, deepslate, dirt, sand, gravel, clay and netherrack. Kinds that drop the same count as one: `dirt` takes grass blocks, podzol and mycelium, too. The ones that drop nothing without silk touch, such as packed ice, are refused.
- **Which blocks**: those within 16 blocks of where the call began that are as high as the player's feet or higher. So it digs no pits, and the floor stays whole.
- **What stays**: blocks with water or lava on any side, and blocks beside something that is not natural, such as planks, because they may be a part of a building. The [rules of break_block](break_block.md#what-it-leaves-alone) hold as well.
- **How**: it digs what it sees and reaches, the nearest first, picks up what drops, and walks to the nearest place beside more of it. It only walks: it digs nothing else in front, places no blocks and puts up no torches.
- **`stopped=none_near`**: there are fewer than 64 such blocks. `nearest` is the nearest place farther away that the player can walk to and that is beside more, and `dist` how far it is from the player. To go on, the AI calls `goto` with it, and then this tool again. Without `nearest`, no way was found to any.
- The other values of `stopped` are [the same](#when-it-stops). `left` and `torches` are never there. After 64 blocks, `stopped` is left out.
- When there is not a single block to take, the reply is the error `NOT_MINED` with the nearest place and the call that leads there.

## What belongs together

- **Ores**: coal, iron, copper, gold, redstone, lapis lazuli, diamond and emerald ore, also in deepslate, where one vein can have both; nether quartz ore, nether gold ore and ancient debris.
- **Trees**: logs of one kind, and the stems of huge fungi in the Nether. Stripped logs, wood and mushroom blocks do not count.
- Blocks are connected when they touch at a side, an edge or a corner. Many veins go on like that, and so do the branches of trees. Two trees whose logs touch are one.
- At most 256 blocks are taken for one vein or tree.

## What it refuses

Before the first block:

- **Ore that would drop nothing**, because no pickaxe that the player carries is good enough. The error names the simplest one that is.
- **Ore for which there is only a tool that is about to break and worth a repair**: one of diamond or netherite, or with an enchantment, with 10 uses or fewer left.
- **Logs on which no leaves have grown**, because they may be a part of a house. Leaves that a player has placed do not count. This is wrong for a tree that lies on the ground; `break_block` takes those.
- Anything that is no ore and no log. With only `block`: anything that is no [ground or rock](#ground-and-rock); for cobblestone, the hint names stone.
- When there is no room in the inventory for what it drops, or the player is in water.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. It digs the nearest block that is in sight and reach, with the tool that [break_block](break_block.md#tool) would take. When there is none, it digs a natural block in front of one, such as stone or leaves.
2. It waits for what dropped, and goes to where it lies. An item that lies on leaves or the like up in the tree falls when it digs these.
3. It walks to the nearest place from which it gets at one of the other blocks, right beside it if possible, so that the drops come to the player.
4. When it cannot walk there, it digs a way to ore, 1 wide and 2 high, like `make_path`, but without placing blocks. It begins where the player gets to the ore the soonest: a cave or a tunnel that is there already, when a walk to it saves digging, or else the place above the ore. To a tree it digs no way.

On the way to ore it puts up torches where it is dark, as long as the player carries any, in the same places as [make_path](make_path.md#light), also while the player walks through a cave or an old tunnel. It puts none on ore of the kind that it mines, and none at trees.

A player in the air [comes down first](goto.md#in-the-air), as with `goto`. One who is pushed into water meanwhile swims ashore and goes on.

The player can walk back with [goto](goto.md):

- It never walks further down at once than a jump goes up, which is a block and a quarter. So it does go from stone down onto mud or soul sand 1.125 blocks lower.
- The blocks on which the player has walked are not dug to get at something else.
- Where it has mined ore, or dug what was in front of it, and that was a floor to stand on, it places a block in the hole, the same kind as [make_path](make_path.md#what-it-places) would. So a way from an earlier call that leads over ore stays whole, and so does the floor of a cave. What was below the floor stays hollow.
- It mends a hole as soon as it can from where the player is, and goes back for the others when all is mined, but not while there is ore of the vein right below. It never does so from further down, where that could shut the player in.
- What it digs as a way of its own to ore stays open.
- Only from a field that lies lower than the ground around it there is no way back: it steps up from the farmland, and `goto` [never drops onto farmland](goto.md#blocks).

It goes around doors, open or not, and does not begin in a doorway. It does not go over leaves either, which go when the logs are gone.

### High trees

From the ground the player reaches the first 7 logs of a trunk. For more, they place up to 3 blocks under their own feet, and take them away again afterward.

- They use what `make_path` places ([the same list](make_path.md#what-it-places)), or the logs that they have just got: of these, what they can take away the soonest.
- It places none where vines or other plants grow that one can climb, because a player hangs in them instead of jumping.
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
| `inventory_full` | There is no room for one more of what drops. In creative mode it needs no room, because blocks drop nothing there |
| `no_tool` | The last pickaxe that is good enough has broken |
| `tool_wears_out` | Only a tool is left that is about to break and worth a repair |
| `stuck` | Three things in a row went wrong, such as blocks that the server puts back |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how many blocks are mined: `; mined 3 of 7 iron_ore so far`.

## On the screen

`AI: mining Iron Ore (3/7)`: how many blocks are gone, and how many there were; for ground and rock, the second number is always 64. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing.

## Limits

- What lay there before and is of the same kind is picked up as well, but not when it gathers ground and rock.
- What a player has built of ground and rock alone, such as a wall of sandstone, is gathered like the natural blocks.
- On flat ground it finds nothing to gather, because all of it is lower than the feet. [level_ground](level_ground.md) digs lower.
- When it looks for ground or rock and finds none near, that search can hold up the game for up to 0.3 seconds (measured in natural terrain).
- What other blocks drop that are in the way comes along only by chance.
- Whether a drop falls into lava is looked up straight below the block only.
- Without a block to place, or when the time runs out, a hole stays where it has dug a floor. [make_path](make_path.md) leads out then.
- A hole stays when something is in the way of the block, such as a mob in it, which takes 3 seconds to find out, or when it is out of sight from three places. After three holes in a row with something in the way, it mends no more in that call. So this costs about 9 seconds, or more where others in between can be mended.
- A drop can roll away or fall deep. After 3 tries it is left, and listed under `drops`. The same goes for one to which there is still no way when the last block is mined.
- When the time is over on top of the pillar, or something ends the call there, its blocks stay. The player can walk down from it.
- A vein to which two ways in a row could not be dug is left.
- Adult piglins within 16 blocks attack the player who breaks gold ore, also in the Nether, see [break_block](break_block.md#limits).
- It does not watch out for mobs.
- It does not go anywhere only to light it: where the player does not walk, it stays dark.

## Errors

- `INVALID_ARGUMENT`: an argument is missing or not a whole number, or the block is more than 64 blocks away; or `block` is no id of a block, or is there together with `x`, `y` or `z`.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`
  - The block is no ore and no log, or no leaves grow on it.
  - `block` is no kind of ground or rock that drops something.
  - The player is in adventure or spectator mode, or rides something.
- `NO_ITEM`: no tool is good enough, or the only one is about to break.
- `CANNOT_REACH`: the block is not loaded, or the player is in water.
- `NO_PATH`
  - The block is beyond the border of the world.
  - The player does not stand on a floor, or is still in the air after 3 seconds.
  - The player is in a doorway. `goto` leads out of it.
  - The player was pushed into water, and there is [no shore](goto.md#out-of-water).
- `NOT_MINED`
  - Not a single block could be mined; the reason says why.
    - When only the time was over on the way there, it says how far the nearest one is, and the hint is to call it again for the same block: it goes on from where the player is.
    - When another call would end in the same way, as with lava beside the block or no way to it, the hint is to pick another block.
  - No ground or rock of that kind can be gathered here; the hint is where to go.
  - There is no room in the inventory.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `PAUSED`, `ATTACKED`, `IN_LAVA`, `DEAD`, `BUSY`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

### MineGameTest

On a rock at y=250.

- A vein of four blocks that touch only at edges and corners, one of which shows in a wall while two are in deepslate behind it: all are mined, and the player has what they dropped.
- A vein 6 blocks below the player: afterward `goto` brings them up again.
- A step of a stairway, as an earlier call leaves it, is of coal ore two blocks deep: both are mined, and `goto` still walks up the stairs.
- Coal ore all over the floor of a cave of diorite, 5 by 3 blocks and up to 3 deep: all 18 are mined, and the whole floor is of diorite again, although the player carries cobblestone, too.
- Five blocks of coal ore in the floor of a cave, each with a tiny armor stand in it that keeps other blocks out: all are mined, the holes stay, and it takes at most 35 seconds instead of the whole time of a call.
- Coal ore at the end of a dark tunnel 18 blocks long, with 5 torches: it puts up exactly 2, one of them in the middle of the walk, says so, and no place in the tunnel is without light.
- Coal ore 10 blocks deep, near the end of old stairs that begin on the other side of the rock: the way to it begins there, so that less stone is dug than on a way from above.
- A tree of 9 logs in a crown, with nothing but an axe: all logs are gone, also those of the pillar, the player has them, and stands on the ground. It takes at most 30 seconds, so that nobody places logs and digs them again for nothing.
- A log, and another one that lies in a gap one block high, against the wall at the back: the player has both.
- A log on soul sand 1.125 blocks below the stone that the player stands on: it is felled. One on stone 1.875 blocks below soul sand: the exact error, and the log stays.
- From an open doorway: the exact error, and the ore stays. The same when the player gets into the doorway on the way to the ore.
- When the player is moved into a pool in the middle of a tree of 4 logs, they swim ashore, and all logs are gone at the end. With an edge one block higher than the water: the `NO_PATH` error with the number of logs so far.
- Iron ore with a wooden pickaxe: the exact error, and the ore stays.
- Three blocks of ore, one with lava behind it: two are mined, the third is left with the reason, and the lava does not flow.
- Ore above lava stays.
- 16 logs by hand: the first call ends with `stopped=time_up` and the right numbers, and the second one, for a block under `left`, takes the rest.
- Coal ore deep in the rock, for a player who digs slowly: the first call ends on the way with the exact error, and the second one, for the same block, mines it.
- Logs without leaves in the very places of a tree that it has just felled are refused, and stay.
- With room for two more raw iron, it stops after two blocks. The next call is refused, and the ore stays.
- In creative mode with a full inventory: both blocks of ore are mined.
- With a stone pickaxe that lasts for two blocks and a wooden one, it stops after two.
- With only a diamond pickaxe that is about to break, it refuses.
- A wall of logs with leaves that a player has placed, and a stone, are refused.
- Pressing B while it digs stops it: the ore stays, and the keyboard input is back.

### GatherGameTest

On the same rock, with only `block`.

- A hill of 100 blocks of stone on a floor of stone: exactly 64 are mined, the player has them, and the floor has no hole.
- A block of stone that the player sees only through a window, and that drops into a closed passage: they have it at the end, because two other blocks that they mine later open the passage.
- A heap of 27 blocks of sand: all of it is mined, with `stopped=none_near`; sand that lay there before stays.
- Dirt with grass blocks on top of it: both are taken, and all that dropped is picked up.
- Four blocks of dirt, three of which are beside water, lava or planks: only the free one is mined.
- Gravel in the floor: the exact error, and all of it stays.
- Clay too far away: the exact error with the nearest place. After `goto` to that place, the same call mines it.
- Iron ore, cobblestone, an unknown id, stone without a pickaxe, and `block` together with `x`, `y`, `z` are refused.

### Not checked in the game

- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=stuck` and `stopped=tool_wears_out`. They are rules of `MineProgressTest`.
