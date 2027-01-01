# get_surroundings

What is around the player, in a few short lines.

## Reply

```
OK pos=12,251,-5 under=stone biome=plains time=day weather=clear
mobs r=16
- husk pos=8,251,-5 dir=w dist=4
animals r=64
- pig n=3 pos=15,251,-5 dir=e dist=3 others=16,251,-7;12,251,1
- sheep pos=55,248,-17 dir=e dist=45
drops r=16
- iron_boots pos=10,251,-5 dir=w dist=2
- torch n=23 pos=12,251,0 dir=s dist=5 others=12,251,1
blocks r=16
- oak_log n=5 pos=12,251,-11 dir=n dist=6 others=12,252,-11;12,253,-11;12,254,-11;12,255,-11
- crafting_table pos=12,251,11 dir=s dist=16
```

## First line

| Key | Meaning | Where it comes from |
|---|---|---|
| `pos` | Block position `x,y,z` of the player's feet, as in `get_status` | The player's position, rounded down |
| `under` | Block id (without `minecraft:`) of the block that holds the player up | Vanilla `Entity.getOnPos()` |
| `biome` | Id (without `minecraft:`) of the biome at the player's feet, e.g. `cherry_grove` or `warped_forest`, which says what grows and which mobs to expect. Another one can be a few blocks away, or in a cave below. Left out while the world there is still loading | Vanilla `getBiome()`, as on the debug screen |
| `time` | `day`, `dusk`, `night` or `dawn`; see below. Only in the overworld; left out elsewhere | The overworld clock as the client sees it |
| `weather` | `clear`, `rain` or `thunder`. Only in the overworld; left out elsewhere | Vanilla `isThundering()` and `isRaining()` as the client sees them |

Which block `under` is:

- On a slab or another partial block, it is that block, at `pos` itself.
- On the edge of a block over a drop, it is the block beside `pos`.
- When nothing holds the player up, it is the block at the bottom of the feet, such as `air` in a jump or `water`.

### Time of day

Vanilla has no such four parts. Each one begins (`DayTime`) when the game changes what monsters do under the open sky or whether a player can sleep:

| `time` | Ticks of the day | From here on |
|---|---|---|
| `day` | 23460 to 12522 | Zombies, skeletons and the like burn in the sun |
| `dusk` | 12523 to 13178 | It is dark enough to [sleep](sleep.md) |
| `night` | 13179 to 22821 | Monsters can appear in the open |
| `dawn` | 22822 to 23459 | No more appear in the open, but those that are there do not burn yet |

- The ticks are those of clear weather. In rain it gets dark a little earlier, which `time` does not show.
- `time set night` sets the clock to 13000, which is still `dusk` here.
- How long it lasts until the next part is not told.

## Players

The `players` list is there only when others play in the same game. It has one line for each of them, by name, nearest first, wherever they are:

```
players
- Alex pos=15,251,-5 dir=e dist=3 health=20/20
- Sam pos=8,251,-7 dir=w dist=4 health=14/20 sleeping=true
- Robin near=12,-297 dir=n dist=292
- Kim dir=w far=true
- Chris where=unknown
```

What a line tells depends on what the server tells the client. Near ones it knows by sight, those farther away from vanilla's locator bar:

| Where they are | The line has |
|---|---|
| As far as the server shows players to each other, which is the view distance at most | `pos`, `dir`, `dist` and `health`, and `sleeping=true` when they lie in a bed |
| In a chunk that the client has, but not in sight | `pos`, `dir` and `dist` |
| Farther away, up to 332 blocks | `near=x,z`, the middle of their chunk, which is right to about 8 blocks, and `dir` and `dist` to it |
| Farther than that | `dir` and `far=true` |
| In another dimension, or far away and sneaking, invisible or under a mob head or a carved pumpkin, or where the game rule `locator_bar` is off | `where=unknown` |

