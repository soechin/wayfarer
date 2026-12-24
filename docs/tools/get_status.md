# get_status

Whether the AI is paused, whether the player is in a world, and if so where and how the player is and what they carry. Works while paused.

## Reply

On the title screen:

```
OK in_world=false
```

In a world:

```
OK in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=2 mode=survival difficulty=normal
items free=33
- iron_pickaxe uses=112 in_hand=true
- cobblestone n=87
- torch n=5 offhand=true
- iron_helmet uses=160 worn=true
```

Some things are told only when there is something to tell. Under water, with some experience and with two effects:

```
OK in_world=true dim=minecraft:overworld pos=12,58,-5 health=20 food=20 armor=0 air=7s level=12 xp=14/31 mode=survival difficulty=normal
effects
- night_vision left=forever
- speed level=2 left=90s
items free=36
```

While paused, `paused=true` comes first:

```
OK paused=true in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=0 mode=survival difficulty=normal
items free=36
```

## First line

| Key | Meaning | Where it comes from |
|---|---|---|
| `paused` | `true` while the player has paused the AI; left out otherwise | The pause key (B) |
| `in_world` | Whether the player is in a world; the keys below appear only when it is `true` | Whether the client has a player and a level |
| `dim` | Dimension id, e.g. `minecraft:the_nether` | The client level's dimension |
| `pos` | Block position `x,y,z` of the player's feet | The player's block position |
| `health` | Current health; 20 is full for a normal player. Can have a fraction, e.g. `19.5` | Vanilla `getHealth()` |
| `food` | Food level, 0 to 20 | Vanilla food data |
| `armor` | Armor points, the same as the armor bar on the screen; 0 without armor, 20 is a full bar. Written also when it is 0, although the screen shows no bar then | Vanilla `getArmorValue()` |
| `air` | How many seconds the air still lasts under water, rounded down; 15 are full. At `0s` the player begins to drown. With the Respiration enchantment it lasts longer. Left out when it is full | Vanilla `getAirSupply()` |
| `level` | Experience level, which enchanting and anvils cost. Left out, like `xp`, without any experience | The client's experience |
| `xp` | Points since that level, of those that lead to the next one, e.g. `14/31` | The client's experience |
| `mode` | `survival`, `creative`, `adventure` or `spectator` | The client's game mode |
| `difficulty` | `peaceful`, `easy`, `normal` or `hard`. Mobs hit harder the higher it is; hunger alone can kill only on `hard` | The client level's difficulty |

## Effects

The `effects` line comes only when there is an effect on the player, good or bad. Below it is one line for each, in the order of their ids:

| Key | Meaning |
|---|---|
| `level` | How strong it is, as in the inventory: 2 for Speed II. Left out for the weakest |
| `left` | How long it still lasts, in seconds, or `forever` |

[eat](eat.md) tells which effects something to eat or drink brought.

## Items

The `items` line gives the number of empty slots, `free`, of the 36 of the inventory. Armor and the off hand are not counted.

Then comes one line per kind, with the item id (without `minecraft:`):

| Key | Meaning |
|---|---|
| `n` | How many there are, all stacks together; left out when there is only one |
| `uses` | How often it can still be used before it breaks; only for what wears out, such as tools, weapons and armor. With the Unbreaking enchantment it lasts longer. When what is worn or the tool in hand has few left, an [event](README.md#events) says so |
| `in_hand` | `true` when some of them are in the main hand |
| `offhand` | `true` for what is in the off hand, such as a shield |
| `worn` | `true` for armor and other things the player wears |

- Tools that wore out more or less have a line each.
- What is in the off hand or worn is never counted together with the inventory: tools that use items only take them from the inventory.
- The kinds are in the order of the inventory, the hotbar first.

### Limits

- Names, enchantments and other details are not shown. Potions of every kind read `potion`.
- What is inside a shulker box or a bundle is not shown.

## Errors

- `TIMEOUT`: the game is busy, e.g. loading a world.

## Tests

### GetStatusGameTest

- On the title screen the reply is exactly `OK in_world=false`.
- In a new world, after teleporting to a fixed column and landing, the reply is exactly the expected line: overworld, that position, full health and food, no armor, the client's game mode and difficulty, and no items.
- With a used pickaxe in hand, two stacks of cobblestone, torches in the off hand and a used helmet on, the reply is exactly the expected lines, with the armor points of the helmet.
- Under water, at level 12 with 14 more points, poisoned and with Speed II that never ends, the first line has `air=7s level=12 xp=14/31`, and the effects have a line each. Without any of that, as above, nothing is said of it.

### PauseGameTest

- While paused the reply starts with `OK paused=true in_world=true`.
- Before pausing and after resuming it starts with `OK in_world=true`.
