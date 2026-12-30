# build_design

Builds one part of a design that the user has put into the [folder for designs](read_design.md#the-folder), or that the AI has saved with [write_design](write_design.md). The AI gives the name, the part and the place, and the mod takes the blocks from the file. So nobody has to paste a design into the chat, and the AI need not write it a second time.

It builds in the same way as [build](build.md), which takes the blocks from the call itself.

## Arguments

| Name | Meaning |
|---|---|
| `design` | The name of the file, as [read_design](read_design.md) tells it, such as `school/24-tea-house.txt` |
| `part` | Which part of it. May be left out for a file with a single one |
| `x`, `y`, `z` | Where the point `0,0,0` of the file comes in the world. They are added to every position in the file |
| `only_count` | Optional: `true` to place nothing and only be told how many blocks the part takes |

With the same `x`, `y` and `z` for all files of a folder, each comes to its place beside the others. To bring a single building to a place, the AI subtracts: when `read_design` says `at=235..265,0..12,19..41` and the lowest corner in the northwest is to be at `100,64,200`, it gives `x=-135 y=64 z=181`.

## Reply

That of [build](build.md#reply), with a line more at the end:

```
OK built=310 left=605 stopped=time_up pos=104,65,190 hint="call build_design again with the same arguments"
left
- ...
design file="school/24-tea-house.txt" part=1 parts=4
```

When every block of the part is there, the line leads to the next one:

```
OK built=295 pos=104,69,190
design file="school/24-tea-house.txt" part=1 parts=4 hint="this part is finished; for the next one, call build_design with part=2 and the same design, x, y and z"
```

- After the last part there is no such hint.
- All positions in the reply are those in the world.
- With `only_count=true` a part that is there already gets the hint as well.
- The next steps of `build` that are for whoever writes the design are said in another way, because the AI cannot change a file of the user: what it has to add goes into a call of `build`, and what is in the way can stay.

## The unfinished building

A part that is not finished is [remembered](build.md#the-unfinished-building) like any other building, with its positions in the world. [get_status](get_status.md#unfinished-building) shows it, and `build` without arguments goes on with it. Only the reply of `build_design` tells which part comes next, though, so calling that again with the same arguments is just as good.

The place of a design and which parts are finished are not remembered. The description tells the AI to write them down with [write_note](write_note.md).

## Errors

Those of [build](build.md#errors), and:

- `INVALID_ARGUMENT`
  - There is no design with that name, or it is a folder. The hint has the names that there are.
  - The file has several parts and `part` is missing, or it has no such part.
  - The design would reach outside the world. The hint is about `x`, `y` and `z`.
  - The game does not know a block, or the design lacks the direction in which one stands. The reason names the lines of the part, and the hint tells the AI to pass it on to the user, or to write a design of its own again with `write_design`.
- `NOT_READ`: the part cannot be read; the reason names the line. A mistake in one part does not keep the others from being built, unless it is in a heading.

## Tests

`DesignFolderTest`, `DesignFileTest`, `DesignsTest` and `DesignReplyTest` check the rules, and `BlueprintTest` that a design can be moved.

### BuildDesignGameTest

A hut in a file of two parts, which has positions around 100,0,50 and is built around 0,251,4.

- The mod has made the folder. Outside a world: `read_design` without designs, with all, with a folder and with a part; and `build_design` says that there is no world.
- The exact refusals: an unknown name, without `part`, without `y`, above the world, too far away, an unknown block, and a mistake in the file. Nothing is placed.
- The walls and the roof, then the door: each part is finished, the first one leads to the second, and afterwards everything on the floor is as the file says, and nothing else is there. `only_count` before and after.
- Too few blocks: the next step names `build_design`, and `get_status` has the building with its place in the world. The same call goes on, and so does `build` without arguments, which finishes it. Then it is no longer remembered.
- A three-part redstone design. Build the frame and lamp, install the lever and two stone pressure plates, then place the iron door. Check that the lever turns the lamp on and off and that the door opens when the player stands on either plate and closes when they leave it.
- A design that the AI saves, with the same name as one of the user: an unknown block leads back to `write_design`, the same name again is refused without `replace=true`, and `read_design` shows it with `saved=true`. The wall in it is built in two places. Without `blocks` nothing is deleted; with `remove=true` the design is, and that of the user counts again.
