# chest

Looks into a chest within reach, puts items in, or takes items out, and answers when the server has done it. The same goes for everything else in which players keep their things; this page calls all of it a chest:

- chests and trapped chests, single and large
- copper chests, single and large, however weathered and waxed
- barrels
- shulker boxes of any color
- ender chests

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the chest, whole numbers |
| `put` | Ids of the items to put in, separated by commas: `cobblestone`, `iron_ingot,coal`. `minecraft:` in front may be left out |
| `take` | Ids of the items to take out, in the same way |
| `count` | How many of the item to move, at least 1; all there are when left out. Only when `put` or `take` names a single item |

With only the position, it lists what is in the chest. `put` and `take` do not go together in one call. What is in it when it closes is remembered, and [find_places](find_places.md) tells that later.

## Reply

After a look:

```
OK chest_free=51 free=30 other_half=12,64,-4
items
- cobblestone n=74
- bow uses=84
```

After moving items:

```
OK chest_free=24 free=35
put
- cobblestone n=74 carry=0
- bread n=5 carry=0
```

| Key | Meaning |
|---|---|
| `chest_free` | Empty slots in the chest now, in both halves of a large one |
| `free` | Empty inventory slots now, as in [get_status](get_status.md) |
| `other_half` | Position of the other half of a large chest; left out for a single one |
| `items` | What is in the chest, one line per kind as in [get_status](get_status.md); `none=true` if nothing is |
| `put`, `took` | What was put in or taken out, one line per item |
| `n` | How many there are, or were moved |
| `uses` | How often a tool, a weapon or armor can still be used |
| `carry` | How many of the item the player carries now |

## How it uses the chest

### Which chest

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- Both halves of a large chest are one, and either position will do.
- Hoppers, dispensers, minecarts with a chest and everything else that is not in the list above are not opened.
- An ender chest has the same in it everywhere, and only for this player.
- Opening a trapped chest gives a redstone signal, which can set off a trap. The tool opens it all the same. The description says so, because afterwards it is too late. A chest that is broken with [break_block](break_block.md) gives no signal and drops its items. [inspect_area](inspect_area.md) shows whether TNT or dispensers are around it.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is open until the server has had time to object, and closes then.

### Whose chest it is

The game does not say who placed a chest, and neither does the tool. The description tells the AI that every chest is its to use without asking, whoever has placed it, and that it decides itself what to put in, what to take out and whether to break it.

### All or nothing

When something does not work out, nothing is moved at all:

- The player carries too little of an item, or the chest has too little of it. The error says how many there are.
- A shulker box does not go into another one.
- There is no room for everything, in the chest or in the inventory. The error says how many of each item fit:

```
ERR NOT_ALLOWED | the chest at 12,64,-5 has room for only 4 of 10 cobblestone, 0 of 3 dirt | hint=put in fewer, take something out first, or use another chest
```

### Which ones

