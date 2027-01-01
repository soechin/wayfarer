# brew

Uses a brewing stand within reach: takes out what is in it, puts in up to three bottles, what to brew them with and blaze powder when there is no fuel, and answers while it brews. An event tells the AI when it is done.

## Arguments

| Name | Meaning |
|---|---|
| `x`, `y`, `z` | Position of the brewing stand, as whole numbers |
| `ingredient` | Id of the item to brew with: `nether_wart`, `magma_cream`. `minecraft:` in front may be left out, also below. Left out: nothing is put in |
| `bottles` | Which bottles to put in: `potion[water]`, `potion[awkward]`, `splash_potion[healing]`. This is the name that [eat](eat.md) uses. `potion` alone is enough when the player carries only one kind that the ingredient changes, counting what comes out of the brewing stand. Needed with `ingredient`, and only then |

What the call does depends on what is given:

| Given | The brewing stand is brewing | It is not |
|---|---|---|
| only the position | Tells what it brews | Takes out everything but the fuel |
| `ingredient` and `bottles` | Is refused | Takes out everything but the fuel, then puts in the bottles and one of the ingredient |

What has just come out can go in again in the same call: awkward potions that are done become potions of fire resistance with `ingredient=magma_cream bottles=potion[awkward]`.

## Reply

```
OK fuel_added=blaze_powder:1 brewing=potion[water]:3 ingredient=nether_wart:1 makes=potion[awkward]:3 fuel=19
```

```
OK took=potion[fire_resistance]:3 brewing=none fuel=18
```

| Key | Meaning |
|---|---|
| `took` | What came out, each with how many; left out when nothing did |
| `fuel_added` | The blaze powder that was put in as fuel; left out when none was. `fuel` alone does not tell, because it is used up at once |
| `brewing` | The bottles that are changing now, or `none` |
| `bottles` | Bottles that are in it without changing; left out when there are none |
| `ingredient` | What they are brewed with, and how many of it lie there |
| `makes` | What the bottles become. Those that the ingredient does not change stay as they are |
| `fuel` | For how many more brews there is fuel |

## Events

