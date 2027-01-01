# craft

Crafts an item from what the player carries, with the recipes in their recipe book, and answers when the server has confirmed it.

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of the item to make: `oak_planks`, `wooden_pickaxe`. `minecraft:` in front may be left out |
| `count` | Whole number from 1 to 64: how many to make; 1 when left out |

A recipe can make several at once, and is always done as a whole. With `count` 5 of a recipe that makes 4, the player gets 8.

## Reply

```
OK crafted=oak_planks n=8 carry=10
```

| Key | Meaning |
|---|---|
| `crafted` | The item |
| `n` | How many were made |
| `carry` | How many the player carries now, with those they had before |

When there is not enough for `count`, nothing is made, and the error lists what all of it needs:

```
ERR NO_ITEM | wooden_pickaxe needs #wooden_tool_materials (such as oak_planks) n=3 (you carry 1), stick n=2 (you carry 0) | hint=get or craft what is missing first; find_places with items= tells which chest had it
```

- An ingredient that can be one of up to three items names them all: `coal or charcoal`.
- One that can be more is named by its item tag, with one of its items. Without a tag, by one of its items and how many others there are: `white_wool or one of 14 others`.
- When the item has several recipes, all of them are listed.

## How it crafts

### Only what is asked for

It does not make planks or sticks for a pickaxe by itself. The AI crafts those first.

### Which recipe

Only recipes that the player has unlocked are used, as in the recipe book of the game:

- Most unlock when the player first gets something they are made of.
- Some unlock with something else, for example:

| Item | Unlocks with |
|---|---|
| Torch | a stone pickaxe |
| Boats | being in water |
| Cauldron | a water bucket |
| Rail | a minecart |
| Chest | 10 slots with something in them, armor and off hand included |

When an item has several recipes, it takes one for which the player carries enough, and one without a crafting table if possible.

### What it uses up

- Vanilla picks the items, the same as with a click in the recipe book.
- Damaged, enchanted and renamed items are left alone, and so is what is in the off hand or worn.
- To copy a smithing template or a map, one is enough for any `count`: the next craft takes one that the last has made.

### With or without a crafting table

A recipe that fits into the 2×2 grid of the inventory is crafted there. No screen opens.

A larger one needs a crafting table:

