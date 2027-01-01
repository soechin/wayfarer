# smith

Upgrades diamond gear that the player carries to netherite, or puts a trim on armor, at a smithing table within reach. Without `apply` it only tells what would come out. Answers when the player has everything back.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the smithing table, whole numbers |
| `item` | Id of the item to change: `diamond_pickaxe`, `iron_chestplate`. `minecraft:` in front may be left out, here and below |
| `template` | Id of the smithing template: `netherite_upgrade_smithing_template`, or one for a trim, such as `coast_armor_trim_smithing_template` |
| `material` | Id of what else it takes: `netherite_ingot` to upgrade, or what gives the trim its color, such as `gold_ingot` |
| `apply` | `true` to do it. Without it nothing is used up |

## Reply

Without `apply`:

```
OK done=false item=netherite_pickaxe uses=1970 enchantments=efficiency:3 uses_now=1500 takes=netherite_upgrade_smithing_template,netherite_ingot templates=2
```

With `apply=true`:

```
OK done=true item=netherite_pickaxe uses=1970 enchantments=efficiency:3 took=netherite_upgrade_smithing_template,netherite_ingot
```

For a trim, without and with `apply`:

```
OK done=false item=iron_chestplate uses=220 trim=coast:redstone uses_now=220 trim_now=coast:gold takes=coast_armor_trim_smithing_template,redstone templates=7
OK done=true item=iron_chestplate uses=220 trim=coast:redstone took=coast_armor_trim_smithing_template,redstone
```

| Key | Meaning |
|---|---|
| `done` | Whether it was done, or would come out like that |
| `item`, `uses`, `enchantments` | What comes out: its uses left and all its enchantments. Left out when it does not wear out or has none |
| `trim` | The pattern and the material of its trim. Left out when it has none |
| `uses_now` | The uses that the item has left now. This tells which one of several it is |
| `trim_now` | The trim that it has now, which a new one takes the place of |
| `takes`, `took` | What is used up, one of each |
| `templates` | How many of these templates the player carries. Those with a name do not count |

## How it uses the smithing table

### Which smithing table

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is usually open for less than a second, and closes then.

### Which item

It changes one item, out of the inventory:

- One that does not have this trim yet. Then the one with the most enchantments, and then the least worn.
- The template and the material come out of the smallest stack. Something that has a name is never used up.
- What the player wears or has in the off hand stays. [equip](equip.md) takes off armor, and takes back what is in the off hand.

### What comes out

All of this is vanilla:

- Diamond tools, weapons and armor, also for horses and nautiluses, become netherite, with one `netherite_upgrade_smithing_template` and one `netherite_ingot`.
- Armor of any material gets a trim, with one armor trim template and one of these: `amethyst_shard`, `copper_ingot`, `diamond`, `emerald`, `gold_ingot`, `iron_ingot`, `lapis_lazuli`, `netherite_ingot`, `quartz`, `redstone` or `resin_brick`. A trim only changes how it looks.
- Enchantments, a name and a trim stay when something is upgraded, and it is worn by as many uses as before.
- A new trim takes the place of the old one.
- It costs no levels.

### Doing it

- What does not fit its place in the smithing table is refused before it opens. The client knows that from the server.
- The tool puts the things in, and the server tells what comes out.
- It takes that only with `apply`, and when it is something else than before. Otherwise it takes everything back, and nothing is used up.
- `done=true` means that the server has given the item. The tool asks for it, and asks then what is in the smithing table and in the inventory. It never goes by what the client expects.
- It asks for it only once, and waits up to 5 seconds until the server has given or refused it. When something else changes meanwhile, such as when the player picks up an item, that does not count as an answer.
- It cannot be undone.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the smithing table
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The smithing table closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- What was put in comes back. When it ends early, the server does that, and it can be in another slot then.
- When that happens after the tool has asked for the item, the reason says what was done, or that it may be done:

  ```
  ERR NOT_CHANGED | the smithing_table was closed; the user did it, or it is out of reach or gone; you took what came out, so it may be done already; it is not if smith without apply still says templates=2 | hint=call it again without apply to see what would come out
  ```

  The same call without `apply` then tells which it is. When it is done, it tells another number, or that something is missing.
- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Which item** of several is changed cannot be told. `uses_now` tells which one it is. To keep that one, put it into a chest first.
- **What a template can do** is not listed. An error names what goes together.
- **A template cannot be copied** here. In the game that is done at a crafting table.
- **An item on the ground**: if the player picks something up meanwhile and the call is stopped before its end, what was put in can fall on the ground without the reply saying so.

## Errors

- `INVALID_ARGUMENT`: `x`, `y` or `z` is missing or not a whole number, `item`, `template` or `material` is missing or empty, or there is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the smithing table.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no smithing table.
- `NO_ITEM`: the item, the template or the material is not in the inventory. A template or a material that has a name does not count.
- `NOT_ALLOWED`
  - The item, the template or the material does not fit its place. The reason names each that does not.
  - The three do not go together, such as an armor trim for a sword.
  - All such items in the inventory have this trim already.
  - There is no room for what comes out, because the player picked something up meanwhile. This is only an error with `apply`.
  - The player is in spectator mode.
- `NOT_CHANGED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the smithing table.
  - The smithing table did not open within 5 seconds, or it was closed too early.
  - The server did not give what comes out.
  - The server had not answered after 5 seconds, or had put the items back. When it was asked for what comes out by then, the reason says that it may be done.
  - The player picked something up meanwhile, and there is no room any more for what was put in. It falls on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the smithing table.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the smithing table.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### SmithGameTest

What the player carries is compared on the server and on the client.

Looking and doing:

- A worn, renamed and enchanted diamond sword, twice in a row without `apply`: nothing is used up. Then it becomes netherite, and keeps its name, its enchantment, its wear and its slot. A plain sword, a renamed template and a renamed ingot stay.
- Two iron chestplates: the enchanted one gets a trim first, and with the same call the other one. The third call is refused, because both have it. Another material changes the trim of the better one.

Refused, with and without `apply`, with everything back:

- `NO_ITEM`: a helmet that the player wears, an axe in the off hand, no template, and only a renamed ingot.
- `NOT_ALLOWED`: an iron sword and dirt, which fit nowhere, an armor trim for a sword, an upgrade for iron armor, and spectator mode.
- `CANNOT_REACH`: no smithing table there. To one out of reach the player walks.
- `INVALID_ARGUMENT`: a material that does not exist.

Stopped:

- A server that does not open the smithing table is named as the reason.
- B stops it while the smithing table is open, tried 0 to 5 ticks after it opened, and 0 to 8 ticks with `apply`. Everything always comes back, the client knows of it, and the reply never hides that the sword is upgraded.
- When the smithing table is closed right after the server has given the sword, the reply says that it may be done or that it is, and the next call says that there is no diamond sword.

### Not checked in the game

- A server that does not give what comes out, that does not answer or that is slow, and having no room for something that was picked up. All of that works as with an anvil, see [anvil](anvil.md#anvilgametest).
- Waiting for what is in the way, and a smithing table that opens too late. Both work as with a crafting table and a chest, see [craft](craft.md#craftgametest) and [chest](chest.md#chestgametest).
