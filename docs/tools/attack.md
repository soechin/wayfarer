# attack

Kills a mob of a kind, in defense or for food, and answers when it is dead and nothing else is after the player.

## Arguments

| Name | Meaning |
|---|---|
| `entity` | Kind of mob: `zombie`, `cow`. `minecraft:` in front may be left out |
| `anyway` | `true` to fight even if that would likely kill the player; `false` when left out |

## Reply

```
OK killed=zombie n=2 pos=84,68,-17 also=spider with=stone_sword health=17
```

| Key | Meaning |
|---|---|
| `killed` | The kind that was asked for |
| `n` | How many of it were killed; left out when it is one |
| `pos` | Where the last one of it died. What it dropped lies there |
| `also` | Other kinds that attacked the player meanwhile and were killed; left out when there are none |
| `with` | What is in hand now, `none` for the bare hand |
| `health` | The health that is left |

## How it fights

When a mob attacks during another tool or between two calls, the player [fights back by themselves](README.md#fighting-back) in the same way.

The player stands still, looks at the mob and hits it as soon as it is in reach.

- In vanilla every hit that counts pushes a mob away, however little it hurts, and the player reaches farther than most mobs. A hit counts again after 10 game ticks. So one hit each time keeps a mob off until it is dead.
- Several are hit by turns.
- Animals do not hit back, so the player waits for the full charge, which takes the fewest hits. Grown ones come before young ones.
- A mob of that kind that is after the player is waited for, for at most 10 seconds.
- Mobs of other kinds that attack the player are fought, too. They are waited for when they are within 8 blocks and do not shoot.
- A player who leans out over a drop, as to place a block there, first steps back.
- While the player has a screen open or uses an item, it waits, for at most 3 seconds.

Measured in the game on normal difficulty, without armor, 6 to 10 fights each:

| Mob | Health it cost |
|---|---|
| Zombie, also a young one, two at once or with a wall behind it; vindicator; piglin; piglin brute | 0, even with a bare hand |
| 4 zombies | 0, once 3 |
| 8 zombies | 0 to 18 |
| Spider | 0 or 2 |
| Creeper | 7; 15 with a wall behind it |
| Enderman | 0 to 14 with a stone sword, 56 to 63 with a bare hand |
| Hoglin | 11 to 23 with a stone or an iron sword |
| Zombie that comes down a stairway one block wide | 0 with a stone sword, 12 to 15 with a stone pickaxe, 27 to 30 with a bare hand |

On easy and hard, only what one hit costs was different.

### The weapon

It takes what kills the mob the soonest, from the whole inventory, as [break_block](break_block.md) does with tools.

- What is precious or enchanted and has 10 uses or fewer left comes last.
- A sword also hits what stands beside the mob. It is not used when that is something that must not be hit, or a calm neutral mob.
- Spears are not used, because they do not hit what is clicked on.

## What it does not hit

- Players.
- Villagers, wandering traders, golems and allays.
- Mobs that are tame, have a name or are on a lead.
- The ender dragon, which cannot be aimed at as a whole.

Everything else can be attacked. An animal of the player in a fence looks like any other, so the description tells the AI to ask.

## When the fight would kill the player

Before it begins, the tool works out what it will likely cost:

- **What one hit costs**, from the damage of the mob and its weapon, the difficulty, and the armor of the player.
- **How often it hits**: never when it is pushed away in time, now and then when it is too fast for that, and all the time when it cannot be pushed, because of its resistance or because there is no room, as on a stairway.
- **How long it takes**, from its health and armor, and the best weapon of the player.
- **Which others join in**: hostile mobs that are after the player already, and the others of its kind for neutral mobs except endermen.

When that is as much as the health of the player or more, it does nothing and answers the number. With `anyway=true` it fights.

## Limits

- **Arrows, fireballs and poison** are not in that number.
- **A creeper** goes on until it is 7 blocks away, so it explodes although it is pushed. It breaks blocks then.
- **An animal runs away** when it is hit. The tool does not go after it.
- **Knockback** can push the player off an edge or into lava.
- **Enchantments** do not count, neither for the weapon nor for the armor.
- **Paused right after a click**: that hit still counts.

## Errors

- `INVALID_ARGUMENT`: `entity` is missing or not a text, `anyway` is not true or false, or there is no such mob.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - There is none of the kind near the player.
  - It is out of reach and not after the player, or has run away.
  - Something is in front of it.
- `NOT_ALLOWED`
  - All of the kind near the player are spared; the reason counts why.
  - The fight would likely kill the player, and `anyway` is not `true`.
  - The player is in spectator mode.
- `NOT_KILLED`
  - None came into reach for 10 seconds.
  - An arrow or the like hurt the player while none was in reach.
  - The creeper blew up.
  - 5 hits in a row did nothing.
  - The player had a screen open or used an item for 3 seconds.
  - It took more than a minute.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

When one of the kind is dead already, the reply is `OK` although it stopped for one of the first reasons of `NOT_KILLED`.

## Tests

### AttackGameTest

Killed, with the reply as expected:

- A husk and a cow, with a stone sword from the inventory instead of the cobblestone in hand.
- A zombie that comes from 5 blocks away, with a bare hand and without losing any health.
- A husk beside a villager, without the sword; the villager is unhurt.
- A hoglin, with `anyway=true`.

Not attacked:

- `NOT_ALLOWED`: a villager, a cow with a name, a tame horse, a hoglin without `anyway`, and anything in spectator mode.
- `CANNOT_REACH`: a husk behind glass, a cow that is too far away, and a kind of which there is none.
- `INVALID_ARGUMENT`: a mob that does not exist.

### Not checked in the game

- The numbers above. They were measured once, and depend on chance.
- The other reasons for `NOT_KILLED`, which the unit tests check. Pausing and leaving the world work as for every action, and `PlayerControlGameTest` checks that.
