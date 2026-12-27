# mine

Mines a whole vein of ore, or fells a whole tree. The AI names one block; the player digs it and all blocks of the same kind that are connected with it, and picks up what drops.

[break_block](break_block.md) breaks one block, whatever it is. This tool takes only ores and logs, and never wastes ore.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: any block of the vein or log of the tree, at most 64 blocks away, seen from above. [find_blocks](find_blocks.md) tells where they are, also those hidden in the rock |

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
- Anything that is no ore and no log.
- When there is no room in the inventory for what it drops, or the player is in water.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. It digs the nearest block that is in sight and reach, with the tool that [break_block](break_block.md#tool) would take. When there is none, it digs a natural block in front of one, such as stone or leaves.
2. It waits for what dropped, and goes to where it lies. An item that lies on leaves or the like up in the tree falls when it digs these.
3. It walks to the nearest place from which it gets at one of the other blocks, right beside it if possible, so that the drops come to the player.
4. When it cannot walk there, it digs a way to ore, like `make_path`, but without placing blocks. To a tree it digs none.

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
| `inventory_full` | There is no room for one more of what drops |
| `no_tool` | The last pickaxe that is good enough has broken |
| `tool_wears_out` | Only a tool is left that is about to break and worth a repair |
| `stuck` | Three things in a row went wrong, such as blocks that the server puts back |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how many blocks are mined: `; mined 3 of 7 iron_ore so far`.

## On the screen

`AI: mining Iron Ore (3/7)`: how many blocks are gone, and how many there were. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing.

## Limits

- What lay there before and is of the same kind is picked up as well.
- What other blocks drop that are in the way comes along only by chance.
- Whether a drop falls into lava is looked up straight below the block only.
- Without a block to place, or when the time runs out, a hole stays where it has dug a floor. [make_path](make_path.md) leads out then.
- A hole stays when something is in the way of the block, such as a mob in it, which takes 3 seconds to find out, or when it is out of sight from three places. After three holes in a row with something in the way, it mends no more in that call. So this costs about 9 seconds, or more where others in between can be mended.
- A drop can roll away or fall deep. After 3 tries it is left, and listed under `drops`.
- When the time is over on top of the pillar, or something ends the call there, its blocks stay. The player can walk down from it.
- A vein to which two ways in a row could not be dug is left.
- Adult piglins within 16 blocks attack the player who breaks gold ore, also in the Nether, see [break_block](break_block.md#limits).
- It does not watch out for mobs.
- It does not go anywhere only to light it: where the player does not walk, it stays dark.

## Errors

- `INVALID_ARGUMENT`: an argument is missing or not a whole number, or the block is more than 64 blocks away.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`
  - The block is no ore and no log, or no leaves grow on it.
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
- A tree of 9 logs in a crown, with nothing but an axe: all logs are gone, also those of the pillar, the player has them, and stands on the ground. It takes at most 30 seconds, so that nobody places logs and digs them again for nothing.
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
- With a stone pickaxe that lasts for two blocks and a wooden one, it stops after two.
- With only a diamond pickaxe that is about to break, it refuses.
- A wall of logs with leaves that a player has placed, and a stone, are refused.
- Pressing B while it digs stops it: the ore stays, and the keyboard input is back.

### Not checked in the game

- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=stuck` and `stopped=tool_wears_out`. They are rules of `MineProgressTest`.
