"""Check the actual text, including implicit halves, against design geometry."""

import re
import unicodedata
from collections import Counter, deque
from itertools import product

from components.blocks import DIR, HEADROOM, MAX_BATCH, MAX_PIER, MAX_PLACES, item, side
from export.delivery import adjacent, other

# The block tag minecraft:supports_vegetation in the game's data. Elsewhere a plant drops.
SOIL = {
    "coarse_dirt",
    "dirt",
    "farmland",
    "grass_block",
    "moss_block",
    "mud",
    "muddy_mangrove_roots",
    "mycelium",
    "pale_moss_block",
    "podzol",
    "rooted_dirt",
}
PLANTS = re.compile(
    r"allium|azalea|azure_bluet|blue_orchid|cornflower|dandelion|fern|flowering_azalea|lily_of_the_valley|oxeye_daisy|"
    r"poppy|short_grass|\w+_(sapling|tulip)"
)
# The block tags minecraft:sand and minecraft:overrides_mushroom_light_requirement. Other plants need one of these.
SAND = {"sand", "red_sand"}
GROUNDS = {
    "cactus": SAND | {"cactus"},
    "cactus_flower": {"cactus"},
    "dead_bush": SAND,
    "red_mushroom": {"mycelium", "podzol"},
    "brown_mushroom": {"mycelium", "podzol"},
}

# SignText.LINES and SignBlockEntity.MAX_TEXT_LINE_WIDTH in the game, the width in pixels.
SIGN_LINES = 4
SIGN_WIDTH = 90
# How many slots a container has, from the classes of the block entities in the game.
SLOTS = {"barrel": 27, "blast_furnace": 3, "chest": 27, "crafter": 9, "dispenser": 9, "furnace": 3, "hopper": 5}
STACK_LIMIT = 64
# DiodeBlock, RedStoneWireBlock and RedstoneTorchBlock ask for a floor.
ON_FLOOR = {"comparator", "redstone_torch", "redstone_wire", "repeater"}
SIDES = {*DIR, "up", "down"}
STATES = re.compile(r"[a-z0-9_]+(?:\[[a-z_]+=[a-z0-9_]+(?:,[a-z_]+=[a-z0-9_]+)*\])?")


def check(ok, *detail):
    if not ok:
        raise ValueError(detail)


def cells(place):
    """All positions of one place, such as 1..3,0,5."""
    axes = []
    for field in place.split(","):
        ends = list(map(int, field.split("..")))
        check(1 <= len(ends) <= 2 and ends[0] <= ends[-1], field)
        axes.append(range(ends[0], ends[-1] + 1))
    check(len(axes) == 3, place)
    return product(*axes)


def decode(body):
    batch = {}
    opened = set()
    total = 0
    for line in body.splitlines():
        b, places = line.split(" at=")
        check(STATES.fullmatch(b) and ("facing=" not in b or side(b) in SIDES), b)
        name = b.split("[")[0]
        if name.endswith(
            (
                "_stairs",
                "_door",
                "_bed",
                "_gate",
                "_trapdoor",
                "chest",
                "furnace",
                "barrel",
                "smoker",
                "lightning_rod",
                "_wall_sign",
                "_wall_torch",
                "hopper",
                "comparator",
                "repeater",
            )
        ):
            check("facing=" in b, b)
        check(name != "crafter" or "orientation=" in b, b)
        check(
            name not in {"water", "lava", "air", "painting", "armor_stand"} and not name.startswith("potted_"), b
        )
        for place in places.split(";"):
            for p in cells(place):
                total += 1
                check(total <= MAX_PLACES and p not in batch and p not in opened, place)
                if b == "open":
                    opened.add(p)
                else:
                    batch[p] = b
    check(0 < len(batch) <= MAX_BATCH, len(batch))
    return batch, opened


def width(line):
    """At most this many pixels. A Chinese character takes 9 and the widest letter of the usual font 6."""
    return sum(9 if unicodedata.east_asian_width(c) in "WFA" else 6 for c in line)


