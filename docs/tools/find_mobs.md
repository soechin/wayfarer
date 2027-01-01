# find_mobs

Where the nearest mobs of the kinds are that the AI names, up to 128 blocks away. [get_surroundings](get_surroundings.md#mobs) lists every kind, but monsters and villagers only within 16 blocks, and animals within 64.

But for those of a spawner, monsters appear only 24 blocks and more away from a player (vanilla `NaturalSpawner.MIN_SPAWN_DISTANCE`). So whether there are slimes in a room built for them cannot be seen from beside it: as long as the player is that near, no more appear there. From farther away this tool tells it.

## Arguments

| Name | Meaning |
|---|---|
| `mobs` | Ids of 1 to 8 kinds of mobs, separated by commas: `slime,enderman`. `minecraft:` in front may be left out |

- Monsters, animals, villagers, golems and fish are all mobs. Players, armor stands, boats and items are not.
- `villager` stands for those of every profession, and `wolf` for wild and tame ones. What stands in brackets in a reply is no part of the id.
- A kind that is named twice counts once.

## Reply

```
OK pos=13,64,0 r=128
- slime n=3 pos=-9,28,-44 dir=nw dist=61 others=-4,28,-46;-12,28,-42
- villager[farmer] pos=70,65,31 dir=se dist=65
not_found mobs=enderman
```

| Part | Meaning |
|---|---|
| `pos` | Block position of the player's feet |
| `r` | [How far it has looked](#how-far-it-looks), in blocks |
| `partly_loaded` | `true` when the game has not loaded all of that area, so there can be more, with a `hint` to look again; left out otherwise |
| a line with `-` | One for each kind that it found, nearest first, with the same parts as in [get_surroundings](get_surroundings.md#lines). Villagers have one for each profession, and [tame animals](get_surroundings.md#tame-animals) stand apart from the wild ones |
| `not_found` | The kinds of which it found none, in the order in which they were named; left out when there is something of each |

- Mobs behind rock and in caves are found as well. How to get there is up to [goto](goto.md).
- The distance is from the player to the mob in a straight line, including up and down.
- Mobs move. What the reply says is so at that moment.

## How far it looks

128 blocks, because that is how far away there are monsters: vanilla takes them away beyond that (`Mob.checkDespawn`). It looks less far when the game knows less, so what it does not find within `r` is not there:

- The server tells the client of a mob only up to a distance that depends on its kind (`EntityType.clientTrackingRange`). That is 64 blocks for fish, 80 for bats and dolphins, and 128 or more for every other mob. The kind with the shortest one decides for the whole call.
- It is never more than the view distance: with 6 chunks, `r` is 96. The shorter one of the player's setting and the server's counts.

What `r` does not show:

- When the owner of a world that is open to the LAN has set Entity Distance below 100 % in the video settings, or the server has a lower `entity-broadcast-range-percentage`, the client is told of mobs less far away. It does not know of that setting.

## Errors

- `INVALID_ARGUMENT`
  - `mobs` is missing or not a text, or has no id in it.
  - There are more than 8 kinds.
  - There is no kind of mob with one of the ids; the reason names all of them. Nothing is searched then, so that a wrong id is not taken for a mob that is not there. For another player, the hint names [get_surroundings](get_surroundings.md#players).
- `NOT_IN_WORLD`: outside a world.
- `PAUSED`: while paused.
- `TIMEOUT`: the game is busy.

## Tests

### FindMobsGameTest

- On the title screen the reply is exactly the `NOT_IN_WORLD` error.
- At y=250, with a view distance of 8 chunks, the whole reply is exactly as expected:
  - Listed: a slime behind a wall of stone, another one exactly 128 blocks away, a farmer, and a villager without a profession.
  - Not found: a husk that is 100 blocks to the side and 90 below, so 135 in a straight line, which the game knows of; and an enderman.
- For `cod`, `r` is 64.
- `INVALID_ARGUMENT`: a misspelled id, a player and a boat, together with a cow.
- With a view distance of 4 chunks, `r` is 64, and the farther slime is not listed.
- Without one of the chunks, the reply has `partly_loaded=true`.
- Of every kind of entity in the game, the tool knows whether it is a mob.

### PetGameTest

- Wild wolves, the player's own ones and somebody else's have a line each.

### Not checked in the game

- More than 8 kinds, and no id at all. Unit tests check them.
- The settings of a server or of another player's world.
