# write_design

Saves a design of the AI in a file. [build_design](build_design.md) builds it again from there: at another place, in another world, after a restart, or in the same place to put back what a creeper has blown up. It places nothing. What [build](build.md) builds is forgotten when it is finished, unless the AI saves it here.

## Arguments

| Name | Meaning |
|---|---|
| `design` | The name of the file, such as `small_house.txt`: 1 to 32 small letters from `a` to `z`, digits and `_`, and then `.txt` |
| `blocks` | The whole design, written as [a file with a design](read_design.md#a-file) is: the lines that `build` takes, with `# build 1`, `# build 2` and so on for its parts, and other lines with `#` that say something about it |
| `replace` | Optional: `true` to write it in the place of a saved design with the same name |

The positions can count from any point. When a corner of the building is at `0,0,0`, the `x`, `y` and `z` of `build_design` are where that corner comes.

## Reply

```
OK design="small_house.txt" parts=2 blocks=72 at=0..4,0..3,0..4 hint="to build it, call build_design with this design; its x, y and z are added to each position"
```

| Key | Meaning |
|---|---|
| `design` | Its name, for `build_design` and `read_design` |
| `parts`, `blocks`, `at` | As [read_design](read_design.md#reply) tells them |
| `replaced` | `true` when another one had this name before; left out otherwise |

## Where the files are

In `wayfarer/saved_designs` in the folder of the game, one file for each design, the same for all worlds. The folder is made with the first design.

- The user can read, change, copy and delete them. A changed one counts at once. The AI can only write them: no tool deletes one.
- The file has what the AI has written, word for word.
- The [folder of the user](read_design.md#the-folder), `wayfarer/designs`, is never written to.
- When there is a file with the same name in both, `read_design` and `build_design` take the saved one. That of the user stays as it is, and counts again when the saved one is deleted or has another name.

## A name that is taken

Without `replace=true`, a saved design with the same name stays as it is and the call is refused. The user may have changed it, or it may be all that is left of a building.

## What is not checked

Whether the game has the blocks, and whether one lacks the direction in which it stands. `build_design` says so, also with `only_count=true`, and leads back to `write_design`. So this tool needs no world. A part with more than 4,000 blocks is saved as well, because [with commands](build.md#with-commands) it can be built.

## Errors

- `INVALID_ARGUMENT`
  - The name has other characters, is too long or does not end in `.txt`.
  - The design cannot be read. The reason names the line, or the lines of the part when it is about several.
  - There is a saved design with this name, and `replace` is not `true`.
- `NOT_SAVED`: the file cannot be written, for example because the disk is full. What was there before is still there. The log of the game says more.
- `PAUSED`: while the AI is paused.

It works outside a world as well, and [while the player fights](README.md#fighting-back).

## Tests

`OwnDesignTest` and `DesignWriterTest` check the rules and the files, and `DesignFolderTest` that they are found again. [BuildDesignGameTest](build_design.md#tests) saves a wall in the game and builds it twice.