The call does not wait for the brewing stand, and no reply says how long it still takes, so that the AI does something else meanwhile. When it has ended, the next success of any tool says so, see [Events](README.md#events):

```
brew_done pos=1,64,-3 made=potion[awkward]:3
brew_stopped pos=1,64,-3 brewing=potion[water]:3 ingredient=nether_wart reason=gone hint="go to pos= with goto, then call get_surroundings to see whether what was in it lies there"
```

| Event | When |
|---|---|
| `brew_done` | The bottles are done, and still in the brewing stand |
| `brew_stopped` | There is no brewing stand any more (`reason=gone`), or something was taken out of it, so that it stopped (`reason=taken`). The `hint` says what to do |

- The player hears a brewing stand that is done from less than 64 blocks away. That is what `brew_done` goes by. When it is not heard within 5 seconds after its time, something was taken out.
- Further away, or once the player has been there meanwhile, the end is reckoned.
- Each brewing stand has one event at most. Using it again with `brew` drops what there was to tell, because the reply says how it is. After an error that moved nothing, it is still told.
- Only brewing stands that `brew` has opened are followed, also one that was busy. Leaving the world ends that.

## How it uses the brewing stand

### Which brewing stand

- The one at the position. The player reaches it up to 4.5 blocks from the eyes in survival mode, with nothing in front. When they do not from where they stand, they first [walk to where they do](README.md#getting-within-reach).
- It does not place one.
- The player looks at it and clicks on it. They do not sneak meanwhile, because then they would place what is in their hand.
- Its screen is open until the server has begun to brew, or has had time to object, and closes then.

### What it brews

- What each ingredient makes is a table in the mod, because the server does not send it. A game test compares it with the recipes of the game.
- Bottles that the ingredient does not change are refused, and the reason names those that it does change:

  ```
  ERR NO_RECIPE | golden_carrot does not change potion[water]; it changes potion[awkward] | hint=name bottles that it changes, or another ingredient
  ```

- Nearly every potion begins with `nether_wart` and `potion[water]`, which makes `potion[awkward]`. The description says so in two sentences, because most other ingredients turn water into `potion[mundane]`, which is good for nothing, and are used up by then.
- [use](use.md) with a `glass_bottle` on water gives `potion[water]`. This tool does not fill bottles.
- [get_status](get_status.md) tells which potion it is with `kind=`. When there are no bottles as the AI has named, the reason lists which ones the player carries, and apart from them those that stay in the brewing stand:

  ```
  ERR NO_ITEM | you carry no potion[healing]; you carry potion[water]:1; the brewing_stand still holds potion[awkward]:1 | hint=name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water
  ```

All of this is vanilla:

- A brew takes 20 seconds, for one bottle as for three, and uses up one of the ingredient.
- A blaze powder is enough for 20 brews. It is used up as soon as it is in the brewing stand and there is no other fuel.

### All or nothing

When something does not work out, nothing is moved at all:

- no such bottles, no ingredient, or no fuel and no blaze powder
- no room in the inventory for what comes out
- it is still brewing

With fewer than three bottles it brews those that there are.

### What it uses up

- Fuel only when there is none, and one blaze powder then, which the reply tells as `fuel_added`. To brew with blaze powder in a brewing stand without fuel takes two.
- Renamed potions, ingredients and blaze powder are left alone, and so is what is in the off hand.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- a mob is in front of the brewing stand
- the player uses an item, such as a shield

### Ending

When it ends for any reason:

- The brewing stand closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- All items are moved in a single tick, so they are either all where they were or all where they belong.
- When it ends after that and before the server has confirmed it, the reason says what was moved:

  ```
  ERR PAUSED | the user paused you while using the brewing_stand at 1,64,-3; before that you put in potion[water]:3,nether_wart:1 and blaze_powder:1 as fuel, which the server has not confirmed | hint=call get_status until it no longer says paused=true, then go on
  ```

- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Out of hearing**, the events are reckoned: a brewing stand from which something was taken out counts as done.
- **Far away or in another dimension a brewing stand stands still**, as in vanilla, and so does the reckoning. The event comes after the player is back. Near the edge of the simulation distance, it can be done earlier than the AI hears.
- **When someone takes out only some of the bottles**, `made` still counts them.
- **Data packs**: recipes that one adds or changes are not known. The tool refuses new ones.
- **A full inventory** stops it before anything is moved, even if putting something in would make room.
- **Three bottles at most**, all of the same kind, and one ingredient. That is one brew.
- **A hopper** that puts something in while the tool takes out what is done can make it say that the server put the items back.

## Errors

- `INVALID_ARGUMENT`
  - `x`, `y` or `z` is missing or not a whole number, or `ingredient` or `bottles` is not a text.
  - There is only one of `ingredient` and `bottles`.
  - There is no such item.
  - `bottles` does not say which potion, and there are several kinds that the ingredient changes. The reason names them, and says which the player carries and which are in the brewing stand.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while using the brewing stand.
- `CANNOT_REACH`: the player does not [get within reach](README.md#getting-within-reach), something is in front of it from everywhere near, or there is no brewing stand.
- `NO_RECIPE`: nothing is brewed with the ingredient, or it does not change the bottles.
- `NO_ITEM`: the player does not have the bottles or the ingredient, also not in the brewing stand, or the brewing stand has no fuel and they carry no blaze powder.
- `NOT_ALLOWED`
  - It is still brewing; the reason says what.
  - The player is in spectator mode.
- `NOT_BREWED`
  - For 3 seconds the player had a screen open or was using an item, or something was in front of the brewing stand.
  - The brewing stand did not open within 5 seconds, or it was closed too early.
  - There is no room in the inventory.
  - The server put the items back.
  - It did not begin to brew within 5 seconds. The reason says what was moved, which may still be in it.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while using the brewing stand.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while using the brewing stand.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### BrewGameTest

With every reply exactly as expected. What the player carries is compared on the server and on the client.

Numbers from vanilla:

- Every bottle becomes the same as on the server with every ingredient, or stays as it is. Only blaze powder is a fuel.

Brewed:

- Three bottles that `use` has just filled at water, with nether wart.
- Three of four bottles of water with nether wart, and what comes out again with magma cream, in one call. The screen closes, the mouse stays free, and the keyboard input is back. The potions of fire resistance are taken out.
- A potion of healing with gunpowder, next to a renamed one and renamed blaze powder, which are left alone.
- An awkward potion with blaze powder in a brewing stand without fuel, which takes two.
- An awkward potion in a brewing stand in which sugar lies. The sugar comes out.
- Two bottles and spider eyes come out of a brewing stand without fuel.

Events:

- `brew_done` comes when three bottles are done, and they are then in the brewing stand.
- When the nether wart is taken out, `brew_stopped` comes with `taken`, and when the brewing stand is removed, with `gone`.
- While the player is 1000 blocks away there is none. 80 blocks above the brewing stand, where they do not hear it, `brew_done` comes.

Not brewed, and nothing is moved:

- `NO_ITEM`: no such bottles, with another potion in the brewing stand and one that the player carries; no ingredient, no fuel, and only one blaze powder to brew with.
- `NO_RECIPE`: dirt, water with a golden carrot, and an empty bottle.
- `INVALID_ARGUMENT`: two kinds of potions with only `potion`, items that do not exist, and one of `ingredient` and `bottles` without the other.
- `NOT_ALLOWED`: while it brews, and spectator mode.
- `NOT_BREWED`: a full inventory.
- `CANNOT_REACH`: no brewing stand. To one that is out of reach or behind glass the player walks.

Stopping:

- When the server does not open the brewing stand, puts the items back, or does not answer, the reply says so.
- When the server hears of the clicks half a second late, the tool waits for it.
- Pressing B while the brewing stand is open stops it, tried 0 to 5 ticks after it opened. The items are either all in the inventory or all in the brewing stand, and the reply says which. When they are in the brewing stand, `brew_done` still comes.

### Not checked in the game

- Waiting for something in the way, and a brewing stand that the player closes. Opening and closing it is shared with the crafting table, see [craft](craft.md#craftgametest).
- Splash and lingering potions one by one. They are in the table that is compared.
