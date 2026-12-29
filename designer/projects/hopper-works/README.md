# The hopper works

[繁體中文](README.zh-TW.md)

A works on 45 × 27 blocks for a player in survival that makes hoppers. The player brings raw iron and nothing else: the works grows its own bamboo, which becomes the fuel, the planks and the chests. `python3 designer/designer.py world hopper-works` writes the save after `generate`.

## Use

1. Take the raw iron out of the chest at the counter in the east, or bring some. Five make a hopper.
2. Go up the stairs in the northeast and put it into the chest. From the glass walk one looks down on the bamboo and the machines.
3. The hoppers come to the barrel at the counter by themselves, the first one after about three minutes. What is not raw iron lies in the barrel on the ground below the chest.

The furnace and the hopper behind it hold 64 planks each from the beginning, and the crafter for hoppers one chest, which stays there.

## Limits

- The bamboo sets the pace. Measured in the game: one hopper in a minute and a half, which are 40 in an hour.
- Without iron the bamboo goes on growing until all hoppers up to the furnace are full of planks. After that it still cuts itself, and what no longer finds room disappears after five minutes.
- When the barrel for hoppers is full, the crafters stop until it is emptied.
- When the barrel for the rest is full, the row that sorts stops until it is emptied.
- The works stands still while no player is near, like all machines of the game.

## Machines

One line hands on to the next.

- **Grove**: 128 bamboo plants on mud. An observer sees the third piece of a plant, and all pistons of a double row push the second one away. The hoppers below reach what lies on the mud, because mud is lower than a block.
- **Saws**: two crafters side by side. Nine bamboo become a block, and the block goes straight into the next one and becomes two planks. A crafter fires only when all its open slots hold something, because it would make buttons out of single planks.
- **Furnace**: a sorter lets only raw iron through. The planks pass the furnace first, and the bench gets the rest. A clock lets one iron down in 112 ticks and stands still while the bench has enough, or the furnace would burn the planks for the chests.
- **Bench**: eight planks become a chest, which goes straight into the crafter beside it, and there with five iron a hopper. That needs no lock for each ingredient: one chest always lies in its slot, so iron finds only its own five. No chest comes before all of them are full.

`components/machines.py` explains the machines, which other works can use, too, and `works.py` how they hang together. The texts of the signs come from the [Traditional Chinese edition](README.zh-TW.md). `./gradlew runDesignerTests -Pdesigns=HopperWorks` lets the crafters work with an iron too few, closes the world while they work, lets the bamboo grow 20 times as fast, leaves no room behind any crafter, and counts everything.
