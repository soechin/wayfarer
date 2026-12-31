# use

Uses an item that the player carries on a place or an animal they can see and reach, or throws an ender eye, and answers when the server has confirmed what it did. When the place or the animal is too far away or behind something, they first [walk to where they reach it](README.md#getting-within-reach).

## Arguments

| Name | Meaning |
|---|---|
| `item` | Id of the item, from the table below. `minecraft:` in front may be left out |
| `x`, `y`, `z` | Whole numbers: the place to use it on. The player's feet are at the `y` of `pos` in `get_status`, and the block they stand on is one below, or at that `y` if it is a partial one such as a slab or farmland |
| `count` | Only with a position, and may be left out: how often to use the item there, 1 to 64 times. [It ends earlier](#using-it-several-times) when that does nothing more |
| `entity` | The kind of animal to use it on, such as `sheep`, instead of `x`, `y` and `z`. [The tool picks which one](#which-animal) |

Give either all of `x`, `y` and `z`, or `entity`, or none of them [to throw an `ender_eye`](#finding-a-stronghold). Otherwise the error says which of them the item takes.

### On a place

| Item | The place is | What it does |
|---|---|---|
| `bucket` | the water or lava to take | Takes it, and is a `water_bucket` or `lava_bucket` afterwards |
| `water_bucket` | where the water is to be | Pours it, and is a `bucket` afterwards |
| `lava_bucket` | where the lava is to be | The same, but only [where it becomes obsidian](#where-lava-may-be-poured) |
| `glass_bottle` | the water to take | Fills it, and is a `potion` afterwards, which is a bottle of water. The water stays |
| `glass_bottle` | a `beehive` or `bee_nest` that is full | [Takes honey](#honey-and-honeycomb), and is a `honey_bottle` afterwards |
| `flint_and_steel` | where the fire is to be, or an empty place in the frame of a nether portal | Lights a fire, but only [where it does not spread](#where-fire-may-be-lit), or [the portal](#lighting-a-nether-portal) |
| `flint_and_steel` | a campfire, a candle, or a cake with a candle | [Lights it](#campfires-and-candles) |
| `bone_meal` | the crop, sapling or other plant, or a `grass_block` | [Makes it grow](#growing-with-bone-meal) |
| `ender_eye` | the `end_portal_frame` | Puts the eye into it. [The twelfth opens the portal](#opening-the-end-portal) |
| a hoe | `dirt`, `grass_block` or `dirt_path`; `coarse_dirt` or `rooted_dirt` | [Makes](#changing-a-block) `farmland` of it; `dirt` |
| an axe | a log or wood; copper with rust or wax | Strips it; takes off the wax, or one step of the rust |
| a shovel | `grass_block`, `dirt`, `coarse_dirt`, `rooted_dirt`, `podzol` or `mycelium`; a campfire that burns | Makes a `dirt_path` of it; puts it out |
| `shears` | a `pumpkin` | Carves it into a `carved_pumpkin`, which has the face on the side toward the player, and gives 4 `pumpkin_seeds` |
| `shears` | a `beehive` or `bee_nest` that is full | [Takes honeycomb](#honey-and-honeycomb) |
| a plant, such as `wheat_seeds` | a `composter` | [Fills it](#making-bone-meal) |
| raw food, such as `beef` | a `campfire` or `soul_campfire` that burns | [Cooks it](#cooking-on-a-campfire) |
| any item | a `composter` that is full | Takes the `bone_meal` out; the item itself is not used |
| `honeycomb` | copper without wax | Waxes it, so that it does not rust any further |

### On an animal

| Item | `entity` | What it does |
|---|---|---|
| `shears` | `sheep` | Takes the wool, 1 to 3 of it |
| `bucket` | `cow`, `mooshroom`, `goat` | Milks it, and is a `milk_bucket` afterwards |
| what the animal eats | [one of these](#what-animals-eat) | [Feeds it](#having-young) |
| `bone` | `wolf` | [Tames it](#taming) |
| `cod`, `salmon` | `cat` | The same |
| seeds, such as `wheat_seeds` | `parrot` | The same |
| meat and fish, such as `beef` | `wolf` | [Heals one of the player's own](#healing-a-pet) that is hurt |
| `cod`, `salmon` | `cat` | The same |

### On neither

| Item | What it does |
|---|---|
| `ender_eye` | [Shows the way to the nearest stronghold](#finding-a-stronghold) |

## Reply

```
OK used=water_bucket pos=69,20,-13 now=water carry=bucket
OK used=shears on=sheep pos=12,64,8
got
- white_wool n=2

OK used=wheat on=cow pos=14,64,9 left=11
OK used=bone n=4 on=wolf pos=12,64,5 tamed=true left=7
OK used=beef n=5 on=wolf pos=12,64,5 health=40/40 left=2
OK used=ender_eye dir=n toward=-173,64,-984 side=197,-34 eye=-3,71,-11 left=11 hint="go to side= (x,z) with goto, or when there is no way as far to the other side, and throw the next ender_eye there, 200 blocks or more from where you threw the others: the stronghold is where two of the ways cross"
```

| Key | Meaning |
|---|---|
| `used` | The item that was used |
| `n` | Only with `count`, for [taming](#taming) and for [healing](#healing-a-pet): how often it was used; left out when that is once |
| `on` | The kind of animal. `pos` is where it stood when the server confirmed it |
| `now` | Only for a place: what was at `pos` when the server confirmed it: `air`, `water`, `obsidian`, `fire`, `nether_portal`. Except for buckets, water in bottles, fire and food on a campfire with its properties: `wheat[age=5]`. Between other sources, water that was taken is back soon after |
| `carry` | What a bucket or a bottle has become; left out when the player does not carry it, as in creative mode, where a full bucket stays full |
| `changed` | Only for `bone_meal` and a composter, and only as `changed=false`: the block is as it was, though the [bone meal](#growing-with-bone-meal) or the [plant](#making-bone-meal) is used up |
| `opened` | Only for `ender_eye`, and only as `opened=end_portal`: the portal is open |
| `dir`, `toward`, `side`, `near`, `stronghold`, `eye` | Only for an `ender_eye` that was thrown: [the way to the stronghold, and where the eye is](#finding-a-stronghold) |
| `cooking`, `done_in` | Only for [food on a campfire](#cooking-on-a-campfire): how many pieces lie on it now, and after how long all of them are done |
| `left` | For `bone_meal`, `ender_eye`, `glass_bottle`, `honeycomb`, food and what goes into a composter: how many the player still carries |
| `baby` | Only for food, and only as `baby=true`: a young animal ate it. It grows faster, and has no young |
| `tamed` | Only for [taming](#taming): whether the animal is tame. With `tamed=false`, the item is used up |
| `health` | Only for [healing](#healing-a-pet): what the pet has now and what it can have |

When something drops, such as the wool, the player [picks it up](README.md#picking-up-what-drops) and goes back. `got` is what they have picked up, and `drops` what still lies there and why. That is so for `shears`, a full composter, a hoe on `rooted_dirt` and bone meal on a tall flower.

With an item that it does not work with, the error lists those that the player carries and it works with:

```
ERR INVALID_ARGUMENT | use does not work with dirt; of what you carry it works with: bucket | hint=call place_block for it
```

## Using it several times

```
OK used=bone_meal n=3 pos=12,64,-3 now=wheat[age=7] left=8
OK used=pumpkin_pie n=5 pos=12,64,-3 now=composter[level=7] left=5
```

With `count`, one call uses the item on the same place again and again. It ends:

- when the item was used that often, or the player has none left
- when it does nothing more there, for example when a crop is ripe, a tree has grown or copper has no rust left
- when a composter is full. The next call takes the bone meal out.

Whatever ends it, the answer is `OK` once the item was used, and tells what is there now. Only when the player pauses the AI, dies or is attacked, it is the error for that, which says after how many uses:

```
ERR PAUSED | the user paused you while using pumpkin_pie at 12,64,-3, after 2 uses and one more that the server had not confirmed yet | hint=call get_status until it no longer says paused=true, then go on
```

One more that is not confirmed was on its way to the server. The server nearly always carries it out, so 3 pies are gone here. [get_status](get_status.md) tells how many are left. Without `count`, the error tells of such a use, too.

## Making obsidian

- Water that is poured beside or above a source of lava turns the lava into obsidian at once. The reply is about the water, so it has `now=water`.
- Lava that is poured beside or below water turns into obsidian itself. That is how obsidian gets into a certain place.
- [get_surroundings](get_surroundings.md) lists water, lava and obsidian nearby.

## Lighting a nether portal

- The position is any empty place in the frame that has a block of the frame beside it, such as one on its bottom.
- The reply has `now=nether_portal`. With `now=fire` instead, the frame is not complete, or something is in it, such as water.
- Things that burn beside the frame do not matter, because there is no fire then.
- To go through, call [enter_portal](enter_portal.md).
- It does not work in the End, where vanilla has no such portals.

## Growing with bone meal

```
OK used=bone_meal pos=12,64,-3 now=wheat[age=5] left=11
OK used=bone_meal pos=12,64,-3 now=oak_sapling[stage=0] changed=false left=10
```

- A crop such as wheat grows each time, by some steps. It takes several to make it ripe.
- A sapling, a mushroom or an azalea grows only by chance, in less than half of the cases. The bone meal is used up either way, so `changed=false` means: use it again, or give a [`count`](#using-it-several-times).
- A sapling takes two uses that work, each with a chance of 45% (vanilla). With `count=16`, only about 1 in 1000 is still a sapling afterwards (derived).
- A tree also needs room. Without it, bone meal is used up and nothing comes of it. So a sapling that is still there after 16 uses needs what is above and beside it to go first.
- On a `grass_block`, grass and flowers grow on and around it. The block itself stays as it is, so it always has `changed=false`, with a `hint` to look around it.
- A tall flower stays as it is, too. The player gets another one.
- When the server uses up none, the answer is `NOT_USED`. A single dark oak sapling is such a case: it needs four in a square.

In creative mode nothing is used up, so there `changed=false` can also mean that the server did not allow it.

## Changing a block

```
OK used=stone_hoe pos=12,63,-3 now=farmland[moisture=0]
OK used=iron_axe pos=12,64,-5 now=exposed_copper
OK used=honeycomb pos=12,64,-5 now=waxed_exposed_copper left=4
```

- Which block a tool makes of which, the server tells the client. So it is right as well where a data pack changes that. Only the hints name what vanilla does.
- The ground changes only with nothing but air above it, so grass and snow have to go first. Only `rooted_dirt` becomes `dirt` in any case, and the player gets `hanging_roots`.
- A hoe and a shovel do nothing to the bottom of the ground. Only a hoe on `rooted_dirt` works from any side.
- To plant, place the seeds on top of the `farmland` with [place_block](place_block.md#planting); a whole field is tilled and planted with [farm](farm.md). Farmland dries out and turns back into dirt after a while without a plant, unless there is water at most 4 blocks away to each side, at its height or one above. Whoever jumps or falls on it can turn it into dirt, too.
- The player sneaks, and stands up only for a pumpkin, a composter, a beehive or bee nest, and a campfire that is put out or cooked on, which do nothing for a player who sneaks.
- Doors, chests and other things of copper change, too. They are not opened.
- A tool wears out by one use each time.

## Making bone meal

```
OK used=wheat_seeds pos=12,64,-3 now=composter[level=3] left=20
OK used=wheat_seeds pos=12,64,-3 now=composter[level=3] changed=false left=19 hint="by chance it did not get any fuller: use another plant on it"
OK used=wheat_seeds pos=12,64,-3 now=composter[level=0]
got
- bone_meal n=1
```

- Each plant fills the composter by one level, but only by chance: seeds, saplings and leaves in 30% of the cases, wheat in 65%, and a pumpkin pie always. The first one in an empty composter always counts. The plant is used up either way, so give a [`count`](#using-it-several-times) to fill it in one call.
- With `level=7` it is full. A second later it is `level=8`, and a click with any item takes out one bone meal. A call in that second waits for it.
- In creative mode nothing is used up, so there `changed=false` can also mean that the server did not allow it.

## Cooking on a campfire

```
OK used=beef n=3 pos=12,64,-3 now=campfire cooking=3 done_in=30s left=5
```

- It takes what vanilla has recipes for: raw meat and fish, potatoes and kelp. The server tells the client which those are, so a data pack that adds more counts as well.
- One click puts one piece on it, and there is room for 4. With a `count`, the call goes on until it is full or none is left. `cooking` counts what lay there before, too.
- Each piece takes 30 seconds for itself, whatever else lies there. So after `done_in` all of them are done. That is the time of vanilla: the server does not tell it, and a data pack can change it.
- The call does not wait for it, and no event tells when it is done. What is done drops in the place of the campfire and often flies a block or two away, where [get_surroundings](get_surroundings.md) lists it under `drops`.
- To pick up what lies in the campfire, go to the place beside it with [goto](goto.md). It never walks into the campfire itself, because that would burn the player.
- Without fire nothing cooks, so on a campfire that does not burn it is refused. [Light it](#campfires-and-candles) first.
- Unlike in a furnace, it takes no fuel. When the campfire is broken, what lies on it drops.

## Honey and honeycomb

```
OK used=glass_bottle pos=12,66,-3 now=bee_nest[facing=north,honey_level=0] carry=honey_bottle left=2
OK used=shears pos=12,66,-3 now=beehive[facing=north,honey_level=0]
got
- honeycomb n=3
```

- Only a `beehive` or `bee_nest` with `honey_level=5` gives anything: one bottle of honey, or 3 honeycomb. It is empty afterwards, and bees fill it again with what they bring from flowers.
- Without smoke, all bees in it and near it would attack. So a campfire has to burn below it, at most 5 blocks down. Between them there may be air and what leaves the middle open, or one block right on top of the campfire (vanilla `CampfireBlock.isSmokeyPos`). Otherwise it is refused, also when no bees live there, because the server does not tell that.
- The campfire can be [lit](#campfires-and-candles) with `flint_and_steel`; one that a player places burns already.
- Honeycomb flies out of a free side of the hive, up to 9 blocks far when it falls from high up. The player [picks it up](README.md#picking-up-what-drops). Measured above a campfire, with bees in hives up to 3 blocks above the ground: they got all of it in 59 of 60 cases, and once it lay on top of a hive out of reach. No bee became angry.

## Finding a stronghold

```
OK used=ender_eye dir=n toward=-173,64,-984 side=197,-34 eye=-3,71,-11 left=11 hint="go to side= (x,z) with goto, or when there is no way as far to the other side, and throw the next ender_eye there, 200 blocks or more from where you threw the others: the stronghold is where two of the ways cross"
OK used=ender_eye dir=n stronghold=-304,-1728 eye=197,71,-11 left=10 hint="go to stronghold= (x,z) with goto, then call find_blocks with blocks=end_portal_frame,stone_bricks; when it finds only stone_bricks, go in there and call it again every 50 blocks on your way through the rooms; when it finds neither and gives no hint, go 50 blocks down with make_path and call it again"
OK used=ender_eye near=true stronghold=-304,-1728 eye=broken left=9 hint="call find_blocks with blocks=end_portal_frame,stone_bricks; when it finds only stone_bricks, go in there and call it again every 50 blocks on your way through the rooms; when it finds neither and gives no hint, go 50 blocks down with make_path and call it again"
```

With neither a position nor an animal, one `ender_eye` is thrown into the air. It flies toward the nearest stronghold, and the tool follows it. That takes 4 to 6 seconds, in which the player stands still.

| Key | Meaning |
|---|---|
| `dir` | The compass direction of the stronghold |
| `toward` | A point 1000 blocks in exactly that direction, at the height of the player |
| `side` | The `x` and `z` of a place 200 blocks to the right of that way, from where the next eye [tells the place itself](#where-two-ways-cross). Only with `toward` |
| `near` | Only as `near=true`, and without these three: the stronghold begins at most 12 blocks away to the side |
| `stronghold` | The `x` and `z` where it begins. Only with `near`, or instead of `toward` when [the ways of two eyes cross](#where-two-ways-cross) |
| `eye` | Where the eye lies: go there with [goto](goto.md) to pick it up. `broken` when it is gone: one in five breaks, and one that falls into lava or fire or on a cactus is destroyed; `picked_up` when the player has it again |

- The stronghold can be nearer or farther than `toward`. So the `hint` says to throw the second eye at `side`, or as far to the other side when `side` cannot be reached, where it tells the place itself. When it does not, the two flew to different strongholds, or the place is too far away for 200 blocks: the `hint` says the same again, and the way of the third eye crosses one of the others.
- With `near=true`, the eye went down to it. From below y=0, where it always goes to that height, it can also go up. Then about one eye in 1000 that only shows the way is taken for one that is near.
- How deep the stronghold is, the eye does not tell. It begins with a staircase within 8 blocks of `stronghold`. How to get from there to the portal is described with [enter_portal](enter_portal.md#getting-to-the-end-portal), and the `hint` begins with it once the place is known.
- The eye flies through blocks. Thrown underground or below a roof, it can end up in rock, so throw it under the open sky.
- While it still falls after 3 seconds, as down a cliff, `eye` is where it is then.
- One call throws one eye. When a fight, a pause or anything else ends the call in the first half second of the flight, the error says that an eye was thrown. After that the reply tells the way or the place all the same, only without `eye`, unless that is known already. The next call or an [event](README.md#events) tells what has happened.
- The place is known before the eye is there, because strongholds begin at the corner of a chunk. A data pack can change that. Then a call that ends early has `dir` with `near=true`, and no `stronghold`.

No eye is used up where there is no stronghold:

- In the nether and in the end it is refused.
- In a world made without structures, the eye does not fly.

### Where two ways cross

The tool remembers the way of each eye. Go to `side`, 200 blocks beside the first way, and throw a second eye there: the stronghold is where the two ways cross, and the reply has it as `stronghold`.

- That place is exact. Strongholds begin at the corner of a chunk, so the tool tells a crossing only when it is at such a corner.
- 60 blocks to the side are enough 1700 blocks away from the stronghold, and 150 blocks 2700 away. The 200 blocks of `side` are enough up to 3100 blocks away, farther than the nearest strongholds are from the middle of the world. Nearer to the first way, or farther along it, the reply has `toward` as before.
- When the second eye flies to another stronghold, the ways cross nowhere in particular, and the reply has `toward`, too. By chance such a crossing can be at a corner, at most once in 20 times. An eye that is thrown there tells: without `near=true`, it was wrong.
- The ways are forgotten when the player leaves the world, when an eye is thrown in another dimension, and after `near=true`. Going to the nether and back is no matter.

## Opening the end portal

```
OK used=ender_eye pos=1023,30,-514 now=end_portal_frame[eye=true,facing=south] opened=end_portal left=0
```

- Each of the twelve frames takes one eye. The last one has `opened=end_portal` in its reply.
- The portal stays open. Before the AI goes in with [enter_portal](enter_portal.md), it has to prepare, because there is [no simple way back](enter_portal.md#which-portals).
- Stand outside the ring when you put in the last eye: a player inside it is taken to the End at once.

## Which animal

With several of a kind around, the tool takes the nearest one:

- that the player can see and reach, which is up to 3 blocks from their eyes. When there is none, they [walk to where they reach one](README.md#getting-within-reach);
- to which the item does something. Sheep without wool, young ones for shears and buckets, armadillos that are rolled up, and wolves, cats and parrots that are tame already or angry are passed over. So are pets that are not hurt or not the player's own, for what [heals](#healing-a-pet);
- that is grown, when it is fed, healed or tamed. A young one gets something only when no grown one takes it.

When it is none of them, the error says where the next one is and how far away, or why the item does nothing to them:

```
ERR CANNOT_REACH | the next cow to use wheat on is at 14,64,9, 7.3 blocks away; you reach 3.0 blocks from your eyes; no way was found to a safe place from which you reach it | hint=call goto to a place beside it, then call it again
ERR NOT_ALLOWED | shears does nothing now to the sheep near you (too young: 1, sheared already: 2); the nearest is at 12,64,8 | hint=go on with goto, and call get_surroundings to look for others; the wool comes back when a sheep eats grass
```

It looks for them as far as [get_surroundings](get_surroundings.md) does.

## Having young

- Two grown animals of a kind that were both fed walk to each other and have a young one. So call `use` twice with both in reach.
- The second call goes on to the other animal by itself. The game does not tell which ones were fed, so it offers the food to the nearest one first and waits for 1 second.
- One call tries at most 5 animals. In a large herd, go next to one that was not fed yet.
- A fed animal eats again after 30 seconds, and one that had young after 5 minutes.

### What animals eat

| Animal | Food |
|---|---|
| `cow`, `mooshroom`, `sheep`, `goat` | `wheat` |
| `pig` | `carrot`, `potato`, `beetroot` |
| `chicken` | seeds, such as `wheat_seeds` |
| `rabbit` | `carrot`, `golden_carrot`, `dandelion` |
| `turtle` | `seagrass` |
| `bee` | flowers, but not `wither_rose` and `open_eyeblossom`, which only harm it |
| `fox` | `sweet_berries`, `glow_berries` |
| `frog` | `slime_ball` |
| `axolotl` | `tropical_fish_bucket` |
| `armadillo` | `spider_eye` |
| `camel` | `cactus` |
| `sniffer` | `torchflower_seeds` |
| `strider` | `warped_fungus` |

## Taming

```
OK used=bone n=4 on=wolf pos=12,64,5 tamed=true left=7
OK used=cod n=3 on=cat pos=10,64,-9 tamed=false left=0
```

A wolf, a cat or a parrot that is tame belongs to the player.

- Each item tames the animal only by chance (vanilla): a bone and a fish in one of 3 cases, seeds in one of 10. So one call goes on until the animal is tame or the player has none left, and at most 64 times.
- With several of a kind around, each item goes to the nearest one then. That makes no difference, because the chance is always the same.
- When the animal walks away in between, the player goes after it, as far as one call [walks](README.md#getting-within-reach).
- A tame wolf or cat sits down where it is, and stays there until its owner tells it to get up: [order_pet](order_pet.md).
- One that is tame already is not tamed again, whomever it belongs to, and neither is a wolf that is angry.

### Cats that run away

A cat that is not tame runs away from a player who comes near, and comes by itself to one who shows it a fish and stands still (vanilla). So for a cat:

- The player walks with the fish in hand, and only to 8 blocks from the cat, which notices it from 10 blocks away.
- There they stand still until it has come, for at most 30 seconds in a call. They turn to it slowly, because it runs away from who turns fast near it.
- When it goes on instead, they go after it.
- In peaceful difficulty and in creative mode no cat runs away, so the player walks right up to it.

Measured in a field with some trees, with animals that moved by themselves, once per animal: 46 of 48 wolves 5 to 15 blocks away were tame after one call, and the other 2 after a second one. Of 96 cats 12 to 20 blocks away, 72 were tame after one call and 95 after a second one. The call that tamed one took 4 to 18 seconds, half of them less than 10. When a call ended without that, the player had walked as far or set out as often as one call does, and the cat had run on.

## Healing a pet

```
OK used=beef n=5 on=wolf pos=12,64,5 health=40/40 left=2
OK used=cod on=cat pos=10,64,-9 health=8/10 left=0
```

What a wolf or a cat eats heals it when it is the player's own and hurt:

- A wolf eats all meat and fish that players eat, raw or cooked, rotten flesh, pufferfish and rabbit stew. A cat eats raw cod and raw salmon. (Vanilla: the tags `wolf_food` and `cat_food`.)
- A wolf gets back twice as much health as the food is worth to a player, such as 6 for beef and 16 for cooked beef. A cat gets back as much as it is worth to them, 2 for both fish. A tame wolf has 40 health when it is whole, and a cat 10.
- One call goes on until the pet is whole or the player has none left, and at most 64 times. When it walks away in between, the player goes after it. With several that are hurt, each piece goes to the nearest one then.
- [get_surroundings](get_surroundings.md#tame-animals) and [find_mobs](find_mobs.md) tell which pets are hurt, such as `wolf[yours,health=12/40]`.
- **One that is not hurt is not fed**: in vanilla it would then be ready to have young. The reason says so, such as `beef does nothing now to the wolf near you (not hurt: 1)`.
- **Fish for a cat** heals or tames. While one of the player's own that is near is hurt, it is for that one, even when a wild cat is nearer.
- Pets of others are left alone.

## How it uses an item

### Where it clicks

- **To take** water or lava, it looks at a point of it that is in sight, near its surface if possible.
- **To pour or to light something**, it looks at the side of a block beside the place, as [place_block](place_block.md) does.
- **For everything else on a place**, it looks at the block itself, at any point that is in sight. For a hoe and a shovel on the ground, that is not on its bottom, except for a hoe on `rooted_dirt`.
- **For an animal**, it looks at any point of its body that is in sight, and follows it in each tick while it walks.
- The server itself looks from the eyes of the player for what a bucket or a bottle meets. So before one is used on a place, the tool waits until the server has the player sneaking, too. Otherwise water could end up one place farther away when the game lags.
- For these it does not matter what else the crosshair would meet: no chest opens, and no mob is touched.
- On a place, the player sneaks, except for [some blocks](#changing-a-block). So the water comes beside a chest or a slab and not into it, and tnt is not lit.
- For a fire beside a campfire, a candle or a cake with a candle, the player does not click on that one, because that would light it. To light it, give its own position.

### What is in hand

An item from elsewhere in the inventory changes places with what is in hand. What is in the off hand is never used.

### Something in the way

It waits for at most 3 seconds:

- While the player has a [screen with items](README.md#while-a-screen-is-open) open and the item is outside the hotbar, or uses an item such as a shield.
- While a mob is where lava is to become obsidian, where the fire is to be, or in the campfire to light.
- While a mob is in front of the block that the item is used on.

What is in front of an animal is not waited for: the player [walks around it](README.md#getting-within-reach), and the error names it when they cannot.

### On the way

Until the click, everything is checked again in each tick. When it is no longer possible, the tool stops and says why.

### Confirmation

The client changes the place by itself first, and the server may undo it. So the reply comes only when the server has answered. Bone meal and plants for a composter count as used when the block has changed or the server has used one up, and a bottle or food on a campfire only when that is so.

On an animal it is confirmed when the server has shown that the sheep has no wool, that the animal is tame, or that a bucket or some food was used up. In creative mode nothing is used up, so there the tool waits for half a second after each piece that heals or tames.

## What it does not do

### Taking

- **What flows** fills no bucket and no bottle. The error names up to 3 sources that the player sees within 7 blocks of it.
- **What holds up gravel**, sand or the like is not taken when that would fall on the player or give way under them.
- **Water in another block**, such as a slab, seagrass or a cauldron, is not taken.
- **Without room**: one bucket or bottle of several needs a free slot for the full one. A single one does not.

### Pouring

- Not where a block is that vanilla does not replace. Vanilla would wash off a torch or a crop.
- Not where the same is already. That would only empty the bucket.
- Not where grass or snow covers all that the player could click on. Vanilla would pour beside it.
- Not outside the world, and not where sand, gravel or the like would fall on the player or give way under them.
- No water in the nether, where it evaporates.
- No water into a source of lava. The lava would be gone, and there would be no obsidian.

### Where lava may be poured

Lava flows on, burns things and hurts the player. So it is poured only where it becomes obsidian at once:

- There is water right above the place or on one of its four sides. Water that flows is enough. Water below it is not.
- The player's body is not in the place.

### Where fire may be lit

- Not where the player's body is, and not while a mob is there.
- Not where it would spread. Fire gets to empty places up to 1 block to a side, 1 below and 4 above it when something beside them burns, such as wood, leaves, grass or tnt. The error names the nearest block of that kind.
- Only in an empty place: not in grass, snow or water.
- Only where vanilla lets fire be: on top of a solid block.
- Fire on soul sand or soul soil does not spread, so there it does not matter what burns nearby.

Tnt is not lit.

### Campfires and candles

They are lit with their own position, and may stand beside something that burns, because their fire does not spread (vanilla). They are not lit:

- When they burn already, or are full of water.
- A campfire while the player is in its place, because it burns whoever stands in it. While a mob is there, the player waits, as for a fire. A candle hurts nobody.

### Bone meal and ender eyes

- No bone meal on what never grows, is fully grown, or has no room now, such as a `grass_block` with a block on it.
- No bone meal on the ground under water, where vanilla lets seagrass grow.
- An ender eye goes only into an `end_portal_frame` that has none.
- When one is thrown, the player looks straight up, because vanilla throws none while they look at such a frame.

### Tools and honeycomb

- Nothing is clicked on that would stay as it is.
- Signs are not waxed.
- Shears do not cut plants that grow, such as vines.

### Animals

- **Wolves, cats, horses** and others that have to be tamed or won over first are not fed so that they have young, neither before nor after that. Of these, only wolves, cats and parrots can be [tamed](#taming): a horse is tamed by riding it. Only the player's own wolves and cats are [healed](#healing-a-pet); no food heals a parrot, and horses, llamas and nautiluses, which some food heals, are left out.
- **Hoglins** are not fed, because they attack.
- **Pandas** are not fed, because they also eat bamboo when nothing comes of it, and **happy ghasts** are not, because only young ones eat.
- **On a lead**: no shears, which would cut the lead. When the player holds the lead, nothing else either, because they would let go of it.

## Limits

- **Water spreads** from where it is poured, up to 7 blocks far and down any drop. It washes off torches, crops and the like, and pushes the player. Take it back with the bucket.
- **Fire goes out** by itself, except on some blocks such as netherrack. While it burns, it hurts whoever walks into it.
- **Riding**: refused on a place, because a player who sneaks gets off.
- **In creative mode** nothing is used up, so food counts as eaten at once, also when the animal did not react.
- **When the server undoes it**, vanilla does not always tell the client that the bucket is as before. Until the server next sends that slot, the wrong bucket is listed.

## Errors

- `INVALID_ARGUMENT`
  - An argument is missing, not a whole number, or not a text.
  - `count` is less than 1 or more than 64, or there is no position.
  - There is no target, a part of a position, or both a position and an animal.
  - The item is not for a place, or not for that kind of animal. The hint says what it takes.
  - There is no such item, or `use` does not work with it.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NO_ITEM`: the player does not carry it, or no longer does; the reason lists what they carry to use.
- `CANNOT_REACH`
  - The player does not [get within reach](README.md#getting-within-reach) of the place or the next animal, or there is no such animal around.
  - A block, a mob or another source is in front of it from everywhere near; the reason names it. The hint says to break a block only when `break_block` would not refuse that, as it does beside water or lava.
  - To pour or to light something, no side of a block beside the place is in sight from anywhere near. To pour, something covers it.
  - Too little but the bottom of the ground is in sight from everywhere near, for a hoe or a shovel.
- `NOT_ALLOWED`
  - What is there is no source, or for a bottle no water.
  - One of the rules above for pouring, for fire, or for bone meal and ender eyes.
  - The tool or the honeycomb does nothing to the block now. The hint says what it is for, or the reason names what lies on the ground.
  - The composter does not take the item.
  - The beehive or bee nest is not full, or no campfire burns below it.
  - The place to cook on is no campfire, does not burn, or is full.
  - An ender eye is to be thrown in the nether or in the end.
  - The item does nothing to any animal of the kind now; the reason counts them.
  - The player is in spectator mode, or, for a place, riding or in adventure mode.
- `NOT_USED`
  - There is no room for the full bucket or bottle.
  - 5 animals did not eat, and there is another one; the hint says where.
  - No [cat](#cats-that-run-away) came near enough in 30 seconds.
  - For 3 seconds something was in the way, the player had a [screen with items](README.md#while-a-screen-is-open) open and the item was outside the hotbar, or the player was using an item.
  - The server undid it, used up no bone meal, did not confirm the milk, or did not answer within 5 seconds.
  - The ender eye did not fly, because there is no stronghold, or it was not in sight for long enough to tell the way.
  - The player respawned or changed dimension before the server had confirmed it. When it was confirmed, the answer is `OK`, as for the last ender eye from inside the ring.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### UseGameTest

On a platform at y=250 with a hole in it for the water. Every reply is exactly as expected.

Taken:

- With the mouse in the game and with the mouse free, and while the mouse keeps moving, water with a block behind it. The place is empty on the server, the full bucket is there, and the keyboard input is back.
- Water in the air, with nothing behind it that the crosshair could meet.
- Lava.
- Water that is back before the next tick, as between other sources when the game lags.
- Water with a single bucket and a full inventory.
- Water with one of four bottles, and with the other three in one call. The water stays.

Poured:

- Water beside a chest, which stays closed and dry.
- Water on the ground 3 blocks away while the client does 3 ticks at once, one more than at 10 frames a second. It comes to that place and not to the one behind it.
- Water beside lava, which becomes obsidian.
- Lava beside water, which becomes obsidian.

Refused:

- `NOT_ALLOWED`: water that flows, and stone. The error names the source beside it.
- Water behind a stone, and water behind other water. The player walks around and takes it.
- `CANNOT_REACH`: water below a stone, which the error names.
- `CANNOT_REACH`: water onto snow.
- `NOT_USED`: one of two buckets or bottles, with a full inventory.
- `NOT_ALLOWED`: lava and water that flows, with a bottle.
- `NOT_ALLOWED`: lava without water, and lava where the player stands.
- `NOT_ALLOWED`: water that holds up gravel, which would fall on the player.
- `NOT_ALLOWED`: water onto a torch, into water, into lava, and in the nether.
- `NO_ITEM` and `INVALID_ARGUMENT`: a bucket that the player does not carry, a block and a helmet. The errors list what they carry to use.

Waiting and stopping:

- Lava waits while a villager is in the place. When the villager stays, the answer is `NOT_USED`; when they go away, there is obsidian.
- Pressing B while it waits stops it: nothing is poured, and the keyboard input is back.
- When the server undoes it, the reply says so, also when that happens before the next tick, as with a server that is near. The same with a bottle, which only the client shows as full.

### CampfireGameTest

On the same platform.

- Flint and steel lights a campfire, a soul campfire, three candles in one place and a cake with a candle. They burn on the server.
- `NOT_ALLOWED`: a candle that burns already, a campfire full of water, tnt, and the campfire that the player stands on.
- `NOT_USED`: a campfire in which a villager stands. It does not burn afterwards.
- Three pieces of beef and, with `count=3`, the one potato for which there is still room. They cook until they are done, and `get_surroundings` lists them at the campfire.
- `NOT_ALLOWED`: another potato on the full campfire, and beef on a campfire that does not burn and on stone. Nothing is used up.

### HoneyGameTest

On the same platform, with more floor around it. No bees live in the hives.

- A bottle takes the honey out of a full bee nest on a soul campfire, and shears the honeycomb out of a full beehive on a campfire. The player has got it, and the hive is empty.
- `NOT_ALLOWED`: a beehive with `honey_level=4`, and a full one above a campfire that does not burn, which stays full.

### UseOnBlockGameTest

On the same platform, without a hole.

Lit:

- Fire on stone, with planks just out of its range to a side and above.
- The same when the player is taken to another dimension right after the server has confirmed it, before the next tick of the client.
- A nether portal, with planks right beside it.

Not lit:

- `NOT_ALLOWED`: with planks or tnt beside the place, 2 blocks to a side, or 5 above, and with planks in a hole beside it.
- `NOT_ALLOWED`: where the player stands, on a torch, and with nothing below.
- `NOT_USED`: where a villager stands, also when the player is taken to another dimension meanwhile.
- `CANNOT_REACH`: below a campfire when the player sees nothing else to click on. The campfire does not burn afterwards.

Bone meal:

- On wheat, which grows, and on a `grass_block`, which stays as it is. One is used up each time.
- On an oak sapling, which grows or not. The reply fits what happened, and the torch in the off hand is not placed.
- `NOT_USED`: on a single dark oak sapling. None is used up.
- `NOT_ALLOWED`: on ripe wheat, on stone, and on a `mangrove_propagule` that hangs from leaves and is fully grown. None is used up.
- `NOT_ALLOWED`: on a `grass_block` beyond the border of the world. The same for a hoe on dirt and a bottle on water there.

Ender eyes:

- Into a frame. One is used up.
- Into the last of twelve frames, which opens the portal. From inside the ring, the player is in the End soon after.
- `NOT_ALLOWED`: into a frame that has an eye, and into stone.

### UseToolsGameTest

On the same platform, with a shield in the off hand, with which vanilla does nothing to a block unless the player sneaks.

- A hoe makes farmland of `dirt` and `dirt` of `coarse_dirt`, and wears out by one use each. A shovel makes a path of a `grass_block`.
- An axe strips a log, which keeps its direction, also from below. It takes the wax off copper and then the rust.
- Honeycomb waxes copper. One is used up.
- `NOT_ALLOWED`: a hoe on stone and on dirt with grass on it, a shovel on dirt under water, an axe on copper without rust, and honeycomb on waxed copper.
- `CANNOT_REACH`: a hoe on dirt right above the player.
- Shears carve a pumpkin. Its face is toward the player, who has got 4 seeds. `NOT_ALLOWED`: once more.
- A shovel puts out a campfire. `NOT_ALLOWED`: once more.
- Seeds go into an empty composter, and then into the same one, where the reply fits what happened. One is used up each time.
- A pie fills a composter, and a stick takes the bone meal out, although it is there only a second later. `NOT_ALLOWED`: a stick on an empty one.
- A hoe on `rooted_dirt` and bone meal on a sunflower: the player has got the `hanging_roots` and another sunflower.
- With `count`: pies until the composter is full or none is left, an axe until copper has neither wax nor rust, and bone meal until wheat is ripe. On a full composter it only takes the bone meal out.
- Pressing B in between, once with a use on its way to the server and once right after the server has confirmed one: what the error says fits the number of pies that are gone.

[FarmingGameTest](place_block.md#farminggametest) goes on from the farmland to the harvest.

### UseOnAnimalsGameTest

On the same platform. The animals have no AI and stand still, unless it says otherwise.

Used:

- Shears on a sheep behind a lamb. The player has got the red wool, and stands where they stood.
- A bucket on a cow, a mooshroom and a goat, and one of two buckets.
- Wheat twice on two cows, with one call each. When they have AI again, there is a calf.
- Wheat on a cow behind a calf, and then on the calf.
- A cactus on a camel. The player does not get on it.
- Wheat on a cow with AI that walks to the player.

Refused:

- `NOT_ALLOWED`: the same sheep again, a sheep on a lead, a cow whose lead the player holds, a calf for a bucket, an armadillo that is rolled up, and two cows that were fed.
- `NOT_ALLOWED`: a cow that had young, also when the player gets more wheat meanwhile.
- `NOT_USED`: one of two buckets with a full inventory, and five chickens that had young, with a sixth farther away.
- `PAUSED` right after the click on a cow that had young: the error says that the use is not confirmed.
- A server that does not allow it: `NOT_ALLOWED` for shears, and `NOT_USED` for the only bucket, which the client shows as full.
- `CANNOT_REACH`: no cow, and one behind a wall without a way around. To a cow that is out of reach or behind a villager the player walks, and feeds it.
- `INVALID_ARGUMENT`: no target, two targets, a part of a position, and items on what they are not for. The hints list what each takes.
- `INVALID_ARGUMENT`: a wither rose and an open eyeblossom on a bee.
- `NOT_ALLOWED`: in spectator mode.

### TameGameTest

On the same platform. The animals have no AI, and the test moves them. It decides with which item an animal is tame, except where it says that vanilla does.

- As vanilla has it: 64 bones on a wolf, cod and salmon on a cat, and seeds on a parrot. The animal is tame on the server if and only if the reply says so, and the numbers fit what is gone.
- A wolf that the fourth bone tames, and one that none of three does.
- A wolf that walks 4 blocks away in between: the player goes after it, and `n` counts all bones.
- Pressing B in between, also while the player goes after a wolf: the error says how many bones were used up.
- `NOT_ALLOWED`: a wolf and a cat of somebody else, and an angry wolf. For the cat the reason is that it is somebody else's, because cod could heal it.
- A cat 14 blocks away, where there are monsters: the player stands still between 6 and 10 blocks from it with the cod in hand, also after it has gone on, and tames it once it is there.
- A cat behind the player: they never turn or move so fast that it would scare a cat. It does not come, and the answer is `NOT_USED`.

### PetGameTest

The pets do not walk.

- A wolf with 12 of 40 health gets 5 of 7 beef and is whole, also on the server. It still stands. To one 6 blocks away the player walks.
- With 2 beef it has 24 of 40 then, and `left=0`.
- `NOT_ALLOWED`, and no beef is gone: a wolf that is not hurt, and a hurt one that is somebody else's or wild.
- A hurt cat of the player's gets the cod, although a wild one is nearer. The next call is for the wild one.

### ThrowEyeGameTest

On the same platform, in a flat world with structures. The test asks the server where the nearest stronghold is, about 1750 blocks away. It decides which eyes break.

- With the crosshair on an end portal frame: the reply points to the stronghold exactly, and `eye` is where the eye lies on the server. One is used up.
- An eye that breaks where another one lies, one that a cactus destroys, and one that joins another one on the ground.
- An eye that the server does not show at first, as in a place that has just been loaded: the tool waits for it.
- An eye that the player picks up as it falls.
- Pressing B once the eye is 2 blocks away: the reply still tells the way. Pressing it at once: `PAUSED`. Either way only one eye has flown.
- 200 blocks to the side of the eyes before: the reply has the exact place of the stronghold.
- Less than 12 blocks beside the stronghold: `near=true` with the exact place, from high above and from below y=0. Pressing B while the eye is on its way there: the same place, from both heights.
- `NOT_USED`: an eye that is gone at once, and the inventory that stays open with the eye outside the hotbar.
- `NOT_ALLOWED`: in the nether.

`UseOnBlockGameTest`, whose world has no structures, checks that no eye flies there and none is used up.

### Not checked in the game

- That the ways of ender eyes are forgotten when the player leaves the world: only the unit tests forget them.
- A server that does not answer. That is a rule of its own in `ClickProgressTest` and `AnimalProgressTest`.
- Whether a cat that moves by itself comes to the player. That was only [measured](#cats-that-run-away).
- Riding, and what the player may do in each game mode. `use` and `place_block` share that, and `PlaceBlockGameTest` checks it.
