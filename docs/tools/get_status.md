# get_status

Whether the AI is paused, whether the player is in a world, and if so where and how the player is and what they carry. Works while paused.

## Reply

On the title screen:

```
OK in_world=false hint="ask the user to open a world, then call get_status"
```

In a world:

```
OK in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=2 mode=survival difficulty=normal
equipment
- main_hand=iron_pickaxe
- off_hand=torch n=5
- head=iron_helmet uses=160
- chest=none
- legs=none
- feet=none
items free=33
- iron_pickaxe uses=112
- cobblestone n=87
```

Items that are more than their ids:

```
items free=32
- diamond_sword uses=1561 enchantments=sharpness:5,unbreaking:3 name=Bob's_sword
- potion n=2 kind=healing
- potion kind=water
- enchanted_book enchantments=mending:1
```

Some things are told only when there is something to tell. Under water, with some experience and with two effects:

```
OK in_world=true dim=minecraft:overworld pos=12,58,-5 health=20 food=20 armor=0 air=7s level=12 xp=14/31 mode=survival difficulty=normal
effects
- night_vision left=forever
- speed level=2 left=90s
equipment
- main_hand=none
- off_hand=none
- head=none
- chest=none
- legs=none
- feet=none
items free=36
```

While paused, `paused=true` comes first:

```
OK paused=true in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=0 mode=survival difficulty=normal
equipment
- main_hand=none
- off_hand=none
- head=none
- chest=none
- legs=none
- feet=none
items free=36
```

## During a fight, in lava or in a pause

