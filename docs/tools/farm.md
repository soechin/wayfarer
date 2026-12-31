# farm

Looks after a whole field in one call: the player harvests every crop that is ripe, plants the same again, and picks up what drops. When the AI names what to plant, they also till the ground that is empty and plant it, and [wild grass](#wild-grass) on it goes first.

It is for a field. A single block is tilled with [use](use.md#changing-a-block), planted with [place_block](place_block.md#planting) and harvested with [break_block](break_block.md).

## Arguments

| Name | Meaning |
|---|---|
| `x1`, `z1`, `x2`, `z2` | Whole numbers: two opposite corners of the field, in any order. Both belong to it, so from 10 to 18 are 9 blocks. At most 32 by 32 |
| `y` | y of the ground of the field, such as the farmland: one below the y of the crops |
| `plant` | Optional: `wheat_seeds`, `carrot`, `potato`, `beetroot_seeds` or `nether_wart`, to be planted wherever the ground is empty or has only [wild grass](#wild-grass) on it. Left out: only where it harvests, the same again. `none`: nothing at all |
| `leave_ripe` | Optional: `true` leaves ripe crops where they are, so that it only tills and plants. It takes `plant` as well |

| What it is to do | `plant` | `leave_ripe` |
|---|---|---|
| Harvest and plant the same again | | |
| The same, and plant what is empty | an item | |
| Only harvest | `none` | |
| Only till and plant | an item | `true` |

## Reply

```
OK harvested=22 planted=31 tilled=9 growing=71 not_empty=1 dry=4 left=8 pos=14,63,-3 hint="get more wheat_seeds, then call farm again with the same arguments"
crops
- wheat harvested=22 planted=31 growing=71
got
- wheat n=22
left
- dirt n=8 at=10..17,63,2 why="you carry no more wheat_seeds"
not_empty
- poppy at=18,64,1
```

| Key | Meaning |
|---|---|
| `harvested`, `planted`, `tilled` | How many blocks this call has harvested, planted and made into farmland, each confirmed by the server |
| `growing` | How many crops are not ripe yet, with those that were just planted |
| `ripe` | How many ripe crops stay because of `leave_ripe` |
| `empty` | How many blocks of farmland have nothing on them, because `plant` was left out or `none` |
| `not_empty` | On how many blocks something stands that is no wild grass, where `plant` could be planted otherwise |
| `dry` | How many blocks of farmland in the area have no water near them, see [dry ground](#dry-ground) |
| `left` | In how many places something is still to be done |
| `stopped` | Why the call ended before it had tried them all, see [below](#when-it-stops) |
| `pos` | Where the player is now. On farmland, that is the farmland itself |
| `hint` | The next step, when something is left or stands on the ground |

- All but the first three and `pos` are left out when there are none.
- `crops` has a line for each crop. `got` lists what came into the inventory and `drops` what still lies there.
- `left` and `not_empty` list the places as [level_ground](level_ground.md#reply) does. `why` is what keeps the place so; without it, it was not its turn yet.
- When nothing was done and nothing picked up although something is left, the reply is an error with the first reason. A field in which nothing is ripe yet is no error.

The same call again goes on where the last one has stopped, because it looks at what is there. It also remembers what it has harvested and not planted again yet, until the player goes to another dimension or leaves the world. With `plant=none` it forgets that for the area, and with another crop in `plant` once the player carries nothing to plant the same again. A crop that the server breaks only after something has ended the call, such as a pause right after the hit, is in none of the two counts of `harvested`; the next call plants it again and picks up what it has dropped all the same.

## Which crops

Wheat, carrots, potatoes, beetroots and nether wart. One rule holds for all of them: they grow in one block, drop what they give when they are broken, and are planted again from what they have dropped. Others do not go by it: a ripe torchflower or pitcher plant drops no seeds, berries are picked from a bush that stays, melons and pumpkins grow beside their stem, and sugar cane grows upward. Those stay as they are.

## What it leaves alone

| What | In the reply |
|---|---|
| Crops that are not ripe | `growing` |
| Every other plant and block that stands on the ground, such as flowers, saplings, mushrooms, torches and carpets. Only [wild grass](#wild-grass) gives way | `not_empty`, when `plant` is given and the ground would do for it |
| Ground that is no field: everything but farmland, dirt and grass blocks, and for nether wart everything but soul sand | nothing |
| `dirt_path`, because somebody has made it to walk on. [use](use.md#changing-a-block) tills it | nothing |
| Everything outside the area, and every other layer of ground | nothing |

These are listed under `left`, each with its reason, and the rest is done all the same:

| What | Next step |
|---|---|
| A ripe crop for which the inventory has no room | Put things into a chest, or drop some toward a place outside the field |
| Ground to plant without seeds. It tills only as many blocks as there are seeds for, and farmland that is there already gets them first, as long as the player gets to it. Those in the off hand do not count, and the reason names them when there are no others | Get more of them, or take back those in the off hand with [equip](equip.md) |
| Dirt and grass blocks without a hoe, or when every one is about to break and worth a repair | Craft a hoe, or repair one |
| Ground that is too dark for a crop to grow, with a light level below 9, also where it has just harvested one. Nether wart needs no light | Place torches |
| What no way leads to. The player goes over [open ways](goto.md) and opens no doors nor fence gates. When a way leads there through one closed gate that is at most 3 blocks from the field, the reason names it | Open the gate, go in, and close it behind the player. Without such a gate, go to one of these places with `goto`, which opens doors, and with `make_path` when `goto` finds no way |
| What the game has not loaded | Go there with `goto` |
| What went wrong in three places from which the player tried it, or in all that there are, such as a crop that the server puts back | The reason says what |

The player never jumps or falls onto farmland, because [walking](goto.md) does not do that. For the block that breaks, [the rules of break_block](break_block.md#what-it-leaves-alone) hold as well.

## Wild grass

`short_grass`, `tall_grass`, `fern`, `large_fern`, `short_dry_grass`, `tall_dry_grass`, `bush` and `dead_bush`. Of what the world lets grow on dirt and grass blocks, these drop themselves only to shears or silk touch, so as a rule nobody has planted them or misses them. `leaf_litter`, `firefly_bush` and `red_shrub` drop themselves, so they stay like flowers do.

- With `plant`, the player breaks it where they are about to till or to plant, one block at a time and right before that. So it stays where there are too few seeds, where a hoe is missing and where it is too dark, and that place is listed under `left` with its reason, like one that is empty.
- Wheat seeds that it drops are picked up, and planted when `plant` names them. Sticks from a dead bush stay there, unless the player walks over them.
- No tool wears out by it: the player uses something that has no uses to lose. The hoe loses one for each block that it tills, as always.
- It is not counted in the reply.

## Dry ground

`dry=` counts the farmland that has no water at most 4 blocks away to each side, at its height or one above. Crops grow more slowly there, and without one it turns back into dirt after a while. It tills such ground all the same, because it is planted at once. Farmland that has turned back between the harvest and the planting is tilled again, with a hoe.

## How it works

Like [level_ground](level_ground.md#how-it-works), it does one small thing at a time and then looks at the field as it is by then:

1. It does all that is right beside the player: first it harvests, then it tills, then it plants. So what drops brings the seeds, and is picked up at once. Where wild grass stands, it breaks that right before it tills or plants that block.
2. Then it goes on to the next 3 by 3 blocks of the field, in lanes: up one and down the next, along the longer side, and from the corner where the player is.
3. What dropped farther away than the next blocks is picked up at the end.

It picks up what these crops drop and the seeds from wild grass, also what the last call has left there, and nothing else. What lay there before stays, such as seeds that the AI has thrown away to make room; the player still picks it up when they walk over it. A player in the air [comes down first](goto.md#in-the-air).

## When it stops

| `stopped` | When |
|---|---|
| `time_up` | After 2 minutes it begins with nothing new, but still picks up what lies there. It answers after 140 seconds at the latest |
| `stuck` | Three things in a row went wrong in the same place |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how much is done: `; so far harvested=5 planted=3 tilled=0 left=20`.

How long it takes, each measured twice:

| | |
|---|---|
| 80 ripe wheat around a block of water, 9 by 9, with 64 seeds | 57 and 64 seconds |
| The same with a single seed at the beginning | 64 and 61 seconds |
| The same field made out of grass blocks, with a stone hoe | 56 seconds both times |
| The same with short grass on every block | 67 and 68 seconds |
| 25 by 25 ripe carrots | 172 and 154 of them in the first call; 161 in a second one |

## On the screen

`AI: looking after the field (12/81)`: in how many places everything is done, and in how many there was something to do. In the world, the [marks](README.md#on-the-screen) are those of walking, breaking, placing and using.

## Limits

- It cannot tell whose field it is: it harvests that of a village as well.
- It cannot tell who has put grass there: with `plant`, what somebody has cut and placed to look nice goes as well. Leave such a place out of the area.
- A field with steps takes one call for each layer.
- A field that is reached only by a step of a block down onto its farmland counts as one to which no way leads, because [whoever lands there can trample it](goto.md). From its edge the player takes nothing either, as what drops would stay down there.
- From below, beside a field that is two blocks higher, the player harvests only with `plant=none`: they do not see the top of the ground, so they could not plant anything there again.
- Of a field that water cuts in two from one fence to the other, only the side of the player is looked after, because [walking](goto.md) neither leads into water nor jumps over gaps. The other side is listed under `left`, and [make_path](make_path.md) leads over the water.
- A crop that is there already and not ripe counts under `growing` in the dark as well. With a light level of exactly 8 it holds, but does not grow until there is more light.
- An item that flies over a fence stays there, and is listed under `drops`.
- Where it harvests one crop and `plant` names another, the first one is planted again. To change what grows there, harvest with `plant=none` first.
- It does not watch out for mobs.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing or not a whole number, or the area is larger than 32 by 32.
  - `plant` is none of the items above. For the name of a block, such as `carrots`, the hint names the item.
  - `leave_ripe=true` without anything to plant.
  - The area reaches above or below the world.
  - The nearest place with something to do is more than 64 blocks away. The hint says how to get closer.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`: the player is in adventure or spectator mode, or rides something.
- `NO_PATH`: the player does not stand on a floor, is in a doorway, or was pushed into water without a [shore](goto.md#out-of-water).
- `NOT_FARMED`
  - There is no field in the area. When there is one a block higher or lower, the hint names that `y`.
  - Nothing could be harvested, tilled or planted, and nothing was picked up; the reason says why.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `BUSY`: another action is running.
- `PAUSED`, `ATTACKED`, `IN_LAVA`, `DEAD`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

### FarmGameTest

On a floor at y=250. After each field, all blocks on the ground and in it are as expected, so nothing is trampled and nothing outside is changed.

- 6 by 5 wheat, of which every other row is ripe: exactly the 15 ripe ones are harvested and planted again, and the player carries 15 wheat.
- A row of each of the five crops, and one of melon stems: all 35 are harvested and planted again, each with its own seeds, and the stems stay.
- 7 by 7 grass blocks and dirt around a block of water, with carrots: 45 blocks are tilled and planted, and nothing is dry. A poppy, a torch and a path stay, and the first two are listed.
- 7 by 5 grass blocks with short grass, tall grass, ferns, bushes and a poppy on them, and the player in the tall grass with shears in hand: the poppy stays and is listed, and the other 34 blocks are tilled and planted. The hoe loses 34 uses and the shears none.
- Five blocks of dirt below short grass, without a hoe, with two carrots and a hoe, and then without carrots: the grass goes only from the two blocks that get a carrot, and the reason for the others says what is missing.
- Five seeds for 3 blocks of farmland and 15 of dirt: the farmland is planted, only 2 are tilled, and the reply says what is missing.
- 15 seeds for 12 blocks of dirt, with 18 of farmland behind a fence: the 12 are tilled and planted, and the farmland is listed with its reason.
- A diamond hoe that is about to break, and a new one behind it: only the new one is used.
- `leave_ripe=true` around ripe wheat, and `plant=none`: only planted, and only harvested.
- Pressing B in the middle stops it, the error says how much is done, and the keyboard input is back. The next call plants what the first one has harvested, although `plant` is left out, and all 25 wheat are picked up.
- Pressing B right after the first hit, before the server hears of it: the error counts nothing as harvested. The next call plants that place again as well, and fetches what the crop has dropped, which lies at the other end of the area by then.
- Carrots in the off hand, where vanilla puts what is picked up to them: the reason names them, and once they are taken back as the hint says, the field is planted.
- Pressing B in the middle, but the seeds are gone then and `plant` names carrots: all 25 blocks get carrots.
- An inventory without room for wheat: the wheat stays with the reason, and the carrot is planted all the same.
- An inventory full of seeds: the exact error, and once they are thrown away beside the field, as the hint says, the wheat is harvested and the seeds stay where they lie.
- In a dark room: the exact error, and with a torch that is there then, all is tilled and planted.
- Three blocks with light levels of 8, 9 and 10: the last two are tilled and planted, and the first is listed.
- A field behind a closed fence gate: the exact error, and what its hint says, step by step, leads to the harvest.
- A field of which a part is behind a fence, beside a pen with a closed gate: the 12 wheat in front of it are harvested, and the 6 behind it are listed. The reason names no gate, because that of the pen does not lead there.
- A field behind a fence that water cuts in two, with the player on one side: that side is harvested, and the reason for the other one does not name the closed gate behind the player. What the hints say, step by step, leads over the water to the rest of the harvest.
- A field one block deeper than the floor around it: the exact error, and nothing is harvested from the edge.
- A field two blocks higher than the floor around it: the exact error. With `plant=none`, the 8 carrots at its edge are harvested from below.
- Stone, the top of the world, the y of the crops in place of that of the ground, and a field in which nothing is ripe: the exact replies.

[FarmingGameTest](place_block.md#farminggametest) checks the same work with one call for each block.

### Not checked in the game

- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- `stopped=`, the reason when there is no other hoe than one that is about to break, and what is not loaded. They are rules of [FarmReportTest](../unit-tests/farming.md#farmreporttest) and [FieldRulesTest](../unit-tests/farming.md#fieldrulestest).
- Farmland that turns back into dirt, because that depends on chance. The rule is in `FieldRulesTest`.
- Wheat seeds from the grass, for the same reason. Looked at once: with 30 seeds for 79 blocks below short or tall grass, 31 to 37 were planted in five calls.
- Grass in the dark. The rule is in `FieldRulesTest`.