- It has those whom the player sees in the list on the tab key.
- In a name, spaces and signs become `_`, as in [names that players gave](get_status.md#names).

## Mobs

The `mobs` line gives the radius `r` (16 blocks). It ends with `none=true` when no mob is in range.

A mob is counted when it is:

- a vanilla `Mob`, so not a player, an armor stand or a mannequin
- not one of the [animals](#animals), which have a list of their own
- alive
- at most 16 blocks away in a straight line from the player's feet, including up and down

Only entities the client knows about are seen; at 16 blocks that is all of them. With [find_mobs](find_mobs.md) the AI can look for any kind of mob up to 128 blocks away.

Then come the lines, one per species. Villagers have one for each profession, which decides what they [trade](trade.md): `villager[farmer]`, `villager[nitwit]`, and `villager` for those without one, such as babies.

## Animals

The `animals` line is the same for animals, but with a radius of 64 blocks: as far as one [goto](goto.md) goes, so that the AI finds food and wool that are worth a walk.

- They are what vanilla calls an `Animal`, such as cows, sheep, pigs, chickens, horses, wolves and bees.
- The hostile ones of them, such as the `hoglin`, are among the `mobs` instead.
- Villagers, golems, fish and squid are no `Animal` either, so they are among the `mobs`.
- Animals behind hills or in caves are listed as well. How to get there is up to `goto`.
- The server tells the client of every kind of animal at 128 blocks and more. With a view distance of less than 4 chunks it is less.

### Tame animals

A tame animal has more in brackets, so that it stands apart from the wild ones of its kind, both here and in [find_mobs](find_mobs.md):

```
- wolf n=2 pos=20,64,-5 dir=e dist=8 others=22,64,-5
- wolf[yours] pos=13,64,-5 dir=e dist=1
- wolf[yours,sitting,health=12/40] pos=12,64,-3 dir=s dist=2
- wolf[tame,sitting] pos=12,64,-15 dir=n dist=10
- horse[tame] pos=30,64,-5 dir=e dist=18
```

| In brackets | Meaning |
|---|---|
| `yours` | It is the player's own pet |
| `tame` | It is tame, but not known to be the player's own. A wolf, a cat or a parrot belongs to somebody else then. Of a horse, a donkey, a mule, a llama and the like the server never tells the client the owner (vanilla `AbstractHorse.owner`), so it can be the player's |
| `sitting` | It sits, and so stays where it is. Left out when it does not |
| `health` | What it has left and what it can have. Only for one of the player's own that is hurt, which has a line of its own then |

[order_pet](order_pet.md) has a pet sit down or get up, and [use](use.md#healing-a-pet) heals one.

## Drops

The `drops` line is the same for items that lie around, whoever or whatever dropped them. It ends with `none=true` when there are none in range.

- The distance is measured as for mobs.
- Items behind blocks, in water or still in the air are listed as well, where they are at that moment.
- `n` counts the items, not the piles in which they lie: 23 torches in two piles are `n=23`.
- What a tool or a piece of armor is enchanted with and how worn it is are not told. [get_status](get_status.md#items) tells it when the player has picked it up.
- How long they stay is not told, because the server does not tell the client. In vanilla they disappear after 5 minutes, which only pass while a player is near.

16 blocks are enough to see from the place of death what the player lost there: on flat ground it comes at most about 7 blocks far, and on ice 15.5 (derived from the speeds of vanilla). It can lie farther away on blue ice, as in icebergs, where it comes up to 18, in water, or after a fall into the depths.

Then come the lines, one per item id.

## Blocks

The `blocks` line is the same for blocks.

### Which blocks

Only blocks that the AI may want to gather, use or keep away from are listed (`NotableBlocks`):

- logs, crimson and warped stems
- ores, ancient debris
- water, lava, fire, obsidian
- crafting tables, beds
- furnaces, blast furnaces and smokers, which [smelt](smelt.md) uses
- enchanting tables, which [enchant](enchant.md) uses, bookshelves, and sugar cane, of which paper and books are made
- anvils, also chipped and damaged ones, and grindstones, which [anvil](anvil.md) and [grindstone](grindstone.md) use
- smithing tables and stonecutters, which [smith](smith.md) and [cut_stone](cut_stone.md) use
- brewing stands, which [brew](brew.md) uses, and nether wart, with which nearly every potion begins, ripe or not: a fortress has it freshly planted
- every kind of chest that [chest](chest.md) opens, also barrels and shulker boxes
- signs of every kind and lecterns, which [read_text](read_text.md) reads
- nether portals, end portals, end gateways
- end portal frames, with or without an eye
- crops [when they are ripe](#ripe-crops), melons, pumpkins

Everything else, such as stone, dirt and leaves, is left out. With [find_blocks](find_blocks.md) the AI can look for any kind of block, and up to 64 blocks away. [inspect_area](inspect_area.md) tells every block of a small box.

### Ripe crops

`wheat`, `carrots`, `potatoes`, `beetroots`, `sweet_berry_bush` and `cocoa` are listed only when they are fully grown. A crop that is broken before gives at most what it was planted with. A `sweet_berry_bush` has some berries already one step earlier, which is not told.

- [break_block](break_block.md) harvests them, and [place_block](place_block.md#planting) plants them again.
- To see how far a field is, look at one of its plants with [inspect_area](inspect_area.md).

### How they are counted

- Blocks hidden behind others are listed as well, such as ore inside the rock; the AI may have to dig to get there.
- The distance is from the block of the player's feet to the block, at most 16 in a straight line, including up and down.
- Each block counts: a bed and a large chest are two.
- Water and lava that flow count like their sources, and the line does not tell which is which. Only a source fills a bucket or becomes obsidian; `find_blocks` finds only those.

Then come the lines, one per block id, so `coal_ore` and `deepslate_coal_ore` have a line each.

## Lines

| Part | Meaning |
|---|---|
| first word | Entity, item or block id without `minecraft:`, e.g. `pig`; for a villager also the profession in brackets |
| `n` | How many of that kind are in range, for drops all piles together; left out when there is one |
| `pos` | Block position of the nearest one, for drops of the nearest pile |
| `dir` | Compass point from the player to the nearest one; see below |
| `dist` | Straight-line distance to the nearest one in blocks, rounded |
| `others` | Block positions of the next nearest ones, at most 5, nearest first, separated by `;`; left out when there are none |

`dir` is one of `n`, `ne`, `e`, `se`, `s`, `sw`, `w`, `nw`:

- North is -z and east is +x.
- Each point covers 45 degrees.
- It is `here` if the nearest one is straight above or below.

Order of the lines:

- Kinds are ordered by the distance of their nearest one, nearest first.
- Equal distances go by id.
- Every kind in range is listed.

## Errors

- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### GetSurroundingsGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- Alone on a stone platform at y=250, at noon in clear weather, `biome` is `plains`, `time` is `day` and all four lists are `none=true`.
- With wheat, carrots, potatoes, beetroots, a sweet berry bush and cocoa that are fully grown, freshly planted nether wart, a melon and a pumpkin, each has a line. The crops one step earlier, which are nearer, have none.
- With two pigs 3 and 5 blocks east, a husk 4 and a hoglin 6 blocks west, a sheep 64 blocks east, all without AI, and items on the ground, the whole reply is exactly as expected:
  - Left out: an armor stand, the stone, and a chest with a husk and a piece of coal above it, 17 blocks away in a straight line and 12 along each axis.
  - Left out: a second sheep, 65 blocks away in a straight line and 46 along each axis.
  - The hoglin is among the mobs, the pigs and the sheep are among the animals.
  - Listed: iron boots, two piles of torches with the number of both together, coal ore enclosed in stone, two logs, and a crafting table 16 blocks away.
- On a slab `under` is the slab.
- At the edge of the platform, with the middle of the body over the drop, `under` is `stone`.
- When only the blocks around the player's feet are made a cherry grove, `biome` is `cherry_grove`.
- `day`, `dusk`, `night` and `dawn` each begin on the tick when the game starts to do what the table says, and not one tick earlier.
- In rain and in a thunderstorm `weather` is `rain` and `thunder`. In the nether there is neither `time` nor `weather`, and `biome` is `nether_wastes`.

### FriendsGameTest

With a second player in the world, whom the server takes for one from another computer:

- Alone, and after the other one has left, there is no `players` list.
- Three blocks away, the line has the place and the health, also when they are hurt.
- 300 blocks away it has the middle of their chunk, 1000 blocks away only the direction, and while they sneak there `where=unknown`.

### ChestGameTest

- Trapped chests, copper chests, barrels, shulker boxes and ender chests are listed.

### SmeltGameTest

- A blast furnace and a smoker are listed.

### EnchantGameTest

- An enchanting table, bookshelves and sugar cane are listed.

### AnvilGameTest

- An anvil, a chipped one, a damaged one, a grindstone, a smithing table and a stonecutter are listed.

### BrewGameTest

- A brewing stand and nether wart are listed.

### TradeGameTest

- A farmer, a villager without a profession and a wandering trader each have a line.

### PetGameTest

- Wild wolves, the player's own ones standing, sitting and hurt, somebody else's and a tame horse have a line each, here and in `find_mobs`.

### ReadTextGameTest

- A sign that stands, one flat on a wall, one that hangs and a lectern are listed.

### PauseGameTest

- While paused the reply starts with `ERR PAUSED`.
- After resuming it starts with `OK pos=`.
