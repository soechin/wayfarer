# Wayfarer Development Guide

Wayfarer lets an AI (Claude Code) play Minecraft Java as an ordinary player through MCP. It grows **a small slice at a time**: each slice is a feature that works end to end and is proven before the next one starts.

## Environment

- Java 25, set in `build.gradle`.
- The versions of Minecraft, Fabric, Loom and the test tools live only in `gradle.properties`, and that of Gradle in `gradle/wrapper/gradle-wrapper.properties`; do not repeat them elsewhere.
- Minecraft 26.x is unobfuscated: there are no mappings, and dependencies use `implementation`, not `modImplementation`.

## Adding Features

1. **One working feature at a time**: pick a feature the AI can use and add only what it needs, with its tests. Do not add things that "might be needed later".
2. **Keep tables simple, keep flows small**: game knowledge (mobs, crops, drops, stations) lives in plain data tables. Behavior flows (navigation, combat, tasks) are composed of small classes, never one large class.
3. **Cite sources**: when code is adapted from existing code, the commit message names where it came from.

### What Comes Next

The AI should be able to do what an ordinary player does, building included. [docs/gameplay.md](docs/gameplay.md) lists what that is, and which of it the AI can do so far.

Choose the next feature in this order:

1. What leaves the AI stuck when it plays with these tools.
2. What ordinary players often do and the AI cannot.

**No tool that changes the world goes live without its own safety rules**, and the player can pause it at any time. The rules come with the tool they are for: keeping away from danger with walking, which blocks the AI may break with breaking, and so on for placing, interacting and attacking.

### What Is Settled

- **Tools may tell of blocks hidden in rock, at any distance.** What limits a search is its cost and the length of the reply, not what a human player could see.
- **In lava the reflex (`escaping`) does everything**, because lava kills before an AI can answer. The AI's turn comes when the player is safe or dead, so no text asks it to act while the player is in lava.
- **Whoever is attacked never just takes it, whatever they are doing.** Stepping aside, raising the shield, fighting back and going behind cover that is there are reflexes, because an AI answers too late for them. Placing blocks as a wall is up to the AI. A fight voids what the AI had planned before it; stepping aside voids nothing.
- **What wears off the shield fast is stepped aside from first**, such as the charge of the ender dragon. Where there is no time or no room for that, the shield is only for what would kill the player, be it by the blow or by a fall after it. In a fight hand to hand it stays down before mobs that wear it off fast, such as slimes, and before those that disable it, such as with an axe.
- **`goto` and `make_path` stay two tools**: `goto` uses the ways that are there, `make_path` makes one. Neither takes over the work of the other, and `make_path` does not refuse because `goto` would find a way. The AI tends to prefer `make_path` and then digs up the terrain. So a text names `make_path` only where digging or bridging is to be expected, such as on the way to ore or out of a pit, and `goto` before it where a way may be there already. All other texts name `goto` alone, which says itself when to call `make_path`.
- **The bow is only for enemies that the player cannot get to.** Where there is a way, they fight by hand. `attack` and fighting back decide that by themselves, so `shoot` refuses mobs and names `attack`.
- **A fight takes the same ways as `goto`**: through closed doors, which are closed again afterwards, and up walls of 2 or 3 blocks on placed blocks. So there is one rule for where the player gets.
- **The ender dragon is fought with a sword.** Endless arrows are rare, so that has to be enough. A bow is only a help while it flies, from at most 40 blocks away.
- **When another player goes to bed, or a mob attacks them near by, long work winds up, and the AI decides what to do.** It first puts in order what it would leave half done. What happens to the player themselves ends it at once. That another player has died, come or left is only told, and so is nightfall.

## Architecture

- `wayfarer.core`: pure logic, knowledge tables, results and error codes. **Never imports `net.minecraft`**; covered by JUnit: every rule, and every reason to refuse or to stop, has a test. The build fails below 90% of the lines of a class or of the branches of a package. It fails below 100% of both in what the last rule in `build.gradle` lists, such as the rules for changing the world and what the player carries; a new package with rules of that kind is added there.
- `mcp` (the server) and `notes` (the files with the notes, with the unfinished building and with designs) use nothing but `core`.
- The packages in `wayfarer.client`: world reading, actions, behavior, tools; may use Minecraft.
- Dependencies point downward only: `tools` → behavior (`attacking`, `building`, `escaping`, `farming`, `going`, `mining`, `penning`, `picturing`, `portal`, `sailing`) → `road` → actions (such as `breaking`) and `nav` → `control` → `world` → `core`. Packages on the same layer do not reference each other; shared code moves one layer down.
- `control` runs one action at a time and holds the keys, clicks and screens that the actions share.
- `mixin` stands beside the layers: it ties the packages to places inside Minecraft, and gives them access to what Minecraft keeps private.
- Client-only code goes in `src/client`; shared code in `src/main`.
- Each kind of decision has exactly one source: call it, do not copy and tweak it.

