# The smelting line

[繁體中文](README.zh-TW.md)

A works on 38 × 30 blocks for a player in survival. It takes everything in one chest, sorts and smelts it, and makes stone bricks at the push of a button. `python3 designer/designer.py world smelting-line` writes the save after `generate`.

## Use

1. Go up the stairs in the northwest and put raw iron, sand and cobblestone into the chest, in any order, together with bamboo planks as fuel. The chest at the counter has some of each to begin with.
2. The counter in the east gives out iron ingots and glass. What the works does not know lies in the barrel at the end of the sorter in the southwest, and fuel that no furnace needs yet in the barrel north of it.
3. The button makes 64 stone bricks out of 64 stone in about 12 seconds. They float to the counter, and after half a minute all of them lie in the barrel there. With less stone it makes as many as it can, four at a time.

Three planks smelt 4.5 items, so bring two planks for three items. All 24 furnaces hold 64 planks and as many behind them from the beginning.

## Limits

- One row of hoppers takes in 2.5 items in a second. Measured in the game: 2000 items in any order were done after 15 minutes.
- When fuel runs out, the items wait in the furnaces until new fuel comes. It reaches the bank for stone first, then those for glass and iron.
- Stone comes to the crafter at the same 2.5 in a second. It keeps up to 256 ready, so the first five orders in a row are complete, and later ones are smaller.
- When the barrel for bricks is full, the button makes no more until it is emptied. Glass and iron wait in the hoppers.
- When the barrel for unknown things is full, the sorter stops until it is emptied.
- The works stands still while no player is near, like all machines of the game.

## Machines

- **Sorter**: a hopper below the row keeps 18 of its kind and four pieces of paper with a name. One item more, and a comparator unlocks the hopper below it.
- **Bank**: 8 furnaces side by side. A hopper that goes round in a ring unlocks all of them for 7 ticks in 56, so each takes one of the items that pass above.
- **Fuel**: one conveyor passes the hoppers behind all furnaces. Each bank lies one block below the one before, because hoppers never lift.
- **Order**: the button lets a piece of paper go round in a ring of 36 hoppers. Until it is back, a comparator switches a crafter on and off 16 times. Another one reads from the crafter whether all four slots hold stone, because it would make buttons out of single ones, and a third whether there is room for the bricks.

`machines.py` explains the numbers, and `components/machines.py` those of the machines that other works use, too. `works.py` says where the machines stand. The texts of the signs come from the [Traditional Chinese edition](README.zh-TW.md). `./gradlew runDesignerTests -Pdesigns=SmeltingLine` pours in 2000 mixed items and then 700 raw iron with little fuel left, pushes the button with too little stone, with the barrel full and while the world is closed, and counts everything.
