# find_places

Tells where the chests, beds, portals and stations are that the player has used in this world, and what was in the chests. Nobody has to write them down: the game remembers each of them when it is used, whether a tool or the player did it, also before a restart. [find_blocks](find_blocks.md) finds blocks that nobody has used yet, but only up to 64 blocks away, and does not know what is in them.

## Arguments

| Name | Meaning |
|---|---|
| `items` | Ids of items, separated by commas: `quartz,cobblestone`. Only the chests that had one of them are told, with only how many of these |
| `kinds` | Ids of blocks, separated by commas: `bed,nether_portal,furnace`. Only these places are told |

- Without both, all places are told. They do not go together in one call.
- A kind is an id or how it ends: `bed` stands for a bed of any color, and `furnace` also for `blast_furnace`. `chest` stands for everything that the tool [chest](chest.md) opens, such as a barrel.
- `minecraft:` in front may be left out.

## Reply

```
OK n=5
- chest pos=12,64,-5 other_half=12,64,-4 dir=s dist=4 chest_free=51 items=cobblestone:74,bow:2 ago=95s
- red_bed pos=9,64,-12 dir=nw dist=5 spawn=true ago=310s
- nether_portal pos=41,70,-3 dir=e dist=29 leads_to=minecraft:the_nether came_out=5,71,0 ago=2400s
- blast_furnace pos=-7,80,11 dim=minecraft:the_nether ago=2210s
- nether_portal pos=5,71,0 dim=minecraft:the_nether ago=2400s
```

| Part | Meaning |
|---|---|
| `n` | How many places there are |
| `left_out` | How many of them did not fit into the reply, with a `hint`; left out when all did |
| `pos` | The position. For a bed it is that of its head, and for a portal that of its lowest block |
| `other_half` | The position of the other half of a large chest |
| `dir`, `dist` | The compass direction and the distance in blocks; only in the dimension of the player |
| `dim` | The dimension, when it is another one |
| `spawn` | `true` where the player comes back to life |
| `leads_to`, `came_out` | The dimension and the position where the player came out the last time that they went into this portal. A portal without them they have only come out of |
| `chest_free` | How many slots of the chest were empty |
| `items` | What was in it, each id with how many; left out when it was empty |
| `ago` | How long ago it was used, in seconds of game time. That stands still while the game is paused or closed |
| `not_found` | The `items` or `kinds` of which nothing is remembered; left out when there is none |

Places in the dimension of the player come first, the nearest one before the others. Those in other dimensions follow, the one used last first.

## What is remembered

| Place | When |
|---|---|
| A chest of any kind | When its screen closes, with what is in it then |
| Any other block with a screen, such as a crafting table, a furnace, an anvil or a loom | When its screen closes |
| A bed or a respawn anchor | When it becomes the spawn, or the player sleeps in it. A straw bed is not, because it is gone afterwards |
| A nether portal or an end portal | When the player has gone through it, and so is the one where they come out |

- **The ender chest**: all of them have the same in them, so only the one used last is told. When that is gone, what was in it is still told, without `pos`.
- **The spawn**: only one place has `spawn=true`. None has it after the game has told the player that their bed or respawn anchor is missing or obstructed.
- **Gone**: when the game sees for a second that the block is no longer there, it forgets the place. It sees that only where the world is loaded, so a far place can still be told although somebody has broken it. When half of a large chest is gone, the other half is forgotten as well, because nobody knows what was in which.

## Limits

- What others do with a chest is not seen: other players, hoppers and copper golems. `ago` tells how old the news is, and [chest](chest.md) what is in it now.
- Of items only the id and the number are told, not the enchantments or the wear.
- Chests in minecarts and on boats, and what an animal carries, are not remembered.
- 500 places. Of more, the one used the longest ago is forgotten.
- 8000 characters for the lines of a reply.
- When the player clicks on two blocks before the server answers, nobody knows which one opens, and it is not remembered.
- Several worlds behind one address of a server count as one world. What is remembered of one is forgotten in another one, when the block is not there.

## Where the places are

In a file `places.json` beside [the notes](write_note.md#where-the-notes-are), and with the same rules. It is a file of the mod; nobody has to look after it. When it is damaged, this tool answers `NOT_READ`. The next place that is used begins a new file, and the old one is kept as `places-damaged-1.json`, or with the next number that is free.

## Errors

- `INVALID_ARGUMENT`
  - Both `items` and `kinds` are given.
  - An id in `items` is no item, or one in `kinds` is no block and no end of one.
- `NOT_ALLOWED`: the game does not say [which server](write_note.md#on-a-server) this is.
- `NOT_READ`: the file cannot be read, or it is damaged.
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### FindPlacesGameTest

Every reply is exactly as expected, but for the times, each of which is short.

- On the title screen the tool gives `NOT_IN_WORLD`. In a new world there are no places.
- Both arguments together, a wrong item and a wrong block are refused. What is nowhere stands in `not_found`.
- After `chest` has put something in, it is told, and after taking something out it is no longer there. When the chest is gone, so is its line.
- A barrel that is opened with the key is told with what is in it when it closes, not when it opened.
- After using one half of a large chest and then the other one, there is one line. It is gone when one half is.
- After using two ender chests, there is one line. When both are gone, it is without a position.
- A crafting table and a blast furnace are told after they were opened, and forgotten when they are gone.
- A bed is the spawn after using it by day, and then another one is after a night in it. When the player has died and there was no room beside that one, neither is, but both are still told.
- After going through a nether portal both ends are told, the first one with where it leads. After dying in the other one and coming back to life in the overworld, before the server has told that the player has no health left, that one leads nowhere.
- After clicks on two chests at once, of which only the first one opens, neither is told with what is in it. After opening it alone, it is.
- In another world there is nothing. In the first one the places are still there after it was closed and opened again, also a barrel that was open when the player left.

### Not checked in the game

- The end portal, the respawn anchor, and closing the game with a chest open.
- The limits and a damaged file. Unit tests check them.
