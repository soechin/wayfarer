# smelt

Uses a furnace, blast furnace or smoker within reach: takes out what is done, puts in what is to be smelted with just enough fuel, and answers while it burns. An event tells the AI when it is done.

All three are used in the same way, and this page calls each of them a furnace.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the furnace, as whole numbers |
| `item` | Id of the item to put in: `raw_iron`, `beef`. `minecraft:` in front may be left out. Left out: nothing is put in |
| `count` | Whole number from 1 to 64: how many to put in; 1 when left out. Only together with `item` |
| `fuel` | Id of the item to burn: `coal`, `oak_planks`. Not needed when the furnace has enough |

What the call does depends on what is given:

| Given | What it does |
|---|---|
| only the position | Takes out what is done |
| `item`, and `fuel` if needed | Takes out what is done, then puts in more |
| only `fuel` | Takes out what is done, and adds fuel for what is still in there |

## Reply

```
OK fuel_added=2 smelting=raw_iron left=13
```

```
OK took=iron_ingot n=13 carry=13 smelting=none
```

| Key | Meaning |
|---|---|
| `took` | What was done and is taken out; left out when nothing was |
| `n` | How many of it |
| `carry` | How many of it the player carries now, with those they had before |
| `fuel_back` | What was taken out of the place for the fuel: another fuel, or the empty bucket of lava |
| `fuel_added` | How many of `fuel` were put in; left out when none were |
| `smelting` | What is being smelted, or `none` |
| `done` | How many got done after the rest was taken out, and are still in the furnace; left out when none did |
| `left` | How many of it are not done yet |
| `fuel_for` | For how many of them there is fuel, with a `hint` to add some; left out when there is enough for all |

## Events

