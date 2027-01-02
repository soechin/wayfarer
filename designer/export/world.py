"""Write a design as a save of the vanilla game, finished and on flat grass."""

import json
import re
import struct
import time
from collections import defaultdict
from functools import cache
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

from components.blocks import DIR, side
from export.anvil import BYTE, FLOAT, INT, INT_ARRAY, LONG, SHORT, compressed, indices, region
from export.delivery import other
from export.text import contents, read, signs
from validation.geometry import SIGN_LINES, cells, check, decode

# The dimension type minecraft:overworld in the game's data has min_y -64 and height 384.
BOTTOM = -64
SECTIONS = 24
# Design choice. The floor of a design lies one above grass at sea level, as in the README.
# Cost: 124 layers of stone that nobody asked for, which take no space in the files.
FLOOR = 64
LAYERS = [("bedrock", 1), ("stone", FLOOR - BOTTOM - 4), ("dirt", 2), ("grass_block", 1)]
GROUND = [name for name, height in LAYERS for _ in range(height)]
# Design choice. The player starts this far outside the site and sees the entrance as a whole.
APPROACH = 16
# What the game writes as the version of the storage into level.dat.
STORAGE = 19133
# LevelChunk.postProcessGeneration completes the positions that a chunk lists, before a player gets the chunk.
# Blocks take the shape that their neighbours give them, and water starts to flow. The rules stay in the game.
UNFINISHED = re.compile(
    r"(_stairs|_fence|_wall|_pane|_bars|_mushroom_block|^mushroom_stem|^note_block|^redstone_wire|^water)$"
)
# These keep more than a state. The game draws a chest only when the chunk lists it. The names are those of
# BlockEntityType.
ENTITIES = {
    "barrel",
    "blast_furnace",
    "brewing_stand",
    "chest",
    "comparator",
    "crafter",
    "dispenser",
    "enchanting_table",
    "furnace",
    "hopper",
    "jukebox",
    "lectern",
    "smoker",
}
# A block in a save has no neighbours that tell it about a change, so redstone would stay as it is written. These get
# a tick when the chunk is there. A torch that is written unlit lights then and tells the others.
WAKING = {"comparator", "redstone_torch", "redstone_wall_torch"}
# Design choice, in ticks. Hoppers wait until redstone has settled, or those that it locks would hand things on before.
# The longest way through the redstone of a design may take that long. Cost: a machine begins a second later.
SETTLING = 20
LEFT = {"north": "west", "west": "south", "south": "east", "east": "north"}


def release(root):
    """What the game says about its version. Gradle keeps the game in the checkout."""
    properties = (root / "gradle.properties").read_text(encoding="utf-8")
    wanted = re.search(r"^minecraft_version=(\S+)", properties, re.M)[1]
    jar = next((root / ".gradle/loom-cache").rglob(f"minecraft-common-*-{wanted}.jar"), None)
    if not jar:
        raise ValueError("Run ./gradlew build in the Wayfarer checkout first")
    with ZipFile(jar) as game:
        return json.loads(game.read("version.json"))


def having(block, **states):
    name, _, old = block.rstrip("]").partition("[")
    return f"{name}[{','.join(filter(None, [old, *(f'{k}={v}' for k, v in states.items())]))}]"


def finished(blocks):
    """The same blocks as they stand once a player has placed them, with the second halves of doors and beds."""
    result = {}
    for p, block in blocks.items():
        if "_bed[" in block:
            result[p] = having(block, part="foot")
            result[other(p, block)] = having(block, part="head")
        elif "_door[" in block:
            # DoorBlock.getHinge. Two doors side by side open from the middle.
            dx, dz = DIR[LEFT[side(block)]]
            hinge = "right" if "_door[" in blocks.get((p[0] + dx, p[1], p[2] + dz), "") else "left"
            result[p] = having(block, half="lower", hinge=hinge)
            result[other(p, block)] = having(block, half="upper", hinge=hinge)
        elif block.endswith("_leaves"):
            # LeavesBlock.getStateForPlacement. Others wither away from a trunk.
            result[p] = having(block, persistent="true")
        elif block.startswith(("redstone_torch", "redstone_wall_torch")):
            result[p] = having(block, lit="false")
        else:
            result[p] = block
    return result