- With `count`, small stacks go first, because that empties the most slots.
- Of several tools, weapons or enchanted books, the plainest and then the most worn one goes in first, as with [drop](drop.md#which-ones). The best one comes out first: the one with the most enchantments, then the least worn.
- They go to where the same item lies already, and then into empty slots.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.

### What it does not open

- **A chest that cannot open.** Vanilla then does nothing and does not say so. The error names what is in the way:

  | Chest | What keeps it shut |
  |---|---|
  | Chest, trapped chest, copper chest | A solid block above either half, or a cat that sits there. Glass, slabs and stairs do not matter |
  | Ender chest | A solid block above it |
  | Shulker box | Anything that is not empty where its lid goes, half a block to the side that it faces: also glass, or a boat |
  | Barrel | Nothing |

- **A chest that piglins guard.** In vanilla, opening any of them makes every piglin angry that sees the player within 16 blocks. The error lists them as [get_surroundings](get_surroundings.md) does. Young ones do not attack and do not count, and in peaceful and creative mode there is nothing to fear.

Both are checked again until the click, in case something comes in between.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the chest
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The chest closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- All items are moved in a single tick, so they are either all where they were or all where they belong. Only the server can put back some and leave the others. The error then says which:

```
ERR NOT_MOVED | the server put back 10 dirt, but not 20 cobblestone, which the chest has now; it may not allow using this chest | hint=call chest with only the position to see what is in it
```

- The mouse stays free if it was, and the keyboard input comes back.
- When something ends it after the items were moved, but before the server had time to object, the error says what was moved:

```
ERR ATTACKED | a mob attacked you while using the chest at 12,64,-5; you are fighting it off; before that you put in 20 cobblestone, which the server has not confirmed: look into it with chest before you do that again | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on
```

## Limits

- **What is in a shulker box** that lies in the chest is not listed. Place the box and look into it.
- **Enchantments and names** are not in any reply. Two swords that wore out as much look the same.
- **Piglins** that are angry already, that run away or that have something better to do would not care. The client does not know that, so they count, too.
- **Another player, or a hopper below the chest**, can take some out just before the player does. `n` after `took` is then what the player really got, which can be less than was asked for. What they pick up of the same item in that moment counts, too.
- **When the server puts something back later** than it took to open the chest, the reply says `OK` although the items came back.
- **A locked chest**, which only commands can make, answers `NOT_MOVED`, as if the server did not allow it.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `put` or `take` is not a text or has nothing beside a comma.
  - `put` and `take` are both there.
  - `count` is not a whole number or less than 1, or there is not exactly one item with it.
  - There is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the chest.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no chest.
- `NO_ITEM`: the player carries none of an item or fewer than `count`, or the chest has none or fewer.
- `NOT_ALLOWED`
  - There is no room for everything.
  - Something keeps the chest shut.
  - A shulker box was to go into another one.
  - Piglins would get angry.
  - The player is in spectator mode.
- `NOT_MOVED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the chest.
  - The chest did not open within 5 seconds, or it was closed too early.
  - The server put the items back, or some of them.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the chest.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the chest.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### ChestGameTest

Every reply is exactly as expected. What the player carries is compared on the server and on the client, and what is in the chest on the server.

Moved:

- A look into a chest with nothing in it, and with cobblestone and a worn bow. The screen closes, the mouse stays free, and the keyboard input is back.
- A large chest from either half, and dirt put into it when only the other half has room.
- Several items at once, and 20 of 74 cobblestone from two stacks.
- 6 of 104 cobblestone taken out, 4 of them onto a stack that the player carries, then several items at once.
- 20 cobblestone, one of which is gone just before the server hears of it: the reply says 19.
- One of three stone pickaxes: the most worn one without an enchantment goes in, and the enchanted one comes out.
- Below glass, with a piglin behind a wall, and with a young piglin.
- A trapped chest, two kinds of copper chests, a barrel, two colors of shulker boxes and an ender chest: `get_surroundings` lists each of them, and dirt goes in, is listed and comes out.
- A barrel below stone, and a shulker box below stone that faces to the side.

Not moved:

- `NO_ITEM`: a helmet that the player wears, bread in the off hand, 11 of 10 cobblestone, and the same out of the chest.
- `NOT_ALLOWED`: no room in the chest or in the inventory, stone above it or above its other half, a sitting cat, stone above an ender chest and a trapped chest, glass beside a shulker box that faces it, a boat on a shulker box, a shulker box for another one, a piglin that sees the player, a chest beyond the border of the world, and anything in spectator mode.
- `CANNOT_REACH`: no chest, and a furnace there. To one that is too far away or behind glass the player walks.
- `INVALID_ARGUMENT`: `put` with `take`, a `count` alone, for two items and of 0, a comma at the end, and an item that does not exist.

Stopped:

- A server that does not open the chest, and one that puts the items back, are named as the reason. When the player picks up the same item meanwhile, that is not taken for it.
- A server that puts back the dirt and leaves the cobblestone in the chest: the error names both.
- B stops it while the chest is open, tried 0 to 3 ticks after it opened, and in a shulker box. All items are either in the inventory or in the chest, and the reply says so when they were moved.
- The player closes the chest after the items were moved. The reply says what was moved.
- A chest that the server opens only after the call was cancelled closes, and the next look works. So does one that opens after a zombified piglin has attacked, and the player wins the fight. An apple that the player picks up in the moment in which such a chest closes is known to the client.
- A chest that the player opens themselves, after a call in which the server did not open it, stays open.

### Not checked in the game

- Waiting for something in the way. That is shared with the crafting table, see [craft](craft.md#craftgametest).
- That vanilla's piglins do attack. That is read from its code.