The call does not wait for the furnace, and no reply says how long it still takes, so that the AI does something else meanwhile. When it has ended, the next success of any tool says so, see [Events](README.md#events):

```
smelt_done pos=1,64,-3 smelted=raw_iron n=13
smelt_stopped pos=1,64,-3 smelting=raw_iron made=4 left=9 reason=went_out hint="call smelt at pos= with fuel to go on"
```

| Event | When |
|---|---|
| `smelt_done` | Everything in the furnace is done |
| `smelt_stopped` | The furnace went out before that (`reason=went_out`), or there is no furnace any more (`reason=gone`). The `hint` says what to do |

- `smelted` and `smelting` name what was put in, not what comes out, which the game only knows for recipes in the recipe book.
- `n` and `made` include what was done before and is still in the furnace.
- Nothing is told on the way there.
- Each furnace has one event at most. Using it again with `smelt` drops what there was to tell, because the reply says how it is. After an error that moved nothing, it is still told.
- Only furnaces that `smelt` has opened are followed, also one that was busy. Leaving the world ends that.

## How it uses the furnace

### Which furnace

| Block | What it takes | Time for each item |
|---|---|---|
| `furnace` | Everything that can be smelted | 10 seconds |
| `blast_furnace` | Ores, ancient debris, raw metal, and tools and armor of iron, gold and copper | 5 seconds |
| `smoker` | Food and kelp | 5 seconds |

What a kind takes comes from the recipes of the server. For anything else, the error names the kinds that do take it:

```
ERR NO_RECIPE | a blast_furnace does not smelt beef, but a furnace or a smoker does | hint=name the position of one that does, or place one with place_block
```

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- A furnace makes one item after the other. Many items are done sooner in several furnaces, with one call for each. One coal is enough for 8, and each furnace needs fuel of its own. Whether to split them is up to the AI: the tool does not split anything by itself.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is open until the server has had time to object, and closes then. When the fuel is just being lit, it closes a tick later: the server tells first that the fuel is gone, and then that it burns.

### All or nothing

When something does not work out, nothing is moved at all:

- too little to smelt, or too little fuel
- no room in the furnace, or in the inventory for what comes out
- something else is still being smelted

### Fuel

- The AI chooses the fuel, and the tool counts how many it takes. It adds what is missing for everything in the furnace, and no more.
- What still burns and what lies in the furnace are counted in.
- In a blast furnace and a smoker a fuel burns half as long, which is enough for as many items. Only carpets, whose time vanilla rounds down, are enough for fewer: each item takes 4 of them there, and 3 in a plain furnace.
- Another fuel in the furnace is burned first if it is enough. If not, it comes back into the inventory, and `fuel` takes its place.

With too little fuel, or without any, the error lists what the player carries and for how many items each is enough:

```
ERR NO_ITEM | 9 raw_iron take 2 coal more, and you carry 1; you carry the fuels coal n=1 (for 8), oak_planks n=6 (for 9) | hint=use another fuel, or get more fuel first, or smelt fewer
```

### What it uses up

- It takes from as many stacks as needed.
- Damaged, enchanted and renamed items are left alone, and so is what is in the off hand or worn.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the furnace
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The furnace closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- All items are moved in a single tick, so they are either all where they were or all where they belong.
- When it ends after that and before the server has confirmed it, the reason says what was moved:

  ```
  ERR PAUSED | the user paused you while using the furnace at 1,64,-3; before that you took out 3 iron_ingot and put in 7 raw_iron and 1 coal as fuel, which the server has not confirmed | hint=call get_status until it no longer says paused=true, then go on
  ```

- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Events are reckoned.** The server only says what is in a furnace while it is open. From afar the player just sees whether it burns, so what another player puts in or takes out is not noticed.
- **Far away or in another dimension a furnace stands still**, as in vanilla, and so does the reckoning. The event comes after the player is back. Near the edge of the simulation distance, a furnace can be done earlier than the AI hears.
- **Data packs**: a fuel that one adds is not known as a fuel, and all recipes and fuels are taken to be as fast as in vanilla.
- **A full inventory** stops it before anything is moved, even if putting something in would make room.
- **A furnace that burns with nothing in it** or with the last item nearly done, may get one fuel more than it needs, because it burns for nothing until the server hears of the new items.
- **When the server is slow or hangs**, an event can come some seconds early, and a furnace that is not lit yet can count as gone out. Calling `smelt` again tells how it is.
- **Renamed items in the furnace**, which only a player or another mod puts there, are taken for plain ones. Adding the same item then swaps them, and the reply counts them wrong.
- **When the server puts items back late**, more slowly than it opened the furnace, the reply is `OK` although they are back.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `item` or `fuel` is not a text.
  - `count` is not a whole number from 1 to 64, or there is no `item` with it.
  - There is no such item.
  - `fuel` does not burn.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the furnace.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no furnace.
- `NO_RECIPE`: this kind of furnace does not smelt the item. If another kind does, the reason names it.
- `NO_ITEM`: the player carries too little of the item or of the fuel, or the furnace needs fuel and none was given.
- `NOT_ALLOWED`
  - Something else is still being smelted; the reason says what, and whether it lacks fuel.
  - The items or the fuel do not fit into the furnace, such as two swords at once.
  - The player is in spectator mode.
- `NOT_SMELTED`; the reason also says what was moved, if anything was and the server has not put it back
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the furnace.
  - The furnace did not open within 5 seconds, or it was closed too early.
  - There is no room in the inventory.
  - The server put the items back.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the furnace.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the furnace.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### SmeltGameTest

On a platform at y=250, with nearly every reply exactly as expected. What the player carries is compared on the server and on the client.

Numbers from vanilla:

- Every item burns as long as on the server in each of the three kinds, or not at all.
- Every recipe takes 10 seconds in a furnace, and 5 seconds in a blast furnace or a smoker, with every fuel.

Smelted:

- 13 raw iron with coal, of which two are used. The screen closes, the mouse stays free, and the keyboard input is back.
- Raw iron without a `count`, and another one without `fuel` while the first still burns. `smelt_done` comes, and the ingots are taken out.
- Raw copper and logs that lie in several stacks.
- Beef in a furnace with planks as fuel, which come back.
- Beef with a lava bucket. The empty bucket comes back.
- Beef with coal and with a lava bucket, where the client hears a tick later that the fuel burns than that it is gone. The reply knows that there is fuel, and `smelt_done` comes.
- Raw iron with a renamed stack in front of it, which is left alone.
- Raw iron in a blast furnace with coal, of which 9 items use two.
- Raw iron in a blast furnace and beef in a smoker, two of each. `smelt_done` comes in less than the time of a plain furnace, and both are done then. The smoker burns 7 carpets, where a furnace would need 6.

Events:

- While the player is far away there is none. After they are back, `smelt_done` comes.
- A furnace that goes out after one of two items gives `smelt_stopped` with `went_out`, also after a call that ends in an error. With only `fuel` it goes on.
- A furnace that is removed gives `smelt_stopped` with `gone`.
- A blast furnace that goes out after two of three items says so, in the time in which a plain one makes one.

Not smelted, and nothing is moved:

- `NO_ITEM`: raw iron that is renamed, and a damaged tool as fuel, which both do not count.
- `NO_ITEM`: too little fuel.
- `NOT_ALLOWED`: something else in the furnace, and spectator mode.
- `NOT_SMELTED`: a full inventory.
- `CANNOT_REACH`: no furnace, and a campfire. To one that is out of reach or behind glass the player walks.
- `NO_RECIPE`: dirt, beef and a log in a blast furnace, and raw iron in a smoker.
- `INVALID_ARGUMENT`: dirt as fuel, an item and a fuel that do not exist, a `count` without `item`, and a `count` of 0 and 65.

Stopping:

- When the server does not open the furnace, or puts the items back, the reply says so.
- Pressing B while the furnace is open stops it, tried 0 to 3 ticks after it opened, and once each in a blast furnace and a smoker. The items are either all in the inventory or all in the furnace, and the reply says that they were put in only when they are.

### Not checked in the game

- Waiting for something in the way, and a furnace that the player closes. Opening and closing it is shared with the crafting table, see [craft](craft.md#craftgametest).
- How the fuel is counted in all cases, and how an error names what was taken out. Those are rules of their own in `OrderTest`.