def construction(paths, manifest):
    """All blocks of the design files with the water that the player pours, and what signs and containers keep."""
    blocks = {}
    kept = {}
    for name in dict.fromkeys(row["file"] for row in manifest["sections"]):
        kept.update((p, written(lines)) for p, lines in signs(paths.designs / name).items())
        kept.update((p, stored(stacks)) for p, stacks in contents(paths.designs / name).items())
        for body in read(paths.designs / name):
            blocks.update(decode(body)[0])
    blocks = finished(blocks)
    check(len(blocks) == manifest["occupied"], "Unexpected number of blocks", len(blocks))
    for entry in manifest["manual"]:
        check("water" in entry["action"], "Only water can be added", entry)
        for place in entry["at"].split(";"):
            for p in cells(place):
                check(p not in blocks, "Water in a block", p)
                blocks[p] = "water"
    return blocks, kept


def state(block):
    name, _, states = block.rstrip("]").partition("[")
    result = {"id": "minecraft:" + name}
    if states:
        result["properties"] = dict(pair.split("=") for pair in states.split(","))
    return result


def section(names):
    kinds = {name: i for i, name in enumerate(dict.fromkeys(names))}
    result = {"palette": [state(name) for name in kinds]}
    if len(kinds) > 1:
        result["data"] = indices([kinds[name] for name in names], len(kinds))
    return result


def ground(number):
    """The 4096 blocks of a section without the design, layer by layer from below."""
    layers = (GROUND[16 * number :] + ["air"] * 16)[:16]
    return [name for name in layers for _ in range(256)]


@cache
def untouched(number):
    return section(ground(number))


