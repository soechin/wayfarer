"""Drawing primitives. Floor coordinates denote the supporting block."""

import re
from typing import NamedTuple

DIR = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
LIGHT = "sea_lantern"
# Design pitch allows a five-block interior and a six-step straight flight.
PITCH = 6
# Design cap from structure-prompt.md. Smaller batches mean more calls to build.
MAX_BATCH = 1000
# Wayfarer AreaReader.MAX_PLACES counts ranges including explicit openings.
MAX_PLACES = 32768
# Structure prompt limits unbraced piers and reserves air above each tread.
MAX_PIER = 14
HEADROOM = 3


def facing(block, side):
    return f"{block}[facing={side}]"


def side(block):
    """The value of its facing."""
    return re.search(r"facing=(\w+)", block)[1]


def stairs(material, side):
    return facing(material + "_stairs", side)


def item(block):
    """The item that places a block."""
    name = block.partition("[")[0].replace("_wall_sign", "_sign").replace("_wall_torch", "_torch")
    return {"redstone_wire": "redstone"}.get(name, name)


def between(lo, hi):
    return range(lo, hi + 1)


class Stack(NamedTuple):
    """What lies in one slot of a container. Without an item the slot is one that a click has closed in a crafter."""

    slot: int
    item: str | None = None
    count: int = 1
    name: str = ""


class Part:
    def __init__(self, name, *, timber="spruce_planks"):
        self.name = name
        self.timber = timber
        self.local = False
        self.attach = False
        # Optional route for linear structures. Each (x, z) belongs to one
        # numbered run, such as a flight with its landing and supports.
        self.runs = {}
        self.batch = MAX_BATCH
        self.blocks = {}
        self.doors = {}
        self.beds = {}
        self.signs = {}
        self.contents = {}
        self.destinations = []
        self.steps = {}
        self.roofs = []
        self.extras = []

    def put(self, x, y, z, b):
        self.blocks[x, y, z] = b

    def box(self, x, y, z, X, Y, Z, b):
        if not (x <= X and y <= Y and z <= Z):
            raise ValueError((self.name, x, y, z, X, Y, Z))
        for j in between(y, Y):
            for k in between(z, Z):
                for i in between(x, X):
                    self.blocks[i, j, k] = b

    def tile(self, x, z, X, Z, b, y=0):
        self.box(x, y, z, X, y, Z, b)

    def ring(self, x, z, X, Z, b, y=0, height=1):
        for k in (z, Z):
            self.box(x, y, k, X, y + height - 1, k, b)
        for i in (x, X):
            self.box(i, y, z, i, y + height - 1, Z, b)

    def clear(self, x, y, z, X, Y, Z):
        for j in between(y, Y):
            for k in between(z, Z):
                for i in between(x, X):
                    self.blocks.pop((i, j, k), None)

    def marker(self, label, x, floor, z):
        self.destinations.append((label, (x, floor, z)))

    def cover(self, x, z, X, Z, y, top=None):
        self.roofs.append((x, z, X, Z, y, y if top is None else top))

    def door(self, x, y, z, side, exterior=False, material="dark_oak"):
        self.clear(x, y + 1, z, x, y + 2, z)
        self.doors[x, y + 1, z] = facing(material + "_door", side)
        if exterior:
            dx, dz = DIR[side]
            self.step(x - dx, y, z - dz, side, "stone_brick")

    def step(self, x, y, z, side, material):
        self.steps[x, y, z] = side
        self.put(x, y, z, stairs(material, side))

    def flight(self, x, y, z, width=3, material="spruce", rise=PITCH):
        # Leave the top stair in the upper deck. Clear the rest of the well.
        self.clear(x, y + 1, z - rise + 1, x + width - 1, y + rise, z)
        for j in range(rise):
            for i in range(x, x + width):
                self.step(i, y + 1 + j, z - j, "north", material)
                if j:
                    self.put(i, y + j, z - j, self.timber)

    def bed(self, x, y, z, side, color):
        self.beds[x, y, z] = facing(color + "_bed", side)

    def sign(self, x, y, z, side, *lines):
        """A sign on the wall behind it, for a reader who stands on that side of it."""
        if (x, y, z) in self.blocks:
            raise ValueError((self.name, "sign in a block", x, y, z, lines))
        self.put(x, y, z, facing("cherry_wall_sign", side))
        self.signs[x, y, z] = lines

    def fill(self, x, y, z, *stacks):
        """What lies in the container there from the beginning."""
        self.contents[x, y, z] = stacks

    def lights(self, x, z, X, Z, y, spacing=5):
        for i in range(x, X + 1, spacing):
            for k in range(z, Z + 1, spacing):
                if (i, y, k) in self.blocks:
                    self.put(i, y, k, LIGHT)
