# Tools

The AI plays through these MCP tools. Each page gives what the tool is for, a sample reply, and its errors.

| Tool | What it tells the AI |
|---|---|
| [get_status](get_status.md) | Whether it is paused or in a world; position, health, food, armor, game mode, difficulty, items, and when there is something to tell, air, experience, effects and the unfinished building |
| [get_surroundings](get_surroundings.md) | Position, the block underfoot, biome, time of day, weather, nearby mobs, animals up to 64 blocks away, items that lie around, and nearby blocks worth knowing about |
| [find_blocks](find_blocks.md) | Where the nearest blocks of up to 8 kinds are that it names, up to 64 blocks away, and which of them there are none of |
| [find_mobs](find_mobs.md) | Where the nearest mobs of up to 8 kinds are that it names, up to 128 blocks away, and which of them there are none of |
| [inspect_area](inspect_area.md) | Which block is where in a box of at most 1000 blocks, with states such as the age of wheat, and what of it is not loaded |
| [find_places](find_places.md) | Where the chests, beds, portals and stations are that the player has used in this world, and what was in the chests, at any distance and also from before a restart |
| [find_dark_places](find_dark_places.md) | Where in a box of at most 32,768 blocks it is so dark that monsters appear, always or only at night: how many places, and a few that lie apart |
| [take_picture](take_picture.md) | What the world looks like, as a picture: from the eyes of the player or from up to 64 blocks above them, with a block that the AI names in the middle |
| [read_text](read_text.md) | What stands on a sign, in the book on a lectern within reach, or in a book that the player carries |
| [goto](goto.md) | Walks to a block position, opens and closes the doors on the way, puts out the fires, and climbs ladders, vines, scaffolding and walls of up to 3 blocks, to a far one in several calls; answers when it arrives, gets stuck or is paused, after 140 seconds at the latest |
| [sail](sail.md) | Takes the player over water in a boat that they carry, and picks the boat up again on the shore from which the position is the nearest, unless that is too high above the water, to a far one in several calls; answers there, on the water after a part of a long way, or when no way was found |
| [break_block](break_block.md) | Breaks one block within reach, whatever it is, with the best tool or the one that the AI chooses; picks up what it drops and goes back; answers with what the player has got and what still lies there, or when it may not be broken or cannot be broken |
| [mine](mine.md) | Mines a vein of ore or fells a tree, of which the AI names one block, or digs a tunnel for one kind of ground or rock near the player. The AI says how many blocks it wants, and with the right tool the player takes the whole vein, tree or row. The AI can choose the tool, such as one with Fortune. It picks up what drops, and puts up torches in the dark; answers when it is done, or after a part of it, with what is left and why |
| [make_path](make_path.md) | Gets to a block position however far away: digs through natural blocks where walking does not get there, places blocks over gaps, water and lava, and puts up torches in the dark; answers when it arrives, after a part of a long way, or when there is no way |
| [place_block](place_block.md) | Places one block the player carries within reach; answers when it is there, or why it cannot be placed |
| [build](build.md) | Places all blocks of a design that the AI writes, such as a house, a wall or a portal frame, goes around it by itself and remembers what is not finished; answers when it is done, or after a part of it, with what is left, why, and what is missing |
| [write_design](write_design.md) | Saves a design of the AI in a file, to build it again at another time or in another place, or deletes one; answers with how large it is, or why it cannot be saved |
| [read_design](read_design.md) | Which designs there are in files, of the user and of the AI, how large they are, which parts they have, and which block goes where in one part |
| [build_design](build_design.md) | Places all blocks of one part of such a design, at the place that the AI names; answers as `build` does, and says which part comes next |
| [level_ground](level_ground.md) | Makes the ground of an area flat or hollows out a room: digs what is natural above the floor and fills the holes in it, walks around by itself, and puts up torches in the dark; answers when it is done, or after a part of it, with what is left and why |
| [tear_down](tear_down.md) | Takes down blocks that somebody has placed, such as a house, a wall or a bridge, of which the AI names the kinds and the places: from the top down, walks around by itself, and picks up what drops; leaves natural blocks and what can have something in it; answers when it is done, or after a part of it, with what is left and why |
| [farm](farm.md) | Looks after a whole field of crops: harvests what is ripe, plants the same again, picks up what drops, and clears wild grass away, makes farmland and plants it when the AI names what to plant; answers when it is done, or after a part of it, with what is left and why |
| [craft](craft.md) | Crafts an item from what the player carries, with the recipes in their recipe book; answers when it is made, or what is missing |
| [smelt](smelt.md) | Takes out of a furnace, blast furnace or smoker what is done, and puts in items with just enough fuel; answers at once, and an event tells when it is done |
| [brew](brew.md) | Takes out of a brewing stand what is done, and puts in up to three bottles with an ingredient, and blaze powder when there is no fuel; answers at once, and an event tells when it is done |
| [chest](chest.md) | Looks into a chest, barrel or shulker box within reach, puts items in or takes them out; answers when the server has confirmed it, or says why nothing was moved |
| [enchant](enchant.md) | Lists what an enchanting table within reach offers for an item that the player carries, or takes one of the offers; answers when they have the item back, or why it is not enchanted |
| [anvil](anvil.md) | Repairs an item that the player carries at an anvil within reach, joins it with a second one or an enchanted book, or gives it a name; without `apply` only tells what would come out and what that costs |
| [grindstone](grindstone.md) | Takes the enchantments off an item that the player carries, for experience, or makes one out of two worn ones, at a grindstone within reach; without `apply` only tells what would come out |
| [smith](smith.md) | Upgrades diamond gear that the player carries to netherite, or puts a trim on armor, at a smithing table within reach; without `apply` only tells what would come out |
| [cut_stone](cut_stone.md) | Cuts blocks of stone, bricks, copper, concrete, packed ice and the like that the player carries at a stonecutter within reach, all that was ordered or nothing, or lists what can be made of them; answers when the server has confirmed it, or why nothing was cut |
| [trade](trade.md) | Buys from and sells to a villager or wandering trader within reach, all that was ordered or nothing, or lists what they offer; answers when the server has confirmed it, or why nothing was traded |
| [equip](equip.md) | Puts on armor that the player carries, puts a shield or anything else into the off hand, or takes them off; answers when the server has done it, or why it cannot be done |
| [drop](drop.md) | Throws away items to where the player does not pick them up again; answers when the server has done it, or why it cannot be done |
| [use](use.md) | Takes water or lava with a bucket or pours it, fills bottles, lights fire, a campfire, candles or a nether portal, uses bone meal and ender eyes, throws one to find a stronghold, changes blocks with hoes, axes, shovels, shears and honeycomb, fills and empties composters, cooks on a campfire, takes honey and honeycomb, and shears, milks, feeds and tames animals and heals pets; answers when the server has confirmed it, or why it cannot be done |
| [switch_block](switch_block.md) | Opens and closes doors, trapdoors and fence gates, switches levers, presses buttons, and sets repeaters, comparators and daylight detectors within reach; answers with the state that the server has confirmed, or why it cannot be done |
| [fish](fish.md) | Fishes with a rod that the player carries, from the shore where they stand, for as many catches as wanted; answers what was caught when the server has confirmed it, or what stopped it |
| [barter](barter.md) | Gives gold ingots to a piglin within reach, one after the other; answers what it threw for them and where that lies, or what stopped it |
| [pen_animal](pen_animal.md) | Brings one animal of a kind into a pen on a lead and closes the gate behind it; answers when it is in there, and which others got out, or why it is not |
| [order_pet](order_pet.md) | Has a pet of the player sit down or get up; answers when it does so, and how many others do not yet, or why it does not |
| [attack](attack.md) | Fights mobs of a kind, such as for defense, food or a drop; picks up what they drop; answers when one is dead and nothing else is after the player, or why not, also when the fight would likely kill the player. Lets end crystals explode by hand, too |
| [shoot](shoot.md) | Shoots with the bow at an end crystal or a block, such as a target or a button; answers when an arrow has hit it, or why none does |
| [enter_portal](enter_portal.md) | Walks into an open nether or end portal; answers on the other side, or why the player did not get there |
| [eat](eat.md) | Eats or drinks one thing that the player carries: food, milk or a potion; answers when the server has confirmed it, or why it cannot be eaten |
| [sleep](sleep.md) | Sleeps in a bed until the morning and makes it the spawn, or by day only the latter; answers when the player is awake, or why they cannot sleep |
| [respawn](respawn.md) | Brings the player back to life after they died; answers when they can go on, with where they are, where they died and what killed them |
| [write_text](write_text.md) | Writes on a sign within reach, or in a book that the player carries, and signs that; answers when the server has the text, or why the player cannot write there |
| [say](say.md) | Says something in the chat, which all players read; answers when the server has shown it. What the others say comes as an [event](#events) |
| [write_note](write_note.md) | Writes, replaces or removes a note that is still there after a restart, for the world that the player is in; answers with how many there are, or why it cannot be written |
| [read_notes](read_notes.md) | Every note that was written in this world, or why they cannot be read |

## Replies

A reply is plain text, and that of [take_picture](take_picture.md) has a picture after it. Success starts with `OK`, followed by `key=value` pairs; values are written as they are and never contain spaces. In [names that players gave](get_status.md#names) spaces and signs become `_`. Only a [note](read_notes.md#text), a [text on a sign or in a book](read_text.md#texts-of-others) and what a [design](read_design.md#reply) is called or says of itself keep their spaces, and stand between quotes. Some replies add more lines.

An error is one line:

```
ERR CODE | reason | hint=next step
```

| Code | Meaning | Hint |
|---|---|---|
| `NOT_IN_WORLD` | The player is not in a world, e.g. on the title screen | ask the user to open a world, then call get_status |
| `PAUSED` | The player paused the AI | call get_status until it no longer says paused=true, then go on |
| `DEAD` | An action such as goto was called while the player is dead, or the player died meanwhile, or respawn did not bring them back | call respawn |
| `NO_PATH` | goto or enter_portal found no walking route, make_path no way by walking, digging and placing, or sail none over the water | call get_surroundings to look around, then pick another target |
| `STUCK` | goto, make_path, enter_portal or sail stopped before the target: a step or the whole walk took too long, or something disturbed the walk, the digging, the placing or the boat | call it again with the same target; when that fails too, pick another target |
| `NOT_ALLOWED` | The player must not or cannot do that, or the block is beyond the border of the world; the reason names the rule | pick another block |
| `CANNOT_REACH` | The player cannot see or reach the block, the place or the animal, also not from another place [to which they can walk](#getting-within-reach), or what the tool needs is not there | go closer with goto, then call it again |
| `NOT_BROKEN` | break_block stopped before the block was gone for good | call break_block again; when that fails too, pick another block |
| `NOT_MINED` | mine stopped before a single block of the vein or tree was mined, or was cut short | call mine again; when that fails too, pick another block |
| `NO_ITEM` | The player does not carry or wear what the tool was asked for, or a chest or a trader does not have it, or not enough of it; the reason says what there is | use one of the blocks you carry; when none of them fits, get some first |
| `NOT_PLACED` | place_block stopped before the block was there for good | call place_block again; when that fails too, pick another place |
| `NOT_BUILT` | build could not place a single block, or was cut short; the reason says how many it has placed | call build again with the same arguments; when that fails too, place the next block with place_block |
| `NOT_LEVELED` | level_ground could not dig or place a single block, or was cut short; the reason says how many it has dug and placed | call level_ground again with the same arguments; when that fails too, dig the next block with break_block or fill the next hole with place_block |
| `NOT_TORN_DOWN` | tear_down could not take down a single block, or was cut short; the reason says how many it has taken down | call tear_down again with the same arguments; when that fails too, take the next block away with break_block |
| `NOT_FARMED` | farm could not harvest, till or plant a single block, or was cut short, or there is no field in the area; the reason says how many it has harvested, planted and tilled | call farm again with the same arguments; when that fails too, harvest the next crop with break_block or plant the next one with place_block |
| `NO_RECIPE` | The recipe book has no recipe for the item, this kind of furnace does not smelt it, a stonecutter does not make it out of that block, or an ingredient does not change those bottles | get what it is made of, which unlocks most recipes; some unlock with something else, for example torch with a stone_pickaxe, boats when you are in water, cauldron with a water_bucket, rail with a minecart, and chest with something in 10 of your slots |
| `NOT_CRAFTED` | craft stopped before everything was made; the reason says how much is | call craft again for the rest |
| `NOT_SMELTED` | smelt stopped before the server confirmed what it did with the furnace | call smelt again without an item to see what is in the furnace |
| `NOT_BREWED` | brew stopped before the server confirmed what it did with the brewing stand, or there was no room for what comes out of it | call brew with only the position to see what is in the brewing_stand |
| `NOT_MOVED` | chest stopped before it was open, or before the server confirmed what was moved | call chest with only the position to see what is in it |
| `NOT_ENCHANTED` | enchant stopped before the server had told what the table offers, or had confirmed that the item is enchanted; the reason says when it may be, and how to tell. Or there was no room any more for the item | call enchant without option to see what the table offers |
| `NOT_CHANGED` | anvil, grindstone or smith stopped before the server had told what comes out, or had confirmed that it is done; the reason says when it may be, and how to tell. Or there was no room any more for what was put in | call it again without apply to see what would come out |
| `NOT_CUT` | cut_stone stopped before the server had confirmed that everything is cut; the reason says how much is, or when it may be. Or there was no room any more for what was put in, or for a part of what came out | call get_status to see what you carry |
| `NOT_TRADED` | trade stopped before the server had told what is offered, or had confirmed all trades; the reason says how many are done, or when they may be. Or there was no room any more for what was put in, or for a part of what came out | call trade without item to see what is offered |
| `NOT_EQUIPPED` | equip stopped before the server confirmed that the player wears something, or no longer does | call get_status to see what you wear; when it is not there, call equip again |
| `NOT_DROPPED` | drop stopped before the server confirmed that the items are thrown away | call get_status to see what you carry; when it is still there, call drop again |
| `NOT_USED` | use stopped before the server confirmed that something has changed | call use again; when that fails too, pick another place |
| `NOT_SWITCHED` | switch_block stopped before the server confirmed the state that the block was to get | call switch_block again and give state, so that it stays when it has changed already |
| `ATTACKED` | A mob attacked the player during an action, so that they [fight back by themselves](#fighting-back) or [get out of dragon's breath](#dragons-breath), or did so since the AI looked last, or the call was sent before the AI knew how that went | call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on |
| `IN_LAVA` | The player got into lava during an action, so that they [get out by themselves](#out-of-lava), or was in lava since the AI looked last, or the call was sent before the AI knew how that went | call get_status until it says that you are out, then call get_surroundings and go on |
| `INTERRUPTED` | Something has happened [to another player](#when-something-happens-to-another-player) that the AI decides about first: the call was sent before the AI knew of it, or is long work that has not begun for that | decide what to do about that, then call again what you still need |
| `NOT_KILLED` | attack stopped before a mob was dead | call get_surroundings to see what is around you |
| `NOT_HIT` | shoot stopped before an arrow had hit | call shoot again; when that fails too, shoot from another place |
| `NOT_EATEN` | eat stopped before the server confirmed that something was eaten or drunk | call eat again |
| `NOT_SLEPT` | sleep stopped before the player had slept through the night, or before the server answered | call sleep again; when that fails too, go on without sleeping |
| `NOT_CAUGHT` | fish stopped before it had caught as many as wanted. The reason says what was caught so far | call fish again; when that fails too, fish from another place on the shore |
| `NOT_BARTERED` | barter stopped before piglins had taken as many ingots as wanted. The reason says how many they took, and what they threw | call barter again; when that fails too, go to another piglin |
| `NOT_PENNED` | pen_animal stopped before the animal was in the pen and the gate was closed. The reason says where the animal is, whether it is still on the lead, and how the gate is | call pen_animal again with the same arguments: it goes on from there |
| `NOT_ORDERED` | order_pet stopped before the server had shown that the pet sits, or stands | call order_pet again; when that fails too, leave the pet as it is |
| `NOT_READ` | The file with the notes, the one with the unfinished building, or a design cannot be read or is damaged; the reason says which. Or read_text stopped before the server had told what is in the book on a lectern | call it again; when that fails too, go on without it |
| `NOT_SAVED` | write_note or write_design could not write or delete the file; what was there before is still there | call write_note again; when that fails too, go on without the note. For write_design: call it again; when that fails too, go on without saving it |
| `NOT_WRITTEN` | write_text stopped before the server had confirmed the text; the reason says when it may be there | call read_text to see what is there now |
| `NOT_SAID` | say has sent the message, but the server has not shown it in the chat | tell the user that the other players may not have read it, and go on |
| `BUSY` | An action such as goto was called while another one was still running | call it again when the other call has answered |
| `TIMEOUT` | The game did not answer in time. When it is only paused by a menu, the reason also says what the action has done before | call it again |
| `INVALID_ARGUMENT` | Bad argument, or one that the tool does not have; then the tool does nothing, and the reason names those that it has | — |
| `INTERNAL` | A bug in the mod, not a mistake by the AI | get there in another way, such as with another tool |

When something keeps the player from clicking on a block or from placing one, the reason is `something is in the way of ...`, `such as a mob`. When it is another player, it has their name and where they stand instead. They can stay there, so for a click the hint says to go to a place from which nothing is between, and to call the tool again there.

When the player has respawned or changed dimension meanwhile, no action goes on from where they were: the hint is then to call `get_status` to see where they are, and to call again what is still needed there.

## Events

What has happened since the last success is told at the end of the next one, whatever tool it is from:

```
OK pos=12,64,-5
events
- time_changed time=dusk
- weather_changed weather=rain
- smelt_done pos=1,64,-3 smelted=raw_iron n=13
- wearing_out item=iron_helmet uses=14 slot=head hint="before uses= is 0, repair it with anvil or get another one"
- inventory_full hint="make room with drop, chest or place_block"
```

| Event | Values |
|---|---|
| `time_changed` | `time` as in [get_surroundings](get_surroundings.md#time-of-day) |
| `weather_changed` | `weather` as in [get_surroundings](get_surroundings.md#first-line) |
| `world_frozen` | The world stands still after `/tick freeze`: `stopped` says what does nothing then, and `hint` what the AI can still do. [get_status](get_status.md#first-line) has `frozen=true` as long as that lasts |
| `world_goes_on` | None. The world is no longer frozen |
| `smelt_done`, `smelt_stopped` | a furnace that was used with [smelt](smelt.md#events) |
| `brew_done`, `brew_stopped` | a brewing stand that was used with [brew](brew.md#events) |
| `attacked` | a mob that has [attacked the player](#fighting-back), or [dragon's breath](#dragons-breath) |
| `in_lava` | the player was [in lava](#out-of-lava) |
| `died` | [what killed the player, and where](respawn.md#coming-back-without-this-tool), unless `respawn` has told it |
| `player_to_bed`, `player_attacked` | another player has gone to bed, or a mob attacks them near the player. [Long work winds up for that](#when-something-happens-to-another-player) |
| `player_died` | `name` of another player, `of` and `killer` as in [respawn](respawn.md#what-killed-the-player). Only the last death of each, as with `died` |
| `player_joined`, `player_left` | `name` of another player who has come into the game, or left it. Who has left and come back by then is not told, and the other way round |
| `player_said`, `chat_left_out` | [what another player has said in the chat](say.md#what-other-players-say), and how many older messages are not told |
| `wearing_out` | `item`, how many `uses` it has left, and the `slot` where it is, such as `head`, `main_hand` or, for a shield, `off_hand`, named as in [get_status](get_status.md#equipment), with a `hint` |
| `inventory_full` | Only a `hint`. The last empty slot of the inventory is gone |
| `notes` | `n`, how many [notes](read_notes.md#when-to-call-it) there are, or `unreadable=true`. It comes when the player has entered the world or the AI has connected |

- Each event is told once. Only `wearing_out` comes again, the more it wears out, and `attacked` and `in_lava` as long as that goes on.
- An error stays one line. The events wait for the next success.
- `player_died`, `player_joined`, `player_left` and `player_said` tell only of what has happened since the AI connected. [get_surroundings](get_surroundings.md#players) says who is there.

Time of day and weather, which are those of the overworld:

- Only what it is like now is told: after a `goto` from day into the night there is `time=night` and no `dusk`.
- What has changed back by then is not told.
- The first success in a world has none, because there is nothing to compare with.
- In the nether and the end there are none. Back in the overworld, the next success tells what has changed since the last one there.

`wearing_out` is for what the player wears, the shield in their off hand, and the tool in their hand. Armor in hand does not wear out:

- It comes when 20 % of its uses are left, again at 10 %, and then at each percent less. That is up to 11 times for each item.
- When there have been several hits since the last success, there is one line with the uses left now.
- After a repair, it comes again once the uses get less.
- What breaks all at once, or before the next success, is not told. It is missing in `get_status`.

`inventory_full` comes in time to [drop](drop.md) or place something before drops stay on the ground:

- Stacks that are not full can still take more of the same item. Armor and the off hand do not count, as with `free` in [get_status](get_status.md#items).
- It comes again only after there has been an empty slot. When there is one again by the next success, nothing is told.
- While the screen of a block or a trader is open, such as that of an enchanting table, nothing counts: the slot of what lies in the table is not empty for long.
- An inventory that was already full when the player entered the world is not told.

## Getting within reach

Many tools need something within reach of the player: 4.5 blocks from the eyes for a block, 3 for a mob, and for a bed at most 3 blocks to the side and 2 up or down. When it is farther away, or something is in front of it, the player first walks to a place from which they reach it, and the tool then does its work from there:

```
OK chest_free=26 free=30 you=12,64,-9
```

This holds for [break_block](break_block.md), [place_block](place_block.md), [use](use.md) on a place or an animal, [switch_block](switch_block.md), [chest](chest.md), [smelt](smelt.md), [brew](brew.md), [cut_stone](cut_stone.md), [enchant](enchant.md), [anvil](anvil.md), [grindstone](grindstone.md), [smith](smith.md), [sleep](sleep.md), [trade](trade.md), [barter](barter.md), [order_pet](order_pet.md), [write_text](write_text.md) on a sign and [craft](craft.md) at a crafting table.

- **What works from where the player stands** is done as if there were no such rule: the player does not move, and the reply says nothing about it.
- **What does not, but would from another place near** is what the player walks for, whatever the reason: it is too far away, a block or a mob is in front of it, they see no side to place a block against or to use an item on, a block would stand another way than `block` says, or they stand before the other side of a sign.
- **A step closer comes first** when the target is within reach, but something is in front of it: the player sneaks toward it as far as they get on the block that they stand on, if the tool does its work from there. So they get past a [nether portal](enter_portal.md#after-a-nether-portal) that they stand in.
- **Where to** otherwise: to the nearest place, by the way there, from which the tool does its work. It works from anywhere on that block. It is none beside something that hurts, and no doorway.
- **On which ways**: those of [goto](goto.md), also through doors and [fires](goto.md#fires) and on ladders, at a walk. Nothing is dug and no block is placed for it, so the player climbs no walls, and what else is in front stays where it is. Whoever is in the air comes down first.
- **How far**: at most 32 blocks in one call, twice as far as [get_surroundings](get_surroundings.md) looks around. That takes 7 seconds. A mob can go on meanwhile, so the player sets out up to 3 times. When it walks away after they have reached it, they set out as often again.
- **What the reply says**: `you` is the block in which the player's feet are now. `left_open` and `one_way` are doors on the way, as with [goto](goto.md#reply). An error says it in its reason: `you walked for this call and are at 12,64,-9 now`.

When there is no such place, the player does not set out, and the error is `CANNOT_REACH`. Its reason begins with what is wrong from where the player stands, such as `stone at 1,65,3 is in front of 1,64,4`, and ends with one of these:

| Reason | When |
|---|---|
| `no way was found to a safe place from which you reach it` | It is too far away, and the ways that are there do not lead near it. The hint is to go there with `goto`, which names `make_path` when it finds no way |
| `no way was found to a safe place from which it works` | It is near, but the tool works from no place to which the player can walk. The hint is what else helps: to break what is in front with [break_block](break_block.md) when that breaks it, otherwise, as for bedrock or a nether portal, to go with `goto` to a place from which the player sees the target |
| `the way there is at least 40 blocks long, and one call walks at most 32 to get closer` | It is too far for one call. The hint is to call `goto` |
| `it works from 4,64,6, but the way there is 40 blocks long, and one call walks at most 32 for this` | It is near, but the way around what is in front is long. The hint is to call `goto` to that place |
| `from the nearest place that you can walk to, stone at 1,65,3 is in front of 1,64,4` | The player gets near it, but reaches it from nowhere there |
| `you cannot walk to another place: ` and why | They ride something, for example |

- What ends the walk is told as with `goto`, such as `PAUSED`, `ATTACKED` or `IN_LAVA`. The reason then adds `you were on the way to it, and this call has done nothing else yet`, or, when the player went after an animal that walked away in between, `you were on the way to it; before that, the server had confirmed 2 uses`.
- When the thing is not there, such as when there is no chest at the position, or the tool would refuse it anyway, such as bedrock, the player does not walk for it.

[read_text](read_text.md) at a lectern does not walk. It only reads, so a client may call it at any time, also beside other tools.

## Picking up what drops

[break_block](break_block.md), [use](use.md), [switch_block](switch_block.md) and [attack](attack.md) can make something drop. When they are done, the player picks that up by the same rules, and the reply comes after that. So they do after they have [fought back by themselves](#fighting-back), and the event tells of it.

The reply:

```
OK broke=iron_ore pos=12,64,-3
got
- raw_iron n=1
drops
- cobblestone n=2 pos=14,60,-3 why="there is no safe way there and back"
```

- `got` lists what came into the inventory during the call, or says `got none=true`.
- `drops` lists what still lies there or is lost. When nothing is left, it is missing.

| Key | Meaning |
|---|---|
| `n` | How many; under `drops` left out when it is one |
| `pos` | The block in which it lies, or one of them |
| `others` | The other blocks in which some of it lies |
| `why` | Why it was not picked up, see below. Missing when the player paused the AI meanwhile, or it ended early for another reason |

| `why` | When |
|---|---|
| `there is no room for it in the inventory` | Neither an empty slot nor a stack that takes all of it |
| `there is no safe way there and back` | The player only walks, by the same rules as [goto](goto.md): they dig nothing, place nothing and go through no door for it. A place from which they would not get back they leave alone, such as a hole two blocks deep. What floats in water they get only from the shore, because they do not swim for it |
| `the time for one call was over` | After 15 seconds they go for nothing more |
| `you did not get to it` | They went there up to 3 times in vain, or it did not come to them although they stood beside it |
| `it has burnt in lava or fire` | This much of it is lost, so there is no `pos`. What still lies there has a line of its own |

How it goes:

1. It waits until everything lies still on the ground, usually 10 to 20 ticks (measured), and at most 2 seconds. What falls into water sinks first and then comes up again, which takes 69 ticks from one block deep (calculated); it waits at most 5 seconds for that.
2. The player goes for the nearest item, by the way there, then for the next. So with items on both sides of a wall, they pick up those on one side first. What comes to them where they stand needs no step. When an item lies in a gap that is too low for them, they sneak as close to it as they get without leaving the block where they stand.
3. They go back to where they stood when the block was gone. After a fight they stay where they picked up the last one, because the fight has taken them elsewhere anyway.

After 30 seconds it ends wherever they are. `you` in the first line is the block in which their feet are, when that is not where they were before the call.

- What lay there before is left alone: the amounts are compared with those before the call. When something new joins a stack that lay there, both come along.
- Only items that the client sees count. What a block could drop is not looked up.
- An item that someone throws there meanwhile counts as well.
- When the player pauses the AI meanwhile, or a mob attacks, the reply is still `OK`, with what they have got so far and what still lies there.
- Who stands in a doorway or in water gets only what comes to them there.

[mine](mine.md), [level_ground](level_ground.md), [tear_down](tear_down.md) and [farm](farm.md) pick up what drops while they work, as in steps 1 and 2. When no way leads to an item, they look for one again once another block is gone. [make_path](make_path.md) picks up only what the player walks over.

## Repairing with experience

In vanilla the mending enchantment repairs only what the player holds or wears when they pick up experience: 2 uses for each point, and of several damaged things one at random. What lies in the inventory gets nothing. So the player holds something damaged that has mending from the inventory in the [off hand](equip.md#the-off-hand) by themselves while experience comes, and then puts back what was there:

- Experience comes when an orb is within 4 blocks, from where it takes about 1.5 seconds to the player (measured). [smelt](smelt.md), [trade](trade.md) and [fish](fish.md) give it right where the player stands or beside them, so there the thing is in the off hand before: from the start, and while fishing as soon as something bites.
- Of several things the player takes the one that has lost the largest part of its uses. When that is repaired, the next one follows.
- It goes on beside what the player is doing. No action waits for it, and nobody waits for the experience. What is there before the thing is in the off hand goes to the level or to what the player wears, as in vanilla.
- The shield is back 1 second after the last experience. It is back at once, in the same game tick, when a mob near the player is after them, when a fireball comes towards them from farther away, as long as there is an ender dragon, when the AI calls a tool that acts, when somebody plays by hand, and when the AI is paused. Only while the player has a chest or the like open, or holds something with the mouse, that waits until they have closed it or put it down. An orb that has been near for 5 seconds without getting to the player, such as one behind a wall, counts no more.
- The AI is not told. [get_status](get_status.md) shows what is in the off hand at that moment, and the HUD line shows `AI: repairing Diamond Pickaxe with experience` for a moment.

What stays as it is:

- An off hand that holds anything but a shield, such as a totem of undying or a torch: somebody has put it there for a reason. The same goes for a shield that is damaged and has mending itself.
- An empty off hand with fewer than two free slots in the inventory, because what the player picks up would take the place of the thing.
- While the player walks or digs, all tools with which one breaks blocks, swords among them, because they can need one of them next. Armor, bows and the like are repaired then. While they fish, the other fishing rods stay.
- Everything during a fight, and during all other actions, such as [craft](craft.md), [chest](chest.md) and [build](build.md), as they count or choose what lies in the inventory.
- Everything while the AI [is not there](#when-the-ai-is-there).

When the world is left in that moment, the thing stays in the off hand, and the shield in the inventory.

## Fighting back

A mob kills the player within seconds, and the AI needs that long to answer. So when a mob attacks, the player fights back by themselves, in the same way as with [attack](attack.md#how-it-fights):

1. A running action ends with `ERR ATTACKED`, and the fight begins in the same game tick.
2. Every other action answers `ERR ATTACKED` too, until the AI has been told how the fight went and has thought about it. Calls that it has sent already come from before the fight, also those that it has sent together with the one that tells it, so none of them is carried out.
   - No call says which others it was sent with. So the AI has thought when 0.8 seconds have passed since the last answer. Claude Code took at least 0.88 seconds in 1071 answers. About 1 in 20 of the calls sent together came later than that, because they were still being written, and those can start an action.
   - After 10 seconds an action can start in any case.
3. What is not an action still works, during the fight as well: [get_status](get_status.md), [get_surroundings](get_surroundings.md), [find_blocks](find_blocks.md), [find_mobs](find_mobs.md), [find_places](find_places.md), [inspect_area](inspect_area.md), [find_dark_places](find_dark_places.md), [take_picture](take_picture.md), [write_design](write_design.md), [read_design](read_design.md), [read_notes](read_notes.md), [write_note](write_note.md), [say](say.md), and [read_text](read_text.md) at a sign or in a book that the player carries, but not at a lectern. So does [respawn](respawn.md) when the player has died.
4. `get_status` [waits until the fight is over](get_status.md#during-a-fight-in-lava-or-in-a-pause), because the AI can do nothing else meanwhile. The others answer at once.
5. The next success tells how the fight went, whichever of these it is:

```
- attacked by=zombie fighting=true
- attacked by=zombie,spider killed=zombie n=2 with=stone_sword health=17 got=rotten_flesh drops=string,bone pos=84,60,-17 others=83,60,-16
```

| Key | Meaning |
|---|---|
| `by` | The kinds of mobs with which it began |
| `fighting` | `true` while the fight goes on |
| `killed`, `n` | The kinds that were killed, and how many mobs altogether if more than one |
| `died` | The kinds that died of something else, such as the sun, a fall or another mob. One that the player has hit in the last 5 seconds counts as killed, as in vanilla |
| `stopped` | Why it ended otherwise: `gone` when one has gone away, `out_of_reach` when something still is, such as an archer from which the player hides, `got_away` when the fight would have killed them, `blew_up` for a creeper, `paused`, `died` when the player did, `other_dimension` when a portal took them away, `in_lava` when they [got into lava](#out-of-lava), `in_breath` when they got into [dragon's breath](#dragons-breath), or a reason from [attack](attack.md#errors) such as `no_effect` |
| `with`, `health`, `left_open`, `left_blocks` | As in the [reply of attack](attack.md#reply) |
| `got` | The kinds of items that the player has [picked up](#picking-up-what-drops) during the fight and after it; left out when there are none. They pick nothing up when they have got away, or while something is still after them that they do not get to |
| `drops` | The kinds of items that [the mobs dropped](attack.md#drops) and that still lie there, because there was no room for them or no safe way there and back, because something else attacked meanwhile, or because something that they did not get to was still after them; left out when there are none, or when the player is in another dimension by now. How many there are, [get_surroundings](get_surroundings.md#drops) tells |
| `pos`, `others` | The blocks in which they lie, the nearest first |
| `fought` | `false` when the player did not fight and the action went on |

What begins a fight:

- A hostile or neutral mob has hurt the player, also with an arrow.
- A hostile mob in sight is about to hurt the player: it is after them and nearly in reach, a creeper swells, or an archer aims at them. After the first blow it would be too late to step out of the way. Slimes, magma cubes, phantoms and witches do not show whether they are after somebody, so for them it is enough to be nearly in reach. A neutral mob counts when it has hurt the player before or they have hit it. So does a piglin near a player who wears gold: it can be after a hoglin, and carries a loaded crossbow also when it is calm. A piglin brute does not care for gold.

What does not:

- Fire, a fall and the like. No mob is there to hit.
- Mobs that [attack does not hit](attack.md#what-it-does-not-hit). The action goes on, and the event says `fought=false`, once for each mob, with a `hint` to go away when it keeps hurting, in a boat with [sail](sail.md). When another mob attacks at the same time, the player fights that one. The same holds for the ender dragon, with which the player fights only when the AI calls [attack](attack.md#the-ender-dragon).
- Mobs that the player cannot hit from the boat in which they sit, or from what they ride: they stay there, so that the AI can go on at once. The event says `fought=false` as well.
- Mobs that a fight has left alive because they were out of reach, such as an archer on a pillar or a drowned that stays in the water. The next fight with them begins as soon as they are in reach. When 10 seconds have passed, so that the AI has had the time to go on or to get away, it also begins when there is a way to them by now, or when the player can shoot them with a bow and has the health for all archers that see them.
- Mobs that hits do nothing to, until something hurts them.
- Mobs near a player in creative or spectator mode, because in vanilla none goes after them.
- Mobs while the game is frozen with `/tick freeze`, because they do nothing then. A fight ends with `stopped=gone`, and begins again when the game goes on.
- `attack`, which fights whatever attacks, `respawn`, and `sail` while the boat gets on and is not at the shore yet.

While no action is running, because the AI thinks about its next call, they do so too, but only when all of this holds:

- The AI [is there](#when-the-ai-is-there), however long it thinks.
- The AI is not paused.
- Nobody plays by hand: no item is in use, no key is held to walk, jump or hit, and the player does not lie in bed. An [open screen](#while-a-screen-is-open) does not count.

In the fight:

- The HUD line shows `AI: fighting off Zombie (B to stop)`.
- A player who leans out over a drop that would hurt them, or that has no floor to land on, as to place a block there, first steps back.
- One in the air lands first.
- One on a ladder, vines or the like slides down to the floor and fights there. Where it ends so high that the fall would hurt, they hold on and fight from there.
- One on something that is no floor, such as a stalagmite, first [steps down](goto.md#from-something-that-is-no-floor).
- One who sits in a boat or rides something else stays there.
- One in water [swims ashore](attack.md#how-it-fights) first.
- When it would [kill the player](attack.md#when-the-fight-would-kill-the-player), they get away, and among the ways that lead away from the mobs rather toward where a `goto` was leading.
- It is over when nothing has come into reach for 10 seconds. It has no other limit of time, unlike `attack`: a player who stops among mobs that are still after them dies before the AI can answer. The player can always stop it with B.

## Dodging

A mob that the player does not fight, see [above](#fighting-back), can still hurt them. So they dodge what it does, whatever they are doing: during an action, and while the AI thinks. That is no fight: what they are doing waits for a moment and goes on, and nobody is told.

1. When an arrow is about to hit them, or an archer is about to shoot at them, they step aside, but only where the floor is safe and they get back from.
2. Where to step aside does not help, they raise the [shield in their off hand](equip.md).
3. When nothing comes any more, they go back to where they were, or to the path on which they were walking, and go on. Who has not got back after a second goes on from where they are.

- When neither helps, they go on, because to stop would be no better.
- Against the blow of a mob beside them they raise the shield during an action, but do not step aside, because it would follow them.
- In water, up on a ladder, on what they ride and while they sneak, they only raise the shield.
- On something that is no floor, such as a fence, they [step down](goto.md#from-something-that-is-no-floor), and stay down.
- In the air, as over a gap, in lava and in bed, they go on.
- To put blocks in the way is up to the AI.
- Vanilla makes a block whole again when the player stops hitting it. So what takes long to break does not break under steady fire, and `break_block` [says why](break_block.md#errors).

It holds under the same conditions as to [fight back](#fighting-back) while the AI thinks.

## Fireballs

A fireball gets to the player before the AI can answer, and its push throws them off a narrow bridge. So while the AI plays, the player deals with it by themselves. That is no fight: what they are doing waits for a moment and goes on, whether it is an action, a fight or a thought of the AI, and nobody is told.

- **What can be hit back**, which is the fireball of a ghast and the wind charge of a breeze: they look at who has shot it, and hit it as soon as it is in reach. It flies back, and a ghast dies of its own fireball. It takes 2 game ticks, with anything in hand but a spear.
- **What cannot**, such as the fireball of a blaze and the skull of a wither: they stop, look at it and raise the [shield in their off hand](equip.md), half a second before it hits. What a shield stops neither burns nor pushes them. Without a shield there, they go on. They also go on in the air, as over a gap, and in lava. While they fight mobs that strike, they do not stop for it: each step is then weighed against the blows and the fireball together, so that they step aside, block or hit, whatever costs the least.

It holds under the same conditions as to [fight back](#fighting-back) while the AI thinks. What the player shoots themselves, or another player, is left alone.

Its limits:

- Food that the player is eating has to wait: they begin with it anew.
- The server hears of the hit later over a slow connection, and the fireball of a ghast flies more than a block in a tick. So some still hit the player.

## A dragon that flies at the player

The wings of the ender dragon throw whoever they touch, and its head takes 10 health. A shield stops both, but wears off fast. So the player gets out of its way first, whatever they are doing, and keeps the shield for what would kill them. As with [fireballs](#fireballs), what they are doing waits and goes on, nobody is told, and the same conditions hold.

1. They see where it is going to fly. When it charges, in vanilla that is to where the player nearest to it was when it began, so there are up to 4 seconds. Otherwise they reckon with half a second straight ahead.
2. When it would touch them, they run to the nearest place where it does not, and stay where they are when that is one. They do not go beside something that hurts, or where a [slip kills](goto.md#where-a-slip-kills).
3. When they do not get to such a place in time, as when it charges from near, they run to where it hits them less often than on the way on which they are, if there is such a place. Beside the line on which it flies only a wing gets to them, and in the middle its head, its neck and both wings do.
4. They raise the [shield in their off hand](equip.md) only when they would die otherwise. Then they stop 0.4 seconds before it touches them and look at it. That is so in two cases, and in all others they run on:
   - Its head and a wing together take as much health as they have left, with the armor that they wear.
   - They stand right beside a drop that [kills](goto.md#where-a-slip-kills), lava or the like, where its wings could throw them.
5. They wait until it is away, go back to where they were and go on. In a fight they do not go back, because the fight goes where it has to. When something else attacks them while they wait, they [fight that](#fighting-back).

They go on in its breath, which no shield stops and which they [get out of](#dragons-breath), in the air and in lava. The time that they need for it does not count for the action that waits, but the reply still comes within the longest time that a call may take.

## Falls

A player who falls so far that it hurts, which is 4 blocks or more, pours a bucket of water where they come down, falls into it and takes it back. As with a [fireball](#fireballs), what they are doing waits and goes on, nobody is told, and it holds under the same conditions while the AI thinks.

- In the last second of the fall they take the bucket in hand and sneak, because water would go into leaves or a slab otherwise. They pour it as soon as the ground is within reach.
- They need a bucket of water anywhere in the inventory, and a game mode in which they may place blocks.
- They leave it when they come down in water or lava, climb down a ladder or the like, glide, fly, ride, fall slowly, or are where water evaporates, as in the nether.

Its limits:

- At the very edge of a block it can fail, because the player slides off before they touch the water.
- The water washes away what it always does, such as a torch or a flower where they come down.
- Food that the player is eating has to wait: they begin with it anew.

## In water

A player who presses nothing sinks 1 block in 2 seconds (measured), and does not come up again. So while the AI plays, the player holds jump by themselves in water that is too deep to stand in, and stays at the surface, where they can breathe:

- While the AI thinks, as long as it [is there](#when-the-ai-is-there).
- During an action in which the player does not walk, such as eating or crafting, and in a fight.

It is left to whoever sits at the keyboard as soon as they press a key to walk or sneak, so they can dive. After a press of jump it is left to them for 7 ticks more, so that they can press it twice to fly in creative mode. What the AI presses never makes them take off. While paused, nobody swims for the player. It does nothing for a player who rides or flies, and under a ceiling it does not help.

To get out of the water there are [goto](goto.md#out-of-water) and [make_path](make_path.md). For lava, see below.

## On a ladder

A player who presses nothing slides down a ladder or vines, 3 blocks in a second (vanilla), and falls below the lowest rung. So they hold on by themselves, which is to sneak there:

- When an action, such as a `goto`, has ended on a ladder or right above it, whatever ended it. This holds while paused, too, and when the AI is gone.
- While the AI thinks, as long as it [is there](#when-the-ai-is-there).
- During an action in which the player does not walk, such as eating or crafting. One who breaks the floor under their feet does not hold on to what is below, such as vines, and lands on the next floor. For a click on a block, such as a trapdoor or a chest, they let go for one tick: with something in hand, one who sneaks would use that on the block instead. In the tick before they climb, so that they do not slide off the lowest rung.

It is left to whoever sits at the keyboard as soon as they press any key of those that move the player. In scaffolding nobody can hold on (vanilla), but there is a floor on each block of it. An action for which the player sneaks, such as [place_block](place_block.md), takes them down in it by a block or more, and its reply says where they are. Where nothing is below, as in an arm to the side, its bottom holds them up, and whatever walks next first jumps back on top. It does nothing for a player who rides or flies.

To get off the ladder there is [goto](goto.md#ladders-vines-and-scaffolding).

## On a magma block

A magma block hurts whoever stands on it and does not sneak (vanilla). So the player sneaks there by themselves, at the same times as [on a ladder](#on-a-ladder), and also in a fight. For a click on a block they let go for one tick, too, which can take half a heart. How they get across is told under [goto](goto.md#magma-blocks).

## Out of lava

Lava kills a player without armor within about 3 seconds (measured), and the AI needs longer than that to answer. So when any part of the player gets into it, they get out by themselves, in the same game tick:

1. When there is [no shore](#without-a-shore), or it is 3 steps away or more, they first drink what keeps lava from hurting them, such as a potion of fire resistance, if they carry it. Without a shore they then dig one.
2. They swim to the nearest shore. What a shore is, and how they get there, is the same as [in water](goto.md#out-of-water), only slower: about 27 ticks for a block to a side and 30 for one up (measured).
3. Then they walk on to the nearest place without lava, or anything else that hurts, on any of its 8 sides, if there is one within about 5 steps.
4. If they burn then, they put out the fire. With a `water_bucket` in the inventory, they pour the water where they stand and take it back. Without one, they walk into the nearest water within about 20 steps, if they get there alive.
5. If they cannot, they eat at once until they are full, because a full player gets health back. If they would die all the same, they have something stronger, such as a `golden_apple` or a potion of healing or fire resistance: the weakest that is enough. After every meal they look whether they get to the water now.

For the AI it is like [fighting back](#fighting-back): a running action ends with `ERR IN_LAVA`, the others answer that until the AI has been told, `get_status` waits until it is over, and the next success tells how it went. It comes before a fight, which ends with `stopped=in_lava`.

```
- in_lava escaping=true hint="call get_status until it no longer says escaping=true"
- in_lava out=true pos=5,64,0 health=11 burning=true
```

| Key | Meaning |
|---|---|
| `escaping` | `true` while the player is still on the way |
| `out` | `true` when they are out |
| `stopped` | Why they are not: `no_shore` when there is [no shore](#without-a-shore) and they cannot dig one, `stuck` after 5 tries, `paused`, `died`, or `other_dimension` when a portal took them away |
| `pos`, `health` | Where they are then, left out after `other_dimension`, and their health |
| `burning` | `true` when they are still on fire, and it hurts them |
| `poured` | Where the water still is that they have poured, when they could not take it back |
| `dug` | How many blocks they have dug out of an [edge that was too high](#without-a-shore) |
| `ate` | What they have eaten or drunk, in this order, such as `cooked_beef,golden_apple` |
| `way_out` | `false` when they could do nothing at all [without a shore](#without-a-shore). The action went on then |
| `hint` | What to do next: after `escaping`, call `get_status` again; after `way_out=false` and `stopped=no_shore`, call `get_status` until they are out; after `poured`, once they are out, take the water back |

Without armor, getting out costs about 9 of 20 health from 1 block away with a `water_bucket`, and about 18 from 2 blocks. From 3 blocks the lava alone takes about 21.

Whoever drinks a potion of fire resistance first loses 16, however far the shore is and however long they dig. So with 20 health they live with 4.

So a `water_bucket` is worth carrying wherever there is lava. In the nether water evaporates, and only the food helps.

- While no action is running, it needs the same as fighting back: the AI [is there](#when-the-ai-is-there), is not paused, and nobody plays by hand.
- It does nothing for a player who rides or flies.
- A player who does not burn, as with a potion of Fire Resistance or in creative mode, gets out as well: `goto` does not lead out of lava.

### Without a shore

In a pit whose edge is a block higher than the lava there is no shore. The player digs one by themselves, because the AI would be too late:

- They dig the 2 blocks above the height of the lava, or as many of them as there are, where that takes the least time together with the way there. Then they climb into the hole.
- [The rules of break_block](break_block.md) hold as well, so a block that holds back lava stays.
- They dig [what is natural](make_path.md) first. Only where that gets nobody out, they dig what somebody may have built. What holds things, such as a chest, stays.
- A block that takes longer than 30 seconds stays, too, such as stone without a pickaxe. In lava everything takes 5 times as long as on the ground.

When that is not possible, the player stays at the surface. They look for a way again every 10 seconds, and swim ashore when there is one. The `hint` in the event tells the AI to call `get_status` until they are out.

Without armor and without a potion of fire resistance, the lava kills within the 3 seconds from above, unless the edge is quick to dig.

## Dragon's breath

The ender dragon leaves clouds of breath: where it sits, and where its fireballs hit. In vanilla one takes up to 6 health a second on normal difficulty and 9 on hard, whatever the player wears, so it kills them in 4 seconds or less. The AI needs longer than that to answer. So when the player is in one, or a fireball is about to hit so near that it would leave one right at them, they walk away by themselves:

1. When they are within 26 blocks of the middle of the end, to 17 to 19 blocks away from it, where they can [wait for the dragon](attack.md#the-ender-dragon).
2. When they are farther away or there is no way to that, to the nearest place that no cloud reaches, even when it has grown to 7 blocks.
3. When there is none of these either, to the nearest one that none reaches now.

For the AI it is like [fighting back](#fighting-back), with the same error `ERR ATTACKED` and an event of the same name. It comes before a fight with other mobs, which ends with `stopped=in_breath`, and after [lava](#out-of-lava). During an `attack` on the dragon, that keeps the player out of the breath itself.

Whoever is outside of a cloud does not walk into it: [goto](goto.md#keeping-away-from-danger), [make_path](make_path.md#no-way) and the way up to an [end crystal](attack.md#end-crystals) lead around it, and when there is no other way, the error says at once that it is in the way. Only in a fight with the dragon they rather go through a few blocks of it than touch its head.

```
- attacked by=ender_dragon with=dragon_breath escaping=true hint="call get_status until it no longer says escaping=true"
- attacked by=ender_dragon with=dragon_breath out=true pos=3,61,17 health=20
- attacked by=ender_dragon with=dragon_breath way_out=false hint="get out of the breath with make_path"
```

| Key | Meaning |
|---|---|
| `escaping` | `true` while the player is still on the way |
| `out` | `true` when they are out |
| `stopped` | Why they are not: `stuck` when they have not got to where they wanted, or `paused`, `died`, `in_lava` or `other_dimension` |
| `pos`, `health` | Where they are then, left out after `other_dimension`, and their health |
| `way_out` | `false` when there is no way that they could walk. The action went on then. It is told once, and they look again every second |

- A cloud does nothing in its first second in vanilla, and they walk away in that time.
- A cloud from a lingering potion looks different, and does not count.
- It needs the same as fighting back: the AI [is there](#when-the-ai-is-there), is not paused, and nobody plays by hand. It does nothing for a player who rides or flies, or in creative mode.
- [DragonGameTest](attack.md#dragongametest) checks it.

## Calm endermen

An enderman gets angry when a player looks it in the eyes for a quarter of a second, from up to 64 blocks away. On level ground, looking straight ahead is enough from about 17 blocks away on.

So when the player would look a calm one in the eyes, the server is told of a look a little lower or higher. On the screen nothing changes, and the player still walks, digs and fights where they look there. This holds during every action and while the AI thinks.

The server gets the look as it is:

- While the player plays by hand or has paused the AI.
- While the player rides something, such as a boat.
- While the player draws a bow or uses another item that goes by the look, and when they click to place a block. For so long a calm enderman may notice.
- When no other look is free of the eyes of all endermen.

An enderman that is angry already is not taken into account.

## When something happens to another player

Two things can matter more than what the AI is doing:

| Event | When | Values |
|---|---|---|
| `player_to_bed` | Another player lies down in a bed, and the night needs more sleepers. Once in a night, and again when more of them sleep than ever in it. While the player lies in bed too, it waits until they get up | `name`, of those that the player sees; how many others are `sleeping`; how many players are `needed` for the night to pass |
| `player_attacked` | A mob hurts another player within 32 blocks. Once in a fight, which is over when no mob has hurt them for 15 seconds | `name`, what hurts them as `by`, `pos`, `dir`, `dist` and `health` as in [get_surroundings](get_surroundings.md#players) |

Long work then **winds up**: it begins nothing new, puts in order what it would leave half done, and ends. What to do about it is up to the AI:

```
OK built=41 left=63 stopped=event pos=14,64,-7 hint="decide first what to do about what has happened; to go on, call build again with the same arguments"
left
- oak_planks n=63 at=10..18,67..73,-3
events
- player_to_bed name=Alex sleeping=1 needed=2 hint="the night passes as soon as needed= players sleep; to be one of them, call sleep"
```

- **Long work** is [mine](mine.md), [level_ground](level_ground.md), [build](build.md), [build_design](build_design.md), [tear_down](tear_down.md), [farm](farm.md), [make_path](make_path.md), [goto](goto.md), [sail](sail.md), [fish](fish.md) and [barter](barter.md).
- **Put in order** is what the player leaves behind: they finish the block in hand, come down from their pillar and take it away, dig what would be left in the air, close the door behind them, bring the line in and pick up what lies there.
- **Everything else goes on to its end**, such as a fight, sleeping or eating, and its reply brings the event. So does [pen_animal](pen_animal.md), because the animal would be left on the lead.
- **Calls that the AI has sent before it knew** are answered with `ERR INTERRUPTED`, as after [an attack](#fighting-back). So is long work that is called before the AI has been told. The reason has the event, and the same call again begins.
- **What is over by then is not told**, such as when all have got up, unless work has ended for it. Work that something else ends before it has wound up, such as an attack on the player or a pause, does not count.
- What happens to the player themselves [comes first](#fighting-back) and ends everything at once, as ever.

A fall, fire or a blow of another player does not count as an attack. Who sleeps is known only from what the server says, which it does not where nobody can sleep through the night.

`player_died`, `player_joined`, `player_left` and `player_said` are only told. They end no work.

## Blocks in creative mode

In creative mode the tools that place blocks take every block that they need by themselves, as a player does from the inventory of that mode. So the AI can build with an empty inventory. That holds for [place_block](place_block.md), [build](build.md) and [build_design](build_design.md) with their helper blocks, [make_path](make_path.md), [level_ground](level_ground.md), what [mine](mine.md) and [tear_down](tear_down.md) place to stand on or to mend a floor, and what [farm](farm.md) plants.

- A player who may use commands as well needs no blocks for `build` and `build_design`: these build [with commands](build.md#with-commands).
- They take a block that the player carries first. One is enough, because placing uses up none in vanilla. So replies say `left=unlimited` and `carried=unlimited`.
- A new one comes to the first empty slot of the inventory. Without one, it takes the place of the last plain block there, which creative mode gives again at any time. Tools, and blocks with a name or something in them, stay. When there is nothing else, `place_block` says that there is no room.
- While a [screen with items](#while-a-screen-is-open) is open, they take none.
- It is only for blocks: what other tools need, such as a `water_bucket`, the player has to carry. So do the torches that `mine`, `make_path` and `level_ground` put up where it is dark, because no mob goes after a player in creative mode.

## On the screen

What the player sees of the AI. It needs nothing from the AI, only what the mod itself is doing.

The HUD line in the top-left corner, in the [language of the game](#language):

| Text | When |
|---|---|
| `AI: walking to 120,64,-35 (14/37)` | An action is running. A walk also shows how many of its steps are done, `make_path` how many steps of the straight way it is nearer, `mine` how many blocks are gone, `build` how many are there, `level_ground` how many are dug or filled, `tear_down` how many are taken down, and `farm` in how many places everything is done |
| `AI: could not walk there: no way found` | A call has just failed. It is shown for a second, with the kind of error only; the AI is told the details. The next call, a fight or a pause takes its place at once |
| `AI: Iron Pickaxe is about to break (uses left: 10)` | Something the player wears or holds has only 10 uses left. It is shown once, for 2 seconds, or after a fight or a pause |
| `AI: look around` | The AI thinks about its next call; this is what the last one did |
| `AI: fighting off Zombie (B to stop)` | The player [fights back](#fighting-back). It names the mob with the red outline |
| `AI: stepping aside (B to stop)` | What the player does in a fight, or against something that attacks them meanwhile, that takes only a moment |
| `AI: getting out of lava (B to stop)` | The player gets [out of lava](#out-of-lava) |
| `AI: getting out of dragon's breath (B to stop)` | The player gets [out of dragon's breath](#dragons-breath) |
| `AI: paused (B to resume)` | The player [paused](#pause) the AI |
| `AI: off` | The AI cannot connect: no folder for the connection info is set, or the server did not start. The log says why |
| Nothing | The AI [is not there](#when-the-ai-is-there), or has not called a tool yet |

Of failures and warnings only the last one is shown, and a warning comes before a failure. There is none for a call that the AI cancelled itself, nor for a pause, a fight, lava or dragon's breath, which have lines of their own.

What takes only a moment takes the place of what the player is doing, at once, and is there until the next such thing or for a second after it:

| Text | When |
|---|---|
| `stepping aside` | Out of the way of an arrow, a fireball or a creeper that is about to explode, or of a blow while the player does something else than fight |
| `raising the shield` | Against the same |
| `getting behind cover` | To where archers do not see them |
| `getting away` | From a fight that would kill them |
| `swimming ashore` | Out of the water in which something attacks them |
| `repairing Diamond Pickaxe with experience` | Taking a damaged thing in the off hand [for the experience that comes](#repairing-with-experience) |
| `shooting at Skeleton` | At a mob that they do not get to |
| `hitting back Fireball` | What can be hit back, such as the fireball of a ghast |
| `getting out of the dragon's way` | When the ender dragon charges at them or flies past |

To hit, to step back after it and to stand behind the shield until the next hit are parts of the fight, and have no text of their own. They follow each other so fast that nobody could read it.

The line below it says what they have picked up, such as `Picked up: Rotten Flesh ×3, Iron Ingot ×1`:

- It is gone 3 seconds after the last of it. What comes in a fight stays until 3 seconds after the fight, so a look at it then tells what the mobs have dropped.
- Of more than 3 kinds it names the last 3 and says how many there are in all.
- It is not there when the first line is not, nor while the AI is paused. Experience does not count.
- When the inventory has room for only a part of a stack, it counts the whole stack, as vanilla tells it.

In the world there are marks that only this player sees:

| Mark | When |
|---|---|
| A thin mint-colored line on the floor along the whole way to the target, or on the water | `goto`, `sail` and `enter_portal`, and `mine`, `build`, `level_ground`, `tear_down`, `farm` and the tools that [walk closer](#getting-within-reach) on each way that they walk; with `make_path` it goes as far as nothing has to be dug or placed |
| The next few blocks of this line in a pale lime | The player sprints there now. It does not tell where they are going to sprint later |
| A mint frame around the block of the target | All of the time that these tools walk |
| An orange frame around the blocks to dig, and a faint orange tint on them | `make_path`, `mine`, `build`, `level_ground`, `tear_down`, `farm` and `break_block` |
| A see-through block in a violet frame where one will be placed | `make_path`, `mine`, `build`, `level_ground`, `tear_down`, `farm` and `place_block` |
| A violet frame around the block that is used, such as a chest, a lever, a bed or a sign | The tools that use a block |
| A red outline around one mob, as vanilla has for glowing ones | A fight: the mob that is hit, or to which the player goes, such as an archer, or the animal that is hunted |

- None of them flickers or moves by itself. The line on the floor begins half a step before the player and moves along with them.
- From more than 8 blocks away the line on the floor stands up and faces the player, and from 32 on it gets wider, so that it is never thinner than a pixel.
- The lines of a frame are as thin as those that vanilla draws around the block the player looks at, from afar as from up close, and have a thin dark rim. So a target 100 blocks away is a very small square.
- Blocks that touch have one frame together, which follows their shape. Around the blocks to dig it has all of its edges, as if they were made of glass; the others only have those of the sides toward the player.
- `make_path` plans about 8 steps of its road at a time, and shows these. After them there are no marks until it has found the next ones. When it finds another way, the marks change with it.
- All of them can be seen through blocks, but for the orange tint. The part of the line on the floor that is behind something is fainter, and so are the see-through blocks.
- They are gone as soon as the action ends, except the frame of something that is done at once, such as placing a block: it stays for three quarters of a second. After a pause it is gone at once, too.
- F1, which hides the HUD, hides them too.
- While [take_picture](take_picture.md) takes a picture, they are hidden, except the red outline, which is only missing in the picture.

### Language

What the player sees is in the language that is chosen in the options of the game: English or Traditional Chinese (`zh_tw`). In any other language it is English, but the names of blocks, items and mobs are always those of the game. What the AI is told is English in any case.

Another language takes one more file beside [en_us.json](../../src/main/resources/assets/wayfarer/lang/en_us.json).

## Pause

The player presses **B** to pause or resume the AI. Holding it counts as one press. The key can be changed under Controls > Wayfarer.

While paused:

- Every tool except `get_status` answers `ERR PAUSED` and does nothing. `get_status` [waits](get_status.md#during-a-fight-in-lava-or-in-a-pause) until the AI may go on.
- A running action, such as a `goto`, stops where it is, and so does a fight. On a ladder the player [holds on](#on-a-ladder).
- The HUD line in the top-left corner shows `AI: paused (B to resume)`.

While a screen is open, B does nothing, as in vanilla. There are three exceptions, where B pauses, but does not resume:

- The screens that the AI opens itself, such as that of a crafting table. While the player types into the search field of the recipe book, a name at an anvil that they have opened, or on a sign, B is a letter like any other.
- The chat that vanilla opens in bed, for [sleep](sleep.md#keys-in-bed), as long as nothing is written in it.
- The death screen and the loading screen, because `respawn` goes through them.

## While a screen is open

Only B makes the AI stop. While the player looks at a screen, such as their inventory, the chat or the menu of Esc, the AI plays on: it walks, breaks, places, eats and fights, and the player still [fights back by themselves](#fighting-back). The screen stays open.

Some things wait until it is closed, for at most 3 seconds. Then the error says `the user has a screen open`:

- Taking something in hand from outside the hotbar, while the screen shows items, such as the inventory or a chest. The player may be moving them. In a fight the best weapon in the hotbar is used instead.
- What moves items in the inventory, such as `craft` and `equip`.
- What opens a screen itself, such as a chest, a bed or a sign. It would take the place of the one that the player looks at.

In a singleplayer world that is not open to LAN, the menu of Esc stops the whole game, as in vanilla. Then mobs do nothing either, and everything goes on when it is closed.

## When the AI is there

Claude Code keeps a connection to the game open from when it connects until it ends. As long as it does, the AI is there: before its first call, however long it thinks, and also when it has nothing to do and waits for the user. When Claude Code ends, the mod sees it within a few seconds.

Another client may not keep one open. Then the AI is there for 30 seconds after its last call or action.

## While another window is in front

Vanilla opens its menu when another window has been in front for half a second, unless that was turned off with F3 + P. In a singleplayer world that is not open to LAN, the whole game then stops. But whoever lets the AI play writes to it in another window, so:

- As long as the AI [is there](#when-the-ai-is-there), the menu does not open, and the game goes on.
- When it is not, or is paused with B, the menu opens as in vanilla.
- If the menu has opened in this way, it goes away as soon as the AI connects or calls a tool, and the game goes on. That happens only while the other window is still in front. A menu that the player has opened with Esc stays.

After the menu has gone away, a click into the game takes the mouse back.

## Mouse

The player presses **Left Alt** to let go of the mouse and use other windows while the AI plays on, and again to take it back. The key can be changed in the same place.

A click into the game takes the mouse back too. As in vanilla, a left click does not hit anything then, but a right click uses what the player holds.

With the mouse in the game, the player can look around while the AI plays:

- While an action or a fight is running, the mouse turns only the camera, also in the view from behind (F5). The player goes on facing what the action needs, so this disturbs nothing, and the server sees nothing of it.
- The camera stays there for 3 seconds after the last movement of the mouse. Then it looks where the player does again.
- When the action ends meanwhile, the player turns to where the camera looks.
- While no action is running, the mouse turns the player as in vanilla.

## Cancelling

When the AI cancels a call (MCP `notifications/cancelled`), as Claude Code does with its tool `TaskStop` when the user writes during a call that they want something else:

- A running action, such as a `goto`, stops where it is, before it does anything in the next tick.
- One that is still waiting for the game does not start at all.
- A `get_status` that waits for the end of a fight or a pause, or until the player is out of lava, stops waiting. The other tools answer at once, so there is nothing to stop.
- The AI does not see the reply any more, so the [events](#events) wait for the next success.

The same happens when the AI ends its session or connects again: whatever it was still doing in the old session is over.

It also happens when the AI just disappears, for example because its terminal was closed: once the [connection that Claude Code keeps open](#when-the-ai-is-there) has broken off and no new one has come for 3 seconds, which takes up to 7 seconds in all. When another client without such a connection disappears, its running action goes on to its end: a `goto`, for example, walks on to its target.

Every call needs an id of its own, as MCP demands. One with the id of a call that is still running is refused, because the running one could not be cancelled any more.

## Tests of shared rules

### PauseGameTest

- Pressing B pauses and pressing it again resumes, checked through `get_status` and `get_surroundings`.
- Holding B pauses once, and does not resume.
- Pressing B in a loading screen pauses, and so does pressing it just before that screen opens.
- What the HUD shows is checked by [HudGameTest](#hudgametest), and its texts by unit tests.

### HudGameTest

- After the player has broken a stone, the second line tells of the cobblestone that they have picked up, and is gone some seconds later.
- What they pick up in a fight is there for as long as the fight goes on, and for a moment after it. Experience that comes with it is not told of.

The texts of what takes only a moment are checked where the player does it:

- `stepping aside` and `raising the shield` in [DodgeGameTest](#dodgegametest) and [BowFightGameTest](attack.md#bowfightgametest), and that there is none for the shield in a fight hand to hand in HudGameTest
- `getting behind cover` and `getting away` in [FightMovesGameTest](attack.md#fightmovesgametest)
- `swimming ashore` in [DefenseGameTest](#defensegametest)
- `shooting at Skeleton` in BowFightGameTest
- `hitting back Fireball` in [FireballsGameTest](#fireballsgametest)
- `getting out of the dragon's way` in [DragonGameTest](attack.md#dragongametest)

### LanguageGameTest

- In English, a text has the English name of the block in it.
- After choosing Traditional Chinese, the same text is Chinese, and so is the name. Where Chinese has another order, the item and the animal are in the right places.
- Choosing English again brings the English text back.

### MarksGameTest

At y=250, with nothing but stone and the sky around. The marks are found by their colors on screenshots.

A `goto` to a target 45 blocks away:

- Before the walk nothing is mint-colored.
- During the walk the line is on the floor, and the target is marked above it, at the horizon.
- While the player sprints, the line is lime-colored right before them and not farther on. It is all mint for a player who has too little food to sprint.
- The line can be seen behind a wall, also after a step that turns its back to the player, and with improved transparency on in the video settings.
- With the HUD hidden they go away, and they come back with it.
- After pausing they are gone.

A `make_path` through a wall:

- Before it nothing is orange. While the player walks up to the wall, the frames around the blocks to dig are there.
- After pausing they are gone.

A `break_block` and a `place_block`:

- The block has an orange frame while it is broken, and a violet one just after it is placed. Both are gone soon after.

An `attack` on a husk with a cow beside it:

- During the fight only the husk has the outline; before it and after pausing neither has.

The see-through blocks are not checked, nor are the frames around blocks to use. That the line on the floor moves along without a jump is, by unit tests.

### PlayerControlGameTest

- An action with a bug ends, its caller gets the exception, the keyboard input is back and the next action can start. The game goes on.
- An action that is cancelled before its start, or before its first tick, does nothing, and the next one can start without waiting for a tick.
- An action that is cancelled while it runs does nothing more, and the keyboard input is back.
- An action that changes its input while it runs is given the new one, and the keyboard input is back afterwards.
- When the player changes dimension or leaves the world, the action ends and the reply says so.
- Only an action that outlasts death, such as `respawn`, goes on when the player dies and comes back. Meanwhile no other one can start, and pausing ends it.
- While something such as a fireball takes the player for a moment, the action gets no ticks and no keys, but the player goes on sneaking. Afterwards it goes on with its own input. When it is cancelled meanwhile, the keyboard input is back.
- When the game stands still, `get_status` and a running `goto` both answer `ERR TIMEOUT`, and the walk does not go on afterwards.

### ClosedScreenGameTest

- The player picks up an apple in the moment in which the client has closed a chest, a crafting table, a furnace or an enchanting table, and the server has not heard of that. The client knows of the apple afterwards, and so does the AI.

### DefenseGameTest

- When a husk comes while the player breaks a block, `break_block` ends with `ERR ATTACKED`, and so does a `goto` during and after the fight. `get_surroundings` tells of the fight while it goes on, and `get_status` of how it went. A `goto` that was sent together with it is still `ERR ATTACKED`, and the next one works.
- Pressing B ends the fight at once and gives the keyboard back.
- Neither a cactus nor an iron golem that hurts the player ends `break_block`. Its reply ends with the event of the golem, with `fought=false`.
- When an iron golem hurts the player and an angry husk is in reach, they kill the husk. The next `get_status` ends with both events.
- An arrow that hurts the player while a husk is near does not end the fight.
- A husk that hits back does not end `attack`.
- Against a husk with 1000 health the player fights on after more than a minute. A `get_status` that is called meanwhile answers when the husk is dead.
- After a fight against an invulnerable husk, `goto` gets away although it hurts the player again.
- The same after a hit of a blaze or a ghast 20 blocks away. The event says `stopped=out_of_reach`, and the health that the hit has left, also when the news of the health come a tick after those of the hit.
- The player kills a slime of size 2 beside them before it has hurt them, and leaves the smallest ones alone into which it splits.
- In creative mode the player leaves such a slime alone. Back in survival mode, they kill it.
- After `/tick freeze`, a fight against an angry husk ends and `goto` works. After `/tick unfreeze`, the fight begins again.
- A player who leans out over the edge of the floor steps back onto it.
- After a `get_status`, the player kills a husk that attacks, and the next `goto` ends with `ERR ATTACKED`.
- After the fight with a husk that held an iron ingot, the player picks that up, and the event says so. A stick that was there before stays there.
- When a husk that attacked is killed by a command, the event says `died=husk` and not `killed`, but `killed=husk` when the player had hit it shortly before.
- Up on a ladder, the player turns to a husk behind them. When it hits them there, they slide down to the floor, but hold on where the ladder ends 4 blocks above it.
- The player also kills a husk that attacks while the inventory is open, with the sword in the hotbar and not the better one outside it, and with the chat open, with the better one. The screen stays open.
- When a fight with a shield ends behind the chat, the shield is down.
- While they fight a vindicator with an axe, or a slime, the shield stays down all the time. They kill it and lose no health.
- With a golden apple in the off hand, they fight without ever using it.
- With gold on the head, they leave a piglin alone that is after something, until it has hurt them.
- In the middle of a pool with a drowned beside them that has hurt them, they swim ashore and hit it on the way.
- They do nothing while paused, while a key to walk is held, and 30 seconds after the last call of an AI that keeps no connection open.
- During a fight, every tool that is not an action succeeds and tells of it, and `read_text` at a lectern ends with `ERR ATTACKED`. After the fight, `inspect_area` tells how it went, and so does `respawn` when the player has died. After either, `goto` works.
- When the player gets to the nether during a fight, the event says `stopped=other_dimension` and nothing of what lies where a mob has died.

### DodgeGameTest

A skeleton on a pillar shoots every 2 seconds, always right at the player, and there is no way to it. The first arrow begins a fight that ends with `stopped=out_of_reach`. After that no arrow hits the player:

- While the AI thinks, they step aside from each, and are back at the end. With a golden apple in the off hand, they do not use it.
- On a fence, they step down from it.
- [break_block](break_block.md) with a stone pickaxe succeeds. With a bare hand, the reply says why the block does not break.
- [goto](goto.md) across the way of the arrows and right into them gets to its target.
- In a hole of one block, they raise the shield, and `break_block` succeeds.
- On the edge of that hole, on the way into it with `goto`, they stand behind the shield until the arrow flies, step aside from it and do not walk back into its way. `goto` succeeds.
- On the way into that hole they step back from the stones around it, from where only a jump leads on. `goto` looks for the way again and succeeds. So does [enter_portal](enter_portal.md) with a portal in the hole.
- At a river, they step down from the bank, on the way to the water and once they have put their boat onto it. [sail](sail.md) gets back up there and succeeds.
- When the skeleton stands on the floor, they go there and kill it.

### FireballsGameTest

- While the AI thinks, during `goto`, `make_path` over a drop, `break_block`, `eat` and a fight, the player hits the fireball of a ghast back. It kills the ghast, the player keeps all of their health, and the action succeeds.
- The same with three shots of a blaze and a shield, which hurt them neither and set nobody on fire. In the fight they go on hitting the husk while the shots come.
- While the AI is paused, the fireball hits the player.

That they get out of the way of the ender dragon, or raise the shield, is checked by [DragonGameTest](attack.md#dragongametest).

### FallingGameTest

- A player who falls 30 blocks onto the edge of stone, of leaves and of a fence while the AI thinks keeps all of their health, carries the bucket of water again, leaves no water behind, and is moved by the keyboard. So does one who is eating, and the meal succeeds.
- After 3 blocks, and in water, they still have their pickaxe in hand.
- Without water, and in the nether with it, a fall of 10 blocks costs 7 health, and the pickaxe is still in hand.

### EndermanGameTest

- An enderman stays calm when the player walks toward it with `goto`, looks it in the eyes while the AI thinks, and does so while eating. The player goes on looking there on the screen.
- With endermen at every height behind the target, `shoot` still hits it, and `place_block` still turns a dispenser as wanted.
- While the AI is paused, an enderman that the player looks in the eyes gets angry.

### ApproachGameTest

For what is too far away or behind something, on a long floor at y=250, mostly with a chest 14 blocks away. That each tool walks there is checked by its own test.

- The player walks to the first place from which they reach the chest, and no farther. The reply has `you`.
- When they reach it already, they do not move, and there is no `you`.
- They walk around a wall in front of a chest, and the wall is still there. When it goes from side to side, they do not move, and the error names it. The hint is to break it, or, when it is of bedrock, to go to a place from which they see the chest. When the way around it is longer than 32 blocks, the error names a place, and from there the same call works without a step.
- They go through a door and close it.
- With lava in front of the chest, behind a wall two blocks high and behind a gap, no way is found. The player does not move, and has all of their blocks afterwards.
- For a chest in a box of glass the error names the glass.
- 37 blocks are too far, and the error says so. 32 are not.
- Without a chest, and for bedrock, the player does not move.
- From a boat they cannot walk, and the error says so.
- A player who flies in creative mode comes down first. The reply has `you`, also when they need no step from there.
- When they are paused or attacked on the way, or the call is cancelled, the error says that nothing has been done yet. After the pause the same call works.

### GetSurroundingsGameTest

- When the time of day or the weather changes, the next `get_status` ends with the event, and the `get_surroundings` after it has none.

### FriendsGameTest

- Where another player stands, `place_block` names them.
- Who comes into the game, dies in lava and leaves it is told with the next reply, each once.

### InterruptGameTest

Alex, a player of the test, is 10 to 30 blocks away from the player. Each time the reply has `stopped=event`, the hint and the event.

Alex goes to bed:

- During a `goto`: it ends within a few blocks. A second `goto` and a `break_block` that were sent with it are `ERR INTERRUPTED`, and the next one arrives.
- Before a `goto`: it does not begin. The same again arrives.
- Before a `place_block`: the block is placed, and the reply brings the event. When Alex gets up and lies down again in the same night, nothing is told.
- While the player goes through a door: they close it behind them first.
- During a `make_path` and a `mine`, also while that digs its way to ore: they end soon.
- While the player digs away a high wall from a pillar: no helper block is left, nothing of the wall is up in the air, and the player is on the ground.

A zombie hits Alex while the player builds a column from a pillar:

- The player comes down, and the pillar is gone.
- At the next hit in the same fight, the column is built to its end.

When Alex falls, a `goto` arrives.

What is no news any more, and what still is:

- Alex goes to bed during a `build`, and B pauses the AI before the player is down from the pillar. Alex gets up, and after another press of B a `goto` arrives.
- With Sam as a third player in the game, Alex goes to bed while the player lies in bed. After the call of `sleep` has been cancelled, the next reply tells of Alex.

A zombie hits Alex while the player rows past a skeleton on the bank that is after them: the boat stops only where the skeleton is more than 16 blocks away.

### WearNewsGameTest

- An iron helmet, which has 165 uses, is told with 33 and with 16 uses left, and not with one more or just below. After being hurt twice more, there is one line with 14 uses.
- When `equip` changes a helmet that is about to break for a new one, its reply does not tell of the old one, which is in hand then.
- A stone pickaxe with 3 uses left is told when it is in hand, and again after breaking a block with it. An axe that is not in hand is not told.

### MendGameTest

The damaged things have the mending enchantment, and the off hand holds a shield unless something else is said. Afterwards everything is where it was before, on the server as well.

- A pickaxe outside the hotbar gets 20 uses from an orb with 10 points that flies to the player while the AI thinks, and the level stays at 0.
- It gets uses from a husk that the player kills, from a trade, and all that 64 iron ingots in a furnace give.
- A helmet is repaired while the player digs diamond ore.
- With a totem in the off hand, and with an empty off hand and a full inventory, nothing moves, and the experience goes to the level.
- With an empty off hand and two free slots, the pickaxe is back in the inventory once something else fills them.
- With experience behind glass: the shield is back one tick after a husk begins to be after the player, and stays there. It stops a fireball from 24 blocks away. It is back when the AI is paused, and when the experience has not come for a while. `break_block` on obsidian has the pickaxe.
- It is also back while the inventory is open, after dying where the player keeps what they carry, and once more when the server says that it was not.
- As long as there is an ender dragon, nothing moves.
- The same while fishing is tested with [fish](fish.md#fishgametest).

### InventoryFullGameTest

- With one empty slot there is no event. When it is filled, the next `get_status` ends with `inventory_full`, and the one after it has none.
- The reply of a `drop` that makes room has none. When the slot is filled again, the event comes again.
- With a full inventory there is none after coming to the nether, or when the server says some ticks late what is in it.
- An event that was not told before the world was left is not told after entering it again with a full inventory.

### WaterGameTest

- While the AI thinks for 5 seconds after `get_status`, the player stays at the surface with all their air, and also while they eat.
- Sneaking takes them down, and when the key is let go they come up again.
- While paused they sink, with keyboard input, and after resuming they come up again.
- Getting out of the water is tested with [goto](goto.md#watergametest).

### LavaGameTest

- When the player gets into lava while eating, `eat` ends with `ERR IN_LAVA`, and so does a `goto` meanwhile. `get_surroundings` tells that they are on the way out, and `get_status` where they came out. After that, `goto` works.
- While the AI thinks, from one block off the shore, the player is out before the lava hurts them a third time. The next `goto` ends with `ERR IN_LAVA`.
- They come up from the bottom of a pool 3 blocks deep.
- With a `water_bucket` that is not in the hotbar, they put out the fire and have it again afterwards, and no water is left.
- When the AI is paused as soon as the water is poured, the event says where it lies with `poured=`, and the `hint` how to take it back.
- Without one, they put it out in water nearby.
- In the nether they keep the bucket of water, and the event says `burning=true`.
- When they get there from the lava of the overworld, the event says `stopped=other_dimension` and no place.
- Where there is no water, a hungry player with enough health eats until they are full, and keeps their `golden_apple`.
- A player with 20 health and no other way eats the `golden_apple`, and lives until the fire is out.
- They walk away from lava that flows over the floor to them.
- In a fight with a husk, the fight ends with `stopped=in_lava`, and then the player gets out. A `goto` meanwhile ends with `ERR IN_LAVA`.
- Pressing B on the way ends it at once and gives the keyboard back.
- They do nothing while paused, and while a key to walk is held.
- In a pool with an edge that is too high, the event says `way_out=false` once, although the player bobs up out of the lava meanwhile. The player stays at the surface, and `goto` ends with `NO_PATH` and the same hint.
- Between stone walls 3 blocks high, a player with 20 health, a diamond pickaxe and a potion of fire resistance drinks, digs 2 blocks and gets out alive.
- Where all of the edge is cobblestone but one block of stone, they dig the stone, although it is farther away. Where all of it is cobblestone, they dig that.
- From 4 steps off the shore, one with such a potion drinks first and gets out alive.
- Between barrels they drink, and leave the barrels alone: the event says `stopped=no_shore`. Once one of them is broken, they get out by themselves.

### LostFocusGameTest

- With another window in front, vanilla's menu opens while the AI does not play, and the world stops.
- When the AI calls `get_status`, the menu goes away, the world goes on, and the menu does not open again.
- A menu that the player has opened stays when the AI calls a tool.
- After pressing B the menu opens again, and stays when the AI calls `get_status`.
- While the AI keeps a connection open, the menu does not open for 40 seconds without a call. Once the connection has ended, it opens.

### MouseKeyGameTest

- Pressing Left Alt lets go of the mouse without opening a screen or pausing the game.
- Pressing it again takes the mouse back.

### MouseLookGameTest

- During a `goto`, the mouse turns the camera to the side, and the player goes on facing the way, on the server as well.
- After 3 seconds without a movement, the camera looks along the way again.
- With the mouse moving all the time, the walk ends where it should. Then the player looks where the camera does, and the mouse turns both.

### GotoGameTest

- Pressing B during a walk stops it with `ERR PAUSED` and gives the keyboard back.
- So does cancelling the call.
- After connecting again during a walk, a new `goto` works at once.
