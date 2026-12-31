# order_pet

Has a pet of the player sit down or get up, and answers when the server has shown that it does. It takes the nearest one that does not do so yet. When that one is too far away or behind something, the player first [walks to where they reach it](README.md#getting-within-reach).

In vanilla (`TamableAnimal`), a pet that sits stays where it is and does not fight. One that stands follows its owner, and when it is 12 blocks away or more it teleports to them. So one that is to stay at home, or out of a cave with lava, has to sit.

## Arguments

| Name | Meaning |
|---|---|
| `entity` | The kind of pet: `wolf`, `cat` or `parrot`. `minecraft:` in front may be left out |
| `state` | `sit` or `stand` |

Vanilla has one click for both, which changes the order into the other one. The AI has to say which one it wants, so that the same call made twice changes nothing more.

## Reply

```
OK pet=wolf pos=12,64,5 state=sit more=2
OK pet=wolf pos=12,64,5 state=sit changed=false
```

| Key | Meaning |
|---|---|
| `pet` | The kind of pet |
| `pos` | Where it is now. With `changed=false`, where the nearest one is |
| `state` | What it does now, as the server has shown it |
| `more` | How many others of the player's own of that kind, up to 64 blocks away, do not do so yet. Left out when there is none |
| `changed` | `false` when all of the player's own of that kind that are near did so already, and nothing was clicked; left out otherwise |
| `you` | Where the player is now, when they had to walk |

[get_surroundings](get_surroundings.md#tame-animals) and [find_mobs](find_mobs.md) list the player's own pets, and which of them sit.

## How it tells them

- The player looks at the pet, clicks on it and stands still. A young one is told like a grown one.
- **In hand** they have nothing, or a tool such as a pickaxe. Vanilla does something else with much that a player may hold: food heals the pet or lets it have young ones, dye colors its collar, a wolf puts on armor, a cookie kills a parrot, and shears cut its lead. With a full inventory and no tool in it, the call is refused before anything happens.
- **The server tells only whether a pet sits**, and not what it was told (vanilla `TamableAnimal.orderedToSit`). As a rule that is the same. When it is not, the first click changes the order without anything to be seen, so the player clicks once more. Two examples: a cat that sat down on a chest by itself, and a dog that was told to sit in water and has not come out yet.
- **After the player was hurt** by a mob, a pet beside them does not sit down for 5 seconds (vanilla `SitWhenOrderedToGoal.canUse`). So the player waits 6 seconds for it to sit down, and 1 second for it to get up.
- While something is in the way, or the player uses an item, it waits for at most 3 seconds.

## Which one

- Only pets of the player's own. Those of others obey only their owner.
- **On dry ground**: in water, in the air and in a boat a pet does not sit down. A parrot in the air does not listen at all.
- One whose lead the player holds is left alone, because the click would take the lead off.

## Limits

- **One at a time.** `more` says how many others there are; the same call takes the next one.
- **A cat that sat down by itself**, as on a chest, a bed or a furnace that burns, counts as one that sits, although it gets up again when it likes. Nobody can see the difference.
- A pet gets up by itself when it is hurt.
- **A parrot flies most of the time**, and the call is refused then. Measured with 12 of them for 30 seconds each: 65 % of the time in the air, up to 11 seconds at a stretch. The same call works once it has landed.
- **Pets that crowd together** can stand in front of each other, and then the answer is `CANNOT_REACH`.
- **A parrot on the player's shoulder** is no animal in the world, so no list shows it, and it takes no order.
- When a pet that did nothing after the first click has gone where the player does not reach it, the player goes after it and begins anew. It can then be told to do the opposite, which the reply shows as a pet that did not obey.

## Errors

- `INVALID_ARGUMENT`
  - `entity` or `state` is missing or not a text.
  - No pet of that kind sits down, such as a horse, or there is no such kind. The hint names those that do.
  - `state` is something else.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - None of the kind is near.
  - The player does not [get within reach](README.md#getting-within-reach) of any.
- `NOT_ALLOWED`
  - None of those near can be told now. The reason counts them by why: not tame, somebody else's, in water, on a lead.
  - The player carries nothing that is safe to click with, and has no empty slot.
  - The player is in spectator mode.
- `NOT_ORDERED`
  - The pet did not do so after two clicks. The order that it has is the same as before.
  - The pet died or went away meanwhile.
  - The player used an item, or something was in the way, for 3 seconds.
  - The player respawned or changed dimension before the server showed it, or the AI cancelled the call.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile. When there was a click that the server had not confirmed yet, the reason says so: the pet can still do as it was told.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### PetGameTest

The pets do nothing by themselves but to sit down and to get up as vanilla has them do when they are told.

- A wolf, a cat and a parrot sit down and get up. The third call has `changed=false`, and changes nothing on the server either.
- With two wolves, the nearest sits down first with `more=1`, then the other one, and then the reply has `changed=false`.
- To a wolf 6 blocks away the player walks.
- With an inventory full of beef, a hurt wolf is not told, and the hint is to make room. With a pickaxe in place of one stack it sits down, and all of the beef is still there. So it is with beef in hand and empty slots.
- A cat that sits without having been told to gets up.
- A wolf sits down although a mob has just hurt the player.
- `NOT_ALLOWED`: somebody else's wolf, a wild one, one on the player's lead, and one in water, which gets up there all the same.
- `INVALID_ARGUMENT`: a horse.
- `NOT_ORDERED`: the server allows no click.
- Pressing B while the server has not answered: the reason says that there was a click.

### Not checked in the game

- A pet in a boat, and one that dies meanwhile.
- Pets that follow the player as they like. That was only tried out: 12 times with 3 wolves and 2 cats that had just come to the player. 76 of 84 calls to sit worked, and the others were `CANNOT_REACH`, nearly always because of the crowd. All 84 calls to get up worked.