While the player [fights back by themselves](README.md#fighting-back), the AI can do nothing but look. So `get_status` waits until the fight is over and the player has [picked up what dropped](README.md#picking-up-what-drops), and tells how it went, instead of being called again and again: in real play that was more than a third of all calls.

- It waits for at most 20 seconds. Then it answers with `fighting=true`, and the AI calls it again.
- It answers at once when the player leaves the world, because that ends the fight.
- It waits in the same way while the player gets [out of lava](README.md#out-of-lava) or [dragon's breath](README.md#dragons-breath), with `escaping=true` instead.
- It waits in the same way while the user has paused the AI, and answers as soon as they let it go on. When they have not by then, it answers with `paused=true`, and the AI calls it again. To pause it during a fight ends the fight, and how that went is told with the same reply.
- When the user asks the AI something during a pause, for example what it carries, it can take those 20 seconds to answer.
- [get_surroundings](get_surroundings.md) does not wait, for an AI that wants to know what is going on.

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
| `mode` | `survival`, `creative`, `adventure` or `spectator` | The client's game mode. In `creative`, tools [take the blocks that they place by themselves](README.md#blocks-in-creative-mode) |
| `difficulty` | `peaceful`, `easy`, `normal` or `hard`. Mobs hit harder the higher it is; hunger alone can kill only on `hard` | The client level's difficulty |
| `riding` | What the player sits in or on, such as `oak_boat` or `pig`. Left out when there is nothing. In a boat, [sail](sail.md#while-the-player-sits-in-a-boat) goes on from there | The client's player |
| `frozen` | `true` while the world stands still after the command `/tick freeze`: water, crops, redstone, furnaces, mobs, dropped items, weather and the time of day. Only players still move. Left out otherwise | The client level's `TickRateManager`, which the server keeps up to date |

## Unfinished building

While a building of [build](build.md#the-unfinished-building) is remembered in this world, the second line tells of it:

```
unfinished_build at=0..19,64..74,0..14 dim=minecraft:overworld missing=oak_planks:770,glass:44
```

| Key | Meaning |
|---|---|
| `at` | The box around it: `x,y,z`, each a range or a number |
| `dim` | The dimension in which it is |
| `missing` | How many more of each kind the player has to get: what was still to be placed when the last call of `build` ended, less what they carry now. Left out when they carry enough |
| `unreadable` | `true`, and nothing else, when the file with it is damaged, and a `hint`: `build` without `blocks` says how to go on |

It comes from that file alone, and not from the world, because the building can be far away.

## Effects

The `effects` line comes only when there is an effect on the player, good or bad. Below it is one line for each, in the order of their ids:

| Key | Meaning |
|---|---|
| `level` | How strong it is, as in the inventory: 2 for Speed II. Left out for the weakest |
| `left` | How long it still lasts, in seconds, or `forever` |

[eat](eat.md) tells which effects something to eat or drink brought.

## Equipment

Below the `equipment` line there is one line for each place where the player holds or wears something, always all of them and in this order. An empty one has `none`:

| Key | What is there |
|---|---|
| `main_hand` | What the player has in hand. It is a part of the inventory, so this is only its item id, and the rest stands in its line [below](#items) |
| `off_hand` | What is in the off hand, such as a shield or a totem of undying |
| `head`, `chest`, `legs`, `feet` | What the player wears there, such as armor, an elytra or a carved pumpkin |

After the item come the same keys as for the [items](#items), such as `n` and `uses`. Except for the main hand, what is here is not counted in the inventory: tools that use items only take them from there. [equip](equip.md) changes what is in these places, and names them in the same way.

## Items

The `items` line gives the number of empty slots, `free`, of the 36 of the inventory. Armor and the off hand are not counted. When the last one is gone, an [event](README.md#events) says so.

Then comes one line per kind, with the item id (without `minecraft:`):

| Key | Meaning |
|---|---|
| `n` | How many there are, all stacks together; left out when there is only one |
| `uses` | How often it can still be used before it breaks; only for what wears out, such as tools, weapons and armor. With the Unbreaking enchantment it lasts longer. When what is worn or the tool in hand has few left, an [event](README.md#events) says so |
| `kind` | Which potion it is, such as `healing`, `strong_healing` or `long_swiftness`; `water` is a bottle of water. Also for splash and lingering potions and tipped arrows |
| `enchantments` | What it is enchanted with, each with its level; curses are among them. For an enchanted book, what an anvil can take from it |
| `name` | What somebody has called it, see [below](#names) |

- Tools that wore out more or less, and items with other enchantments, names or kinds of potion have a line each.
- The kinds are in the order of the inventory, the hotbar first.

### Names

A name is a text that some player wrote, not a word of the game. So that it cannot look like another part of the reply:

- Letters of every script, digits and `'`, `.`, `!`, `?` and `-` stay as they are. Everything else, such as spaces, line breaks, `=` and characters that cannot be seen, becomes `_`.
- Only the first 50 characters are told. An anvil allows no more; commands do.

### Limits

- Other details are not shown, such as the title of a book, which [read_text](read_text.md) tells, the trim of armor, what a firework does, or the effect of a suspicious stew, which the game does not show either.
- Names that maps and other items have from the game itself are not shown.
- What is inside a shulker box or a bundle is not shown.

## Errors

- `TIMEOUT`: the game is busy, e.g. loading a world.

## Tests

[BuildStopsGameTest](build.md#buildstopsgametest) has the line about the unfinished building.

### GetStatusGameTest

- On the title screen the reply is exactly `OK in_world=false hint="ask the user to open a world, then call get_status"`.
- In a new world, after teleporting to a fixed column and landing, the reply is exactly the expected line: overworld, that position, full health and food, no armor, the client's game mode and difficulty, `none` in each place of the equipment, and no items.
- With a used pickaxe in hand, two stacks of cobblestone, torches in the off hand and a used helmet on, the reply is exactly the expected lines: each of them in its place, and the pickaxe also among the items, with the armor points of the helmet.
- Under water, at level 12 with 14 more points, poisoned and with Speed II that never ends, the first line has `air=7s level=12 xp=14/31`, and the effects have a line each. Without any of that, as above, nothing is said of it.
- An enchanted sword with a name and a plain one, two kinds of potion, an enchanted book, and a stick whose name has a line break and `n=64` in it each have exactly the expected line.
- After `/tick freeze` the first line has `frozen=true`, and the event comes once. After `/tick unfreeze` the reply says once that the world goes on.

### PauseGameTest

- While paused the reply starts with `OK paused=true in_world=true`. The test lets it give up at once.
- One that is asked for during a pause waits, and starts with `OK in_world=true` as soon as B is pressed again.
- Before pausing and after resuming it starts with `OK in_world=true`.