def written(lines):
    """The data of a sign with these lines in its middle. The wax keeps it from opening when a player clicks on it."""
    above = [""] * ((SIGN_LINES - len(lines)) // 2)
    messages = (above + list(lines) + [""] * SIGN_LINES)[:SIGN_LINES]
    return {"front_text": {"messages": messages}, "is_waxed": (BYTE, 1)}


def stored(stacks):
    """The data of a container with these stacks in it."""
    items = []
    for stack in stacks:
        if stack.item:
            item = {"Slot": (BYTE, stack.slot), "id": "minecraft:" + stack.item, "count": (INT, stack.count)}
            if stack.name:
                item["components"] = {"minecraft:custom_name": stack.name}
            items.append(item)
    closed = [stack.slot for stack in stacks if not stack.item]
    result = {"Items": items}
    if closed:
        result["disabled_slots"] = INT_ARRAY, struct.pack(f">{len(closed)}i", *closed)
    return result


def chunk(version, x, z, blocks, kept):
    sections = {}
    entities = []
    ticks = []
    unfinished = [[] for _ in range(SECTIONS)]
    for (i, j, k), block in blocks:
        number, h = divmod(j - BOTTOM, 16)
        u, v = i % 16, k % 16
        if number not in sections:
            sections[number] = ground(number)
        sections[number][h << 8 | v << 4 | u] = block
        name = block.partition("[")[0]
        if UNFINISHED.search(name):
            # ProtoChunk.packOffsetCoordinates.
            unfinished[number].append((SHORT, v << 8 | h << 4 | u))
        place = {"x": (INT, i), "y": (INT, j), "z": (INT, k)}
        if name in WAKING:
            ticks.append({"i": "minecraft:" + name, **place, "t": (INT, 1), "p": (INT, 0)})
        if name in ENTITIES or name.endswith("_sign"):
            kind = "sign" if name.endswith("_sign") else name
            waiting = {"TransferCooldown": (INT, SETTLING)} if name == "hopper" else {}
            entities.append({"id": "minecraft:" + kind, **place, **waiting, **kept.get((i, j, k), {})})
    # The light and the height maps are missing here. The game computes them when it loads the chunk.
    return {
        "DataVersion": (INT, version),
        "xPos": (INT, x),
        "zPos": (INT, z),
        "yPos": (INT, BOTTOM // 16),
        "status": "minecraft:full",
        "sections": [
            {
                "Y": (BYTE, BOTTOM // 16 + n),
                "block_states": section(sections[n]) if n in sections else untouched(n),
                "biomes": {"palette": ["minecraft:plains"]},
            }
            for n in range(SECTIONS)
        ],
        "block_entities": entities,
        "block_ticks": ticks,
        "PostProcessing": unfinished,
    }


def regions(version, blocks, kept):
    chunks = defaultdict(list)
    for p, block in blocks.items():
        chunks[p[0] // 16, p[2] // 16].append((p, block))
    files = defaultdict(dict)
    for (x, z), content in chunks.items():
        files[x // 32, z // 32][x, z] = chunk(version, x, z, content, kept)
    for (x, z), content in files.items():
        yield f"r.{x}.{z}.mca", region(content)


def place(project):
    """Where the northwest corner of the design goes, where the player starts, and where they look."""
    width, depth = project.width, project.depth
    x, _, z = project.entrance or (width // 2, 0, depth - 1)
    beside, along = x - width // 2, z - depth // 2
    if abs(beside) > abs(along):
        start = (width - 1 + APPROACH if beside > 0 else -APPROACH, -1, z)
        yaw = 90 if beside > 0 else -90
    else:
        start = (x, -1, depth - 1 + APPROACH if along > 0 else -APPROACH)
        yaw = 180 if along > 0 else 0
    i, j, k = project.start or start
    return (-x, FLOOR, -z), (i - x, FLOOR + j + 1, k - z), yaw


def settings(title, game, spawn, yaw, survival):
    version = INT, game["world_version"]

    def saved(data):
        return compressed({"DataVersion": version, "data": data})

    def dimension(kind, generator):
        return {"type": "minecraft:" + kind, "generator": generator}

    flat = {
        "biome": "minecraft:plains",
        "features": (BYTE, 0),
        "lakes": (BYTE, 0),
        "layers": [{"block": "minecraft:" + name, "height": (INT, height)} for name, height in LAYERS],
        "structure_overrides": [],
    }
    level = {
        "DataVersion": version,
        "version": (INT, STORAGE),
        "Version": {
            "Id": version,
            "Name": game["name"],
            "Series": game["series_id"],
            "Snapshot": (BYTE, not game["stable"]),
        },
        "LevelName": title,
        "LastPlayed": (LONG, int(time.time() * 1000)),
        "GameType": (INT, 0 if survival else 1),
        "allowCommands": (BYTE, 1),
        "difficulty_settings": {
            "difficulty": "normal" if survival else "peaceful",
            "hardcore": (BYTE, 0),
            "locked": (BYTE, 0),
        },
        "initialized": (BYTE, 1),
        "spawn": {
            "dimension": "minecraft:overworld",
            "pos": (INT_ARRAY, struct.pack(">iii", *spawn)),
            "yaw": (FLOAT, yaw),
            "pitch": (FLOAT, 0),
        },
    }
    generation = {
        "seed": (LONG, 0),
        "generate_structures": (BYTE, 0),
        "bonus_chest": (BYTE, 0),
        "dimensions": {
            "minecraft:overworld": dimension("overworld", {"type": "minecraft:flat", "settings": flat}),
            "minecraft:the_nether": dimension(
                "the_nether",
                {
                    "type": "minecraft:noise",
                    "settings": "minecraft:nether",
                    "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"},
                },
            ),
            "minecraft:the_end": dimension(
                "the_end",
                {
                    "type": "minecraft:noise",
                    "settings": "minecraft:end",
                    "biome_source": {"type": "minecraft:the_end"},
                },
            ),
        },
    }
    # Without a radius the player starts at the spawn itself instead of somewhere around it.
    rules = {"minecraft:respawn_radius": (INT, 0)}
    return {
        "level.dat": compressed({"Data": level}),
        "data/minecraft/world_gen_settings.dat": saved(generation),
        "data/minecraft/game_rules.dat": saved(rules),
    }


def save(project, paths, manifest, game):
    """Put the world into a new archive beside the reports. A world that is being played stays as it is."""
    origin, spawn, yaw = place(project)
    blocks, kept = (
        {tuple(a + b for a, b in zip(p, origin)): value for p, value in values.items()}
        for values in construction(paths, manifest)
    )
    files = settings(re.sub(r"[-_]", " ", paths.name).title(), game, spawn, yaw, project.survival)
    for name, data in regions(game["world_version"], blocks, kept):
        files["dimensions/minecraft/overworld/region/" + name] = data
    target = paths.reports / f"{paths.name}.zip"
    paths.reports.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(dir=paths.root) as tmp:
        archive = Path(tmp) / target.name
        with ZipFile(archive, "w", ZIP_DEFLATED) as out:
            for name, data in files.items():
                out.writestr(f"{paths.name}/{name}", data)
        archive.replace(target)
    return target
