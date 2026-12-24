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

The player stands still, looks at the mob and hits it as soon as it is in reach. Only [after an animal](#hunting) they go.

- In vanilla every hit that counts pushes a mob away, however little it hurts, and the player reaches farther than most mobs. A hit counts again after 10 game ticks. So one hit each time keeps a mob off until it is dead.
- Several are hit by turns.
- A mob of that kind that is after the player is waited for, for at most 10 seconds.
- Mobs of other kinds that attack the player are fought, too. They are waited for when they are within 8 blocks and do not shoot.
- A player who leans out over a drop, as to place a block there, first steps back.
- While the player has a screen open or uses an item, it waits, for at most 3 seconds.
- The mob that is hit has a red outline, see [On the screen](README.md#on-the-screen).

Measured in the game on normal difficulty, without armor, 6 to 10 fights each:

| Mob | Health it cost |
|---|---|
| Zombie, also a young one, two at once or with a wall behind it; vindicator; piglin; piglin brute | 0, even with a bare hand |
| 4 zombies | 0, once 3 |
| 8 zombies | 0 to 18 |
| Spider | 0 or 2 |
| Creeper | 7; 15 with a wall behind it |
| Enderman | 0 to 14 with a stone sword, 56 to 63 with a bare hand |
| Hoglin | 7 to 23 with a stone or an iron sword |
| Zombie that comes down a stairway one block wide | 0 with a stone sword, 12 to 15 with a stone pickaxe, 27 to 30 with a bare hand |

On easy and hard, only what one hit costs was different.

### The shield

With a shield in the off hand, where [equip](equip.md) puts it, the player raises it by themselves while a mob attacks them:

- They face the nearest one. A shield stops only what comes from the front.
- To hit, they lower it, click and raise it again in the same game tick. In vanilla it blocks again 5 ticks later.
- When a mob is near enough to hit them, they wait for its blow and hit after it, for at most 20 ticks. The same goes for a creeper that is about to explode.
- An axe, as vindicators and piglin brutes have, keeps the shield down for 5 seconds in vanilla. So it hardly helps against them.

Measured like the table above, 6 fights each with a stone sword unless it says otherwise:

| Mob | Without a shield | With a shield |
|---|---|---|
| Creeper | 7 | 0 |
| Creeper with a wall behind it | 15, once 0 | 0, once 15 |
| Hoglin | 9 to 21 | 0; with a wall behind it 0 to 8 |
| Enderman | 0 to 14 | 7, once 14 |
| Zombie that comes down a stairway one block wide, bare hand | 27 to 30 | 6 to 9 |
| 8 zombies | 0 to 12 | 0 to 12; with a wall behind them 3 to 18 |
| Skeleton with a bow | 4 after a second | 0 in 10 seconds, but it stays away |

### Hunting

An animal that does not hit back runs away from the first hit, and does not come by itself. So the player goes after it:

- On the ways that [goto](goto.md) takes, with the same rules for danger. They look for a new way at most once a second, when it has moved.
- They hit it with the full charge, which takes the fewest hits.
- One that was hit comes first, then grown ones, then young ones, which drop nothing. Of these, the nearest.
- One that they find no way to within 3 tries is left for the next, also when they come past it. It is likely in a fence.
- It ends when the animal is more than 16 blocks away from where they began, or after 30 seconds. The reply says where it is.
- When a mob attacks meanwhile, they stand still and fight it first.

Measured in the game with 48 cows, sheep, pigs and chickens on open ground, 8 blocks away at first. One call killed 22 of 24 with a stone sword and 17 of 24 with a bare hand. The others got away.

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

Everything else can be attacked. An animal of the player in a fence looks like any other. When the fence is closed the player does not get to it, but next to the fence they hit it. So the description tells the AI to ask.

## When the fight would kill the player

Before it begins, the tool works out what it will likely cost:

- **What one hit costs**, from the damage of the mob and its weapon, the difficulty, and the armor of the player.
- **How often it hits**: never when it is pushed away in time, now and then when it is too fast for that, and all the time when it cannot be pushed, because of its resistance or because there is no room, as on a stairway.
- **How long it takes**, from its health and armor, and the best weapon of the player.
- **What a shield stops**, when the player holds one: explosions, and most hits of what is not pushed away, except with an axe.
- **Which others join in**: hostile mobs that are after the player already, and the others of its kind for neutral mobs except endermen.

When that is as much as the health of the player or more, it does nothing and answers the number. With `anyway=true` it fights.

## Limits

- **Arrows, fireballs and poison** are not in that number.
- **A shield wears out** with each blow, and an [event](README.md#events) tells when it is about to break. How often it still holds is not in that number either.
- **A creeper** goes on until it is 7 blocks away, so it explodes although it is pushed. It breaks blocks then.
- **What an animal dropped** stays where it died. The AI goes there with `goto`.
- **Knockback** can push the player off an edge or into lava.
- **Enchantments** do not count, neither for the weapon nor for the armor.
- **Paused right after a click**: that hit still counts.

## Errors

- `INVALID_ARGUMENT`: `entity` is missing or not a text, `anyway` is not true or false, or there is no such mob.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - There is none of the kind near the player.
  - It is out of reach and not after the player, unless it is an [animal to go after](#hunting).
  - Something is in front of it.
- `NO_PATH`: there is no way to the animals, for the reasons of [goto](goto.md). It names the place of the nearest.
- `NOT_ALLOWED`
  - All of the kind near the player are spared; the reason counts why.
  - The fight would likely kill the player, and `anyway` is not `true`.
  - The player is in spectator mode.
- `NOT_KILLED`
  - None came into reach for 10 seconds.
  - An arrow or the like hurt the player while none was in reach or coming.
  - The creeper blew up.
  - The animal got away.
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
- A cow that is 5 blocks away, and not the calf next to the player. Its meat lies there.
- A cow that is free, although one in a fence is nearer.
- A husk beside a villager, without the sword; the villager is unhurt.
- A hoglin, with `anyway=true`.
- A hoglin without it, behind a shield. Its blow costs no health but uses of the shield, which is down again afterwards.

Not attacked:

- `NOT_ALLOWED`: a villager, a cow with a name, a tame horse, a hoglin without `anyway`, and anything in spectator mode.
- `CANNOT_REACH`: a husk behind glass, one that is too far away, and a kind of which there is none.
- `NO_PATH`: a cow in a fence.
- `INVALID_ARGUMENT`: a mob that does not exist.

### Not checked in the game

- Animals that run away. In the scenarios they stand still.
- The numbers above. They were measured once, and depend on chance.
- The other reasons for `NOT_KILLED`, which the unit tests check. Pausing and leaving the world work as for every action, and `PlayerControlGameTest` checks that.