class Survey:
    def __init__(self, project):
        self.project = project
        self.world = {}
        self.targets = []
        self.steps = {}
        self.roofs = []
        self.reserved = set()
        self.materials = Counter()
        self.rooms = Counter()
        self.bounds = []
        self.max_pier = 0

    def record(self, part):
        self.targets.extend((part.name, label, p) for label, p in part.destinations)
        self.rooms.update(label for label, _ in part.destinations)
        self.steps.update(part.steps)
        self.roofs.extend(part.roofs)
        signs = {p for p, b in part.blocks.items() if "_wall_sign[" in b}
        check(signs == set(part.signs), part.name, "signs without a text", signs ^ set(part.signs))
        for p, lines in part.signs.items():
            fits = 1 <= len(lines) <= SIGN_LINES and all(line and width(line) <= SIGN_WIDTH for line in lines)
            check(fits, part.name, "text of a sign", p, lines)
        for p, stacks in part.contents.items():
            kind = part.blocks.get(p, "").partition("[")[0]
            check(kind in SLOTS, part.name, "no container", p, kind)
            slots = [stack.slot for stack in stacks]
            fits = slots and len(set(slots)) == len(slots) and max(slots) < SLOTS[kind]
            check(fits, part.name, "slots", p, slots)
            for stack in stacks:
                fits = 1 <= stack.count <= STACK_LIMIT if stack.item else kind == "crafter"
                check(fits, part.name, "stack", p, stack)

    def consume(self, body, part):
        batch, opened = decode(body)
        occupied = {}
        for p, b in batch.items():
            q = other(p, b)
            x, y, z = p
            if "_door[" in b:
                check(p in self.reserved and q in self.reserved, "doorway", p)
                self.reserved.difference_update([p, q])
                dx, dz = DIR[side(b)]
                for sign in (-1, 1):
                    self.targets.append((part, "door approach", (x + sign * dx, y - 1, z + sign * dz)))
                self.targets.append((part, "door", (x, y - 1, z)))
            for r in [p, q] if q else [p]:
                check(
                    r not in self.world and r not in occupied and r not in self.reserved and r not in opened,
                    "collision",
                    part,
                    r,
                )
                check(min(r) >= 0 and r[0] < self.project.width and r[2] < self.project.depth, r)
                occupied[r] = b
            self.materials[item(b)] += 1
        check(not opened.intersection(self.world) and not opened.intersection(self.reserved), part, "open")
        self.reserved.update(opened)
        # Each component must be attached at the time this section is placed.
        remaining = set(occupied)
        while remaining:
            queue = [remaining.pop()]
            attached = False
            while queue:
                p = queue.pop()
                if not attached:
                    attached = p[1] == 0 or any(r in self.world for r in adjacent(p))
                for q in adjacent(p):
                    if q in remaining:
                        remaining.remove(q)
                        queue.append(q)
            check(attached, part, "unsupported section", p)
        self.world.update(occupied)
        return batch, occupied

    def inspect(self):
        w = self.world
        check(not self.reserved, "unclosed", self.reserved)
        isolated = set()
        for (x, y, z), b in w.items():
            if "_door[" in b and (x, y - 1, z) in w and "_door[" not in w[x, y - 1, z]:
                check(y >= 1 and not w[x, y - 1, z].endswith(("_slab", "_fence", "_wall")), "door sill", x, y, z)
            if b.startswith(("barrel[", "blast_furnace[", "smoker[", "furnace[")):
                dx, dz = DIR[side(b)]
                check((x + dx, y, z + dz) not in w, "blocked container", x, y, z, b)
            if y and not any((x + i, y, z + k) in w for i, k in DIR.values()):
                isolated.add((x, y, z))
            if b.endswith(("_carpet", "brewing_stand")) or "_bed[" in b:
                check((x, y - 1, z) in w, "support", b, x, y, z)
            if b in {"lantern", "stone_pressure_plate"} or b.endswith("candle"):
                # LanternBlock, CandleBlock and BasePressurePlateBlock ask for a floor at full height.
                check((x, y - 1, z) in w and not w[x, y - 1, z].endswith("_slab"), "support", b, x, y, z)
            if b == "lantern[hanging=true]":
                check((x, y + 1, z) in w, "support", b, x, y, z)
            if "_wall_sign[" in b or "_wall_torch[" in b or "_button[face=wall" in b:
                dx, dz = DIR[side(b)]
                check((x - dx, y, z - dz) in w, "wall of a sign, torch or button", b, x, y, z)
            if b.partition("[")[0] in ON_FLOOR:
                check((x, y - 1, z) in w and not w[x, y - 1, z].endswith("_slab"), "support", b, x, y, z)
            if PLANTS.fullmatch(b):
                check(w.get((x, y - 1, z)) in SOIL or y == 0, "soil", b, x, y, z)
            if b in GROUNDS:
                check(w.get((x, y - 1, z)) in GROUNDS[b], "soil", b, x, y, z)
            if b in SAND:
                check(y == 0 or (x, y - 1, z) in w, "falling", b, x, y, z)
            if b == "cactus":
                check(not any((x + i, y, z + k) in w for i, k in DIR.values()), "cactus beside a block", x, y, z)
        while isolated:
            x, y, z = isolated.pop()
            height = 1
            for s in (-1, 1):
                k = y + s
                while (x, k, z) in isolated:
                    isolated.remove((x, k, z))
                    k += s
                    height += 1
            self.max_pier = max(height, self.max_pier)
            check(height <= MAX_PIER, "pier", x, y, z, height)
        for x, z, X, Z, y, Y in self.roofs:
            for i in range(x, X + 1):
                for k in range(z, Z + 1):
                    check(any((i, h, k) in w for h in range(y, Y + 1)), "roof", i, k, y, Y)
        # A player walks through a sign.
        solid = {p for p, b in w.items() if "_wall_sign[" not in b}
        for (x, y, z), d in self.steps.items():
            check(w.get((x, y, z), "").endswith(f"_stairs[facing={d}]"), "step", x, y, z, d, w.get((x, y, z)))
            check(all((x, y + j, z) not in solid for j in range(1, HEADROOM + 1)), "clearance", x, y, z)
        for building, label, (x, y, z) in self.targets:
            if label not in {"door", "door approach"}:
                check(
                    all((x, y + j, z) not in solid for j in range(1, HEADROOM + 1)),
                    building,
                    label,
                    "low ceiling",
                    x,
                    y,
                    z,
                )
        self.bounds = [[min(a), max(a)] for a in zip(*w)]
        if self.project.entrance is not None:
            self.walk()

    def walk(self):
        # Nodes are floor blocks. Doors are openable, signs are in nobody's way. No jumping across gaps,
        # climbing furniture or crossing rails. Bare ground lies one below grade.
        open_to = re.compile(r"\w+_(door|wall_sign)\[.*|stone_pressure_plate")
        obstacles = {p for p, b in self.world.items() if not open_to.fullmatch(b)}
        nodes = {
            (x, -1, z)
            for x in range(self.project.width)
            for z in range(self.project.depth)
            if (x, 0, z) not in obstacles and (x, 1, z) not in obstacles
        }
        for p, b in self.world.items():
            x, y, z = p
            if (x, y + 1, z) in obstacles or (x, y + 2, z) in obstacles:
                continue
            if p in self.steps or self.project.floor(b, y):
                nodes.add(p)
        start = self.project.entrance
        check(start in nodes, "No walkable entrance", start)
        if self.project.start is not None:
            self.targets.append(("project", "start", self.project.start))
        visited = {start}
        queue = deque(visited)
        while queue:
            p = x, y, z = queue.popleft()
            for dx, dz in DIR.values():
                u, v = x + dx, z + dz
                for h in (y, y - 1, y + 1):
                    q = u, h, v
                    if q in visited or q not in nodes:
                        continue
                    if y != h and min(y, h) >= 0:
                        high, low = (p, q) if y > h else (q, p)
                        sx, sz = high[0] - low[0], high[2] - low[2]
                        if high not in self.steps or DIR[self.steps[high]] != (sx, sz):
                            continue
                        if (low[0], low[1] + 3, low[2]) in obstacles:
                            continue
                    visited.add(q)
                    queue.append(q)
        missed = [t for t in self.targets if t[2] not in visited]
        missed.extend(("route", "stair", p) for p in self.steps if p not in visited)
        check(not missed, "unreachable", len(missed), missed[:12])
