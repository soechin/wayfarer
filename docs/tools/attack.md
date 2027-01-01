# attack

Fights mobs of a kind for any purpose, such as defense, food or a drop, and picks up what they drop. It answers when one of them is dead and nothing else is after the player. It also lets [end crystals](#end-crystals) on their pillars explode by hand.

## Arguments

| Name | Meaning |
|---|---|
| `entity` | Kind of mob: `zombie`, `cow`; or `end_crystal`. `minecraft:` in front may be left out |
| `anyway` | `true` to fight even if that would likely kill the player; `false` when left out |

## Reply

```
OK killed=zombie n=2 pos=84,68,-17 also=spider with=stone_sword health=17 you=83,68,-16
got
- rotten_flesh n=3
- string n=1
```

| Key | Meaning |
|---|---|
| `killed` | The kind that was asked for. `died` instead when the player killed none of it, but something else did |
| `n` | How many of it were killed; left out when it is one |
| `pos` | Where the last one of it died |
| `also` | Other kinds that attacked the player meanwhile and were killed; left out when there are none |
| `with` | What is in hand now, `none` for the bare hand |
| `health` | The health that is left |
| `you` | The block in which the player's feet are now; left out when that is where they were before the call |
| `left_open` | The doors that they have opened on [the way](#the-way-to-a-mob) and that are still open, as with [goto](goto.md#reply); left out when there are none |
| `left_blocks` | The blocks that they have placed to climb and that are still there; several are separated by `;`. Left out when there are none |

An error names the last two in its reason.

The reply for an [end crystal](#end-crystals) has its own keys, which are told there.

### Drops

After the fight the player picks up what dropped, by the [rules for all tools](README.md#picking-up-what-drops), and stays where they got the last of it.

- Everything within 16 blocks counts that did not lie there when the fight began, whichever mob it is from. What something else has dropped meanwhile cannot be told apart.
- What the player has picked up during the fight is listed under `got`, too.
- When another mob attacks meanwhile, the reply comes at once with what they have got so far, and they [fight back](README.md#fighting-back).

## How it fights

When a mob attacks during another tool or between two calls, the player [fights back by themselves](README.md#fighting-back) in the same way.

The player keeps moving, by the same rule against every kind of mob. In each game tick they compare standing with walking or sprinting in each of 8 directions, a little more than a second ahead, and also to go on in another direction once they have hit, unless a creeper swells. For each they work out which blows, arrows and explosions would land and when: from where the mobs are and how they walk, how often their kind strikes, and when each of them struck last. What comes first in this list matters more:

1. Not to slide into lava, fire or a drop so deep that nobody survives it.
2. Not to die. A small risk, below about 1 in 20, counts as none.
3. When they have waited for a second without getting on: to hit something within the next one, or else to go to where they want to be the shortest way.
4. To lose the least health until the end of the fight: what lands in that time, less what their hits save later. When a blow would throw them over a drop, or when they step down one themselves to get away from the blows, the fall counts as well, by how deep it is: lava, fire or a drop without a floor in sight costs all of their health.
5. To hit as soon as possible, but not to let a creeper explode for that, because it takes the blocks with it.
6. To keep the mobs farther away than they reach, and a creeper that swells as far as possible.
7. To get to where they want to be: at the mob, or behind something.

Neither to step aside nor to block comes first by rule. Where there is room to go back, that costs less, and where there is none, the shield does.

The rest follows from how vanilla works:

- **A mob that hits**: every hit that counts pushes it away, however little it hurts, and counts again after 10 game ticks. The player also reaches farther than most mobs. So they hit it as soon as it is in reach, step back while it recovers if it would get to them, and step up to it when it does not come.
- **Several**: they hit them by turns, and step to where the others do not surround them.
- **An archer**, which is whatever attacks from afar, such as a skeleton, a pillager or a blaze: they run to it and step out of the way of its arrows, also when a hit on it has to wait for that. [Fireballs](README.md#fireballs) they hit back, or stop with their shield. When there is no way to it, as to one on a tower, they [shoot back](#the-bow), and without a bow or with too little health for that they go where it does not see them. That is rather a place that none of the archers around would see, and only where there is none, one out of sight of those that see them now.
- **A creeper**: they hit it, get more than 7 blocks away while it swells, and come back when it has stopped. If it explodes nevertheless, they are out of its range. With a shield, they stay behind it when other mobs would hurt them on the way, and then the creeper does explode.
- **A calm neutral mob**, such as an enderman: it does not strike before it is hit, so they [go to it](#hunting) and hit it as soon as it is in reach, without waiting for a good moment.
- **What they cannot win**: they [get away](#when-the-fight-would-kill-the-player).

For all of that:

- They get to a mob [wherever `goto` gets](#the-way-to-a-mob).
- They sprint only when they are not too hungry for it, as in vanilla.
- In water, they swim ashore first, and on the way hit only what comes into reach, because they are slow there and can hardly step aside. A shore counts that they find within about 20 blocks.
- In water without such a shore, and up on a ladder or a vine, they do not step aside, turn to the nearest mob or archer, and hit and block as on the ground. They slide down the ladder to the floor meanwhile. Where it ends so high that the fall would hurt, they hold on.
- They work out how high up they are at each moment, too: how far they reach from there, and whether a mob that stays where it is can strike them there. So they get down to one that they do not reach from above, where the fall does not hurt and a blow down there would not throw them to their death.
- A mob that is after them but does not get nearer, because it stands or goes to and fro, does not count as coming, so they go to it.
- A mob that is after them is waited for, for at most 10 seconds. Archers count within 16 blocks, others when they can be there within 3 seconds: a zombie from about 10 blocks away.
- A player who leans out over a drop that would hurt them, or that has no floor to land on, as to place a block there, first steps back.
- While the player uses an item, it waits, for at most 3 seconds. An [open screen](README.md#while-a-screen-is-open) does not matter.
- The mob that is hit has a red outline, see [On the screen](README.md#on-the-screen).

### The way to a mob

Where [goto](goto.md) gets, the player gets in a fight, too:

- **Doors** and trapdoors above a ladder they open by [the same rules](goto.md#opening-doors). They close them once they are through and go on to somewhere else. When nothing is after them any more and they have picked up what dropped, they go back to those that are still open and close them, for at most 10 seconds.
- **Fires** they [put out](goto.md#fires).
- **Ladders and the like** they climb.
- **Walls of 2 and 3 blocks** they climb with [blocks under their feet](goto.md#climbing-walls). In a fight these blocks stay, because to dig them away takes time. Measured, that gets them up 2 blocks in 26 ticks and 3 blocks in 37 to 39.

They begin with a closed door, a fire or a wall only when nothing is in reach or about to hit them, and the mob to which they go does not come by itself. What shoots at them can hit them meanwhile. When a mob comes into reach, they leave it at that and fight. After each door, each fire and each wall they look for the way anew, because the mob has moved.

A door that only a pressure plate opens counts as a wall here: it closes again before they have looked for the way on.

### The shield

With a shield in the off hand, where [equip](equip.md) puts it, the player raises it by themselves when they stand while a mob attacks them, also before the first blow. In vanilla they can hardly walk behind it, so they stand there only where moving is no better, as in a tunnel or on a stairway:

- A shield stops only what comes from the front. So they face between the mobs when all that is coming is in front then, and otherwise what comes next.
- To hit, they lower it, click and raise it again in the same game tick. In vanilla it blocks again 5 ticks later.
- They hit when that saves more health in the rest of the fight than it costs now. That is mostly right after a blow. When they have got nowhere for a second, they take the best moment of the next one.
- Before mobs that would disable it or wear it off fast they leave it down, also where there is no room to step back. In vanilla an axe, as vindicators and piglin brutes have, and the blow of a warden disable it for 5 seconds. Slimes and magma cubes hurt whoever they touch in every game tick, and each time wears it off. When other mobs attack as well, or arrows come, they raise it against those.
- Some mobs throw the player also when the shield stops the blow: hoglins and zoglins by about 2 blocks, 4 at most, in any direction, a ravager every other time by about 8 blocks straight away from it. So near a drop or lava they stand behind it only where nothing else costs less.

### Hunting

The player goes after one of the kind that was asked for when it does not come by itself and is at most 32 blocks away, as far as other tools [walk](README.md#getting-within-reach) to something:

- **An animal that does not hit back**, which runs away from the first hit. That includes those that only hunt others, such as a fox or a frog.
- **A mob that hits back but is calm** or has not seen them, such as an enderman. When there is no way to it and they can shoot it, they take [the bow](#the-bow) instead. Whether the fight [would kill them](#when-the-fight-would-kill-the-player) they work out before they set out, and again right before the first hit.

How they go after it:

- On [the ways of `goto`](#the-way-to-a-mob), with the same rules for danger. To an animal, also one that hits back such as a wolf, they go only where the way is open: one behind a closed door or up on a wall may belong to somebody. A fire is in the way there, too. They look for a new way at most once a second, when it has moved.
- They [sprint](goto.md#sprinting) on the same conditions as with `goto`. Measured in 64 hunts with a stone sword, which began 20 blocks away from the animal, half of them with too little food to sprint: from the call to the end it took 89 instead of 119 ticks for a cow, 90 instead of 120 for a sheep, and 107 instead of 126 for a pig. An armadillo rolls up when somebody sprints near it, and took one hit more but as long as before.
- When it is in a place without a way for a moment, as in the middle of a jump, they go on to where it was.
- They hit an animal with the full charge, which takes the fewest hits.
- One that was hit comes first, then grown ones, then young ones, which drop nothing. Of these, the nearest.
- When there is no way to it, but it could walk to them, as from a ledge below, they go as near as they get, and hit it from there if they reach it.
- One that could not walk to them either is likely in a fence, so they do not go near it for that.
- One that they do not get to within 3 tries is left for the next, also when they come past it.
- They stay after it however far it runs or teleports, and give up after 30 seconds. The reply says where it is by then, and where they are.
- When a mob attacks meanwhile, also the one that they go after, they fight it first. If it cannot come, they go on with an animal that is in reach.

### The bow

The player fights by hand wherever they can. They take a bow only for a mob that hits back and to which there is no way, such as a ghast, a blaze in the air or a skeleton on a tower. When there is a way to another one that is after them, they fight that one first.

- They need a bow and any kind of arrow, and have to see the mob. It can be up to 64 blocks away.
- They also shoot at one of the kind that was asked for when it is calm or has not seen them, if there is no way to any that they see. To such a one a long way around counts as well, and they [take it](#hunting). In a fight only a way counts that they find within about 20 blocks.
- They stand still, draw the bow fully and aim where the mob will be when the arrow gets there, by how it has moved in the last ticks. That takes a little more than a second for each arrow.
- When an arrow or the like is about to hit them, they put the bow down and step out of its way, and then draw it anew. When they can shoot first and still step aside after that, they do. Where there is no room, as in a trench, they stand behind the shield in their off hand, if they have one. What can be hit back, such as the fireball of a ghast, [they hit back](README.md#fireballs). With a shield, they stop other fireballs with it, because one that misses sets fire to the ground.
- When that has kept them from shooting for 5 seconds, as several archers at once can, they hide. Where there is nothing to hide behind, or with `anyway=true`, they shoot their next arrow whatever comes.
- When something comes nearer so fast that it would be in reach before the arrow flies, they put the bow down and fight that by hand.
- After each arrow they look again. One that has come down to them, or to which there is a way now, they fight by hand.
- In water and on a ladder they do not shoot, because nobody knows from there where there is a way.
- They shoot only when the arrow meets nothing else on its way that must not be hit: a player, [what is spared](#what-it-does-not-hit), or a mob of another kind that is not after them. An arrow that would end in a decorated pot, a chorus flower or TNT is not shot either.
- They shoot only when their health lasts until all archers that see them are dead: as if each hit with every shot, as often as its kind shoots, and with one shot more. A skeleton shoots every 3 seconds, and on hard every 2. Most of these miss a player who steps aside, so that is rather too careful. Otherwise they hide, or the answer to the call is `NOT_ALLOWED`. `anyway=true` shoots all the same.
- After 3 arrows in a row that have not hurt it they leave it. So now and then they leave a phantom that they could hit: without this limit, arrows hurt phantoms 1393 times, and 66 of these times it took more than 3.
- Not shot are those that an arrow does not hurt: endermen, breezes, a closed shulker, and a wither with half of its health or less.
- A bow that is enchanted and about to break is spared.
- The arrows stay where they are, but those near the player are picked up in vanilla when they walk over them.

Measured in the game, with mobs that flew as they liked, on open ground and without a delay of the network. 6 of each kind were shot, and all were killed. Of the arrows hit: 12 of 12 at ghasts, 18 of 18 at blazes, 11 of 13 at vexes, and 16 of 27 at phantoms.

Measured with archers on a pillar 5 to 9 blocks away, which had 60 health and stayed there, 6 fights of each kind. This is how much health a fight cost a player who stood still, as they did before, and one who steps aside:

| | Standing still | Now |
|---|---|---|
| Skeleton, stray, bogged, parched | 6 to 11 | 0 |
| Skeleton on hard | 26 | 0 |
| Drowned with a trident | 23 | 0 |
| Pillager, piglin with a crossbow | 7 and 3 | 1 |
| Blaze, without a shield | 9 | 0 |
| Witch, whose potions splash, in 24 fights | 6 | 4 |
| Skeleton, on a ledge above a drop | 10, fell in 6 of 6 | 0, fell in 0 of 6 |
| Skeleton, in a trench one block wide | 8 | 9 without a shield, 2 with one |
| Two skeletons | 15 | 1 |
| Two skeletons on hard | 37 | 2 |

In the trench it was 12 fights. A single one took up to twice as long to kill as when standing still, and a skeleton a fifth longer. Of the two skeletons, both were dead after 40 seconds in 2 of 6 fights, and on hard in none: the player hid from them for almost half of that time.

For blocks and for end crystals from afar, there is [shoot](shoot.md).

### The ender dragon

It flies in circles, and lands now and then on the fountain in the middle of the end. There it sits for up to a minute, looks around, roars and breathes. A sword is enough to kill it, and a bow only helps:

- They wait 17 to 19 blocks away from the middle. It does not come that far when it lands, and still looks for them there.
- When it sits, they run to its head and hit that or its neck. In vanilla only these take the full damage, all other parts a quarter. When they get to neither, they hit what is in reach.
- They stand where neither its breath nor its head or neck gets to them, as far as there is such a place. On the way there they keep away from the head and the neck, too, rather through a few blocks of breath: a touch takes 10 health at once, and the breath 3 a second. They pass through there only when there is no other way. When it flies at them, they [get out of its way](README.md#a-dragon-that-flies-at-the-player), or raise the shield when there is no time for that. Its wings still push them away now and then.
- While it flies and is not more than 40 blocks away, they shoot at it if they carry a [bow](#the-bow) and arrows. They aim at its neck, where an arrow takes its full damage, and at another part when no arrow gets there. In vanilla arrows do nothing to it while it sits.
- What else attacks them meanwhile, they fight first, in the same way as always, and then go on with the dragon.
- They keep out of clouds of its breath, and go away from where one of its fireballs is about to hit. Between two calls they [do so by themselves](README.md#dragons-breath).

As long as there are end crystals, the answer is `NOT_ALLOWED`, because these heal it. The AI first shoots them with [shoot](shoot.md#end-crystals), which takes a bow and about a dozen arrows, or lets them explode [by hand](#end-crystals). `anyway=true` fights all the same.

It takes several calls. One ends when the dragon flies up again after 85 seconds or more, or when the player has so little health left that its next pass could kill them, which is a blow of its head and a second in its breath. They first go back to where they wait, until it no longer flies beside them, and the error `NOT_KILLED` says how much health the dragon has left. A call does not begin with too little health either, except with `anyway=true`. On hard, full health can be too little without good armor, and the hint says so. When the AI calls again soon, the dragon has got nothing back.

When it is dead, they wait beside the fountain, out of what falls from it, until the way back opens:

```
OK killed=ender_dragon with=iron_sword health=20 end_portal=1,60,0 hint="the end_portal takes you back to your spawn: call enter_portal there when you are done here"
```

`end_portal` is left out when it has not opened yet, and the hint then says how to find it.

Measured in the game, with a dragon that did as it liked, on normal difficulty, with an iron sword, 64 steaks and no end crystals. Between two calls the player ate until their health was full:

| Worn | Won | Calls for each |
|---|---|---|
| Full iron armor | 30 of 31 fights | 1 to 4 |
| No armor | 14 of 18 | 1 to 5 |

Most who died were hit several times by its wings as it swooped down, and then fell from high up, against which armor does not help. With 2, 4 or all 10 end crystals left, none of 8 fights was won, with up to 14 calls each.

### End crystals

An explosion of an end crystal right beside the player is deadly, but not when a block hides them. With `entity=end_crystal` one call does all of it, for the crystal whose pillar is the nearest to walk to:

1. They go to the foot of the pillar and place blocks under their own feet, by the same rules as [make_path](make_path.md), until they are up beside the crystal, 3 blocks from its middle. Beside a wide pillar they step onto it at the top. When they are on the pillar already, they begin there.
2. They break the iron bars of a cage that are in their way, and place a block between themselves and the crystal.
3. They hit the crystal over that block, but only when nothing of their body shows to where it explodes. That costs 1 health without armor.
4. They come down over their blocks and take them away again.

```
OK killed=end_crystal pos=33,95,24 left=9 health=19 you=33,61,19
```

| Key | Meaning |
|---|---|
| `killed` | Always `end_crystal` |
| `pos` | Where it was |
| `left` | How many others the player still knows of on their pillars |
| `health` | The health that is left |
| `you` | The block in which the player's feet are now |
| `helper_blocks` | Blocks of the way up that are still there, as when something pushed the player off them; left out when there are none. An error names them in its reason |

- It takes one block for each block of height, and up to two more to hide behind. Any that [make_path](make_path.md) stands on will do.
- Left alone are those that [shoot](shoot.md#end-crystals) leaves alone, too: one that a player has put there, and one with somebody within 12 blocks who must not be hurt.
- When it ends early while the player is up there, such as by a pause or by the breath of the dragon, the next call goes on from there, or comes down first when that crystal is gone.
- They do not step into [dragon's breath](README.md#dragons-breath). They go around it to the pillar, and when it is on the only way there, on the way up or on the way down, the call ends at once. Then the player stays where they are, and the next call goes on from there.
- When something moves them off, they wait until they have landed, for at most 10 seconds, and then the answer is `NOT_KILLED`.

**With the ender dragon around** it throws the player off now and then. So the answer is `NOT_ALLOWED` when a blow of its head and the fall from up there would together cost them all of their health and they carry no `water_bucket`, which they [pour out by themselves](README.md#falls), and also when they have too little health for a pass of the [dragon](#the-ender-dragon). `anyway=true` climbs all the same.

Measured in the End on normal difficulty, with a dragon that did as it liked, and up to 30 calls in a row. The player ate between them:

| Carried | What happened |
|---|---|
| Blocks, no `water_bucket` | In 6 climbs the dragon pushed the player off 5 times, and each time the fall killed them |
| Blocks and a `water_bucket` | In 6 rows of climbs, 23 crystals exploded, and in one row none was left in the end. No fall hurt anybody. In 4 rows the player died before that: 3 from blows of the dragon, and 1 whom it threw off the island |

The dragon breaks the blocks that it touches, but not end stone, obsidian or iron bars, as in vanilla. So a way up of dirt can have a gap when the player comes back to it. Then [make_path](make_path.md) brings them down.

### The weapon

It takes what kills the mob the soonest, from the whole inventory, as [break_block](break_block.md) does with tools. While a [screen with items](README.md#while-a-screen-is-open) is open, it takes only what is in the hotbar.

- What is precious or enchanted and has 10 uses or fewer left comes last.
- A sword also hits what stands beside the mob. It is not used when that is something that must not be hit, or a calm neutral mob.
- Spears are not used, because they do not hit what is clicked on.

## What it does not hit

- Players.
- Villagers, wandering traders, golems and allays.
- Mobs that are tame, have a name or are on a lead.

Everything else can be attacked. An animal of the player in a fence looks like any other. When the fence is closed the player does not get to it, but next to the fence they hit it. So the description tells the AI to stand farther away from the fence, so that they go to one outside. When there is no way to any of them, the hint of `NO_PATH` tells it to look for others farther away, and only when there are none, to ask the user first. When the user agrees, it goes in through the gate, because from outside the player reaches only what is next to the fence.

## When the fight would kill the player

Before it begins, the tool works out what it will likely cost:

- **What one hit costs**, from the damage of a mob of that kind, size and age, its weapon, the difficulty, and the armor of the player.
- **How often it hits**: never when a player who steps back after each hit can hit it again before it gets to them. That holds for nearly all mobs where there is room to push them away. Without it, as on a stairway or below a low ceiling, it strikes as often as its kind can: most mobs once a second, a hoglin every 2 seconds, and a slime all the time. Slimes and magma cubes get on only with their jumps and rest in between, so they come later than their speed says.
- **How many there are**: each one after the fourth is counted with one hit.
- **Arrows**, fireballs and the like: one from each archer, and one more.
- **An explosion**: only when there is no room to get away from the creeper.
- **How long it takes**, from its health and armor, and the best weapon of the player.
- **What a shield stops**, when the player holds one: explosions, and the blows of what is not pushed away, except of mobs before which it [stays down](#the-shield). The more mobs strike, the less often there is a moment to hit between their blows. That one strikes earlier than usual, while the shield is down for a hit, is counted as often as it was measured.
- **Nobody who helps**: the wolves of the player, for example, are not counted. The odds are as if the player were alone, here and when they fight back by themselves, so with wolves beside them the tool is at most too careful.
- **Which others join in**: hostile mobs that are after the player already, and for neutral mobs except endermen the others of its kind around it.
- **How much room there is** where the player stands. Before they [go to it](#hunting) there counts as enough, because that shows only where the fight begins.

One hit more is added, because it depends on chance. When that is as much as the health of the player or more, it does nothing and answers the number. The golden hearts of absorption count as health here. With `anyway=true` it fights.

During a fight the player works that out again every second, with the health that is left. When it is too much, they get away:

- Only when they are faster than all of the mobs that strike, and it is the blows that would kill them. From an enderman or a warden nobody gets away, so they fight on. Nobody gets away from arrows either, but an archer among slower mobs is no reason to stay with these.
- To a place 20 blocks from all of them, on ways that [goto](goto.md) takes. First they get away from the mobs: a way that leads nearer to one of them counts as five times as long. Among the others, they rather take one toward where they were going before.
- It is over when nothing is within 16 blocks. The reply is then `ERR NOT_KILLED | you have got away from the mobs`, with the place and the health. The hint is to eat and let the health come back before the next attack. Better weapons and armor come first only when the player has to get away once more.
- With `anyway=true` they fight to the end.

## Limits

- **Not every blow can be avoided.** On open ground, a single mob as a rule costs no health. These still hit now and then:
  - An archer from close by or in a narrow place, and several of them. Of the arrows of two skeletons on open ground about 1 in 25 hits a player without a shield.
  - Many mobs at once.
  - A fast or heavy mob, such as an enderman or a ravager, in a small room or with a wall, a drop or lava behind the player.
  - A mob that is right beside the player when the fight begins.
  - A mob where there is no room to step back, also when the player has a shield: now and then it strikes just while that is down for a hit.
- **What a hit leaves behind**, such as fire, poison or levitation, is not in that number.
- **A shield wears out** with each blow, and an [event](README.md#events) tells when it is about to break. How often it still holds is not in that number either.
- **A creeper** breaks blocks when it explodes.
- **Mobs that fly** are only hit when they come into reach, or with the [bow](#the-bow).
- **Arrows stray**, as in vanilla: of those at a target as wide as a player 64 blocks away, about 1 in 5 misses. One at a mob that turns while the arrow flies misses, too, and so do more of them over a slow connection.
- **Knockback** can push the player off an edge or into lava.
- **Enchantments** do not count, neither for the weapon nor for the armor.
- **Paused right after a click**: that hit still counts.

## Errors

- `INVALID_ARGUMENT`: `entity` is missing or not a text, `anyway` is not true or false, or there is no such mob.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `CANNOT_REACH`
  - There is none of the kind near the player.
  - There is no [end crystal](#end-crystals), no room beside it, or it is too far away for one call.
  - The next one to [go after](#hunting) is more than 32 blocks away.
  - There is no way to where the [ender dragon](#the-ender-dragon) lands. The reason says where that is.
- `NO_PATH`: there is no way to those that the player [goes after](#hunting), for the reasons of [goto](goto.md). It names the place of the nearest. When no way was found, the hint leads to others: for an animal as [in a fence](#what-it-does-not-hit), and for a monster with `goto` to this one when there are none, which says what else to do. For an end crystal, it names where the way up begins, or says that dragon's breath is in the way.
- `NO_ITEM`: there are too few blocks to get up to an [end crystal](#end-crystals). It says how many it takes.
- `NOT_ALLOWED`
  - All of the kind near the player are spared; the reason counts why.
  - The fight would likely kill the player, and `anyway` is not `true`.
  - End crystals heal the [ender dragon](#the-ender-dragon), and `anyway` is not `true`.
  - An [end crystal](#end-crystals) was put there by a player, or would hurt somebody. Or the player has 2 health or less, the way up and down would take longer than a call, or a blow of the dragon and the fall would kill them while it is around.
  - The player is in spectator mode.
- `NOT_KILLED`
  - None came into reach for 10 seconds.
  - An arrow or the like hurt the player, who gets neither to the archer nor behind something, and cannot shoot back.
  - The player got away, because the fight would have killed them.
  - The creeper blew up.
  - The one that they [went after](#hunting) got away: it was not in reach after 30 seconds.
  - 3 hits in a row did nothing.
  - The [ender dragon](#the-ender-dragon) is still alive, but the player has fought for long enough or has too little health for more, or it is out of sight.
  - The player was moved off the way up to an [end crystal](#end-crystals), it exploded before they hit it, or it did not explode.
  - The player used an item for 3 seconds.
  - It took more than a minute, or more than 140 seconds against the ender dragon or for an end crystal. If mobs are still after the player, they [fight on by themselves](README.md#fighting-back).
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died meanwhile.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back) before the call, and the AI has not been told of that yet. A fight that has begun goes on.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or meanwhile.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

When one of the kind is dead already, the reply is `OK` although it stopped for one of the first reasons of `NOT_KILLED`.

## Tests

### AttackGameTest

Killed, with the reply as expected:

- A husk and a cow, with a stone sword from the inventory instead of the cobblestone in hand.
- A zombie that comes from 5 blocks away, with a bare hand and without losing any health.
- A cow that is 5 blocks away, and not the calf next to the player. The player has got its meat, stays there, and the reply says where that is.
- A cow that is free, although one in a fence is nearer.
- A cow that is 32 blocks away, and goes 3 blocks farther once the player is on the way.
- A cow 24 blocks away that is in the air for a while, as in a jump. The player walks on meanwhile.
- A cow 24 blocks away: with 19 food points the player sprints to it, and with 18 they walk.
- A cow on a ledge below the floor, to which there is no way, but which could walk to the player.
- A frog that is 5 blocks away.
- A calm enderman that is 5 blocks away, and one that begins 24 blocks away and is moved to and fro as fast as one that strolls.
- An enderman that is 40 blocks away all at once after the first hit, as when it teleports. The player goes after it and kills it there.
- A husk behind glass. They go around that, and do not stop behind it once they have hit the husk.
- A cow in reach, although a husk in a cage nearby has hurt the player during the fight, or was after them already before it.
- A cow behind a wall with an open door in it.
- A husk beside a villager, without the sword; the villager is unhurt.
- A warden with 1 health left, with `anyway=true`, or without it when the player has 28 health more in golden hearts.
- A hoglin without it, behind a shield. Its blow costs no health but uses of the shield, which is down again afterwards.

Not attacked:

- `NOT_ALLOWED`: a villager, a cow with a name, a tame horse, a warden without `anyway`, a wither skeleton of which one hit would kill the player, and anything in spectator mode. When the player loses health on the way to a calm wither skeleton, they do not hit it either. For one of 9 zombified piglins 24 blocks away they do not even set out.
- `CANNOT_REACH`: a kind of which there is none.
- `NO_PATH`: a cow in a fence, and an enderman on a pillar.
- `INVALID_ARGUMENT`: a mob that does not exist.

### FightMovesGameTest

- On stone and on soul sand, the player slides on as the mod foresees it.
- A creeper costs no health, whether it is killed or explodes.
- Neither does a hoglin with 20 health, which a hit hardly pushes, with a stone sword. The fight begins when it comes.
- When a skeleton aims with its bow from 9 blocks away, the player goes there and kills it.
- On the tip of a stalagmite, they step down first, and then go to the husk that has hurt them and kill it.
- When a skeleton on a pillar shoots, the player goes behind a wall. The event says `stopped=out_of_reach`.
- When another skeleton is after them that does not see them yet, they go where neither of the two sees them.
- What a husk drops meanwhile where the skeleton sees it, they leave there. The event says where that is.
- For a husk that cannot come over a drop, they wait 10 seconds. The event says `stopped=out_of_reach`, and no other fight begins right after it. When it stands before them, they kill it at once.
- They get more than 16 blocks away from an angry zombified piglin whose blow would kill them, although it does not look angry for a moment. The event says `stopped=got_away`.
- With a sword and a shield, they kill two husks that come down a stairway where there is no room to step back. The shield stops blows meanwhile.
- When a husk that does not move hurts a player who stands in the doorway of an open door, they leave the doorway on either side, go to it and kill it.
- They drop down to a husk 3 blocks below the floor on which they stand, and kill it, also when it is under that floor and there is only one row of blocks to land on.
- So they do to a hoglin on a narrow ledge, when the ground beside that is 5 blocks deeper.
- With vines around them that hang down to the floor, they walk out of these to a husk, and kill it.
- So they do from the foot of a ladder.
- They go through an open door to a husk that does not move, with the hinge on either side.
- Through a closed door of oak they go to a husk as well, and kill it. Behind one of iron they do not try to walk through it, and the event says `stopped=out_of_reach`.

### FightWaysGameTest

The mob does not move. It is a husk that has hurt the player, or a calm enderman for which the AI calls `attack`; behind the door, on the walls and on the ladder it is first the one and then the other:

- Behind a closed door: the player opens it, kills the mob, and the door is closed afterwards. Also with a shield in the off hand.
- So near behind it that they hit it from the doorway. The door is closed afterwards, too.
- After pressing B behind the door that they have opened, the error says `left open: oak_door`.
- On a wall of 2 and of 3 blocks, with dirt: they get up and kill it, and `left_blocks` says where the 1 or 2 blocks are. Without blocks the event says `stopped=out_of_reach`.
- On a wall of 5 blocks with a ladder.
- `NO_PATH`: a cow behind a closed door, which stays closed, and a cow on a wall of 2 blocks, for which no block is placed.

### BowFightGameTest

With a stone sword, a bow and 20 arrows:

- A skeleton to which there is a way is killed with the sword. No arrow is gone.
- To a calm husk 28 blocks away on the same floor they walk, and kill it with the sword. No arrow is gone.
- A skeleton on a pillar shoots, and the player kills it with the bow.
- With 7 health they go behind a wall instead, and the event says `stopped=out_of_reach`.
- A calm husk on a pillar and a ghast 23 blocks away are killed with the bow when they are asked for, without losing any health.
- A blaze is not shot when it would kill the player first. The answer is `NOT_ALLOWED` and names how much health it could cost.
- With a calm zombified piglin in between, no arrow flies, and the answer is `NO_PATH`.
- When a husk comes while they shoot at a skeleton on a pillar, they kill it with the sword, and the skeleton with the bow.
- When the bow breaks with an arrow, the fight goes on without it.
- At a husk on a pillar that nothing hurts they shoot 3 arrows, and then the answer is `NOT_KILLED`.
- When a skeleton comes down from its pillar after the first arrow, they kill it with the sword.
- To a calm husk on a pillar to which a long way around leads over a bridge they walk, and kill it with the sword. No arrow is gone.
- A skeleton on a pillar shoots straight at where the player stands, each time at a later moment of their own draw. They kill it with the bow and lose no health: on open ground they step aside, and in a hole of one block they raise the shield. When they see it raised, the server does as well, also right after a shot.
- When two skeletons shoot so fast that there is never the time for an arrow, they go behind a wall. No arrow is gone, and the event says `stopped=out_of_reach`.
- When two skeletons on pillars, which would kill them, draw their bows after such a fight, they do not begin another one.
- Clay pigeons: blazes without a will of their own, which the server moves the same way each time. They fly across at 3 and at 6 blocks a second, toward the player, and up and away. Each is killed with at most 4 arrows, which is as many as a blaze needs. One that is nearly dead flies across at 20 blocks a second, and the first arrow kills it.

### DragonGameTest

With a dragon that sits in one place, and an iron sword:

- They kill it without losing any health when it only looks around, also with a cloud of its breath in front of its head.
- When it breathes at them, they get out of the cloud without touching its head or its neck, and then kill it.
- When a husk attacks meanwhile, they kill that, too, and the reply says `also=husk`.
- One that is held in the air 24 blocks away is killed with the only arrow, which has to hit its neck or its head for that.
- When one charges, on a fixed path so low that its wings and its head would touch the player, they get out of its way and come back. They lose no health, and their shield is as new. The same during a `goto`, which gets to its target afterwards.
- On a beam 8 blocks long they do not get out of its way. With so little health that it would kill them, they go to the end where only a wing touches them, which takes at most 100 from their shield instead of 212, and lose no health.
- On a single block 30 blocks above the floor they stop behind their shield instead, and neither lose health nor move.
- On the floor and with all of their health, when it comes from too near to get out of its way, they lose health, and their shield stays as new.
- When the player loses health on the way to it and is thrown into the air, the answer is `NOT_KILLED`, and they are then 17 to 19 blocks away from the middle.
- With too little health they do not stop as long as it flies right beside them.
- `NOT_ALLOWED`: while there is an end crystal, and with too little health. With `anyway=true` they kill it all the same.
- `CANNOT_REACH`: from a block with no way to the middle.

Its breath, while no fight goes on:

- When a cloud appears at the player while the AI thinks, they walk out of it before it hurts them, so far that it does not get to them when it grows. The next `goto` ends with `ERR ATTACKED`, and `get_status` says `with=dragon_breath out=true`.
- When it appears while they eat, `eat` ends with `ERR ATTACKED`, and so does a `goto` meanwhile.
- They get away from where a fireball is about to hit, and it leaves its cloud more than 4 blocks away from them.
- From 45 blocks away from the middle they do not go there, but only as far as the cloud can grow.
- From a block with no way out, `get_status` says `way_out=false`, once.
- In creative mode they stay where they are.

### CrystalGameTest

On pillars 8 blocks high, built as vanilla does, without a dragon that moves. Exploded, with the reply as expected, no block left over, and at most 1 health lost:

- One on a narrow pillar with dirt, one on the widest with cobblestone and a pickaxe, and one in a cage with netherrack and a pickaxe.
- After a pause on the way up, with the next call.
- From the top of the pillar, after a pause up there. The player comes down over the blocks from before.
- Behind a cloud of dragon's breath, which is still there afterwards.
- With the next call, after dragon's breath above the player has ended the one before.
- With dragon's breath below the player. They stay on their blocks, and a call after it is gone brings them down.

Not exploded:

- `NOT_KILLED`: when the player is moved off the way up. The error names the blocks that are left.
- `NO_PATH`: with dragon's breath all around the pillar, above the player on the way up, and below them on the way down.
- `CANNOT_REACH`: when there is none.
- `NO_ITEM`: with one block too few.
- `NOT_ALLOWED`: one beside a pillar that is too high to dig the cobblestone away by hand in time, one that a player has placed, one with a villager beside it, and one so high that a blow of the dragon and the fall would kill the player, with a dragon around and without a `water_bucket`.

### Not checked in the game

- The whole fight with a dragon that does as it likes, and the end crystals while it flies around, because that depends on chance.
- How often an arrow hits a mob that moves as it likes. That depends on chance.
- Animals and calm mobs that move as they like. In the scenarios they stand still, or are moved the same way each time.
- How much health a fight against an archer or several mobs costs. That depends on chance.
- The other reasons for `NOT_KILLED`, which the unit tests check. Pausing and leaving the world work as for every action, and `PlayerControlGameTest` checks that.
