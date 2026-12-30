# read_design

Shows the designs that there are in files, those that the user has put into a folder and those that the AI has saved with [write_design](write_design.md): which there are, how large they are, and what is in them. It builds nothing; [build_design](build_design.md) does.

## The folder

`wayfarer/designs` in the folder of the game, the same for all worlds. The mod makes it when the game starts. The user puts text files into it, whose names end in `.txt`:

```
wayfarer/designs/house.txt
wayfarer/designs/school/01-gate.txt
wayfarer/designs/school/02-library.txt
```

- A file is a design of its own.
- A folder is one design in several files. Their positions count from the same point, so that they fit together.
- Every call reads the files anew, so a changed one counts at once.
- What is passed over: other endings, names that begin with a dot, folders in a folder, and links.
- The designs of the AI are in [another folder](write_design.md#where-the-files-are). When a file there has the same name as one here, that of the AI counts.

### A file

The lines are those that [build](build.md#the-design) takes in `blocks`. The positions can count from any point, such as a corner of the building, because `build_design` moves them.

```
# A hut. Its door is in the north.
# build 1: the walls and the roof
cobblestone at=0..4,0..3,0..4
open at=1..3,0..2,1..3;2,0..1,0
# build 2: the door
oak_door[facing=south] at=2,0,0
```

- `# build 1`, `# build 2` and so on divide it into parts, numbered one after the other, because one call builds at most 4,000 blocks. All blocks stand below a heading then. A file without headings is one part.
- Any other line that begins with `#` says something about the design, and the AI is told so in `about`: in front of the first heading about all of it, below a heading about that part. What stands behind the number of a heading is about the part, too.
- At most 1 MiB, as plain text in UTF-8.

## Arguments

Both may be left out.

| Name | Meaning |
|---|---|
| `design` | The name of a file or a folder, as the reply tells it. Without it, the reply lists all |
| `part` | Which part of the file to see block by block |

## Reply

Without arguments:

```
OK designs=2
- folder design="school" files=37
- file design="house.txt" parts=1 blocks=96 at=0..4,0..4,0..4 about="A hut"
```

A folder:

```
OK design="school" files=37 blocks=539586 at=0..500,0..64,0..500 hint="give build_design the same x, y and z for all of these files, so that they fit together"
- file design="school/01-gate.txt" parts=3 blocks=2837 at=228..272,0..17,489..500
- ...
```

A file:

```
OK design="school/24-tea-house.txt" parts=4 blocks=2753 at=235..265,0..12,19..41
- part n=1 blocks=915 at=237..263,0..5,20..40 kinds=bamboo_planks:279,green_terracotta:234,birch_planks:217,glass:50,dark_oak_planks:43 more_kinds=6
- ...
- part n=4 blocks=8 at=248..252,1..2,21..39 kinds=dark_oak_door:8
```

A part, with all of its blocks:

```
OK design="school/24-tea-house.txt" part=4 parts=4 blocks=8 at=248..252,1..2,21..39
blocks
- dark_oak_door[facing=south] at=248..249,1,21;251..252,1,21
- dark_oak_door[facing=north] at=248..249,1,39;251..252,1,39
```

| Key | Meaning |
|---|---|
| `designs`, `files`, `parts` | How many there are |
| `blocks` | How many blocks they have together. A door or a bed is one |
| `at` | The box that they take up, with the positions that are in the file |
| `kinds` | The 5 kinds with the most blocks, with how many |
| `more_kinds` | How many kinds there are besides |
| `about` | What the file says of itself: up to 2,000 characters, in a list 100 |
| `saved` | `true` for a design that the AI has saved; left out for those of the user |
| `unreadable` | Why a file in a list cannot be read, with the line. The others are listed all the same |
| `cut` | `true` when there is more: a reply lists at most 150 files or parts, and at most 30,000 characters of the blocks of a part |

Names and what is written about a design keep their spaces and stand between quotes. In them `"` becomes `'`, as in [notes](read_notes.md#text).

## What it does not read

The name that the AI gives is only compared with the names of the files that are there. It never becomes a path, so no other file can be read with it, whatever it says. Links are passed over, because they lead elsewhere; the folder itself may be one.

## Errors

- `INVALID_ARGUMENT`
  - There is no design with that name. The hint has the names that there are.
  - There is no such part, or `part` stands without a file.
- `NOT_READ`
  - The file cannot be read as a design. The reason names the line, or the lines of the part when it is about several. The hint says what the user can do, or, for a design of the AI, that it writes it again with `write_design`.
  - The folder cannot be read.
- `PAUSED`: while the AI is paused.

It works outside a world as well, and [while the player fights](README.md#fighting-back).

## Tests

`DesignFolderTest`, `DesignFileTest`, `DesignsTest` and `DesignReportTest` check the rules. [BuildDesignGameTest](build_design.md#tests) checks in the game that the mod makes the folder, and the replies outside a world.