- The nearest one is used that the player sees and reaches from where they stand, 4.5 blocks from the eyes in survival mode.
- When there is none, the player [walks to where they reach one](README.md#getting-within-reach), to the one with the shortest way. Those up to 32 blocks away count.
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is open while the player crafts, and closes at the end.

### One craft at a time

For each craft, the server lays out the recipe, and the player takes out what it makes. Only when the server says that this and what is left in the grid are in the inventory, the next one follows.

When there is no room for what one craft makes, the server lays out as many crafts as the materials and the slots of the grid allow. That empties slots of the inventory. The player takes out at once as many as are still to be made and have room then, with what they leave and with the materials that come back. So 124 snowballs in a full inventory become snow blocks. When there is no room for even one that way, it stops.

A craft takes 4 game ticks. A call takes 2 more, and with a crafting table 5. With a server that is far away, each craft takes two round trips.

### Something in the way

It waits, for at most 3 seconds in all, while:

- the player has a screen open
- a mob is in front of the crafting table
- the player uses an item, such as a shield, when it takes a crafting table

When the player opens a screen halfway:

- With their inventory or the chat, the craft that has begun is finished, and the next one waits. If the player holds something with the mouse, it is only finished once they have put that away.
- With something else that holds items, such as a chest, the craft that has begun ends in `NOT_CRAFTED`. The server ignores the grid of the inventory from then on.

### Ending

When it ends for any reason:

- The crafting table closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- What is still in the grid goes back into the inventory, such as the materials of a craft that has begun. The exceptions are under [Limits](#limits).
- The mouse stays free if it was, and the keyboard input comes back. Only when the crafting table is closed by the player or is gone, the game takes the mouse, as in vanilla.

## Limits

- **Special recipes** are not in the recipe book, so they cannot be crafted: firework stars, firework rockets with a star or with more than one gunpowder, copies of a banner or a book, repairs. [anvil](anvil.md) and [grindstone](grindstone.md) repair.
- **What takes a furnace**, such as charcoal or iron ingots from raw iron, is made with [smelt](smelt.md).
- **Leather armor** is not dyed, because that makes no new item.
- **Bundles and shulker boxes** are dyed one at a time, and only while the player carries none that has the new color already: the server could take that one, of which nothing comes out. Otherwise it is refused.
- **Copies of a map** take eight empty maps, because the recipe book always lays out that many.
- **A full inventory** in which the materials leave too few slots empty stops it before anything would fall on the ground, also what a recipe leaves, such as the bottles of a honey block. What was made until then is kept, and the error says how much.
- **An item on the ground**: if the player picks something up in the moment when the server crafts, a part of what comes out, or of what the recipe leaves, can fall on the ground. With a full inventory, so can a part of the materials, when what the player picks up takes the slots that these have left empty. The error says what and how much. But when the call is stopped before that craft is done, by the pause key or a closed crafting table for example, what was made or laid out can fall on the ground without the reply saying so.
- **When the player dies or leaves the world**, what is in the grid at that moment falls on the ground, as in vanilla.
- **When the player opens a chest halfway**, what is in the grid of the inventory stays there. It comes back with the next call once the chest is closed, whatever that is to make, or when the player opens and closes their inventory.
- **When it is stopped in the middle of a craft**, by the pause key for example, the server may have done that one or not. It does not count as made, but the error ends with `the server may have made 4 more, which get_status shows`. `carry` of the next craft, or [get_status](get_status.md), shows what is there.

## Errors

- `INVALID_ARGUMENT`
  - `item` is missing or not a text, or `count` is not a whole number from 1 to 64.
  - There is no such item.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while crafting.
- `NO_RECIPE`: the recipe book has no recipe for the item. It is not unlocked, there is none, or it is one for a furnace, which the reason says. The hint tells what unlocks a recipe.
- `NO_ITEM`: the player does not carry enough; the reason lists what is needed.
- `CANNOT_REACH`: the recipe needs a crafting table, and there is none within 32 blocks, or the player does not [get within reach](README.md#getting-within-reach) of one.
- `NOT_ALLOWED`
  - A bundle or shulker box is to be dyed, and the player carries one of that color already, or wants more than one.
  - The player is in spectator mode.
- `NOT_CRAFTED`; the reason ends with how many are made, if any, and how many more may be
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the crafting table.
  - The crafting table did not open, or it was closed too early.
  - The player opened something else halfway, such as a chest.
  - There is no room in the inventory.
  - The player picked something up meanwhile, and there is no room any more for a part of what the server made. It falls on the ground, and counts as made.
  - The server took back what was made, or did not answer. For that it waits 5 seconds in all, and one more for each craft.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while crafting.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while crafting.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### CraftGameTest

On a platform at y=250, with nearly every reply exactly as expected. What the player carries is compared on the server and on the client.

Crafted:

- Planks from a log, which unlocks them, with a `count` that is not a whole number of crafts and with some planks from before, and then sticks without a `count`. No screen opens, and the mouse stays free.
- A wooden pickaxe at a crafting table, with the mouse in the game and with the mouse free. The screen closes, the mouse stays as it was, and the keyboard input is back.
- The same while the player sneaks with dirt in hand. The dirt is not placed.
- Two cakes. The six empty buckets are back in the inventory.
- Copies of a map, with eight empty maps.
- Four smithing templates out of one, in two crafts.
- One of two blue bundles, dyed red.
- Planks in creative mode.

Not crafted, and nothing is used up:

- `NO_ITEM`: two pickaxes with planks and sticks for one, and renamed sticks that do not count.
- `NO_ITEM`: leather boots and a red bundle, with only the same item and red dye.
- `NO_RECIPE`: a torch that is not unlocked, and charcoal, which takes a furnace.
- `INVALID_ARGUMENT`: an item that does not exist, one that is not written as an id, and a `count` of 0 and 65.
- `CANNOT_REACH`: no crafting table, and one behind a wall without a way around. To one that is out of reach, and around a wall, the player walks, and crafts there.
- `NOT_ALLOWED`: a red bundle out of a blue one with another red one there, two red bundles at once, and anything in spectator mode.

Waiting and stopping:

- With a full inventory it stops after the first craft. The log for the second one is back.
- With a full inventory in which the materials leave slots empty, it makes everything: 31 snow blocks out of 124 snowballs, the planks of three logs, and two honey blocks with their empty bottles. Of the same three logs, it makes nothing when one would be left.
- The same with 6 swords at the feet of the player, who picks up 4 of them: the error says that 60 snowballs fall on the ground.
- With room for a honey block but not for its empty bottles, it makes nothing.
- When the client sees only a part of what is laid out at first, a honey block is made and its empty bottles are back all the same, and planks find room where their log was.
- When the player picks up planks or dirt before or in the moment when the server crafts, the reply says what falls on the ground, and that is what lies there: two of four planks, the bottles of a honey block, or a pickaxe at a crafting table.
- Behind a villager it gives up after 3 seconds. When they go away before that, the pickaxe is made, and so it is from beside the villager, where the hint says to go. Of two crafting tables, it uses the nearer one.
- While the inventory is open it waits. When it stays open, it gives up after 3 seconds.
- When the player opens the chat halfway, the empty bottles of the honey blocks are back in the inventory.
- When the player opens a chest halfway it stops, and the chest stays open. The next call works and makes no more than it says, and nothing is lost. The same with a single log, which the next call makes into planks.
- While the player holds up a shield it gives up after 3 seconds.
- Pressing B while the crafting table is open stops it, and so does closing the screen. The planks that are not slabs yet are back, and there are as many slabs as the reply says, with those that the server may have made. Holding B does not resume.
- When the server does not open the crafting table, takes the planks back or does not answer, the reply says so.

The pause key, at a crafting table that the player opened:

- B does nothing while the player types into the search field of the recipe book.
- Otherwise it pauses, and pressing it again does not resume.
- It also pauses when the key is a mouse button.

### Not checked in the game

- An item with several recipes. How it chooses is a rule of its own in `RecipeTest`.
