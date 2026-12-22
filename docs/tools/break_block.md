# break_block

Breaks one block that the player can see and reach, and answers when the server has confirmed that it is gone. It gets the block out of the way; whether anything drops does not matter to it.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Whole numbers: the block to break. The block the player stands on is one below `pos` in `status`, or at `pos` if it is a partial one such as a slab |

## Reply

```
OK broke=oak_log pos=12,64,-5
```

`broke` is what the block was. What it dropped, if anything, lies on the ground; the tool does not pick it up.

## How it breaks

- **From where the player stands**: it does not walk. The block has to be within reach, 4.5 blocks from the eyes in survival mode, and in sight: its middle, or one of six points around the middle. When something is in front, the error names that block and where it is.
- **Tool**: chosen from the whole inventory. When the block needs a certain tool to drop something, such as an iron pickaxe or better for diamond ore, only such tools count; without one, everything the player carries does. It takes the first kind there is, and of that kind the fastest, efficiency included:
  1. ordinary tools that are faster than the bare hand, enchanted or not
  2. diamond and netherite tools that are faster than the bare hand
  3. the bare hand, or anything else that does not wear out
  4. tools with silk touch, and shears, with which many blocks drop something else
  5. diamond, netherite and enchanted tools with 10 uses or fewer left

  So a stone pickaxe is used before a faster diamond one, and dirt is dug by hand rather than with a silk touch shovel. What would take longer than 30 seconds comes after everything else. Of equal items it takes the one already in hand. Spears are not used, as they cannot break blocks.
- **Taking it in hand**: a tool that is not in the hotbar changes places with a hotbar item, as when a player presses a number key over it in the inventory. Vanilla picks the slot: the first empty one, otherwise the first with nothing enchanted, both counted from the one in hand. The tool stays in hand afterwards. For the bare hand, an empty inventory slot does the same when the hotbar has neither an empty slot nor anything that does not wear out, such as planks.
- **Hitting**: every tick the player looks at the block and holds the attack key; vanilla does the rest, so the server sees the same as from any player. This works with the mouse free, too, and the player's own mouse movements do not disturb it. The player stands still meanwhile.
- **Checks on the way**: every tick, the block must still be in reach and in sight, and all the rules below must still hold. Otherwise it stops.
- **Something in front**: while a mob is in front of the block, the player has a screen open or the player uses an item, such as a shield, it waits, for at most 3 seconds.
- **Confirming**: the client takes the block away by itself first, and the server can put it back. The tool answers only when the server has answered. A server that is behind puts the block back and breaks it a little later; that counts as broken.
- **Game paused**: while a singleplayer game is paused, it waits.
- **Ending**: when it ends for any reason, the keyboard input comes back.

## What it leaves alone

The first rule that applies is the reason in the reply:

1. **What a player may have put there**: only blocks that the world itself makes are broken, such as earth, stone, ores, logs, leaves and plants. The table is `NaturalBlocks`. Not on it, although natural: obsidian, ice (it turns into water), budding amethyst, suspicious sand and gravel, plants that grow only in or on water, cocoa, and what players also make to store or build with, such as raw iron blocks, bone blocks and mossy cobblestone. Blocks of other mods are not on it either, whatever their name.
2. **What is below the player**: any block below the player's body, also one it covers only partly.
3. **What holds back water or lava**: a block with either on one of its six sides, or with water in it.
4. **What holds up something a player built**: a block with something on it that would drop or fall without it and is not in the table, such as a torch, a door or an anvil.

   Sand, gravel and the like come down with the block when they are on top of it, or beside it with nothing below them, as in a cave ceiling of gravel; and so does what they in turn let come down. Rules 3 and 4 hold for all of them as well: dirt under sand with a torch on it stays, and so does dirt under gravel with lava beside it.
