# build

Builds what the AI has designed: it says which block goes where, and the player places all of them, one after the other. What is not finished is remembered, also after a restart.

[build_design](build_design.md) builds in the same way what is in a file, of the user or of the AI, which saves a design with [write_design](write_design.md). [place_block](place_block.md) places one block within reach. To only get to another place, there is [goto](goto.md), and where that finds no way, [make_path](make_path.md).

## Arguments

All three may be left out.

| Name | Meaning |
|---|---|
| `blocks` | What goes where, see [below](#the-design). Without it, the call goes on with the building that is remembered |
| `only_count` | `true` to place nothing and only be told how many blocks it takes. The design is remembered then |
| `forget` | `true`, without the other two, to no longer remember the building. The blocks that are there stay |

### The design

One line for each kind of block, in the form in which [inspect_area](inspect_area.md) answers:

```
cobblestone at=10..18,64..69,-5..3
open at=11..17,65..68,-4..2;14,65..66,3
glass at=14,66,-5
```

- A position is `x,y,z`, each a number or a range `from..to`. A `;` stands between positions.
- Where two lines name the same place, the later one counts. So a house is one box and then what is different in it.
- `open` takes places out again: nothing is placed there, and what is there stays.
- Brackets say [which way a block stands](#which-way-a-block-stands), as in commands: `oak_stairs[facing=east,half=top]`.
- A door or a bed takes two places. The line names the lower half or the foot, and the other half needs no line; one for it, as `inspect_area` writes it, does no harm.
- The id is that of the block or of the item that places it. `minecraft:` in front, a leading `-` and an `n=` do no harm, so lines of `inspect_area` can be copied.
- At most 32,768 places in all boxes together, and at most 4,000 blocks that are still to be placed. The second limit does not hold when it builds [with commands](#with-commands).

### Which way a block stands

What the brackets do not say is as usual:

| Block | Without brackets |
|---|---|
| Logs and others with an `axis` | Upright |
| Slabs | The lower one. `type=double` is two in one place, and counts as two |
| Stairs and trapdoors | Not upside down |
| What a block holds: torches, ladders, lanterns, buttons, carpets, flowers and the like | As the block that is there holds it. `torch` can be one on the floor or one on a wall |

Every other block that a click turns, such as stairs, doors, beds, chests, furnaces, gates and trapdoors, needs `facing`, and a sign on a post `rotation`:

| Block | `facing` is |
|---|---|
| Stairs | The way up |
| Door | The way one looks who walks in from outside |
| Bed | The way from its foot to its head |
| Chest, furnace | The side on which its front is |
| Trapdoor | The side away from its hinge |
| Fence gate | A way through it |
| Hopper | The side to which it hands things on |
| Repeater, comparator | The side from which the signal comes |

What a click sets about a block that is there is set right after it is placed, when the brackets name it: the `delay` of a repeater, the `mode` of a comparator, `inverted` of a daylight detector, `powered` of a lever, and `open` of doors of wood and copper, trapdoors and gates. It clicks as [switch_block](switch_block.md) does. A block that is there already and only stands in another setting is set, too, and takes no item.

`rotation` is the side from which one reads the sign: 0 south, 4 west, 8 north, 12 east. When a direction is missing, the [error](#what-it-refuses) says all this for the blocks of the design.

### Chests side by side

Two chests of the same kind side by side that face the same way become one large chest. Which two, `build` decides for the whole design before it begins, so the order in which they are placed does not matter:

1. What the design says counts. `type=single` keeps a chest apart, and `chest[facing=south,type=right] at=0,64,0` and `chest[facing=south,type=left] at=1,64,0` are the two halves of one.
2. A chest without `type` becomes the half that is missing beside one that is said to be a half.
3. The others without `type` become one by twos. The last one of an odd row stays single.
4. A chest that has no other half in the design joins a single one beside it that somebody else has placed.

## Reply

```
OK built=185 left=103 stopped=no_blocks pos=14,65,1 hint="get what is missing, then call build again with the same arguments"
left
- glass at=14,66,-5 why="stone is there, and build does not dig that"
- cobblestone n=102 at=18,66..68,0;10..18,67..69,-5;18,67..69,1;10,67..69,3;10,68..69,-4..2;18,68..69,-4 cut=true
missing
- cobblestone n=102
```

| Key | Meaning |
|---|---|
| `built` | How many blocks this call has placed |
| `already_there` | How many there were already, when none was left to place |
| `left` | How many are still to be placed; left out when none are |
| `stopped` | Why the call ended before it had tried them all, or had taken all helper blocks away, see [below](#when-it-stops); left out otherwise |
| `pos` | Where the player is now |
| `closed_in` | `true` when no way on foot leads away from the building from where the player is now, such as out of a shelter for the night. Doors count as ways out. Left out otherwise |
| `left_open` | Where a door is that the player has opened on the way and that is still open, because it could not be closed again. It is the lower half, and several are separated by `;`. Left out otherwise |
| `hint` | The next step when some are left: after `time_up` and `no_blocks` for all of them, otherwise for the first one that has a `why`. With `closed_in=true` also how to get out |

- `left` has a line for each kind and reason. `why` is what keeps the block out; without it, it was not its turn yet, or there are too few of it. After `time_up`, only those reasons are told that do not go away with the rest of the building, such as sand over a place that stays empty. A long `at` is cut, with `cut=true`.
- `missing` tells how many more of each kind the player needs.
- `helper_blocks` are blocks to stand on that are still there. After `time_up` with `left=`, that is where the player stays: the next call goes straight on up there. To come down before that, such as for the night, the AI calls [tear_down](tear_down.md) with these lines as `blocks`, and the player comes down over the pillar. When only the time to take them away was too short, the reply has `stopped=time_up` without `left=`, and the next call takes them away. Those that the player does not get at are left for [break_block](break_block.md) in the end.
- `building remembered=false why="..."` comes when the building is not finished and [not remembered](#the-unfinished-building) either.
- `forgotten_build at=0..19,64..74,0..14 dim=minecraft:overworld left=oak_planks:770,glass:44` comes when this design has taken the place of another one: where that was, and what was left of it.
- When not a single block was placed although some were to be, the reply is an error with the reason.
- `built` and `left` count what the player places: a door or a bed is one, and a double slab two.

With `only_count=true`:

```
OK blocks=288 left=288
needed
- cobblestone n=287 left=287 carried=185
- glass n=1 left=1 carried=1
missing
- cobblestone n=102
```

- `needed` has a line for each kind: `n` is how many the design has, `left` how many of them are still to be placed, and `carried` how many the player has, or `unlimited` in creative mode, where it [takes the blocks by itself](README.md#blocks-in-creative-mode).
- `not_loaded` in the first line is how many of the places are too far away for the game to know them and [were not seen before](#what-counts-as-done). They count as still to be placed.
- Without `blocks`, a section `design` gives back the remembered design, for an AI that no longer knows it.

## The unfinished building

- There is one for each world, in a file next to the [notes](write_note.md).
- A call with `blocks` that does not finish is remembered, and so is one with `only_count`. A new design takes the place of the one before when the boxes around the two overlap: then it is a changed design of the same building. Otherwise the one before stays, and the reply says how to remember the new one instead.
- When the new design does not say of all places of the one before what is to be there, such as furniture inside a house that is half built, the reply says in the line `forgotten_build` which building is no longer remembered.
- When it is finished, it is no longer remembered. It is not finished as long as there are helper blocks to take away, unless the player does not get at them. The same holds when its design was changed before the end, such as with one more window: when a finished design says of all its places what is to be there, or that they stay open, there is nothing left to go on with. A call with other `blocks` also looks at the building that is remembered: when none of its blocks is missing any more and its helper blocks are gone, whoever has done that, it is no longer remembered. In another dimension or too far away to be loaded, it stays.
- While a call builds, every other call of `build`, [level_ground](level_ground.md) and [tear_down](tear_down.md) answers `BUSY`, also one with `only_count` or `forget`.
- [get_status](get_status.md#unfinished-building) shows it. In another dimension `build` without `blocks` is refused, and the error names the dimension and the place.

## What counts as done

A block that is there already as the design wants it, with all that the brackets say. `dirt` and `grass_block` count as the same, because grass grows over dirt, and so do `kelp` and `kelp_plant`, into which it turns when more of it is placed on top; vines of the Nether and of caves likewise. `bamboo` counts from when it is planted, although it is a `bamboo_sapling` until it grows by itself. So the same call again goes on where the last one has stopped.

What the blocks beside it decide does not count, even if the brackets have it: the corners of stairs, rails and walls (`shape`), to which sides fences, panes and walls reach, and whether two chests side by side are one large one (`type`). It does not take apart two single ones that are there, see [chests side by side](#chests-side-by-side). For a rail, `shape=east_west` or `north_south` says along which way it is placed, and what the rails beside it make of that later is fine.

The game knows only the blocks near the player, as far as its view distance goes, or that of the server when it is shorter. Farther away, what was there when it last knew the place counts. So a design that is wider than that is finished, too, although nobody sees all of it at once. This is remembered for the design that was built last, until the player leaves the world or the dimension. A place that was never seen counts as still to be placed.

## What it refuses

Before the first block:

- Blocks [without the direction that they need](#which-way-a-block-stands). The error names all of them at once, such as `oak_stairs[facing=]`, and the hint says what `facing` means.
- A property that the block does not have, or a value of it, such as `oak_stairs[facing=up]`. The error names those that there are.
- Two blocks for one place because one of them is a door or a bed, which takes a second place.
- A door or a bed of which a later `open` takes only the second place. The hint says how to write that it is to be placed, or left out. An `open` before the line of the door is fine: that is how a door comes into a doorway.
- An id that is no block, or a block that no item places, such as `water`. The error names the tool to use instead when there is one, also for `water_bucket`, and for `water_cauldron` the `cauldron` that can be placed.

  The hint says to write `open` in the place of the id. Without a line for it, the place would get the block of the box around it.
- `air`: it takes nothing away.
- More than 4,000 blocks that are still to be placed, unless it builds [with commands](#with-commands).
- A place above or below the world, also when only the upper half of a door would be there.

## How it works

Like [make_path](make_path.md), it does one small thing at a time and then looks at the world as it is by then:

1. It places a block that is in sight and reach, in the same way as [place_block](place_block.md#how-it-places), also into water. The lowest comes first, and of these the farthest, because what is near hides what is behind it. When it matters which way the block stands, it does so from where a click turns it that way.
2. When there is none, it goes on where the player gets to on foot, also up on what is built, and leans out over an edge where that is needed, such as for the eaves below the edge of a roof. Of all these places it takes the nearest, whatever the layer, so that it does not have to come back for the last few blocks. Of places side by side it takes the one from which more can be placed.
3. When nothing more can be done there, it goes to the lowest layer that is not finished: onto the building over a [pillar beside it](#helper-blocks) when that is of use, and only otherwise on a small pillar under it. Up there it does all that is to be done before it comes down.
   - It finishes one stretch of the building before it goes on to the next one, beginning with the nearest: what hangs together, up to 16 blocks to each side of where it has begun there and from the ground to the top, such as one tree of an avenue, a piece of a long wall or a high pier. An ordinary house is one stretch. Only what is, or may be, in the way of others is left for later.
4. A plant in a place, such as a flower, is dug first, and so are the leaves of a tree. Short grass and the like give way to the block.
5. Where it turns out that it cannot do what it has walked to a place or gone up a pillar for, it does not do so for the same blocks again until a block near there has changed.

It builds in the order in which a person does:

1. The floors, the walls, the stairs and the roof. With them comes what could not be placed any more when they are there, such as a bed that only stands the right way when it is placed over the wall behind it.
2. What one uses, such as chests, furnaces and beds, and what something else holds, such as torches and ladders.
3. The doors and gates. One that nobody gets at any more when the walls and the roof stand, such as between two rooms to which no stairs lead, comes with these.

Which blocks come first in each of these parts:

- Any layer will do, as long as the rules below allow the block. Of a kind of which the player carries too few, the lowest layer comes first, so that as little of it as possible is missing at the bottom.
- What holds another block comes before it, such as the wall behind a torch. The order of the lines does not matter.
- What would hide another place that the player can still get at comes after it, such as a chest in front of a wall that is not finished. That also holds for places that wait for another block themselves, such as the next step of a gabled roof. When the other place can still get its block in the finished building, such as a floor below a hole in the roof, or when it is the turn of its layer, such as the roof of a high tower, because the player goes up with the building, it is waited for only as long as there is something else to do. A row of a wall is finished before the next one comes on top of it, and a ceiling or a roof waits for what comes right below it and for the floor. Nothing waits for what cannot come before it, such as a ceiling for the lantern that hangs from it. So the stairs to an upper floor come before what is reached over them, and the way over them stays free.
- What is still to come is placed from where the player gets to when the building is finished. So a room to which only a ladder leads is closed from outside.
- Those that close a way come last, such as the last gap in a wall or a step up to the top of one, also when the player carries too few blocks: what is inside a room without a door could not be placed any more once it is closed. That counts what has to wait for another block, too, such as the lamp that hangs from the roof over a closed attic, and what the player gets to only up on the building over a pillar, such as a room at the top of a tower. So one of these can be missing below blocks that are there. What can be placed only from inside a room that is closed in the end, such as a piston that faces into it, comes as long as there is a gap that the player can close from outside after that. It places them from where the player can still get away, on foot or down from a roof. Only when that is not possible, such as for a hut that covers a whole island, it closes the player in, and finishes all the rest before that.
- A gate, or a door that no click opens, is left out, with the reason, while the player lacks a block for a place behind it, because they could not get through it any more.
- When something that may go away is in a place, such as a mob, also where a [helper block](#helper-blocks) goes, it does the others first and comes back up to twice, at least 5 seconds later.
- A block that cannot be placed is tried from up to 3 places.

A player in the air [comes down first](goto.md#in-the-air), as with `goto`. One who is pushed into water meanwhile swims ashore and goes on.

At the building the player walks further down at once than a jump goes up only to where they can walk away from it, so that they are not caught in a pit or a closed room. It opens closed doors of wood and copper that are on its way and closes them behind the player, [as `goto` does](goto.md#opening-doors), but never stops in a doorway to place something. It goes around gates, around doors that need a pressure plate or a lever, around those with something on them that would come off, and for the rest of the call around one that did not open. It also walks around furniture, and neither opens nor uses it.

### Helper blocks

- Over a pillar beside the building, the player gets onto it, such as onto the roof. It gets as high as it has to be, when they carry enough blocks and half of the time of a call is enough to go up on it and to take it away on the way down: 40 blocks of dirt that they dig by hand, and more with a shovel or in creative mode. The pillar stays while they work up there, no block may cut the way back to it, and they take it away on the way down. It stands where the design leaves room; only when there is no such place, where something goes that can also be placed afterwards, such as the overhang of a roof. It never stands in the way of what the player goes up for. When nothing else can be done any more, the player looks once all around, also for the edge of a roof that is not part of the design, such as one from an earlier part of it, and from which they walk to where something is missing. Where that is out of reach from up there, such as the top of a tower on that roof, they put up a second pillar there, when they carry enough blocks for both.
- For what they do not get at like that, they place up to 3 blocks under their own feet. When they stand on one already and get at more from higher up, they go on up on it. Apart from that, a higher one is taken only when nothing else can be done any more, and no way up onto the building was found all around either, because they get at more from the building itself.
- A place that has nothing beside it to place its block against gets a row of up to 3 helper blocks that leads there from what stands already. The sides of a portal frame without corners need that, and the first log of a beam: it only comes to lie when it is placed against something in its line. Such a helper block can also be where the design has a full block, which comes there afterwards. Where the blocks of the design wait for each other, such as a ring of hoppers, each of which is placed against the next one, it can also be where one of these goes: it holds the first of them, goes away, and the others follow one after the other. Where nothing else of the building ever holds a block, such as the next row of a roof whose rows touch only at their edges, they do so while they are up there. Before the first one, it is sure that the player can place all of them, then the block that they are for, and can take them away again, that they close no way, and that there are enough of them, also for the pillar to get up there. A row that has begun is finished before another one begins.
- They are of what `make_path` places ([the same list](make_path.md#what-it-places)), and of these, what the player can take away the soonest.
- What the building still takes is never used for them, because not every one comes back: without a pickaxe cobblestone drops nothing, and what drops can fall to where nobody picks it up. So the player needs some more than the design takes. As many as the building is high, and 3 more, are enough for all of this. With fewer they get onto the building over a lower pillar, or up over what is built, and otherwise the reason says that they are too few.
- It places none in or beside water and lava, because it could not take them away again.
- It places none that would drop into a hopper when the player takes it away, because in a machine it would stay for good in the place of what belongs there. That counts the hoppers up to 16 blocks around the building and those of the design that are still to come. So a pillar stands aside of them, or ends no higher than they are. In creative mode nothing drops, so a pillar stands there as anywhere else.
- It takes them away as soon as they are no longer needed, before something comes that would hide them, and all of them before the call ends, unless [the time is up](#when-it-stops) with more to place: then the player stays up there with the pillar, because the next call would need the same one again. It stands until the building is finished or the player comes down for another reason, such as for more blocks. Before it leaves a place without a block, it waits a second for those that it has just taken away to come back to the player. Before the player comes down from the building, they take away those up there. Those that lead to a place go when the place has something else to hold on to, but not while the player is on the far side of one that is their only way back. One that is just what the design wants in its place stays there. When everything else is done, the player need not get back up any more: for the last ones they also jump down where the fall does not hurt and they can walk away from there.

### With commands

A player in creative mode who may use commands builds with `/fill` and `/setblock` instead of by hand. There is nothing to choose: in survival mode, and without the permission, it builds as above. The permission is that of an operator, or of the owner of a singleplayer world with commands. Vanilla never throws these out for sending many.

- Each box of the design is one command. Where some of its places need nothing, or something else is there, it becomes several.
- What applies as before: a block that is there already as it should be counts as done, plants and leaves give way, and anything else that is there stays, with the reason. So do sand that would fall, what nothing holds, and the pumpkin of a golem. A place with a mob in it is tried up to three times, 5 seconds apart.
- What does not apply: a way to the place, helper blocks, and the distance of 64 blocks. A block may float in the air. Helper blocks that an earlier call has left are taken away.
- What needs others, such as torches, doors and sand, comes when they are there, in whatever order the lines are. Doors, beds and tall plants get both halves.
- What the design does not say is as if a player had placed it: a torch takes the block that holds it, leaves do not wither, and a block in water has water in it. Of two doors side by side, the hinges are on the outer sides. That of a single door is on the left, whatever is beside it.
- After 500 boxes at most, it waits until the server has placed them, and looks at what is there. What is missing after 5 seconds is sent once more, and then left with the reason. When everything is sent it waits half a second and looks again.
- Where the design is so far away that the game does not know the blocks there, the player is taken there with `/tp`, flies above it, and is taken back at the end. When something ends the call before that, such as pressing B, they come down there, unless there is lava, the void or nothing loaded below them. When the building fills the place where they were, they end on top of it.
- The answers of the server to these commands do not show in the chat. Other operators see them, as with every command, unless the game rule `send_command_feedback` is off.

## When it stops

| `stopped` | When |
|---|---|
| `time_up` | After 2 minutes it begins with no further block. When there is more to place, the player stays where they are, also high up, and the helper blocks stay for the next call. When all is placed, it still takes them away, and answers after 140 seconds at the latest. Where the building [is not remembered](#the-unfinished-building), so that no later call knows of them, it also takes them away with more to place, and stops soon enough for that |
| `event` | Something has happened [to another player](README.md#when-something-happens-to-another-player). It begins with no further block. Other than with `time_up`, the player comes down and takes the helper blocks away, because the next call may come much later |
| `no_blocks` | The player carries none of the blocks that are still to be placed |
| `stuck` | Three things in a row went wrong in the same place, such as blocks that the server takes away again; `why` says what |

What keeps a single block out, as `why` says it, and what the hint says then:

| Reason | Next step |
|---|---|
| Something else is there | Take it away, or leave it there with `open` |
| It would fall, such as sand with nothing below it | Name a block below it as well |
| Nothing is next to it, nor to any other block that it hangs on | Name blocks that connect it to the ground or to the rest |
| No open way leads to a place from which the player sees and reaches it | Make a path to a place beside it, or name stairs that lead up to it as well |
| The same, and the player would reach it from a pillar beside a hopper, into which its blocks would drop | The same |
| The player reaches it, but only from where it would face another way, such as a furnace with its front to a wall | Leave the side open from which it has to be placed, or write another `facing` |
| One of the last three, or a block such as a log could only stand in another way, and the player has fewer than 3 [helper blocks](#helper-blocks) more than that place is above the ground | Get as many blocks such as dirt as the place is above the ground, and 3 more |
| A door on the way to it did not open, or something on it would come off; the reason names a place behind it | Go to that place with `goto`, which says which door it is and what keeps it closed, and call it again there |
| It would close the way to others for which the player lacks the blocks, such as the last block of a wall | Get what is missing |
| Nothing holds it, such as a torch in the air | Name the block that is to hold it as well |
| It could only stand in another way there; the reason lists how | Name it like that, or a block beside it that it can be placed against |
| It cannot be placed like that at all, such as three candles at once | Name it as it can stand |
| The blocks would become a golem, which is a mob | Name another block in one of the places, or place the last one with `place_block` to get the golem |
| It was gone again soon after it was placed, because water washes it away, such as a torch | Name a block that fills the place, or take the water away first |
| It is too far away for the game to know what is there | Go there with `goto`, and call it again there |
| What it is to be placed against is still missing | That of the block that is missing |
| The server did not do it when a [command](#with-commands) asked for it, twice | Call it again; when that fails too, place the block with `place_block` |
| Something that may go away stayed there, such as a mob, or something went wrong with it | Call it again; when that fails too, place the block with `place_block` |

A mob that attacks the player, lava that they get into, and the player who pauses the AI end it at once with an error, as with every action. The error says how many blocks are placed and left, and where helper blocks are: `; so far built=2 left=4; helper_blocks that are still there: dirt at=0,251,-3`. The same comes with `TIMEOUT` when a menu has paused a singleplayer game for longer than a call takes.

A house of 288 blocks takes about 90 seconds in one call, and one of 1,102 blocks about 7 minutes in four calls.

## On the screen

`AI: building (120/288)`: how many of the blocks are there, and how many the design has. In the world, the [marks](README.md#on-the-screen) are those of walking, digging and placing. The next blocks of the same kind that the player can place from there are marked as well, up to four.

## Limits

- It gets to the building only over open ways. Where there is none, the hint names [goto](goto.md), which also opens doors.
- It opens no gates, trapdoors or iron doors. What is behind one of these it only places when the player is there already.
- It climbs no ladders. What belongs into a room to which only a ladder leads is placed before the room is closed when it is in the same design. Afterwards it stays out, with the reason, until the player is up there: [goto](goto.md#ladders-vines-and-scaffolding) climbs, and the next call of `build` goes on from that room.
- What is higher than the highest [pillar](#helper-blocks) needs something of the building to stand on, such as stairs.
- A room in the ground that is too deep to jump into is built from its rim. What the player does not see from there is left with the reason, and the building above it is finished all the same: [make_path](make_path.md) leads down into it afterwards.
- For [one large chest](#chests-side-by-side) the player has to see the side of the first one. When they see it from nowhere, as when other furniture is there already, the second one is left with the reason. With `type=single` it is placed as a chest of its own.
- It digs only where a block goes, and only the leaves of trees and wild plants that do no harm and that nobody has planted, such as flowers. Leaves that a player has placed, logs, berry bushes, saplings, crops and wither roses stay, with the reason. So a tree right beside the building can lose some of its leaves.
- It does not pick up helper blocks that fall to a side when it takes them away. Those that come close to the player are picked up as always.
- When time runs out, or something ends the call, one part of the building can stand up to its top while blocks are still missing far below it, or another part is not begun.
- When something ends the call at once, helper blocks stay. They are remembered with the unfinished building, and the next call that goes on with it, or with a changed design in the same place, takes them away. A pillar over which the player gets down from where they are goes last, under their feet. So does one more than 7 high beside which there is another way down, because from the ground its top is out of reach. When the building is no longer remembered, [tear_down](tear_down.md) or [break_block](break_block.md) does.
- `closed_in` goes by how far the player can walk with `goto`, up to 2,000 places. So on top of a tower it is `true` for a player whom the fall would hurt, and left out in creative mode, or while a pillar is there over which they get down. On an island hardly larger than the building it is `true` in the open, too. A player who swims is never closed in.
- Which block closes a way goes by the whole building, however large it is, and by up to 5 blocks around it. Where the only way around leads farther away, such as along a cliff, there is none for `build`: it places the block that closes the near one later than others.
- What somebody takes away while it is out of sight is noticed only when the player is near it again and calls it with the same design.
- It does not watch out for mobs. Blocks that would become a golem are left out, but not those that would become a wither.
- What lava washes away at the very end of a call is not noticed, because lava flows slowly. Another call with the same design places it again.

## Errors

- `INVALID_ARGUMENT`
  - `blocks` cannot be read; the reason names the word.
  - It names [what it refuses](#what-it-refuses), or too many blocks.
  - `forget` stands with another argument.
  - The nearest block that is still to be placed is more than 64 blocks away. The hint is to come closer with `goto`.
  - Without `blocks`, no building is remembered.
- `NOT_IN_WORLD`: the player is outside a world, or left the world meanwhile.
- `NOT_ALLOWED`: the player is in adventure or spectator mode, or rides something.
- `CANNOT_REACH`: the remembered building is in another dimension.
- `NOT_READ`: the file with the remembered building is damaged. The hint says how to go on.
- `NO_PATH`
  - The nearest place is beyond the border of the world.
  - The player does not stand on a floor, or is still in the air after 3 seconds.
  - The player was pushed into water, and there is [no shore](goto.md#out-of-water).
- `NOT_BUILT`
  - Not a single block could be placed; the reason says why.
  - The player respawned or changed dimension, or the AI cancelled the call.
- `PAUSED`, `ATTACKED`, `INTERRUPTED`, `IN_LAVA`, `DEAD`, `BUSY`, `TIMEOUT`: as for [every tool](README.md#replies).

## Tests

After each scenario everything on the floor, 25 by 25 blocks and 20 high, is compared with what should be there: no block is missing or stands in another way, there is none too many, and no helper block is left. In the larger scenarios the player has haste, so that they take away helper blocks at once.

### BuildGameTest

On a floor at y=250.

- A house of 5 by 5 blocks with a floor, walls, a flat roof, a doorway and two windows: finished in one call. The same in creative mode with an empty inventory and without permission for commands, where `only_count` says `carried=unlimited` and that nothing is missing.
- A wall with a doorway across a corridor.
- A portal frame that stands on the ground, and one without corners, which needs helper blocks.
- A pool of 5 by 5 blocks is filled.
- A row of blocks where a flower and short grass grow.
- A wall that goes through the leaves of a tree: those in its places are dug, one that a player has placed stays with the reason, and so does the rest of the tree.
- A room without a door around the player: it is finished from outside.
- The mouth of a tunnel in which the player stands: it is closed from outside.
- A wall that is begun from a rock 2 and 3 blocks high beside it: the player comes down and finishes it in the same call.
- Three planks that reach out over the edge of the floor.
- Something pushes the player into a pool while they build a wall: they swim ashore and finish it.

### BuildStopsGameTest

On the same floor.

- `only_count=true`: the exact reply, with and without `blocks`; nothing is placed, and `get_status` has the building. After `forget=true` it does not.
- A wall is remembered, and somebody else places its blocks: while a layer is missing, another design is not remembered instead; once none is, it is.
- Five blocks for a wall of nine: none is missing in the lowest layer, and `get_status` tells how many are missing. Without any blocks: the error. With the rest, `build` without `blocks` finishes it, and it is no longer remembered. The same design again: `already_there=9`.
- Five columns of 2 blocks far apart, with 5 blocks: the lowest layer is complete, and nothing is above it.
- A stone in the way stays, with the reason; the rest is built.
- A villager in the way that goes away while the rest is built: finished in the same call. One that stays: the gap is left with the reason, and the next call fills it.
- A chicken where a helper block goes, and no other way to connect the two blocks: once it has gone, the same call finishes them.
- An armor stand where the pillar would stand over which the player gets onto a rock: they put it up beside it.
- Pressing B while the player stands on a helper block: the exact error, which names this block and no other, and the keyboard input is back. The next call finishes the building and takes the helper block away.
- The same when the last block has just been placed, and the player still stands on the pillar: the building stays remembered, and the next call takes the pillar away. When somebody else does that, another design is remembered instead.
- The menu that pauses the game while the player stands on a helper block, for longer than the call waits: the same with `ERR TIMEOUT`. The building is remembered, and the next call finishes it.
- Leaving the world while the player stands on a helper block: `ERR NOT_IN_WORLD` with what was built so far, and the game goes on.
- Pressing B while the player is on a rock 5 high, onto which they have got over a pillar: the next call finishes the floor on it, brings them down over the pillar unhurt, and no helper block is left.
- The same when there is a ledge meanwhile from which one jumps down, but not up again.
- The same, but with `tear_down` for the pillar instead, called while the player stands beside it on the rock, in survival and in creative mode: they come down over it unhurt, and the building stays remembered.
- Two floors of 19 by 19 on a rock 5 high, which take longer than one call: when the time is up, the player stays up there, the pillar stays, and the reply tells both next steps. `tear_down` with that line brings them down unhurt, and the next call finishes the floors and leaves no helper block.
- The same by hand in creative mode on a rock 9 high, where no fall hurts: no block of the pillar is left up in the air.
- A rock 9 high, with steps up to it that somebody has built after the pause: the pillar goes from its top all the same, and at no time is a part of it up in the air.
- By hand in creative mode, pressing B on the way up a pillar for two stairs beside the top of a post 19 high, and for a row that is in reach only from the roof beside it: the next call goes on up from there, and does not come down first.
- By hand in creative mode, pressing B when a post 15 high is up, and the player is back on the floor by the next call, which has a door to place on top of the post: from the floor it takes away the lowest blocks of the pillar that was left, and the rest of them from the pillar for the door.
- Other calls of `build` while one builds, also with `forget` or `only_count`: `ERR BUSY`, and the first one finishes.
- A hut that covers a whole island: finished, with `closed_in=true` and how to get out.
- Sand with nothing below it is left with the reason.
- A statue of four blocks of iron and a carved pumpkin: the pumpkin is left with the reason, and there is no golem.
- A torch in a pool of water, which washes it away: it is tried three times at most and left with the reason, and the wall beside the pool is built.
- A server that takes every block back: the error says so.
- Two floors 160 blocks apart, farther than the game sees in these tests: the first call builds the near one and says that the other is too far away. At the other end, the next call finishes the building, and it is no longer remembered. A block that is taken away out of sight is placed again when the player is back.
- The errors for blocks without a direction, a direction that there is not, an unknown id, water, a water bucket, a cauldron with water, no remembered building, and a place without a way to it. The same for a design that reaches above or below the world, also with `only_count=true`: it is not remembered.

### BuildCommandsGameTest

On the same floor, in creative mode with permission for commands.

- Nine blocks that float far above the floor: refused in creative mode without permission, and in survival mode with it, as by hand. With both they are there, the player has not moved, and the chat stays empty. Once more: `already_there=9`.
- A house with furniture whose lines come before those of the walls: torches, a lantern, a ladder, a carpet, a column of sand, a door, a bed, a large chest, three chests without a `type`, a double slab, a sunflower, leaves and a fence. All stand as they would when placed by hand, and the first two of the three chests are one large chest.
- Blocks of others in the place of a wall and in that of the upper half of a door stay, a flower gives way, and a torch in the air and sand with nothing below it are left, each with its reason.
- A repeater with another delay and a closed door where the design has an open one: both are set.
- An armor stand in a wall: the wall is built around it, and the next call without `blocks` fills the gap.
- A golem: its pumpkin is left with the reason.
- A block of stone around the player: they end on top of it.
- Two places 600 blocks apart: both are built, and the player is back where they were.
- Pressing B while the player flies above the far place: they come down there.
- Helper blocks of a call that has built by hand and was paused are gone afterwards. Where the design has a block in the place of one, that block is there instead.

### BuildHelpersGameTest

On the same floor.

- A column of 5 cobblestone with exactly 5: it stands on none of them, but leaves the rest with the reason and the next step, and the player still has it. With 3 more and a pickaxe it is finished.
- The same with one block of dirt: the reason names a pillar of one block.
- One block too few: no helper block is left.
- A block above a pool, which could only be reached by helper blocks in or above the water: none is placed there.
- A column in the middle of torches: it is finished, and no helper block has taken the place of a torch.
- A column of 20 blocks that stands alone, with 21 blocks of dirt: finished.
- A block on top of a post of 10, with the player on a rock 8 high at the other end: they go down and put up the pillar beside the post.
- A block 2 above a post of 4 blocks: a helper block comes between them for a while.
- A row of 5 below a roof, which begins at a helper block behind it, and a platform on the other side for which the blocks are lacking: the helper block is gone before the row hides it.
- A log that lies on top of each of three posts of 5 blocks: finished. For each, exactly two helper blocks come beside it, and none on its other side.
- The same with one post and one helper block too few: none is placed, and the reason says so.
- Two blocks on a roof with an eave of slabs all around: finished. The pillar is one block higher there, because a jump from the block below does not get onto a slab.
- A hut whose roof of slabs stands out on all sides, with torches on the ground around it: finished, and the player is back on the ground. No slab comes on top of the pillar under the eave as long as they need it to get down.
- A design for the middle of a roof that is there already, from the ground: finished. The pillar stands at the edge of that roof.
- The top of a tower 6 high in the middle of a roof, of which the rest is there already, from the ground: finished, over one pillar up to the roof and another one on it.
- A hip roof of stairs on a block 6 high, whose rows touch only at their edges: finished in one call.
- A beam of logs between two posts, and one on top of a wall in the other direction: finished.
- A roof 5 thick that hangs from a block above it, with 4 planks for it: they are placed from the top of a pillar that ends right below the roof, and the player does not go up and down for nothing until the time is over.
- A platform with nothing next to it: the error says so. With a roof of 3,125 blocks in the air it comes within 3 seconds, so the game does not stand still.

### BuildOrderGameTest

On the same floor: what comes first, so that the player still gets at the rest, and that the game does not stand still while that is found out.

- A hut of 5 by 5 with a gabled roof of stairs and a door, 64 blocks: finished in one call.
- A house of 5 by 7 with a floor, walls, a flat roof 6 high, two windows and a door: finished in one call, and the player has gone up from the ground once.
- Two lamp posts 16 apart, each a fence 3 high with a lamp and a slab on it: finished in one call, and the second one begins only when the first one is finished.
- Two piers 19 high and 16 apart, by hand in creative mode: finished in one call, and the second one begins only when the top of the first one is there.
- Three posts in a row, 8 apart, of which only the one in the middle is too high to be reached from the ground: the player puts up a pillar there before they go on to the last one.
- A row on the edge of a roof that is there already and is not part of the design, 9 high: finished, and the player has gone up from the ground once and walked along the edge, instead of putting up a pillar for each few blocks.
- A player on the edge of a step of stairs, with a block to place that would be over their head and one farther up the stairs: they place both, the first one from where they can still stand up and walk on.
- A tower with a ladder to an upper floor, on which there is a torch: finished in one call, with the player outside. When the torch is gone, `goto` gets up there through the closed door, and `build` places another one.
- A tower with a ladder through three closed rooms up to the roof, by hand in creative mode: finished, with every piece of the ladder.
- A room without a door, for which a chest is lacking: the player begins inside, comes out, and leaves a gap open through which they get in, with the reason. With the chest it is finished.
- A room without a door, with a lamp that hangs from its roof: finished in one call. The lamp comes after the roof and before the last gap is closed.
- Three rooms without a door, one on top of the other, with a lamp that hangs from each ceiling: finished in one call, with all three lamps.
- A door between two rooms without a way in, on top of a block 3 high: finished in one call. The door comes before the rooms are closed.
- A gap in the roof of a hut for which a chest is lacking: a way over the roof stays open.
- A room on a rock 6 high, whose last gap is beside the pillar over which the player gets up: finished in one call, whether the design is all of the room or only what is missing of it. The slabs inside come before the gap is closed.
- A cellar 5 deep with walls and a ceiling: finished, and no helper block is left in it. The player gets down to its floor over what is there of its walls, and the ceiling comes last.
- A wall 4 high, and behind it a furnace with its front to it: finished. The furnace comes before the wall is too high to see over.
- A hall of 1,403 blocks behind a door that stays closed, and 3,750 blocks beyond a gap: the reply says why, and no tick of the game takes longer than half a second.

### BuildFarGameTest

On open ground, where the player sees 8 chunks to each side.

- A house of ten corridors, each of which leads back beside the one before it, with a crafting table that is missing at the end of the last one. The player stands right outside of that, and the way in is on the other side: they walk in and place it.

### BuildFurnishedGameTest

On the same floor.

- Chests of which the design says no `type`: two side by side become one large chest, of three the first two, and one goes with a single chest that is there already. One of others beside two of the design stays single, and so do two with `type=single`.
- Stairs to all four sides, also upside down, slabs of all three kinds, logs along all three axes, and the two halves of a large chest. Stairs with `facing=east` are high in the east.
- Torches on a wall and on the floor, a ladder, lanterns, carpets, a flower and a button on blocks of the same design that are named after them.
- A door and a bed whose second place is taken, a ladder that could only stand in another way, and a torch in the air: each is left with its reason.
- A furnace whose front would face a wall, and three candles in one place: the errors with the next step.
- Vines of the Nether, 3 high: finished, and the same call again has nothing to do.
- Three bamboo plants, one of them two high and one written as `bamboo_sapling`: finished, and those that have not grown are saplings. The same call again has nothing to do.
- Rails that lie from east to west and from north to south, with the player on the same side each time.
- A house whose door is closed, with a torch on the outside of the door: the error says that a door stays closed and names a place inside, and `goto` to that place says which door it is and why. Without the torch, the furniture is placed from outside in one call, and the door is closed again.
- Pressing B when the first piece of furniture of a house is there: the next call finishes it.
- A house without its chest, because the player carries none: all the rest is placed, also the door, and what is missing is told. With the chest it is finished, through the door.
- A house with two storeys, stairs, windows, a door, a bed, a chest, a furnace, a crafting table, torches on walls and on the floor and a lantern under each ceiling, 222 blocks: finished in one call. The door is on the outer side of its place, and `goto` walks up the stairs.

### BuildMachineGameTest

On the same floor.

- A column of 5 blocks behind a row of hoppers: finished. No helper block has been where it would drop into one of them, and they are empty.
- The same in the middle of hoppers all around: the two blocks at its top are left with the reason.
- A room without a door, with three pistons in a wall that face into it: finished, and the player is outside. The same when all but one piston and a gap in the glass is there: the piston comes before the gap is closed.
- A ring of 8 hoppers in the air beside a post, each of which hands on to the next one: finished, and all of them are empty.
- Repeaters with delays of 1 to 4, a comparator that subtracts, a daylight detector for the night, a lever that is on, and an open trapdoor, gate and door: finished, and each is set. One repeater is there already with another delay, and one is out of sight in the end.

### Not checked in the game

- `stopped=time_up` while helper blocks are taken away. `WorkProgressTest` checks when the time is up then, and `BuildReportTest` the reply.
- That the next blocks are marked on the screen. `MarksGameTest` checks the marks of the same kind for `make_path` and `place_block`.
- A mob that attacks. Every action ends in the same way then; [README](README.md#tests-of-shared-rules) says where that is checked.
- That the building is remembered after a restart, in another dimension, and when its file is damaged. `BuildingMemoryTest` and `UnfinishedTest` check that.
