# break_block

Breaks one block that the player can see and reach, and answers when the server has confirmed that it is gone.

It gets the block out of the way; what kind of block it is, who put it there and whether anything drops do not matter to it. For a whole vein of ore or a whole tree there is [mine](mine.md), which never wastes ore, and for many blocks that somebody has placed there is [tear_down](tear_down.md).

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block to break. The block the player stands on is one below `pos` in `get_status`, or at `pos` if it is a partial one such as a slab |

## Reply

```
OK broke=chest pos=12,64,-5
drops
- coal n=64 pos=12,64,-4 others=13,64,-5;12,64,-6
- chest pos=12,64,-5
```

- `broke` is what the block was.
- `you` is the block in which the player's feet are now. It is only there when that has changed, as after breaking the block underfoot.

### Drops

One line per kind of item, with its id (without `minecraft:`):

| Key | Meaning |
|---|---|
| `n` | How many dropped; left out when it is one |
| `pos` | The block in which it lies, or one of them |
| `others` | The other blocks in which some of it lies |
| `why` | `it has burnt in lava or fire`: this much of it is lost. What lies there or was picked up has a line of its own |

- When nothing dropped, the line is `drops none=true`, for example for stone broken by hand.
- Everything that comes with the break is listed: what was in a chest, a torch that was on the block, or sugar cane above it.
- The tool does not pick anything up. Vanilla does when the player stands close enough. What is gone again by the time of the reply has no `pos`, and `why` when it was in lava or fire or fell right into lava when it was last seen, and has not come into the inventory.
- Only items that the client sees are listed. What a block could drop is not looked up.

## How it breaks

### From where the player stands

It does not walk. The block has to be:

- within reach: 4.5 blocks from the eyes in survival mode
- in sight: its middle, or one of six points around the middle

When something is in front, the error names that block and where it is.

### Tool

Chosen from the whole inventory.

- When the block needs a certain tool to drop something, such as an iron pickaxe or better for diamond ore, only such tools count.
- Without one, everything the player carries does.

It takes the first kind there is, and of that kind the fastest, efficiency included:

1. ordinary tools that are faster than the bare hand, enchanted or not
2. diamond and netherite tools that are faster than the bare hand
3. the bare hand, or anything else that does not wear out
4. weapons: whatever loses more than one use with every block, such as swords, maces and tridents; those of diamond and netherite last
5. tools with silk touch, and shears, with which many blocks drop something else
6. diamond, netherite and enchanted tools with 10 uses or fewer left

So a stone pickaxe is used before a faster diamond one, and dirt is dug by hand rather than with a silk touch shovel. Leaves and bamboo are broken by hand rather than with a sword, and a cobweb, which drops nothing by hand, with a sword.

- What would take longer than 30 seconds comes after everything else.
- Of equal items it takes the one already in hand.
- Spears are not used, as they cannot break blocks.

### Taking it in hand

A tool that is not in the hotbar changes places with a hotbar item, as when a player presses a number key over it in the inventory.

- Vanilla picks the slot: the first empty one, otherwise the first with nothing enchanted, both counted from the one in hand.
- The tool stays in hand afterwards.
- For the bare hand, an empty inventory slot does the same when the hotbar has neither an empty slot nor anything that does not wear out, such as planks.

### Hitting

Every tick the player looks at the block and holds the attack key; vanilla does the rest, so the server sees the same as from any player.

- This works with the mouse free, too, and the player's own mouse movements do not disturb it.
- The player stands still meanwhile.

### Checks on the way