5. **What would come down on the player**: a block that keeps up gravel, sand, hanging dripstone or the like above the player's body. A player who is already buried may dig all the same, because that is the only way out.
6. **What nothing the player carries can break**: only when the hotbar holds nothing but items such as spears, and the rest of the inventory has neither a tool nor an empty slot.
7. **What would take longer than 30 seconds** with the best tool the player carries.

## Limits

- The reply does not say whether anything dropped. Stone broken by hand is gone, and so is diamond ore broken with a stone pickaxe; what drops only with shears or silk touch, such as vines and packed ice, is broken with an ordinary tool or by hand even when the player carries the right one.
- It does not notice paintings and item frames, which are not blocks: they drop when the block behind them is broken.
- A log that a player built with looks like one that grew, so it is broken.
- A block with silverfish in it is refused by its real name, although it looks like ordinary stone.
- The AI cannot ask for a certain tool, such as one with silk touch or fortune. With an ordinary iron pickaxe and a diamond one with fortune, diamond ore is broken with the iron one.

## Errors

| Code | When |
|---|---|
| `INVALID_ARGUMENT` | An argument is missing or not a whole number |
| `NOT_IN_WORLD` | Outside a world, or the player left the world while breaking |
| `CANNOT_REACH` | The block is too far away, another block is in front of it, or there is no block. The same if that changes while breaking, for example when something pushes the player away |
| `NOT_ALLOWED` | One of the rules above, or the player is in adventure or spectator mode |
| `NOT_BROKEN` | For 3 seconds something stayed in front of the block, the player had a screen open or the player was using an item; it was not broken after 30 seconds; it turned into another block; the server put it back or did not answer within 5 seconds; the player respawned or changed dimension; or the AI cancelled the call (it does not see this reply) |
| `DEAD` | The player is dead, or died while breaking |
| `BUSY` | A goto or break_block is already running |
| `PAUSED` | The player paused the AI, before or while breaking |
| `TIMEOUT` | It did not end in the time it can take, for example because a singleplayer game stayed paused; it is cancelled |

## Tests

- `BreakBlockGameTest`: on a platform at y=250, with every reply exactly as expected. Every id in the table is a block of the game. Air, a block out of reach and one behind leaves give `CANNOT_REACH`, the last with the name of the leaves; so does water, while a vine on two walls, with nothing in the middle, is broken. A chest, a block of another mod with the name of stone, stone with a torch, an anvil or sand with a torch on it, the block underfoot, also when only partly, dirt above the head with gravel on it or dripstone below it, dirt beside floating gravel that reaches above the head, stone in front of lava or under gravel in front of lava, and leaves with water in them give `NOT_ALLOWED`; so do stone with an inventory full of spears and a log under mining fatigue. Stone is broken by hand. A player buried in three blocks of gravel gets out. Behind a villager it gives up after 3 seconds and does not hit them. Pressing B while breaking stops it: the block stays, and the keyboard input is back. The same block is then broken after all, although the inventory is open for a second in between. While the player holds up a shield, it gives up after 3 seconds and says so. With the mouse in the game and with the mouse free, and while the mouse keeps moving, a log is broken with the axe from another slot, and is gone on the server. Deepslate is broken with an iron pickaxe with efficiency V rather than a golden one, whichever is in hand; with stone rather than diamond or silk touch; with iron with fortune rather than netherite; and with diamond rather than an enchanted one that is about to break. Diamond ore is broken with diamond rather than stone. Dirt is broken without the silk touch shovel in hand, leaves without the shears, with no spear, and without fetching planks to spare a pickaxe. With a full hotbar, a pickaxe in the inventory changes places with what is in hand, on the server too, but only after the player has closed the inventory. With a hotbar full of spears, an empty inventory slot does, and dirt is broken by hand. When the server keeps the block, the reply says so. In adventure mode it refuses, and in creative mode it breaks stone without a pickaxe. When the player dies while breaking, the reply is the exact `DEAD` error.
- Not checked in the game: a server that breaks the block later. That is a rule of its own in `BreakProgressTest`.
