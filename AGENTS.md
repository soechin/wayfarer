# Wayfarer Development Guide

Wayfarer lets an AI (Claude Code or Codex) play Minecraft Java as an ordinary player through MCP. It grows **a small slice at a time**: each slice is a feature that works end to end and is proven before the next one starts.

## Environment

- Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, Loom 1.20.2, Gradle 9.9.4, Java 25
- Versions live only in `gradle.properties`; do not repeat them elsewhere.
- Minecraft 26.x is unobfuscated: there are no mappings, and dependencies use `implementation`, not `modImplementation`.

## Adding Features

1. **One working feature at a time**: pick a feature the AI can use and add only what it needs, with its tests. Do not add things that "might be needed later".
2. **Keep tables simple, keep flows small**: game knowledge (mobs, crops, drops, stations) lives in plain data tables. Behavior flows (navigation, combat, tasks) are composed of small classes, never one large class.
3. **Cite sources**: when code is adapted from existing code, the commit message names where it came from.

### Roadmap

1. MCP server with a `ping`/`get_status` tool, to confirm the AI side can connect.
2. Observation summary.
3. Pause and take-over (the player can stop the AI at any time), HUD status.
4. Simple actions: walk somewhere, break one block.
5. Safety rules come with the tool they are for: keeping away from danger with walking, which blocks the AI may break with breaking, and so on for placing, interacting and attacking. **No tool that changes the world goes live without step 3 and its own rules.**
6. Complex gameplay (combat, dragon, road building, livestock) comes last, and only when actually needed.

Done: 1 to 4, with the rules of 5 for walking, breaking and placing, crafting, smelting, brewing, using chests, enchanting, using anvils, grindstones, smithing tables and stonecutters, trading, equipping, dropping items, using buckets, bottles, flint and steel, bone meal, ender eyes, composters and the tools that change a block, planting, opening doors and working levers and buttons, shearing, milking and feeding animals, fishing, bartering with piglins, attacking, going through portals, eating, sleeping, respawning, writing notes that outlive a restart, and reading and writing signs and books; of 6, fights that also begin by themselves when a mob attacks, with a shield and after animals (`attack`), and roads that walk, dig and place blocks (`make_path`). Next: chosen by what a real AI lacks when it plays with these tools.

## Architecture

- `wayfarer.core`: pure logic, knowledge tables, results and error codes. **Never imports `net.minecraft`**; covered by JUnit: every rule, and every reason to refuse or to stop, has a test. The build fails below 90% of the lines of a class or of the branches of a package, and below 100% of both in `core.breaking`, `core.placing`, `core.crafting`, `core.smelting`, `core.brewing`, `core.storing`, `core.enchanting`, `core.repairing`, `core.cutting`, `core.trading`, `core.equipping`, `core.dropping`, `core.items`, `core.using`, `core.attacking`, `core.eating`, `core.sleeping`, `core.switching`, `core.fishing`, `core.road`, `core.going`, `core.notes` and `core.writing`, and for `core.control.Answer`, `core.control.ClickProgress`, `core.control.InventoryProgress` and `core.control.StationProgress`.
- Other `wayfarer` packages: world reading, actions, tasks, tools; may use Minecraft.
- Dependencies point downward only: tools → behavior → actions/navigation → world reading → `core`. Packages on the same layer do not reference each other; shared code moves one layer down.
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

## Testing and Acceptance

A slice is done only when all of these hold:

- `./gradlew build` passes (including JUnit).
- New or changed logic in `core` has unit tests, and they are green.
- Features with in-game behavior ship with one or two game scenarios.
- Flaky scenarios are not accepted: split them into stable small scenarios, or drop them. No review ledgers, flaky tables, or similar processes.
- Never change an assertion just to make a test pass; any assertion change is justified in the commit message.

## Commits

- English, Conventional Commits (`feat`, `fix`, `refactor`, `test`, `docs`, `chore`).
- One concern per commit.

## Documentation

- This file is the only development guide; keep it short. Before adding a rule, consider whether a test or build check can enforce it instead.
- No separate plan, known-issues, or acceptance-log documents; track work in issues or in conversation.
- `docs/tools/` has one page per tool (purpose, sample reply, errors, what the tests check) and a README for shared rules; a change to a tool updates its page.
- `docs/unit-tests.md` says in one line what each unit test checks; a change to a unit test updates its line.
- Everything committed to the repository is in English: code, comments, commit messages, and documentation.
- The one exception is the Traditional Chinese translation, `*.zh-TW.md`, of `README.md`, this file and every page in `docs/`. A change to one updates the other; where they differ, the English one counts.