Every tick, the block must still be in reach and in sight, and [rules](#what-it-leaves-alone) 1 to 4 must still hold. Otherwise it stops.

### Something in front

It waits, for at most 3 seconds, while:

- a mob is in front of the block
- the player has a [screen with items](README.md#while-a-screen-is-open) open and the tool is outside the hotbar
- the player uses an item, such as a shield

### Confirming

The client takes the block away by itself first, and the server can put it back. So it waits for the server's answer.

A server that is behind puts the block back and breaks it a little later; that counts as broken. So when the block comes back, the tool waits as long as breaking it takes, and a second more, before it says so.

### Waiting for the drops

Once the block is gone, it waits until what dropped lies on the ground, usually 10 to 20 ticks (measured), and at most 2 seconds. What still falls or floats in water then is listed where it is.

- The amounts around the block are compared with those before, so what lay there already does not count.
- It also waits while something still comes off, as scaffolding does block by block, or still falls, as dripstone does before it drops.
- When nothing has appeared after 3 ticks, nothing dropped. In the game, the first item was always there in the same tick as the server's answer (measured).
- When the player pauses the AI meanwhile, or it ends early for another reason, the reply is still `OK`, with what has dropped so far.

### Game paused

While a singleplayer game is paused, it waits.

### Ending

When it ends for any reason, the keyboard input comes back.

## What it leaves alone

Any kind of block is broken, also what a player built and blocks of other mods. The rules only keep the player safe, and name what cannot be done.

The first one that applies is the reason in the reply:

1. **What holds up the player**, also a cobweb that they hang in, unless the fall is safe; see below.
2. **What holds back water or lava**: a block with either above it or beside it, or with water in it. Below it, they do not matter, because neither flows up: so the lid over a pool of lava can be opened. [mine](mine.md), [make_path](make_path.md) and [level_ground](level_ground.md), which choose the blocks themselves, leave those alone, too.
3. **What would come down on the player**: a block that keeps up gravel, sand, an anvil, hanging dripstone or the like above the player's body. A player who is already buried may dig all the same, because that is the only way out.
4. **What nothing the player carries can break**: bedrock and the like; and any block when the hotbar holds nothing but items such as spears, and the rest of the inventory has neither a tool nor an empty slot.
5. **What would take longer than 30 seconds** with the best tool the player carries. Obsidian drops only for a pickaxe of diamond or netherite. Without one, only a golden pickaxe, or one of stone, copper or iron with Efficiency II or more, is fast enough to break it (calculated).

The hint says what to do then:

| Rule | Hint |
|---|---|
| 1 | To get down, [make_path](make_path.md) to the place wanted. To take this block, a place beside it, because the fall depends on where the player stands |
| 2 | Another block |
| 3 | A place that is not below what would fall |
| 4 | Another block for bedrock and the like, otherwise to drop something so that there is an empty slot |
| 5 | A better tool, or a floor to stand on for who is in water or in the air |

### The block underfoot

The player can dig down. They stand still and fall straight down, so it looks at the blocks below the whole body, which can be over up to four blocks. When another block still holds the player, there is no fall. Otherwise the first floor below counts, and these are the reasons to refuse:

| Reason in the reply | When |
|---|---|
| `you would fall 4 blocks or more` | The same limit as for goto: less than 4 blocks do not hurt |
| `you would fall onto lava at 1,2,3` | The floor is something goto does not stand on, such as water, magma or a fence, or farmland, which the fall would destroy |
| `gravel at 1,2,3 would give way under you` | Sand, gravel or the like below falls as well, and could bury the player |

- The reply comes when the player, or what they ride, has landed. That takes less than the 2 seconds it waits for the drops, also with Slow Falling. One who floats, as with Levitation, gets it after these 2 seconds.
- Riding: the mount falls together with the player, so it looks below the mount.
- Onto stairs, the fall counts down to their lower half, which the body can meet at an edge.
- Ice on another block becomes water when it breaks, so it is refused as a fall onto water. Brittle ice does not.
- At an edge, the body can be over something bad that the player would just miss. That is refused as well; `goto` to the block underfoot puts the player in the middle of it.
- Out of a cobweb, another one below catches the player.

### What goes with the block

- Sand, gravel and the like on top of it.
- The same beside it with nothing below them, as in a cave ceiling of gravel.
- What is attached to it or stands on it, such as a torch, a ladder or a carpet.
- Scaffolding that is held up only through it. A bridge of scaffolding with a floor at both ends counts as well, although it would stay.
- What they in turn let come down.

Rules 1 to 3 hold for all of them as well: dirt under gravel with lava beside it stays, and so does a block with a ladder on it that the player stands on. Water below one of them does not matter either, as below a vine that hangs down to a pond.

A block that stays can get another shape, such as a fence or a glass pane that was connected to the block. It then holds the player only with what is left of it, and lets floating gravel beside it fall.

It only looks at what is within 6 blocks of the block, which covers everything above the player. What would start to fall farther away is not seen, such as lava on top of a higher column of gravel.

## Limits

- It breaks blocks even when nothing drops.
  - Stone broken by hand is gone, and so is diamond ore broken with a stone pickaxe.
  - What drops only with shears or silk touch, such as vines and packed ice, is broken with an ordinary tool or by hand even when the player carries the right one.
- `n` can be too low:
  - when the player picks up an older item of the same kind at that moment
  - when the player picks some up while more still comes down, as from tall bamboo
- An item that someone throws there at that moment counts as a drop.
- A painting or an item frame on the block comes down up to 5 seconds later, and is not listed.
- It does not say what else the break does:
  - Silverfish come out of infested stone.
  - Ice becomes water when there is a block below it.
  - Adult piglins within 16 blocks attack the player who breaks something of gold, such as gold ore, or a chest, barrel or shulker box, whether they see it or not.
- It does not know what a player on a ladder, in water or in the air would fall onto; rule 1 is only for who stands on a block or hangs in a cobweb.
- After a fall onto slime, the reply can come while the player still bounces. `you` is then a place in the air.
- Vines and the like that hang farther than 6 blocks below the block come off later than it waits, so `n` is too low.
- When the player pauses the AI right after the last hit, before the server has answered, the block still breaks. The error then tells of that hit.
- Turtle eggs break one at a time. While some are left, the reply is `NOT_BROKEN`, as if the server had put them back.
- A dragon egg jumps to another place when it is hit; the reply says that it is broken.
- The AI cannot ask for a certain tool, such as one with silk touch or fortune. With an ordinary iron pickaxe and a diamond one with fortune, diamond ore is broken with the iron one.

## Errors

- `INVALID_ARGUMENT`: an argument is missing or not a whole number.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while breaking.
- `CANNOT_REACH`
  - The block is too far away.
  - Another block is in front of it.
  - There is no block.
  - One of these comes true while breaking, for example when something pushes the player away.
- `NOT_ALLOWED`
  - One of the rules above.
  - The block is beyond the border of the world, where vanilla lets nobody break one.
  - The player is in adventure or spectator mode.
- `NOT_BROKEN`
  - For 3 seconds something stayed in front of the block, the player had a [screen with items](README.md#while-a-screen-is-open) open and the tool was outside the hotbar, or the player was using an item.
  - It was not broken after 30 seconds.
  - It turned into another block.
  - The server put it back, or did not answer within 5 seconds. When it is the block underfoot, the server also puts the player back on it.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while breaking.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while breaking.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### BreakBlockGameTest

On a platform at y=250, with every reply exactly as expected.

- On the title screen the reply is the `NOT_IN_WORLD` error.

`CANNOT_REACH`:

- Air.
- A block out of reach, and a ladder on the far side of a place whose near side is in reach.
- A block over 2 billion blocks away, without holding up the game.
- A block behind leaves; the error names the leaves.
- Water.

Broken:

- A vine on two walls, with nothing in the middle.
- A chest.
- A block of another mod with the name of stone.
- Dirt with a torch on it.
- Ice, which leaves water.
- Leaves with a vine on them that hangs down to water.
- Dirt above water and above lava: it breaks, neither comes up, and the reply says that the dirt that fell into the lava has burnt.
- Dirt above the head with dripstone on it that points up.
- Stone, by hand.
- Three blocks of gravel that bury the player, who gets out.

Digging down:

- Glass below a pig that the player rides: the reply says where they are after the fall.
- Brittle ice underfoot, which leaves no water.
- Glass underfoot with a floor 3 blocks below, and then that floor with another right below it. Each reply says where the player is, and nothing hurts them.
- A block that the body covers only partly, while the one beside it holds the player: nobody falls.
- Glass underfoot, by a player without gravity: the reply comes although they never land.
- A cobweb in which the player hangs, with another one below, and then that one with a floor below.

Drops:

- Each of these replies says what dropped, or that nothing did. For blocks that do not always drop the same, only the first line is checked.
- A chest with coal and sticks in it: all of it and the chest itself are listed, but not the coal that lay beside it. Something lies at or beside every place named.
- Sugar cane three blocks high: all three.
- Dripstone below glass: it is listed, although it drops only when it has landed.
- Scaffolding with an arm six blocks long: all eight.
- When the player pauses the AI while the log still falls, the reply is `OK` with the log.

`NOT_ALLOWED`:

- Bedrock.
- A log beyond the border of the world. It breaks once the border has moved away.
- The block underfoot:
  - with nothing within 4 blocks below. From the place beside it, as the hint says, it is broken
  - with magma 3 blocks below, or with farmland 2 blocks below
  - with floating gravel right below
  - when it is ice on stone
- A cobweb in which the player hangs, with nothing within 4 blocks below, or with magma 3 blocks below.
- The block beside a ladder on top of which the player stands.
- The scaffolding on the floor, from the end of an arm of scaffolding.
- The block beside a glass pane, when the player stands on both and would not be over the post that is left.
- The block underfoot when a gate has closed on the player, and when they ride a pig.
- Stone with a torch on it, and gravel on the torch, above the head.
- Dirt above the head with gravel or an anvil on it, or dripstone below it. From a place that is not below the anvil, as the hint says, the dirt is broken.
- Dirt beside floating gravel that reaches above the head, also with a fence in between.
- Stone in front of lava, or under gravel in front of lava.
- Leaves with water in them.
- Stone, with an inventory full of spears.
- A log, under mining fatigue.

Waiting and stopping:

- Behind a villager it gives up after 3 seconds and does not hit them.
- While the player holds up a shield, it gives up after 3 seconds and says so.
- Pressing B while breaking stops it: the block stays, and the keyboard input is back.
- A log whose call is cancelled right after the last hit: the reply tells of that hit, and the log is gone.
- When lava comes beside the block while breaking, it stops with the `NOT_ALLOWED` error for that, and the block stays.
- When the block turns into another one, or mining fatigue makes it take over 30 seconds, it stops and says so.
- When the inventory opens in the middle of a log, that is broken all the same, and so is another one while it stays open. When the AI cancels the call then, the player stops hitting.
- While the inventory stays open and the pickaxe for a stone is outside the hotbar, it gives up after 3 seconds and says so.
- When it is closed after a second, the stone is broken with that pickaxe.

Choosing the tool:

- With the mouse in the game and with the mouse free, and while the mouse keeps moving, a log is broken with the axe from another slot, and is gone on the server.
- Deepslate is broken with:
  - an iron pickaxe with efficiency V rather than a golden one, whichever is in hand
  - stone rather than diamond or silk touch
  - iron with fortune rather than netherite
  - diamond rather than an enchanted one that is about to break
- Diamond ore is broken with diamond rather than stone.
- Dirt is broken without the silk touch shovel in hand, and leaves without the shears.
- Leaves are broken without the sword in hand, and a cobweb with it although there are shears.
- No spear is used, and no planks are fetched to spare a pickaxe.
- With a full hotbar, a pickaxe in the inventory changes places with what is in hand, on the server too, but only after the player has closed the inventory.
- With a hotbar full of spears, an empty inventory slot does, and glass is broken by hand.

The server and game modes:

- When the server keeps the block, the reply says so, also when the block is back before the next tick, as with a server that is near.
- In adventure mode it refuses, and in creative mode it breaks stone without a pickaxe.
- When the player dies while breaking, the reply is the exact `DEAD` error.

### Not checked in the game

- A server that breaks the block later. That is a rule of its own in `BreakProgressTest`.