## Code Limits

- A file ideally does one thing. Past about 1000 lines, it is worth considering a split.
- No dead code, commented-out code, or unused parameters. `./gradlew build` fails on any compiler warning, unused import (`./gradlew spotlessApply` removes them), unused local, private member or parameter, or an `AutoCloseable` local that is never closed (PMD, `config/pmd/rules.xml`). A name the language requires but the code does not use is written `_`.
- Threading: the MCP HTTP thread never reads or writes game state directly; always hand off to the client thread.
- Rule numbers (distances, times, limits) are named constants with a comment giving the source: vanilla, derived, measured, or design choice.
  - Vanilla: read with `javap` from the Minecraft jar in `.gradle/loom-cache`, never from memory, and name the class and field. Code that may use Minecraft refers to the vanilla field instead of copying the number.
  - Derived: show the calculation. Measured: say what was measured, how, and the result. Design choice: say the cost.
  - An estimate that was not measured says so.
  - The layout of a test scene (coordinates, sizes) is not a rule number: comment it only when the value matters, and say why.

## Text for the AI

Tool descriptions, hints, replies and `prompts/how-to-play.md` are written for a reader that takes every word literally and has no judgment of its own:

- Say what to do, in positive words. A negative stays only where it is a fact, such as the reason why something was refused, and the next step follows it.
- Say what a tool covers with the tool as the subject, the whole range first and then examples. "You can do X" is read as "X is all you may do".
- "only" stands for a real limit, followed by what to do for the rest. "such as" stands before examples of an open list.
- An order is "When X, call Y", with a number or a key of a reply instead of "soon" or "a little". No two texts contradict each other; where both can apply, one says which wins.
- A description says what the tool does, how to fill in its arguments, how to read its reply and where its limits are. The situation, the reason and the next step belong in the reply or the hint, which come when they are needed. How to play Minecraft is up to the AI. What would be too late afterwards stays in the description, as one sentence of fact.
- A description fits into what the client passes on (`ToolRegistry.MAX_DESCRIPTION_LENGTH`), and the most important comes first.

## Testing and Acceptance

A slice is done only when all of these hold:

- `./gradlew build` passes (including JUnit).
- New or changed logic in `core` has unit tests, and they are green.
- Features with in-game behavior ship with game scenarios for what unit tests cannot check. `./gradlew gameTests` runs them all, `-Ptests=Lava,GotoMaze` only those.
- The game tests check the mod. What `designer/` makes is no part of it: its tests are in `designer/gametest`, and `./gradlew runDesignerTests` runs them after a change to `designer/`.
- Flaky scenarios are not accepted: split them into stable small scenarios, or drop them. No review ledgers, flaky tables, or similar processes.
- Never change an assertion just to make a test pass; any assertion change is justified in the commit message.

## Commits

- English, Conventional Commits (`feat`, `fix`, `refactor`, `test`, `docs`, `chore`).
- One concern per commit.

## Documentation

- This file is the only development guide; keep it short. Before adding a rule, consider whether a test or build check can enforce it instead.
- No separate plan, known-issues, or acceptance-log documents; track work in issues or in conversation.
- A page says what holds now: the rules, how to use it, its limits. How something was measured and how it was before goes into the commit message.
- `docs/tools/` has one page per tool (purpose, sample reply, errors, what the tests check) and a README for shared rules; a change to a tool updates its page.
- `docs/gameplay.md` lists what players do and which of it the AI can do; a change to what the tools can do updates its line. How they do it stays on the page of the tool.
- `docs/unit-tests/` has a page for the tests of each package, which says in one line what each unit test checks; a change to a unit test updates its line.
- Everything committed to the repository is in English: code, comments, commit messages, and documentation.
- There are two exceptions, and in both the English one counts where they differ:
  - The Traditional Chinese translation, `*.zh-TW.md`, of `README.md`, this file and every page in `docs/`. A change to one updates the other.
  - The language files other than `en_us.json`, in `src/main/resources/assets/wayfarer/lang/`. What the player sees comes from these files, what the AI is told is always English.
